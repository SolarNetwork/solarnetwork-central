-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261231_B.sql

\i updates/NET-566-cloud-datum-stream-tokens.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261231_B');
