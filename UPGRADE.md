# Upgrading QBit DB Performance

## Created and Modified dates on every table

Every table now has `createDate` and `modifyDate` (date-time, not editable, maintained by QQQ's create-date and modify-date field behaviors). The qbit writes all of its tables through QQQ's insert and update actions, so no write path sets them by hand. Hosts that include the shipped Liquibase changelog get the columns from changesets 35 to 51, which are append-only and idempotent (`ADD COLUMN IF NOT EXISTS`).

Hosts with hand-written migrations run these PostgreSQL statements (one block per table) before deploying. The new columns are nullable with a default of the current time, so the previous release keeps working against the migrated database during a rolling deployment. On PostgreSQL 11 and newer, adding a column with a default that is not volatile does not rewrite the table. Existing rows get the capture time (`captured_at`, or `requested_at` for query plans) where the table has one, otherwise the time of the migration; rows that earlier releases left without dates in the tables that already had the columns are filled the same way. The `UPDATE` statements touch each existing row once; skip them on a very large table to leave the migration time as the date.

Tables that gain both columns: `db_perf_query_snapshot`, `db_perf_table_snapshot`, `db_perf_activity_sample`, `db_perf_connection_sample`, `db_perf_explain`, `db_perf_query_daily`, `db_perf_table_daily`, `db_perf_attribution`, `db_perf_attribution_daily`, `db_perf_repeat_pattern`. `db_perf_snapshot` gains `modify_date`. Column names are `create_date` and `modify_date`; a host that does not derive snake_case backend names from field names uses `createDate` and `modifyDate`.

```sql
-- qbit-db-performance, release line 0.1: Created and Modified dates on every table (PostgreSQL).

-- Run BEFORE deploying this release. Safe while the previous release is still running: the new columns are nullable
-- with a default of the current time, so rows written by the previous release get both dates. On PostgreSQL 11 and
-- newer, ADD COLUMN with a default that is not volatile (CURRENT_TIMESTAMP is stable) does not rewrite the table;
-- it takes a brief ACCESS EXCLUSIVE lock, so run it off peak or with SET lock_timeout. The UPDATE statements that
-- follow touch each existing row once (row locks, WAL); skipping them leaves the migration time as the date.
-- Column names below assume snake_case backend names (create_date, modify_date). A host that does not derive
-- snake_case names from field names uses "createDate" and "modifyDate" instead: replace the two column names.
-- Every statement is idempotent. Run the file once, in one transaction per block if preferred.

-- db_perf_query_snapshot
ALTER TABLE db_perf_query_snapshot ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_query_snapshot ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
UPDATE db_perf_query_snapshot SET create_date = captured_at, modify_date = captured_at WHERE captured_at IS NOT NULL;

-- db_perf_table_snapshot
ALTER TABLE db_perf_table_snapshot ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_table_snapshot ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
UPDATE db_perf_table_snapshot SET create_date = captured_at, modify_date = captured_at WHERE captured_at IS NOT NULL;

-- db_perf_activity_sample
ALTER TABLE db_perf_activity_sample ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_activity_sample ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
UPDATE db_perf_activity_sample SET create_date = captured_at, modify_date = captured_at WHERE captured_at IS NOT NULL;

-- db_perf_connection_sample
ALTER TABLE db_perf_connection_sample ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_connection_sample ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
UPDATE db_perf_connection_sample SET create_date = captured_at, modify_date = captured_at WHERE captured_at IS NOT NULL;

-- db_perf_explain
ALTER TABLE db_perf_explain ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_explain ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
UPDATE db_perf_explain SET create_date = requested_at, modify_date = requested_at WHERE requested_at IS NOT NULL;

-- db_perf_query_daily
ALTER TABLE db_perf_query_daily ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_query_daily ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;

-- db_perf_table_daily
ALTER TABLE db_perf_table_daily ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_table_daily ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;

-- db_perf_attribution
ALTER TABLE db_perf_attribution ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_attribution ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;

-- db_perf_attribution_daily
ALTER TABLE db_perf_attribution_daily ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_attribution_daily ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;

-- db_perf_repeat_pattern
ALTER TABLE db_perf_repeat_pattern ADD COLUMN IF NOT EXISTS create_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE db_perf_repeat_pattern ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;

-- db_perf_snapshot (create_date already exists)
ALTER TABLE db_perf_snapshot ADD COLUMN IF NOT EXISTS modify_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
UPDATE db_perf_snapshot SET create_date = captured_at WHERE create_date IS NULL;
UPDATE db_perf_snapshot SET modify_date = create_date WHERE create_date IS NOT NULL;

-- Tables that already have both columns: fill rows an earlier release left empty.
-- db_perf_statement
UPDATE db_perf_statement SET create_date = COALESCE(first_seen_at, CURRENT_TIMESTAMP) WHERE create_date IS NULL;
UPDATE db_perf_statement SET modify_date = create_date WHERE modify_date IS NULL;

-- db_perf_finding
UPDATE db_perf_finding SET create_date = COALESCE(first_seen_at, CURRENT_TIMESTAMP) WHERE create_date IS NULL;
UPDATE db_perf_finding SET modify_date = create_date WHERE modify_date IS NULL;

-- db_perf_settings
UPDATE db_perf_settings SET create_date = CURRENT_TIMESTAMP WHERE create_date IS NULL;
UPDATE db_perf_settings SET modify_date = create_date WHERE modify_date IS NULL;

-- db_perf_rule
UPDATE db_perf_rule SET create_date = CURRENT_TIMESTAMP WHERE create_date IS NULL;
UPDATE db_perf_rule SET modify_date = create_date WHERE modify_date IS NULL;

-- db_perf_table_stat
UPDATE db_perf_table_stat SET create_date = CURRENT_TIMESTAMP WHERE create_date IS NULL;
UPDATE db_perf_table_stat SET modify_date = create_date WHERE modify_date IS NULL;

-- db_perf_index_stat
UPDATE db_perf_index_stat SET create_date = CURRENT_TIMESTAMP WHERE create_date IS NULL;
UPDATE db_perf_index_stat SET modify_date = create_date WHERE modify_date IS NULL;
```

## First release

There is no previous published release. See [CHANGELOG.md](CHANGELOG.md) for additions and [README.md](README.md) for complete installation.

Use QQQ 4.1.0-RC.11 or newer, Java 21, and PostgreSQL 13 or newer (16+ for generic plans). Include `db/liquibase/qbit-db-performance/db_performance.changelog.sql` once in your application's Liquibase changelog. Run migrations through the host deployment before collecting statistics; the qbit does not apply them automatically.

Preload and create `pg_stat_statements`, then grant `pg_read_all_stats` to the application's database role through your normal provisioning. Without the role the collector reports reduced visibility. Preserve existing rule and settings edits; seeding is insert-only.

Register the producer and a host scheduler. Grant `db_performance.view` and the narrower operator permissions appropriate to each role; ANALYZE and raw live text require separate grants. Existing deployments using an early scaffold's `db_perf.*` grants must use the actual `db_performance.*` names (or the configured permission base).

Collect twice to establish useful deltas. Inspect Setup for access and schedule status. UI hosts need the optional `qqq-middleware-javalin` dependency so the four endpoints register in the standard UI API. The help bundle version is filtered from the Maven project version during the build.
