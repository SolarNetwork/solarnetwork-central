-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261231.sql

\i updates/NET-564-instruction-views.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261231');
