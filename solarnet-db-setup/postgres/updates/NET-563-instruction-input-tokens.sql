/**
 * Add an auth_token column to the instruction input credential, request and response transform, and
 * endpoint tables, to hold the ID of the security token that last saved a configuration, if any. A
 * token with a restricted security policy can change only the configurations it saved itself. The
 * instructions posted to an endpoint, and the user metadata its transforms are given, are
 * restricted to what the security policy of its token allows at the time they are posted.
 *
 * The token of an endpoint can not be deleted, because the endpoint would refuse all posts without
 * it. Nothing stops working without the token of a credential or transform, so those tokens can be
 * deleted.
 *
 * Existing configurations are not associated with any token, and so are not restricted, and
 * can be changed only by the user and by tokens without restrictions.
 */

ALTER TABLE solardin.inin_credential
	ADD COLUMN auth_token TEXT;

ALTER TABLE solardin.inin_req_xform
	ADD COLUMN auth_token TEXT;

ALTER TABLE solardin.inin_res_xform
	ADD COLUMN auth_token TEXT;

ALTER TABLE solardin.inin_endpoint
	ADD COLUMN auth_token TEXT,
	ADD CONSTRAINT inin_endpoint_token_fk FOREIGN KEY (auth_token)
		REFERENCES solaruser.user_auth_token (auth_token) MATCH SIMPLE
		ON UPDATE NO ACTION ON DELETE NO ACTION;
