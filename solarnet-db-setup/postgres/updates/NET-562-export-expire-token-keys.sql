/**
 * Add foreign keys from the security token that a datum export or a datum expire policy was last
 * saved with, so the token can not be deleted while they need it. Without its token, an export
 * exports nothing and an expire policy deletes nothing, until they are saved again.
 *
 * Nothing stops working without the token of a data, output, or destination configuration of an
 * export, so those tokens can be deleted.
 *
 * This fails if the token of an export or policy was deleted already. This query finds them:
 *
 *     SELECT 'export' AS kind, c.user_id, c.id, c.cname
 *     FROM solaruser.user_export_datum_conf c
 *     WHERE c.auth_token IS NOT NULL AND NOT EXISTS (
 *         SELECT 1 FROM solaruser.user_auth_token t WHERE t.auth_token = c.auth_token)
 *     UNION ALL
 *     SELECT 'expire', c.user_id, c.id, c.cname
 *     FROM solaruser.user_expire_data_conf c
 *     WHERE c.auth_token IS NOT NULL AND NOT EXISTS (
 *         SELECT 1 FROM solaruser.user_auth_token t WHERE t.auth_token = c.auth_token);
 *
 * Do NOT set their auth_token to NULL, as that removes the limits of the token's security policy.
 */

ALTER TABLE solaruser.user_export_datum_conf
	ADD CONSTRAINT user_export_datum_conf_token_fk FOREIGN KEY (auth_token)
		REFERENCES solaruser.user_auth_token (auth_token) MATCH SIMPLE
		ON UPDATE NO ACTION ON DELETE NO ACTION;

ALTER TABLE solaruser.user_expire_data_conf
	ADD CONSTRAINT user_expire_data_conf_token_fk FOREIGN KEY (auth_token)
		REFERENCES solaruser.user_auth_token (auth_token) MATCH SIMPLE
		ON UPDATE NO ACTION ON DELETE NO ACTION;
