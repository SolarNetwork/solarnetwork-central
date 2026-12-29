-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261230_A.sql

\i updates/NET-559-invoice-info-payments.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261230_A');
