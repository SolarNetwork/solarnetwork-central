/**
 * Add an auth_token column to solaruser.user_expire_data_conf, to hold the ID of the
 * security token that last saved a datum expire policy, if any. The datum deleted by
 * the policy are restricted to what the security policy of that token allows at the
 * time they are deleted.
 *
 * Existing policies are not associated with any token, and so are not restricted.
 */

ALTER TABLE solaruser.user_expire_data_conf
	ADD COLUMN auth_token TEXT;
