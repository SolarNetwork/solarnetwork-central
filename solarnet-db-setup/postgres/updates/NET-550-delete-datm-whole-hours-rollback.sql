/* ============================================================================
 * NET-550 rollback: restore `solardatm.delete_datm(UUID, TIMESTAMP, TIMESTAMP, TEXT)` as it was
 * before NET-550-delete-datm-whole-hours.sql, which deletes the hourly rows of exactly the whole
 * hours of the range.
 *
 * This is the function as the setup DDL in postgres-init-datm-delete.sql defined it before NET-550,
 * which is NET-549's (migrate-20261127.sql), copied unchanged.
 *
 * The function signature is unchanged, so `CREATE OR REPLACE` keeps its existing owner and ACLs.
 * Where NET-550 was never applied after NET-549, this changes nothing. Where an update applied
 * after NET-550 replaced the function again, roll that update back first.
 *
 * Deletes made while NET-550 was in place keep their results.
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
