/* ==================================================================
 * LocationMetadataControllerTests.java - 17/12/2026 7:31:12 am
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

package net.solarnetwork.central.query.web.api.test;

import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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
import net.solarnetwork.central.datum.biz.DatumMetadataBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilter;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.LocationSourcePK;
import net.solarnetwork.central.domain.SolarLocation;
import net.solarnetwork.central.query.web.api.LocationMetadataController;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Location;
import net.solarnetwork.domain.Result;

/**
 * Test cases for the {@link LocationMetadataController} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class LocationMetadataControllerTests {

	@Mock
	private DatumMetadataBiz datumMetadataBiz;

	@Captor
	private ArgumentCaptor<GeneralLocationDatumMetadataFilter> filterCaptor;

	private LocationMetadataController controller;

	@BeforeEach
	public void setup() {
		controller = new LocationMetadataController(datumMetadataBiz);
	}

	private void givenBizResults() {
		given(datumMetadataBiz.findGeneralLocationDatumMetadata(any(), any(), any(), any()))
				.willReturn(new BasicFilterResults<>(List.of()));
	}

	@Test
	public void find_defaultMax() {
		// GIVEN
		givenBizResults();

		// WHEN
		DatumFilterCommand criteria = new DatumFilterCommand();
		criteria.setLocationId(1L);
		Result<FilterResults<GeneralLocationDatumMetadataFilterMatch, LocationSourcePK>> result = controller
				.findGeneralLocations(null, criteria);

		// THEN
		// @formatter:off
		then(datumMetadataBiz).should().findGeneralLocationDatumMetadata(filterCaptor.capture(),
				any(), isNull(), eq(LocationMetadataController.DEFAULT_MAX_RESULTS));
		and.then(filterCaptor.getValue())
			.as("Location IDs passed to biz")
			.returns(new Long[] { 1L }, from(GeneralLocationDatumMetadataFilter::getLocationIds))
			;
		and.then(result)
			.as("Result returned")
			.isNotNull()
			.returns(true, from(Result::getSuccess))
			;
		// @formatter:on
	}

	@Test
	public void find_givenMaxAndOffset() {
		// GIVEN
		givenBizResults();

		// WHEN
		DatumFilterCommand criteria = new DatumFilterCommand();
		criteria.setSourceId("/weather");
		criteria.setMax(5);
		criteria.setOffset(10L);
		controller.findGeneralLocations(null, criteria);

		// THEN
		// @formatter:off
		then(datumMetadataBiz).should().findGeneralLocationDatumMetadata(filterCaptor.capture(),
				any(), eq(10L), eq(5));
		and.then(filterCaptor.getValue())
			.as("Source IDs passed to biz")
			.returns(new String[] { "/weather" }, from(GeneralLocationDatumMetadataFilter::getSourceIds))
			;
		// @formatter:on
	}

	@Test
	public void find_queryAndTags() {
		// GIVEN
		givenBizResults();

		// WHEN
		DatumFilterCommand criteria = new DatumFilterCommand();
		criteria.setTags(new String[] { "weather" });
		controller.findGeneralLocations("Wellington", criteria);

		// THEN
		// @formatter:off
		then(datumMetadataBiz).should().findGeneralLocationDatumMetadata(filterCaptor.capture(),
				any(), isNull(), eq(LocationMetadataController.DEFAULT_MAX_RESULTS));
		and.then(filterCaptor.getValue())
			.as("Tags passed to biz")
			.returns(new String[] { "weather" }, from(GeneralLocationDatumMetadataFilter::getTags))
			.extracting(GeneralLocationDatumMetadataFilter::getLocation)
			.as("Query passed to biz as location name")
			.returns("Wellington", from(Location::getName))
			;
		// @formatter:on
	}

	@Test
	public void find_locationCriteria() {
		// GIVEN
		givenBizResults();

		// WHEN
		SolarLocation loc = new SolarLocation();
		loc.setCountry("NZ");
		DatumFilterCommand criteria = new DatumFilterCommand(loc);
		controller.findGeneralLocations(null, criteria);

		// THEN
		// @formatter:off
		then(datumMetadataBiz).should().findGeneralLocationDatumMetadata(filterCaptor.capture(),
				any(), isNull(), eq(LocationMetadataController.DEFAULT_MAX_RESULTS));
		and.then(filterCaptor.getValue())
			.extracting(GeneralLocationDatumMetadataFilter::getLocation)
			.as("Location criteria passed to biz")
			.returns("NZ", from(Location::getCountry))
			;
		// @formatter:on
	}

	@Test
	public void find_noCriteria() {
		// WHEN
		Throwable t = catchThrowable(
				() -> controller.findGeneralLocations(null, new DatumFilterCommand()));

		// THEN
		// @formatter:off
		and.then(t)
			.as("Search without criteria is not allowed")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage(LocationMetadataController.SEARCH_CRITERIA_REQUIRED_MESSAGE)
			;
		then(datumMetadataBiz).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void find_tagsOnly() {
		// GIVEN
		DatumFilterCommand criteria = new DatumFilterCommand();
		criteria.setTags(new String[] { "weather" });

		// WHEN
		Throwable t = catchThrowable(() -> controller.findGeneralLocations(null, criteria));

		// THEN
		// @formatter:off
		and.then(t)
			.as("Search with only tags is not allowed")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage(LocationMetadataController.SEARCH_CRITERIA_REQUIRED_MESSAGE)
			;
		then(datumMetadataBiz).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void find_blankQueryAndTags() {
		// GIVEN
		DatumFilterCommand criteria = new DatumFilterCommand();
		criteria.setTags(new String[] { "weather" });

		// WHEN
		Throwable t = catchThrowable(() -> controller.findGeneralLocations(" ", criteria));

		// THEN
		// @formatter:off
		and.then(t)
			.as("Blank query does not count as search criteria")
			.isInstanceOf(IllegalArgumentException.class)
			;
		then(datumMetadataBiz).shouldHaveNoInteractions();
		// @formatter:on
	}

}
