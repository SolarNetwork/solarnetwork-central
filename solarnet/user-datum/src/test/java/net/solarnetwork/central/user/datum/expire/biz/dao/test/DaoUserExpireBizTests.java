/* ==================================================================
 * DaoUserExpireBizTests.java - 10/07/2018 11:42:51 AM
 * 
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.datum.expire.biz.dao.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.easymock.EasyMock.capture;
import static org.easymock.EasyMock.expect;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.tuple;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.sameInstance;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.easymock.Capture;
import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.user.dao.UserAuthTokenDao;
import net.solarnetwork.central.user.datum.expire.biz.dao.DaoUserExpireBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.support.PrefixedMessageSource;

/**
 * Test cases for the {@link DaoUserExpireBiz} class.
 * 
 * @author matt
 * @version 1.2
 */
public class DaoUserExpireBizTests {

	private static final Long TEST_USER_ID = -1L;

	private ExpireUserDataConfigurationDao dataConfigurationDao;
	private UserAuthTokenDao tokenDao;

	private DaoUserExpireBiz biz;

	@BeforeEach
	public void setup() {
		dataConfigurationDao = EasyMock.createMock(ExpireUserDataConfigurationDao.class);
		tokenDao = EasyMock.createMock(UserAuthTokenDao.class);

		biz = new DaoUserExpireBiz(Clock.systemUTC(), dataConfigurationDao, tokenDao);
	}

	private void replayAll() {
		EasyMock.replay(dataConfigurationDao, tokenDao);
	}

	@AfterEach
	public void teardown() {
		EasyMock.verify(dataConfigurationDao, tokenDao);
	}

	@Test
	public void findConfigurationsForUser() {
		// given
		ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(), TEST_USER_ID,
				Instant.EPOCH, "", "");
		List<ExpireUserDataConfiguration> configs = Arrays.asList(config);
		expect(dataConfigurationDao.findConfigurationsForUser(TEST_USER_ID)).andReturn(configs);

		// when
		replayAll();
		List<ExpireUserDataConfiguration> result = biz.configurationsForUser(TEST_USER_ID,
				ExpireUserDataConfiguration.class);

		// then
		assertThat("Results match", result, sameInstance(configs));
	}

	@Test
	public void getConfiguration() {
		// given
		Long configId = UUID.randomUUID().getMostSignificantBits();
		ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(), TEST_USER_ID,
				Instant.EPOCH, "", "");
		expect(dataConfigurationDao.get(configId, TEST_USER_ID)).andReturn(config);

		// when
		replayAll();
		ExpireUserDataConfiguration result = biz.configurationForUser(TEST_USER_ID,
				ExpireUserDataConfiguration.class, configId);

		// then
		assertThat("Results match", result, sameInstance(config));
	}

	@Test
	public void countsForConfiguration() {
		// given
		DatumRecordCounts counts = new DatumRecordCounts();
		Capture<ExpireUserDataConfiguration> configCaptor = new Capture<>();
		expect(dataConfigurationDao.countExpiredDataForConfiguration(capture(configCaptor)))
				.andReturn(counts);

		// when
		replayAll();
		ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(), TEST_USER_ID,
				Instant.EPOCH, "", "");
		DatumRecordCounts result = biz.countExpiredDataForConfiguration(config);

		// then
		assertThat("Results match", result, sameInstance(counts));
		assertThat("Config passed", configCaptor.getValue(), sameInstance(config));
	}

	@Test
	public void availableAggregationTypes() {
		// GIVEN
		ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
		messageSource.setBasenames(Aggregation.class.getName());
		PrefixedMessageSource prefixedMessageSource = new PrefixedMessageSource();
		prefixedMessageSource.setDelegates(Map.of("aggregation.", messageSource));
		biz.setMessageSource(prefixedMessageSource);

		// WHEN
		replayAll();
		Iterable<LocalizedServiceInfo> result = biz.availableAggregationTypes(Locale.ENGLISH);

		// THEN
		// @formatter:off
		then(result)
			.as("Levels from raw up, with 15 minute below hour")
			.extracting(LocalizedServiceInfo::getId, LocalizedServiceInfo::getLocalizedName)
			.containsExactly(
					tuple("0", "None"),
					tuple("15m", "15 Minute"),
					tuple("h", "Hour"),
					tuple("d", "Day"),
					tuple("M", "Month")
			)
			;
		// @formatter:on
	}

}
