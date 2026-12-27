/* ==================================================================
 * DaoUserExpireBiz_SaveTests.java - 27/12/2026 8:10:00 am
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

package net.solarnetwork.central.user.datum.expire.biz.dao.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.domain.EntityConstants;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.dao.UserAuthTokenDao;
import net.solarnetwork.central.user.datum.expire.biz.dao.DaoUserExpireBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;

/**
 * Test cases for saving configurations with the {@link DaoUserExpireBiz} class.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserExpireBiz_SaveTests {

	@Mock
	private ExpireUserDataConfigurationDao dataConfigDao;

	@Mock
	private UserAuthTokenDao tokenDao;

	private Long userId;
	private DaoUserExpireBiz biz;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		biz = new DaoUserExpireBiz(Clock.systemUTC(), dataConfigDao, tokenDao);
	}

	private ExpireUserDataConfiguration policy(Long id) {
		return new ExpireUserDataConfiguration(id, userId, Instant.now(), randomString(),
				randomString());
	}

	@Test
	public void create() {
		// GIVEN
		final var policy = policy(EntityConstants.UNASSIGNED_LONG_ID);
		final Long policyId = randomLong();
		given(dataConfigDao.save(policy)).willReturn(policyId);

		// WHEN
		Long result = biz.saveConfiguration(policy);

		// THEN
		then(dataConfigDao).should(never()).get(any(), any());
		and.then(result).as("ID of the new policy returned").isEqualTo(policyId);
	}

	@Test
	public void update() {
		// GIVEN
		final var policy = policy(randomLong());
		given(dataConfigDao.get(policy.getId(), userId)).willReturn(policy(policy.getId()));
		given(dataConfigDao.save(policy)).willReturn(policy.getId());

		// WHEN
		Long result = biz.saveConfiguration(policy);

		// THEN
		and.then(result).as("ID of the updated policy returned").isEqualTo(policy.getId());
	}

	@Test
	public void update_unknown() {
		// GIVEN
		final var policy = policy(randomLong());
		given(dataConfigDao.get(policy.getId(), userId)).willReturn(null);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("A policy the account does not have cannot be updated")
			.isThrownBy(() -> biz.saveConfiguration(policy))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.returns(policy.getId(), from(AuthorizationException::getId))
			;
		// @formatter:on

		// THEN
		then(dataConfigDao).should(never()).save(any());
	}

}
