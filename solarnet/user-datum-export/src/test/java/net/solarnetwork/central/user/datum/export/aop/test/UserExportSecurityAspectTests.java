/* ==================================================================
 * UserExportSecurityAspectTests.java - 28/03/2018 4:14:42 PM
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

package net.solarnetwork.central.user.datum.export.aop.test;

import static java.time.Instant.now;
import static net.solarnetwork.central.domain.UserLongCompositePK.UNASSIGNED_USER_ID;
import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.test.CentralTestConstants;
import net.solarnetwork.central.user.datum.export.aop.UserExportSecurityAspect;
import net.solarnetwork.central.user.datum.export.dao.UserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;

/**
 * Test cases for the {@link UserExportSecurityAspect} class.
 * 
 * @author matt
 * @version 2.1
 */
public class UserExportSecurityAspectTests implements CentralTestConstants {

	private static final Long TEST_USER_ID = -11L;

	private SolarNodeOwnershipDao nodeOwnershipDao;
	private UserExportSecurityAspect aspect;

	private void replayAll() {
		EasyMock.replay(nodeOwnershipDao);
	}

	private void verifyAll() {
		EasyMock.verify(nodeOwnershipDao);
	}

	private void becomeUser(String... roles) {
		org.springframework.security.core.userdetails.User userDetails = new org.springframework.security.core.userdetails.User(
				"test@localhost", "foobar", AuthorityUtils.NO_AUTHORITIES);
		AuthenticatedUser user = new AuthenticatedUser(userDetails, TEST_USER_ID, "Test User", false);
		TestingAuthenticationToken auth = new TestingAuthenticationToken(user, "foobar", roles);
		SecurityContextHolder.getContext().setAuthentication(auth);
	}

	@BeforeEach
	public void setup() {
		nodeOwnershipDao = EasyMock.createMock(SolarNodeOwnershipDao.class);
		aspect = new UserExportSecurityAspect(nodeOwnershipDao,
				EasyMock.createMock(UserDatumExportConfigurationDao.class),
				EasyMock.createMock(UserDataConfigurationDao.class),
				EasyMock.createMock(UserDestinationConfigurationDao.class),
				EasyMock.createMock(UserOutputConfigurationDao.class));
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
		UserDatumExportConfiguration config = new UserDatumExportConfiguration(
				unassignedEntityIdKey(TEST_USER_ID), now(), randomString(), ScheduleType.Adhoc, 0,
				now());
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveConfigurationCheck(config));
	}

	@Test
	public void saveConfigWrongUser() {
		becomeUser("ROLE_USER");
		replayAll();
		UserDatumExportConfiguration config = new UserDatumExportConfiguration(
				unassignedEntityIdKey(-2L), now(), randomString(), ScheduleType.Adhoc, 0, now());
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveConfigurationCheck(config));
	}

	@Test
	public void saveConfigMissingUser() {
		becomeUser("ROLE_USER");
		replayAll();
		UserDatumExportConfiguration config = new UserDatumExportConfiguration(
				unassignedEntityIdKey(UNASSIGNED_USER_ID), now(), randomString(), ScheduleType.Adhoc, 0,
				now());
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveConfigurationCheck(config));
	}

	@Test
	public void saveConfigAllowed() {
		becomeUser("ROLE_USER");
		replayAll();
		UserDatumExportConfiguration config = new UserDatumExportConfiguration(
				unassignedEntityIdKey(TEST_USER_ID), now(), randomString(), ScheduleType.Adhoc, 0,
				now());
		aspect.saveConfigurationCheck(config);
	}
}
