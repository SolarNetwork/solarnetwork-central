/* ==================================================================
 * DbDeleteDatumTests.java - 23/11/2020 3:58:47 pm
 *
 * Copyright 2020 SolarNetwork.net Dev Team
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA
 * 02111-1307 USA
 * ==================================================================
 */

package net.solarnetwork.central.datum.v2.dao.jdbc.test;

import static java.time.Instant.now;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.processStaleAggregateDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.processStaleAuditDatum;
import static net.solarnetwork.central.datum.v2.dao.jdbc.test.DatumTestUtils.assertStaleAggregateDatum;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.groups.Tuple.tuple;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import net.solarnetwork.central.datum.dao.jdbc.test.BaseDatumJdbcTestSupport;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils;
import net.solarnetwork.central.datum.v2.dao.StaleAggregateDatumEntity;
import net.solarnetwork.central.datum.v2.domain.StaleAggregateDatum;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * Test cases for the
 * {@code solardatm.delete_datm(UUID,TIMESTAMP,TIMESTAMP,TEXT} database
 * procedure.
 *
 * @author matt
 * @version 1.2
 */
public class DbDeleteDatumTests extends BaseDatumJdbcTestSupport {

	/**
	 * The audit counts of a day or month, starting on a local date.
	 *
	 * @param start
	 *        the local start date
	 * @param datum
	 *        the raw datum count
	 * @param hourly
	 *        the hourly aggregate count
	 */
	private record AuditCounts(LocalDate start, int datum, int hourly) {

	}

	private int deleteDatum(UUID streamId, LocalDateTime start, LocalDateTime end, String timeZoneId) {
		return jdbcTemplate.execute(new ConnectionCallback<Long>() {

			@Override
			public Long doInConnection(Connection con) throws SQLException, DataAccessException {
				try (CallableStatement cs = con
						.prepareCall("{? = call solardatm.delete_datm(?, ?, ?, ?)}")) {
					cs.registerOutParameter(1, Types.BIGINT);
					cs.setObject(2, streamId, Types.OTHER);
					cs.setObject(3, start, Types.TIMESTAMP);
					cs.setObject(4, end, Types.TIMESTAMP);
					cs.setString(5, timeZoneId);
					cs.execute();
					return cs.getLong(1);
				}
			}

		}).intValue();
	}

	private Map<NodeSourcePK, ObjectDatumStreamMetadata> populateTestData(final long start,
			final int count, final long step, final Long nodeId, final String sourceId) {
		List<GeneralNodeDatum> data = new ArrayList<>(count);
		long ts = start;
		for ( int i = 0; i < count; i++ ) {
			GeneralNodeDatum d = new GeneralNodeDatum(nodeId, Instant.ofEpochMilli(ts), sourceId);
			DatumSamples s = new DatumSamples();
			s.putInstantaneousSampleValue("watts", 125);
			s.putAccumulatingSampleValue("wattHours", 10);
			d.setSamples(s);
			data.add(d);
			ts += step;
		}
		return DatumDbUtils.ingestDatumStream(log, jdbcTemplate, data, TEST_TZ);
	}

	private UUID populateTestStream(ZonedDateTime start, ZonedDateTime end, Duration step) {
		final int count = (int) Duration.between(start, end).dividedBy(step);
		return populateTestData(start.toInstant().toEpochMilli(), count, step.toMillis(), TEST_NODE_ID,
				TEST_SOURCE_ID).values().iterator().next().getStreamId();
	}

	private void setSessionTimeZone(String zone) {
		// transaction-local, so it ends with the test
		jdbcTemplate.queryForObject("SELECT set_config('TimeZone', ?, TRUE)", String.class, zone);
	}

	private void processStaleData() {
		processStaleAggregateDatum(log, jdbcTemplate);
		processStaleAuditDatum(log, jdbcTemplate);
	}

	private List<AuditCounts> auditCounts(String table, UUID streamId) {
		return jdbcTemplate.query("""
				SELECT (ts_start AT TIME ZONE ?::text)::date, datum_count, datum_hourly_count
				FROM solardatm.%s
				WHERE stream_id = ?::uuid
				ORDER BY ts_start
				""".formatted(table),
				(rs, _) -> new AuditCounts(rs.getObject(1, LocalDate.class), rs.getInt(2), rs.getInt(3)),
				TEST_TZ, streamId.toString());
	}

	private List<LocalDateTime> aggregateStarts(String table, UUID streamId) {
		return jdbcTemplate.queryForList("""
				SELECT ts_start AT TIME ZONE ?::text
				FROM solardatm.%s
				WHERE stream_id = ?::uuid
				ORDER BY ts_start
				""".formatted(table), LocalDateTime.class, TEST_TZ, streamId.toString());
	}

	// the daily count is left out: the daily audit marks a day present only when the day has I/O
	// audit rows, which the test datum get at the time they are stored, today
	private Tuple accumulativeCounts(UUID streamId) {
		return jdbcTemplate.queryForObject("""
				SELECT datum_count, datum_hourly_count, datum_monthly_count
				FROM solardatm.aud_acc_datm_daily
				WHERE stream_id = ?::uuid
				ORDER BY ts_start DESC
				LIMIT 1
				""", (rs, _) -> tuple(rs.getInt(1), rs.getInt(2), rs.getInt(3)), streamId.toString());
	}

	private Tuple rowCounts(UUID streamId) {
		return jdbcTemplate.queryForObject("""
				SELECT (SELECT count(*) FROM solardatm.da_datm WHERE stream_id = s.id)
					, (SELECT count(*) FROM solardatm.agg_datm_hourly WHERE stream_id = s.id)
					, (SELECT count(*) FROM solardatm.agg_datm_monthly WHERE stream_id = s.id)
				FROM (SELECT ?::uuid AS id) s
				""", (rs, _) -> tuple(rs.getInt(1), rs.getInt(2), rs.getInt(3)), streamId.toString());
	}

	private static List<LocalDate> days(LocalDate start, LocalDate end, LocalDate start2,
			LocalDate end2) {
		return Stream.concat(start.datesUntil(end), start2.datesUntil(end2)).toList();
	}

	/**
	 * Create a stream of the test node in a time zone, with a datum every
	 * {@code step} from {@code start} to before {@code end}, and process every
	 * hour, day and month of it.
	 *
	 * <p>
	 * The hours are marked stale as {@code solardatm.calc_stale_datm()} marks
	 * them, on the hours of the session time zone. The datum values change from
	 * one datum to the next, so a row computed from other datum differs.
	 * </p>
	 */
	private UUID populateProcessedStream(String zone, ZonedDateTime start, ZonedDateTime end,
			Duration step) {
		jdbcTemplate.update("UPDATE solarnet.sn_loc SET time_zone = ? WHERE id = ?", zone, TEST_LOC_ID);
		final UUID streamId = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO solardatm.da_datm_meta (stream_id, node_id, source_id, names_i, names_a)
				VALUES (?::uuid, ?, ?, ARRAY['watts'], ARRAY['wattHours'])
				""", streamId.toString(), TEST_NODE_ID, TEST_SOURCE_ID);
		jdbcTemplate.update("""
				INSERT INTO solardatm.da_datm (stream_id, ts, received, data_i, data_a)
				SELECT ?::uuid, ?::timestamptz + n * ?::interval, CURRENT_TIMESTAMP
					, ARRAY[100 + n % 7]::numeric[], ARRAY[10 * n]::numeric[]
				FROM generate_series(0, ? - 1) n
				""", streamId.toString(), Timestamp.from(start.toInstant()), step.toString(),
				(int) Duration.between(start, end).dividedBy(step));
		jdbcTemplate.update("""
				INSERT INTO solardatm.agg_stale_datm (stream_id, ts_start, agg_kind)
				SELECT DISTINCT d.stream_id, date_trunc('hour', d.ts), 'h'
				FROM solardatm.da_datm d
				WHERE d.stream_id = ?::uuid
				""", streamId.toString());
		processStaleAggregateDatum(log, jdbcTemplate);
		return streamId;
	}

	private List<Instant> hourlyRowHours(UUID streamId) {
		return jdbcTemplate.query("""
				SELECT ts_start
				FROM solardatm.agg_datm_hourly
				WHERE stream_id = ?::uuid
				ORDER BY ts_start
				""", (rs, _) -> rs.getTimestamp(1).toInstant(), streamId.toString());
	}

	/**
	 * List the starts of the aggregate rows whose whole period lies within a
	 * range.
	 */
	private List<Instant> aggregateStartsWithin(String table, UUID streamId, ZonedDateTime from,
			ZonedDateTime to, Duration period) {
		return jdbcTemplate.query("""
				SELECT ts_start
				FROM solardatm.%s
				WHERE stream_id = ?::uuid
					AND ts_start >= ?::timestamptz
					AND ts_start + ?::interval <= ?::timestamptz
				ORDER BY ts_start
				""".formatted(table), (rs, _) -> rs.getTimestamp(1).toInstant(), streamId.toString(),
				Timestamp.from(from.toInstant()), period.toString(), Timestamp.from(to.toInstant()));
	}

	/**
	 * List the aggregate, audit and stale rows of a stream, as text.
	 */
	private List<String> streamRows(UUID streamId) {
		return jdbcTemplate.queryForList("""
				WITH p AS (SELECT ?::uuid AS sid)
				SELECT 'h ' || r::text FROM p, solardatm.agg_datm_hourly r WHERE r.stream_id = p.sid
				UNION ALL
				SELECT '15m ' || r::text FROM p, solardatm.agg_datm_15m r WHERE r.stream_id = p.sid
				UNION ALL
				SELECT 'd ' || r::text FROM p, solardatm.agg_datm_daily r WHERE r.stream_id = p.sid
				UNION ALL
				SELECT 'M ' || r::text FROM p, solardatm.agg_datm_monthly r WHERE r.stream_id = p.sid
				UNION ALL
				SELECT 'aud d ' || r::text FROM p, solardatm.aud_datm_daily r WHERE r.stream_id = p.sid
				UNION ALL
				SELECT 'aud M ' || r::text FROM p, solardatm.aud_datm_monthly r
				WHERE r.stream_id = p.sid
				UNION ALL
				SELECT 'stale ' || r::text FROM p, solardatm.agg_stale_datm r WHERE r.stream_id = p.sid
				UNION ALL
				SELECT 'aud stale ' || r::text FROM p, solardatm.aud_stale_datm r
				WHERE r.stream_id = p.sid
				ORDER BY 1
				""", String.class, streamId.toString());
	}

	/**
	 * List the hourly and 15 minute rows of a stream that differ from what
	 * their hours compute now from the datum left, over every hour of the
	 * session time zone from {@code from} to {@code to}: a row with no datum
	 * left to compute it from, a row missing, or a row with other values.
	 */
	private List<String> aggregateRowsNotAsComputed(UUID streamId, ZonedDateTime from,
			ZonedDateTime to) {
		return jdbcTemplate.queryForList("""
				WITH c AS (
					SELECT r.*
					FROM generate_series(date_trunc('hour', ?::timestamptz), ?::timestamptz
						, INTERVAL 'PT1H') AS h(hour)
					INNER JOIN LATERAL solardatm.rollup_datm_15m_for_hour(
						?::uuid, h.hour, h.hour + INTERVAL 'PT1H') r ON TRUE
				)
				, ch AS (
					SELECT stream_id, ts_start, data_i, data_a, data_s, data_t, stat_i, read_a
					FROM c
				)
				, sh AS (
					SELECT stream_id, ts_start, data_i, data_a, data_s, data_t, stat_i, read_a
					FROM solardatm.agg_datm_hourly
					WHERE stream_id = ?::uuid
				)
				, cs AS (
					SELECT s.* FROM c, unnest(c.slots) s
				)
				, ss AS (
					SELECT * FROM solardatm.agg_datm_15m WHERE stream_id = ?::uuid
				)
				SELECT 'h ' || COALESCE(sh.ts_start, ch.ts_start)::text
				FROM sh FULL OUTER JOIN ch ON ch.ts_start = sh.ts_start
				WHERE (sh.*)::text IS DISTINCT FROM (ch.*)::text
				UNION ALL
				SELECT '15m ' || COALESCE(ss.ts_start, cs.ts_start)::text
				FROM ss FULL OUTER JOIN cs ON cs.ts_start = ss.ts_start
				WHERE (ss.*)::text IS DISTINCT FROM (cs.*)::text
				ORDER BY 1
				""", String.class, Timestamp.from(from.toInstant()), Timestamp.from(to.toInstant()),
				streamId.toString(), streamId.toString(), streamId.toString());
	}

	@BeforeEach
	public void setup() {
		setupTestNode();
	}

	@Test
	public void deleteDatumAddStaleRow() {
		// given
		ZonedDateTime ts1 = ZonedDateTime.of(2018, 6, 22, 15, 05, 0, 0, ZoneId.of(TEST_TZ));
		Map<NodeSourcePK, ObjectDatumStreamMetadata> metas = populateTestData(
				ts1.toInstant().toEpochMilli(), 1, 0, TEST_NODE_ID, TEST_SOURCE_ID);
		UUID streamId = metas.values().iterator().next().getStreamId();
		processStaleAggregateDatum(log, jdbcTemplate);

		// when
		int updateCount = deleteDatum(streamId, ts1.toLocalDateTime(),
				ts1.plusMinutes(1).toLocalDateTime(), TEST_TZ);

		// then
		assertThat("Deleted row count", updateCount, equalTo(1));
		List<StaleAggregateDatum> staleRows = DatumDbUtils.listStaleAggregateDatum(jdbcTemplate,
				Aggregation.Hour);
		assertThat("Stale row inserted", staleRows, hasSize(1));
		assertStaleAggregateDatum("1", staleRows.get(0), new StaleAggregateDatumEntity(streamId,
				ts1.truncatedTo(ChronoUnit.HOURS).toInstant(), Aggregation.Hour, now()));
	}

	@Test
	public void deleteDatumAddStaleRowAfterPrevHour() {
		// given
		ZonedDateTime ts1 = ZonedDateTime.of(2018, 6, 22, 14, 55, 0, 0, ZoneId.of(TEST_TZ));
		Map<NodeSourcePK, ObjectDatumStreamMetadata> metas = populateTestData(
				ts1.toInstant().toEpochMilli(), 2, TimeUnit.MINUTES.toMillis(10), TEST_NODE_ID,
				TEST_SOURCE_ID);
		UUID streamId = metas.values().iterator().next().getStreamId();
		processStaleAggregateDatum(log, jdbcTemplate);

		// when

		// delete 2nd datum, in 2nd hour
		int updateCount = deleteDatum(streamId, ts1.plusMinutes(10).toLocalDateTime(),
				ts1.plusMinutes(11).toLocalDateTime(), TEST_TZ);

		// then
		assertThat("Deleted row count", updateCount, equalTo(1));

		List<StaleAggregateDatum> staleRows = DatumDbUtils.listStaleAggregateDatum(jdbcTemplate);
		assertThat("Stale rows inserted", staleRows, hasSize(2));
		assertStaleAggregateDatum("1", staleRows.get(0), new StaleAggregateDatumEntity(streamId,
				ts1.truncatedTo(ChronoUnit.HOURS).toInstant(), Aggregation.Hour, now()));
		assertStaleAggregateDatum("2", staleRows.get(1), new StaleAggregateDatumEntity(streamId,
				ts1.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant(), Aggregation.Hour, now()));
	}

	@Test
	public void deleteDatumAddStaleRowBeforeNextHour() {
		// given
		ZonedDateTime ts1 = ZonedDateTime.of(2018, 6, 22, 14, 55, 0, 0, ZoneId.of(TEST_TZ));
		Map<NodeSourcePK, ObjectDatumStreamMetadata> metas = populateTestData(
				ts1.toInstant().toEpochMilli(), 2, TimeUnit.MINUTES.toMillis(10), TEST_NODE_ID,
				TEST_SOURCE_ID);
		UUID streamId = metas.values().iterator().next().getStreamId();
		processStaleAggregateDatum(log, jdbcTemplate);

		// when

		// delete 1st datum, in 1st hour
		int updateCount = deleteDatum(streamId, ts1.toLocalDateTime(),
				ts1.plusMinutes(1).toLocalDateTime(), TEST_TZ);

		// then
		assertThat("Deleted row count", updateCount, equalTo(1));

		List<StaleAggregateDatum> staleRows = DatumDbUtils.listStaleAggregateDatum(jdbcTemplate);
		assertThat("Stale rows inserted", staleRows, hasSize(2));
		assertStaleAggregateDatum("1", staleRows.get(0), new StaleAggregateDatumEntity(streamId,
				ts1.truncatedTo(ChronoUnit.HOURS).toInstant(), Aggregation.Hour, now()));
		assertStaleAggregateDatum("2", staleRows.get(1), new StaleAggregateDatumEntity(streamId,
				ts1.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant(), Aggregation.Hour, now()));
	}

	@Test
	public void deleteWholeDays_auditCountsMatchRowsLeft() {
		// GIVEN
		// a datum every 20 minutes over four days
		final ZonedDateTime start = ZonedDateTime.of(2026, 2, 9, 0, 0, 0, 0, ZoneId.of(TEST_TZ));
		final UUID streamId = populateTestStream(start, start.plusDays(4), Duration.ofMinutes(20));
		processStaleData();

		final LocalDate day1 = start.toLocalDate();
		final LocalDate day2 = day1.plusDays(1);
		final LocalDate day3 = day1.plusDays(2);
		final LocalDate day4 = day1.plusDays(3);

		// @formatter:off
		then(auditCounts("aud_datm_daily", streamId))
			.as("Each day audited with its datum and hourly rows")
			.containsExactly(
					new AuditCounts(day1, 72, 24),
					new AuditCounts(day2, 72, 24),
					new AuditCounts(day3, 72, 24),
					new AuditCounts(day4, 72, 24))
			;
		// @formatter:on

		// WHEN
		// delete the two middle days, then process the stale aggregates and audits they leave
		final int deleted = deleteDatum(streamId, day2.atStartOfDay(), day4.atStartOfDay(), TEST_TZ);
		processStaleData();

		// THEN
		// @formatter:off
		then(deleted)
			.as("The datum of the two days deleted")
			.isEqualTo(144)
			;
		then(aggregateStarts("agg_datm_hourly", streamId))
			.as("Of the deleted days, only the hour before the next datum has a row, which stale "
					+ "processing computes from the datum either side")
			.filteredOn(ts -> !ts.toLocalDate().isBefore(day2) && ts.toLocalDate().isBefore(day4))
			.containsExactly(day4.atStartOfDay().minusHours(1))
			;
		then(auditCounts("aud_datm_daily", streamId))
			.as("The deleted days count no datum, and only the hourly rows left")
			.containsExactly(
					new AuditCounts(day1, 72, 24),
					new AuditCounts(day2, 0, 0),
					new AuditCounts(day3, 0, 1),
					new AuditCounts(day4, 72, 24))
			;
		then(auditCounts("aud_datm_monthly", streamId))
			.as("The month counts only the rows left")
			.containsExactly(new AuditCounts(day1.withDayOfMonth(1), 144, 49))
			;
		then(auditCounts("aud_acc_datm_daily", streamId))
			.as("The running total counts only the rows left")
			.extracting(AuditCounts::datum, AuditCounts::hourly)
			.containsExactly(tuple(144, 49))
			;
		// @formatter:on
	}

	@Test
	public void deleteWholeMonths_auditCountsMatchRowsLeft() {
		// GIVEN
		// a datum every 3 hours from late January to early April
		final ZoneId zone = ZoneId.of(TEST_TZ);
		final ZonedDateTime start = ZonedDateTime.of(2026, 1, 25, 0, 0, 0, 0, zone);
		final ZonedDateTime end = ZonedDateTime.of(2026, 4, 10, 0, 0, 0, 0, zone);
		final UUID streamId = populateTestStream(start, end, Duration.ofHours(3));
		processStaleData();

		final LocalDate jan = LocalDate.of(2026, 1, 1);
		final LocalDate feb = jan.plusMonths(1);
		final LocalDate mar = jan.plusMonths(2);
		final LocalDate apr = jan.plusMonths(3);

		// @formatter:off
		then(auditCounts("aud_datm_monthly", streamId))
			.as("Each month audited")
			.extracting(AuditCounts::start)
			.containsExactly(jan, feb, mar, apr)
			;
		// @formatter:on

		// WHEN
		// delete from late January to early April, so February and March are whole months, then
		// process the stale aggregates and audits the delete leaves
		deleteDatum(streamId, LocalDateTime.of(2026, 1, 28, 0, 0), LocalDateTime.of(2026, 4, 5, 0, 0),
				TEST_TZ);
		processStaleData();

		// THEN
		// @formatter:off
		then(auditCounts("aud_datm_monthly", streamId))
			.as("The whole months count neither datum nor hourly rows")
			.containsExactly(
					new AuditCounts(jan, 24, 47),
					new AuditCounts(feb, 0, 0),
					new AuditCounts(mar, 0, 0),
					new AuditCounts(apr, 40, 80))
			;
		then(accumulativeCounts(streamId))
			.as("The running total counts the datum, hourly and monthly rows left")
			.isEqualTo(rowCounts(streamId))
			;
		// @formatter:on
	}

	@Test
	public void deleteWholeMonth_otherSessionZone_nextMonthKept() {
		// GIVEN
		// a session time zone that is not the stream's, as when the app's zone is UTC
		setSessionTimeZone("UTC");

		// a datum every 6 hours from late January to early March
		final ZoneId zone = ZoneId.of(TEST_TZ);
		final ZonedDateTime start = ZonedDateTime.of(2026, 1, 25, 0, 0, 0, 0, zone);
		final ZonedDateTime end = ZonedDateTime.of(2026, 3, 8, 0, 0, 0, 0, zone);
		final UUID streamId = populateTestStream(start, end, Duration.ofHours(6));
		processStaleAggregateDatum(log, jdbcTemplate);

		final LocalDateTime jan = LocalDateTime.of(2026, 1, 1, 0, 0);
		final LocalDateTime feb = jan.plusMonths(1);
		final LocalDateTime mar = jan.plusMonths(2);

		// @formatter:off
		then(aggregateStarts("agg_datm_monthly", streamId))
			.as("Each month aggregated")
			.containsExactly(jan, feb, mar)
			;
		// @formatter:on

		// WHEN
		// delete February
		deleteDatum(streamId, feb, mar, TEST_TZ);

		// THEN
		// @formatter:off
		then(aggregateStarts("agg_datm_monthly", streamId))
			.as("The month deleted, the months either side kept")
			.containsExactly(jan, mar)
			;
		then(aggregateStarts("agg_datm_daily", streamId))
			.as("The days of the month deleted, the days either side kept")
			.extracting(LocalDateTime::toLocalDate)
			.containsExactlyElementsOf(days(
					start.toLocalDate(), feb.toLocalDate(),
					mar.toLocalDate(), end.toLocalDate()))
			;
		// @formatter:on
	}

	@Test
	public void deleteFromShortDay_otherSessionZone_wholeDayAndMonthDeleted() {
		// GIVEN
		// a session time zone that is not the stream's, as when the app's zone is UTC
		setSessionTimeZone("UTC");

		// a datum every 6 hours from 20 September to 20 November
		final ZoneId zone = ZoneId.of(TEST_TZ);
		final ZonedDateTime start = ZonedDateTime.of(2026, 9, 20, 0, 0, 0, 0, zone);
		final ZonedDateTime end = ZonedDateTime.of(2026, 11, 20, 0, 0, 0, 0, zone);
		final UUID streamId = populateTestStream(start, end, Duration.ofHours(6));
		processStaleData();

		// the delete starts at noon on a day of 23 hours, the day daylight saving time starts, and
		// ends in the middle of November
		final LocalDate shortDay = LocalDate.of(2026, 9, 27);
		final LocalDate firstWholeDay = shortDay.plusDays(1);
		final LocalDate endDay = LocalDate.of(2026, 11, 15);
		final List<LocalDate> wholeDays = firstWholeDay.datesUntil(endDay).toList();

		final LocalDateTime sep = LocalDateTime.of(2026, 9, 1, 0, 0);
		final LocalDateTime oct = sep.plusMonths(1);
		final LocalDateTime nov = sep.plusMonths(2);

		// @formatter:off
		then(Duration.between(shortDay.atStartOfDay(zone), firstWholeDay.atStartOfDay(zone)))
			.as("The day the delete starts in has 23 hours")
			.isEqualTo(Duration.ofHours(23))
			;
		then(aggregateStarts("agg_datm_monthly", streamId))
			.as("Each month aggregated")
			.containsExactly(sep, oct, nov)
			;
		// @formatter:on

		// WHEN
		deleteDatum(streamId, shortDay.atTime(12, 0), endDay.atStartOfDay(), TEST_TZ);

		// THEN
		// @formatter:off
		then(aggregateStarts("agg_datm_monthly", streamId))
			.as("The whole month deleted, the partial months kept")
			.containsExactly(sep, nov)
			;
		then(aggregateStarts("agg_datm_daily", streamId))
			.as("The whole days deleted, the partial days kept")
			.extracting(LocalDateTime::toLocalDate)
			.containsExactlyElementsOf(days(
					start.toLocalDate(), firstWholeDay,
					endDay, end.toLocalDate()))
			;
		// @formatter:on

		// WHEN
		processStaleData();

		// THEN
		// @formatter:off
		then(aggregateStarts("agg_datm_daily", streamId))
			.as("The whole days left with no daily rows")
			.extracting(LocalDateTime::toLocalDate)
			.containsExactlyElementsOf(days(
					start.toLocalDate(), firstWholeDay,
					endDay, end.toLocalDate()))
			;
		then(aggregateStarts("agg_datm_monthly", streamId))
			.as("The whole month left with no monthly row")
			.containsExactly(sep, nov)
			;
		then(auditCounts("aud_datm_daily", streamId))
			.as("The whole days count neither datum nor hourly rows")
			.filteredOn(c -> wholeDays.contains(c.start()))
			.extracting(AuditCounts::start, AuditCounts::datum, AuditCounts::hourly)
			.containsExactlyElementsOf(wholeDays.stream().map(d -> tuple(d, 0, 0)).toList())
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "Asia/Kolkata", "Asia/Kathmandu" })
	public void deleteWholeDays_partHourZone_noRowsLeftWithinRange(String zone) {
		// GIVEN
		// a session time zone that is not the stream's, as when the app's zone is UTC, and a stream
		// zone offset from it by part of an hour: hourly rows start on the hours of the session time
		// zone, so the hours of the range do not start on the stream's hours
		setSessionTimeZone("UTC");

		// a datum every 10 minutes over four days, with every hour, day and month processed
		final ZonedDateTime start = ZonedDateTime.of(2025, 3, 19, 0, 0, 0, 0, ZoneId.of(zone));
		final ZonedDateTime end = start.plusDays(4);
		final UUID streamId = populateProcessedStream(zone, start, end, Duration.ofMinutes(10));

		final ZonedDateTime from = start.plusDays(1);
		final ZonedDateTime to = start.plusDays(3);

		// WHEN
		// delete the two middle days, then process the stale aggregates the delete leaves
		final int deleted = deleteDatum(streamId, from.toLocalDateTime(), to.toLocalDateTime(), zone);
		processStaleAggregateDatum(log, jdbcTemplate);

		// THEN
		// @formatter:off
		then(deleted)
			.as("The datum of the two days deleted")
			.isEqualTo(288)
			;
		then(aggregateStartsWithin("agg_datm_hourly", streamId, from, to, Duration.ofHours(1)))
			.as("No hourly row left within the range, its first whole hour included")
			.isEmpty()
			;
		then(aggregateStartsWithin("agg_datm_15m", streamId, from, to, Duration.ofMinutes(15)))
			.as("No 15 minute row left within the range")
			.isEmpty()
			;
		then(hourlyRowHours(streamId))
			.as("The hours that hold the ends of the range keep rows, for the datum left in them")
			.contains(from.toInstant().truncatedTo(ChronoUnit.HOURS),
					to.toInstant().truncatedTo(ChronoUnit.HOURS))
			;
		then(aggregateRowsNotAsComputed(streamId, start.minusDays(1), end.plusDays(1)))
			.as("Every hourly and 15 minute row is the one its hour computes from the datum left")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "Pacific/Auckland", "Asia/Kolkata", "Asia/Kathmandu" })
	public void deleteWholeDaysAgain_nothingChanged(String zone) {
		// GIVEN
		// a session time zone that is not the stream's, as when the app's zone is UTC, and a stream
		// zone on whole hours from it, or offset from it by part of an hour
		setSessionTimeZone("UTC");

		// a datum every 10 minutes over four days, with every hour, day and month processed, then
		// the two middle days deleted and the stale aggregates and audits processed
		final ZonedDateTime start = ZonedDateTime.of(2025, 3, 19, 0, 0, 0, 0, ZoneId.of(zone));
		final UUID streamId = populateProcessedStream(zone, start, start.plusDays(4),
				Duration.ofMinutes(10));

		final ZonedDateTime from = start.plusDays(1);
		final ZonedDateTime to = start.plusDays(3);

		deleteDatum(streamId, from.toLocalDateTime(), to.toLocalDateTime(), zone);
		processStaleData();
		final List<String> rowsBefore = streamRows(streamId);

		// the last day of the range holds an hour computed from the datum left at its end: in a zone
		// on whole hours the hour that reads up to the datum at the end, and otherwise the session
		// hour that holds the end, as hours belong to the day they start in
		// @formatter:off
		then(aggregateStartsWithin("agg_datm_daily", streamId, to.minusDays(1), to, Duration.ofDays(1)))
			.as("The last day of the range has a daily row, from the datum left at the end of the range")
			.hasSize(1)
			;
		// @formatter:on

		// WHEN
		// delete the same range again: it holds no datum now
		final int deleted = deleteDatum(streamId, from.toLocalDateTime(), to.toLocalDateTime(), zone);

		// THEN
		// @formatter:off
		then(deleted)
			.as("No datum left in the range to delete")
			.isZero()
			;
		then(streamRows(streamId))
			.as("Every aggregate, audit and stale row left as it was: nothing deleted, reset or marked "
					+ "stale, as nothing would compute again the rows computed from the datum left")
			.containsExactlyElementsOf(rowsBefore)
			;
		// @formatter:on
	}

}
