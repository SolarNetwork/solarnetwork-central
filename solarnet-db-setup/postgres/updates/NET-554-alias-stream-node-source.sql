/* ============================================================================
 * NET-554: refuse a datum stream alias with the node and source ID of a node datum stream
 *
 * The node and source ID of an alias must be unique among both aliases and streams, because
 * they are used to find either. A stream could not be saved with the IDs of an alias, but an
 * alias could be saved with the IDs of a stream. The stream was then blocked: any update of its
 * metadata, including adding a new datum property, failed in da_datm_meta_node_source_checker.
 *
 * Existing aliases are not checked or changed. This query lists the ones that have the IDs of a
 * stream, which must be changed or deleted before the stream can be updated again:
 *
 *     SELECT a.stream_id AS alias_id, a.alias_node_id, a.alias_source_id, m.stream_id
 *     FROM solardatm.da_datm_alias a
 *     INNER JOIN solardatm.da_datm_meta m ON m.node_id = a.alias_node_id
 *         AND m.source_id = a.alias_source_id;
 * ============================================================================
 */

/**
 * Disallow saving a datum stream alias with the node/source combo of a node datum stream.
 */
CREATE OR REPLACE FUNCTION solardatm.da_datm_alias_validate_node_source()
	RETURNS "trigger"  LANGUAGE 'plpgsql' VOLATILE AS $$
BEGIN
	IF EXISTS (
			SELECT 1 FROM solardatm.da_datm_meta
			WHERE node_id = NEW.alias_node_id AND source_id = NEW.alias_source_id
		) THEN
		RAISE EXCEPTION 'Node % source "%" already exists as a datum stream.', NEW.alias_node_id, NEW.alias_source_id
		USING ERRCODE = 'unique_violation',
			SCHEMA = 'solardatm',
			TABLE = 'da_datm_alias',
			HINT = 'Use a different alias node/source combination.';
	END IF;
	RETURN NEW;
END;
$$;

CREATE TRIGGER da_datm_alias_node_source_checker
    BEFORE INSERT OR UPDATE OF alias_node_id, alias_source_id
    ON solardatm.da_datm_alias
    FOR EACH ROW
    EXECUTE PROCEDURE solardatm.da_datm_alias_validate_node_source();
