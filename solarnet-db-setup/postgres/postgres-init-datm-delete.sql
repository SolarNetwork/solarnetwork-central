/**
 * Delete datum rows matching a stream ID and a local date range.
 *
 * The time zones of each node are used to calculate absolute date ranges for each node. The whole
 * days and months of the range are found in local time and only then converted with the time zone,
 * so they do not depend on the session time zone.
 *
 * The whole hours of the range are those whose hourly rows lie wholly within it. Hourly rows start
 * on the hours of the session time zone, so in a stream time zone offset from it by part of an
 * hour, such as Asia/Kolkata from UTC, they do not start on the stream's hours.
 *
 * A range that holds no datum changes nothing, as when the same delete runs again. The aggregate
 * rows within it are then those computed from the datum around it, such as the hourly row that
 * reads up to a datum at its end, and only deleting datum marks hours stale to compute them again.
 *
 * The raw and hourly audit counts of the whole days are reset here, and the months of those days
 * marked stale for the monthly audit: stale processing recounts only the days and months at the
 * ends of the range, and only when the range held datum, and the audit leaves a day with no datum
 * or hourly rows as it is.
 *
 * @param sid the datum stream ID
 * @param ts_min the starting local date
 * @param ts_max the ending local date
 * @param tz the time zone of the stream
 */
CREATE OR REPLACE FUNCTION solardatm.delete_datm(
	sid			UUID,
	ts_min 		TIMESTAMP,
	ts_max 		TIMESTAMP,
	tz			TEXT
) RETURNS BIGINT LANGUAGE plpgsql VOLATILE AS $$
DECLARE
	start_date timestamp := COALESCE(ts_min, CURRENT_TIMESTAMP);
	end_date timestamp := COALESCE(ts_max, CURRENT_TIMESTAMP);
	total_count bigint := 0;
BEGIN
	-- a range that holds no datum changes nothing: the aggregate rows within it are then those
	-- computed from the datum around it, which nothing would compute again
	PERFORM 1
	FROM solardatm.da_datm d
	WHERE d.stream_id = sid
		AND d.ts >= ts_min AT TIME ZONE tz
		AND d.ts < ts_max AT TIME ZONE tz
	LIMIT 1;
	IF NOT FOUND THEN
		RETURN 0;
	END IF;

	WITH audit AS (
		-- datum_hourly_count and datum_15m_count too: the hourly rows of whole days are deleted
		-- below, with their 15 minute rows, and the audit of a day left with no hourly row changes
		-- neither
		UPDATE solardatm.aud_datm_daily d
		SET datum_count = 0, datum_hourly_count = 0, datum_daily_pres = FALSE, datum_15m_count = 0
		WHERE d.stream_id = sid
			-- whole days only; partial to be handled by stale processing
			AND d.ts_start >= CASE
				WHEN date_trunc('day', ts_min) = ts_min THEN ts_min AT TIME ZONE tz
				ELSE (date_trunc('day', ts_min) + interval '1 day') AT TIME ZONE tz
				END
			AND d.ts_start < date_trunc('day', ts_max) AT TIME ZONE tz
		RETURNING d.ts_start
	)
	, audit_monthly AS (
		-- the monthly audit of the months of those days, as nothing else recounts a month wholly
		-- within the range
		INSERT INTO solardatm.aud_stale_datm (stream_id, ts_start, aud_kind)
		SELECT DISTINCT sid, date_trunc('month', a.ts_start AT TIME ZONE tz) AT TIME ZONE tz, 'M'
		FROM audit a
		ON CONFLICT DO NOTHING
	)
	, hourly AS (
		DELETE FROM solardatm.agg_datm_hourly d
		WHERE d.stream_id = sid
			-- whole hours only, those that lie wholly within the range: hourly rows start on the
			-- hours of the session time zone, which are not the stream's when its zone is offset
			-- from the session's by part of an hour; partial to be handled by stale processing
			AND d.ts_start >= ts_min AT TIME ZONE tz
			AND d.ts_start <= (ts_max AT TIME ZONE tz) - interval '1 hour'
		RETURNING d.ts_start
	)
	, fifteen AS (
		-- the 15 minute rows of the hours deleted above, which are taken from the deleted rows
		-- because hourly rows start on the hours of the session time zone, not always the
		-- stream's; those of partial hours are handled by stale processing, with the hours
		DELETE FROM solardatm.agg_datm_15m d
		WHERE d.stream_id = sid
			AND d.ts_start >= (SELECT min(h.ts_start) FROM hourly h)
			AND d.ts_start < (SELECT max(h.ts_start) FROM hourly h) + interval '1 hour'
	)
	, daily AS (
		DELETE FROM solardatm.agg_datm_daily d
		WHERE d.stream_id = sid
			-- whole days only; partial to be handled by stale processing
			AND d.ts_start >= CASE
				WHEN date_trunc('day', ts_min) = ts_min THEN ts_min AT TIME ZONE tz
				ELSE (date_trunc('day', ts_min) + interval '1 day') AT TIME ZONE tz
				END
			AND d.ts_start < date_trunc('day', ts_max) AT TIME ZONE tz
	)
	, monthly AS (
		DELETE FROM solardatm.agg_datm_monthly d
		WHERE d.stream_id = sid
			-- whole months only; partial to be handled by stale processing
			AND d.ts_start >= CASE
				WHEN date_trunc('month', ts_min) = ts_min THEN ts_min AT TIME ZONE tz
				ELSE (date_trunc('month', ts_min) + interval '1 month') AT TIME ZONE tz
				END
			AND d.ts_start < date_trunc('month', ts_max) AT TIME ZONE tz
	)
	DELETE FROM solardatm.da_datm d
	WHERE d.stream_id = sid
		AND d.ts >= ts_min AT TIME ZONE tz
		AND d.ts < ts_max AT TIME ZONE tz;
	GET DIAGNOSTICS total_count = ROW_COUNT;

	IF total_count > 0 THEN
		-- mark remaining hourly aggregates as stale, so partial hours/days/months recalculated
		WITH dates AS (
			SELECT sid AS stream_id, ts_min AT TIME ZONE tz AS ts_start
			UNION ALL
			SELECT sid AS stream_id, ts_max AT TIME ZONE tz AS ts_start
		)
		INSERT INTO solardatm.agg_stale_datm (stream_id, ts_start, agg_kind)
		SELECT s.stream_id, s.ts_start, 'h' AS agg_kind
		FROM dates, solardatm.calc_stale_datm(dates.stream_id, dates.ts_start) s
		ON CONFLICT (agg_kind, stream_id, ts_start) DO NOTHING;
	END IF;

	--GET DIAGNOSTICS stale_count = ROW_COUNT;
	--RAISE NOTICE 'INSERTED % solardatm.agg_stale_datm rows after delete.', stale_count;

	RETURN total_count;
END
$$;

/**
 * Delete a datum row.
 *
 * Either the `sid` parameter OR both the `node` and `source` parameters must be
 * provided. If `sid` is provided then `node` and `source` are ignored.
 *
 * @param uid the user ID that owns the datum
 * @param ts_at the timestamp of the datum to delete
 * @param sid the stream ID of the datum to delete
 * @param node the node ID of the datum to delete, if no `sid` provided
 * @param source the soruce ID of the datum to delete, if no `sid` provided
 * @param track if TRUE then insert appropriate rows into the `solardatm.agg_stale_datm` table
 */
CREATE OR REPLACE FUNCTION solardatm.delete_datm(
	  uid			BIGINT
	, ts_at 		TIMESTAMP WITH TIME ZONE
	, sid			UUID DEFAULT NULL
	, node			BIGINT DEFAULT NULL
	, source		CHARACTER VARYING(64) DEFAULT NULL
	, track			BOOLEAN DEFAULT TRUE
) RETURNS TABLE(
		  stream_id 	UUID
		, ts 			TIMESTAMP WITH TIME ZONE
		, agg_kind 		CHARACTER
		, obj_id 		BIGINT
		, source_id 	CHARACTER VARYING(64)
		, kind 			CHARACTER
	) LANGUAGE plpgsql VOLATILE ROWS 1 AS $$
DECLARE
	resolved_sid UUID;
BEGIN
	ts := ts_at;
	agg_kind := '0';
	kind := 'n';

	-- if node and source IDs provided, look up stream ID
	IF node IS NOT NULL AND source IS NOT NULL AND sid IS NULL THEN
		obj_id := node;
		source_id := source;
		SELECT m.stream_id
		FROM solardatm.da_datm_meta m
		INNER JOIN solaruser.user_node un ON un.node_id = m.node_id AND un.user_id = uid
		WHERE m.node_id = node AND m.source_id = source
		INTO stream_id;
	ELSIF sid IS NOT NULL THEN
		stream_id := sid;
		SELECT m.node_id, m.source_id
		FROM solardatm.da_datm_meta m
		INNER JOIN solaruser.user_node un ON un.node_id = m.node_id AND un.user_id = uid
		WHERE m.stream_id = sid
		INTO obj_id, source_id;
	ELSE
		RAISE EXCEPTION 'No identifier provided.'
		USING ERRCODE = 'invalid_parameter_value',
			SCHEMA = 'solardatm',
			TABLE = 'da_datm',
			HINT = 'Either a stream ID or both node and source IDs must be provided.';
	END IF;

	IF FOUND THEN
		resolved_sid := stream_id; -- to avoid ambiguous ref below
		DELETE FROM solardatm.da_datm d
		WHERE d.stream_id = resolved_sid AND d.ts = ts_at;

		IF FOUND THEN
			RETURN NEXT;
			IF track THEN
				-- mark hourly aggregate as stale with resolved stream ID
				INSERT INTO solardatm.agg_stale_datm (stream_id, ts_start, agg_kind)
				SELECT s.stream_id, s.ts_start, 'h' AS agg_kind
				FROM solardatm.calc_stale_datm(resolved_sid, ts) s
				ON CONFLICT DO NOTHING;
			END IF;
		END IF;
	END IF;

	RETURN;
END
$$;
