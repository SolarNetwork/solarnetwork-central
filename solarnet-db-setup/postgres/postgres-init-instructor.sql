CREATE SEQUENCE solarnet.instruction_seq;

CREATE TYPE solarnet.instruction_delivery_state AS ENUM
	('Unknown', 'Queued', 'Queuing', 'Received', 'Executing', 'Declined', 'Completed');

CREATE TABLE solarnet.sn_node_instruction (
	id				BIGINT NOT NULL DEFAULT nextval('solarnet.instruction_seq'),
	created			TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
	modified		TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
	node_id			BIGINT NOT NULL,
	topic			CHARACTER VARYING(128) NOT NULL,
	instr_date		TIMESTAMP WITH TIME ZONE NOT NULL,
	deliver_state	solarnet.instruction_delivery_state NOT NULL,
	expire_date		TIMESTAMP WITH TIME ZONE,
	jresult_params	json,
	CONSTRAINT sn_node_instruction_pkey PRIMARY KEY (id),
	CONSTRAINT sn_node_instruction_node_fk
		FOREIGN KEY (node_id) REFERENCES solarnet.sn_node (node_id)
		ON UPDATE NO ACTION ON DELETE NO ACTION
);

CREATE INDEX sn_node_instruction_node_idx ON solarnet.sn_node_instruction
	(node_id, deliver_state, instr_date);

CREATE INDEX sn_node_instruction_exp_idx ON solarnet.sn_node_instruction
	(expire_date) WHERE deliver_state NOT IN (
		  'Declined'::solarnet.instruction_delivery_state
		, 'Completed'::solarnet.instruction_delivery_state);

CREATE TABLE solarnet.sn_node_instruction_param (
	instr_id		BIGINT NOT NULL,
	idx				INTEGER NOT NULL,
	pname			CHARACTER VARYING(256) NOT NULL,
	pvalue			CHARACTER VARYING(256) NOT NULL,
	CONSTRAINT sn_node_instruction_param_pkey PRIMARY KEY (instr_id, idx),
	CONSTRAINT sn_node_instruction_param_sn_node_instruction_fk
		FOREIGN KEY (instr_id) REFERENCES solarnet.sn_node_instruction (id)
		ON UPDATE NO ACTION ON DELETE CASCADE
);


/**
 * Instruction view with request parameters as a JSON array.
 *
 * The `jparams` column contains a JSON array of instruction parameters
 * in index order, modelled as JSON objects like {"name":"value"}.
 */
CREATE OR REPLACE VIEW solarnet.sn_instruction_view AS
SELECT i.id
    , i.created
    , i.modified
    , i.node_id
    , i.topic
    , i.instr_date
    , i.deliver_state
    , i.expire_date
    , COALESCE(
        (SELECT jsonb_agg(jsonb_build_object('name', ip.pname, 'value', ip.pvalue) ORDER BY ip.idx)
           FROM solarnet.sn_node_instruction_param ip
          WHERE ip.instr_id = i.id),
        '[]'::jsonb
    ) AS jparams
    , i.jresult_params
FROM solarnet.sn_node_instruction i;


/**
 * Instruction view with request parameters as a JSON object.
 *
 * The `jparams` column contains a JSON object of instruction parameters
 * with duplicate parameter names concatenated into a single value.
 */
CREATE OR REPLACE VIEW solarnet.sn_instruction_obj AS
SELECT i.id
    , i.created
    , i.modified
    , i.node_id
    , i.topic
    , i.instr_date
    , i.deliver_state
    , i.expire_date
    , COALESCE(
        (SELECT jsonb_object_agg(p.pname, p.pvalue)
           FROM (
                SELECT ip.pname, string_agg(ip.pvalue, '' ORDER BY ip.idx) AS pvalue
                  FROM solarnet.sn_node_instruction_param ip
                 WHERE ip.instr_id = i.id
                 GROUP BY ip.pname
           ) p),
        '{}'::jsonb
    ) AS jparams
    , i.jresult_params
FROM solarnet.sn_node_instruction i;


/**************************************************************************************************
 * FUNCTION solarnet.purge_completed_instructions(timestamp with time zone)
 *
 * Delete instructions that have reached the Declined or Completed state, and whose
 * instruction date is older than the given date.
 *
 * @param older_date The maximum date to delete instructions for.
 * @return The number of instructions deleted.
 */
CREATE OR REPLACE FUNCTION solarnet.purge_completed_instructions(older_date timestamp with time zone)
  RETURNS BIGINT AS
$BODY$
DECLARE
	num_rows BIGINT := 0;
BEGIN
	DELETE FROM solarnet.sn_node_instruction
	WHERE instr_date < older_date
		AND deliver_state IN (
			'Declined'::solarnet.instruction_delivery_state,
			'Completed'::solarnet.instruction_delivery_state);
	GET DIAGNOSTICS num_rows = ROW_COUNT;
	RETURN num_rows;
END;$BODY$
  LANGUAGE plpgsql VOLATILE;

/**************************************************************************************************
 * FUNCTION solarnet.purge_incomplete_instructions(timestamp with time zone)
 *
 * Delete instructions regardless of state, whose instruction date is older than the given date.
 *
 * @param older_date The maximum date to delete instructions for.
 * @return The number of instructions deleted.
 */
CREATE OR REPLACE FUNCTION solarnet.purge_incomplete_instructions(older_date timestamp with time zone)
  RETURNS BIGINT LANGUAGE plpgsql VOLATILE AS
$$
DECLARE
	num_rows BIGINT := 0;
BEGIN
	DELETE FROM solarnet.sn_node_instruction
	WHERE instr_date < older_date;
	GET DIAGNOSTICS num_rows = ROW_COUNT;
	RETURN num_rows;
END
$$;
