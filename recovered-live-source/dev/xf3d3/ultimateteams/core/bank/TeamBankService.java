/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.bank;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamBankTransactionEvent;
import dev.xf3d3.ultimateteams.core.economy.EconomyProvider;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.core.repository.CoreRepository;
import dev.xf3d3.ultimateteams.core.util.TeamOperationCoordinator;
import dev.xf3d3.ultimateteams.models.Team;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;

public final class TeamBankService {
    private final UltimateTeams plugin;
    private final CoreRepository repository;
    private final TeamOperationCoordinator operations;
    private EconomyProvider economy;
    private final Map<UUID, PendingConfirmation> confirmations = new ConcurrentHashMap<UUID, PendingConfirmation>();

    public TeamBankService(UltimateTeams plugin, CoreRepository repository, TeamOperationCoordinator operations) {
        this.plugin = plugin;
        this.repository = repository;
        this.operations = operations;
    }

    public void setEconomy(EconomyProvider economy) {
        this.economy = economy;
    }

    public boolean available() {
        return this.economy != null && this.economy.isAvailable();
    }

    public BigDecimal normalize(BigDecimal amount) {
        if (amount == null) {
            return null;
        }
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        }
        catch (ArithmeticException ex) {
            return null;
        }
    }

    private String validate(BigDecimal amount, boolean deposit) {
        BigDecimal max;
        if (amount == null || amount.signum() <= 0) {
            return "INVALID_AMOUNT";
        }
        if (amount.compareTo(this.plugin.getCoreConfig().minimumTransaction()) < 0) {
            return "BELOW_MINIMUM";
        }
        BigDecimal bigDecimal = max = deposit ? this.plugin.getCoreConfig().maximumDeposit() : this.plugin.getCoreConfig().maximumWithdrawal();
        if (max.signum() >= 0 && amount.compareTo(max) > 0) {
            return "ABOVE_MAXIMUM";
        }
        return null;
    }

    public void deposit(Player player, Team team, BigDecimal raw, Consumer<Result> callback) {
        EconomyProvider transactionEconomy = this.economy == null ? null : this.economy.snapshot();
        BigDecimal amount = this.normalize(raw);
        String error = this.validate(amount, true);
        if (error != null) {
            callback.accept(Result.fail(error, null));
            return;
        }
        if (transactionEconomy == null || !transactionEconomy.isAvailable()) {
            callback.accept(Result.fail("ECONOMY_UNAVAILABLE", null));
            return;
        }
        if (!this.operations.tryAcquire(team.getId())) {
            callback.accept(Result.fail("BUSY", null));
            return;
        }
        String correlation = UUID.randomUUID().toString();
        this.plugin.runAsync(load -> {
            CoreModels.Progress initial;
            try {
                initial = this.repository.progress(team.getId());
            }
            catch (SQLException ex) {
                this.operations.release(team.getId());
                this.plugin.runSync(sync -> callback.accept(Result.fail("DATABASE_ERROR", correlation)));
                return;
            }
            BigDecimal capacity = this.plugin.getCoreConfig().capacityEnabled() ? this.plugin.getPrestigeService().bankCapacity(initial) : null;
            this.plugin.runSync(sync -> {
                BigDecimal depositedAmount;
                EconomyProvider.EconomyResult debit;
                BigDecimal processed = amount;
                if (capacity != null && initial.bankBalance().add(processed).compareTo(capacity) > 0) {
                    BigDecimal remaining = capacity.subtract(initial.bankBalance());
                    if (!this.plugin.getCoreConfig().partialDeposits() || remaining.compareTo(this.plugin.getCoreConfig().minimumTransaction()) < 0) {
                        this.operations.release(team.getId());
                        this.auditDenied(player, team, amount, correlation, "CAPACITY");
                        callback.accept(new Result(false, "CAPACITY", correlation, initial.bankBalance(), capacity, null));
                        return;
                    }
                    processed = remaining;
                }
                if (!(debit = transactionEconomy.withdraw((OfflinePlayer)player, depositedAmount = processed, "CoreTeams deposit " + correlation)).successful()) {
                    this.operations.release(team.getId());
                    this.auditDenied(player, team, depositedAmount, correlation, "ECONOMY_DEBIT_FAILED");
                    callback.accept(Result.fail("ECONOMY_DEBIT_FAILED", correlation));
                    return;
                }
                this.plugin.runAsync(commit -> {
                    Mutation mutation;
                    try {
                        mutation = this.mutate(team, player, depositedAmount, capacity, CoreModels.BankType.DEPOSIT, "Player deposit", correlation);
                    }
                    catch (Exception ex) {
                        this.plugin.log(Level.SEVERE, "Bank deposit failed " + correlation, ex);
                        mutation = null;
                    }
                    Mutation committed = mutation;
                    this.plugin.runSync(done -> {
                        if (committed == null) {
                            EconomyProvider.EconomyResult refund = transactionEconomy.deposit((OfflinePlayer)player, depositedAmount, "CoreTeams deposit compensation " + correlation);
                            if (!refund.successful()) {
                                this.compensationFailure(team, player, depositedAmount, "REFUND_PLAYER", correlation, refund.error());
                            }
                            this.operations.release(team.getId());
                            callback.accept(Result.fail(refund.successful() ? "COMPENSATED" : "COMPENSATION_FAILED", correlation));
                            return;
                        }
                        team.setBalance(committed.after.doubleValue());
                        this.plugin.getPrestigeService().updateCachedBalance(team.getId(), committed.after);
                        this.plugin.getServer().getPluginManager().callEvent((Event)new TeamBankTransactionEvent(team.getId(), team.getName(), CoreModels.BankType.DEPOSIT.name(), player.getUniqueId(), depositedAmount, committed.before, committed.after, correlation));
                        this.operations.release(team.getId());
                        this.plugin.runAsync(t -> this.plugin.getTeamStorageUtil().updateTeamData(player, team));
                        callback.accept(new Result(true, "SUCCESS", correlation, committed.after, capacity, depositedAmount));
                    });
                });
            });
        });
    }

    public void withdraw(Player player, Team team, BigDecimal raw, Consumer<Result> callback) {
        boolean manager;
        EconomyProvider transactionEconomy = this.economy == null ? null : this.economy.snapshot();
        BigDecimal amount = this.normalize(raw);
        String error = this.validate(amount, false);
        if (error != null) {
            callback.accept(Result.fail(error, null));
            return;
        }
        boolean owner = team.getOwner().equals(player.getUniqueId());
        boolean bl = manager = team.getMembers().getOrDefault(player.getUniqueId(), 0) == 2;
        if (!(owner || manager && team.hasPermission(Team.Permission.WITHDRAW))) {
            callback.accept(Result.fail("NO_PERMISSION", null));
            return;
        }
        BigDecimal threshold = this.plugin.getCoreConfig().largeWithdrawalThreshold();
        if (threshold.signum() >= 0 && amount.compareTo(threshold) >= 0 && !this.confirmed(player, amount)) {
            this.confirmations.put(player.getUniqueId(), new PendingConfirmation(amount, System.currentTimeMillis() + 15000L));
            callback.accept(Result.fail("CONFIRM_REQUIRED", null));
            return;
        }
        if (transactionEconomy == null || !transactionEconomy.isAvailable()) {
            callback.accept(Result.fail("ECONOMY_UNAVAILABLE", null));
            return;
        }
        if (!this.operations.tryAcquire(team.getId())) {
            callback.accept(Result.fail("BUSY", null));
            return;
        }
        String correlation = UUID.randomUUID().toString();
        this.plugin.runAsync(task -> {
            try {
                Mutation debit;
                BigDecimal daily;
                BigDecimal bigDecimal = daily = owner ? this.plugin.getCoreConfig().leaderDailyLimit() : this.plugin.getCoreConfig().managerDailyLimit();
                if (daily.signum() >= 0) {
                    long start = LocalDate.now(ZoneId.systemDefault()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
                    BigDecimal used = BigDecimal.valueOf(this.repository.withdrawnSince(team.getId(), player.getUniqueId(), start));
                    if (used.add(amount).compareTo(daily) > 0) {
                        this.operations.release(team.getId());
                        this.plugin.getAlertService().failedWithdrawal(player, team, "DAILY_LIMIT");
                        this.plugin.runSync(s -> callback.accept(Result.fail("DAILY_LIMIT", correlation)));
                        return;
                    }
                }
                if ((debit = this.mutate(team, player, amount.negate(), null, CoreModels.BankType.WITHDRAW, "Player withdrawal", correlation)) == null) {
                    this.operations.release(team.getId());
                    this.plugin.getAlertService().failedWithdrawal(player, team, "INSUFFICIENT_OR_CONFLICT");
                    this.plugin.runSync(s -> callback.accept(Result.fail("INSUFFICIENT_OR_CONFLICT", correlation)));
                    return;
                }
                this.plugin.runSync(sync -> {
                    EconomyProvider.EconomyResult credit = transactionEconomy.deposit((OfflinePlayer)player, amount, "CoreTeams withdrawal " + correlation);
                    if (credit.successful()) {
                        team.setBalance(debit.after.doubleValue());
                        this.plugin.getPrestigeService().updateCachedBalance(team.getId(), debit.after);
                        this.plugin.getServer().getPluginManager().callEvent((Event)new TeamBankTransactionEvent(team.getId(), team.getName(), CoreModels.BankType.WITHDRAW.name(), player.getUniqueId(), amount, debit.before, debit.after, correlation));
                        this.operations.release(team.getId());
                        this.plugin.runAsync(t -> this.plugin.getTeamStorageUtil().updateTeamData(player, team));
                        callback.accept(new Result(true, "SUCCESS", correlation, debit.after, this.plugin.getPrestigeService().bankCapacity(this.plugin.getPrestigeService().progress(team)), amount));
                        return;
                    }
                    this.plugin.runAsync(comp -> {
                        try {
                            Mutation restored = this.mutate(team, null, amount, null, CoreModels.BankType.COMPENSATION_CREDIT, "Withdrawal compensation", correlation);
                            this.plugin.runSync(done -> {
                                if (restored != null) {
                                    team.setBalance(restored.after.doubleValue());
                                    this.plugin.getPrestigeService().updateCachedBalance(team.getId(), restored.after);
                                    this.plugin.getServer().getPluginManager().callEvent((Event)new TeamBankTransactionEvent(team.getId(), team.getName(), CoreModels.BankType.COMPENSATION_CREDIT.name(), null, amount, restored.before, restored.after, correlation));
                                } else {
                                    this.compensationFailure(team, player, amount, "RESTORE_TEAM", correlation, credit.error());
                                }
                                this.operations.release(team.getId());
                                callback.accept(Result.fail(restored != null ? "COMPENSATED" : "COMPENSATION_FAILED", correlation));
                            });
                        }
                        catch (Exception ex) {
                            this.compensationFailure(team, player, amount, "RESTORE_TEAM", correlation, ex.getMessage());
                            this.operations.release(team.getId());
                            this.plugin.runSync(done -> callback.accept(Result.fail("COMPENSATION_FAILED", correlation)));
                        }
                    });
                });
            }
            catch (Exception ex) {
                this.operations.release(team.getId());
                this.plugin.log(Level.SEVERE, "Withdrawal failed " + correlation, ex);
                this.plugin.runSync(s -> callback.accept(Result.fail("DATABASE_ERROR", correlation)));
            }
        });
    }

    public void refundJoinFee(Player player, Team team, BigDecimal amount, Consumer<Result> callback) {
        EconomyProvider transactionEconomy;
        EconomyProvider economyProvider = transactionEconomy = this.economy == null ? null : this.economy.snapshot();
        if (transactionEconomy == null || !transactionEconomy.isAvailable()) {
            callback.accept(Result.fail("ECONOMY_UNAVAILABLE", null));
            return;
        }
        if (!this.operations.tryAcquire(team.getId())) {
            callback.accept(Result.fail("BUSY", null));
            return;
        }
        String correlation = UUID.randomUUID().toString();
        this.plugin.runAsync(task -> {
            try {
                Mutation debit = this.mutate(team, null, amount.negate(), null, CoreModels.BankType.COMPENSATION_DEBIT, "Join fee refund", correlation);
                if (debit == null) {
                    this.operations.release(team.getId());
                    this.plugin.runSync(s -> callback.accept(Result.fail("COMPENSATION_FAILED", correlation)));
                    return;
                }
                this.plugin.runSync(sync -> {
                    EconomyProvider.EconomyResult credit = transactionEconomy.deposit((OfflinePlayer)player, amount, "CoreTeams join fee refund " + correlation);
                    if (credit.successful()) {
                        team.setBalance(debit.after.doubleValue());
                        this.plugin.getPrestigeService().updateCachedBalance(team.getId(), debit.after);
                        this.plugin.getServer().getPluginManager().callEvent((Event)new TeamBankTransactionEvent(team.getId(), team.getName(), CoreModels.BankType.COMPENSATION_DEBIT.name(), player.getUniqueId(), amount, debit.before, debit.after, correlation));
                        this.operations.release(team.getId());
                        callback.accept(new Result(true, "COMPENSATED", correlation, debit.after, this.plugin.getPrestigeService().bankCapacity(this.plugin.getPrestigeService().progress(team)), amount));
                    } else {
                        this.plugin.runAsync(restore -> {
                            try {
                                Mutation restored = this.mutate(team, null, amount, null, CoreModels.BankType.COMPENSATION_CREDIT, "Join fee refund restoration", correlation);
                                this.plugin.runSync(done -> {
                                    if (restored != null) {
                                        team.setBalance(restored.after.doubleValue());
                                        this.plugin.getPrestigeService().updateCachedBalance(team.getId(), restored.after);
                                        this.plugin.getServer().getPluginManager().callEvent((Event)new TeamBankTransactionEvent(team.getId(), team.getName(), CoreModels.BankType.COMPENSATION_CREDIT.name(), null, amount, restored.before, restored.after, correlation));
                                    } else {
                                        this.compensationFailure(team, player, amount, "RESTORE_TEAM", correlation, credit.error());
                                    }
                                    this.operations.release(team.getId());
                                    callback.accept(Result.fail("COMPENSATION_FAILED", correlation));
                                });
                            }
                            catch (Exception ex) {
                                this.compensationFailure(team, player, amount, "RESTORE_TEAM", correlation, ex.getMessage());
                                this.operations.release(team.getId());
                                this.plugin.runSync(done -> callback.accept(Result.fail("COMPENSATION_FAILED", correlation)));
                            }
                        });
                    }
                });
            }
            catch (Exception ex) {
                this.operations.release(team.getId());
                this.plugin.runSync(s -> callback.accept(Result.fail("COMPENSATION_FAILED", correlation)));
            }
        });
    }

    private boolean confirmed(Player p, BigDecimal amount) {
        PendingConfirmation pending = this.confirmations.remove(p.getUniqueId());
        return pending != null && pending.expires >= System.currentTimeMillis() && pending.amount.compareTo(amount) == 0;
    }

    /*
     * Exception decompiling
     */
    private Mutation mutate(Team team, Player actor, BigDecimal delta, BigDecimal capacity, CoreModels.BankType type, String reason, String correlation) throws SQLException {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * org.benf.cfr.reader.util.ConfusedCFRException: Tried to end blocks [1[TRYBLOCK]], but top level block is 8[TRYBLOCK]
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.processEndingBlocks(Op04StructuredStatement.java:435)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.buildNestedBlocks(Op04StructuredStatement.java:484)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op03SimpleStatement.createInitialStructuredBlock(Op03SimpleStatement.java:736)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisInner(CodeAnalyser.java:850)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisOrWrapFail(CodeAnalyser.java:278)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysis(CodeAnalyser.java:201)
         *     at org.benf.cfr.reader.entities.attributes.AttributeCode.analyse(AttributeCode.java:94)
         *     at org.benf.cfr.reader.entities.Method.analyse(Method.java:531)
         *     at org.benf.cfr.reader.entities.ClassFile.analyseMid(ClassFile.java:1055)
         *     at org.benf.cfr.reader.entities.ClassFile.analyseTop(ClassFile.java:942)
         *     at org.benf.cfr.reader.Driver.doJarVersionTypes(Driver.java:257)
         *     at org.benf.cfr.reader.Driver.doJar(Driver.java:139)
         *     at org.benf.cfr.reader.CfrDriverImpl.analyse(CfrDriverImpl.java:76)
         *     at org.benf.cfr.reader.Main.main(Main.java:54)
         */
        throw new IllegalStateException("Decompilation failed");
    }

    private void auditDenied(Player p, Team t, BigDecimal amount, String correlation, String code) {
        this.plugin.runAsync(task -> this.plugin.getAuditService().log(CoreModels.Category.BANK, "DEPOSIT_DENIED", CoreModels.Outcome.DENIED, CoreModels.Severity.WARN, (CommandSender)p, t, amount, correlation, "{\"reason\":\"" + code + "\"}", code, null));
    }

    private void compensationFailure(Team team, Player player, BigDecimal amount, String direction, String correlation, String error) {
        this.plugin.runAsync(task -> {
            try {
                this.repository.compensation(team.getId(), player.getUniqueId(), amount, direction, correlation, error);
                this.repository.alert(CoreModels.Severity.CRITICAL, team.getId(), player.getUniqueId(), "COMPENSATION_FAILED", "Money compensation failed", "{\"correlation\":\"" + correlation + "\"}");
                this.plugin.getAuditService().log(CoreModels.Category.BANK, "COMPENSATION_FAILED", CoreModels.Outcome.FAILED, CoreModels.Severity.CRITICAL, (CommandSender)player, team, amount, correlation, null, "COMPENSATION_FAILED", error);
            }
            catch (SQLException ex) {
                this.plugin.log(Level.SEVERE, "Could not persist compensation failure " + correlation, ex);
            }
        });
    }

    private static CoreModels.Progress map(ResultSet r) throws SQLException {
        int v = r.getInt("member_limit_override");
        Integer m = r.wasNull() ? null : Integer.valueOf(v);
        return new CoreModels.Progress(r.getInt("team_id"), r.getInt("prestige_level"), r.getBigDecimal("bank_balance"), r.getLong("lifetime_points"), r.getLong("season_points"), r.getLong("created_at"), r.getLong("state_version"), m, r.getBigDecimal("bank_capacity_override"), r.getBoolean("grandfathered_bank"));
    }

    public record Result(boolean success, String code, String correlation, BigDecimal balance, BigDecimal capacity, BigDecimal amount) {
        public static Result fail(String code, String correlation) {
            return new Result(false, code, correlation, null, null, null);
        }
    }

    private record PendingConfirmation(BigDecimal amount, long expires) {
    }

    private record Mutation(BigDecimal before, BigDecimal after) {
    }
}

