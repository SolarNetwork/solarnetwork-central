WITH s AS (
SELECT s.stream_id, s.node_id, s.source_id, s.orig_stream_id
FROM solardatm.da_datm_meta_aliased s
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
		AND d.ts_start >= time_bucket(INTERVAL '30 minutes', CAST(? AS TIMESTAMP WITH TIME ZONE) - INTERVAL '1 microsecond') + INTERVAL '30 minutes'
		AND d.ts_start < time_bucket(INTERVAL '30 minutes', CAST(? AS TIMESTAMP WITH TIME ZONE) - INTERVAL '1 microsecond') + INTERVAL '30 minutes'
) datum ON TRUE
