/* ==================================================================
 * DaoQueryBiz_AggregationTests.java - 10/12/2026 11:00:00 am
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

package net.solarnetwork.central.query.biz.dao.test;

import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.StreamDatumFilterCommand;
import net.solarnetwork.central.datum.v2.dao.BasicObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.DatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.MaterializedViewCriteria;
import net.solarnetwork.central.datum.v2.dao.ReadingDatumDao;
import net.solarnetwork.central.datum.v2.support.BasicStreamDatumFilteredResultsProcessor;
import net.solarnetwork.central.query.biz.dao.DaoQueryBiz;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * Test cases for the aggregation levels {@link DaoQueryBiz} queries the datum
 * DAO with.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoQueryBiz_AggregationTests {

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private DatumStreamMetadataDao metaDao;

	@Mock
	private ReadingDatumDao readingDao;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Captor
	private ArgumentCaptor<DatumCriteria> criteriaCaptor;

	private DaoQueryBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoQueryBiz(datumDao, metaDao, readingDao, nodeOwnershipDao);
	}

	/**
	 * Test the aggregation the datum DAO is queried with, for the default
	 * {@code maxDaysForMinuteAggregation} of 7 days and
	 * {@code maxDaysForHourAggregation} of 31 days.
	 *
	 * <p>
	 * The {@code FifteenMinute} and {@code ThirtyMinute} levels are read from
	 * stored 15 minute aggregates, so they are restricted like {@code Hour},
	 * while the finer minute levels are computed from the datum and restricted
	 * to {@code Hour} past 7 days.
	 * </p>
	 */
	@ParameterizedTest
	@CsvSource({
	// @formatter:off
		"FiveMinute,    7,  FiveMinute",
		"FiveMinute,    8,  Hour",
		"TenMinute,     8,  Hour",
		"FiveMinute,    32, Day",
		"FifteenMinute, 7,  FifteenMinute",
		"FifteenMinute, 8,  FifteenMinute",
		"FifteenMinute, 31, FifteenMinute",
		"FifteenMinute, 32, Day",
		"ThirtyMinute,  8,  ThirtyMinute",
		"ThirtyMinute,  31, ThirtyMinute",
		"ThirtyMinute,  32, Day",
		"Hour,          31, Hour",
		"Hour,          32, Day",
		// @formatter:on
	})
	public void findFilteredAggregateGeneralNodeDatum_enforcedAggregation(Aggregation agg, int days,
			Aggregation expected) {
		// GIVEN
		given(datumDao.findFiltered(any()))
				.willReturn(new BasicObjectDatumStreamFilterResults<>(emptyMap(), emptyList()));

		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setAggregate(agg);
		filter.setNodeId(1L);
		filter.setStartDate(Instant.now().truncatedTo(ChronoUnit.HOURS));
		filter.setEndDate(filter.getStartDate().plus(Duration.ofDays(days)));

		// WHEN
		biz.findFilteredAggregateGeneralNodeDatum(filter, null, null, null);

		// THEN
		then(datumDao).should().findFiltered(criteriaCaptor.capture());
		// @formatter:off
		and.then(criteriaCaptor.getValue())
			.as("Aggregation queried for %s over %d days", agg, days)
			.returns(expected, DatumCriteria::getAggregation)
			.as("Stored aggregates read")
			.isInstanceOfSatisfying(MaterializedViewCriteria.class, c -> and.then(c.isRecalculateAggregate())
					.as("Recalculation is not requested")
					.isFalse())
			;
		// @formatter:on
	}

	/**
	 * Test the aggregation the datum DAO is queried with when
	 * {@code maxDaysForMinuteAggregation} is {@literal 0}, which does not
	 * restrict the minute levels, while {@code maxDaysForHourAggregation} still
	 * restricts them past its default of 31 days.
	 */
	@ParameterizedTest
	@CsvSource({
	// @formatter:off
		"FiveMinute,    8,  FiveMinute",
		"TenMinute,     31, TenMinute",
		"FiveMinute,    32, Day",
		// @formatter:on
	})
	public void findFilteredAggregateGeneralNodeDatum_enforcedAggregation_minuteUnrestricted(
			Aggregation agg, int days, Aggregation expected) {
		// GIVEN
		biz.setMaxDaysForMinuteAggregation(0);
		given(datumDao.findFiltered(any()))
				.willReturn(new BasicObjectDatumStreamFilterResults<>(emptyMap(), emptyList()));

		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setAggregate(agg);
		filter.setNodeId(1L);
		filter.setStartDate(Instant.now().truncatedTo(ChronoUnit.HOURS));
		filter.setEndDate(filter.getStartDate().plus(Duration.ofDays(days)));

		// WHEN
		biz.findFilteredAggregateGeneralNodeDatum(filter, null, null, null);

		// THEN
		then(datumDao).should().findFiltered(criteriaCaptor.capture());
		// @formatter:off
		and.then(criteriaCaptor.getValue())
			.as("Aggregation queried for %s over %d days with no minute limit", agg, days)
			.returns(expected, DatumCriteria::getAggregation)
			;
		// @formatter:on
	}

	@Test
	public void findFilteredStreamDatum_storedAggregates() throws IOException {
		// GIVEN
		StreamDatumFilterCommand filter = new StreamDatumFilterCommand();
		filter.setAggregation(Aggregation.FifteenMinute);
		filter.setNodeId(1L);
		filter.setStartDate(Instant.now().truncatedTo(ChronoUnit.HOURS));
		filter.setEndDate(filter.getStartDate().plus(Duration.ofDays(1)));
		BasicStreamDatumFilteredResultsProcessor processor = new BasicStreamDatumFilteredResultsProcessor();

		// WHEN
		biz.findFilteredStreamDatum(filter, processor, null, null, null);

		// THEN
		then(datumDao).should().findFilteredStream(criteriaCaptor.capture(), same(processor), isNull(),
				isNull(), isNull());
		// @formatter:off
		and.then(criteriaCaptor.getValue())
			.as("Aggregation queried")
			.returns(Aggregation.FifteenMinute, DatumCriteria::getAggregation)
			.as("Stored aggregates read")
			.isInstanceOfSatisfying(MaterializedViewCriteria.class, c -> and.then(c.isRecalculateAggregate())
					.as("Recalculation is not requested")
					.isFalse())
			;
		// @formatter:on
	}

}
