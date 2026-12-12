/* ============================================================================
 * NET-540 (step 2): count the rows of `solardatm.agg_datm_15m` in the datum audit, bill them as
 * stored datum, and expire them with a `15m` level of their own.
 *
 * Adds a `datum_15m_count` column, last, to `solardatm.aud_datm_daily` (SMALLINT),
 * `solardatm.aud_datm_monthly` (SMALLINT) and `solardatm.aud_acc_datm_daily` (INTEGER), all
 * `NOT NULL DEFAULT 0`, so no table is rewritten. Each takes an ACCESS EXCLUSIVE lock on the
 * hypertable and its chunks until the transaction ends.
 *
 * Replaces, with a changed return type, so each is dropped and created again and loses its
 * grants, which `solarnetwork-ops/dba/postgres/updates/timescaledb/NET-540-audit-production.sql`
 * restores on production:
 *
 *  - `solardatm.calc_audit_datm_hourly()`: returns `datum_15m_count` too, the count of the 15
 *    minute rows of the hours it counts;
 *  - `solardatm.calc_audit_datm_monthly()` and `solardatm.calc_audit_datm_acc()`: return the sum
 *    of `datum_15m_count` too;
 *  - `solaruser.preview_expire_datum_for_policy()`: returns `datum_15m_count` too, the 15 minute
 *    rows that a policy of level `15m` or above deletes.
 *
 * Replaces, with unchanged signatures, so `CREATE OR REPLACE` keeps their owners and ACLs:
 *
 *  - `solardatm.process_one_aud_stale_datm()`: the hourly audit (`h`) stores both counts, and the
 *    monthly one (`M`) the new column of the monthly and accumulative rows. The raw (`0`) and
 *    hourly audits also reset the counts of an existing daily row when no datum, or no hourly
 *    rows, are left in the day, as after a delete. Before, the row kept them;
 *  - `solardatm.delete_datm(UUID, TIMESTAMP, TIMESTAMP, TEXT)`: sets `datum_15m_count` of whole
 *    days to 0, as it does `datum_count` and `datum_hourly_count`. Its copy here includes the
 *    NET-549 and NET-550 fixes of migrate-20261127.sql and migrate-20261128.sql, which must run
 *    first;
 *  - `solarbill.billing_usage()`: adds `datum_15m_count` to the stored datum;
 *  - `solaruser.expire_datum_for_policy()`: a `15m` level below `h`. Each level deletes itself and
 *    everything below it, so `15m` deletes raw datum and 15 minute rows, `h`, `d` and `M` delete
 *    15 minute rows as well, and a raw-only policy keeps them.
 *
 * The history is not counted here: a day's `datum_15m_count` stays 0 until the day is audited
 * again, or until `solarnetwork-ops/dba/postgres/support/net540/net540-audit-history.sh` counts
 * it.
 *
 * Run it in one transaction (`psql -1`), so that the audit cannot run between a function's drop
 * and its creation; on production with the ops file above in the same transaction.
 *
 * Rollback: NET-540-audit-datm-15m-rollback.sql.
 * ============================================================================
 */

ALTER TABLE solardatm.aud_datm_daily
	ADD COLUMN IF NOT EXISTS datum_15m_count SMALLINT NOT NULL DEFAULT 0;

ALTER TABLE solardatm.aud_datm_monthly
	ADD COLUMN IF NOT EXISTS datum_15m_count SMALLINT NOT NULL DEFAULT 0;

ALTER TABLE solardatm.aud_acc_datm_daily
	ADD COLUMN IF NOT EXISTS datum_15m_count INTEGER NOT NULL DEFAULT 0;


DROP FUNCTION IF EXISTS solardatm.calc_audit_datm_hourly(UUID, TIMESTAMP WITH TIME ZONE, TIMESTAMP WITH TIME ZONE);

/**
 * Calculate hourly and 15 minute audit datum values for a stream.
 *
 * For speed it relies on the pre-computed audit values in the `agg_datm_hourly` and
 * `agg_datm_15m` tables.
 *
 * `datum_hourly_count` counts the hourly rows that start within the range, and `datum_15m_count`
 * the 15 minute rows of those hours, from the start of the first to the end of the last. Hourly
 * rows start on the hours of the session time zone that marked them stale, which are not always
 * the stream's: where the two zones' offsets differ by part of an hour, the last hour of a day
 * ends after the day does, and its 15 minute rows after the day's end are counted with it. Each
 * 15 minute row is so counted on the day of its hour, which is the day the hour's processing
 * marks for audit.
 *
 * No row is returned when the range has no hourly rows. `solardatm.process_one_aud_stale_datm()`
 * then resets the stored counts of an existing daily row to 0.
 *
 * @param sid 				the stream ID to find audit datum for
 * @param start_ts			the minimum date (inclusive)
 * @param end_ts 			the maximum date (exclusive)
 */
CREATE OR REPLACE FUNCTION solardatm.calc_audit_datm_hourly(
		sid 		UUID,
		start_ts 	TIMESTAMP WITH TIME ZONE,
		end_ts 		TIMESTAMP WITH TIME ZONE
	) RETURNS TABLE (
		stream_id				UUID,
		ts_start 				TIMESTAMP WITH TIME ZONE,
		datum_hourly_count 		SMALLINT,
		datum_15m_count 		SMALLINT
	) LANGUAGE SQL STABLE ROWS 1 AS
$$
	SELECT
		sid,
		start_ts,
		h.datum_hourly_count,
		(
			SELECT count(*)::SMALLINT
			FROM solardatm.agg_datm_15m m
			WHERE m.stream_id = sid
				-- start_ts and end_ts bound the rows as the hours' do, so that chunks are excluded
				AND m.ts_start >= start_ts
				AND m.ts_start < end_ts + INTERVAL 'PT1H'
				AND m.ts_start >= h.hour_min
				AND m.ts_start < h.hour_max + INTERVAL 'PT1H'
		) AS datum_15m_count
	FROM (
		SELECT
			count(*)::SMALLINT AS datum_hourly_count,
			min(ts_start) AS hour_min,
			max(ts_start) AS hour_max
		FROM solardatm.agg_datm_hourly
		WHERE stream_id = sid
			AND ts_start >= start_ts
			AND ts_start < end_ts
	) h
	WHERE h.datum_hourly_count > 0
$$;


DROP FUNCTION IF EXISTS solardatm.calc_audit_datm_monthly(UUID, TIMESTAMP WITH TIME ZONE, TIMESTAMP WITH TIME ZONE);

/**
 * Calculate monthly audit datum values for a stream.
 *
 * For speed it relies on the pre-computed audit values in the `agg_datm_monthly` and
 * `aud_datm_daily` tables.
 *
 * @param sid 				the stream ID to find audit datum for
 * @param start_ts			the minimum date (inclusive)
 * @param end_ts 			the maximum date (exclusive)
 */
CREATE OR REPLACE FUNCTION solardatm.calc_audit_datm_monthly(
		sid 		UUID,
		start_ts 	TIMESTAMP WITH TIME ZONE,
		end_ts 		TIMESTAMP WITH TIME ZONE
	) RETURNS TABLE (
		stream_id				UUID,
		ts_start 				TIMESTAMP WITH TIME ZONE,
		datum_count				INTEGER,
		datum_hourly_count		SMALLINT,
		datum_daily_count		SMALLINT,
		datum_monthly_pres		BOOLEAN,
		prop_count				BIGINT,
		prop_u_count			BIGINT,
		datum_q_count	 		BIGINT,
		flux_byte_count			BIGINT,
		datum_15m_count			SMALLINT
	) LANGUAGE SQL STABLE ROWS 1 AS
$$
	WITH datum AS (
		SELECT count(*)::integer::boolean AS datum_monthly_pres
		FROM solardatm.agg_datm_monthly d
		WHERE d.stream_id = sid
		AND d.ts_start = start_ts
	)
	SELECT
		sid,
		start_ts,
		SUM(aud.datum_count)::INTEGER AS datum_count,
		SUM(aud.datum_hourly_count)::SMALLINT AS datum_hourly_count,
		SUM(CASE aud.datum_daily_pres WHEN TRUE THEN 1 ELSE 0 END)::SMALLINT AS datum_daily_count,
		bool_or(d.datum_monthly_pres) AS datum_monthly_pres,
		SUM(aud.prop_count)::BIGINT AS prop_count,
		SUM(aud.prop_u_count)::BIGINT AS prop_u_count,
		SUM(aud.datum_q_count)::BIGINT AS datum_q_count,
		SUM(aud.flux_byte_count)::BIGINT AS flux_byte_count,
		SUM(aud.datum_15m_count)::SMALLINT AS datum_15m_count
	FROM solardatm.aud_datm_daily aud
	CROSS JOIN datum d
	WHERE aud.stream_id = sid
		AND aud.ts_start >= start_ts
		AND aud.ts_start < end_ts
	GROUP BY aud.stream_id
$$;


DROP FUNCTION IF EXISTS solardatm.calc_audit_datm_acc(UUID);

/**
 * Calculate the current audit accumulative datum values for a stream.
 *
 * This produces an overall count of datum and aggregate datum within a stream.
 * For speed it relies on the pre-computed audit values in the `aud_datm_monthly` table.
 *
 * @param sid the stream ID to find audit counts for
 */
CREATE OR REPLACE FUNCTION solardatm.calc_audit_datm_acc(sid UUID)
	RETURNS TABLE (
		stream_id				UUID,
		ts_start 				TIMESTAMP WITH TIME ZONE,
		datum_count 			INTEGER,
		datum_hourly_count 		INTEGER,
		datum_daily_count 		INTEGER,
		datum_monthly_count 	INTEGER,
		datum_15m_count 		INTEGER
	) LANGUAGE SQL VOLATILE ROWS 1 AS
$$
	WITH acc AS (
		SELECT
			sum(d.datum_count) AS datum_count,
			sum(d.datum_hourly_count) AS datum_hourly_count,
			sum(d.datum_daily_count) AS datum_daily_count,
			sum(CASE d.datum_monthly_pres WHEN TRUE THEN 1 ELSE 0 END) AS datum_monthly_count,
			sum(d.datum_15m_count) AS datum_15m_count
		FROM solardatm.aud_datm_monthly d
		WHERE d.stream_id = sid
	)
	SELECT
		sid,
		date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE COALESCE(m.time_zone, 'UTC')) AT TIME ZONE COALESCE(m.time_zone, 'UTC'),
		acc.datum_count::INTEGER,
		acc.datum_hourly_count::INTEGER,
		acc.datum_daily_count::INTEGER,
		acc.datum_monthly_count::INTEGER,
		acc.datum_15m_count::INTEGER
	FROM acc
	LEFT OUTER JOIN solardatm.find_metadata_for_stream(sid) m ON TRUE
$$;


/**
 * Compute a single stale audit datum rollup and store the results in the
 * `solardatm.aud_datm_daily`, `solardatm.aud_datm_monthly`, and/or `aud_acc_datm_daily` tables.
 *
 * After saving the rollup value for any kind except `M`, a new stale audit datum record will be
 * inserted into the `aud_stale_datm` table for the `M` kind.
 *
 * For the `0` and `h` kinds, a day that the calc function returns no row for, because no datum
 * or hourly rows are left in it, as after a delete, has those counts of its existing daily row
 * reset to 0. No row is added for a day that has none.
 *
 * @param kind 				the aggregate kind: '0', 'h', 'd', or 'M' for raw, daily, hourly, monthly
 *
 * @see solardatm.calc_audit_datm_raw()
 * @see solardatm.calc_audit_datm_hourly()
 * @see solardatm.calc_audit_datm_daily()
 * @see solardatm.calc_audit_datm_monthly()
 * @see solardatm.calc_audit_datm_acc()
 */
CREATE OR REPLACE FUNCTION solardatm.process_one_aud_stale_datm(kind CHARACTER)
  RETURNS INTEGER LANGUAGE plpgsql VOLATILE AS
$$
DECLARE
	stale 					solardatm.aud_stale_datm;
	meta					record;
	tz						TEXT;
	result_cnt 				INTEGER := 0;
BEGIN
	-- use a limited delete here to immediately lock the row and block future concurrent
	-- updates that insert same row back into solardatm.aud_stale_datm
	WITH del AS (
		SELECT stream_id, ts_start, aud_kind
		FROM solardatm.aud_stale_datm
		WHERE aud_kind = kind
		FOR UPDATE SKIP LOCKED
		LIMIT 1
	)
	DELETE FROM solardatm.aud_stale_datm d
	USING del
	WHERE d.stream_id = del.stream_id
		AND d.ts_start = del.ts_start
		AND d.aud_kind = del.aud_kind
	RETURNING d.stream_id, d.ts_start, d.aud_kind
	INTO stale.stream_id, stale.ts_start, stale.aud_kind;

	IF FOUND THEN
		-- get stream time zone; will determine if node or location stream
		SELECT * FROM solardatm.find_metadata_for_stream_all(stale.stream_id) INTO meta;
		tz := COALESCE(meta.time_zone, 'UTC');

		CASE kind
			WHEN '0' THEN
				-- raw data counts
				INSERT INTO solardatm.aud_datm_daily (stream_id, ts_start, datum_count, processed_count)
				SELECT stream_id, ts_start, datum_count, CURRENT_TIMESTAMP AS processed_count
				FROM solardatm.calc_audit_datm_raw(
					stale.stream_id, stale.ts_start, (stale.ts_start AT TIME ZONE tz + interval '1 day') AT TIME ZONE tz)
				ON CONFLICT (stream_id, ts_start) DO UPDATE
				SET datum_count = EXCLUDED.datum_count,
					processed_count = EXCLUDED.processed_count;

				IF NOT FOUND THEN
					-- no datum left in the day: reset the count of an existing row
					UPDATE solardatm.aud_datm_daily
					SET datum_count = 0, processed_count = CURRENT_TIMESTAMP
					WHERE stream_id = stale.stream_id
						AND ts_start = stale.ts_start
						AND datum_count <> 0;
				END IF;

			WHEN 'h' THEN
				-- hour and 15 minute data counts
				INSERT INTO solardatm.aud_datm_daily (stream_id, ts_start, datum_hourly_count, datum_15m_count,
					processed_hourly_count)
				SELECT stream_id, ts_start, datum_hourly_count, datum_15m_count,
					CURRENT_TIMESTAMP AS processed_hourly_count
				FROM solardatm.calc_audit_datm_hourly(
					stale.stream_id, stale.ts_start, (stale.ts_start AT TIME ZONE tz + interval '1 day') AT TIME ZONE tz)
				ON CONFLICT (stream_id, ts_start) DO UPDATE
				SET datum_hourly_count = EXCLUDED.datum_hourly_count,
					datum_15m_count = EXCLUDED.datum_15m_count,
					processed_hourly_count = EXCLUDED.processed_hourly_count;

				IF NOT FOUND THEN
					-- no hourly rows left in the day: reset the counts of an existing row
					UPDATE solardatm.aud_datm_daily
					SET datum_hourly_count = 0, datum_15m_count = 0,
						processed_hourly_count = CURRENT_TIMESTAMP
					WHERE stream_id = stale.stream_id
						AND ts_start = stale.ts_start
						AND (datum_hourly_count <> 0 OR datum_15m_count <> 0);
				END IF;

			WHEN 'd' THEN
				-- day data counts, including sum of hourly audit prop_count, datum_q_count, flux_byte_count
				INSERT INTO solardatm.aud_datm_daily (stream_id, ts_start,
					datum_daily_pres, prop_count, prop_u_count, datum_q_count, flux_byte_count, processed_io_count)
				SELECT stream_id, ts_start, datum_daily_pres, prop_count, prop_u_count, datum_q_count,
					flux_byte_count, CURRENT_TIMESTAMP AS processed_io_count
				FROM solardatm.calc_audit_datm_daily(
					stale.stream_id, stale.ts_start, (stale.ts_start AT TIME ZONE tz + interval '1 day') AT TIME ZONE tz)
				ON CONFLICT (stream_id, ts_start) DO UPDATE
				SET datum_daily_pres = EXCLUDED.datum_daily_pres,
					prop_count = EXCLUDED.prop_count,
					prop_u_count = EXCLUDED.prop_u_count,
					datum_q_count = EXCLUDED.datum_q_count,
					flux_byte_count = EXCLUDED.flux_byte_count,
					processed_io_count = EXCLUDED.processed_io_count;

			ELSE
				-- month data counts
				INSERT INTO solardatm.aud_datm_monthly (stream_id, ts_start,
					datum_count, datum_hourly_count, datum_daily_count, datum_monthly_pres,
					prop_count, prop_u_count, datum_q_count, flux_byte_count, datum_15m_count, processed)
				SELECT stream_id, ts_start, datum_count, datum_hourly_count, datum_daily_count,
					datum_monthly_pres, prop_count, prop_u_count, datum_q_count,
					flux_byte_count, datum_15m_count, CURRENT_TIMESTAMP AS processed
				FROM solardatm.calc_audit_datm_monthly(
					stale.stream_id, stale.ts_start, (stale.ts_start AT TIME ZONE tz + interval '1 month') AT TIME ZONE tz)
				ON CONFLICT (stream_id, ts_start) DO UPDATE
				SET datum_count = EXCLUDED.datum_count,
					datum_hourly_count = EXCLUDED.datum_hourly_count,
					datum_daily_count = EXCLUDED.datum_daily_count,
					datum_monthly_pres = EXCLUDED.datum_monthly_pres,
					prop_count = EXCLUDED.prop_count,
					prop_u_count = EXCLUDED.prop_u_count,
					datum_q_count = EXCLUDED.datum_q_count,
					flux_byte_count = EXCLUDED.flux_byte_count,
					datum_15m_count = EXCLUDED.datum_15m_count,
					processed = EXCLUDED.processed;
		END CASE;

		CASE kind
			WHEN 'M' THEN
				-- in case node tz changed, remove record(s) from other zone
				-- monthly records clean 1 month on either side
				DELETE FROM solardatm.aud_datm_monthly a
				WHERE a.stream_id = stale.stream_id
					AND a.ts_start > (stale.ts_start AT TIME ZONE tz - interval '1 month') AT TIME ZONE tz
					AND a.ts_start < (stale.ts_start AT TIME ZONE tz + interval '1 month') AT TIME ZONE tz
					AND a.ts_start <> stale.ts_start;

				-- recalculate full accumulated audit counts for today
				INSERT INTO solardatm.aud_acc_datm_daily (stream_id, ts_start,
					datum_count, datum_hourly_count, datum_daily_count, datum_monthly_count,
					datum_15m_count, processed)
				SELECT stream_id, ts_start,
					COALESCE(datum_count, 0) AS datum_count,
					COALESCE(datum_hourly_count, 0) AS datum_hourly_count,
					COALESCE(datum_daily_count, 0) AS datum_daily_count,
					COALESCE(datum_monthly_count, 0) AS datum_monthly_count,
					COALESCE(datum_15m_count, 0) AS datum_15m_count,
					CURRENT_TIMESTAMP
				FROM solardatm.calc_audit_datm_acc(stale.stream_id)
				ON CONFLICT (stream_id, ts_start) DO UPDATE
				SET datum_count = EXCLUDED.datum_count,
					datum_hourly_count = EXCLUDED.datum_hourly_count,
					datum_daily_count = EXCLUDED.datum_daily_count,
					datum_monthly_count = EXCLUDED.datum_monthly_count,
					datum_15m_count = EXCLUDED.datum_15m_count,
					processed = EXCLUDED.processed;
			ELSE
				-- in case node tz changed, remove record(s) from other zone
				-- daily records clean 1 day on either side
				DELETE FROM solardatm.aud_datm_daily
				WHERE stream_id = stale.stream_id
					AND ts_start > (stale.ts_start AT TIME ZONE tz - interval '1 day') AT TIME ZONE tz
					AND ts_start < (stale.ts_start AT TIME ZONE tz + interval '1 day') AT TIME ZONE tz
					AND ts_start <> stale.ts_start;

				-- recalculate monthly audit based on updated daily values
				INSERT INTO solardatm.aud_stale_datm (stream_id, ts_start, aud_kind)
				VALUES (
					stale.stream_id,
					date_trunc('month', stale.ts_start AT TIME ZONE tz) AT TIME ZONE tz,
					'M')
				ON CONFLICT DO NOTHING;
		END CASE;

		-- remove processed stale record
		result_cnt := 1;
	END IF;
	RETURN result_cnt;
END;
$$;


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
 * Calculate the metered usage amounts for an account over a billing period, by node.
 *
 * @param userid the ID of the user to calculate the billing information for
 * @param ts_min the start date to calculate the usage for (inclusive)
 * @param ts_max the end date to calculate the usage for (exclusive)
 */
CREATE OR REPLACE FUNCTION solarbill.billing_usage(userid BIGINT, ts_min TIMESTAMP, ts_max TIMESTAMP)
	RETURNS TABLE(
		  node_id BIGINT
		, prop_in BIGINT
		, datum_stored BIGINT
		, datum_out BIGINT
		, instr_issued BIGINT
		, flux_data_in BIGINT
	) LANGUAGE sql STABLE AS
$$
	WITH nodes AS (
		SELECT nlt.time_zone,
			ts_min AT TIME ZONE nlt.time_zone AS sdate,
			ts_max AT TIME ZONE nlt.time_zone AS edate,
			array_agg(DISTINCT nlt.node_id) AS nodes
		FROM solarnet.node_local_time nlt
		INNER JOIN solaruser.user_node un ON un.node_id = nlt.node_id
		WHERE un.user_id = userid
		GROUP BY nlt.time_zone
	)
	, stored AS (
		SELECT
			meta.node_id
			, SUM(acc.datum_count + acc.datum_15m_count + acc.datum_hourly_count + acc.datum_daily_count
				+ acc.datum_monthly_count) AS datum_count
		FROM nodes nodes
		INNER JOIN solardatm.da_datm_meta meta ON meta.node_id = ANY(nodes.nodes)
		INNER JOIN solardatm.aud_acc_datm_daily acc ON acc.stream_id = meta.stream_id
			AND acc.ts_start >= nodes.sdate AND acc.ts_start < nodes.edate
		GROUP BY meta.node_id
	)
	, datum AS (
		SELECT
			meta.node_id
			, SUM(a.prop_count)::bigint AS prop_count
			, SUM(a.datum_q_count)::bigint AS datum_q_count
			, SUM(a.flux_byte_count)::bigint AS flux_byte_count
		FROM nodes nodes
		INNER JOIN (
			SELECT stream_id, node_id FROM solardatm.da_datm_meta_aliased_all
			UNION ALL
			SELECT stream_id, alias_node_id AS node_id FROM solardatm.da_datm_alias_del
		) meta ON meta.node_id = ANY(nodes.nodes)
		INNER JOIN solardatm.aud_datm_daily a ON a.stream_id = meta.stream_id
			AND a.ts_start >= nodes.sdate AND a.ts_start < nodes.edate
		GROUP BY meta.node_id
	)
	, svc AS (
		SELECT
			a.node_id
			, (SUM(a.cnt) FILTER (WHERE a.service = 'inst'))::BIGINT AS instr_issued
		FROM nodes nodes
		INNER JOIN solardatm.aud_node_daily a ON a.node_id = ANY(nodes.nodes)
			AND a.ts_start >= nodes.sdate AND a.ts_start < nodes.edate
		GROUP BY a.node_id
	)
	SELECT
		  COALESCE(s.node_id, a.node_id, svc.node_id) AS node_id
		, COALESCE(a.prop_count, 0)::BIGINT AS prop_in
		, COALESCE(s.datum_count, 0)::BIGINT AS datum_stored
		, COALESCE(a.datum_q_count, 0)::BIGINT AS datum_out
		, COALESCE(svc.instr_issued, 0)::BIGINT AS instr_issued
		, COALESCE(a.flux_byte_count, 0)::BIGINT AS flux_data_in
	FROM stored s
	FULL OUTER JOIN datum a ON a.node_id = s.node_id
	FULL OUTER JOIN svc ON svc.node_id = s.node_id
$$;


DROP FUNCTION IF EXISTS solaruser.preview_expire_datum_for_policy(BIGINT, JSONB, INTERVAL);

/**
 * Get a "preview" of calling the `solaruser.expire_datum_for_policy(bigint,jsonb,interval)` function
 * in the form of a record of counts for each type of datum record that would match an expiration
 * policy (and be deleted).
 *
 * The following fields are supported in the expiration policy:
 *
 * nodeIds - an array of node ID values to limit to; all nodes will be included otherwise
 * sourceIds - an array of source ID Ant path patterns to limit to; all sources will be included otherwise
 * aggregationKey - one of `15m`, `h`, `d`, or `M` for 15 minute, hour, day, and month level records
 *                  to be included; only raw datum are included otherwise; any level automatically
 *                  includes all levels below it, e.g. `M` includes `d`, `h`, and `15m`
 *
 * @param userid the ID of the user to query on
 * @pram jpolicy an expiration policy, with optional fields to limit the selected datum to
 * @param age only records older than this are included
 */
CREATE OR REPLACE FUNCTION solaruser.preview_expire_datum_for_policy(userid bigint, jpolicy jsonb, age interval)
	RETURNS TABLE(
		query_date 			TIMESTAMP WITH TIME ZONE,
		datum_count 		BIGINT,
		datum_hourly_count 	INTEGER,
		datum_daily_count 	INTEGER,
		datum_monthly_count INTEGER,
		datum_15m_count 	INTEGER
	) LANGUAGE plpgsql STABLE AS
$$
DECLARE
	node_ids bigint[];
	have_source_ids boolean := jpolicy->'sourceIds' IS NULL;
	source_id_regexs text[];
	agg_key text := jpolicy->>'aggregationKey';
BEGIN
	-- filter node IDs to only those owned by user
	SELECT ARRAY(SELECT node_id
				 FROM solaruser.user_node un
				 WHERE un.user_id = userid
					AND (
						jpolicy->'nodeIds' IS NULL
						OR jpolicy->'nodeIds' @> un.node_id::text::jsonb
					)
				)
	INTO node_ids;

	-- get array of source ID regexs
	SELECT ARRAY(SELECT solarcommon.ant_pattern_to_regexp(jsonb_array_elements_text(jpolicy->'sourceIds')))
	INTO source_id_regexs;

	-- count raw data
	WITH s AS (
		SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
		FROM solardatm.da_datm_meta s
		INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
		INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
		WHERE s.node_id = ANY(node_ids)
			AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
	)
	SELECT COUNT(*)
	FROM s
	INNER JOIN solardatm.da_datm d ON d.stream_id = s.stream_id
	WHERE d.ts < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
	INTO datum_count;

	IF agg_key IN ('15m', 'h', 'd', 'M') THEN
		-- count 15 minute data
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		SELECT COUNT(*)
		FROM s
		INNER JOIN solardatm.agg_datm_15m d ON d.stream_id = s.stream_id
		WHERE d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
		INTO datum_15m_count;
	END IF;

	IF agg_key IN ('h', 'd', 'M') THEN
		-- count hourly data
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		SELECT COUNT(*)
		FROM s
		INNER JOIN solardatm.agg_datm_hourly d ON d.stream_id = s.stream_id
		WHERE d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
		INTO datum_hourly_count;
	END IF;

	IF agg_key IN ('d', 'M') THEN
		-- count daily data
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		SELECT COUNT(*)
		FROM s
		INNER JOIN solardatm.agg_datm_daily d ON d.stream_id = s.stream_id
		WHERE d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
		INTO datum_daily_count;
	END IF;

	IF agg_key = 'M' THEN
		-- count monthly data (round down to whole months only)
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		SELECT COUNT(*)
		FROM s
		INNER JOIN solardatm.agg_datm_monthly d ON d.stream_id = s.stream_id
		WHERE d.ts_start < date_trunc('month', (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age)) AT TIME ZONE s.time_zone
		INTO datum_monthly_count;
	END IF;

	query_date = date_trunc('day', CURRENT_TIMESTAMP);
	RETURN NEXT;
END;
$$;


/**
 * Delete expired datum records according to an expiration policy.
 *
 * The following fields are supported in the expiration policy:
 *
 * nodeIds - an array of node ID values to limit to; all nodes will be included otherwise
 * sourceIds - an array of source ID Ant path patterns to limit to; all sources will be included otherwise
 * aggregationKey - one of `15m`, `h`, `d`, or `M` for 15 minute, hour, day, and month level records
 *                  to be included; only raw datum are included otherwise; any level automatically
 *                  includes all levels below it, e.g. `M` includes `d`, `h`, and `15m`
 *
 * @param userid the ID of the user to query on
 * @pram jpolicy an expiration policy, with optional fields to limit the selected datum to
 * @param age only records older than this are included
 */
CREATE OR REPLACE FUNCTION solaruser.expire_datum_for_policy(userid bigint, jpolicy jsonb, age interval)
  RETURNS bigint LANGUAGE plpgsql VOLATILE AS
$$
DECLARE
	total_count bigint := 0;
	one_count bigint := 0;
	node_ids bigint[];
	have_source_ids boolean := jpolicy->'sourceIds' IS NULL;
	source_id_regexs text[];
	agg_key text := jpolicy->>'aggregationKey';
BEGIN
	-- filter node IDs to only those owned by user
	SELECT ARRAY(SELECT node_id
				 FROM solaruser.user_node un
				 WHERE un.user_id = userid
					AND (
						jpolicy->'nodeIds' IS NULL
						OR jpolicy->'nodeIds' @> un.node_id::text::jsonb
					)
				)
	INTO node_ids;

	-- get array of source ID regexs
	SELECT ARRAY(SELECT solarcommon.ant_pattern_to_regexp(jsonb_array_elements_text(jpolicy->'sourceIds')))
	INTO source_id_regexs;

	-- delete raw data
	WITH s AS (
		SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
		FROM solardatm.da_datm_meta s
		INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
		INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
		WHERE s.node_id = ANY(node_ids)
			AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
	)
	, audit AS (
		UPDATE solardatm.aud_datm_daily d
		SET datum_count = 0
		FROM s
		WHERE d.stream_id = s.stream_id
			AND d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
	)
	DELETE FROM solardatm.da_datm d
	USING s
	WHERE d.stream_id = s.stream_id
		AND d.ts < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone;
	GET DIAGNOSTICS total_count = ROW_COUNT;

	IF agg_key IN ('15m', 'h', 'd', 'M') THEN
		-- delete 15 minute data
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		, audit AS (
			UPDATE solardatm.aud_datm_daily d
			SET datum_15m_count = 0
			FROM s
			WHERE d.stream_id = s.stream_id
				AND d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
		)
		DELETE FROM solardatm.agg_datm_15m d
		USING s
		WHERE d.stream_id = s.stream_id
			AND d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone;
		GET DIAGNOSTICS one_count = ROW_COUNT;
		total_count := total_count + one_count;
	END IF;

	IF agg_key IN ('h', 'd', 'M') THEN
		-- delete hourly data
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		, audit AS (
			UPDATE solardatm.aud_datm_daily d
			SET datum_hourly_count = 0
			FROM s
			WHERE d.stream_id = s.stream_id
				AND d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
		)
		DELETE FROM solardatm.agg_datm_hourly d
		USING s
		WHERE d.stream_id = s.stream_id
			AND d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone;
		GET DIAGNOSTICS one_count = ROW_COUNT;
		total_count := total_count + one_count;
	END IF;

	IF agg_key IN ('d', 'M') THEN
		-- delete daily data
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		, audit AS (
			UPDATE solardatm.aud_datm_daily d
			SET datum_daily_pres = FALSE
			FROM s
			WHERE d.stream_id = s.stream_id
				AND d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
		)
		DELETE FROM solardatm.agg_datm_daily d
		USING s
		WHERE d.stream_id = s.stream_id
			AND d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone;
		GET DIAGNOSTICS one_count = ROW_COUNT;
		total_count := total_count + one_count;
	END IF;

	IF agg_key = 'M' THEN
		-- delete monthly data (round down to whole months only)
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		DELETE FROM solardatm.agg_datm_monthly d
		USING s
		WHERE d.stream_id = s.stream_id
			AND d.ts_start < date_trunc('month', (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age)) AT TIME ZONE s.time_zone;
		GET DIAGNOSTICS one_count = ROW_COUNT;
		total_count := total_count + one_count;
	END IF;

	-- mark all monthly audit data as stale for recalculation
	IF total_count > 0 THEN
		INSERT INTO solardatm.aud_stale_datm (stream_id, ts_start, aud_kind)
		WITH s AS (
			SELECT s.stream_id, COALESCE(l.time_zone, 'UTC') AS time_zone
			FROM solardatm.da_datm_meta s
			INNER JOIN solarnet.sn_node n ON n.node_id = s.node_id
			INNER JOIN solarnet.sn_loc l ON l.id = n.loc_id
			WHERE s.node_id = ANY(node_ids)
				AND (have_source_ids OR s.source_id ~ ANY(source_id_regexs))
		)
		SELECT s.stream_id, d.ts_start, 'M'
		FROM s
		INNER JOIN solardatm.aud_datm_monthly d ON d.stream_id = s.stream_id
		WHERE d.ts_start < (date_trunc('day', CURRENT_TIMESTAMP AT TIME ZONE s.time_zone) - age) AT TIME ZONE s.time_zone
		ON CONFLICT DO NOTHING;
	END IF;

	RETURN total_count;
END;
$$;
