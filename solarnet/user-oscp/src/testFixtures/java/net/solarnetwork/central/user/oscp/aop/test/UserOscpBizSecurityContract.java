/* ==================================================================
 * UserOscpBizSecurityContract.java - 22/09/2026 2:19:25 pm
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

package net.solarnetwork.central.user.oscp.aop.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import net.solarnetwork.central.test.aop.SecurityContract;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.user.oscp.biz.UserOscpBiz;
import net.solarnetwork.central.user.oscp.domain.AssetConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityGroupConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityGroupSettingsInput;
import net.solarnetwork.central.user.oscp.domain.CapacityOptimizerConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityProviderConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.UserSettingsInput;

/**
 * Security contract for {@link UserOscpBiz}.
 *
 * <p>
 * The contract is enforced by {@code UserOscpSecurityAspect}. A token must have
 * an unrestricted security policy for all methods, because most of them have no
 * node or source to apply a policy to. Saving an asset or settings also
 * requires write access to their node.
 * </p>
 *
 * @author matt
 * @version 1.2
 */
public final class UserOscpBizSecurityContract {

	private UserOscpBizSecurityContract() {
		// not available
	}

	/**
	 * Get the contract.
	 *
	 * @param tenants
	 *        the tenants
	 * @return the contract
	 */
	public static SecurityContract<UserOscpBiz> contract(TestTenants tenants) {
		final TestTenant a = tenants.a();
		final TestTenant b = tenants.b();
		final Long userId = a.userId();
		final Long id = randomLong();

		// a token with a restricted policy is not allowed
		final TestActor[] readers = { a.userActor(), a.tokenActor(), a.nodeActor() };
		final TestActor[] writers = { a.userActor(), a.tokenActor() };

		// @formatter:off
		return SecurityContract.forApi(UserOscpBiz.class, tenants)
				.allowing(biz -> biz.settingsForUser(userId), readers)
				.allowing(biz -> biz.capacityProviderForUser(userId, id), readers)
				.allowing(biz -> biz.capacityOptimizerForUser(userId, id), readers)
				.allowing(biz -> biz.capacityGroupForUser(userId, id), readers)
				.allowing(biz -> biz.capacityGroupSettingsForUser(userId, id), readers)
				.allowing(biz -> biz.assetForUser(userId, id), readers)
				.allowing(biz -> biz.deleteUserSettings(userId), writers)
				.allowing(biz -> biz.deleteCapacityProvider(userId, id), writers)
				.allowing(biz -> biz.deleteCapacityOptimizer(userId, id), writers)
				.allowing(biz -> biz.deleteCapacityGroup(userId, id), writers)
				.allowing(biz -> biz.deleteCapacityGroupSettings(userId, id), writers)
				.allowing(biz -> biz.deleteAsset(userId, id), writers)
				.allowing(biz -> biz.capacityProvidersForUser(userId), readers)
				.allowing(biz -> biz.capacityOptimizersForUser(userId), readers)
				.allowing(biz -> biz.capacityGroupsForUser(userId), readers)
				.allowing(biz -> biz.capacityGroupSettingsForUser(userId), readers)
				.allowing(biz -> biz.assetsForUser(userId), readers)
				.allowing(biz -> biz.assetsForUserCapacityGroup(userId, id), readers)
				.allowing(biz -> biz.createCapacityProvider(userId,
						new CapacityProviderConfigurationInput()), writers)
				.allowing(biz -> biz.createCapacityOptimizer(userId,
						new CapacityOptimizerConfigurationInput()), writers)
				.allowing(biz -> biz.createCapacityGroup(userId, new CapacityGroupConfigurationInput()), writers)
				.allowing(biz -> biz.createAsset(userId, asset(a.privateNodeId())), writers)
				.allowing(biz -> biz.createAsset(userId, asset(a.otherPrivateNodeId())), writers)
					.as("policy node")
				.allowing(biz -> biz.createAsset(userId, asset(b.privateNodeId())))
					.as("other user node")
				.allowing(biz -> biz.createAsset(userId, asset(b.publicNodeId())))
					.as("other user public node")
				.allowing(biz -> biz.createAsset(userId, new AssetConfigurationInput()), writers)
					.as("no node")
				.allowing(biz -> biz.updateUserSettings(userId, settings(a.privateNodeId())), writers)
				.allowing(biz -> biz.updateUserSettings(userId, settings(a.otherPrivateNodeId())), writers)
					.as("policy node")
				.allowing(biz -> biz.updateUserSettings(userId, settings(b.privateNodeId())))
					.as("other user node")
				.allowing(biz -> biz.updateUserSettings(userId, settings(b.publicNodeId())))
					.as("other user public node")
				.allowing(biz -> biz.updateUserSettings(userId, new UserSettingsInput()), writers)
					.as("no node")
				.allowing(biz -> biz.updateCapacityProvider(userId, id,
						new CapacityProviderConfigurationInput()), writers)
				.allowing(biz -> biz.updateCapacityOptimizer(userId, id,
						new CapacityOptimizerConfigurationInput()), writers)
				.allowing(biz -> biz.updateCapacityGroup(userId, id,
						new CapacityGroupConfigurationInput()), writers)
				.allowing(biz -> biz.updateCapacityGroupSettings(userId, id, groupSettings(a.privateNodeId())), writers)
				.allowing(biz -> biz.updateCapacityGroupSettings(userId, id, groupSettings(a.otherPrivateNodeId())), writers)
					.as("policy node")
				.allowing(biz -> biz.updateCapacityGroupSettings(userId, id, groupSettings(b.privateNodeId())))
					.as("other user node")
				.allowing(biz -> biz.updateCapacityGroupSettings(userId, id, groupSettings(b.publicNodeId())))
					.as("other user public node")
				.allowing(biz -> biz.updateCapacityGroupSettings(userId, id,
						new CapacityGroupSettingsInput()), writers)
					.as("no node")
				.allowing(biz -> biz.updateAsset(userId, id, asset(a.privateNodeId())), writers)
				.allowing(biz -> biz.updateAsset(userId, id, asset(b.privateNodeId())))
					.as("other user node")
				.allowing(biz -> biz.updateAsset(userId, id, asset(b.publicNodeId())))
					.as("other user public node")
				.build();
		// @formatter:on
	}

	private static AssetConfigurationInput asset(Long nodeId) {
		final AssetConfigurationInput input = new AssetConfigurationInput();
		input.setNodeId(nodeId);
		return input;
	}

	private static UserSettingsInput settings(Long nodeId) {
		final UserSettingsInput input = new UserSettingsInput();
		input.setNodeId(nodeId);
		return input;
	}

	private static CapacityGroupSettingsInput groupSettings(Long nodeId) {
		final CapacityGroupSettingsInput input = new CapacityGroupSettingsInput();
		input.setNodeId(nodeId);
		return input;
	}

}
