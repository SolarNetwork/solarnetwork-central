-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261228.sql

\i updates/NET-556-export-task-configuration.sql
\i updates/NET-557-export-configuration-tokens.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261228');
