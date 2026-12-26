/* ==================================================================
 * DaoUserNodeInstructionBizTests.java - 16/11/2025 3:33:34 pm
 * 
 * Copyright 2025 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.biz.dao.test;

import static java.time.Instant.now;
import static net.solarnetwork.central.common.http.HttpConstants.OAUTH_CLIENT_ID_SETTING;
import static net.solarnetwork.central.common.http.HttpConstants.OAUTH_CLIENT_SECRET_SETTING;
import static net.solarnetwork.central.common.http.HttpConstants.OAUTH_TOKEN_URL_SETTING;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Completed;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Queued;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity.EXPRESSION_SETTINGS_PROP;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.common.dao.ClientAccessTokenDao;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.CommonTestUtils;
import net.solarnetwork.central.user.biz.UserNodeInstructionBiz;
import net.solarnetwork.central.user.biz.UserNodeInstructionService;
import net.solarnetwork.central.user.biz.dao.DaoUserNodeInstructionBiz;
import net.solarnetwork.central.user.dao.BasicUserNodeInstructionTaskFilter;
import net.solarnetwork.central.user.dao.UserNodeInstructionTaskDao;
import net.solarnetwork.central.user.dao.UserNodeInstructionTaskFilter;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntityInput;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskSimulationOutput;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Test cases for the {@link UserNodeInstructionBiz} class.
 * 
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserNodeInstructionBizTests {

	private final static String TEST_SCHEDULE = "60";

	@Mock
	private UserNodeInstructionService instructionService;

	@Mock
	private UserNodeInstructionTaskDao instructionTaskDao;

	@Mock
	private ClientAccessTokenDao clientAccessTokenDao;

	@Captor
	private ArgumentCaptor<UserNodeInstructionTaskEntity> instructionTaskCaptor;

	@Captor
	private ArgumentCaptor<UserNodeInstructionTaskFilter> instructionTaskFilterCaptor;

	private DaoUserNodeInstructionBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoUserNodeInstructionBiz(instructionService, instructionTaskDao,
				clientAccessTokenDao);

		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		biz.setValidator(factory.getValidator());
	}

	@AfterEach
	public void teardown() {
		SecurityContextHolder.getContext().setAuthentication(null);
	}

	@Test
	public void controlInstructionTaskEntity_save_create() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);

		// save and retrieve
		given(instructionTaskDao.save(any(UserNodeInstructionTaskEntity.class))).willReturn(pk);
		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		final Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setNodeId(randomLong());
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		UserLongCompositePK unassignedPk = UserLongCompositePK.unassignedEntityIdKey(userId);
		UserNodeInstructionTaskEntity result = biz.saveControlInstructionTask(unassignedPk, input);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().save(instructionTaskCaptor.capture());

		and.then(instructionTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(unassignedPk, from(UserNodeInstructionTaskEntity::getId))
			.as("Enabled from input passed to DAO")
			.returns(true, from(UserNodeInstructionTaskEntity::isEnabled))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(UserNodeInstructionTaskEntity::getName))
			.as("Node ID from input passed to DAO")
			.returns(input.getNodeId(), from(UserNodeInstructionTaskEntity::getNodeId))
			.as("Topic from input passed to DAO")
			.returns(input.getTopic(), from(UserNodeInstructionTaskEntity::getTopic))
			.as("Schedule from input passed to DAO")
			.returns(input.getSchedule(), from(UserNodeInstructionTaskEntity::getSchedule))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(UserNodeInstructionTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(UserNodeInstructionTaskEntity::getExecuteAt))
			.as("Service properties from input passed to DAO")
			.returns(sprops, from(UserNodeInstructionTaskEntity::getServiceProperties))
			.as("Message is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getMessage))
			.as("Last execut at is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.as("Result properties is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getResultProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	private SecurityPolicy policyForNodes(Long... nodeIds) {
		return BasicSecurityPolicy.builder().withNodeIds(new LinkedHashSet<>(Arrays.asList(nodeIds)))
				.build();
	}

	private SecurityToken becomeAuthenticatedUserToken(final Long userId, final SecurityPolicy policy) {
		AuthenticatedToken token = new AuthenticatedToken(
				new org.springframework.security.core.userdetails.User("user", "pass", true, true, true,
						true, AuthorityUtils.NO_AUTHORITIES),
				SecurityTokenType.User, userId, policy);
		TestingAuthenticationToken auth = new TestingAuthenticationToken(token, "123", "ROLE_USER");
		SecurityContextHolder.getContext().setAuthentication(auth);
		return token;
	}

	@Test
	public void controlInstructionTaskEntity_save_create_nodeIdPolicy_allowed() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);
		final Long nodeId = randomLong();

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId));

		// save and retrieve
		given(instructionTaskDao.save(any(UserNodeInstructionTaskEntity.class))).willReturn(pk);
		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		final Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setNodeId(nodeId);
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		UserLongCompositePK unassignedPk = UserLongCompositePK.unassignedEntityIdKey(userId);
		UserNodeInstructionTaskEntity result = biz.saveControlInstructionTask(unassignedPk, input);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().save(instructionTaskCaptor.capture());

		and.then(instructionTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(unassignedPk, from(UserNodeInstructionTaskEntity::getId))
			.as("Enabled from input passed to DAO")
			.returns(true, from(UserNodeInstructionTaskEntity::isEnabled))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(UserNodeInstructionTaskEntity::getName))
			.as("Node ID from input passed to DAO")
			.returns(input.getNodeId(), from(UserNodeInstructionTaskEntity::getNodeId))
			.as("Topic from input passed to DAO")
			.returns(input.getTopic(), from(UserNodeInstructionTaskEntity::getTopic))
			.as("Schedule from input passed to DAO")
			.returns(input.getSchedule(), from(UserNodeInstructionTaskEntity::getSchedule))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(UserNodeInstructionTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(UserNodeInstructionTaskEntity::getExecuteAt))
			.as("Service properties from input passed to DAO")
			.returns(sprops, from(UserNodeInstructionTaskEntity::getServiceProperties))
			.as("Message is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getMessage))
			.as("Last execut at is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.as("Result properties is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getResultProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_save_create_nodeIdPolicy_deined() {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		// policy has other node ID
		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId + 1));

		// WHEN
		final Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setNodeId(nodeId);
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		UserLongCompositePK unassignedPk = UserLongCompositePK.unassignedEntityIdKey(userId);

		// WHEN
		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class, () -> {
			biz.saveControlInstructionTask(unassignedPk, input);
		});

		// THEN
		// @formatter:off
		then(instructionTaskDao).shouldHaveNoInteractions();

		and.then(ex)
			.as("Reason is deined")
			.returns(AuthorizationException.Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.as("Input node ID is exception ID")
			.returns(nodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_save_update() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);

		// save and retrieve
		given(instructionTaskDao.save(any(UserNodeInstructionTaskEntity.class))).willReturn(pk);
		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(randomLong());
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		UserNodeInstructionTaskEntity result = biz.saveControlInstructionTask(pk, input);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().save(instructionTaskCaptor.capture());

		and.then(instructionTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(pk, from(UserNodeInstructionTaskEntity::getId))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(UserNodeInstructionTaskEntity::getName))
			.as("Node ID from input passed to DAO")
			.returns(input.getNodeId(), from(UserNodeInstructionTaskEntity::getNodeId))
			.as("Topic from input passed to DAO")
			.returns(input.getTopic(), from(UserNodeInstructionTaskEntity::getTopic))
			.as("Schedule from input passed to DAO")
			.returns(input.getSchedule(), from(UserNodeInstructionTaskEntity::getSchedule))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(UserNodeInstructionTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(UserNodeInstructionTaskEntity::getExecuteAt))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(UserNodeInstructionTaskEntity::getServiceProperties))
			.as("Message is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getMessage))
			.as("Last execut at is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.as("Result properties is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getResultProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	/**
	 * Assert that an operation on an unknown task is refused.
	 */
	private void thenUnknownTaskIsRefused(UserLongCompositePK pk, ThrowingCallable operation) {
		// @formatter:off
		and.thenExceptionOfType(AuthorizationException.class)
			.as("Unknown task refused")
			.isThrownBy(operation)
			.as("Reason is an unknown object")
			.returns(AuthorizationException.Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.as("Error is for the task")
			.returns(pk, from(AuthorizationException::getId))
			;
		// @formatter:on
		then(instructionTaskDao).should().get(pk);
		then(instructionTaskDao).shouldHaveNoMoreInteractions();
	}

	private UserNodeInstructionTaskEntityInput taskInput() {
		final var input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(randomLong());
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		return input;
	}

	@Test
	public void controlInstructionTaskEntity_save_update_unknown() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		// THEN
		thenUnknownTaskIsRefused(pk, () -> biz.saveControlInstructionTask(pk, taskInput()));
	}

	@Test
	public void controlInstructionTaskEntity_save_expectedState_unknown() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		// THEN
		thenUnknownTaskIsRefused(pk, () -> biz.saveControlInstructionTask(pk, taskInput(), Completed));
	}

	@Test
	public void controlInstructionTaskEntity_updateState_unknown() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		// THEN
		thenUnknownTaskIsRefused(pk, () -> biz.updateControlInstructionTaskState(pk, Queued));
	}

	@Test
	public void updateEnabled_forTask_unknown() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		// THEN
		thenUnknownTaskIsRefused(pk, () -> biz.updateControlInstructionTaskEnabled(pk, true));
	}

	@Test
	public void controlInstructionTaskEntity_save_update_nodeIdPolicy_allowed() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);
		final Long nodeId = randomLong();

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId));

		// save and retrieve
		given(instructionTaskDao.save(any(UserNodeInstructionTaskEntity.class))).willReturn(pk);
		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(nodeId);
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		UserNodeInstructionTaskEntity result = biz.saveControlInstructionTask(pk, input);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().save(instructionTaskCaptor.capture());

		and.then(instructionTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(pk, from(UserNodeInstructionTaskEntity::getId))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(UserNodeInstructionTaskEntity::getName))
			.as("Node ID from input passed to DAO")
			.returns(input.getNodeId(), from(UserNodeInstructionTaskEntity::getNodeId))
			.as("Topic from input passed to DAO")
			.returns(input.getTopic(), from(UserNodeInstructionTaskEntity::getTopic))
			.as("Schedule from input passed to DAO")
			.returns(input.getSchedule(), from(UserNodeInstructionTaskEntity::getSchedule))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(UserNodeInstructionTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(UserNodeInstructionTaskEntity::getExecuteAt))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(UserNodeInstructionTaskEntity::getServiceProperties))
			.as("Message is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getMessage))
			.as("Last execut at is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.as("Result properties is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getResultProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_save_update_nodeIdPolicy_denied() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final Long nodeId = randomLong();

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId + 1));

		// WHEN
		final Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		final UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(nodeId);
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));

		// WHEN
		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class, () -> {
			biz.saveControlInstructionTask(pk, input);
		});

		// THEN
		// @formatter:off
		then(instructionTaskDao).shouldHaveNoInteractions();

		and.then(ex)
			.as("Reason is deined")
			.returns(AuthorizationException.Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.as("Input node ID is exception ID")
			.returns(nodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_save_invalidState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(randomLong());
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setExecuteAt(now());

		// WHEN
		for ( BasicClaimableJobState state : EnumSet.complementOf(EnumSet.of(Queued, Completed)) ) {
			input.setState(state);
			ValidationException ex = catchThrowableOfType(ValidationException.class,
					() -> biz.saveControlInstructionTask(pk, input));

			// THEN
			// @formatter:off
			and.then(ex)
				.as("Validation exception is thrown because not allowed set %s state", state)
				.isNotNull()
				.extracting(e -> e.getErrors().getFieldError("state"))
				.as("Validation is on the state field")
				.isNotNull()
				;
			// @formatter:on
		}
	}

	@Test
	public void controlInstructionTaskEntity_save_expectedState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);

		// save and retrieve
		given(instructionTaskDao.updateTaskConfiguration(any(UserNodeInstructionTaskEntity.class),
				eq(Completed))).willReturn(true);
		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(randomLong());
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		UserNodeInstructionTaskEntity result = biz.saveControlInstructionTask(pk, input, Completed);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().updateTaskConfiguration(instructionTaskCaptor.capture(), eq(Completed));

		and.then(instructionTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(pk, from(UserNodeInstructionTaskEntity::getId))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(UserNodeInstructionTaskEntity::getName))
			.as("Node ID from input passed to DAO")
			.returns(input.getNodeId(), from(UserNodeInstructionTaskEntity::getNodeId))
			.as("Topic from input passed to DAO")
			.returns(input.getTopic(), from(UserNodeInstructionTaskEntity::getTopic))
			.as("Schedule from input passed to DAO")
			.returns(input.getSchedule(), from(UserNodeInstructionTaskEntity::getSchedule))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(UserNodeInstructionTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(UserNodeInstructionTaskEntity::getExecuteAt))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(UserNodeInstructionTaskEntity::getServiceProperties))
			.as("Message is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getMessage))
			.as("Last execut at is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.as("Result properties is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getResultProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_save_expectedState_nodeIdPolicy_allowed() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);
		final Long nodeId = randomLong();

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId));

		// save and retrieve
		given(instructionTaskDao.updateTaskConfiguration(any(UserNodeInstructionTaskEntity.class),
				eq(Completed))).willReturn(true);
		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(nodeId);
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		UserNodeInstructionTaskEntity result = biz.saveControlInstructionTask(pk, input, Completed);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().updateTaskConfiguration(instructionTaskCaptor.capture(), eq(Completed));

		and.then(instructionTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(pk, from(UserNodeInstructionTaskEntity::getId))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(UserNodeInstructionTaskEntity::getName))
			.as("Node ID from input passed to DAO")
			.returns(input.getNodeId(), from(UserNodeInstructionTaskEntity::getNodeId))
			.as("Topic from input passed to DAO")
			.returns(input.getTopic(), from(UserNodeInstructionTaskEntity::getTopic))
			.as("Schedule from input passed to DAO")
			.returns(input.getSchedule(), from(UserNodeInstructionTaskEntity::getSchedule))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(UserNodeInstructionTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(UserNodeInstructionTaskEntity::getExecuteAt))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(UserNodeInstructionTaskEntity::getServiceProperties))
			.as("Message is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getMessage))
			.as("Last execut at is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.as("Result properties is null")
			.returns(null, from(UserNodeInstructionTaskEntity::getResultProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_save_expectedState_nodeIdPolicy_deined() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final Long nodeId = randomLong();

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId + 1));

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(nodeId);
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setServiceProperties(new LinkedHashMap<>(sprops));

		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class, () -> {
			biz.saveControlInstructionTask(pk, input, Completed);
		});

		// THEN
		// @formatter:off
		then(instructionTaskDao).shouldHaveNoInteractions();

		and.then(ex)
			.as("Reason is deined")
			.returns(AuthorizationException.Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.as("Input node ID is exception ID")
			.returns(nodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	/**
	 * Create a task that uses OAuth.
	 *
	 * @param pk
	 *        the task ID
	 * @param clientSecret
	 *        the OAuth client secret
	 * @return the task
	 */
	private static UserNodeInstructionTaskEntity oauthTask(UserLongCompositePK pk, String clientSecret) {
		final var task = new UserNodeInstructionTaskEntity(pk);
		task.setName(randomString());
		// @formatter:off
		task.setServiceProps(Map.of(EXPRESSION_SETTINGS_PROP, Map.of(
				OAUTH_TOKEN_URL_SETTING, "https://example.com/oauth/token",
				OAUTH_CLIENT_ID_SETTING, "client",
				OAUTH_CLIENT_SECRET_SETTING, clientSecret)));
		// @formatter:on
		return task;
	}

	private void thenSavedLoginsAreDeleted(UserNodeInstructionTaskEntity task) {
		then(clientAccessTokenDao).should().deleteForRegistration(task.getUserId(),
				task.oauthClientIdentity().registrationId());
		then(clientAccessTokenDao).shouldHaveNoMoreInteractions();
	}

	@Test
	public void controlInstructionTaskEntity_save_update_oauthSettingsChanged() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final UserNodeInstructionTaskEntity before = oauthTask(pk, "secret-1");
		final UserNodeInstructionTaskEntity after = oauthTask(pk, "secret-2");
		given(instructionTaskDao.get(pk)).willReturn(before, after);
		given(instructionTaskDao.save(any(UserNodeInstructionTaskEntity.class))).willReturn(pk);

		// WHEN
		biz.saveControlInstructionTask(pk, taskInput());

		// THEN
		thenSavedLoginsAreDeleted(before);
	}

	@Test
	public void controlInstructionTaskEntity_save_update_oauthSettingsRemoved() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final UserNodeInstructionTaskEntity before = oauthTask(pk, "secret-1");
		final UserNodeInstructionTaskEntity after = new UserNodeInstructionTaskEntity(pk);
		given(instructionTaskDao.get(pk)).willReturn(before, after);
		given(instructionTaskDao.save(any(UserNodeInstructionTaskEntity.class))).willReturn(pk);

		// WHEN
		biz.saveControlInstructionTask(pk, taskInput());

		// THEN
		thenSavedLoginsAreDeleted(before);
	}

	@Test
	public void controlInstructionTaskEntity_save_update_oauthSettingsNotChanged() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(instructionTaskDao.get(pk)).willReturn(oauthTask(pk, "secret-1"),
				oauthTask(pk, "secret-1"));
		given(instructionTaskDao.save(any(UserNodeInstructionTaskEntity.class))).willReturn(pk);

		// WHEN
		biz.saveControlInstructionTask(pk, taskInput());

		// THEN
		then(clientAccessTokenDao).shouldHaveNoInteractions();
	}

	@Test
	public void controlInstructionTaskEntity_save_update_oauthSettingsAdded() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(instructionTaskDao.get(pk)).willReturn(new UserNodeInstructionTaskEntity(pk),
				oauthTask(pk, "secret-1"));
		given(instructionTaskDao.save(any(UserNodeInstructionTaskEntity.class))).willReturn(pk);

		// WHEN
		biz.saveControlInstructionTask(pk, taskInput());

		// THEN
		then(clientAccessTokenDao).shouldHaveNoInteractions();
	}

	@Test
	public void controlInstructionTaskEntity_save_expectedState_oauthSettingsChanged() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final UserNodeInstructionTaskEntity before = oauthTask(pk, "secret-1");
		final UserNodeInstructionTaskEntity after = oauthTask(pk, "secret-2");
		given(instructionTaskDao.get(pk)).willReturn(before, after);
		given(instructionTaskDao.updateTaskConfiguration(any(UserNodeInstructionTaskEntity.class),
				eq(Completed))).willReturn(true);

		// WHEN
		biz.saveControlInstructionTask(pk, taskInput(), Completed);

		// THEN
		thenSavedLoginsAreDeleted(before);
	}

	@Test
	public void controlInstructionTaskEntity_save_expectedState_notUpdated_oauth() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final UserNodeInstructionTaskEntity task = oauthTask(pk, "secret-1");
		given(instructionTaskDao.get(pk)).willReturn(task);
		given(instructionTaskDao.updateTaskConfiguration(any(UserNodeInstructionTaskEntity.class),
				eq(Completed))).willReturn(false);
		final var input = taskInput();
		input.setServiceProperties(oauthTask(pk, "secret-2").getServiceProps());

		// WHEN
		biz.saveControlInstructionTask(pk, input, Completed);

		// THEN
		then(clientAccessTokenDao).shouldHaveNoInteractions();
	}

	@Test
	public void controlInstructionTaskEntity_delete_oauth() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final UserNodeInstructionTaskEntity task = oauthTask(pk, "secret-1");
		given(instructionTaskDao.get(pk)).willReturn(task);

		// WHEN
		biz.deleteControlInstructionTask(pk);

		// THEN
		then(instructionTaskDao).should().delete(task);
		thenSavedLoginsAreDeleted(task);
	}

	@Test
	public void controlInstructionTaskEntity_delete_oauth_nodeIdPolicy_denied() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final UserNodeInstructionTaskEntity task = oauthTask(pk, "secret-1");
		task.setNodeId(randomLong());
		given(instructionTaskDao.get(pk)).willReturn(task);
		becomeAuthenticatedUserToken(pk.getUserId(), policyForNodes(task.getNodeId() + 1));

		// WHEN
		// @formatter:off
		and.thenExceptionOfType(AuthorizationException.class)
			.as("Task of other node refused")
			.isThrownBy(() -> biz.deleteControlInstructionTask(pk))
			;
		// @formatter:on

		// THEN
		then(clientAccessTokenDao).shouldHaveNoInteractions();
	}

	@Test
	public void controlInstructionTaskEntity_updateState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);

		// save and retrieve
		given(instructionTaskDao.updateTaskState(pk, Queued)).willReturn(true);
		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		UserNodeInstructionTaskEntity result = biz.updateControlInstructionTaskState(pk, Queued);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_updateState_expectedState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);

		// save and retrieve
		given(instructionTaskDao.updateTaskState(pk, Queued, Completed)).willReturn(true);
		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		UserNodeInstructionTaskEntity result = biz.updateControlInstructionTaskState(pk, Queued,
				Completed);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_delete() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);

		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		biz.deleteControlInstructionTask(pk);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().delete(instructionTaskCaptor.capture());

		and.then(instructionTaskCaptor.getValue())
			.as("DAO passed entity returned from get()")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_delete_nodeIdPolicy_allowed() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);
		final Long nodeId = randomLong();
		entity.setNodeId(nodeId);

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId));

		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		biz.deleteControlInstructionTask(pk);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().delete(instructionTaskCaptor.capture());

		and.then(instructionTaskCaptor.getValue())
			.as("DAO passed entity returned from get()")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void controlInstructionTaskEntity_delete_nodeIdPolicy_deined() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);
		final Long nodeId = randomLong();
		entity.setNodeId(nodeId);

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId + 1));

		given(instructionTaskDao.get(pk)).willReturn(entity);

		// WHEN
		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class, () -> {
			biz.deleteControlInstructionTask(pk);
		});

		// THEN
		// @formatter:off
		then(instructionTaskDao).shouldHaveNoMoreInteractions();

		and.then(ex)
			.as("Reason is deined")
			.returns(AuthorizationException.Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.as("Input node ID is exception ID")
			.returns(nodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void updateEnabled_forTask() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		given(instructionTaskDao.get(pk)).willReturn(new UserNodeInstructionTaskEntity(pk));

		// WHEN
		final boolean enabled = CommonTestUtils.randomBoolean();
		biz.updateControlInstructionTaskEnabled(pk, enabled);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().updateEnabledStatus(eq(userId), instructionTaskFilterCaptor.capture(), eq(enabled));
		and.then(instructionTaskFilterCaptor.getValue())
			.as("Task ID provided in DAO filter")
			.returns(entityId, from(UserNodeInstructionTaskFilter::getTaskId))
			;
		// @formatter:on
	}

	@Test
	public void updateEnabled_forUser() {
		// GIVEN
		final Long userId = randomLong();
		final UserLongCompositePK pk = UserLongCompositePK.unassignedEntityIdKey(userId);

		// WHEN
		final boolean enabled = CommonTestUtils.randomBoolean();
		biz.updateControlInstructionTaskEnabled(pk, enabled);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().updateEnabledStatus(eq(userId), instructionTaskFilterCaptor.capture(), eq(enabled));
		and.then(instructionTaskFilterCaptor.getValue())
			.as("No task ID provided in DAO filter")
			.returns(null, from(UserNodeInstructionTaskFilter::getTaskId))
			.asInstanceOf(type(BasicUserNodeInstructionTaskFilter.class))
			.as("Filter has no criteria")
			.returns(false, from(BasicUserNodeInstructionTaskFilter::hasAnyCriteria))
			;
		// @formatter:on
	}

	@Test
	public void updateEnabled_forUser_nodeIdPolicy_allowed() {
		// GIVEN
		final Long userId = randomLong();
		final UserLongCompositePK pk = UserLongCompositePK.unassignedEntityIdKey(userId);
		final Long nodeId = randomLong();

		final Long[] policyNodeIds = new Long[] { nodeId, randomLong() };
		becomeAuthenticatedUserToken(userId, policyForNodes(policyNodeIds));

		// WHEN
		final boolean enabled = CommonTestUtils.randomBoolean();
		biz.updateControlInstructionTaskEnabled(pk, enabled);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().updateEnabledStatus(eq(userId), instructionTaskFilterCaptor.capture(), eq(enabled));
		and.then(instructionTaskFilterCaptor.getValue())
			.as("No task ID provided in DAO filter")
			.returns(null, from(UserNodeInstructionTaskFilter::getTaskId))
			.as("Node IDs from policy provided in DAO filter")
			.returns(policyNodeIds, from(UserNodeInstructionTaskFilter::getNodeIds))
			;
		// @formatter:on
	}

	@Test
	public void updateEnabled_forUser_nodeIdPolicy_deined() {
		// GIVEN
		final Long userId = randomLong();
		final UserLongCompositePK pk = UserLongCompositePK.unassignedEntityIdKey(userId);
		final Long nodeId = randomLong();

		final Long[] policyNodeIds = new Long[] { nodeId + 1, nodeId - 1 };
		becomeAuthenticatedUserToken(userId, policyForNodes(policyNodeIds));

		// WHEN
		final boolean enabled = CommonTestUtils.randomBoolean();
		biz.updateControlInstructionTaskEnabled(pk, enabled);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().updateEnabledStatus(eq(userId), instructionTaskFilterCaptor.capture(), eq(enabled));
		and.then(instructionTaskFilterCaptor.getValue())
			.as("No task ID provided in DAO filter")
			.returns(null, from(UserNodeInstructionTaskFilter::getTaskId))
			.as("Node IDs from policy provided in DAO filter")
			.returns(policyNodeIds, from(UserNodeInstructionTaskFilter::getNodeIds))
			;
		// @formatter:on
	}

	@Test
	public void simulate() {
		// GIVEN
		final Long userId = randomLong();

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(randomLong());
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(BasicClaimableJobState.Claimed);

		// @formatter:off
		input.setServiceProperties(Map.of(
				"instruction", Map.of(
						"params", Map.of("foo", "bar")
						)
				));
		// @formatter:on

		final UserNodeInstructionTaskEntity task = input
				.toEntity(UserLongCompositePK.unassignedEntityIdKey(userId));
		final UserNodeInstructionTaskSimulationOutput serviceOutput = new UserNodeInstructionTaskSimulationOutput(
				task, new Instruction(), List.of(), List.of(), TEST_SCHEDULE);
		given(instructionService.simulateControlInstructionTask(any())).willReturn(serviceOutput);

		// WHEN
		UserNodeInstructionTaskSimulationOutput result = biz
				.simulateControlInstructionTaskForUser(userId, input);

		// THEN
		// @formatter:off
		then(instructionService).should().simulateControlInstructionTask(instructionTaskCaptor.capture());
		and.then(instructionTaskCaptor.getValue())
			.as("Task passed to service created from input")
			.usingRecursiveComparison()
			.ignoringFields("executeAt", "state")
			.isEqualTo(task)
			;
		
		and.then(result)
			.as("Result from service returned")
			.isSameAs(serviceOutput)
			;
		// @formatter:on
	}

	@Test
	public void simulate_nodeIdPolicy_allowed() {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId));

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(nodeId);
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(BasicClaimableJobState.Claimed);

		// @formatter:off
		input.setServiceProperties(Map.of(
				"instruction", Map.of(
						"params", Map.of("foo", "bar")
						)
				));
		// @formatter:on

		final UserNodeInstructionTaskEntity task = input
				.toEntity(UserLongCompositePK.unassignedEntityIdKey(userId));
		final UserNodeInstructionTaskSimulationOutput serviceOutput = new UserNodeInstructionTaskSimulationOutput(
				task, new Instruction(), List.of(), List.of(), TEST_SCHEDULE);
		given(instructionService.simulateControlInstructionTask(any())).willReturn(serviceOutput);

		// WHEN
		UserNodeInstructionTaskSimulationOutput result = biz
				.simulateControlInstructionTaskForUser(userId, input);

		// THEN
		// @formatter:off
		then(instructionService).should().simulateControlInstructionTask(instructionTaskCaptor.capture());
		and.then(instructionTaskCaptor.getValue())
			.as("Task passed to service created from input")
			.usingRecursiveComparison()
			.ignoringFields("executeAt", "state")
			.isEqualTo(task)
			;
		
		and.then(result)
			.as("Result from service returned")
			.isSameAs(serviceOutput)
			;
		// @formatter:on
	}

	@Test
	public void simulate_nodeIdPolicy_deined() {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		becomeAuthenticatedUserToken(userId, policyForNodes(nodeId + 1));

		UserNodeInstructionTaskEntityInput input = new UserNodeInstructionTaskEntityInput();
		input.setName(randomString());
		input.setNodeId(nodeId);
		input.setTopic(randomString());
		input.setSchedule(TEST_SCHEDULE);
		input.setState(BasicClaimableJobState.Claimed);

		// @formatter:off
		input.setServiceProperties(Map.of(
				"instruction", Map.of(
						"params", Map.of("foo", "bar")
						)
				));
		// @formatter:on

		// WHEN
		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class, () -> {
			biz.simulateControlInstructionTaskForUser(userId, input);
		});

		// THEN
		// @formatter:off
		then(instructionService).shouldHaveNoInteractions();
		then(instructionTaskDao).shouldHaveNoInteractions();

		and.then(ex)
			.as("Reason is deined")
			.returns(AuthorizationException.Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.as("Input node ID is exception ID")
			.returns(nodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void list_allForUser() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);

		given(instructionTaskDao.findFiltered(any()))
				.willReturn(new BasicFilterResults<>(List.of(entity)));

		// WHEN
		final FilterResults<UserNodeInstructionTaskEntity, UserLongCompositePK> result = biz
				.listControlInstructionTasksForUser(userId, null);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().findFiltered(instructionTaskFilterCaptor.capture());
		and.then(instructionTaskFilterCaptor.getValue())
			.as("User ID set in filter")
			.returns(new Long[] {userId}, from(UserNodeInstructionTaskFilter::getUserIds))
			;
		
		and.then(result)
			.as("DAO results returned")
			.containsExactly(entity)
			;
		// @formatter:on
	}

	@Test
	public void list_allForUser_withFilter() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);

		given(instructionTaskDao.findFiltered(any()))
				.willReturn(new BasicFilterResults<>(List.of(entity)));

		// WHEN
		final BasicUserNodeInstructionTaskFilter filter = new BasicUserNodeInstructionTaskFilter();
		filter.setTaskId(randomLong());
		final FilterResults<UserNodeInstructionTaskEntity, UserLongCompositePK> result = biz
				.listControlInstructionTasksForUser(userId, filter);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().findFiltered(instructionTaskFilterCaptor.capture());
		and.then(instructionTaskFilterCaptor.getValue())
			.as("Copy of given filter passed to DAO")
			.isNotSameAs(filter)
			.as("User ID set in filter")
			.returns(new Long[] {userId}, from(UserNodeInstructionTaskFilter::getUserIds))
			.as("Task ID copied")
			.returns(filter.getTaskIds(), from(UserNodeInstructionTaskFilter::getTaskIds))
			;
		
		and.then(result)
			.as("DAO results returned")
			.containsExactly(entity)
			;
		// @formatter:on
	}

	@Test
	public void list_allForUser_withFilter_nodeIdPolicy() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);
		final Long nodeId = randomLong();

		final Long[] policyNodeIds = new Long[] { nodeId, nodeId + 1 };
		becomeAuthenticatedUserToken(userId, policyForNodes(policyNodeIds));

		given(instructionTaskDao.findFiltered(any()))
				.willReturn(new BasicFilterResults<>(List.of(entity)));

		// WHEN
		final BasicUserNodeInstructionTaskFilter filter = new BasicUserNodeInstructionTaskFilter();
		filter.setTaskId(randomLong());
		final FilterResults<UserNodeInstructionTaskEntity, UserLongCompositePK> result = biz
				.listControlInstructionTasksForUser(userId, filter);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().findFiltered(instructionTaskFilterCaptor.capture());
		and.then(instructionTaskFilterCaptor.getValue())
			.as("Copy of given filter passed to DAO")
			.isNotSameAs(filter)
			.as("User ID set in filter")
			.returns(new Long[] {userId}, from(UserNodeInstructionTaskFilter::getUserIds))
			.as("Task ID copied")
			.returns(filter.getTaskIds(), from(UserNodeInstructionTaskFilter::getTaskIds))
			.as("Node IDs from policy added to criteria")
			.returns(policyNodeIds, from(UserNodeInstructionTaskFilter::getNodeIds))
			;
		
		and.then(result)
			.as("DAO results returned")
			.containsExactly(entity)
			;
		// @formatter:on
	}

	@Test
	public void list_allForUser_withFilter_nodeIdPolicy_withFilterNodeIds() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);
		final Long nodeId = randomLong();

		final Long[] policyNodeIds = new Long[] { nodeId, nodeId + 1, nodeId - 1 };
		becomeAuthenticatedUserToken(userId, policyForNodes(policyNodeIds));

		given(instructionTaskDao.findFiltered(any()))
				.willReturn(new BasicFilterResults<>(List.of(entity)));

		// WHEN
		final BasicUserNodeInstructionTaskFilter filter = new BasicUserNodeInstructionTaskFilter();
		filter.setTaskId(randomLong());
		filter.setNodeId(nodeId);
		final FilterResults<UserNodeInstructionTaskEntity, UserLongCompositePK> result = biz
				.listControlInstructionTasksForUser(userId, filter);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().findFiltered(instructionTaskFilterCaptor.capture());
		and.then(instructionTaskFilterCaptor.getValue())
			.as("Copy of given filter passed to DAO")
			.isNotSameAs(filter)
			.as("User ID set in filter")
			.returns(new Long[] {userId}, from(UserNodeInstructionTaskFilter::getUserIds))
			.as("Task ID copied")
			.returns(filter.getTaskIds(), from(UserNodeInstructionTaskFilter::getTaskIds))
			.as("Node IDs from filter allowed as subset of policy")
			.returns(new Long[] {nodeId}, from(UserNodeInstructionTaskFilter::getNodeIds))
			;
		
		and.then(result)
			.as("DAO results returned")
			.containsExactly(entity)
			;
		// @formatter:on
	}

	@Test
	public void list_allForUser_withFilter_nodeIdPolicy_withFilterNodeIds_restricted() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final UserNodeInstructionTaskEntity entity = new UserNodeInstructionTaskEntity(pk);
		final Long nodeId = randomLong();

		final Long[] policyNodeIds = new Long[] { nodeId, nodeId + 1, nodeId - 1 };
		becomeAuthenticatedUserToken(userId, policyForNodes(policyNodeIds));

		given(instructionTaskDao.findFiltered(any()))
				.willReturn(new BasicFilterResults<>(List.of(entity)));

		// WHEN
		final BasicUserNodeInstructionTaskFilter filter = new BasicUserNodeInstructionTaskFilter();
		filter.setTaskId(randomLong());
		filter.setNodeIds(new Long[] { nodeId, nodeId + 1, nodeId + 2 });
		final FilterResults<UserNodeInstructionTaskEntity, UserLongCompositePK> result = biz
				.listControlInstructionTasksForUser(userId, filter);

		// THEN
		// @formatter:off
		then(instructionTaskDao).should().findFiltered(instructionTaskFilterCaptor.capture());
		and.then(instructionTaskFilterCaptor.getValue())
			.as("Copy of given filter passed to DAO")
			.isNotSameAs(filter)
			.as("User ID set in filter")
			.returns(new Long[] {userId}, from(UserNodeInstructionTaskFilter::getUserIds))
			.as("Task ID copied")
			.returns(filter.getTaskIds(), from(UserNodeInstructionTaskFilter::getTaskIds))
			.as("Node IDs from filter allowed as intersection with policy")
			.returns(new Long[] {nodeId, nodeId + 1}, from(UserNodeInstructionTaskFilter::getNodeIds))
			;
		
		and.then(result)
			.as("DAO results returned")
			.containsExactly(entity)
			;
		// @formatter:on
	}

	@Test
	public void list_allForUser_withFilter_nodeIdPolicy_withFilterNodeIds_deined() {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		final Long[] policyNodeIds = new Long[] { nodeId, nodeId + 1, nodeId - 1 };
		becomeAuthenticatedUserToken(userId, policyForNodes(policyNodeIds));

		// WHEN
		final BasicUserNodeInstructionTaskFilter filter = new BasicUserNodeInstructionTaskFilter();
		filter.setTaskId(randomLong());
		filter.setNodeIds(new Long[] { nodeId + 2 });
		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class, () -> {
			biz.listControlInstructionTasksForUser(userId, filter);
		});

		// THEN
		// @formatter:off
		then(instructionTaskDao).shouldHaveNoInteractions();

		and.then(ex)
			.as("Reason is deined")
			.returns(AuthorizationException.Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.as("Input node ID is exception ID")
			.returns(filter.getNodeId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

}
