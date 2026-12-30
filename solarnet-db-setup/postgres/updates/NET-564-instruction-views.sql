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
