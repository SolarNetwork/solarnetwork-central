/**
 * Add an auth_token column to the datum export data, destination, and output configuration
 * tables, to hold the ID of the security token that last saved a configuration, if any. A
 * token with a restricted security policy can change only the configurations it saved itself.
 *
 * Existing configurations are not associated with any token, and so can be changed only by
 * the user and by tokens without restrictions.
 */

ALTER TABLE solaruser.user_export_data_conf
	ADD COLUMN auth_token TEXT;

ALTER TABLE solaruser.user_export_dest_conf
	ADD COLUMN auth_token TEXT;

ALTER TABLE solaruser.user_export_outp_conf
	ADD COLUMN auth_token TEXT;
