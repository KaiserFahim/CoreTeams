# Migrating UltimateTeams 5.1 to CoreTeams

1. Stop the server and take an external backup of the server and database.
2. Remove the old UltimateTeams JAR, but keep `plugins/UltimateTeams/`.
3. Install `CoreTeams-1.0.1.jar`. Do not run both plugins.
4. On first start, CoreTeams copies the old SQLite/H2 data, upstream configs, and `echest_backups.json` into `plugins/CoreTeams/`, first creating a complete timestamped snapshot of the legacy folder under `plugins/CoreTeams/migration-backups/`. Failure to back up aborts startup.
5. CoreTeams creates versioned `coreteams_*` tables without replacing the upstream JSON team/user tables. Every existing team receives P1. Names, IDs, owner/member roles, bank balance, homes, warps, relations, and team enderchests remain intact.
6. Existing bank balances over P1 capacity are grandfathered: no money is deleted, withdrawals and Prestige payments remain possible, and deposits are blocked until the balance returns below capacity. Existing teams over six members retain everyone but cannot add members until capacity catches up.
7. Review `prestige.yml`, `objectives.yml`, `audit.yml`, `core-gui.yml`, `core-messages.yml`, and `seasons.yml` before opening the server.
8. Run `/teamadmin integrity`, test a deposit/withdrawal, open Team Vault, and inspect `/teamadmin logs`.

MySQL uses the configured upstream connection; `coreteams_*` tables are created in that database. Reference DDL is included under `database/migrations/sqlite` and `database/migrations/mysql` inside the JAR.

Rollback: stop the server, restore the timestamped database/config backup, restore the UltimateTeams JAR, and use the original `plugins/UltimateTeams/` folder. CoreTeams never overwrites the legacy source folder during import.
