-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261130.sql

\i updates/NET-546-rollup-datm-slots-stream.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261130');
