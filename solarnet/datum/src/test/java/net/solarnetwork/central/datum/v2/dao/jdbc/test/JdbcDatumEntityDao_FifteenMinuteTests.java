/* ==================================================================
 * JdbcDatumEntityDao_FifteenMinuteTests.java - 10/12/2026 9:00:00 am
 *
 * Copyright 2026 SolarNetwork.net Dev Team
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
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertAggregateDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertObjectDatumStreamMetadata;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertStaleAggregateDatum;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.processStaleAggregateDatum;
import static net.solarnetwork.domain.datum.DatumProperties.propertiesOf;
import static net.solarnetwork.domain.datum.DatumPropertiesStatistics.statisticsOf;
import static net.solarnetwork.domain.datum.ObjectDatumKind.Node;
import static net.solarnetwork.util.NumberUtils.decimalArray;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static org.assertj.core.api.BDDAssertions.thenNoException;
import static org.assertj.core.groups.Tuple.tuple;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.datum.dao.jdbc.test.BaseDatumJdbcTestSupport;
import net.solarnetwork.central.datum.domain.CombiningType;
import net.solarnetwork.central.datum.domain.DatumRollupType;
import net.solarnetwork.central.datum.v2.dao.AggregateDatumEntity;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.ObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.StaleAggregateDatumEntity;
import net.solarnetwork.central.datum.v2.dao.jdbc.JdbcDatumEntityDao;
import net.solarnetwork.central.datum.v2.domain.AggregateDatum;
import net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata;
import net.solarnetwork.central.datum.v2.domain.Datum;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.datum.v2.support.BasicStreamDatumFilteredResultsProcessor;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.domain.datum.StreamDatum;

/**
 * Test cases for the {@code FifteenMinute} and {@code ThirtyMinute} aggregate
 * queries of {@link JdbcDatumEntityDao}, which read the stored 15 minute rows,
 * and for the aggregates it computes from the datum when the criteria asks to
 * recalculate them.
 *
 * @author matt
 * @version 1.0
 */
public class JdbcDatumEntityDao_FifteenMinuteTests extends BaseDatumJdbcTestSupport {

	private static final Long NEPAL_LOC_ID = -8701L;
	private static final Long NEPAL_NODE_ID = -8702L;
	private static final String NEPAL_TZ = "Asia/Kathmandu";

	private JdbcDatumEntityDao dao;

	@BeforeEach
	public void setup() {
		dao = new JdbcDatumEntityDao(jdbcTemplate);
	}

	private ObjectDatumStreamMetadata givenStream(Long nodeId, String sourceId) {
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), "UTC",
				Node, nodeId, sourceId, new String[] { "w" }, new String[] { "wh" },
				new String[] { "st" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, List.of(meta));
		return meta;
	}

	/**
	 * Insert datum one minute apart, starting at an hour: a {@code w} property
	 * equal to the minute and a {@code wh} property of twice the minute, then
	 * compute the stored hours and 15 minute rows of each whole hour.
	 */
	private void givenOneMinuteDatumStored(ObjectDatumStreamMetadata meta, ZonedDateTime start,
			int hours) {
		List<Datum> datums = new ArrayList<>();
		for ( int i = 0; i <= hours * 60; i++ ) {
			datums.add(new DatumEntity(meta.getStreamId(), start.plusMinutes(i).toInstant(), now(),
					propertiesOf(new BigDecimal[] { new BigDecimal(i % 60) },
							new BigDecimal[] { new BigDecimal(i * 2) }, null, null)));
		}
		insertDatum(log, jdbcTemplate, datums);
		List<StaleAggregateDatumEntity> stale = new ArrayList<>();
		for ( int h = 0; h < hours; h++ ) {
			stale.add(new StaleAggregateDatumEntity(meta.getStreamId(), start.plusHours(h).toInstant(),
					Aggregation.Hour, now()));
		}
		insertStaleAggregateDatum(log, jdbcTemplate, new ArrayList<>(stale));
		processStaleAggregateDatum(log, jdbcTemplate, EnumSet.of(Aggregation.Hour));
	}

	private static AggregateDatum slot(ObjectDatumStreamMetadata meta, ZonedDateTime ts, String[] w,
			String[] wStats, String wh, String @Nullable [] status, String @Nullable [] tags,
			String @Nullable [] reading) {
		return new AggregateDatumEntity(meta.getStreamId(), ts.toInstant(), Aggregation.FifteenMinute,
				propertiesOf(decimalArray(w), decimalArray(wh), status, tags),
				statisticsOf(new BigDecimal[][] { decimalArray(wStats) },
						reading != null ? new BigDecimal[][] { decimalArray(reading) } : null));
	}

	private List<AggregateDatum> find(BasicDatumCriteria filter) {
		ObjectDatumStreamFilterResults<Datum, DatumPK> results = dao.findFiltered(filter);
		return StreamSupport.stream(results.spliterator(), false).map(AggregateDatum.class::cast)
				.toList();
	}

	private static BasicDatumCriteria criteria(ObjectDatumStreamMetadata meta, Aggregation agg,
			ZonedDateTime start, ZonedDateTime end) {
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		filter.setAggregation(agg);
		filter.setStartDate(start.toInstant());
		filter.setEndDate(end.toInstant());
		return filter;
	}

	/**
	 * Decimals as plain strings without trailing zeros, to compare by value.
	 */
	private static @Nullable List<String> values(BigDecimal @Nullable [] values) {
		if ( values == null ) {
			return null;
		}
		return Arrays.stream(values)
				.map(v -> (v != null ? v.stripTrailingZeros().toPlainString() : null)).toList();
	}

	private static @Nullable List<@Nullable List<String>> values(BigDecimal @Nullable [][] values) {
		if ( values == null ) {
			return null;
		}
		return Arrays.stream(values).map(JdbcDatumEntityDao_FifteenMinuteTests::values).toList();
	}

	@Test
	public void find_30min_combineSlots() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);

		// @formatter:off
		insertAggregateDatum(log, jdbcTemplate, List.of(
				// both slots, with different status values and overlapping tags
				slot(meta, start, new String[] { "10" }, new String[] { "2", "8", "12" }, "5",
						new String[] { "warn" }, new String[] { "a" }, new String[] { "5", "100", "105" }),
				slot(meta, start.plusMinutes(15), new String[] { "20" }, new String[] { "6", "15", "30" }, "7",
						new String[] { "err" }, new String[] { "b", "a" }, new String[] { "7", "105", "112" }),
				// only the second slot
				slot(meta, start.plusMinutes(45), new String[] { "30" }, new String[] { "3", "29", "31" }, "4",
						new String[] { "ok" }, null, new String[] { "4", "112", "116" }),
				// both slots, the first without a status or a reading
				slot(meta, start.plusMinutes(60), new String[] { "40" }, new String[] { "1", "40", "40" }, "2",
						null, null, null),
				slot(meta, start.plusMinutes(75), new String[] { "50" }, new String[] { "1", "50", "50" }, "3",
						new String[] { "ok" }, null, new String[] { "3", "118", "121" })
				));
		// @formatter:on

		// WHEN
		List<AggregateDatum> results = find(
				criteria(meta, Aggregation.ThirtyMinute, start, start.plusHours(2)));

		// THEN
		// @formatter:off
		then(results)
			.as("One row per half hour with a 15 minute row")
			.extracting(AggregateDatum::getTimestamp)
			.containsExactly(start.toInstant(), start.plusMinutes(30).toInstant(),
					start.plusMinutes(60).toInstant())
			;
		then(results)
			.as("Averages weighted by count")
			.extracting(d -> values(d.getProperties().getInstantaneous()))
			.containsExactly(List.of("17.5"), List.of("30"), List.of("45"))
			;
		then(results)
			.as("Counts added, minimum and maximum of both slots")
			.extracting(d -> values(d.getStatistics().getInstantaneous()))
			.containsExactly(List.of(List.of("8", "8", "30")), List.of(List.of("3", "29", "31")),
					List.of(List.of("2", "40", "50")))
			;
		then(results)
			.as("Accumulation added")
			.extracting(d -> values(d.getProperties().getAccumulating()))
			.containsExactly(List.of("12"), List.of("4"), List.of("5"))
			;
		then(results)
			.as("Readings: differences added, from the first start to the last end, skipping a slot without one")
			.extracting(d -> values(d.getStatistics().getAccumulating()))
			.containsExactly(List.of(List.of("12", "100", "112")), List.of(List.of("4", "112", "116")),
					List.of(List.of("3", "118", "121")))
			;
		then(results)
			.as("Status: the more frequent value, which for two different values is the one that sorts first")
			.extracting(d -> d.getProperties().getStatus())
			.containsExactly(new String[] { "err" }, new String[] { "ok" }, new String[] { "ok" })
			;
		then(results)
			.as("Tags: those of both slots")
			.extracting(d -> d.getProperties().getTags())
			.containsExactly(new String[] { "a", "b" }, null, null)
			;
		// @formatter:on
	}

	@Test
	public void find_30min_storedSlotsOnly() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		List<Datum> datums = new ArrayList<>();
		for ( int i = 0; i < 6; i++ ) {
			datums.add(new DatumEntity(meta.getStreamId(), start.plusMinutes(i * 5).toInstant(), now(),
					propertiesOf(decimalArray("1"), decimalArray(String.valueOf(i)), null, null)));
		}
		insertDatum(log, jdbcTemplate, datums);

		// WHEN
		List<AggregateDatum> results = find(
				criteria(meta, Aggregation.ThirtyMinute, start, start.plusHours(1)));

		// THEN
		// @formatter:off
		then(results)
			.as("Nothing computed from the datum when the 15 minute rows are not stored yet")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void find_30min_dateRangeInsideHalfHours() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		final List<AggregateDatum> slots = new ArrayList<>();
		for ( int i = 0; i < 8; i++ ) {
			// the average of each slot is its index, with a count of 1
			final String w = String.valueOf(i);
			slots.add(slot(meta, start.plusMinutes(i * 15L), new String[] { w },
					new String[] { "1", w, w }, "1", null, null, null));
		}
		insertAggregateDatum(log, jdbcTemplate, slots);

		// from inside the first half hour to inside the last
		final BasicDatumCriteria filter = criteria(meta, Aggregation.ThirtyMinute, start.plusMinutes(10),
				start.plusMinutes(100));
		filter.setWithoutTotalResultsCount(false);
		filter.setMax(10);

		// WHEN
		ObjectDatumStreamFilterResults<Datum, DatumPK> results = dao.findFiltered(filter);

		// THEN
		final List<AggregateDatum> rows = StreamSupport.stream(results.spliterator(), false)
				.map(AggregateDatum.class::cast).toList();
		// @formatter:off
		then(rows)
			.as("The half hours that start in the date range")
			.extracting(AggregateDatum::getTimestamp)
			.containsExactly(start.plusMinutes(30).toInstant(), start.plusMinutes(60).toInstant(),
					start.plusMinutes(90).toInstant())
			;
		then(rows)
			.as("Each half hour combines both its slots, the last one's second slot after the end date")
			.extracting(d -> values(d.getProperties().getInstantaneous()))
			.containsExactly(List.of("2.5"), List.of("4.5"), List.of("6.5"))
			;
		then(results.getTotalResults())
			.as("The half hours that start in the date range counted")
			.isEqualTo(3L)
			;
		// @formatter:on
	}

	@Test
	public void find_rollup_15min_30min_equalHour() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		givenOneMinuteDatumStored(meta, start, 2);

		for ( Aggregation agg : EnumSet.of(Aggregation.FifteenMinute, Aggregation.ThirtyMinute,
				Aggregation.Hour) ) {
			BasicDatumCriteria filter = criteria(meta, agg, start, start.plusHours(2));
			filter.setDatumRollupType(DatumRollupType.All);
			filter.setMax(10);
			filter.setWithoutTotalResultsCount(false);

			// WHEN
			ObjectDatumStreamFilterResults<Datum, DatumPK> results = dao.findFiltered(filter);
			List<AggregateDatum> rows = StreamSupport.stream(results.spliterator(), false)
					.map(AggregateDatum.class::cast).toList();

			// THEN
			// @formatter:off
			then(results.getTotalResults())
				.as("%s rollup count is one row for the stream", agg)
				.isEqualTo(1L)
				;
			then(rows)
				.as("%s rollup is one row", agg)
				.hasSize(1)
				.element(0)
				.as("%s rollup average of every minute", agg)
				.returns(List.of("29.5"), d -> values(d.getProperties().getInstantaneous()))
				.as("%s rollup count, minimum and maximum", agg)
				.returns(List.of(List.of("120", "0", "59")), d -> values(d.getStatistics().getInstantaneous()))
				.as("%s rollup accumulation", agg)
				.returns(List.of("240"), d -> values(d.getProperties().getAccumulating()))
				.as("%s rollup reading", agg)
				.returns(List.of(List.of("240", "0", "240")), d -> values(d.getStatistics().getAccumulating()))
				;
			// @formatter:on
		}
	}

	@Test
	public void find_hour_recalc_equalsStored() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		givenOneMinuteDatumStored(meta, start, 3);

		// WHEN
		List<AggregateDatum> stored = find(criteria(meta, Aggregation.Hour, start, start.plusHours(3)));
		BasicDatumCriteria recalc = criteria(meta, Aggregation.Hour, start, start.plusHours(3));
		recalc.setRecalculateAggregate(true);
		List<AggregateDatum> computed = find(recalc);

		// THEN
		// @formatter:off
		then(stored)
			.as("Stored hours")
			.hasSize(3)
			;
		then(computed)
			.as("Hours computed from the datum")
			.extracting(AggregateDatum::getTimestamp)
			.containsExactlyElementsOf(stored.stream().map(AggregateDatum::getTimestamp).toList())
			;
		for ( int i = 0; i < stored.size(); i++ ) {
			AggregateDatum s = stored.get(i);
			then(computed.get(i))
				.as("Computed hour %d averages", i)
				.returns(values(s.getProperties().getInstantaneous()), d -> values(d.getProperties().getInstantaneous()))
				.as("Computed hour %d accumulation", i)
				.returns(values(s.getProperties().getAccumulating()), d -> values(d.getProperties().getAccumulating()))
				.as("Computed hour %d counts, minimums and maximums", i)
				.returns(values(s.getStatistics().getInstantaneous()), d -> values(d.getStatistics().getInstantaneous()))
				.as("Computed hour %d readings", i)
				.returns(values(s.getStatistics().getAccumulating()), d -> values(d.getStatistics().getAccumulating()))
				;
		}
		// @formatter:on
	}

	@Test
	public void find_15min_recalc_equalsStored() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		givenOneMinuteDatumStored(meta, start, 1);

		// WHEN
		List<AggregateDatum> stored = find(
				criteria(meta, Aggregation.FifteenMinute, start, start.plusHours(1)));
		BasicDatumCriteria recalc = criteria(meta, Aggregation.FifteenMinute, start, start.plusHours(1));
		recalc.setRecalculateAggregate(true);
		List<AggregateDatum> computed = find(recalc);

		// THEN
		// @formatter:off
		then(stored)
			.as("Stored 15 minute rows")
			.hasSize(4)
			.allSatisfy(d -> then(d.getStatistics().getAccumulating())
					.as("Stored rows have readings")
					.isNotNull())
			;
		then(computed)
			.as("15 minute rows computed from the datum, at the same times")
			.extracting(AggregateDatum::getTimestamp)
			.containsExactlyElementsOf(stored.stream().map(AggregateDatum::getTimestamp).toList())
			;
		then(computed)
			.as("Computed averages equal the stored ones")
			.extracting(d -> values(d.getProperties().getInstantaneous()))
			.containsExactlyElementsOf(stored.stream().map(d -> values(d.getProperties().getInstantaneous())).toList())
			;
		then(computed)
			.as("Computed accumulation equals the stored")
			.extracting(d -> values(d.getProperties().getAccumulating()))
			.containsExactlyElementsOf(stored.stream().map(d -> values(d.getProperties().getAccumulating())).toList())
			;
		then(computed)
			.as("Computed counts, minimums and maximums equal the stored ones")
			.extracting(d -> values(d.getStatistics().getInstantaneous()))
			.containsExactlyElementsOf(stored.stream().map(d -> values(d.getStatistics().getInstantaneous())).toList())
			;
		// @formatter:on
	}

	@Test
	public void find_computedSpan_maxHours() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		dao.setMaxMinuteAggregationHours(2);

		// THEN
		for ( Aggregation agg : EnumSet.of(Aggregation.FiveMinute, Aggregation.TenMinute) ) {
			// @formatter:off
			thenIllegalArgumentException()
				.as("%s computed from the datum limited to the maximum hours", agg)
				.isThrownBy(() -> dao.findFiltered(criteria(meta, agg, start, start.plusHours(3))))
				.withMessageContaining("2 hours")
				;
			// @formatter:on
		}
		for ( Aggregation agg : EnumSet.of(Aggregation.FifteenMinute, Aggregation.ThirtyMinute,
				Aggregation.Hour) ) {
			// @formatter:off
			thenNoException()
				.as("%s read from stored rows over more than the maximum hours", agg)
				.isThrownBy(() -> dao.findFiltered(criteria(meta, agg, start, start.plusDays(3))))
				;
			// @formatter:on

			BasicDatumCriteria recalc = criteria(meta, agg, start, start.plusHours(3));
			recalc.setRecalculateAggregate(true);
			// @formatter:off
			thenIllegalArgumentException()
				.as("%s recalculated from the datum limited to the maximum hours", agg)
				.isThrownBy(() -> dao.findFiltered(recalc))
				.withMessageContaining("2 hours")
				;
			// @formatter:on
		}
	}

	@Test
	public void find_15min_mostRecent() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta1 = givenStream(TEST_NODE_ID, "s/1");
		final ObjectDatumStreamMetadata meta2 = givenStream(TEST_NODE_ID, "s/2");
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		List<AggregateDatum> slots = new ArrayList<>();
		for ( int i = 0; i < 4; i++ ) {
			slots.add(slot(meta1, start.plusMinutes(i * 15), new String[] { String.valueOf(i) },
					new String[] { "1", "0", "0" }, "1", null, null, null));
		}
		slots.add(slot(meta2, start.plusMinutes(15), new String[] { "9" },
				new String[] { "1", "0", "0" }, "1", null, null, null));
		insertAggregateDatum(log, jdbcTemplate, slots);

		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeId(TEST_NODE_ID);
		filter.setAggregation(Aggregation.FifteenMinute);
		filter.setMostRecent(true);

		// WHEN
		List<AggregateDatum> results = find(filter);

		// THEN
		// @formatter:off
		then(results)
			.as("The most recent 15 minute row of each stream")
			.extracting(AggregateDatum::getStreamId, AggregateDatum::getTimestamp)
			.containsExactlyInAnyOrder(
					tuple(meta1.getStreamId(), start.plusMinutes(45).toInstant()),
					tuple(meta2.getStreamId(), start.plusMinutes(15).toInstant()))
			;
		// @formatter:on
	}

	/**
	 * A 15 minute row with an average of {@code w} from a count of 1, and an
	 * accumulation of {@code wh}.
	 */
	private static AggregateDatum quarter(ObjectDatumStreamMetadata meta, ZonedDateTime ts, String w,
			String wh) {
		return slot(meta, ts, new String[] { w }, new String[] { "1", w, w }, wh, null, null, null);
	}

	private static BasicDatumCriteria mostRecentHalfHourCriteria() {
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeId(TEST_NODE_ID);
		filter.setAggregation(Aggregation.ThirtyMinute);
		filter.setMostRecent(true);
		return filter;
	}

	@Test
	public void find_30min_mostRecent() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta1 = givenStream(TEST_NODE_ID, "s/1");
		final ObjectDatumStreamMetadata meta2 = givenStream(TEST_NODE_ID, "s/2");
		final ObjectDatumStreamMetadata meta3 = givenStream(TEST_NODE_ID, "s/3");
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);

		// @formatter:off
		insertAggregateDatum(log, jdbcTemplate, List.of(
				// both rows of the newest half hour
				quarter(meta1, start, "1", "10"),
				quarter(meta1, start.plusMinutes(15), "2", "20"),
				quarter(meta1, start.plusMinutes(30), "3", "30"),
				quarter(meta1, start.plusMinutes(45), "5", "50"),
				// only the first row of the newest half hour
				quarter(meta2, start, "1", "10"),
				quarter(meta2, start.plusMinutes(15), "2", "20"),
				quarter(meta2, start.plusMinutes(30), "7", "70"),
				// only the second row of the newest half hour
				quarter(meta3, start, "1", "10"),
				quarter(meta3, start.plusMinutes(15), "2", "20"),
				quarter(meta3, start.plusMinutes(45), "9", "90")
				));
		// @formatter:on

		final BasicDatumCriteria filter = mostRecentHalfHourCriteria();
		filter.setWithoutTotalResultsCount(false);
		filter.setMax(10);

		// WHEN
		ObjectDatumStreamFilterResults<Datum, DatumPK> results = dao.findFiltered(filter);

		// THEN
		final List<AggregateDatum> rows = StreamSupport.stream(results.spliterator(), false)
				.map(AggregateDatum.class::cast).toList();
		final Instant halfHour = start.plusMinutes(30).toInstant();
		// @formatter:off
		then(rows)
			.as("The most recent half hour of each stream, from the rows it has")
			.extracting(AggregateDatum::getStreamId, AggregateDatum::getTimestamp,
					d -> values(d.getProperties().getInstantaneous()),
					d -> values(d.getProperties().getAccumulating()))
			.containsExactlyInAnyOrder(
					tuple(meta1.getStreamId(), halfHour, List.of("4"), List.of("80")),
					tuple(meta2.getStreamId(), halfHour, List.of("7"), List.of("70")),
					tuple(meta3.getStreamId(), halfHour, List.of("9"), List.of("90")))
			;
		then(results.getTotalResults())
			.as("One half hour counted for each stream")
			.isEqualTo(3L)
			;
		// @formatter:on
	}

	@Test
	public void find_30min_mostRecent_dateRange() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta1 = givenStream(TEST_NODE_ID, "s/1");
		final ObjectDatumStreamMetadata meta2 = givenStream(TEST_NODE_ID, "s/2");
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);

		// @formatter:off
		insertAggregateDatum(log, jdbcTemplate, List.of(
				// a half hour in the date range, and one after it
				quarter(meta1, start, "1", "10"),
				quarter(meta1, start.plusMinutes(15), "2", "20"),
				quarter(meta1, start.plusMinutes(30), "3", "30"),
				quarter(meta1, start.plusMinutes(45), "5", "50"),
				// a half hour that starts before the date range, its second row inside it
				quarter(meta2, start.minusMinutes(30), "6", "60"),
				quarter(meta2, start.minusMinutes(15), "8", "80")
				));
		// @formatter:on

		// from inside the half hour before the first to inside the first
		final BasicDatumCriteria filter = mostRecentHalfHourCriteria();
		filter.setStartDate(start.minusMinutes(20).toInstant());
		filter.setEndDate(start.plusMinutes(20).toInstant());

		// WHEN
		List<AggregateDatum> results = find(filter);

		// THEN
		// @formatter:off
		then(results)
			.as("The most recent half hour that starts in the date range, for the streams with one")
			.extracting(AggregateDatum::getStreamId, AggregateDatum::getTimestamp,
					d -> values(d.getProperties().getInstantaneous()))
			.containsExactly(tuple(meta1.getStreamId(), start.toInstant(), List.of("1.5")))
			;
		// @formatter:on
	}

	@Test
	public void find_30min_mostRecent_virtual() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta1 = givenStream(TEST_NODE_ID, "s/1");
		final ObjectDatumStreamMetadata meta2 = givenStream(TEST_NODE_ID, "s/2");
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		givenOneMinuteDatumStored(meta1, start, 1);
		givenOneMinuteDatumStored(meta2, start, 1);

		final BasicDatumCriteria filter = mostRecentHalfHourCriteria();
		filter.setSourceIds(new String[] { "s/1", "s/2" });
		filter.setSourceIdMaps(new String[] { "V:s/1,s/2" });
		filter.setCombiningType(CombiningType.Sum);

		// WHEN
		List<AggregateDatum> results = find(filter);

		// THEN
		// @formatter:off
		then(results)
			.as("One virtual row, from the most recent half hour of each stream")
			.extracting(AggregateDatum::getTimestamp)
			.containsExactly(start.plusMinutes(30).toInstant())
			;
		then(results)
			.as("Virtual average adds the two streams' half hours")
			.extracting(d -> values(d.getProperties().getInstantaneous()))
			.containsExactly(List.of("89"))
			;
		then(results)
			.as("Virtual accumulation adds the two streams' half hours")
			.extracting(d -> values(d.getProperties().getAccumulating()))
			.containsExactly(List.of("120"))
			;
		// @formatter:on
	}

	@Test
	public void find_localDates_quarterHourZone() {
		// GIVEN
		setupTestLocation(NEPAL_LOC_ID, NEPAL_TZ);
		setupTestNode(NEPAL_NODE_ID, NEPAL_LOC_ID);
		final ObjectDatumStreamMetadata meta = givenStream(NEPAL_NODE_ID, TEST_SOURCE_ID);

		// 15 minute rows from 04:00 to 05:45 UTC, which is 09:45 to 11:30 in Nepal
		final ZonedDateTime utcStart = ZonedDateTime.of(2020, 6, 1, 4, 0, 0, 0, ZoneOffset.UTC);
		List<AggregateDatum> slots = new ArrayList<>();
		for ( int i = 0; i < 8; i++ ) {
			slots.add(slot(meta, utcStart.plusMinutes(i * 15), new String[] { String.valueOf(i) },
					new String[] { "1", String.valueOf(i), String.valueOf(i) }, "1", null, null, null));
		}
		insertAggregateDatum(log, jdbcTemplate, slots);

		final LocalDateTime localStart = LocalDateTime.of(2020, 6, 1, 10, 0);

		// WHEN
		BasicDatumCriteria filter15 = new BasicDatumCriteria();
		filter15.setNodeId(NEPAL_NODE_ID);
		filter15.setSourceId(TEST_SOURCE_ID);
		filter15.setAggregation(Aggregation.FifteenMinute);
		filter15.setLocalStartDate(localStart);
		filter15.setLocalEndDate(localStart.plusHours(1));
		List<AggregateDatum> results15 = find(filter15);

		BasicDatumCriteria filter30 = filter15.clone();
		filter30.setAggregation(Aggregation.ThirtyMinute);
		List<AggregateDatum> results30 = find(filter30);

		// THEN
		// @formatter:off
		then(results15)
			.as("The 15 minute rows of the local hour: 04:15 to 05:00 UTC")
			.extracting(AggregateDatum::getTimestamp)
			.containsExactly(utcStart.plusMinutes(15).toInstant(), utcStart.plusMinutes(30).toInstant(),
					utcStart.plusMinutes(45).toInstant(), utcStart.plusMinutes(60).toInstant())
			;
		then(results30)
			.as("The half hours are UTC half hours, as the slots computed from the datum are; those "
					+ "that start in the local hour start at 04:30 and 05:00 UTC")
			.extracting(AggregateDatum::getTimestamp)
			.containsExactly(utcStart.plusMinutes(30).toInstant(), utcStart.plusMinutes(60).toInstant())
			;
		then(results30)
			.as("Each half hour combines its two 15 minute rows")
			.extracting(d -> values(d.getStatistics().getInstantaneous()))
			.containsExactly(List.of(List.of("2", "2", "3")), List.of(List.of("2", "4", "5")))
			;
		// @formatter:on
	}

	@Test
	public void findStream_30min() throws IOException {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		givenOneMinuteDatumStored(meta, start, 1);

		BasicDatumCriteria filter = criteria(meta, Aggregation.ThirtyMinute, start, start.plusHours(1));
		final BasicStreamDatumFilteredResultsProcessor processor = new BasicStreamDatumFilteredResultsProcessor();

		// WHEN
		dao.findFilteredStream(filter, processor, null, null, null);
		List<AggregateDatum> expected = find(filter);

		// THEN
		// @formatter:off
		then(processor.getData())
			.as("The stream query returns the half hours")
			.hasSize(2)
			.extracting(StreamDatum::getTimestamp)
			.containsExactlyElementsOf(expected.stream().map(AggregateDatum::getTimestamp).toList())
			;
		then(processor.getData())
			.as("The stream query returns the half hour averages")
			.extracting(d -> values(d.getProperties().getInstantaneous()))
			.containsExactly(List.of("14.5"), List.of("44.5"))
			;
		// @formatter:on
	}

	@Test
	public void find_30min_virtual() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta1 = givenStream(TEST_NODE_ID, "s/1");
		final ObjectDatumStreamMetadata meta2 = givenStream(TEST_NODE_ID, "s/2");
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		givenOneMinuteDatumStored(meta1, start, 1);
		givenOneMinuteDatumStored(meta2, start, 1);

		BasicDatumCriteria filter = criteria(meta1, Aggregation.ThirtyMinute, start, start.plusHours(1));
		filter.setSourceIds(new String[] { "s/1", "s/2" });
		filter.setSourceIdMaps(new String[] { "V:s/1,s/2" });
		filter.setCombiningType(CombiningType.Sum);

		// WHEN
		List<AggregateDatum> results = find(filter);

		// THEN
		// @formatter:off
		then(results)
			.as("One virtual row per half hour")
			.extracting(AggregateDatum::getTimestamp)
			.containsExactly(start.toInstant(), start.plusMinutes(30).toInstant())
			;
		then(results)
			.as("Virtual averages add the two streams' half hours")
			.extracting(d -> values(d.getProperties().getInstantaneous()))
			.containsExactly(List.of("29"), List.of("89"))
			;
		then(results)
			.as("Virtual accumulation adds the two streams' half hours")
			.extracting(d -> values(d.getProperties().getAccumulating()))
			.containsExactly(List.of("120"), List.of("120"))
			;
		// @formatter:on
	}

	@Test
	public void find_15min_noDatum_inDateRange() {
		// GIVEN
		setupTestNode();
		final ObjectDatumStreamMetadata meta = givenStream(TEST_NODE_ID, TEST_SOURCE_ID);
		final ZonedDateTime start = ZonedDateTime.of(2020, 6, 1, 10, 0, 0, 0, ZoneOffset.UTC);
		givenOneMinuteDatumStored(meta, start, 1);

		// WHEN
		List<AggregateDatum> before = find(
				criteria(meta, Aggregation.ThirtyMinute, start.minus(Duration.ofHours(2)), start));
		List<AggregateDatum> after = find(
				criteria(meta, Aggregation.FifteenMinute, start.plusHours(1), start.plusHours(2)));

		// THEN
		// @formatter:off
		then(before)
			.as("No half hours before the stored rows")
			.isEmpty()
			;
		then(after)
			.as("No 15 minute rows after the stored rows")
			.isEmpty()
			;
		// @formatter:on
	}

}
