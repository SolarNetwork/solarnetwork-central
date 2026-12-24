-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261224.sql

\i updates/NET-554-alias-stream-node-source.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261224');
