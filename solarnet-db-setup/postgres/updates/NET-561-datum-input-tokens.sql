/**
 * Add an auth_token column to the datum input credential, transform, and endpoint tables, to
 * hold the ID of the security token that last saved a configuration, if any. A token with a
 * restricted security policy can change only the configurations it saved itself. The datum
 * posted to an endpoint are restricted to what the security policy of its token allows at the
 * time they are posted.
 *
 * The token of an endpoint can not be deleted, because the endpoint would refuse all posts without
 * it. Nothing stops working without the token of a credential or transform, so those tokens can be
 * deleted.
 *
 * Existing configurations are not associated with any token, and so are not restricted, and
 * can be changed only by the user and by tokens without restrictions.
 */

ALTER TABLE solardin.din_credential
	ADD COLUMN auth_token TEXT;

ALTER TABLE solardin.din_xform
	ADD COLUMN auth_token TEXT;

ALTER TABLE solardin.din_endpoint
	ADD COLUMN auth_token TEXT,
	ADD CONSTRAINT din_endpoint_token_fk FOREIGN KEY (auth_token)
		REFERENCES solaruser.user_auth_token (auth_token) MATCH SIMPLE
		ON UPDATE NO ACTION ON DELETE NO ACTION;
