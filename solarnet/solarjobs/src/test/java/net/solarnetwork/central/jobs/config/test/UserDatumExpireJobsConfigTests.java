/* ==================================================================
 * UserDatumExpireJobsConfigTests.java - 27/12/2026 4:30:00 pm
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

package net.solarnetwork.central.jobs.config.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.task.AsyncTaskExecutor;
import net.solarnetwork.central.biz.InMemoryUserEventAppenderBiz;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.domain.UserEvent;
import net.solarnetwork.central.jobs.config.UserDatumExpireJobsConfig;
import net.solarnetwork.central.user.datum.expire.biz.UserDatumDeleteJobBiz;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireJobBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.dao.UserDatumDeleteJobInfoDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.datum.expire.jobs.ExpireDatumJob;

/**
 * Test cases for the {@link UserDatumExpireJobsConfig} class.
 *
 * @author matt
 * @version 1.0
 */
public class UserDatumExpireJobsConfigTests {

	private final ExpireUserDataConfigurationDao configDao = mock();
	private final InMemoryUserEventAppenderBiz eventAppender = new InMemoryUserEventAppenderBiz();

	private ApplicationContextRunner runner() {
		return new ApplicationContextRunner()
				.withBean(AsyncTaskExecutor.class, () -> mock(AsyncTaskExecutor.class))
				.withBean(ExpireUserDataConfigurationDao.class, () -> configDao)
				.withBean(UserExpireJobBiz.class, () -> mock(UserExpireJobBiz.class))
				.withBean(UserDatumDeleteJobBiz.class, () -> mock(UserDatumDeleteJobBiz.class))
				.withBean(UserDatumDeleteJobInfoDao.class, () -> mock(UserDatumDeleteJobInfoDao.class))
				.withBean(UserEventAppenderBiz.class, () -> eventAppender)
				.withUserConfiguration(UserDatumExpireJobsConfig.class);
	}

	@Test
	public void expireDatumJob_generatesUserEvents() {
		// GIVEN
		final var policy = new ExpireUserDataConfiguration(randomLong(), randomLong(), Instant.now(),
				randomString(), randomString());
		policy.setActive(true);
		given(configDao.getAll(null)).willReturn(List.of(policy));

		runner().run(ctx -> {
			// WHEN
			ctx.getBean("expireDatumJob", ExpireDatumJob.class).run();

			// THEN
			// @formatter:off
			then(eventAppender.getEvents())
				.as("Start and end events passed to the application's event service")
				.extracting(UserEvent::getMessage)
				.containsExactly("Expire datum", "Expire datum end")
				;
			// @formatter:on
		});
	}

}
