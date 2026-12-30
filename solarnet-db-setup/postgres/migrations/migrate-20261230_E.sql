-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261230_E.sql

\i updates/NET-563-instruction-input-tokens.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261230_E');
