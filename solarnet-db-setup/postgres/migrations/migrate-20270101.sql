-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20270101.sql

\i updates/NET-567-oscp-next-task-date.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20270101');
