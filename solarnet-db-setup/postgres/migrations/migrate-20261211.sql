-- Run this script from the parent directory, in one transaction, e.g.
-- psql -1 -v ON_ERROR_STOP=1 -f migrations/migrate-20261211.sql

\i updates/NET-540-audit-datm-15m.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261211');
