SELECT da.stream_id, da.created, da.modified
	, da.node_id, da.source_id
	, da.alias_node_id, da.alias_source_id
FROM solardatm.da_datm_alias da
WHERE (
	da.alias_node_id = ANY(?)
	OR da.node_id = ANY(?)
)
AND (
	da.alias_source_id ~ ANY(solarcommon.ant_patterns_to_regexps(?))
	OR da.source_id ~ ANY(solarcommon.ant_patterns_to_regexps(?))
)
ORDER BY da.node_id, da.source_id, da.alias_node_id, da.alias_source_id
