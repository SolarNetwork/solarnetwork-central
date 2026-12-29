-- Run this script from the parent directory, e.g. psql -f migrations/migrate-20261230_B.sql

\i updates/NET-560-remove-add-payment.sql

SELECT svalue FROM solarcommon.db_migration_set_tag('20261230_B');
