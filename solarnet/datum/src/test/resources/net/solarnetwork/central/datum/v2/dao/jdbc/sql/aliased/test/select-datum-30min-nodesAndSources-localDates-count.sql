WITH s AS (
SELECT s.stream_id, s.node_id, s.source_id, COALESCE(l.time_zone, 'UTC') AS time_zone, s.orig_stream_id
FROM solardatm.da_datm_meta_aliased s
LEFT OUTER JOIN solarnet.sn_node n ON n.node_id = s.orig_node_id
LEFT OUTER JOIN solarnet.sn_loc l ON l.id = n.loc_id
WHERE s.node_id = ANY(?)
	AND s.source_id ~* ANY(ARRAY(SELECT solarcommon.ant_pattern_to_regexp(unnest(?))))
)
SELECT SUM(datum.dcount) AS dcount
FROM s
INNER JOIN LATERAL (
	-- the half hours of each stream, counted from the primary key without combining them
	SELECT COUNT(DISTINCT time_bucket(INTERVAL '30 minutes', d.ts_start)) AS dcount
	FROM solardatm.agg_datm_15m d
	WHERE d.stream_id = s.orig_stream_id
		-- the 15 minute rows of the half hours that start in the date range
		AND d.ts_start >= time_bucket(INTERVAL '30 minutes', (? AT TIME ZONE s.time_zone) - INTERVAL '1 microsecond') + INTERVAL '30 minutes'
		AND d.ts_start < time_bucket(INTERVAL '30 minutes', (? AT TIME ZONE s.time_zone) - INTERVAL '1 microsecond') + INTERVAL '30 minutes'
) datum ON TRUE
