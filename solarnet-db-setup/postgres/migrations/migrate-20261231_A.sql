-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261231_A.sql

\i updates/NET-565-c2c-control-name-search-support.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261231_A');
