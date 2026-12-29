-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261230.sql

\i updates/NET-558-account-language-length.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261230');
