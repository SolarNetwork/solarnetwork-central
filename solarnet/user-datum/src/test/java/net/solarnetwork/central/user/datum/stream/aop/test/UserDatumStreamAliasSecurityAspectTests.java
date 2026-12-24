/* ==================================================================
 * UserDatumStreamAliasSecurityAspectTests.java - 1/04/2026 6:32:30 am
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

package net.solarnetwork.central.user.datum.stream.aop.test;

import static java.time.ZoneOffset.UTC;
import static java.time.Instant.now;
import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.security.SecurityUtils.becomeToken;
import static net.solarnetwork.central.security.SecurityUtils.becomeUser;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomSourceId;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.ObjectDatumStreamAliasEntityDao;
import net.solarnetwork.central.datum.v2.dao.ObjectDatumStreamAliasFilter;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasEntity;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.CentralTestConstants;
import net.solarnetwork.central.user.datum.stream.aop.UserDatumStreamAliasSecurityAspect;
import net.solarnetwork.central.user.datum.stream.biz.UserDatumStreamAliasBiz;
import net.solarnetwork.central.user.datum.stream.domain.ObjectDatumStreamAliasEntityInput;
import net.solarnetwork.central.user.datum.stream.domain.ObjectDatumStreamAliasGrantEntityInput;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the {@link UserDatumStreamAliasSecurityAspect}.
 * 
 * @author matt
 * @version 1.3
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class UserDatumStreamAliasSecurityAspectTests implements CentralTestConstants {

	private static final Long TEST_USER_ID = randomLong();

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private ObjectDatumStreamAliasEntityDao aliasDao;

	@Mock
	private ProceedingJoinPoint pjp;

	@Captor
	private ArgumentCaptor<Object[]> pjpArgCaptor;

	private UserDatumStreamAliasSecurityAspect aspect;

	@BeforeEach
	public void setup() {
		aspect = new UserDatumStreamAliasSecurityAspect(nodeOwnershipDao, aliasDao);
	}

	@AfterEach
	public void teardown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	public void userIdReadAccessCheck_noAuth() {
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.userIdReadAccessCheck(TEST_USER_ID));
	}

	@Test
	public void userIdReadAccessCheck_wrongAuth() {
		// GIVEN
		becomeUser(randomString(), randomString(), randomLong());

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.userIdReadAccessCheck(TEST_USER_ID));
	}

	@Test
	public void userIdReadAccessCheck_ok() {
		// GIVEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// WHEN
		aspect.userIdReadAccessCheck(TEST_USER_ID);
	}

	@Test
	public void saveAliasAccessCheck_noAuth() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input));
	}

	@Test
	public void saveAliasAccessCheck_wrongAuth() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();

		// WHEN
		becomeUser(randomString(), randomString(), randomLong());

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input));
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_ok() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var originalOwnership = new BasicSolarNodeOwnership(input.getOriginalObjectId(),
				TEST_USER_ID, "NZ", UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(originalOwnership);

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input);
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_notOriginalOwner() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var originalOwnership = new BasicSolarNodeOwnership(input.getOriginalObjectId(),
				randomLong(), "NZ", UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(originalOwnership);

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is original node ID because owned by different user")
			.returns(input.getOriginalObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_notAliasOwner() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), randomLong(), "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is alias node ID because owned by different user")
			.returns(input.getObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_notOriginalOwner_publicNode() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var originalOwnership = new BasicSolarNodeOwnership(input.getOriginalObjectId(),
				randomLong(), "NZ", UTC, false, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(originalOwnership);

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is original node ID because public node owned by different user")
			.returns(input.getOriginalObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_notAliasOwner_publicNode() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), randomLong(), "NZ",
				UTC, false, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is alias node ID because public node owned by different user")
			.returns(input.getObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_existingAliasNotOwned() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var existing = new ObjectDatumStreamAliasEntity(randomUUID(), now(), now(),
				ObjectDatumKind.Node, randomLong(), randomSourceId(), randomLong(), randomSourceId());
		given(aliasDao.get(existing.getStreamId())).willReturn(existing);

		final var existingOwnership = new BasicSolarNodeOwnership(existing.getObjectId(), randomLong(),
				"NZ", UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(existing.getObjectId())).willReturn(existingOwnership);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, existing.getStreamId(), input))
			.as("Denied ID is existing alias node ID because owned by different user")
			.returns(existing.getObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	private ObjectDatumStreamAliasEntityInput crossAccountInput(boolean aliasPrivate) {
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(new BasicSolarNodeOwnership(input.getOriginalObjectId(), randomLong(), "NZ",
						UTC, true, false));
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId()))
				.willReturn(new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ", UTC,
						aliasPrivate, false));
		return input;
	}

	private ObjectDatumStreamAliasGrantEntityInput grantInput(Long... nodeIds) {
		final var input = new ObjectDatumStreamAliasGrantEntityInput();
		input.setGranteeId(randomLong());
		input.setNodeIds(nodeIds);
		return input;
	}

	private void becomeRestrictedToken() {
		final var policy = BasicSecurityPolicy.builder().withSourceIds(Set.of("/foo")).build();
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_crossAccount_granted() {
		// GIVEN
		final var input = crossAccountInput(true);
		given(aliasDao.aliasAllowed(input.getOriginalObjectId(), input.getOriginalSourceId(),
				input.getObjectId())).willReturn(true);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input);
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_crossAccount_publicAliasNode() {
		// GIVEN
		final var input = crossAccountInput(false);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Public node denied unless the database rule allows it")
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.returns(input.getOriginalObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_crossAccount_publicAliasNode_allowed() {
		// GIVEN
		final var input = crossAccountInput(false);
		given(aliasDao.aliasAllowed(input.getOriginalObjectId(), input.getOriginalSourceId(),
				input.getObjectId())).willReturn(true);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input);
	}

	@Test
	public void saveAliasAccessCheck_noPolicy_crossAccount_noOriginalSource() {
		// GIVEN
		final var input = crossAccountInput(true);
		input.setOriginalSourceId(null);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is original node ID because source cannot be verified")
			.returns(input.getOriginalObjectId(), from(AuthorizationException::getId))
			;
		then(aliasDao).should(never()).aliasAllowed(any(), any(), any());
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_withPolicy_crossAccount() {
		// GIVEN
		final var input = crossAccountInput(true);

		// WHEN
		becomeRestrictedToken();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Restricted token cannot use stream from another account")
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			;
		then(aliasDao).should(never()).aliasAllowed(any(), any(), any());
		// @formatter:on
	}

	private ObjectDatumStreamAliasEntityInput sameAccountInput() {
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(new BasicSolarNodeOwnership(input.getOriginalObjectId(), TEST_USER_ID, "NZ",
						UTC, true, false));
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(
				new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ", UTC, true, false));
		return input;
	}

	@Test
	public void saveAliasesAccessCheck_ok() {
		// GIVEN
		final var sameAccount = sameAccountInput();
		final var otherAccount = crossAccountInput(true);
		given(aliasDao.aliasAllowed(otherAccount.getOriginalObjectId(),
				otherAccount.getOriginalSourceId(), otherAccount.getObjectId())).willReturn(true);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.saveAliasesAccessCheck(TEST_USER_ID, List.of(sameAccount, otherAccount));
	}

	@Test
	public void saveAliasesAccessCheck_oneDenied() {
		// GIVEN
		final var sameAccount = sameAccountInput();
		final var otherAccount = crossAccountInput(true);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasesAccessCheck(TEST_USER_ID,
					List.of(sameAccount, otherAccount)))
			.as("Denied ID is original node ID of input without grant")
			.returns(otherAccount.getOriginalObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasesAccessCheck_wrongUser() {
		// WHEN
		becomeUser(randomString(), randomString(), randomLong());

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.saveAliasesAccessCheck(TEST_USER_ID, List.of()));
	}

	@Test
	public void saveAliasesAccessCheck_tooMany() {
		// GIVEN
		final var inputs = Collections.nCopies(UserDatumStreamAliasBiz.MAX_BULK_ALIASES + 1,
				new ObjectDatumStreamAliasEntityInput());

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.isThrownBy(() -> aspect.saveAliasesAccessCheck(TEST_USER_ID, inputs))
			;
		then(nodeOwnershipDao).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void listAvailableAliasStreamsAccessCheck_ok() {
		// GIVEN
		final Long nodeId = randomLong();
		given(nodeOwnershipDao.ownershipForNodeId(nodeId))
				.willReturn(new BasicSolarNodeOwnership(nodeId, TEST_USER_ID, "NZ", UTC, true, false));

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.listAvailableAliasStreamsAccessCheck(TEST_USER_ID, nodeId);
	}

	@Test
	public void listAvailableAliasStreamsAccessCheck_publicNode() {
		// GIVEN
		final Long nodeId = randomLong();
		given(nodeOwnershipDao.ownershipForNodeId(nodeId))
				.willReturn(new BasicSolarNodeOwnership(nodeId, TEST_USER_ID, "NZ", UTC, false, false));

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.listAvailableAliasStreamsAccessCheck(TEST_USER_ID, nodeId);
	}

	@Test
	public void listAvailableAliasStreamsAccessCheck_otherUserNode() {
		// GIVEN
		final Long nodeId = randomLong();
		given(nodeOwnershipDao.ownershipForNodeId(nodeId))
				.willReturn(new BasicSolarNodeOwnership(nodeId, randomLong(), "NZ", UTC, true, false));

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.listAvailableAliasStreamsAccessCheck(TEST_USER_ID, nodeId))
			.as("Denied ID is node owned by different user")
			.returns(nodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void listAvailableAliasStreamsAccessCheck_withPolicy() {
		// WHEN
		becomeRestrictedToken();

		// THEN
		thenExceptionOfType(AuthorizationException.class).isThrownBy(
				() -> aspect.listAvailableAliasStreamsAccessCheck(TEST_USER_ID, randomLong()));
	}

	@Test
	public void readAliasGrantAccessCheck_ok() {
		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.readAliasGrantAccessCheck(TEST_USER_ID);
	}

	@Test
	public void readAliasGrantAccessCheck_wrongUser() {
		// WHEN
		becomeUser(randomString(), randomString(), randomLong());

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.readAliasGrantAccessCheck(TEST_USER_ID));
	}

	@Test
	public void readAliasGrantAccessCheck_withPolicy() {
		// WHEN
		becomeRestrictedToken();

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.readAliasGrantAccessCheck(TEST_USER_ID));
	}

	@Test
	public void changeAliasGrantAccessCheck_withPolicy() {
		// WHEN
		becomeRestrictedToken();

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.changeAliasGrantAccessCheck(TEST_USER_ID));
	}

	@Test
	public void saveAliasGrantAccessCheck_ownNode() {
		// GIVEN
		final Long nodeId = randomLong();
		given(nodeOwnershipDao.ownershipForNodeId(nodeId))
				.willReturn(new BasicSolarNodeOwnership(nodeId, TEST_USER_ID, "NZ", UTC, true, false));

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.saveAliasGrantAccessCheck(TEST_USER_ID, grantInput(nodeId));
	}

	@Test
	public void saveAliasGrantAccessCheck_noNodes() {
		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		aspect.saveAliasGrantAccessCheck(TEST_USER_ID, grantInput((Long[]) null));
		then(nodeOwnershipDao).shouldHaveNoInteractions();
	}

	@Test
	public void saveAliasGrantAccessCheck_otherUserNode() {
		// GIVEN
		final Long ownNodeId = randomLong();
		final Long otherNodeId = randomLong();
		given(nodeOwnershipDao.ownershipForNodeId(ownNodeId)).willReturn(
				new BasicSolarNodeOwnership(ownNodeId, TEST_USER_ID, "NZ", UTC, true, false));
		given(nodeOwnershipDao.ownershipForNodeId(otherNodeId)).willReturn(
				new BasicSolarNodeOwnership(otherNodeId, randomLong(), "NZ", UTC, true, false));

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasGrantAccessCheck(TEST_USER_ID,
					grantInput(ownNodeId, otherNodeId)))
			.as("Denied ID is node owned by different user")
			.returns(otherNodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasGrantAccessCheck_withPolicy() {
		// WHEN
		becomeRestrictedToken();

		// THEN
		thenExceptionOfType(AuthorizationException.class).isThrownBy(
				() -> aspect.saveAliasGrantAccessCheck(TEST_USER_ID, grantInput(randomLong())));
	}

	@Test
	public void saveAliasAccessCheck_withSourcePolicy_ok() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var originalOwnership = new BasicSolarNodeOwnership(input.getOriginalObjectId(),
				TEST_USER_ID, "NZ", UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(originalOwnership);

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withSourceIds(Set.of(input.getOriginalSourceId(), input.getSourceId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input);
	}

	@Test
	public void saveAliasAccessCheck_withSourcePolicy_notOriginalSourceId() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var originalOwnership = new BasicSolarNodeOwnership(input.getOriginalObjectId(),
				TEST_USER_ID, "NZ", UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(originalOwnership);

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withSourceIds(Set.of(input.getSourceId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is original source ID because not allowed by policy")
			.returns(new String[] { input.getOriginalSourceId() }, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_withSourcePolicy_notAliasSourceId() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var originalOwnership = new BasicSolarNodeOwnership(input.getOriginalObjectId(),
				TEST_USER_ID, "NZ", UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(originalOwnership);

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withSourceIds(Set.of(input.getSourceId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is original source ID because not allowed by policy")
			.returns(new String[] { input.getOriginalSourceId() }, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_withNodePolicy_ok() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var originalOwnership = new BasicSolarNodeOwnership(input.getOriginalObjectId(),
				TEST_USER_ID, "NZ", UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(originalOwnership);

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withNodeIds(Set.of(input.getOriginalObjectId(), input.getObjectId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input);
	}

	@Test
	public void saveAliasAccessCheck_withNodePolicy_notOriginalNodeId() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		final var originalOwnership = new BasicSolarNodeOwnership(input.getOriginalObjectId(),
				TEST_USER_ID, "NZ", UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getOriginalObjectId()))
				.willReturn(originalOwnership);

		final var aliasOwnership = new BasicSolarNodeOwnership(input.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(input.getObjectId())).willReturn(aliasOwnership);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withNodeIds(Set.of(input.getObjectId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is original node ID because not allowed by policy")
			.returns(input.getOriginalObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void saveAliasAccessCheck_withNodePolicy_notAliasNodeId() {
		// GIVEN
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(randomSourceId());
		input.setObjectId(randomLong());
		input.setSourceId(randomSourceId());

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withNodeIds(Set.of(input.getOriginalObjectId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			.as("Denied ID is alias node ID because not allowed by policy")
			.returns(input.getObjectId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_noAuth() {
		// GIVEN
		final var filter = new BasicDatumCriteria();

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter));
	}

	@Test
	public void listAliasAccessCheck_wrongAuth() {
		// GIVEN
		final var filter = new BasicDatumCriteria();

		// WHEN
		becomeUser(randomString(), randomString(), randomLong());

		// THEN
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter));
	}

	@Test
	public void listAliasAccessCheck_noPolicy_ok() throws Throwable {
		// GIVEN
		final var filter = new BasicDatumCriteria();
		filter.setNodeId(randomLong());
		filter.setSourceId(randomSourceId());

		final var ownership = new BasicSolarNodeOwnership(filter.getNodeId(), TEST_USER_ID, "NZ", UTC,
				true, false);
		given(nodeOwnershipDao.ownershipForNodeId(filter.getNodeId())).willReturn(ownership);

		final Object joinPointResult = new Object();
		given(pjp.proceed()).willReturn(joinPointResult);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		final var result = aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter);

		// @formatter:off
		and.then(result)
			.as("JoinPoint result returned")
			.isSameAs(joinPointResult)
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_noPolicy_notNodeOwner() {
		// GIVEN
		final var filter = new BasicDatumCriteria();
		filter.setNodeId(randomLong());
		filter.setSourceId(randomSourceId());

		final var ownership = new BasicSolarNodeOwnership(filter.getNodeId(), randomLong(), "NZ", UTC,
				true, false);
		given(nodeOwnershipDao.ownershipForNodeId(filter.getNodeId())).willReturn(ownership);

		// WHEN
		becomeUser(randomString(), randomString(), TEST_USER_ID);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter))
			.as("Denied ID is node ID because owned by different user")
			.returns(filter.getNodeIds(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_withSourcePolicy_ok() throws Throwable {
		// GIVEN
		final var filter = new BasicDatumCriteria();
		filter.setNodeId(randomLong());
		filter.setSourceId(randomSourceId());

		final var ownership = new BasicSolarNodeOwnership(filter.getNodeId(), TEST_USER_ID, "NZ", UTC,
				true, false);
		given(nodeOwnershipDao.ownershipForNodeId(filter.getNodeId())).willReturn(ownership);

		final Object joinPointResult = new Object();
		given(pjp.proceed()).willReturn(joinPointResult);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withSourceIds(Set.of(filter.getSourceId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		final var result = aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter);

		// @formatter:off
		and.then(result)
			.as("JoinPoint result returned")
			.isSameAs(joinPointResult)
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_withSourcePolicy_notSourceId() {
		// GIVEN
		final var filter = new BasicDatumCriteria();
		filter.setNodeId(randomLong());
		filter.setSourceId(randomSourceId());

		final var ownership = new BasicSolarNodeOwnership(filter.getNodeId(), TEST_USER_ID, "NZ", UTC,
				true, false);
		given(nodeOwnershipDao.ownershipForNodeId(filter.getNodeId())).willReturn(ownership);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withSourceIds(Set.of(randomSourceId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter))
			.as("Denied ID is source IDs because not allowed by policy")
			.returns(new String[] { filter.getSourceId() }, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_withSourcePolicy_restrictedSourceId() throws Throwable {
		// GIVEN
		final var filter = new BasicDatumCriteria();
		filter.setNodeId(randomLong());
		filter.setSourceIds(new String[] { randomSourceId(), randomSourceId() });

		final Object joinPointResult = new Object();
		given(pjp.proceed(any())).willReturn(joinPointResult);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withSourceIds(Set.of(filter.getSourceId())) // only first source ID
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		final var ownership = new BasicSolarNodeOwnership(filter.getNodeId(), TEST_USER_ID, "NZ", UTC,
				true, false);
		given(nodeOwnershipDao.ownershipForNodeId(filter.getNodeId())).willReturn(ownership);

		// THEN
		final var result = aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter);

		// @formatter:off
		then(pjp).should().proceed(pjpArgCaptor.capture());
		and.then(pjpArgCaptor.getValue())
			.hasSize(2)
			.satisfies(args -> {
				and.then(args[0])
					.as("First arg is same user ID as given")
					.isEqualTo(TEST_USER_ID)
					;
				
				and.then(args[1])
					.asInstanceOf(type(ObjectDatumStreamAliasFilter.class))
					.as("Filter argument not same instance as given")
					.isNotSameAs(filter)
					.as("Original node ID provided as not restricted by policy")
					.returns(filter.getNodeIds(), from(ObjectDatumStreamAliasFilter::getNodeIds))
					.as("Restricted to source ID allowed in policy")
					.returns(new String[] { filter.getSourceId() }, from(ObjectDatumStreamAliasFilter::getSourceIds))
					;
			})
			;
		
		and.then(result)
			.as("JoinPoint result returned")
			.isSameAs(joinPointResult)
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_withNodePolicy_ok() throws Throwable {
		// GIVEN
		final var filter = new BasicDatumCriteria();
		filter.setNodeId(randomLong());
		filter.setSourceId(randomSourceId());

		final var ownership = new BasicSolarNodeOwnership(filter.getNodeId(), TEST_USER_ID, "NZ", UTC,
				true, false);
		given(nodeOwnershipDao.ownershipForNodeId(filter.getNodeId())).willReturn(ownership);

		final Object joinPointResult = new Object();
		given(pjp.proceed()).willReturn(joinPointResult);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withNodeIds(Set.of(filter.getNodeId()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		final var result = aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter);

		// @formatter:off
		and.then(result)
			.as("JoinPoint result returned")
			.isSameAs(joinPointResult)
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_withNodePolicy_notNodeId() {
		// GIVEN
		final var filter = new BasicDatumCriteria();
		filter.setNodeId(randomLong());
		filter.setSourceId(randomSourceId());

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withNodeIds(Set.of(randomLong()))
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter))
			.as("Denied ID is node ID because not allowed by policy")
			.returns(filter.getNodeIds(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_withNodePolicy_restrictedNodeId() throws Throwable {
		// GIVEN
		final var filter = new BasicDatumCriteria();
		filter.setNodeIds(new Long[] { randomLong(), randomLong() });
		filter.setSourceId(randomSourceId());

		final Object joinPointResult = new Object();
		given(pjp.proceed(any())).willReturn(joinPointResult);

		// WHEN
		// @formatter:off
		final var policy = BasicSecurityPolicy.builder()
				.withNodeIds(Set.of(filter.getNodeId())) // only first node ID
				.build()
				;
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID, policy);
		// @formatter:on

		final var ownership = new BasicSolarNodeOwnership(filter.getNodeId(), TEST_USER_ID, "NZ", UTC,
				true, false);
		given(nodeOwnershipDao.ownershipForNodeId(filter.getNodeId())).willReturn(ownership);

		// THEN
		final var result = aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter);

		// @formatter:off
		then(pjp).should().proceed(pjpArgCaptor.capture());
		and.then(pjpArgCaptor.getValue())
			.hasSize(2)
			.satisfies(args -> {
				and.then(args[0])
					.as("First arg is same user ID as given")
					.isEqualTo(TEST_USER_ID)
					;
				
				and.then(args[1])
					.asInstanceOf(type(ObjectDatumStreamAliasFilter.class))
					.as("Filter argument not same instance as given")
					.isNotSameAs(filter)
					.as("Restricted to node ID allowed in policy")
					.returns(new Long[] { filter.getNodeId() }, from(ObjectDatumStreamAliasFilter::getNodeIds))
					.as("Original source IDs provided as not restricted by policy")
					.returns(filter.getSourceIds(), from(ObjectDatumStreamAliasFilter::getSourceIds))
					;
			})
			;
		
		and.then(result)
			.as("JoinPoint result returned")
			.isSameAs(joinPointResult)
			;
		// @formatter:on
	}

	private ObjectDatumStreamAliasEntityInput sameOwnerInput(String originalSourceId) {
		final var input = new ObjectDatumStreamAliasEntityInput();
		input.setOriginalObjectId(randomLong());
		input.setOriginalSourceId(originalSourceId);
		input.setObjectId(randomLong());
		input.setSourceId("/ok/alias");
		for ( Long nodeId : List.of(input.getOriginalObjectId(), input.getObjectId()) ) {
			given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(
					new BasicSolarNodeOwnership(nodeId, TEST_USER_ID, "NZ", UTC, true, false));
		}
		return input;
	}

	private void becomeSourcePolicyToken(String... sourceIds) {
		becomeToken(randomString(), SecurityTokenType.User, TEST_USER_ID,
				BasicSecurityPolicy.builder().withSourceIds(Set.of(sourceIds)).build());
	}

	@Test
	public void saveAliasAccessCheck_withSourcePatternPolicy_ok() {
		// GIVEN
		final var input = sameOwnerInput("/ok/1");
		becomeSourcePolicyToken("/ok/*");

		// THEN
		aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input);
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			/ok/*,   /ok/deep/1
			/ok/*,   /other/1
			/ok/*,   /ok/*
			/ok/*,   /ok/**
			/ok/1,   /ok/*
			/ok/1,   /**
			""")
	public void saveAliasAccessCheck_withSourcePolicy_denied(String policySourceId,
			String originalSourceId) {
		// GIVEN
		final var input = sameOwnerInput(originalSourceId);
		becomeSourcePolicyToken(policySourceId);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Original source ID outside the policy, or a pattern, denied")
			.isThrownBy(() -> aspect.saveAliasAccessCheck(TEST_USER_ID, randomUUID(), input))
			;
		// @formatter:on
	}

	private String[] listedSourceIds(BasicDatumCriteria filter) throws Throwable {
		aspect.listAliasAccessCheck(pjp, TEST_USER_ID, filter);
		then(pjp).should().proceed(pjpArgCaptor.capture());
		return ((ObjectDatumStreamAliasFilter) pjpArgCaptor.getValue()[1]).getSourceIds();
	}

	@Test
	public void listAliasAccessCheck_withSourcePatternPolicy_noSourceId() throws Throwable {
		// GIVEN
		becomeSourcePolicyToken("/ok/*");

		// WHEN
		final String[] result = listedSourceIds(new BasicDatumCriteria());

		// THEN
		// @formatter:off
		and.then(result)
			.as("Restricted to policy source ID pattern")
			.containsExactly("/ok/*")
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_withSourcePatternPolicy_restrictedSourceId() throws Throwable {
		// GIVEN
		becomeSourcePolicyToken("/ok/*");
		final var filter = new BasicDatumCriteria();
		filter.setSourceIds(new String[] { "/ok/1", "/other/1", "/ok/a*", "/other/*" });

		// WHEN
		final String[] result = listedSourceIds(filter);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Only source IDs and patterns covered by the policy pattern kept")
			.containsExactlyInAnyOrder("/ok/1", "/ok/a*")
			;
		// @formatter:on
	}

	@Test
	public void listAliasAccessCheck_withSourcePolicy_pattern() throws Throwable {
		// GIVEN
		becomeSourcePolicyToken("/ok/1", "/ok/2", "/other/1");
		final var filter = new BasicDatumCriteria();
		filter.setSourceId("/ok/*");

		// WHEN
		final String[] result = listedSourceIds(filter);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Pattern resolved to the matching policy source IDs")
			.containsExactlyInAnyOrder("/ok/1", "/ok/2")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/ok/**", "/*/1", "/other/1" })
	public void deleteAliasAccessCheck_withSourcePatternPolicy_denied(String sourceId) throws Throwable {
		// GIVEN
		becomeSourcePolicyToken("/ok/*");
		final var filter = new BasicDatumCriteria();
		filter.setSourceId(sourceId);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Source ID or pattern that matches more than the policy denied")
			.isThrownBy(() -> aspect.deleteAliasAccessCheck(pjp, TEST_USER_ID, filter))
			;
		then(pjp).shouldHaveNoInteractions();
		// @formatter:on
	}

}
