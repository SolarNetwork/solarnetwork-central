/* ==================================================================
 * UserExpireSecurityAspectTests.java - 9/07/2018 11:05:40 AM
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

package net.solarnetwork.central.user.datum.expire.aop.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.easymock.EasyMock.expect;
import java.time.Instant;
import java.util.Set;
import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumFilter;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.UserIdRelated;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.test.CentralTestConstants;
import net.solarnetwork.central.user.datum.expire.aop.UserExpireSecurityAspect;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.domain.BasicSecurityPolicy;

/**
 * Test cases for the {@link UserExpireSecurityAspect} class.
 * 
 * @author matt
 * @version 2.3
 */
@SuppressWarnings("static-access")
public class UserExpireSecurityAspectTests implements CentralTestConstants {

	private static final Long TEST_USER_ID = -11L;

	private SolarNodeOwnershipDao nodeOwnershipDao;
	private ExpireUserDataConfigurationDao dataConfigDao;
	private UserExpireSecurityAspect aspect;

	private void replayAll() {
		EasyMock.replay(nodeOwnershipDao, dataConfigDao);
	}

	private void verifyAll() {
		EasyMock.verify(nodeOwnershipDao, dataConfigDao);
	}

	private void becomeUser(String... roles) {
		org.springframework.security.core.userdetails.User userDetails = new org.springframework.security.core.userdetails.User(
				"test@localhost", "foobar", AuthorityUtils.NO_AUTHORITIES);
		AuthenticatedUser user = new AuthenticatedUser(userDetails, TEST_USER_ID, "Test User", false);
		TestingAuthenticationToken auth = new TestingAuthenticationToken(user, "foobar", roles);
		SecurityContextHolder.getContext().setAuthentication(auth);
	}

	private void becomeNodeRestrictedToken(Long... nodeIds) {
		SecurityUtils.becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID,
				BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeIds)).build());
	}

	@BeforeEach
	public void setup() {
		nodeOwnershipDao = EasyMock.createMock(SolarNodeOwnershipDao.class);
		dataConfigDao = EasyMock.createMock(ExpireUserDataConfigurationDao.class);
		aspect = new UserExpireSecurityAspect(nodeOwnershipDao, dataConfigDao);
	}

	@AfterEach
	public void teardown() {
		SecurityContextHolder.clearContext();
		verifyAll();
	}

	@Test
	public void actionForUserNoAuth() {
		replayAll();
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.actionForUserCheck(TEST_USER_ID));
	}

	@Test
	public void actionForUserWrongUser() {
		becomeUser("ROLE_USER");
		replayAll();
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.actionForUserCheck(-2L));
	}

	@Test
	public void actionForUserAllowed() {
		becomeUser("ROLE_USER");
		replayAll();
		aspect.actionForUserCheck(TEST_USER_ID);
	}

	@Test
	public void saveConfigNoAuth() {
		replayAll();
		ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(), TEST_USER_ID,
				Instant.EPOCH, "", "");
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveConfigurationCheck(config));
	}

	@Test
	public void saveConfigWrongUser() {
		becomeUser("ROLE_USER");
		replayAll();
		ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(), -2L,
				Instant.EPOCH, "", "");
		config.setUserId(-2L);
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveConfigurationCheck(config));
	}

	@Test
	public void saveConfigUnassignedUser() {
		becomeUser("ROLE_USER");
		replayAll();
		ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(),
				UserIdRelated.UNASSIGNED_USER_ID, Instant.EPOCH, "", "");
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveConfigurationCheck(config));
	}

	@Test
	public void saveConfigAllowed() {
		becomeUser("ROLE_USER");
		replayAll();
		ExpireUserDataConfiguration config = new ExpireUserDataConfiguration(randomLong(), TEST_USER_ID,
				Instant.EPOCH, "", "");
		aspect.saveConfigurationCheck(config);
	}

	@Test
	public void datumFilterAllowed() {
		becomeUser("ROLE_USER");
		replayAll();
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setUserId(TEST_USER_ID);
		aspect.datumFilterCheck(filter);
	}

	@Test
	public void datumFilterMissingUser() {
		becomeUser("ROLE_USER");
		replayAll();
		DatumFilterCommand filter = new DatumFilterCommand();
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.datumFilterCheck(filter));
	}

	@Test
	public void datumFilterNoNodes_restrictedToken() {
		// GIVEN
		final Long nodeId = 2L;
		becomeNodeRestrictedToken(nodeId);
		expect(nodeOwnershipDao.ownershipForNodeId(nodeId))
				.andReturn(BasicSolarNodeOwnership.ownershipFor(nodeId, TEST_USER_ID));
		replayAll();
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setUserId(TEST_USER_ID);

		// WHEN
		GeneralNodeDatumFilter result = aspect.datumFilterCheck(filter);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Filter restricted to the policy nodes")
			.returns(new Long[] { nodeId }, from(GeneralNodeDatumFilter::getNodeIds))
			;
		// @formatter:on
	}

	@Test
	public void datumFilterNonPolicyNode_restrictedToken() {
		// GIVEN
		becomeNodeRestrictedToken(2L);
		expect(nodeOwnershipDao.ownershipForNodeId(3L))
				.andReturn(BasicSolarNodeOwnership.ownershipFor(3L, TEST_USER_ID));
		replayAll();
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setUserId(TEST_USER_ID);
		filter.setNodeId(3L);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Filter for a node outside the policy denied")
			.isThrownBy(() -> aspect.datumFilterCheck(filter))
			;
		// @formatter:on
	}

	@Test
	public void datumFilterWithNode() {
		becomeUser("ROLE_USER");
		final Long nodeId = 2L;
		expect(nodeOwnershipDao.ownershipForNodeId(nodeId))
				.andReturn(BasicSolarNodeOwnership.ownershipFor(nodeId, TEST_USER_ID)).times(2);
		replayAll();
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setUserId(TEST_USER_ID);
		filter.setNodeId(2L);
		aspect.datumFilterCheck(filter);
	}

	@Test
	public void datumFilterNodeNotAllowed() {
		becomeUser("ROLE_USER");
		final Long nodeId = 2L;
		expect(nodeOwnershipDao.ownershipForNodeId(nodeId)).andReturn(null);
		replayAll();
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setUserId(TEST_USER_ID);
		filter.setNodeId(2L);
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.datumFilterCheck(filter));
	}

}
