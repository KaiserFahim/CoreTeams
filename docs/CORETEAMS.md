# CoreTeams Operations & Reference

CoreTeams preserves `/team`, upstream teams, homes, warps, relations, GUI conventions, and shared TeamEnderChest storage. AxVaults stays personal. Server money uses the registered Vault economy provider, also used by PixelProfiler's money features; Shards use the configured `picurrency` console command after a committed Prestige upgrade.

## Configuration

- `prestige.yml`: levels, requirements, costs, member/bank/warp/storage limits, eligible members, rewards, transactions, disband policy.
- `objectives.yml`: objective definitions, configurable safe-objective evaluation interval, and disabled-by-default PvP safeguards.
- `audit.yml`: strict mutation audit, retention, storage diffs, page size, alert thresholds.
- `core-gui.yml`, `core-messages.yml`, `seasons.yml`: new GUI, text, season, archive, and cache settings.
- Existing `config.yml`, `teamgui.yml`, and `messages.yml` remain supported.

Validation covers continuous levels, nonnegative money/limits, storage tiers, reward placeholders, objective types, and GUI pages. Critical invalid values stop the subsystem safely.

The CoreTeams bank connects to Vault independently of the legacy `config.yml` setting `economy.enable`. Vault and an active economy provider must be installed; PixelProfiler itself consumes Vault and does not register a money provider. Providers that register after CoreTeams starts are detected automatically. If deposits report that the economy is unavailable, check the startup warnings and the economy provider's Vault integration. Legacy fee features still use `economy.enable`.

## Commands

Players: `/team bank`, `/team deposit <amount>`, `/team withdraw <amount>`, `/team prestige [info|upgrade]`, `/team objectives`, `/team top [prestige|season]`, plus all upstream commands.

Team warps: the leader runs `/team setwarp` at the destination, then members use `/team warp`. `/team setwarp <name>` creates or moves named warps; `/team warp <name>` visits one, `/team warps` lists them, and `/team delwarp [name]` removes one. Managers may manage warps only when the leader grants `WARPS`. Warps use the same teleport handler as home, with their configured delay and cooldown. Fresh Prestige defaults allow one warp from P1; on existing servers with `warp-limit: 0`, set the desired levels' `levels.<level>.rewards.warp-limit` to at least `1` in `prestige.yml` and run `/teamadmin reload`. Existing limits and saved warps are preserved.

Staff: `/teamadmin logs [team|player|category|severity|action|since]`, `/teamadmin inspect team|player`, `/teamadmin prestige info|set|add|remove`, `/teamadmin points add|remove`, `/teamadmin objective complete|revoke`, `/teamadmin bank info|add|remove`, `/teamadmin reward list|retry|resolve`, `/teamadmin season info|start|end|preview|reset`, and `/teamadmin integrity [team <team>]`. Run the built-in command help for exact argument order.

## Permissions

Players use `ultimateteams.team.prestige`, `.objectives`, `.top`, `.deposit`, `.withdraw`, and `.echest`. Audit permissions are `ultimateteams.admin.audit` plus `.global`, `.team`, `.player`, `.finance`, `.storage`, `.rewards`, `.alerts`. Mutation permissions are `.admin.prestige.view|set|add|remove`, `.admin.points.view|add|remove`, `.admin.objective.complete|revoke`, `.admin.bank.adjust`, `.admin.reward.retry|resolve`, and `.admin.season.manage`. `ultimateteams.bypass.memberlimit` is explicit.

## PlaceholderAPI and LuckPerms

The compatible `ultimateteams` identifier adds `_prestige`, `_prestige_name`, `_prestige_badge`, `_team_bank`, `_team_bank_formatted`, `_team_bank_capacity`, `_team_bank_capacity_formatted`, `_member_limit`, `_warp_limit`, `_storage_tier`, `_lifetime_points`, `_season_points`, `_prestige_rank`, `_season_rank`, `_next_prestige`, `_next_prestige_name`, `_next_prestige_cost`, and `_next_prestige_cost_formatted`.

LuckPerms adds dynamic `team-prestige` and `team-role` contexts. Native team limits never depend on assigning permission nodes.

## Developer API and events

`CoreTeamsAPI` exposes read-only team progression, bank, limit, rank, objective, and audit queries plus idempotent point/objective mutation entry points. Bukkit integrations can listen for `TeamPrestigePreUpgradeEvent` (cancellable), `TeamPrestigeUpgradeEvent`, `TeamBankTransactionEvent`, `TeamPointsChangeEvent`, and `TeamObjectiveCompleteEvent`. Post-events run synchronously only after the associated database transaction commits and include a correlation ID for audit lookup.

## Persistence and anti-dupe design

The upstream JSON team row remains the compatibility/cache representation. Authoritative financial/progression state uses `coreteams_progress` with optimistic `state_version`; immutable details use bank, Prestige, point, member, storage, reward, alert, compensation, season, and audit tables.

Deposits debit Vault before an atomic team credit and refund on failure. Withdrawals atomically debit the team before Vault credit and restore on failure. Failed compensation persists a CRITICAL alert. Per-team gates and conditional SQL stop double-click/stale mutations.

Prestige deducts the bank, advances exactly one level, snapshots requirements/rewards/leader, writes history/ledger/audit, and creates unique `(team, level, reward-key)` jobs in one transaction. External commands run only after commit. Ambiguous jobs become `UNKNOWN`; there is no blind retry.

Eligible members use configured age/playtime rules. Deposits and joins do not grant points. Source event IDs deduplicate point grants. Safe objectives are evaluated on the configured interval; manual achievements remain staff/API driven. Objective counts are archived and reset with the season. PvP objectives default off. Alerts never auto-ban. Disband defaults to blocking a nonzero bank.

`/teamadmin logs` provides paginated global filters plus dedicated team, member/player, finance, Prestige-history, storage-session, reward-job, alert, failed-action, and admin-action views. Destructive staff operations use an expiring confirmation inventory and recheck permission at click time.

## Manual QA checklist

### Private chat and DiscordSRV

Team chat (`/tc`, `/tc <message>`) and ally chat (`/ac`, `/ac <message>`) stay within their intended teams and enabled staff chat-spy recipients. CoreTeams cancels toggled private chat in the legacy Bukkit event before DiscordSRV can forward it, then delivers it once through the Paper chat listener. Global chat continues through the public bridge normally. Keep DiscordSRV's `RespectChatPlugins: true` (its default) so it honors private-chat cancellation. No DiscordSRV dependency is required.

On a staging server with DiscordSRV, test with `UseModernPaperChatEvent` both `false` and `true`: enable `/tc`, send a unique message, and verify teammates receive it once while outsiders and the public Discord channel receive nothing. Repeat with `/ac` and an allied team, and test `/tc <message>` and `/ac <message>` directly. Disable private chat and verify a global message reaches both the server and Discord. Repeat with chat spy enabled and disabled.

### Core features

Create a team; verify P1/six members; block member seven; test bank deposit/cap/withdraw/manager/large confirmation; meet and confirm P2; verify one deduction and captured-leader reward; inspect global/team/member/bank/Prestige logs; change Team Vault and inspect the session diff; rename/transfer; force and retry a reward failure; restart; repeat on SQLite/MySQL; race two upgrades; test compensation failure; reset/archive a season; run integrity.

Automated tests cover default member progression, idempotent versioned SQLite DDL, unique reward claims, and one-winner concurrent operation gates. Live Paper+PixelProfiler+Vault and real MySQL staging tests remain required for provider behavior and UI/runtime verification.

## Known limitations

- Console commands cannot prove third-party completion across a crash, so ambiguous rewards require audited manual resolution.
- Upstream did not store historical member join timestamps. Migrated eligibility derives initial tenure from the migration-era progression timestamp until new member history exists.
- CI validates MySQL DDL but does not provision a live MySQL server.
- Proxy synchronization and RTP are intentionally not extended for BMS.

## Changelog from UltimateTeams 5.1

Rebranded to CoreTeams; non-destructive import; configurable P1–P10 progression; native member/warp/storage limits; capacity-safe bank and ledger; reward outbox; points/objectives/seasons/rankings; shared vault tiers/session audit; staff investigation and integrity tools; PAPI/LuckPerms additions; SQLite/MySQL migrations, tests, and operations documentation. GPL notices and upstream attribution remain.
