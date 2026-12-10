WITH rs AS (
SELECT s.stream_id
, CASE
	WHEN array_position(?, s.node_id) IS NOT NULL THEN ?
	ELSE s.node_id
	END AS node_id
, COALESCE(array_position(?, s.node_id), 0) AS obj_rank
, CASE
	WHEN array_position(?, s.source_id::TEXT) IS NOT NULL THEN ?
	ELSE s.source_id
	END AS source_id
, COALESCE(array_position(?, s.source_id::TEXT), 0) AS source_rank
, s.names_i
, s.names_a
, s.node_id AS rnode_id
, s.source_id AS rsource_id, s.orig_stream_id
FROM solardatm.da_datm_meta_aliased s
WHERE s.node_id = ANY(?)
	AND s.source_id ~* ANY(ARRAY(SELECT solarcommon.ant_pattern_to_regexp(unnest(?))))
)
, s AS (
	SELECT solardatm.virutal_stream_id(node_id, source_id) AS vstream_id
	, *
	FROM rs
)
, vs AS (
	SELECT DISTINCT ON (vstream_id) vstream_id, node_id, source_id
	FROM s
)
, d AS (
SELECT s.vstream_id AS stream_id,
	s.obj_rank,
	s.source_rank,
	s.names_i,
	s.names_a,
	s.rnode_id,
	s.rsource_id,
	datum.ts_start AS ts,
	ci.data_i,
	ca.data_a,
	-- status: the more frequent of the two, which for two different values is the one that sorts first
	CASE WHEN a.data_s IS NOT NULL OR b.data_s IS NOT NULL THEN (
		SELECT array_agg(LEAST(x.sa, x.sb) ORDER BY x.idx)
		FROM unnest(a.data_s, b.data_s) WITH ORDINALITY AS x(sa, sb, idx)
		) END AS data_s,
	CASE WHEN a.data_t IS NOT NULL OR b.data_t IS NOT NULL THEN (
		SELECT array_agg(DISTINCT t.val)
		FROM unnest(a.data_t || b.data_t) AS t(val)
		) END AS data_t,
	ci.stat_i,
	ca.read_a
FROM s
INNER JOIN LATERAL (
		SELECT r.ts_start, r.ts, r.next_ts, r.data_i, r.data_a, r.data_s, r.data_t, r.stat_i, r.read_a, r.next_data_i, r.next_data_a, r.next_data_s, r.next_data_t, r.next_stat_i, r.next_read_a
		FROM (
			SELECT d.ts_start AS ts
				, time_bucket(INTERVAL '30 minutes', d.ts_start) AS ts_start
				, d.data_i, d.data_a, d.data_s, d.data_t, d.stat_i, d.read_a
				, lag(time_bucket(INTERVAL '30 minutes', d.ts_start)) OVER w AS prev_ts_start
				, lead(d.ts_start) OVER w AS next_ts
				, lead(d.data_i) OVER w AS next_data_i
				, lead(d.data_a) OVER w AS next_data_a
				, lead(d.data_s) OVER w AS next_data_s
				, lead(d.data_t) OVER w AS next_data_t
				, lead(d.stat_i) OVER w AS next_stat_i
				, lead(d.read_a) OVER w AS next_read_a
			FROM (
				SELECT d.*
				FROM solardatm.agg_datm_15m d
				WHERE d.stream_id = s.orig_stream_id
					-- the 15 minute rows of the half hours that start in the date range
					AND d.ts_start >= time_bucket(INTERVAL '30 minutes', CAST(? AS TIMESTAMP WITH TIME ZONE) - INTERVAL '1 microsecond') + INTERVAL '30 minutes'
					AND d.ts_start < time_bucket(INTERVAL '30 minutes', CAST(? AS TIMESTAMP WITH TIME ZONE) - INTERVAL '1 microsecond') + INTERVAL '30 minutes'
				ORDER BY d.ts_start
			) d
			WINDOW w AS (ORDER BY d.ts_start)
		) r
		-- one row per half hour: its first 15 minute row, with the row after it
		WHERE r.prev_ts_start IS DISTINCT FROM r.ts_start
	) datum ON TRUE
-- a: the half hour's first 15 minute row, if there is one
CROSS JOIN LATERAL (
	SELECT CASE WHEN datum.ts = datum.ts_start THEN datum.data_i END AS data_i
		, CASE WHEN datum.ts = datum.ts_start THEN datum.data_a END AS data_a
		, CASE WHEN datum.ts = datum.ts_start THEN datum.data_s END AS data_s
		, CASE WHEN datum.ts = datum.ts_start THEN datum.data_t END AS data_t
		, CASE WHEN datum.ts = datum.ts_start THEN datum.stat_i END AS stat_i
		, CASE WHEN datum.ts = datum.ts_start THEN datum.read_a END AS read_a
) a
-- b: the half hour's second 15 minute row, if there is one
CROSS JOIN LATERAL (
	SELECT CASE WHEN datum.ts > datum.ts_start THEN datum.data_i WHEN datum.next_ts = datum.ts_start + INTERVAL '15 minutes' THEN datum.next_data_i END AS data_i
		, CASE WHEN datum.ts > datum.ts_start THEN datum.data_a WHEN datum.next_ts = datum.ts_start + INTERVAL '15 minutes' THEN datum.next_data_a END AS data_a
		, CASE WHEN datum.ts > datum.ts_start THEN datum.data_s WHEN datum.next_ts = datum.ts_start + INTERVAL '15 minutes' THEN datum.next_data_s END AS data_s
		, CASE WHEN datum.ts > datum.ts_start THEN datum.data_t WHEN datum.next_ts = datum.ts_start + INTERVAL '15 minutes' THEN datum.next_data_t END AS data_t
		, CASE WHEN datum.ts > datum.ts_start THEN datum.stat_i WHEN datum.next_ts = datum.ts_start + INTERVAL '15 minutes' THEN datum.next_stat_i END AS stat_i
		, CASE WHEN datum.ts > datum.ts_start THEN datum.read_a WHEN datum.next_ts = datum.ts_start + INTERVAL '15 minutes' THEN datum.next_read_a END AS read_a
) b
-- averages weighted by count, counts added, minimum and maximum of both
CROSS JOIN LATERAL (
	SELECT vec_trim_scale(array_agg(
			COALESCE(x.ai * a.stat_i[x.idx][1] + x.bi * b.stat_i[x.idx][1]
				, x.ai * a.stat_i[x.idx][1], x.bi * b.stat_i[x.idx][1])
			/ COALESCE(a.stat_i[x.idx][1] + b.stat_i[x.idx][1], a.stat_i[x.idx][1], b.stat_i[x.idx][1])
			ORDER BY x.idx)) AS data_i
		, array_agg(ARRAY[
			  COALESCE(a.stat_i[x.idx][1] + b.stat_i[x.idx][1], a.stat_i[x.idx][1], b.stat_i[x.idx][1])
			, LEAST(b.stat_i[x.idx][2], a.stat_i[x.idx][2])
			, GREATEST(b.stat_i[x.idx][3], a.stat_i[x.idx][3])
			] ORDER BY x.idx) AS stat_i
	FROM unnest(a.data_i, b.data_i) WITH ORDINALITY AS x(ai, bi, idx)
	WHERE datum.ts_start IS NOT NULL
) ci
-- differences added; readings start at the first row with one and end at the last
CROSS JOIN LATERAL (
	SELECT vec_trim_scale(array_agg(COALESCE(x.aa + x.ba, x.aa, x.ba) ORDER BY x.idx)) AS data_a
		, array_agg(ARRAY[
			  COALESCE(a.read_a[x.idx][1] + b.read_a[x.idx][1], a.read_a[x.idx][1], b.read_a[x.idx][1])
			, CASE WHEN x.aa IS NULL AND x.ba IS NOT NULL
				THEN COALESCE(b.read_a[x.idx][2], a.read_a[x.idx][2])
				ELSE COALESCE(a.read_a[x.idx][2], b.read_a[x.idx][2]) END
			, CASE WHEN x.ba IS NULL AND x.aa IS NOT NULL
				THEN COALESCE(a.read_a[x.idx][3], b.read_a[x.idx][3])
				ELSE COALESCE(b.read_a[x.idx][3], a.read_a[x.idx][3]) END
			] ORDER BY x.idx) AS read_a
	FROM unnest(a.data_a, b.data_a) WITH ORDINALITY AS x(aa, ba, idx)
	WHERE datum.ts_start IS NOT NULL
) ca
)
, wi AS (
	SELECT
		  d.stream_id
		, d.ts
		, p.val
		, rank() OVER slot as prank
		, d.names_i[p.idx] AS pname
		, d.stat_i[p.idx][1] AS cnt
		, SUM(d.stat_i[p.idx][1]) OVER slot AS tot_cnt
	FROM d
	INNER JOIN unnest(d.data_i) WITH ORDINALITY AS p(val, idx) ON TRUE
	WHERE p.val IS NOT NULL
	WINDOW slot AS (PARTITION BY d.stream_id, d.ts, d.names_i[p.idx] ORDER BY d.obj_rank, d.source_rank RANGE BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)
	ORDER BY d.stream_id, d.ts, d.names_i[p.idx], d.obj_rank, d.source_rank
)
, di AS (
	SELECT
		  stream_id
		, ts
		, pname
		, to_char(SUM(val), 'FM999999999999999999990.999999999')::NUMERIC AS val
		, SUM(cnt) AS cnt
	FROM wi
	GROUP BY stream_id, ts, pname
	ORDER BY stream_id, ts, pname
)
, di_ary AS (
	SELECT
		  stream_id
		, ts
		, array_agg(val ORDER BY pname) AS data_i
		, array_agg(pname ORDER BY pname) AS names_i
	FROM di
	GROUP BY stream_id, ts
	ORDER BY stream_id, ts
)
, wa AS (
	SELECT
		  d.stream_id
		, d.ts
		, p.val
		, rank() OVER slot as prank
		, d.names_a[p.idx] AS pname 
		, d.read_a[p.idx][1] AS rdiff
		, first_value(d.read_a[p.idx][2]) OVER slot AS rstart
		, last_value(d.read_a[p.idx][3]) OVER slot AS rend
	FROM d
	INNER JOIN unnest(d.data_a) WITH ORDINALITY AS p(val, idx) ON TRUE
	WHERE p.val IS NOT NULL
	WINDOW slot AS (PARTITION BY d.stream_id, d.ts, d.names_a[p.idx] ORDER BY d.obj_rank, d.source_rank RANGE BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)
	ORDER BY d.stream_id, d.ts, d.names_a[p.idx], d.obj_rank, d.source_rank
)
, da AS (
	SELECT
		  stream_id
		, ts
		, pname
		, to_char(SUM(val), 'FM999999999999999999990.999999999')::NUMERIC AS val
		, to_char(SUM(rdiff), 'FM999999999999999999990.999999999')::NUMERIC AS rdiff
	FROM wa
	GROUP BY stream_id, ts, pname
	ORDER BY stream_id, ts, pname
)
, da_ary AS (
	SELECT
		  stream_id
		, ts
		, array_agg(val ORDER BY pname) AS data_a
		, array_agg(
			ARRAY[rdiff, NULL, NULL] ORDER BY pname
		) AS read_a
		, array_agg(pname ORDER BY pname) AS names_a
	FROM da
	GROUP BY stream_id, ts
	ORDER BY stream_id, ts
)
, datum AS (
	SELECT
		  COALESCE(di_ary.stream_id, da_ary.stream_id) AS stream_id
		, COALESCE(di_ary.ts, da_ary.ts) AS ts_start
		, di_ary.data_i
		, da_ary.data_a
		, NULL::BIGINT[] AS data_s
		, NULL::TEXT[] AS data_t
		, NULL::BIGINT[][] AS stat_i
		, da_ary.read_a
		, di_ary.names_i
		, da_ary.names_a
	FROM di_ary
	FULL OUTER JOIN da_ary ON da_ary.stream_id = di_ary.stream_id AND da_ary.ts = di_ary.ts
)
, dc AS (
	SELECT
		  stream_id
		, ts
		, array_agg(rnode_id ORDER BY rnode_id, rsource_id) AS rnode_ids
		, array_agg(rsource_id::TEXT ORDER BY rnode_id, rsource_id) AS rsource_ids
	FROM d
	WHERE num_nonnulls(VARIADIC d.data_i) > 0
		OR num_nonnulls(VARIADIC d.data_a) > 0
	GROUP BY stream_id, ts
)
SELECT datum.*, vs.node_id, vs.source_id, dc.rnode_ids, dc.rsource_ids
FROM datum
FULL OUTER JOIN dc ON dc.stream_id = datum.stream_id AND dc.ts = datum.ts_start
INNER JOIN vs ON vs.vstream_id = datum.stream_id
ORDER BY stream_id, ts_start
