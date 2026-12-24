DELETE FROM solardatm.da_datm_alias da
USING solaruser.user_node un
WHERE da.alias_node_id = un.node_id
AND un.user_id = ?
AND da.source_id ~ solarcommon.ant_pattern_to_regexp(?)
