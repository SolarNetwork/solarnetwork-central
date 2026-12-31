/**
 * Add an auth_token column to the cloud datum stream table, to hold the ID of the security token
 * that last saved a datum stream, if any. A token with a restricted security policy can change only
 * the datum streams it saved itself, and the mappings used only by those. A datum stream, and the
 * expressions of the mapping it uses, are restricted to what the security policy of its token allows
 * each time the datum stream is used.
 *
 * The token of a datum stream can not be deleted, because no more datum would be collected without
 * it.
 *
 * Existing datum streams are not associated with any token, and so are not restricted, and
 * can be changed only by the user and by tokens without restrictions.
 */

ALTER TABLE solardin.cin_datum_stream
	ADD COLUMN auth_token TEXT,
	ADD CONSTRAINT cin_datum_stream_token_fk FOREIGN KEY (auth_token)
		REFERENCES solaruser.user_auth_token (auth_token) MATCH SIMPLE
		ON UPDATE NO ACTION ON DELETE NO ACTION;
