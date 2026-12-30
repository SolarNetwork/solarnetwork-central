-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261230_D.sql

\i updates/NET-562-export-expire-token-keys.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261230_D');
