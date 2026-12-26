/* ==================================================================
 * UserNodeInstructionsControllerWebTests.java - 25/12/2026 11:52:36 am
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

package net.solarnetwork.central.reg.web.api.v1.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesRegex;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import com.jayway.jsonpath.JsonPath;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.web.api.v1.UserNodeInstructionsController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.test.security.WithMockSecurityUser;
import net.solarnetwork.central.user.config.SolarNetUserConfiguration;
import net.solarnetwork.central.user.dao.UserNodeInstructionTaskDao;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity;
import net.solarnetwork.util.DateUtils;

/**
 * Web API level integration tests for the
 * {@link UserNodeInstructionsController} class.
 *
 * @author matt
 * @version 1.1
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetUserConfiguration.USER_INSTRUCTIONS)
public class UserNodeInstructionsControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final Long TEST_USER_ID = 1L;
	private static final String TEST_EMAIL = "test1@localhost";

	private static final String TASKS_PATH = "/api/v1/sec/user/instr/tasks";

	private static final String SIMULATE_PATH = "/api/v1/sec/user/instr/simulate";

	private static final Instant EXECUTE_AT = Instant.parse("2099-01-02T03:04:05Z");

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserNodeInstructionTaskDao taskDao;

	private Long nodeId;

	@BeforeEach
	public void setup() {
		setupTestUser(TEST_USER_ID, TEST_EMAIL);
		nodeId = randomLong();
		setupTestLocation();
		setupTestNode(nodeId);
		setupTestUserNode(TEST_USER_ID, nodeId);
	}

	private String taskJson(String name) {
		return """
				{"name":"%s", "nodeId":%d, "topic":"Test", "schedule":"0 0 8 * * *", "state":"Queued",
				"executeAt":"2099-01-02 03:04:05Z",
				"serviceProperties":{"instruction":{"params":{"a":"one"}}}}
				""".formatted(name, nodeId);
	}

	private String taskJson(String name, String requiredStates) {
		return taskJson(name).replaceFirst("\\{", "{\"requiredStates\":" + requiredStates + ", ");
	}

	private UserNodeInstructionTaskEntity saveTask(BasicClaimableJobState state) {
		final var task = new UserNodeInstructionTaskEntity(
				UserLongCompositePK.unassignedEntityIdKey(TEST_USER_ID));
		task.setEnabled(true);
		task.setName("Test");
		task.setNodeId(nodeId);
		task.setTopic("Test");
		task.setSchedule("300");
		task.setState(state);
		task.setExecuteAt(EXECUTE_AT);
		return taskDao.get(taskDao.save(task));
	}

	/**
	 * Save a task that was stopped by an error the last time it was executed.
	 */
	private UserNodeInstructionTaskEntity saveFailedTask() {
		final UserNodeInstructionTaskEntity task = saveTask(BasicClaimableJobState.Queued);
		task.setState(BasicClaimableJobState.Completed);
		task.setLastExecuteAt(Instant.parse("2026-01-02T03:04:05Z"));
		task.setMessage("Oh no!");
		task.setResultProps(Map.of("because", "of a test"));
		taskDao.updateTask(task);
		return savedTask(task.getConfigId());
	}

	private UserNodeInstructionTaskEntity savedTask(Long taskId) {
		return taskDao.get(new UserLongCompositePK(TEST_USER_ID, taskId));
	}

	private void thenIsUnknownObject(MockHttpServletRequestBuilder request) throws Exception {
		// GIVEN
		final int count = taskCount();

		// WHEN
		// @formatter:off
		mvc.perform(request
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;

		// THEN
		then(taskCount())
			.as("No task created")
			.isEqualTo(count)
			;
		// @formatter:on
	}

	private int taskCount() {
		return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solaruser.user_node_instr_task",
				Integer.class);
	}

	@Test
	@WithMockSecurityUser
	public void createTask() throws Exception {
		// WHEN
		// @formatter:off
		final String location = mvc.perform(post(TASKS_PATH)
				.content(taskJson("Test task"))
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", matchesRegex(".*" + TASKS_PATH + "/\\d+")))
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.userId", is(TEST_USER_ID.intValue())))
			.andExpect(jsonPath("$.data.enabled", is(false)))
			.andExpect(jsonPath("$.data.name", is("Test task")))
			.andExpect(jsonPath("$.data.state", is("q")))
			.andReturn().getResponse().getHeader("Location")
			;

		// THEN
		then(savedTask(Long.valueOf(location.substring(location.lastIndexOf('/') + 1))))
			.as("Task saved, with the ID of the location")
			.isNotNull()
			.returns("Test task", from(UserNodeInstructionTaskEntity::getName))
			.returns(nodeId, from(UserNodeInstructionTaskEntity::getNodeId))
			.returns(EXECUTE_AT, from(UserNodeInstructionTaskEntity::getExecuteAt))
			.returns(Map.of("instruction", Map.of("params", Map.of("a", "one"))),
					from(UserNodeInstructionTaskEntity::getServiceProps))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void createTask_invalid() throws Exception {
		// GIVEN
		final int count = taskCount();

		// WHEN
		// @formatter:off
		mvc.perform(post(TASKS_PATH)
				.content("""
						{"nodeId":%d, "topic":"%s", "state":"Executing"}
						""".formatted(nodeId, "x".repeat(65)))
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(
					"The task name is required.",
					"The task name must not be empty.",
					"The task topic must be no more than 64 characters long.",
					"The task schedule is required.",
					"The task schedule must not be empty.",
					"Invalid job state, must be one of Queued or Completed.",
					"The task execution time is required.")))
			;

		// THEN
		then(taskCount())
			.as("No task created")
			.isEqualTo(count)
			;
		// @formatter:on
	}

	private void thenScheduleIsRefused(MockHttpServletRequestBuilder request, String schedule)
			throws Exception {
		// GIVEN
		final int count = taskCount();

		// WHEN
		// @formatter:off
		mvc.perform(request
				.content(taskJson("Updated task").replace("0 0 8 * * *", schedule))
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.errors[*].message", contains(
					"The task schedule must be a number of seconds greater than 0, or a cron expression"
					+ " that can occur, such as 0 0 8 * * *.")))
			;

		// THEN
		then(taskCount())
			.as("No task created")
			.isEqualTo(count)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "nope", "0", "* * * * *", "0 0 0 30 2 *" })
	@WithMockSecurityUser
	public void createTask_scheduleNotUsable(String schedule) throws Exception {
		thenScheduleIsRefused(post(TASKS_PATH), schedule);
	}

	@ParameterizedTest
	@ValueSource(strings = { "nope", "0" })
	@WithMockSecurityUser
	public void updateTask_scheduleNotUsable(String schedule) throws Exception {
		// GIVEN
		final UserNodeInstructionTaskEntity task = saveTask(BasicClaimableJobState.Queued);

		// WHEN
		thenScheduleIsRefused(put(TASKS_PATH + '/' + task.getConfigId()), schedule);

		// THEN
		// @formatter:off
		then(savedTask(task.getConfigId()))
			.as("Task not changed")
			.matches(t -> t.isSameAs(task), "same as before")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "nope", "0" })
	@WithMockSecurityUser
	public void simulateTask_scheduleNotUsable(String schedule) throws Exception {
		thenScheduleIsRefused(post(SIMULATE_PATH), schedule);
	}

	@Test
	@WithMockSecurityUser
	public void viewTask() throws Exception {
		// GIVEN
		saveTask(BasicClaimableJobState.Queued);
		final UserNodeInstructionTaskEntity task = saveTask(BasicClaimableJobState.Queued);

		// WHEN
		// @formatter:off
		mvc.perform(get(TASKS_PATH + '/' + task.getConfigId())
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().json("""
					{"success":true, "data":{"userId":%d, "configId":%d, "enabled":true, "name":"Test",
					"nodeId":%d, "topic":"Test", "schedule":"300", "state":"q",
					"executeAt":"2099-01-02 03:04:05Z"}}
					""".formatted(TEST_USER_ID, task.getConfigId(), nodeId), JsonCompareMode.STRICT))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void viewTask_unknown() throws Exception {
		thenIsUnknownObject(get(TASKS_PATH + '/' + randomLong()));
	}

	@Test
	@WithMockSecurityUser
	public void updateTask() throws Exception {
		// GIVEN
		final UserNodeInstructionTaskEntity task = saveTask(BasicClaimableJobState.Completed);

		// WHEN
		// @formatter:off
		mvc.perform(put(TASKS_PATH + '/' + task.getConfigId())
				.content(taskJson("Updated task"))
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.name", is("Updated task")))
			;

		// THEN
		then(savedTask(task.getConfigId()))
			.as("Task replaced, disabled as the enabled flag was not given")
			.returns(false, from(UserNodeInstructionTaskEntity::isEnabled))
			.returns("Updated task", from(UserNodeInstructionTaskEntity::getName))
			.returns("0 0 8 * * *", from(UserNodeInstructionTaskEntity::getSchedule))
			.returns(BasicClaimableJobState.Queued, from(UserNodeInstructionTaskEntity::getState))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateTask_unknown() throws Exception {
		thenIsUnknownObject(put(TASKS_PATH + '/' + randomLong()).content(taskJson("Test task")));
	}

	@ParameterizedTest
	@ValueSource(strings = { "[\"Completed\"]", "[\"q\", \"c\"]" })
	@WithMockSecurityUser
	public void updateTask_requiredStates(String requiredStates) throws Exception {
		// GIVEN
		final UserNodeInstructionTaskEntity task = saveFailedTask();
		final UserNodeInstructionTaskEntity other = saveFailedTask();

		// WHEN
		// @formatter:off
		mvc.perform(put(TASKS_PATH + '/' + task.getConfigId())
				.content(taskJson("Updated task", requiredStates))
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.name", is("Updated task")))
			.andExpect(jsonPath("$.data.state", is("q")))
			.andExpect(jsonPath("$.data.message", is("Oh no!")))
			;

		// THEN
		then(savedTask(task.getConfigId()))
			.as("Task properties replaced")
			.returns(false, from(UserNodeInstructionTaskEntity::isEnabled))
			.returns("Updated task", from(UserNodeInstructionTaskEntity::getName))
			.returns("0 0 8 * * *", from(UserNodeInstructionTaskEntity::getSchedule))
			.returns(BasicClaimableJobState.Queued, from(UserNodeInstructionTaskEntity::getState))
			.returns(Map.of("instruction", Map.of("params", Map.of("a", "one"))),
					from(UserNodeInstructionTaskEntity::getServiceProps))
			.as("Results of the last execution kept")
			.returns(task.getLastExecuteAt(), from(UserNodeInstructionTaskEntity::getLastExecuteAt))
			.returns(task.getMessage(), from(UserNodeInstructionTaskEntity::getMessage))
			.returns(task.getResultProps(), from(UserNodeInstructionTaskEntity::getResultProps))
			;
		then(savedTask(other.getConfigId()))
			.as("Other task in the same state unchanged")
			.matches(t -> t.isSameAs(other), "same as before")
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateTask_requiredStates_notInState() throws Exception {
		// GIVEN
		final UserNodeInstructionTaskEntity task = saveFailedTask();

		// WHEN
		// @formatter:off
		mvc.perform(put(TASKS_PATH + '/' + task.getConfigId())
				.content(taskJson("Updated task", "[\"Queued\"]"))
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.name", is("Test")))
			.andExpect(jsonPath("$.data.state", is("c")))
			;

		// THEN
		then(savedTask(task.getConfigId()))
			.as("Task unchanged")
			.matches(t -> t.isSameAs(task), "same as before")
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateTask_requiredStates_unknown() throws Exception {
		thenIsUnknownObject(
				put(TASKS_PATH + '/' + randomLong()).content(taskJson("Test task", "[\"Completed\"]")));
	}

	@Test
	@WithMockSecurityUser
	public void updateTaskState() throws Exception {
		// GIVEN
		final UserNodeInstructionTaskEntity task = saveTask(BasicClaimableJobState.Queued);

		// WHEN
		// @formatter:off
		mvc.perform(post(TASKS_PATH + '/' + task.getConfigId() + "/state")
				.content("{\"state\":\"Completed\"}")
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.configId", is(task.getConfigId().intValue())))
			.andExpect(jsonPath("$.data.state", is("c")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void updateTaskState_unknown() throws Exception {
		thenIsUnknownObject(
				post(TASKS_PATH + '/' + randomLong() + "/state").content("{\"state\":\"Completed\"}"));
	}

	@Test
	@WithMockSecurityUser
	public void enableTask() throws Exception {
		// GIVEN
		final UserNodeInstructionTaskEntity task = saveTask(BasicClaimableJobState.Queued);
		final UserNodeInstructionTaskEntity other = saveTask(BasicClaimableJobState.Queued);

		// WHEN
		// @formatter:off
		mvc.perform(post(TASKS_PATH + '/' + task.getConfigId() + "/enabled/false")
				.accept(MediaType.APPLICATION_JSON)
			)
			.andExpect(status().isOk())
			.andExpect(content().json("{\"success\":true}", JsonCompareMode.STRICT))
			;

		// THEN
		then(savedTask(task.getConfigId()).isEnabled())
			.as("Task disabled")
			.isFalse()
			;
		then(savedTask(other.getConfigId()).isEnabled())
			.as("Other task unchanged")
			.isTrue()
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void enableTask_unknown() throws Exception {
		thenIsUnknownObject(post(TASKS_PATH + '/' + randomLong() + "/enabled/true"));
	}

	@Test
	@WithMockSecurityUser
	public void deleteTask() throws Exception {
		// GIVEN
		final UserNodeInstructionTaskEntity task = saveTask(BasicClaimableJobState.Queued);
		final UserNodeInstructionTaskEntity other = saveTask(BasicClaimableJobState.Queued);

		// @formatter:off
		// a second delete has nothing to delete, and is still a success
		for ( int i = 0; i < 2; i++ ) {
			// WHEN
			mvc.perform(delete(TASKS_PATH + '/' + task.getConfigId())
					.accept(MediaType.APPLICATION_JSON)
				)
				.andExpect(status().isOk())
				.andExpect(content().json("{\"success\":true}", JsonCompareMode.STRICT))
				;

			// THEN
			then(savedTask(task.getConfigId()))
				.as("Task deleted")
				.isNull()
				;
			then(savedTask(other.getConfigId()))
				.as("Other task not deleted")
				.isNotNull()
				;
		}
		// @formatter:on
	}

	private ResultActions whenSimulated(Long nodeId, String serviceProperties) throws Exception {
		final int count = taskCount();

		// @formatter:off
		final ResultActions result = mvc.perform(post(SIMULATE_PATH)
				.content("""
						{"name":"Test", "nodeId":%d, "topic":"Test", "schedule":"0 0 8 * * *", "state":"Queued",
						"executeAt":"2099-01-02 03:04:05Z", "serviceProperties":%s}
						""".formatted(nodeId, serviceProperties))
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
			);

		then(taskCount())
			.as("No task created")
			.isEqualTo(count)
			;
		then(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solarnet.sn_node_instruction WHERE node_id = ?",
				Integer.class, nodeId))
			.as("No instruction queued")
			.isZero()
			;
		// @formatter:on
		return result;
	}

	@Test
	@WithMockSecurityUser
	public void simulateTask() throws Exception {
		// WHEN
		// @formatter:off
		whenSimulated(nodeId, """
				{"instruction":{"params":{"a":"one"}}, "expressions":[{"key":"b", "value":"1 + 1"}]}
				""")
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.message").doesNotExist())
			.andExpect(jsonPath("$.data.task.state", is("q")))
			.andExpect(jsonPath("$.data.task.message").doesNotExist())
			.andExpect(jsonPath("$.data.instruction.topic", is("Test")))
			.andExpect(jsonPath("$.data.instruction.parameters[*].value", containsInAnyOrder("one", "2")))
			.andExpect(jsonPath("$.data.events", hasSize(1)))
			.andExpect(jsonPath("$.data.expressionResults", hasSize(1)))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void simulateTask_expirationDateInNodeZone() throws Exception {
		// GIVEN
		// a node in a time zone that is ahead of just about any system time zone
		final Long otherLocId = randomLong();
		setupTestLocation(otherLocId, "Pacific/Kiritimati");
		final Long otherNodeId = randomLong();
		setupTestNode(otherNodeId, otherLocId);
		setupTestUserNode(TEST_USER_ID, otherNodeId);

		final Instant start = Instant.now().truncatedTo(ChronoUnit.SECONDS);

		// WHEN
		// @formatter:off
		final String result = whenSimulated(otherNodeId, """
				{"instruction":{}, "expressions":[{"key":"expirationDate", "value":"now().plusHours(1)"}]}
				""")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andReturn().getResponse().getContentAsString()
			;

		// THEN
		final String expirationDate = JsonPath.read(result, "$.data.instruction.expirationDate");
		then(DateUtils.ISO_DATE_TIME_ALT_UTC.parse(expirationDate, Instant::from))
			.as("Instruction expires in one hour")
			.isBetween(start.plus(1, ChronoUnit.HOURS), Instant.now().plus(1, ChronoUnit.HOURS))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void simulateTask_expressionFails() throws Exception {
		// WHEN
		// @formatter:off
		whenSimulated(nodeId, """
				{"instruction":{"params":{"a":"one"}}, "expressions":[
					{"key":"b", "value":"1 + 1"}, {"key":"c", "value":"noSuchProperty"}]}
				""")
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.message", containsString("noSuchProperty")))
			.andExpect(jsonPath("$.data.task.state", is("c")))
			.andExpect(jsonPath("$.data.task.message", is("Error executing task.")))
			.andExpect(jsonPath("$.data.task.resultProperties.message", containsString("noSuchProperty")))
			.andExpect(jsonPath("$.data.task.resultProperties.source", is("noSuchProperty")))
			.andExpect(jsonPath("$.data.instruction").doesNotExist())
			.andExpect(jsonPath("$.data.events", hasSize(1)))
			.andExpect(jsonPath("$.data.events[0].message", is("Error executing task.")))
			.andExpect(jsonPath("$.data.expressionResults[*].expression", containsInAnyOrder("1 + 1")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void simulateTask_noInstruction() throws Exception {
		// WHEN
		// @formatter:off
		whenSimulated(nodeId, "{}")
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message", is("Missing instruction template.")))
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void simulateTask_nodeOfOtherUser() throws Exception {
		// GIVEN
		final Long otherNodeId = randomLong();
		setupTestUser(TEST_USER_ID + 1, "test2@localhost");
		setupTestNode(otherNodeId);
		setupTestUserNode(TEST_USER_ID + 1, otherNodeId);

		// WHEN
		// @formatter:off
		whenSimulated(otherNodeId, "{\"instruction\":{\"params\":{\"a\":\"one\"}}}")
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message", is("ACCESS_DENIED [%d]".formatted(otherNodeId))))
			.andExpect(jsonPath("$.data.instruction").doesNotExist())
			;
		// @formatter:on
	}

	@Test
	@WithMockSecurityUser
	public void simulateTask_unknownHost() throws Exception {
		// GIVEN
		// a label of a DNS name is limited to 63 characters, so this fails without a DNS query
		final String host = "x".repeat(64) + ".invalid";

		// WHEN
		// @formatter:off
		whenSimulated(nodeId, """
				{"instruction":{}, "expressions":[{"key":"a", "value":"httpGet('http://%s/').data"}]}
				""".formatted(host))
			// THEN
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.message", is(
					"HTTP request failed because of a communication error: Unknown host [%s]".formatted(host))))
			.andExpect(jsonPath("$.data.task.state", is("q")))
			;
		// @formatter:on
	}

}
