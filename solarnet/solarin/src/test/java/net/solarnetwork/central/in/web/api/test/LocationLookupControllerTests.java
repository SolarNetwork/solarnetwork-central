/* ==================================================================
 * LocationLookupControllerTests.java - 17/12/2026 8:14:51 am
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

package net.solarnetwork.central.in.web.api.test;

import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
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
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilter;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataMatch;
import net.solarnetwork.central.datum.domain.LocationSourcePK;
import net.solarnetwork.central.in.biz.DataCollectorBiz;
import net.solarnetwork.central.in.web.api.LocationLookupController;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.domain.Result;

/**
 * Test cases for the {@link LocationLookupController} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class LocationLookupControllerTests {

	@Mock
	private DataCollectorBiz dataCollectorBiz;

	@Captor
	private ArgumentCaptor<GeneralLocationDatumMetadataFilter> filterCaptor;

	private LocationLookupController controller;

	@BeforeEach
	public void setup() {
		controller = new LocationLookupController(dataCollectorBiz);
	}

	@Test
	public void getGeneralLocationMetadata_withoutTotalResultsCount() {
		// GIVEN
		final GeneralLocationDatumMetadataMatch match = new GeneralLocationDatumMetadataMatch(
				new LocationSourcePK(1L, "/weather"));
		given(dataCollectorBiz.findGeneralLocationDatumMetadata(any(), any(), any(), any()))
				.willReturn(new BasicFilterResults<>(List.of(match)));

		// WHEN
		Result<GeneralLocationDatumMetadataFilterMatch> result = controller
				.getGeneralLocationMetadata(1L, "/weather");

		// THEN
		// @formatter:off
		then(dataCollectorBiz).should().findGeneralLocationDatumMetadata(filterCaptor.capture(),
				isNull(), eq(0L), eq(1));
		and.then(filterCaptor.getValue())
			.as("Location ID passed to biz")
			.returns(1L, from(GeneralLocationDatumMetadataFilter::getLocationId))
			.as("Source ID passed to biz")
			.returns("/weather", from(GeneralLocationDatumMetadataFilter::getSourceId))
			.asInstanceOf(type(DatumFilterCommand.class))
			.as("Total results count skipped, as only the first match is used")
			.returns(true, from(DatumFilterCommand::isWithoutTotalResultsCount))
			;
		and.then(result)
			.as("First match returned")
			.returns(match, from(Result::getData))
			;
		// @formatter:on
	}

}
