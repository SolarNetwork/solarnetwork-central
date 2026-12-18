/* ==================================================================
 * DaoDatumMetadataBiz_LocationMetadataTests.java - 17/12/2026 8:05:24 am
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

package net.solarnetwork.central.datum.biz.dao.test;

import static net.solarnetwork.central.datum.biz.dao.DaoDatumMetadataBiz.LOCATION_METADATA_MAX_RESULTS;
import static net.solarnetwork.central.datum.biz.dao.DaoDatumMetadataBiz.LOCATION_METADATA_CRITERIA_REQUIRED_MESSAGE;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.common.dao.LocationRequestDao;
import net.solarnetwork.central.datum.biz.dao.DaoDatumMetadataBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.datum.v2.support.DatumJsonUtils;
import net.solarnetwork.central.domain.SolarLocation;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the {@link DaoDatumMetadataBiz} location datum metadata
 * search.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoDatumMetadataBiz_LocationMetadataTests {

	@Mock
	private DatumStreamMetadataDao metaDao;

	@Mock
	private LocationRequestDao locationRequestDao;

	@Captor
	private ArgumentCaptor<ObjectStreamCriteria> criteriaCaptor;

	private DaoDatumMetadataBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoDatumMetadataBiz(metaDao, locationRequestDao,
				DatumJsonUtils.DATUM_JSON_OBJECT_MAPPER);
	}

	private void givenDaoResults() {
		given(metaDao.findFilteredDatumStreamMetadata(any(), any()))
				.willReturn(new BasicFilterResults<>(List.of()));
	}

	private void thenCriteriaRequired(DatumFilterCommand filter, String desc) {
		// WHEN
		Throwable t = catchThrowable(
				() -> biz.findGeneralLocationDatumMetadata(filter, null, null, null));

		// THEN
		// @formatter:off
		and.then(t)
			.as(desc)
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage(LOCATION_METADATA_CRITERIA_REQUIRED_MESSAGE)
			;
		then(metaDao).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void find_noCriteria() {
		thenCriteriaRequired(new DatumFilterCommand(), "Search without criteria is not allowed");
	}

	@Test
	public void find_tagsOnly() {
		// GIVEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setTags(new String[] { "weather" });

		thenCriteriaRequired(filter, "Search with only tags is not allowed");
	}

	@Test
	public void find_blankNameAndTags() {
		// GIVEN
		SolarLocation loc = new SolarLocation();
		loc.setName(" ");
		DatumFilterCommand filter = new DatumFilterCommand(loc);
		filter.setTags(new String[] { "weather" });

		thenCriteriaRequired(filter, "Blank location name does not count as search criteria");
	}

	@Test
	public void find_emptyLocationIds() {
		// GIVEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setLocationIds(new Long[0]);

		thenCriteriaRequired(filter, "Empty location IDs do not count as search criteria");
	}

	@Test
	public void find_locationId_noMax() {
		// GIVEN
		givenDaoResults();

		// WHEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setLocationId(1L);
		biz.findGeneralLocationDatumMetadata(filter, null, null, null);

		// THEN
		// @formatter:off
		then(metaDao).should().findFilteredDatumStreamMetadata(criteriaCaptor.capture(), any());
		and.then(criteriaCaptor.getValue())
			.as("Location kind searched")
			.returns(ObjectDatumKind.Location, from(ObjectStreamCriteria::getObjectKind))
			.as("Location ID passed to DAO")
			.returns(new Long[] { 1L }, from(ObjectStreamCriteria::getLocationIds))
			.as("Max limit applied when no max given")
			.returns(LOCATION_METADATA_MAX_RESULTS, from(ObjectStreamCriteria::getMax))
			;
		// @formatter:on
	}

	@Test
	public void find_sourceId_nonPositiveMax() {
		// GIVEN
		givenDaoResults();

		// WHEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setSourceId("/weather");
		biz.findGeneralLocationDatumMetadata(filter, null, null, 0);

		// THEN
		// @formatter:off
		then(metaDao).should().findFilteredDatumStreamMetadata(criteriaCaptor.capture(), any());
		and.then(criteriaCaptor.getValue())
			.as("Source ID passed to DAO")
			.returns(new String[] { "/weather" }, from(ObjectStreamCriteria::getSourceIds))
			.as("Max limit applied in place of a non-positive max")
			.returns(LOCATION_METADATA_MAX_RESULTS, from(ObjectStreamCriteria::getMax))
			;
		// @formatter:on
	}

	@Test
	public void find_maxAboveLimit() {
		// GIVEN
		givenDaoResults();

		// WHEN
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setLocationId(1L);
		biz.findGeneralLocationDatumMetadata(filter, null, null, LOCATION_METADATA_MAX_RESULTS + 1);

		// THEN
		// @formatter:off
		then(metaDao).should().findFilteredDatumStreamMetadata(criteriaCaptor.capture(), any());
		and.then(criteriaCaptor.getValue())
			.as("Max capped at the limit")
			.returns(LOCATION_METADATA_MAX_RESULTS, from(ObjectStreamCriteria::getMax))
			;
		// @formatter:on
	}

	@Test
	public void find_nameAndTags_givenMaxAndOffset() {
		// GIVEN
		givenDaoResults();

		// WHEN
		SolarLocation loc = new SolarLocation();
		loc.setName("Wellington");
		DatumFilterCommand filter = new DatumFilterCommand(loc);
		filter.setTags(new String[] { "weather" });
		biz.findGeneralLocationDatumMetadata(filter, null, 10L, 5);

		// THEN
		// @formatter:off
		then(metaDao).should().findFilteredDatumStreamMetadata(criteriaCaptor.capture(), any());
		and.then(criteriaCaptor.getValue())
			.as("Given max passed to DAO")
			.returns(5, from(ObjectStreamCriteria::getMax))
			.as("Given offset passed to DAO")
			.returns(10L, from(ObjectStreamCriteria::getOffset))
			.as("Location name passed to DAO")
			.returns("Wellington", from(c -> c.getLocation().getName()))
			;
		// @formatter:on
	}

	@Test
	public void find_locationValue() {
		// GIVEN
		givenDaoResults();

		// WHEN
		SolarLocation loc = new SolarLocation();
		loc.setTimeZoneId("Pacific/Auckland");
		DatumFilterCommand filter = new DatumFilterCommand(loc);
		biz.findGeneralLocationDatumMetadata(filter, null, null, null);

		// THEN
		// @formatter:off
		then(metaDao).should().findFilteredDatumStreamMetadata(criteriaCaptor.capture(), any());
		and.then(criteriaCaptor.getValue())
			.as("Location time zone passed to DAO")
			.returns("Pacific/Auckland", from(c -> c.getLocation().getTimeZoneId()))
			;
		// @formatter:on
	}

}
