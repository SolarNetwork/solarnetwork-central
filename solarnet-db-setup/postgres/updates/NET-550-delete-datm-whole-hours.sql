/* ============================================================================
 * NET-550: delete the hourly rows of exactly the whole hours of the range in
 * `solardatm.delete_datm(UUID, TIMESTAMP, TIMESTAMP, TEXT)`, when the stream's time zone is offset
 * from the session time zone by part of an hour, and change nothing when the range holds no
 * datum.
 *
 * The function, which the user datum delete API runs, deletes the datum of a local date range and
 * the hourly, 15 minute, daily and monthly rows of its whole hours, days and months, then marks the
 * hours at its ends stale when it deleted datum, so that stale processing computes the hours the
 * range covers in part again.
 *
 * Hourly rows start on the hours of the session time zone, which is the app's, not the stream's.
 * The hourly delete took its bounds from the local hours of the range's ends instead, and in a zone
 * offset from the session's by part of an hour, such as Asia/Kolkata (+05:30) or Asia/Kathmandu
 * (+05:45) from UTC, those fall 30 or 45 minutes into a session hour:
 *
 * - The start was `date_trunc('hour', ts_min) AT TIME ZONE tz + interval '1 hour'`, which is after
 *   the start of the first session hour that lies wholly within the range, so that hour was not
 *   deleted. Nor was it marked stale: the stale marking at the start of the range marks the hour
 *   that holds the start, the one before. Its hourly row and its 15 minute rows kept the values of
 *   the deleted datum for good, and queries returned them. From a UTC session, deleting
 *   2025-03-20 to 2025-03-22 local of an Asia/Kolkata stream with a datum every 20 minutes left the
 *   hourly row at 2025-03-19 19:00Z and three 15 minute rows, with no datum.
 * - The end was before `date_trunc('hour', ts_max) AT TIME ZONE tz`, which deleted the session hour
 *   that holds the end of the range, though the datum after the end are kept. When the range held
 *   datum, the stale marking at its end computes that hour again. When it held none, as when the
 *   same delete runs twice, nothing is marked stale, and the hour lost its hourly and 15 minute
 *   rows for good.
 *
 * The hourly rows deleted are now those that lie wholly within the range, whatever hours they start
 * on: from `ts_min AT TIME ZONE tz`, and ending by `ts_max AT TIME ZONE tz`. In zones on whole
 * hours these are the hours deleted before, except that a range that starts on the hour now
 * deletes its first hour itself, where stale processing removed it before. The 15 minute rows
 * deleted are still those of the hourly rows deleted.
 *
 * A range that holds no datum, as when the same delete runs again, now changes nothing. Before, it
 * still deleted the aggregate rows of its whole hours, days and months, and reset the audit counts
 * of its whole days, but marked nothing stale, as only deleting datum does. So in every time zone
 * it lost for good the rows computed from the datum around the range: the hourly and 15 minute
 * rows that read up to a datum exactly at the end of the range, and the daily row of the range's
 * last day, which holds that hour or, in a zone offset by part of an hour, the session hour that
 * holds the end.
 *
 * Only deletes from now on change. Rows that earlier deletes left behind stay as they are.
 *
 * The function signature is unchanged, so `CREATE OR REPLACE` keeps its existing owner and ACLs.
 * ============================================================================
 */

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
		-- datum_hourly_count too: the hourly rows of whole days are deleted below, and the audit of
		-- a day left with no hourly row does not change it
		UPDATE solardatm.aud_datm_daily d
		SET datum_count = 0, datum_hourly_count = 0, datum_daily_pres = FALSE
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
