/* ============================================================================
 * NET-549: reset the hourly audit count of the whole days `solardatm.delete_datm()` deletes, mark
 * the months of those days stale for the monthly audit, and find its whole days and months in the
 * stream's time zone whatever the session time zone.
 *
 * `solardatm.delete_datm(UUID, TIMESTAMP, TIMESTAMP, TEXT)`, which the user datum delete API runs,
 * deletes the datum of a local date range and the hourly, 15 minute, daily and monthly rows of its
 * whole hours, days and months, then marks the hours at its ends stale when it deleted datum. Stale
 * processing recounts the audit of the days at the ends, and of their months, only.
 *
 * For its whole days it set `datum_count` and `datum_daily_pres` of `solardatm.aud_datm_daily` to
 * zero, but not `datum_hourly_count`. The hourly audit leaves a day with no hourly rows as it is,
 * as `solardatm.calc_audit_datm_hourly()` returns no row for it, so a deleted day kept its hourly
 * count for good, through the monthly audit and the accumulative counts into
 * `solarbill.billing_usage()`. The `UPDATE` of the whole days now sets `datum_hourly_count` to
 * zero as well. Stale processing at the end of the range can give the last hour of the range a row
 * again, computed from the datum either side, and then the audit of that day counts it.
 *
 * The monthly audit of a month wholly within the range was never computed again, so the month kept
 * all of its counts for good, and the accumulative counts and `solarbill.billing_usage()` with it:
 * deleting a stream's February and March kept their datum, hourly, daily and monthly counts. The
 * months of the whole days are now marked stale for the monthly audit (`M`), which sums their reset
 * days and then computes the accumulative counts again.
 *
 * Three bounds of the whole days and months were computed in the session time zone, which is the
 * app's, not the stream's:
 *
 * - The end of the whole months, `date_trunc('month', ts_max)`, had no `AT TIME ZONE tz`, so the
 *   local date was read in the session time zone. For a stream east of it, the monthly row of the
 *   month that holds the end of the range was deleted as well: from a UTC session, deleting the
 *   local February of a Pacific/Auckland stream deleted March's monthly row. When the range held
 *   datum, the stale hours at its end compute that month again; when it held none, nothing is
 *   marked stale and the row stayed deleted.
 * - The start of the whole days and of the whole months, when the range does not start on one,
 *   added `interval '1 day'` or `interval '1 month'` after converting the local start of the day or
 *   month to a timestamp with time zone, so the interval was added in the session time zone. In a
 *   local day or month that is shorter than that, as when daylight saving time starts in it, the
 *   bound fell after the next local midnight or month start, and the first whole day or month was
 *   left as it was: its daily or monthly row, and the audit counts of the day, which nothing
 *   processes again. From a UTC session, deleting a Pacific/Auckland stream from noon on
 *   27 September 2026, a day of 23 hours, kept the daily row and the audit counts of 28 September,
 *   and a range starting within September kept October's monthly row.
 *
 * The bounds are now computed in local time and converted with `AT TIME ZONE tz` once, as the other
 * bounds of the function already were.
 *
 * Only deletes from now on change. Days and months deleted before keep their counts and rows.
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
			-- whole hours (ceil) only; partial to be handled by stale processing
			AND d.ts_start >= date_trunc('hour', ts_min) AT TIME ZONE tz + interval '1 hour'
			AND d.ts_start < date_trunc('hour', ts_max) AT TIME ZONE tz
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
