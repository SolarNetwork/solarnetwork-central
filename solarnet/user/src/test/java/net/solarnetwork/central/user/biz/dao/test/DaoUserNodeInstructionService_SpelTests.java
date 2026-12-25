/* ==================================================================
 * DaoUserNodeInstructionService_SpelTests.java - 28/11/2025 9:59:21 am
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
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.codec.jackson.JsonUtils.getStringMap;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Claimed;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Executing;
import static net.solarnetwork.central.domain.BasicSolarNodeOwnership.ownershipFor;
import static net.solarnetwork.central.test.CommonTestUtils.randomInt;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.user.biz.dao.DaoUserNodeInstructionService.ERROR_MIMSSING_TASK_SCHEDULE;
import static net.solarnetwork.central.user.biz.dao.DaoUserNodeInstructionService.ERROR_MISSING_INSTRUCTION;
import static net.solarnetwork.central.user.biz.dao.DaoUserNodeInstructionService.EXCEPTION_TASK_MESSAGE;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;
import org.threeten.extra.MutableClock;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.common.http.BasicHttpOperations;
import net.solarnetwork.central.common.http.HttpOperations;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.CommonUserEvents;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.domain.UserEvent;
import net.solarnetwork.central.instructor.biz.InstructorBiz;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.central.test.ResultCaptor;
import net.solarnetwork.central.user.biz.dao.DaoUserNodeInstructionService;
import net.solarnetwork.central.user.dao.UserNodeInstructionTaskDao;
import net.solarnetwork.central.user.domain.InstructionExpressionEvaluationResult;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskSimulationOutput;
import net.solarnetwork.central.user.domain.UsersUserEvents;
import net.solarnetwork.central.user.support.BasicInstructionsExpressionService;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.InstructionStatus.InstructionState;
import net.solarnetwork.service.RemoteServiceException;

/**
 * Test cases for the {@link DaoUserNodeInstructionService} class using the Spel
 * expression implementation.
 * 
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserNodeInstructionService_SpelTests implements CommonUserEvents, UsersUserEvents {

	private static final Long TEST_USER_ID = randomLong();

	@Mock
	private ExecutorService executor;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private InstructorBiz instructorBiz;

	@Mock
	private BasicInstructionsExpressionService expressionService;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private UserNodeInstructionTaskDao taskDao;

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private DatumStreamMetadataDao datumStreamMetadataDao;

	@Mock
	private HttpOperations httpOperations;

	@Captor
	private ArgumentCaptor<Instruction> instructionCaptor;

	@Captor
	private ArgumentCaptor<UserNodeInstructionTaskEntity> taskCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> logEventCaptor;

	private MutableClock clock;

	private DaoUserNodeInstructionService service;

	@BeforeEach
	public void setup() {
		clock = MutableClock.of(now().truncatedTo(ChronoUnit.HOURS), UTC);

		expressionService = new BasicInstructionsExpressionService();

		service = new DaoUserNodeInstructionService(clock, executor, JsonUtils.JSON_OBJECT_MAPPER,
				userEventAppenderBiz, instructorBiz, expressionService, nodeOwnershipDao, taskDao,
				datumDao, datumStreamMetadataDao);
	}

	private CompletableFuture<UserNodeInstructionTaskEntity> givenTaskExecution() {
		// submit task
		var future = new CompletableFuture<UserNodeInstructionTaskEntity>();
		given(executor.submit(argThat((Callable<UserNodeInstructionTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);
		return future;
	}

	private NodeInstruction answerQueuedInstruction(InvocationOnMock invocation) throws Throwable {
		Long nodeId = invocation.getArgument(0, Long.class);
		Instruction input = invocation.getArgument(1, Instruction.class);
		var queuedInstruction = new NodeInstruction();
		queuedInstruction.setId(randomLong());
		queuedInstruction.setNodeId(nodeId);
		queuedInstruction.setInstruction(new Instruction(input));
		queuedInstruction.getInstruction().setState(InstructionState.Queued);
		queuedInstruction.getInstruction().setStatusDate(clock.instant().plusSeconds(1));
		return queuedInstruction;
	}

	@Test
	public void executeTask_expression_setParameters() throws Exception {
		// GIVEN
		final Duration taskSchedule = Duration.ofHours(1);
		final Instant startingExecDate = clock.instant().minusSeconds(1);
		final String topic = randomString();

		final UserNodeInstructionTaskEntity task = new UserNodeInstructionTaskEntity(TEST_USER_ID,
				randomLong());
		task.setTopic(topic);
		task.setState(Claimed);
		task.setExecuteAt(startingExecDate);
		task.setSchedule(String.valueOf(taskSchedule.toSeconds()));
		task.setNodeId(randomLong());

		final String controlId = randomString();
		final String controlVal = String.valueOf(randomInt());
		final Map<String, Object> params = Map.of(controlId, controlVal);

		// @formatter:off
		task.setServiceProps(Map.of(
				"instruction", Map.of(
						"topic", topic,
						"params", params
						),
				"expressions", List.of(
						Map.of(
								"key", "foo",
								"value", "instruction.topic + '_' + parameters['%s'] + '_changed'".formatted(controlId)
								),
						Map.of(
								"key", "bar",
								"value", "'foo: ' + #foo"
								)
						)
				));
		// @formatter:on

		// execute task
		givenTaskExecution();

		// verify node ownership
		final SolarNodeOwnership owner = ownershipFor(task.getNodeId(), TEST_USER_ID);
		given(nodeOwnershipDao.ownershipForNodeId(task.getNodeId())).willReturn(owner);

		// change task state to Executing
		given(taskDao.updateTaskState(task.getId(), Executing, Claimed)).willReturn(true);

		// enqueue instruction
		final ResultCaptor<NodeInstruction> instructionResultCaptor = new ResultCaptor<>(
				this::answerQueuedInstruction);
		given(instructorBiz.queueInstruction(eq(task.getNodeId()), any()))
				.willAnswer(instructionResultCaptor);

		// save updated task with next execution date
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		Future<UserNodeInstructionTaskEntity> result = service.executeTask(task);
		result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(instructorBiz).should().queueInstruction(eq(task.getNodeId()), instructionCaptor.capture());
		and.then(instructionCaptor.getValue())
			.as("Instruction to queue topic from task topic")
			.returns(topic, from(Instruction::getTopic))
			.as("Instruction to queue has no status")
			.returns(InstructionState.Unknown, from(Instruction::getState))
			.extracting(Instruction::getParams, map(String.class, Object.class))
			.as("Params from task copied to queued instruction")
			.containsAllEntriesOf(params)
			.as("Expression results copied to queued instruction; expressions refer to parameters as variables")
			.containsAllEntriesOf(Map.of(
					"foo", "%s_%s_changed".formatted(topic, controlVal), 
					"bar", "foo: %s_%s_changed".formatted(topic, controlVal)))
			;
		// @formatter:on
	}

	@Test
	public void simulate() {
		// GIVEN
		final Duration taskSchedule = Duration.ofHours(1);
		final Instant startingExecDate = clock.instant().minusSeconds(1);
		final String topic = randomString();

		final UserNodeInstructionTaskEntity task = new UserNodeInstructionTaskEntity(TEST_USER_ID,
				randomLong());
		task.setTopic(topic);
		task.setState(Claimed);
		task.setExecuteAt(startingExecDate);
		task.setSchedule(String.valueOf(taskSchedule.toSeconds()));
		task.setNodeId(randomLong());

		final String controlId = randomString();
		final String controlVal = String.valueOf(randomInt());
		final Map<String, Object> params = Map.of(controlId, controlVal);

		// @formatter:off
		task.setServiceProps(Map.of(
				"instruction", Map.of(
						"topic", topic,
						"params", params
						),
				"expressions", List.of(
						Map.of(
								"key", "foo",
								"value", "instruction.topic + '_' + parameters['%s'] + '_changed'".formatted(controlId)
								),
						Map.of(
								"key", "bar",
								"value", "'foo: ' + #foo"
								)
						)
				));
		// @formatter:on

		// verify node ownership
		final SolarNodeOwnership owner = ownershipFor(task.getNodeId(), TEST_USER_ID);
		given(nodeOwnershipDao.ownershipForNodeId(task.getNodeId())).willReturn(owner);

		// WHEN
		UserNodeInstructionTaskSimulationOutput result = service.simulateControlInstructionTask(task);

		// THEN
		// @formatter:off
		then(instructorBiz).shouldHaveNoInteractions();
		then(taskDao).shouldHaveNoInteractions();

		and.then(result)
			.as("Result generated")
			.isNotNull()
			.as("No message generated")
			.returns(null, from(UserNodeInstructionTaskSimulationOutput::getMessage))
			;
		
		and.then(result.getTask())
			.as("Provided task returned")
			.isEqualTo(task)
			.as("State ends as Queued")
			.returns(BasicClaimableJobState.Queued, from(UserNodeInstructionTaskEntity::getState))
			.as("Last execute at populated from clock time")
			.returns(clock.instant(), from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.as("Execute date set to next execution date based on schedule")
			.returns(clock.instant().plus(taskSchedule), from(UserNodeInstructionTaskEntity::getExecuteAt))
			;
		
		and.then(result.getInstruction())
			.as("Generated instruction returned")
			.isNotNull()
			.as("Instruction to queue topic from task topic")
			.returns(topic, from(Instruction::getTopic))
			.as("Instruction is (simulated) Queued")
			.returns(InstructionState.Queued, from(Instruction::getState))
			.extracting(Instruction::getParams, map(String.class, Object.class))
			.as("Params from task copied to queued instruction")
			.containsAllEntriesOf(params)
			.as("Expression results copied to queued instruction; expressions refer to parameters as variables")
			.containsAllEntriesOf(Map.of(
					"foo", "%s_%s_changed".formatted(topic, controlVal), 
					"bar", "foo: %s_%s_changed".formatted(topic, controlVal)))
			;
		
		and.then(result.getEvents())
			.as("Events provided")
			.isNotNull()
			.as("1 event generated for task reset")
			.hasSize(1)
			;
		// @formatter:on
	}

	/**
	 * Get a task to simulate, on an hourly schedule.
	 *
	 * @param serviceProps
	 *        the service properties
	 * @return the task
	 */
	private UserNodeInstructionTaskEntity taskToSimulate(Map<String, Object> serviceProps) {
		final var task = new UserNodeInstructionTaskEntity(TEST_USER_ID, randomLong());
		task.setTopic(randomString());
		task.setState(Claimed);
		task.setExecuteAt(clock.instant());
		task.setSchedule("3600");
		task.setNodeId(randomLong());
		task.setServiceProps(serviceProps);
		return task;
	}

	private static Map<String, Object> expression(String key, String value) {
		return Map.of("key", key, "value", value);
	}

	/**
	 * Verify the output of a simulation that failed.
	 *
	 * @param result
	 *        the simulation output
	 * @param task
	 *        the task that was simulated
	 * @param message
	 *        the expected reason
	 * @param source
	 *        the expected source of the error, or {@code null} if there is none
	 * @param state
	 *        the expected state of the task
	 */
	private void thenSimulationFailed(UserNodeInstructionTaskSimulationOutput result,
			UserNodeInstructionTaskEntity task, String message, Object source,
			BasicClaimableJobState state) {
		final Map<String, Object> resultProps = (source != null
				? Map.of(MESSAGE_DATA_KEY, message, SOURCE_DATA_KEY, source)
				: Map.of(MESSAGE_DATA_KEY, message));
		// @formatter:off
		then(instructorBiz).shouldHaveNoInteractions();
		then(taskDao).shouldHaveNoInteractions();
		then(userEventAppenderBiz).shouldHaveNoInteractions();

		and.then(result)
			.as("Reason given")
			.returns(message, from(UserNodeInstructionTaskSimulationOutput::getMessage))
			.as("No instruction generated")
			.returns(null, from(UserNodeInstructionTaskSimulationOutput::getInstruction))
			;

		and.then(result.getTask())
			.as("Provided task returned")
			.isEqualTo(task)
			.as("State is as after a real failure")
			.returns(state, from(UserNodeInstructionTaskEntity::getState))
			.as("Message is as after a real failure")
			.returns(EXCEPTION_TASK_MESSAGE, from(UserNodeInstructionTaskEntity::getMessage))
			.as("Last execute at populated from clock time")
			.returns(clock.instant(), from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.extracting(UserNodeInstructionTaskEntity::getResultProperties, map(String.class, Object.class))
			.as("Result properties are as after a real failure")
			.containsExactlyInAnyOrderEntriesOf(resultProps)
			;

		and.then(result.getEvents())
			.as("1 event generated for the error")
			.hasSize(1)
			.element(0)
			.as("Event has error tags")
			.returns(INSTRUCTION_ERROR_TAGS.toArray(String[]::new), from(UserEvent::getTags))
			.extracting(e -> getStringMap(e.getData()), map(String.class, Object.class))
			.as("Event has the reason")
			.containsAllEntriesOf(resultProps)
			;
		// @formatter:on
	}

	@Test
	public void simulate_expressionFails() {
		// GIVEN
		final String badExpression = "noSuchProperty.foo";
		// @formatter:off
		final UserNodeInstructionTaskEntity task = taskToSimulate(Map.of(
				"instruction", Map.of("params", Map.of("a", "b")),
				"expressions", List.of(
						expression("foo", "'bar'"),
						expression("bad", badExpression),
						expression("never", "'evaluated'")
						)
				));
		// @formatter:on

		given(nodeOwnershipDao.ownershipForNodeId(task.getNodeId()))
				.willReturn(ownershipFor(task.getNodeId(), TEST_USER_ID));

		// WHEN
		final UserNodeInstructionTaskSimulationOutput result = service
				.simulateControlInstructionTask(task);

		// THEN
		// @formatter:off
		and.then(result.getMessage())
			.as("Reason names the property that does not exist, without the name of an exception class")
			.contains("noSuchProperty")
			.doesNotContain("Exception")
			;
		thenSimulationFailed(result, task, result.getMessage(), badExpression,
				BasicClaimableJobState.Completed);

		and.then(result)
			.extracting(UserNodeInstructionTaskSimulationOutput::getExpressionResults,
					list(InstructionExpressionEvaluationResult.class))
			.as("Has the results up to the expression that failed")
			.hasSize(1)
			.element(0)
			.returns("'bar'", from(InstructionExpressionEvaluationResult::expression))
			.returns(Map.of("a", "b", "foo", "bar"), from(InstructionExpressionEvaluationResult::parameters))
			;
		// @formatter:on
	}

	@Test
	public void simulate_noInstruction() {
		// GIVEN
		final UserNodeInstructionTaskEntity task = taskToSimulate(null);

		// WHEN
		final UserNodeInstructionTaskSimulationOutput result = service
				.simulateControlInstructionTask(task);

		// THEN
		thenSimulationFailed(result, task, ERROR_MISSING_INSTRUCTION, null,
				BasicClaimableJobState.Completed);
	}

	@Test
	public void simulate_unusableSchedule() {
		// GIVEN
		final UserNodeInstructionTaskEntity task = taskToSimulate(Map.of("instruction", Map.of()));
		task.setSchedule("not a schedule");

		// WHEN
		final UserNodeInstructionTaskSimulationOutput result = service
				.simulateControlInstructionTask(task);

		// THEN
		thenSimulationFailed(result, task, ERROR_MIMSSING_TASK_SCHEDULE, task.getSchedule(),
				BasicClaimableJobState.Completed);
	}

	@Test
	public void simulate_nodeIdNotAllowed() {
		// GIVEN
		final UserNodeInstructionTaskEntity task = taskToSimulate(Map.of("instruction", Map.of()));

		given(nodeOwnershipDao.ownershipForNodeId(task.getNodeId()))
				.willReturn(ownershipFor(task.getNodeId(), randomLong()));

		// WHEN
		final UserNodeInstructionTaskSimulationOutput result = service
				.simulateControlInstructionTask(task);

		// THEN
		thenSimulationFailed(result, task, "ACCESS_DENIED [%d]".formatted(task.getNodeId()),
				task.getNodeId(), BasicClaimableJobState.Completed);
	}

	private UserNodeInstructionTaskEntity givenHttpTaskThatFails(String expression,
			RuntimeException exception) {
		final UserNodeInstructionTaskEntity task = taskToSimulate(
				Map.of("instruction", Map.of(), "expressions", List.of(expression("foo", expression))));
		given(nodeOwnershipDao.ownershipForNodeId(task.getNodeId()))
				.willReturn(ownershipFor(task.getNodeId(), TEST_USER_ID));
		service.setHttpOperations(httpOperations);
		given(httpOperations.httpGet(any(), any(), any(), any(), any(), any())).willThrow(exception);
		return task;
	}

	@Test
	public void simulate_httpRequestFails() {
		// GIVEN
		final String expression = "httpGet('http://example.com/').data['foo']";
		final var exception = new RemoteServiceException("The request failed.",
				new IOException("Connection refused"));
		final UserNodeInstructionTaskEntity task = givenHttpTaskThatFails(expression, exception);

		// WHEN
		final UserNodeInstructionTaskSimulationOutput result = service
				.simulateControlInstructionTask(task);

		// THEN
		// queued, as it would be tried again
		thenSimulationFailed(result, task, exception.getMessage(), expression,
				BasicClaimableJobState.Queued);
	}

	@Test
	public void simulate_exceptionWithoutMessage() {
		// GIVEN
		final String expression = "httpGet('http://example.com/')";
		final UserNodeInstructionTaskEntity task = givenHttpTaskThatFails(expression,
				new IllegalStateException());

		// WHEN
		final UserNodeInstructionTaskSimulationOutput result = service
				.simulateControlInstructionTask(task);

		// THEN
		thenSimulationFailed(result, task, IllegalStateException.class.getName(), expression,
				BasicClaimableJobState.Completed);
	}

	@Test
	public void executeTask_unknownHost() throws Exception {
		// GIVEN
		// a label of a DNS name is limited to 63 characters, so this fails without a DNS query
		final String host = "x".repeat(64) + ".invalid";
		final String expression = "httpGet('http://%s/').data['foo']".formatted(host);
		final UserNodeInstructionTaskEntity task = taskToSimulate(
				Map.of("instruction", Map.of(), "expressions", List.of(expression("foo", expression))));
		task.setExecuteAt(clock.instant().minusSeconds(1));

		service.setHttpOperations(new BasicHttpOperations(LoggerFactory.getLogger(getClass()),
				userEventAppenderBiz, RestClient.create(), INSTRUCTION_ERROR_TAGS));

		givenTaskExecution();
		given(nodeOwnershipDao.ownershipForNodeId(task.getNodeId()))
				.willReturn(ownershipFor(task.getNodeId(), TEST_USER_ID));
		given(taskDao.updateTask(any(), eq(Claimed))).willReturn(true);

		// WHEN
		service.executeTask(task);

		// THEN
		then(instructorBiz).shouldHaveNoInteractions();
		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Claimed));
		// @formatter:off
		and.then(taskCaptor.getValue())
			.as("Task queued to be tried again, as the host might be resolved next time")
			.returns(BasicClaimableJobState.Queued, from(UserNodeInstructionTaskEntity::getState))
			.as("Task tried again in a minute")
			.returns(clock.instant().plus(1, ChronoUnit.MINUTES), from(UserNodeInstructionTaskEntity::getExecuteAt))
			.as("Error message saved")
			.returns(EXCEPTION_TASK_MESSAGE, from(UserNodeInstructionTaskEntity::getMessage))
			.extracting(UserNodeInstructionTaskEntity::getResultProperties, map(String.class, Object.class))
			.as("Reason and source saved")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					MESSAGE_DATA_KEY, "HTTP request failed because of a communication error: Unknown host [%s]".formatted(host),
					SOURCE_DATA_KEY, expression))
			;
		// @formatter:on
	}

}
