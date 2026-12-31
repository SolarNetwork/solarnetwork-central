/* ==================================================================
 * UserOcppBizSecurityContractTests.java - 22/09/2026 2:19:25 pm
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

package net.solarnetwork.central.user.ocpp.aop.test;

import static net.solarnetwork.central.test.aop.AspectPointcuts.unmatchedPointcuts;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.extension.ExtendWith;
import net.solarnetwork.central.ocpp.dao.CentralChargePointDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.test.aop.SecuredProxy;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.user.ocpp.aop.UserOcppSecurityAspect;
import net.solarnetwork.central.user.ocpp.biz.UserOcppBiz;
import net.solarnetwork.central.user.ocpp.biz.dao.DaoUserOcppBiz;

/**
 * Verify the {@link UserOcppBizSecurityContract} for {@link UserOcppBiz} with
 * the {@code UserOcppSecurityAspect} aspect applied.
 *
 * @author matt
 * @version 1.1
 */
@ExtendWith(SecurityContextExtension.class)
public class UserOcppBizSecurityContractTests {

	private final TestTenants tenants = new TestTenants();

	private SecuredProxy<UserOcppBiz> proxy() {
		final CentralChargePointDao chargePointDao = mock(CentralChargePointDao.class);
		// cases without other setup are for a charge point of a node any token is allowed to use
		given(chargePointDao.get(any(), any())).willReturn(
				new CentralChargePoint(tenants.a().userId(), tenants.a().otherPrivateNodeId()));
		return securedProxy((UserOcppBiz) mock(DaoUserOcppBiz.class),
				new UserOcppSecurityAspect(tenants.ownershipDao(), chargePointDao))
						.withMock(CentralChargePointDao.class, chargePointDao);
	}

	@TestFactory
	public Stream<DynamicNode> securityContract() {
		return UserOcppBizSecurityContract.contract(tenants).dynamicTests(this::proxy);
	}

	@Test
	public void pointcutsMatch() {
		// @formatter:off
		then(unmatchedPointcuts(UserOcppSecurityAspect.class, DaoUserOcppBiz.class))
			.as("Every UserOcppSecurityAspect pointcut matches a UserOcppBiz method")
			.isEmpty()
			;
		// @formatter:on
	}

}
