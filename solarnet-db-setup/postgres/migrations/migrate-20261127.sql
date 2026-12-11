-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261127.sql

\i updates/NET-549-delete-datm-audit-local-bounds.sql
\i updates/NET-549-delete-datm-by-id-stale.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261127');
