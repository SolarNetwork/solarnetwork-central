/* ==================================================================
 * DaoQueryBiz_AggregationTests.java - 17/12/2026 6:24:10 am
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

import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.v2.dao.BasicObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.DatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.ReadingDatumDao;
import net.solarnetwork.central.datum.v2.domain.Datum;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.query.biz.dao.DaoQueryBiz;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * Test cases for the aggregation level {@link DaoQueryBiz} enforces on
 * aggregate datum queries.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoQueryBiz_AggregationTests {

	private static final Long TEST_NODE_ID = 1L;
	private static final Long TEST_LOC_ID = 2L;
	private static final String TEST_SOURCE_ID = "test.source";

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

	private static BasicObjectDatumStreamFilterResults<Datum, DatumPK> emptyResults() {
		return new BasicObjectDatumStreamFilterResults<>(Map.<UUID, ObjectDatumStreamMetadata> of(),
				List.<Datum> of());
	}

	@Test
	public void location_mostRecent_hour_noDates() {
		// GIVEN
		given(datumDao.findFiltered(any())).willReturn(emptyResults());

		// WHEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setLocationId(TEST_LOC_ID);
		filter.setSourceId(TEST_SOURCE_ID);
		filter.setAggregate(Aggregation.Hour);
		filter.setMostRecent(true);
		biz.findAggregateGeneralLocationDatum(filter, null, null, null);

		// THEN
		then(datumDao).should().findFiltered(criteriaCaptor.capture());
		// @formatter:off
		and.then(criteriaCaptor.getValue())
			.as("Query is for location streams")
			.returns(ObjectDatumKind.Location, from(DatumCriteria::getObjectKind))
			.as("Query is for most recent")
			.returns(true, from(DatumCriteria::isMostRecent))
			.as("Requested aggregation kept for most recent query without dates")
			.returns(Aggregation.Hour, from(DatumCriteria::getAggregation))
			;
		// @formatter:on
	}

	@Test
	public void location_hour_noDates() {
		// GIVEN
		given(datumDao.findFiltered(any())).willReturn(emptyResults());

		// WHEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setLocationId(TEST_LOC_ID);
		filter.setSourceId(TEST_SOURCE_ID);
		filter.setAggregate(Aggregation.Hour);
		biz.findAggregateGeneralLocationDatum(filter, null, null, null);

		// THEN
		then(datumDao).should().findFiltered(criteriaCaptor.capture());
		// @formatter:off
		and.then(criteriaCaptor.getValue())
			.as("Query is for location streams")
			.returns(ObjectDatumKind.Location, from(DatumCriteria::getObjectKind))
			.as("Query is not for most recent")
			.returns(false, from(DatumCriteria::isMostRecent))
			.as("Aggregation forced to Day for query without dates")
			.returns(Aggregation.Day, from(DatumCriteria::getAggregation))
			;
		// @formatter:on
	}

	@Test
	public void location_mostRecent_hour_longDateRange() {
		// GIVEN
		given(datumDao.findFiltered(any())).willReturn(emptyResults());

		// WHEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setLocationId(TEST_LOC_ID);
		filter.setSourceId(TEST_SOURCE_ID);
		filter.setAggregate(Aggregation.Hour);
		filter.setMostRecent(true);
		filter.setEndDate(Instant.now().truncatedTo(ChronoUnit.HOURS));
		filter.setStartDate(filter.getEndDate().minus(1000, ChronoUnit.DAYS));
		biz.findAggregateGeneralLocationDatum(filter, null, null, null);

		// THEN
		then(datumDao).should().findFiltered(criteriaCaptor.capture());
		// @formatter:off
		and.then(criteriaCaptor.getValue())
			.as("Query is for most recent")
			.returns(true, from(DatumCriteria::isMostRecent))
			.as("Requested aggregation kept for most recent query over a long date range")
			.returns(Aggregation.Hour, from(DatumCriteria::getAggregation))
			;
		// @formatter:on
	}

	@Test
	public void node_mostRecent_hour_noDates() {
		// GIVEN
		given(datumDao.findFiltered(any())).willReturn(emptyResults());

		// WHEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setNodeId(TEST_NODE_ID);
		filter.setSourceId(TEST_SOURCE_ID);
		filter.setAggregate(Aggregation.Hour);
		filter.setMostRecent(true);
		biz.findFilteredAggregateGeneralNodeDatum(filter, null, null, null);

		// THEN
		then(datumDao).should().findFiltered(criteriaCaptor.capture());
		// @formatter:off
		and.then(criteriaCaptor.getValue())
			.as("Query is for node streams")
			.returns(ObjectDatumKind.Node, from(DatumCriteria::getObjectKind))
			.as("Query is for most recent")
			.returns(true, from(DatumCriteria::isMostRecent))
			.as("Requested aggregation kept for most recent query without dates")
			.returns(Aggregation.Hour, from(DatumCriteria::getAggregation))
			;
		// @formatter:on
	}

}
