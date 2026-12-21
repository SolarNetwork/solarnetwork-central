/* ==================================================================
 * DbProcessStaleAuditDatumDailyTests.java - 9/11/2020 2:39:08 pm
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
import static java.util.Collections.singleton;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertAggregateDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertAuditDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertDatumStream;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertStaleAuditDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.listAuditDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.listStaleAuditDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.loadJsonAggregateDatumResource;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.loadJsonDatumResource;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.processStaleAuditDatum;
import static net.solarnetwork.domain.datum.ObjectDatumStreamMetadataProvider.staticProvider;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.tuple;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.datum.dao.jdbc.test.BaseDatumJdbcTestSupport;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.v2.dao.AuditDatumEntity;
import net.solarnetwork.central.datum.v2.dao.StaleAuditDatumEntity;
import net.solarnetwork.central.datum.v2.domain.AggregateDatum;
import net.solarnetwork.central.datum.v2.domain.AuditDatum;
import net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata;
import net.solarnetwork.central.datum.v2.domain.StaleAuditDatum;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * Test cases for DB stored procedures that process stale audit datum daily
 * records.
 *
 * @author matt
 * @version 1.3
 */
public class DbProcessStaleAuditDatumDailyTests extends BaseDatumJdbcTestSupport {

	private ObjectDatumStreamMetadata testStreamMetadata() {
		return testStreamMetadata(1L, "a");
	}

	private ObjectDatumStreamMetadata testStreamMetadata(Long nodeId, String sourceId) {
		return new BasicObjectDatumStreamMetadata(UUID.randomUUID(), "UTC", ObjectDatumKind.Node, nodeId,
				sourceId, new String[] { "x", "y", "z" }, new String[] { "w", "ww" },
				new String[] { "st" });
	}

	private List<GeneralNodeDatum> loadJson(String resource) throws IOException {
		List<GeneralNodeDatum> datums = loadJsonDatumResource(resource, getClass());
		log.debug("Got test data: {}", datums);
		return datums;
	}

	private List<AuditDatum> auditDatum(Aggregation kind) {
		List<AuditDatum> result = listAuditDatum(jdbcTemplate, kind);
		log.debug("Got {} audit data:\n{}", kind,
				result.stream().map(Object::toString).collect(Collectors.joining("\n")));
		return result;
	}

	private static void assertStaleAuditDatum(String prefix, StaleAuditDatum stale,
			StaleAuditDatum expected) {
		assertThat(prefix + " stale audit record kind", stale.getKind(), equalTo(expected.getKind()));
		assertThat(prefix + "stale audit record stream ID", stale.getStreamId(),
				equalTo(expected.getStreamId()));
		assertThat(prefix + " stale audit record timestamp", stale.getTimestamp(),
				equalTo(expected.getTimestamp()));
	}

	private static void assertAuditDatumId(String prefix, AuditDatum datum, AuditDatum expected) {
		assertThat(prefix + " audit record stream ID", datum.getStreamId(),
				equalTo(expected.getStreamId()));
		assertThat(prefix + " audit record timestamp", datum.getTimestamp(),
				equalTo(expected.getTimestamp()));
		assertThat(prefix + " audit record kind", datum.getAggregation(),
				equalTo(expected.getAggregation()));
	}

	private void insertHourlyRows(UUID streamId, List<Instant> hours) {
		for ( Instant hour : hours ) {
			jdbcTemplate.update("""
					INSERT INTO solardatm.agg_datm_hourly (stream_id, ts_start, data_i)
					VALUES (?::uuid, ?, ARRAY[1]::numeric[])
					""", streamId.toString(), Timestamp.from(hour));
		}
	}

	private void insertFifteenMinuteRows(UUID streamId, Instant hour, int count) {
		for ( int i = 0; i < count; i++ ) {
			jdbcTemplate.update("""
					INSERT INTO solardatm.agg_datm_15m (stream_id, ts_start, data_i)
					VALUES (?::uuid, ?, ARRAY[1]::numeric[])
					""", streamId.toString(), Timestamp.from(hour.plus(15L * i, ChronoUnit.MINUTES)));
		}
	}

	// a day and the next, each with every count
	private void insertTwoDailyAudits(UUID streamId, ZonedDateTime day) {
		insertAuditDatum(log, jdbcTemplate,
				List.of(AuditDatumEntity.dailyAuditDatum(streamId, day.toInstant(), 7L, 8L, 1, 2L, 3L,
						4L, 5L, 24L),
						AuditDatumEntity.dailyAuditDatum(streamId, day.plusDays(1).toInstant(), 7L, 8L,
								1, 2L, 3L, 4L, 5L, 24L)));
	}

	private List<AuditDatum> insertTestAuditDatumHourly(ZonedDateTime start, UUID streamId) {
		List<AuditDatum> hourlyAudits = new ArrayList<>();
		for ( int i = 0; i < 8; i++ ) {
			long p = (i + 1) * 2L;
			long q = (i + 1) * 100L;
			long f = (i + 1) * 1000L;
			AuditDatumEntity audit = AuditDatumEntity.ioAuditDatum(streamId,
					start.plusHours(i * 3).toInstant(), i + 1L, p, q, 0L, f);
			hourlyAudits.add(audit);
		}
		insertAuditDatum(log, jdbcTemplate, hourlyAudits);
		return hourlyAudits;
	}

	private List<AuditDatum> insertTestAuditDatumDaily(ZonedDateTime start, UUID streamId) {
		List<AuditDatum> dailyAudits = new ArrayList<>();
		for ( int i = 0; i < 8; i++ ) {
			long r = (i + 1) * 5000;
			long h = (i + 1) * 720;
			int d = 1; // day present
			long p = (i + 1) * 2L;
			long q = (i + 1) * 100L;
			long f = (i + 1) * 1000L;
			AuditDatumEntity audit = AuditDatumEntity.dailyAuditDatum(streamId,
					start.plusHours(i * 24).toInstant(), r, h, d, p, q, 0L, f);
			dailyAudits.add(audit);
		}
		insertAuditDatum(log, jdbcTemplate, dailyAudits);
		return dailyAudits;
	}

	private List<AuditDatum> insertTestAuditDatumMonthly(ZonedDateTime start, UUID streamId) {
		List<AuditDatum> monthlyAudits = new ArrayList<>();
		for ( int i = 0; i < 8; i++ ) {
			long r = (i + 1) * 5000;
			long h = (i + 1) * 720;
			int d = 1; // day present
			long p = (i + 1) * 2L;
			long q = (i + 1) * 100L;
			long f = (i + 1) * 1000L;
			AuditDatumEntity audit = AuditDatumEntity.monthlyAuditDatum(streamId,
					start.with(TemporalAdjusters.firstDayOfMonth()).plusMonths(i).toInstant(), r, h, d,
					1, p, q, 0L, f);
			monthlyAudits.add(audit);
		}
		insertAuditDatum(log, jdbcTemplate, monthlyAudits);
		return monthlyAudits;
	}

	@Test
	public void processStaleRaw() throws IOException {
		// GIVEN
		List<GeneralNodeDatum> datums = loadJson("test-datum-01.txt");
		Map<NodeSourcePK, ObjectDatumStreamMetadata> metas = insertDatumStream(log, jdbcTemplate, datums,
				"UTC");
		ObjectDatumStreamMetadata meta = metas.values().iterator().next();

		ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		StaleAuditDatumEntity staleAudit = new StaleAuditDatumEntity(meta.getStreamId(), day.toInstant(),
				Aggregation.None, Instant.now());
		insertStaleAuditDatum(log, jdbcTemplate, singleton(staleAudit));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.None));

		// THEN

		// should have stored rollup in datum_count column of aud_datm_daily table
		List<AuditDatum> result = auditDatum(Aggregation.Day);
		assertThat("Hour rollup result stored database", result, hasSize(1));

		AuditDatumEntity expected = AuditDatumEntity.dailyAuditDatum(meta.getStreamId(), day.toInstant(),
				7L, null, null, null, null, null, null);
		assertAuditDatumId("Daily audit rollup", result.get(0), expected);
		assertThat("Datum count", result.get(0).getDatumCount(), equalTo(expected.getDatumCount()));

		// should have deleted stale Hour and inserted stale Day
		List<StaleAuditDatum> staleRows = listStaleAuditDatum(jdbcTemplate);
		assertThat("One stale aggregate record remains for Month rollup level", staleRows, hasSize(1));
		assertStaleAuditDatum("Stale Month rollup created", staleRows.get(0), new StaleAuditDatumEntity(
				meta.getStreamId(),
				day.with(TemporalAdjusters.firstDayOfMonth()).truncatedTo(ChronoUnit.DAYS).toInstant(),
				Aggregation.Month, now()));
	}

	@Test
	public void processStaleHourly() throws IOException {
		// GIVEN
		ObjectDatumStreamMetadata meta = testStreamMetadata();
		List<AggregateDatum> datums = loadJsonAggregateDatumResource("test-agg-hour-datum-01.txt",
				getClass(), staticProvider(singleton(meta)));
		insertAggregateDatum(log, jdbcTemplate, datums);

		ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		StaleAuditDatumEntity staleAudit = new StaleAuditDatumEntity(meta.getStreamId(), day.toInstant(),
				Aggregation.Hour, Instant.now());
		insertStaleAuditDatum(log, jdbcTemplate, singleton(staleAudit));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.Hour));

		// THEN

		// should have stored rollup in datum_hourly_count column of aud_datm_daily table
		List<AuditDatum> result = auditDatum(Aggregation.Day);
		assertThat("Hour rollup result stored database", result, hasSize(1));

		AuditDatumEntity expected = AuditDatumEntity.dailyAuditDatum(meta.getStreamId(), day.toInstant(),
				null, 8L, null, null, null, null, null);
		assertAuditDatumId("Daily audit rollup", result.get(0), expected);
		assertThat("Hourly datum count", result.get(0).getDatumHourlyCount(),
				equalTo(expected.getDatumHourlyCount()));

		// should have deleted stale Hour and inserted stale Month
		List<StaleAuditDatum> staleRows = listStaleAuditDatum(jdbcTemplate);
		assertThat("One stale aggregate record remains for Month rollup level", staleRows, hasSize(1));
		assertStaleAuditDatum("Stale Month rollup created", staleRows.get(0), new StaleAuditDatumEntity(
				meta.getStreamId(),
				day.with(TemporalAdjusters.firstDayOfMonth()).truncatedTo(ChronoUnit.DAYS).toInstant(),
				Aggregation.Month, now()));
	}

	@Test
	public void processStaleHourly_fifteenMinute() throws IOException {
		// GIVEN
		ObjectDatumStreamMetadata meta = testStreamMetadata();
		List<AggregateDatum> datums = loadJsonAggregateDatumResource("test-agg-hour-datum-01.txt",
				getClass(), staticProvider(singleton(meta)));
		insertAggregateDatum(log, jdbcTemplate, datums);

		// three 15 minute rows in each hour, and some in the hours each side of the day
		final ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		for ( AggregateDatum d : datums ) {
			insertFifteenMinuteRows(meta.getStreamId(), d.getTimestamp(), 3);
		}
		insertFifteenMinuteRows(meta.getStreamId(), day.minusHours(1).toInstant(), 4);
		insertFifteenMinuteRows(meta.getStreamId(), day.plusDays(1).toInstant(), 4);

		StaleAuditDatumEntity staleAudit = new StaleAuditDatumEntity(meta.getStreamId(), day.toInstant(),
				Aggregation.Hour, Instant.now());
		insertStaleAuditDatum(log, jdbcTemplate, singleton(staleAudit));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.Hour));

		// THEN
		// @formatter:off
		then(auditDatum(Aggregation.Day))
			.as("One daily audit row stored")
			.hasSize(1)
			.element(0)
			.as("Audit row is for the stale day")
			.returns(day.toInstant(), from(AuditDatum::getTimestamp))
			.as("Hourly datum counted")
			.returns(8L, from(AuditDatum::getDatumHourlyCount))
			.as("15 minute datum of the hours counted, not those of the days each side")
			.returns(24L, from(AuditDatum::getDatumFifteenMinuteCount))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "UTC", "Asia/Kolkata" })
	public void processStaleHourly_fifteenMinute_halfHourHours(String sessionZone) {
		// GIVEN
		jdbcTemplate.queryForObject("SELECT set_config('TimeZone', ?, TRUE)", String.class, sessionZone);
		final UUID streamId = UUID.randomUUID();
		final ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);

		// hourly rows start on the half hour of a UTC stream when an Asia/Kolkata session stored
		// them, so the first two 15 minute rows of a day belong to the last hour of the day before
		final List<Instant> hours = List.of(day.minusMinutes(30).toInstant(),
				day.plusMinutes(30).toInstant(), day.plusMinutes(90).toInstant(),
				day.plusDays(1).minusMinutes(30).toInstant());
		insertHourlyRows(streamId, hours);
		for ( Instant hour : hours ) {
			insertFifteenMinuteRows(streamId, hour, 4);
		}

		insertStaleAuditDatum(log, jdbcTemplate, List.of(
				new StaleAuditDatumEntity(streamId, day.minusDays(1).toInstant(), Aggregation.Hour,
						Instant.now()),
				new StaleAuditDatumEntity(streamId, day.toInstant(), Aggregation.Hour, Instant.now())));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.Hour));

		// THEN
		// @formatter:off
		then(auditDatum(Aggregation.Day))
			.as("Each 15 minute row counted once, in the day of its hour, whatever the session zone")
			.extracting(AuditDatum::getTimestamp, AuditDatum::getDatumHourlyCount,
					AuditDatum::getDatumFifteenMinuteCount)
			.containsExactly(
					tuple(day.minusDays(1).toInstant(), 1L, 4L),
					tuple(day.toInstant(), 3L, 12L)
			)
			;
		// @formatter:on
	}

	@Test
	public void processStaleRaw_noDatum_countReset() {
		// GIVEN
		// two days audited with counts, but no datum stored in either
		final UUID streamId = UUID.randomUUID();
		final ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		insertTwoDailyAudits(streamId, day);
		insertStaleAuditDatum(log, jdbcTemplate, singleton(
				new StaleAuditDatumEntity(streamId, day.toInstant(), Aggregation.None, Instant.now())));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.None));

		// THEN
		// @formatter:off
		then(auditDatum(Aggregation.Day))
			.as("Raw count of the stale day reset; its other counts, and the other day, left as they were")
			.extracting(AuditDatum::getTimestamp, AuditDatum::getDatumCount,
					AuditDatum::getDatumHourlyCount, AuditDatum::getDatumFifteenMinuteCount,
					AuditDatum::getDatumDailyCount, AuditDatum::getDatumPropertyCount)
			.containsExactly(
					tuple(day.toInstant(), 0L, 8L, 24L, 1, 2L),
					tuple(day.plusDays(1).toInstant(), 7L, 8L, 24L, 1, 2L)
			)
			;
		then(listStaleAuditDatum(jdbcTemplate))
			.as("Month of the stale day marked stale, to take the reset count")
			.extracting(StaleAuditDatum::getKind, StaleAuditDatum::getTimestamp)
			.containsExactly(tuple(Aggregation.Month, day.toInstant()))
			;
		// @formatter:on
	}

	@Test
	public void processStaleHourly_noHourlyRows_countsReset() {
		// GIVEN
		// two days audited with counts, but hourly and 15 minute rows stored only in the second
		final UUID streamId = UUID.randomUUID();
		final ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		insertTwoDailyAudits(streamId, day);
		insertHourlyRows(streamId, List.of(day.plusDays(1).toInstant()));
		insertFifteenMinuteRows(streamId, day.plusDays(1).toInstant(), 4);
		insertStaleAuditDatum(log, jdbcTemplate, singleton(
				new StaleAuditDatumEntity(streamId, day.toInstant(), Aggregation.Hour, Instant.now())));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.Hour));

		// THEN
		// @formatter:off
		then(auditDatum(Aggregation.Day))
			.as("Hourly and 15 minute counts of the stale day reset; its other counts, and the other "
					+ "day, left as they were")
			.extracting(AuditDatum::getTimestamp, AuditDatum::getDatumCount,
					AuditDatum::getDatumHourlyCount, AuditDatum::getDatumFifteenMinuteCount,
					AuditDatum::getDatumDailyCount, AuditDatum::getDatumPropertyCount)
			.containsExactly(
					tuple(day.toInstant(), 7L, 0L, 0L, 1, 2L),
					tuple(day.plusDays(1).toInstant(), 7L, 8L, 24L, 1, 2L)
			)
			;
		// @formatter:on
	}

	@Test
	public void processStaleRawAndHourly_nothingToCount_noAuditRowAdded() {
		// GIVEN
		// a day with no datum, hourly rows or audit row
		final UUID streamId = UUID.randomUUID();
		final ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		insertStaleAuditDatum(log, jdbcTemplate, List.of(
				new StaleAuditDatumEntity(streamId, day.toInstant(), Aggregation.None, Instant.now()),
				new StaleAuditDatumEntity(streamId, day.toInstant(), Aggregation.Hour, Instant.now())));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.None, Aggregation.Hour));

		// THEN
		// @formatter:off
		then(auditDatum(Aggregation.Day))
			.as("No audit row added for a day with nothing to count")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void processStaleDaily() throws IOException {
		// GIVEN
		ObjectDatumStreamMetadata meta = testStreamMetadata();
		List<AggregateDatum> datums = loadJsonAggregateDatumResource("test-agg-day-datum-01.txt",
				getClass(), staticProvider(singleton(meta)));
		insertAggregateDatum(log, jdbcTemplate, datums);

		ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		List<AuditDatum> hourAuditData = insertTestAuditDatumHourly(day, meta.getStreamId());

		StaleAuditDatumEntity staleAudit = new StaleAuditDatumEntity(meta.getStreamId(), day.toInstant(),
				Aggregation.Day, Instant.now());
		insertStaleAuditDatum(log, jdbcTemplate, singleton(staleAudit));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.Day));

		// THEN

		// should have stored rollup in datum_daily_pres, prop_count, datum_q_count column of aud_datm_daily table
		List<AuditDatum> result = auditDatum(Aggregation.Day);
		assertThat("Hour rollup result stored database", result, hasSize(1));

		AuditDatumEntity expected = AuditDatumEntity.dailyAuditDatum(meta.getStreamId(), day.toInstant(),
				null, null, 1, hourAuditData.stream().mapToLong(AuditDatum::getDatumPropertyCount).sum(),
				hourAuditData.stream().mapToLong(AuditDatum::getDatumQueryCount).sum(), 0L,
				hourAuditData.stream().mapToLong(AuditDatum::getFluxDataInCount).sum());
		assertAuditDatumId("Daily audit rollup", result.get(0), expected);
		assertThat("Daily datum count", result.get(0).getDatumDailyCount(),
				equalTo(expected.getDatumDailyCount()));
		assertThat("Daily datum property count", result.get(0).getDatumPropertyCount(),
				equalTo(expected.getDatumPropertyCount()));
		assertThat("Daily datum query count", result.get(0).getDatumQueryCount(),
				equalTo(expected.getDatumQueryCount()));

		// should have deleted stale Day and inserted stale Month
		List<StaleAuditDatum> staleRows = listStaleAuditDatum(jdbcTemplate);
		assertThat("One stale aggregate record remains for Month rollup level", staleRows, hasSize(1));
		assertStaleAuditDatum("Stale Month rollup created", staleRows.get(0), new StaleAuditDatumEntity(
				meta.getStreamId(),
				day.with(TemporalAdjusters.firstDayOfMonth()).truncatedTo(ChronoUnit.DAYS).toInstant(),
				Aggregation.Month, now()));
	}

	@Test
	public void processStaleMonthly_fifteenMinute() {
		// GIVEN
		final UUID streamId = UUID.randomUUID();
		final ZonedDateTime month = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		final List<AuditDatum> audits = new ArrayList<>();
		for ( int i = 0; i < 3; i++ ) {
			audits.add(AuditDatumEntity.dailyAuditDatum(streamId, month.plusDays(i).toInstant(), 288L,
					24L, 1, 0L, 0L, 0L, 0L, 96L - i));
		}
		// an earlier month, already audited
		audits.add(AuditDatumEntity.monthlyAuditDatum(streamId, month.minusMonths(1).toInstant(), 100L,
				10L, 1, 1, 0L, 0L, 0L, 0L, 40L));
		insertAuditDatum(log, jdbcTemplate, audits);

		insertStaleAuditDatum(log, jdbcTemplate, singleton(new StaleAuditDatumEntity(streamId,
				month.toInstant(), Aggregation.Month, Instant.now())));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.Month));

		// THEN
		// @formatter:off
		then(auditDatum(Aggregation.Month))
			.as("Stale month audited, beside the earlier one")
			.extracting(AuditDatum::getTimestamp, AuditDatum::getDatumFifteenMinuteCount)
			.containsExactly(
					tuple(month.minusMonths(1).toInstant(), 40L),
					tuple(month.toInstant(), 96L + 95L + 94L)
			)
			;
		then(auditDatum(Aggregation.RunningTotal))
			.as("One running total row")
			.hasSize(1)
			.element(0)
			.as("15 minute datum of every month")
			.returns(40L + 96L + 95L + 94L, from(AuditDatum::getDatumFifteenMinuteCount))
			;
		// @formatter:on
	}

	@Test
	public void processStaleMonthly() throws IOException {
		// GIVEN
		ObjectDatumStreamMetadata meta = testStreamMetadata();
		List<AggregateDatum> datums = loadJsonAggregateDatumResource("test-agg-month-datum-01.txt",
				getClass(), staticProvider(singleton(meta)));
		insertAggregateDatum(log, jdbcTemplate, datums);

		ZonedDateTime day = ZonedDateTime.of(2020, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC);
		List<AuditDatum> dayAuditDatum = insertTestAuditDatumDaily(day, meta.getStreamId());
		List<AuditDatum> monthAuditDatum = insertTestAuditDatumMonthly(
				day.with(TemporalAdjusters.firstDayOfMonth()).plusMonths(1), meta.getStreamId());

		StaleAuditDatumEntity staleAudit = new StaleAuditDatumEntity(meta.getStreamId(), day.toInstant(),
				Aggregation.Month, Instant.now());
		insertStaleAuditDatum(log, jdbcTemplate, singleton(staleAudit));

		// WHEN
		processStaleAuditDatum(log, jdbcTemplate, EnumSet.of(Aggregation.Month));

		// THEN

		// should have stored rollup in datum_count, datum_hourly_count, datum_daily_count, datum_monthly_pres,
		// prop_count, datum_q_count column of aud_datm_monthly table
		List<AuditDatum> result = auditDatum(Aggregation.Month);
		assertThat("Hour rollup result stored database (with existing Month data)", result, hasSize(9));

		AuditDatumEntity expectedMonth = AuditDatumEntity.monthlyAuditDatum(meta.getStreamId(),
				day.toInstant(), dayAuditDatum.stream().mapToLong(AuditDatum::getDatumCount).sum(),
				dayAuditDatum.stream().mapToLong(AuditDatum::getDatumHourlyCount).sum(),
				dayAuditDatum.stream().mapToInt(AuditDatum::getDatumDailyCount).sum(), 1,
				dayAuditDatum.stream().mapToLong(AuditDatum::getDatumPropertyCount).sum(),
				dayAuditDatum.stream().mapToLong(AuditDatum::getDatumQueryCount).sum(), 0L,
				dayAuditDatum.stream().mapToLong(AuditDatum::getFluxDataInCount).sum());
		assertAuditDatumId("Daily audit rollup", result.get(0), expectedMonth);
		assertThat("Month datum count", result.get(0).getDatumCount(),
				equalTo(expectedMonth.getDatumCount()));
		assertThat("Month hourly datum count", result.get(0).getDatumHourlyCount(),
				equalTo(expectedMonth.getDatumHourlyCount()));
		assertThat("Month daily datum count", result.get(0).getDatumDailyCount(),
				equalTo(expectedMonth.getDatumDailyCount()));
		assertThat("Month monthly datum count", result.get(0).getDatumMonthlyCount(),
				equalTo(expectedMonth.getDatumMonthlyCount()));
		assertThat("Month datum property count", result.get(0).getDatumPropertyCount(),
				equalTo(expectedMonth.getDatumPropertyCount()));
		assertThat("Month datum property update count", result.get(0).getDatumPropertyUpdateCount(),
				equalTo(expectedMonth.getDatumPropertyUpdateCount()));
		assertThat("Month datum query count", result.get(0).getDatumQueryCount(),
				equalTo(expectedMonth.getDatumQueryCount()));
		assertThat("Month flux data in count", result.get(0).getFluxDataInCount(),
				equalTo(expectedMonth.getFluxDataInCount()));

		// should have deleted stale Month
		List<StaleAuditDatum> staleRows = listStaleAuditDatum(jdbcTemplate);
		assertThat("No stale aggregate records remain", staleRows, hasSize(0));

		// should have calculated accumulative audit data
		List<AuditDatum> resultAcc = auditDatum(Aggregation.RunningTotal);

		ZonedDateTime today = ZonedDateTime.now(day.getZone()).truncatedTo(ChronoUnit.DAYS);
		AuditDatumEntity expectedAcc = AuditDatumEntity.accumulativeAuditDatum(meta.getStreamId(),
				today.toInstant(),
				expectedMonth.getDatumCount()
						+ monthAuditDatum.stream().mapToLong(AuditDatum::getDatumCount).sum(),
				expectedMonth.getDatumHourlyCount()
						+ monthAuditDatum.stream().mapToLong(AuditDatum::getDatumHourlyCount).sum(),
				expectedMonth.getDatumDailyCount()
						+ monthAuditDatum.stream().mapToInt(AuditDatum::getDatumDailyCount).sum(),
				expectedMonth.getDatumMonthlyCount()
						+ monthAuditDatum.stream().mapToInt(AuditDatum::getDatumMonthlyCount).sum());

		assertThat("Accumulative rollup result stored database", resultAcc, hasSize(1));
		assertAuditDatumId("Accumulative audit rollup", resultAcc.get(0), expectedAcc);
		assertThat("Accumulative datum count", resultAcc.get(0).getDatumCount(),
				equalTo(expectedAcc.getDatumCount()));
		assertThat("Accumulative hourly datum count", resultAcc.get(0).getDatumHourlyCount(),
				equalTo(expectedAcc.getDatumHourlyCount()));
		assertThat("Accumulative daily datum count", resultAcc.get(0).getDatumDailyCount(),
				equalTo(expectedAcc.getDatumDailyCount()));
		assertThat("Accumulative monthly datum count", resultAcc.get(0).getDatumMonthlyCount(),
				equalTo(expectedAcc.getDatumMonthlyCount()));
	}
}
