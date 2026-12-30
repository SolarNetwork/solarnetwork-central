/* ==================================================================
 * UserDatumInputBizSecurityContractTests.java - 22/09/2026 2:19:25 pm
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

package net.solarnetwork.central.user.din.aop.test;

import static net.solarnetwork.central.test.aop.AspectPointcuts.unmatchedPointcuts;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.Mockito.mock;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.extension.ExtendWith;
import net.solarnetwork.central.test.aop.SecuredProxy;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.din.dao.CredentialConfigurationDao;
import net.solarnetwork.central.din.dao.EndpointAuthConfigurationDao;
import net.solarnetwork.central.din.dao.EndpointConfigurationDao;
import net.solarnetwork.central.din.dao.TransformConfigurationDao;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.user.din.aop.UserDatumInputSecurityAspect;
import net.solarnetwork.central.user.din.biz.UserDatumInputBiz;
import net.solarnetwork.central.user.din.biz.impl.DaoUserDatumInputBiz;

/**
 * Verify the {@link UserDatumInputBizSecurityContract} for
 * {@link UserDatumInputBiz} with the {@code UserDatumInputSecurityAspect}
 * aspect applied.
 *
 * @author matt
 * @version 1.1
 */
@ExtendWith(SecurityContextExtension.class)
public class UserDatumInputBizSecurityContractTests {

	private final TestTenants tenants = new TestTenants();

	private SecuredProxy<UserDatumInputBiz> proxy() {
		return securedProxy((UserDatumInputBiz) mock(DaoUserDatumInputBiz.class),
				new UserDatumInputSecurityAspect(tenants.ownershipDao(),
						mock(CredentialConfigurationDao.class), mock(TransformConfigurationDao.class),
						mock(EndpointConfigurationDao.class), mock(EndpointAuthConfigurationDao.class)));
	}

	@TestFactory
	public Stream<DynamicNode> securityContract() {
		return UserDatumInputBizSecurityContract.contract(tenants).dynamicTests(this::proxy);
	}

	@Test
	public void pointcutsMatch() {
		// @formatter:off
		then(unmatchedPointcuts(UserDatumInputSecurityAspect.class, DaoUserDatumInputBiz.class))
			.as("Every UserDatumInputSecurityAspect pointcut matches a UserDatumInputBiz method")
			.isEmpty()
			;
		// @formatter:on
	}

}
