-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261128.sql

\i updates/NET-550-delete-datm-whole-hours.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261128');
