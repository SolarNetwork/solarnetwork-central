-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261227.sql

\i updates/NET-555-expire-policy-token.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261227');
