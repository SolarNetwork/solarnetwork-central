/* ==================================================================
 * UserExpireBizSecurityContract.java - 22/09/2026 2:19:25 pm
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

package net.solarnetwork.central.user.datum.expire.aop.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import java.time.Instant;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.test.aop.SecurityContract;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;

/**
 * Security contract for {@link UserExpireBiz}.
 *
 * <p>
 * The contract is enforced by {@code UserExpireSecurityAspect}. Expiring datum
 * only applies to nodes the configuration's user owns, so the owners of the
 * nodes of a configuration are not checked. A security policy that restricts
 * nodes or sources must allow all the nodes and sources of the configuration.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
public final class UserExpireBizSecurityContract {

	private UserExpireBizSecurityContract() {
		// not available
	}

	/**
	 * Get the contract.
	 *
	 * @param tenants
	 *        the tenants
	 * @return the contract
	 */
	public static SecurityContract<UserExpireBiz> contract(TestTenants tenants) {
		final TestTenant a = tenants.a();
		final String policySourceId = a.sourceIds().getFirst();
		final String otherSourceId = a.sourceIds().get(1);

		// @formatter:off
		return SecurityContract.forApi(UserExpireBiz.class, tenants)
				.exempt("availableAggregationTypes", "global service listing")
				.userRead(biz -> biz.configurationForUser(a.userId(),
						ExpireUserDataConfiguration.class, randomLong()))
				.userRead(biz -> biz.configurationsForUser(a.userId(),
						ExpireUserDataConfiguration.class))
				.allowing(biz -> biz.saveConfiguration(config(a)), a.userActor(), a.tokenActor())
					.as("no filter")
				.allowing(biz -> biz.saveConfiguration(config(a, a.privateNodeId(), policySourceId)),
						a.userActor(), a.tokenActor())
					.as("other node")
				.allowing(biz -> biz.saveConfiguration(config(a, a.otherPrivateNodeId(), otherSourceId)),
						a.userActor(), a.tokenActor())
					.as("policy node, other source")
				.allowing(biz -> biz.saveConfiguration(config(a, a.otherPrivateNodeId(), "/**")),
						a.userActor(), a.tokenActor())
					.as("policy node, all sources")
				.userWrite(biz -> biz.saveConfiguration(config(a, a.otherPrivateNodeId(), policySourceId)))
					.as("policy node and source")
				.allowing(biz -> biz.deleteConfiguration(config(a)), a.userActor(), a.tokenActor())
					.as("no filter")
				.userWrite(biz -> biz.deleteConfiguration(
						config(a, a.otherPrivateNodeId(), policySourceId)))
					.as("policy node and source")
				.allowing(biz -> biz.countExpiredDataForConfiguration(config(a)),
						a.userActor(), a.tokenActor())
					.as("no filter")
				.userWrite(biz -> biz.countExpiredDataForConfiguration(
						config(a, a.otherPrivateNodeId(), policySourceId)))
					.as("policy node and source")
				.build();
		// @formatter:on
	}

	private static ExpireUserDataConfiguration config(TestTenant tenant) {
		return new ExpireUserDataConfiguration(randomLong(), tenant.userId(), Instant.now(), "Test",
				"test.service");
	}

	private static ExpireUserDataConfiguration config(TestTenant tenant, Long nodeId, String sourceId) {
		final DatumFilterCommand filter = new DatumFilterCommand();
		filter.setNodeId(nodeId);
		filter.setSourceId(sourceId);
		final ExpireUserDataConfiguration config = config(tenant);
		config.setFilter(filter);
		return config;
	}

}
