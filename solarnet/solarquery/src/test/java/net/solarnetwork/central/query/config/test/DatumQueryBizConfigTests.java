/* ==================================================================
 * DatumQueryBizConfigTests.java - 16/12/2026 5:05:18 pm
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

package net.solarnetwork.central.query.config.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.validation.Validator;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.ReadingDatumDao;
import net.solarnetwork.central.query.biz.QueryBiz;
import net.solarnetwork.central.query.config.DatumQueryBizConfig;
import net.solarnetwork.central.query.config.DatumQueryBizConfig.DatumQuerySettings;

/**
 * Test cases for the {@link DatumQueryBizConfig} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class DatumQueryBizConfigTests {

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private DatumStreamMetadataDao streamMetadataDao;

	@Mock
	private ReadingDatumDao readingDatumDao;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private Validator validator;

	private DatumQueryBizConfig config;

	@BeforeEach
	public void setup() {
		config = new DatumQueryBizConfig();
		ReflectionTestUtils.setField(config, "datumDao", datumDao);
		ReflectionTestUtils.setField(config, "streamMetadataDao", streamMetadataDao);
		ReflectionTestUtils.setField(config, "readingDatumDao", readingDatumDao);
		ReflectionTestUtils.setField(config, "nodeOwnershipDao", nodeOwnershipDao);
	}

	private static DatumQuerySettings bindSettings(Map<String, String> props) {
		return new Binder(new MapConfigurationPropertySource(props))
				.bind("app.datum.query", DatumQuerySettings.class).get();
	}

	@Test
	public void queryBiz_aggregationLimits() {
		// GIVEN
		// @formatter:off
		DatumQuerySettings settings = bindSettings(Map.of(
				"app.datum.query.filtered-results-limit", "1001",
				"app.datum.query.max-days-for-minute-aggregation", "1",
				"app.datum.query.max-days-for-hour-aggregation", "2",
				"app.datum.query.max-days-for-day-aggregation", "3",
				"app.datum.query.max-days-for-day-of-week-aggregation", "4",
				"app.datum.query.max-days-for-day-of-year-aggregation", "5",
				"app.datum.query.max-days-for-hour-of-day-aggregation", "6",
				"app.datum.query.max-days-for-hour-of-year-aggregation", "7",
				"app.datum.query.max-days-for-week-of-year-aggregation", "8"));
		// @formatter:on

		// WHEN
		QueryBiz biz = config.queryBiz(settings, validator);

		// THEN
		// @formatter:off
		then(biz)
			.as("Every configured limit applied to the service")
			.extracting(
					"filteredResultsLimit",
					"maxDaysForMinuteAggregation",
					"maxDaysForHourAggregation",
					"maxDaysForDayAggregation",
					"maxDaysForDayOfWeekAggregation",
					"maxDaysForDayOfYearAggregation",
					"maxDaysForHourOfDayAggregation",
					"maxDaysForHourOfYearAggregation",
					"maxDaysForWeekOfYearAggregation")
			.containsExactly(1001, 1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)
			;
		// @formatter:on
	}

}
