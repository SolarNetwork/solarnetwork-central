-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261230_C.sql

\i updates/NET-561-datum-input-tokens.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261230_C');
