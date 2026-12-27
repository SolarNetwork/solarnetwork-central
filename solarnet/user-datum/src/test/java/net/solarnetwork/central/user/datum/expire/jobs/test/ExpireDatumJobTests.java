/* ==================================================================
 * ExpireDatumJobTests.java - 22/04/2026 11:31:39 am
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

package net.solarnetwork.central.user.datum.expire.jobs.test;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.JSON;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.json;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomSourceId;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import net.solarnetwork.central.biz.InMemoryUserEventAppenderBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.domain.UserEvent;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireJobBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.DatumExpireUserEvents;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.datum.expire.jobs.ExpireDatumJob;
import net.solarnetwork.codec.jackson.JsonUtils;

/**
 * Test cases for the {@link ExpireDatumJob} class.
 * 
 * @author matt
 * @version 1.1
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("static-access")
public class ExpireDatumJobTests implements DatumExpireUserEvents {

	@Mock
	private ExpireUserDataConfigurationDao configDao;

	@Mock
	private UserExpireJobBiz expireBiz;

	private InMemoryUserEventAppenderBiz userEventAppenderBiz;
	private ExpireDatumJob job;

	@BeforeEach
	public void setup() {
		userEventAppenderBiz = new InMemoryUserEventAppenderBiz();
		job = new ExpireDatumJob(configDao, expireBiz);
		job.setUserEventAppenderBiz(userEventAppenderBiz);
	}

	@Test
	public void run_oneJob() {
		// GIVEN
		final Long userId = randomLong();
		ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(), userId,
				Instant.now(), randomString(), randomString());
		config.setActive(true);

		var filter = new DatumFilterCommand();
		filter.setNodeId(randomLong());
		filter.setSourceId(randomSourceId());
		config.setFilter(filter);

		given(configDao.getAll(null)).willReturn(List.of(config));

		final long deleteCount = randomLong();
		given(expireBiz.deleteExpiredDataForConfiguration(same(config))).willReturn(deleteCount);

		// WHEN
		job.run();

		// THEN
		thenStartEndEventsGenerated(config, JsonUtils.getStringMap(config.getFilterJson()), deleteCount);
	}

	@Test
	public void run_noFilter() {
		// GIVEN
		final ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(),
				randomLong(), Instant.now(), randomString(), randomString());
		config.setActive(true);

		given(configDao.getAll(null)).willReturn(List.of(config));

		final long deleteCount = randomLong();
		given(expireBiz.deleteExpiredDataForConfiguration(same(config))).willReturn(deleteCount);

		// WHEN
		job.run();

		// THEN
		// a policy without a filter applies to all datum, like one with an empty filter
		thenStartEndEventsGenerated(config, Map.of(), deleteCount);
	}

	@Test
	public void run_noFilter_notActive() {
		// GIVEN
		final ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(),
				randomLong(), Instant.now(), randomString(), randomString());

		given(configDao.getAll(null)).willReturn(List.of(config));

		// WHEN
		job.run();

		// THEN
		then(expireBiz).should(never()).deleteExpiredDataForConfiguration(any());
		// @formatter:off
		and.then(userEventAppenderBiz.getEvents())
			.as("No events created for policy that is not active")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void run_withToken() {
		// GIVEN
		final ExpireUserDataConfiguration config = configWithToken();

		given(configDao.getAll(null)).willReturn(List.of(config));

		final long deleteCount = randomLong();
		given(expireBiz.deleteExpiredDataForConfiguration(same(config))).willReturn(deleteCount);

		// WHEN
		job.run();

		// THEN
		thenStartEndEventsGenerated(config, Map.of(), deleteCount);
	}

	private ExpireUserDataConfiguration configWithToken() {
		final ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(),
				randomLong(), Instant.now(), randomString(), randomString());
		config.setActive(true);
		config.setTokenId(randomString());
		return config;
	}

	@Test
	public void run_tokenNotActive_skipped() {
		// GIVEN
		final ExpireUserDataConfiguration config = configWithToken();

		given(configDao.getAll(null)).willReturn(List.of(config));
		given(expireBiz.deleteExpiredDataForConfiguration(same(config)))
				.willThrow(new AuthorizationException(Reason.ACCESS_DENIED, config.getTokenId()));

		// WHEN
		job.run();

		// THEN
		thenErrorEventGenerated(config, "Expire datum skipped",
				"The security token does not exist, is disabled, or has expired.");
	}

	@Test
	public void run_tokenAllowsNothing_skipped() {
		// GIVEN
		final ExpireUserDataConfiguration config = configWithToken();

		given(configDao.getAll(null)).willReturn(List.of(config));
		given(expireBiz.deleteExpiredDataForConfiguration(same(config))).willThrow(
				new AuthorizationException(Reason.ACCESS_DENIED, new Long[] { randomLong() }));

		// WHEN
		job.run();

		// THEN
		thenErrorEventGenerated(config, "Expire datum skipped",
				"The policy of the security token does not allow any of the datum.");
	}

	@Test
	public void run_skipped_othersApplied() {
		// GIVEN
		final ExpireUserDataConfiguration skipped = configWithToken();
		final ExpireUserDataConfiguration config = configWithToken();

		given(configDao.getAll(null)).willReturn(List.of(skipped, config));
		given(expireBiz.deleteExpiredDataForConfiguration(same(skipped)))
				.willThrow(new AuthorizationException(Reason.ACCESS_DENIED, skipped.getTokenId()));

		// WHEN
		job.run();

		// THEN
		then(expireBiz).should().deleteExpiredDataForConfiguration(same(config));
	}

	@Test
	public void run_failed() {
		// GIVEN
		final ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(),
				randomLong(), Instant.now(), randomString(), randomString());
		config.setActive(true);

		given(configDao.getAll(null)).willReturn(List.of(config));
		given(expireBiz.deleteExpiredDataForConfiguration(same(config)))
				.willThrow(new DataAccessResourceFailureException("Internal SQL details."));

		// WHEN
		job.run();

		// THEN
		// the details of the error are not shown to the user
		thenErrorEventGenerated(config, "Expire datum failed",
				"The datum could not be deleted because of an internal error.");
	}

	@Test
	public void run_failed_withToken_timeout() {
		// GIVEN
		final ExpireUserDataConfiguration config = configWithToken();

		given(configDao.getAll(null)).willReturn(List.of(config));
		given(expireBiz.deleteExpiredDataForConfiguration(same(config)))
				.willThrow(new QueryTimeoutException("Internal SQL details."));

		// WHEN
		job.run();

		// THEN
		thenErrorEventGenerated(config, "Expire datum failed",
				"The datum could not be deleted because it took too long.");
	}

	@Test
	public void run_failed_othersApplied() {
		// GIVEN
		final ExpireUserDataConfiguration failed = configWithToken();
		final ExpireUserDataConfiguration config = configWithToken();

		given(configDao.getAll(null)).willReturn(List.of(failed, config));
		given(expireBiz.deleteExpiredDataForConfiguration(same(failed)))
				.willThrow(new DataAccessResourceFailureException("Internal SQL details."));

		// WHEN
		job.run();

		// THEN
		then(expireBiz).should().deleteExpiredDataForConfiguration(same(config));
	}

	private void thenErrorEventGenerated(ExpireUserDataConfiguration info, String message,
			String reason) {
		final Map<String, Object> errorData = new HashMap<>(4);
		errorData.put(CONFIG_ID_DATA_KEY, info.getId());
		errorData.put(MESSAGE_DATA_KEY, reason);
		if ( info.getTokenId() != null ) {
			errorData.put(TOKEN_ID_DATA_KEY, info.getTokenId());
		}
		// @formatter:off
		and.then(userEventAppenderBiz.getEvents())
			.as("Events for start and error created")
			.hasSize(2)
			.allSatisfy(evt -> {
				and.then(evt)
					.as("Event for policy user")
					.returns(info.getUserId(), from(UserEvent::getUserId))
					;
			})
			.satisfies(evts -> {
				and.then(evts).element(0)
					.as("Start event")
					.returns("Expire datum", from(UserEvent::getMessage))
					;
				and.then(evts).element(1)
					.as("Tagged as an error")
					.returns(DATUM_EXPIRE_ERROR_TAGS.toArray(String[]::new), from(UserEvent::getTags))
					.as("Message generated")
					.returns(message, from(UserEvent::getMessage))
					.extracting(UserEvent::getData, JSON)
					.as("Policy, token, and reason provided")
					.isObject()
					.isEqualTo(json(JsonUtils.getJSONString(errorData)))
					;
			})
			;
		// @formatter:on
	}

	private void thenStartEndEventsGenerated(ExpireUserDataConfiguration info, Map<String, ?> filter,
			long deleteCount) {
		final Map<String, Object> startData = new HashMap<>(4);
		startData.put(CONFIG_ID_DATA_KEY, info.getId());
		startData.put(CONFIGURATION_DATA_KEY, filter);
		startData.put(EXPIRE_DAYS_DATA_KEY, info.getExpireDays());
		if ( info.getTokenId() != null ) {
			startData.put(TOKEN_ID_DATA_KEY, info.getTokenId());
		}
		// @formatter:off
		and.then(userEventAppenderBiz.getEvents())
			.as("Events for export start/end created")
			.hasSize(2)
			.allSatisfy(evt -> {
				and.then(evt)
					.as("Event for export user")
					.returns(info.getUserId(), from(UserEvent::getUserId))
					;
			})
			.satisfies(evts -> {
				and.then(evts).element(0)
					.as("Datum expire tags provided in event")
					.returns(DATUM_EXPIRE_TAGS.toArray(String[]::new), from(UserEvent::getTags))
					.as("Message generated")
					.returns("Expire datum", from(UserEvent::getMessage))
					.extracting(UserEvent::getData, JSON)
					.as("Job data provided for expire start")
					.isObject()
					.isEqualTo(json(JsonUtils.getJSONString(startData)))
					;
				and.then(evts).element(1)
					.as("Datum expire tags provided in event")
					.returns(DATUM_EXPIRE_TAGS.toArray(String[]::new), from(UserEvent::getTags))
					.as("Message generated")
					.returns("Expire datum end", from(UserEvent::getMessage))
					.extracting(UserEvent::getData, JSON)
					.as("Job data provided for expire end")
					.isObject()
					.isEqualTo(json(JsonUtils.getJSONString(Map.of(
							CONFIG_ID_DATA_KEY, info.getId(),
							DATUM_COUNT_DATA_KEY, deleteCount
						)))
					)
					;
			})
			;
		// @formatter:on
	}

}
