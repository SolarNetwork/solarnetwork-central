/* ==================================================================
 * UserOcppSecurityAspectTests.java - 1/01/2027 8:05:12 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.times;
import java.util.Set;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.util.StringUtils;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.user.ocpp.aop.UserOcppSecurityAspect;
import net.solarnetwork.central.user.ocpp.biz.UserOcppBiz;
import net.solarnetwork.central.user.ocpp.biz.dao.DaoUserOcppBiz;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;

/**
 * Test cases for the {@link UserOcppSecurityAspect} class.
 *
 * <p>
 * These tests cover the rules that depend on saved entities. The others are
 * covered by {@link UserOcppBizSecurityContractTests}.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith({ MockitoExtension.class, SecurityContextExtension.class })
@SuppressWarnings("static-access")
public class UserOcppSecurityAspectTests {

	private final TestTenants tenants = new TestTenants();
	private final TestTenant tenant = tenants.a();

	/** Two nodes that are allowed by the policy of the limited token. */
	private final Long allowedNodeId = tenant.privateNodeId();
	private final Long otherAllowedNodeId = tenant.otherPrivateNodeId();

	/** A node of the account that is not allowed by the policy. */
	private final Long deniedNodeId = tenant.publicNodeId();

	private final Long chargePointId = randomLong();

	@Mock
	private CentralChargePointDao chargePointDao;

	@Mock
	private DaoUserOcppBiz target;

	private UserOcppBiz biz;

	@BeforeEach
	public void setup() {
		biz = securedProxy((UserOcppBiz) target,
				new UserOcppSecurityAspect(tenants.ownershipDao(), chargePointDao)).proxy();
	}

	private void becomeToken(@Nullable SecurityPolicy policy) {
		TestActor.token("test token", tenant.newToken(SecurityTokenType.User, policy)).become();
	}

	private void becomeNodeLimitedToken() {
		becomeToken(BasicSecurityPolicy.builder().withNodeIds(Set.of(allowedNodeId, otherAllowedNodeId))
				.build());
	}

	private CentralChargePoint chargePoint(@Nullable Long id, Long nodeId) {
		return new CentralChargePoint(id, tenant.userId(), nodeId, null);
	}

	private void givenSavedChargePoint(Long nodeId) {
		given(chargePointDao.get(tenant.userId(), chargePointId))
				.willReturn(chargePoint(chargePointId, nodeId));
	}

	private void thenSaved(CentralChargePoint chargePoint) {
		biz.saveChargePoint(chargePoint);
		then(target).should().saveChargePoint(same(chargePoint));
	}

	private void thenDenied(CentralChargePoint chargePoint, Reason reason, Long id) {
		// @formatter:off
		and.thenThrownBy(() -> biz.saveChargePoint(chargePoint))
			.as("Save denied")
			.asInstanceOf(InstanceOfAssertFactories.type(AuthorizationException.class))
			.returns(reason, from(AuthorizationException::getReason))
			.returns(id, from(AuthorizationException::getId))
			;
		// @formatter:on
		then(target).shouldHaveNoInteractions();
	}

	/** Without an OCPP profile there is no charge point DAO. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			                     | false
			ocpp-v16             | true
			ocpp-v201            | true
			ocpp-v16, ocpp-v201  | true
			""")
	public void profiles(@Nullable String profiles, boolean expected) {
		try (var ctx = new AnnotationConfigApplicationContext()) {
			// GIVEN
			ctx.getEnvironment().setActiveProfiles(StringUtils.tokenizeToStringArray(profiles, ","));
			if ( expected ) {
				ctx.registerBean(SolarNodeOwnershipDao.class, tenants::ownershipDao);
				ctx.registerBean(CentralChargePointDao.class, () -> chargePointDao);
			}
			ctx.register(UserOcppSecurityAspect.class);

			// WHEN
			ctx.refresh();

			// THEN
			// @formatter:off
			and.then(ctx.getBeansOfType(UserOcppSecurityAspect.class))
				.as("Aspect active with any OCPP profile, and only then")
				.hasSize(expected ? 1 : 0)
				;
			// @formatter:on
		}
	}

	@Test
	public void nodeLimitedToken_create() {
		// GIVEN
		becomeNodeLimitedToken();

		// THEN
		thenSaved(chargePoint(null, allowedNodeId));
		thenSaved(chargePoint(null, otherAllowedNodeId));
		then(chargePointDao).shouldHaveNoInteractions();
	}

	@Test
	public void nodeLimitedToken_create_deniedNode() {
		// GIVEN
		becomeNodeLimitedToken();

		// THEN
		thenDenied(chargePoint(null, deniedNodeId), Reason.ACCESS_DENIED, deniedNodeId);
	}

	@Test
	public void nodeLimitedToken_update_sameNode() {
		// GIVEN
		becomeNodeLimitedToken();
		givenSavedChargePoint(allowedNodeId);

		// THEN
		thenSaved(chargePoint(chargePointId, allowedNodeId));
	}

	@Test
	public void nodeLimitedToken_update_toOtherAllowedNode() {
		// GIVEN
		becomeNodeLimitedToken();
		givenSavedChargePoint(allowedNodeId);

		// THEN
		thenSaved(chargePoint(chargePointId, otherAllowedNodeId));
	}

	/** Without this a token could take over any charger of the account. */
	@Test
	public void nodeLimitedToken_update_fromDeniedNode() {
		// GIVEN
		becomeNodeLimitedToken();
		givenSavedChargePoint(deniedNodeId);

		// THEN
		thenDenied(chargePoint(chargePointId, allowedNodeId), Reason.ACCESS_DENIED, deniedNodeId);
	}

	@Test
	public void nodeLimitedToken_update_toDeniedNode() {
		// GIVEN
		becomeNodeLimitedToken();

		// THEN
		thenDenied(chargePoint(chargePointId, deniedNodeId), Reason.ACCESS_DENIED, deniedNodeId);
	}

	@Test
	public void nodeLimitedToken_update_unknown() {
		// GIVEN
		becomeNodeLimitedToken();
		given(chargePointDao.get(tenant.userId(), chargePointId))
				.willThrow(new DataRetrievalFailureException("Entity not found."));

		// THEN
		thenDenied(chargePoint(chargePointId, allowedNodeId), Reason.UNKNOWN_OBJECT, chargePointId);
	}

	/** A change of something that belongs to an existing charge point. */
	private enum ChargePointChange {

		DeleteChargePoint(true, (biz, userId, id) -> biz.deleteUserChargePoint(userId, id)),

		SaveSettings(
				false,
				(biz, userId, id) -> biz.saveChargePointSettings(new ChargePointSettings(id, userId))),

		DeleteSettings(true, (biz, userId, id) -> biz.deleteUserChargePointSettings(userId, id)),

		SaveConnector(
				false,
				(biz, userId, id) -> biz.saveChargePointConnector(
						new CentralChargePointConnector(new ChargePointConnectorKey(id, 1, 2), userId))),

		DeleteConnector(
				true,
				(biz, userId, id) -> biz.deleteUserChargePointConnector(userId,
						new ChargePointConnectorKey(id, 1, 2))),

		;

		private final boolean delete;
		private final Call call;

		ChargePointChange(boolean delete, Call call) {
			this.delete = delete;
			this.call = call;
		}

		private void invoke(UserOcppBiz biz, Long userId, Long chargePointId) {
			call.invoke(biz, userId, chargePointId);
		}

		private interface Call {

			void invoke(UserOcppBiz biz, Long userId, Long chargePointId);

		}

	}

	private int targetInvocationCount() {
		return mockingDetails(target).getInvocations().size();
	}

	@ParameterizedTest
	@EnumSource
	public void nodeLimitedToken_change(ChargePointChange change) {
		// GIVEN
		becomeNodeLimitedToken();
		givenSavedChargePoint(allowedNodeId);

		// WHEN
		change.invoke(biz, tenant.userId(), chargePointId);

		// THEN
		// @formatter:off
		and.then(targetInvocationCount())
			.as("Charger of an allowed node can be changed")
			.isEqualTo(1)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource
	public void nodeLimitedToken_change_deniedNode(ChargePointChange change) {
		// GIVEN
		becomeNodeLimitedToken();
		givenSavedChargePoint(deniedNodeId);

		// WHEN, THEN
		// @formatter:off
		and.thenThrownBy(() -> change.invoke(biz, tenant.userId(), chargePointId))
			.as("Charger of another node can not be changed")
			.asInstanceOf(InstanceOfAssertFactories.type(AuthorizationException.class))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.returns(deniedNodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
		then(target).shouldHaveNoInteractions();
	}

	/** The responses are the same as without a policy. */
	@ParameterizedTest
	@EnumSource
	public void nodeLimitedToken_change_unknown(ChargePointChange change) {
		// GIVEN
		becomeNodeLimitedToken();
		final var notFound = new DataRetrievalFailureException("Entity not found.");
		given(chargePointDao.get(tenant.userId(), chargePointId)).willThrow(notFound);

		// WHEN
		final Throwable result = and
				.catchThrowable(() -> change.invoke(biz, tenant.userId(), chargePointId));

		// THEN
		// @formatter:off
		if ( change.delete ) {
			and.then(result)
				.as("Not found, as when the DAO deletes an unknown entity")
				.isSameAs(notFound)
				;
		} else {
			and.then(result)
				.as("Unknown object, as when the service saves something for an unknown charger")
				.asInstanceOf(InstanceOfAssertFactories.type(AuthorizationException.class))
				.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
				.returns(chargePointId, from(AuthorizationException::getId))
				;
		}
		// @formatter:on
		then(target).shouldHaveNoInteractions();
	}

	/** The chargers of another account are not looked up. */
	@ParameterizedTest
	@EnumSource
	public void nodeLimitedToken_change_otherAccount(ChargePointChange change) {
		// GIVEN
		becomeNodeLimitedToken();
		final Long otherUserId = tenants.b().userId();

		// WHEN, THEN
		// @formatter:off
		and.thenThrownBy(() -> change.invoke(biz, otherUserId, chargePointId))
			.as("Other account denied")
			.asInstanceOf(InstanceOfAssertFactories.type(AuthorizationException.class))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.returns(otherUserId, from(AuthorizationException::getId))
			;
		// @formatter:on
		then(chargePointDao).shouldHaveNoInteractions();
		then(target).shouldHaveNoInteractions();
	}

	@ParameterizedTest
	@EnumSource
	public void noNodeLimit_change(ChargePointChange change) {
		// WHEN
		tenant.userActor().become();
		change.invoke(biz, tenant.userId(), chargePointId);

		tenant.tokenActor().become();
		change.invoke(biz, tenant.userId(), chargePointId);

		becomeToken(BasicSecurityPolicy.builder().withSourceIds(Set.of("/A/**")).build());
		change.invoke(biz, tenant.userId(), chargePointId);

		// THEN
		// @formatter:off
		and.then(targetInvocationCount())
			.as("All changes allowed")
			.isEqualTo(3)
			;
		// @formatter:on
		then(chargePointDao).shouldHaveNoInteractions();
	}

	/** The chargers of another account are not looked up. */
	@Test
	public void nodeLimitedToken_update_otherAccount() {
		// GIVEN
		becomeNodeLimitedToken();
		final Long otherUserId = tenants.b().userId();

		// THEN
		thenDenied(new CentralChargePoint(chargePointId, otherUserId, allowedNodeId),
				Reason.ACCESS_DENIED, otherUserId);
		then(chargePointDao).shouldHaveNoInteractions();
	}

	@Test
	public void noNodeLimit_update() {
		// GIVEN
		final CentralChargePoint chargePoint = chargePoint(chargePointId, allowedNodeId);

		// THEN
		tenant.userActor().become();
		biz.saveChargePoint(chargePoint);

		tenant.tokenActor().become();
		biz.saveChargePoint(chargePoint);

		becomeToken(BasicSecurityPolicy.builder().withSourceIds(Set.of("/A/**")).build());
		biz.saveChargePoint(chargePoint);

		then(target).should(times(3)).saveChargePoint(chargePoint);
		then(chargePointDao).shouldHaveNoInteractions();
	}

}
