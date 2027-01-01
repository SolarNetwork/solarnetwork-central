/* ==================================================================
 * OscpInstructionSecurityAspectTests.java - 1/01/2027 11:45:00 pm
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

package net.solarnetwork.central.user.oscp.aop.test;

import static net.solarnetwork.central.oscp.util.OscpInstructionUtils.OSCP_V20_TOPIC;
import static net.solarnetwork.central.security.SecurityUtils.becomeToken;
import static net.solarnetwork.central.security.SecurityUtils.becomeUser;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.test.aop.AspectPointcuts.unmatchedPointcuts;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.instructor.biz.InstructorBiz;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.aop.SecuredProxy;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.user.oscp.aop.OscpInstructionSecurityAspect;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Test cases for the {@link OscpInstructionSecurityAspect} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(SecurityContextExtension.class)
public class OscpInstructionSecurityAspectTests {

	private Long nodeId;
	private String tokenId;
	private InstructorBiz target;
	private InstructorBiz biz;

	@BeforeEach
	public void setup() {
		nodeId = randomLong();
		tokenId = randomString();
		final SecuredProxy<InstructorBiz> proxy = securedProxy(mock(InstructorBiz.class),
				new OscpInstructionSecurityAspect(mock(SolarNodeOwnershipDao.class)));
		target = proxy.target();
		biz = proxy.proxy();
	}

	private void becomeTokenWithPolicy(@Nullable SecurityPolicy policy) {
		becomeToken(tokenId, SecurityTokenType.User, randomLong(), policy);
	}

	private SecurityPolicy nodePolicy() {
		return BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeId)).build();
	}

	private static Instruction instruction(String topic) {
		return new Instruction(topic, Instant.now());
	}

	@Test
	public void queueInstruction_limitedToken_denied() {
		// GIVEN
		becomeTokenWithPolicy(nodePolicy());

		// THEN
		// @formatter:off
		and.thenExceptionOfType(AuthorizationException.class)
			.as("Denied, although the policy has the node")
			.isThrownBy(() -> biz.queueInstruction(nodeId, instruction(OSCP_V20_TOPIC)))
			.as("Denied because of the token")
			.returns(tokenId, from(AuthorizationException::getId))
			;
		then(target).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void queueInstructions_limitedToken_denied() {
		// GIVEN
		becomeTokenWithPolicy(nodePolicy());

		// THEN
		// @formatter:off
		and.thenExceptionOfType(AuthorizationException.class)
			.as("Denied, although the policy has the node")
			.isThrownBy(() -> biz.queueInstructions(Set.of(nodeId), instruction(OSCP_V20_TOPIC)))
			.as("Denied because of the token")
			.returns(tokenId, from(AuthorizationException::getId))
			;
		then(target).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void queueInstruction_limitedToken_otherTopic() {
		// GIVEN
		becomeTokenWithPolicy(nodePolicy());
		final Instruction instruction = instruction("SetControlParameter");

		// WHEN
		biz.queueInstruction(nodeId, instruction);
		biz.queueInstructions(Set.of(nodeId), instruction);

		// THEN
		then(target).should().queueInstruction(nodeId, instruction);
		then(target).should().queueInstructions(Set.of(nodeId), instruction);
	}

	@Test
	public void queueInstruction_tokenWithoutPolicy() {
		// GIVEN
		becomeTokenWithPolicy(null);
		final Instruction instruction = instruction(OSCP_V20_TOPIC);

		// WHEN
		biz.queueInstruction(nodeId, instruction);

		// THEN
		then(target).should().queueInstruction(nodeId, instruction);
	}

	@Test
	public void queueInstruction_expiringToken() {
		// GIVEN
		becomeTokenWithPolicy(BasicSecurityPolicy.builder()
				.withNotAfter(Instant.now().plus(1, ChronoUnit.DAYS)).withRefreshAllowed(true).build());
		final Instruction instruction = instruction(OSCP_V20_TOPIC);

		// WHEN
		biz.queueInstruction(nodeId, instruction);

		// THEN
		then(target).should().queueInstruction(nodeId, instruction);
	}

	@Test
	public void queueInstruction_user() {
		// GIVEN
		becomeUser(randomString(), randomString(), randomLong());
		final Instruction instruction = instruction(OSCP_V20_TOPIC);

		// WHEN
		biz.queueInstruction(nodeId, instruction);

		// THEN
		then(target).should().queueInstruction(nodeId, instruction);
	}

	@Test
	public void pointcutsMatch() {
		// @formatter:off
		and.then(unmatchedPointcuts(OscpInstructionSecurityAspect.class, InstructorBiz.class))
			.as("Every pointcut matches an InstructorBiz method")
			.isEmpty()
			;
		// @formatter:on
	}

}
