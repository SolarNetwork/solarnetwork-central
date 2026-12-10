SELECT COUNT(*) FROM (WITH s AS (
SELECT s.stream_id, s.node_id, s.source_id, s.orig_stream_id
FROM solardatm.da_datm_meta_aliased s
WHERE s.node_id = ANY(?)
	AND s.source_id ~* ANY(ARRAY(SELECT solarcommon.ant_pattern_to_regexp(unnest(?))))
)
SELECT s.stream_id,
	datum.ts_start,
	datum.data_i,
	datum.data_a,
	datum.data_s,
	datum.data_t,
	datum.stat_i,
	datum.read_a
FROM s
INNER JOIN LATERAL (
		SELECT r.*
		FROM generate_series(
			  time_bucket(INTERVAL '1 hour', CAST(? AS TIMESTAMP WITH TIME ZONE) - INTERVAL '1 microsecond') + INTERVAL '1 hour'
			, CAST(? AS TIMESTAMP WITH TIME ZONE) - INTERVAL '1 microsecond'
			, INTERVAL '1 hour') AS h(ts_start)
		CROSS JOIN LATERAL solardatm.rollup_datm_for_time_span(s.orig_stream_id, h.ts_start, h.ts_start + INTERVAL '1 hour') r
	) datum ON datum.stream_id = s.orig_stream_id
) AS q
