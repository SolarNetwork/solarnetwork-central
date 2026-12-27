/* ==================================================================
 * NodeInstructionControllerTests.java - 26/12/2026 7:30:00 am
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

import static java.time.Instant.now;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.domain.InstructionStatus.MESSAGE_RESULT_PARAM;
import static org.assertj.core.api.BDDAssertions.atIndex;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockAsyncContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.StringUtils;
import org.springframework.validation.Validator;
import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import net.solarnetwork.central.instructor.biz.InstructorBiz;
import net.solarnetwork.central.instructor.dao.NodeInstructionDao;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.central.reg.web.api.v1.NodeInstructionController;
import net.solarnetwork.codec.PropertySerializerRegistrar;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.InstructionStatus.InstructionState;
import net.solarnetwork.domain.Result;

/**
 * Test cases for the {@link NodeInstructionController} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class NodeInstructionControllerTests {

	private static final String TEST_TOPIC = "Test";

	private static final Map<String, Object> TIMEOUT_RESULT_PARAMETERS = Map.of(MESSAGE_RESULT_PARAM,
			"Timeout waiting for instruction result.");

	/** The longest time to give a result that should be available already. */
	private static final long RESULT_TIMEOUT_MS = 2_000L;

	/** A wait that is longer than that, but does not go on for long. */
	private static final long REQUEST_MAX_WAIT_MS = 5_000L;

	@Mock
	private InstructorBiz instructorBiz;

	@Mock
	private NodeInstructionDao nodeInstructionDao;

	@Mock
	private Validator validator;

	private NodeInstructionController controller;
	private MockMvc mvc;

	@BeforeEach
	public void setup() {
		controller = new NodeInstructionController(new SimpleAsyncTaskExecutor(), instructorBiz,
				nodeInstructionDao, JsonUtils.JSON_OBJECT_MAPPER, CborUtils.CBOR_OBJECT_MAPPER,
				new PropertySerializerRegistrar(), validator);
		controller.setExecutionResultDelay(Duration.ofMillis(10));
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
	}

	private static NodeInstruction instruction(Long id, Long nodeId, InstructionState state,
			Map<String, Object> resultParameters) {
		final var result = new NodeInstruction(TEST_TOPIC, now(), nodeId);
		result.setId(id);
		result.getInstruction().setState(state);
		result.getInstruction().setResultParameters(resultParameters);
		return result;
	}

	private NodeInstruction givenQueued(Long nodeId) {
		final NodeInstruction result = instruction(randomLong(), nodeId, InstructionState.Queued, null);
		given(instructorBiz.queueInstruction(eq(nodeId), any())).willReturn(result);
		return result;
	}

	private List<NodeInstruction> givenQueued(Set<Long> nodeIds) {
		final List<NodeInstruction> result = nodeIds.stream()
				.map(nodeId -> instruction(randomLong(), nodeId, InstructionState.Queued, null))
				.toList();
		given(instructorBiz.queueInstructions(eq(nodeIds), any())).willReturn(result);
		return result;
	}

	private MvcResult performExec(String nodeIdParam, String nodeIds, long maxWaitMs) throws Exception {
		// @formatter:off
		return mvc.perform(post("/api/v1/sec/instr/exec")
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.param("topic", TEST_TOPIC)
				.param(nodeIdParam, nodeIds)
				.param("resultMaxWait", String.valueOf(maxWaitMs))
			)
			.andExpect(request().asyncStarted())
			.andReturn()
			;
		// @formatter:on
	}

	private MvcResult performExec(Long nodeId, long maxWaitMs) throws Exception {
		return performExec("nodeId", nodeId.toString(), maxWaitMs);
	}

	private MvcResult performExec(Set<Long> nodeIds, long maxWaitMs) throws Exception {
		return performExec("nodeIds", StringUtils.collectionToCommaDelimitedString(nodeIds), maxWaitMs);
	}

	/**
	 * Time out a request, like a web server does after the timeout of its
	 * deferred result.
	 */
	private static void timeoutRequest(MvcResult mvcResult) throws Exception {
		final var ctx = (MockAsyncContext) mvcResult.getRequest().getAsyncContext();
		for ( AsyncListener listener : List.copyOf(ctx.getListeners()) ) {
			listener.onTimeout(new AsyncEvent(ctx));
		}
	}

	/**
	 * Get the data of a response that should be available already.
	 */
	private static Object responseData(MvcResult mvcResult) {
		final Object response = mvcResult.getAsyncResult(RESULT_TIMEOUT_MS);
		// @formatter:off
		then(response)
			.as("Response has envelope")
			.isInstanceOf(Result.class)
			;
		final Result<?> result = (Result<?>) response;
		then(result.getSuccess())
			.as("Response is success")
			.isTrue()
			;
		// @formatter:on
		return result.getData();
	}

	private static void thenIsTimeout(Object result, NodeInstruction queued) {
		// @formatter:off
		then(result)
			.as("Instruction provided")
			.asInstanceOf(type(NodeInstruction.class))
			.as("Instruction as queued")
			.returns(queued.getId(), from(NodeInstruction::getId))
			.returns(queued.getNodeId(), from(NodeInstruction::getNodeId))
			.extracting(NodeInstruction::getInstruction)
			.returns(InstructionState.Queued, from(Instruction::getState))
			.as("Result parameters have timeout message")
			.returns(TIMEOUT_RESULT_PARAMETERS, from(Instruction::getResultParameters))
			;
		// @formatter:on
	}

	@Test
	public void exec_completed() throws Exception {
		// GIVEN
		final NodeInstruction queued = givenQueued(randomLong());
		final NodeInstruction completed = instruction(queued.getId(), queued.getNodeId(),
				InstructionState.Completed, Map.of("a", 1));
		given(nodeInstructionDao.get(queued.getId())).willReturn(completed);

		// WHEN
		final MvcResult response = performExec(queued.getNodeId(), 60_000L);

		// THEN
		then(responseData(response)).as("Completed instruction returned").isSameAs(completed);
	}

	@Test
	public void exec_nodeIds_finishAtDifferentTimes() throws Exception {
		// GIVEN
		final Set<Long> nodeIds = Set.of(randomLong(), randomLong(), randomLong());
		final List<NodeInstruction> queued = givenQueued(nodeIds);
		final List<NodeInstruction> finished = List.of(
				instruction(queued.get(0).getId(), queued.get(0).getNodeId(), InstructionState.Completed,
						Map.of("a", 1)),
				instruction(queued.get(1).getId(), queued.get(1).getNodeId(), InstructionState.Declined,
						Map.of("b", 2)),
				instruction(queued.get(2).getId(), queued.get(2).getNodeId(), InstructionState.Completed,
						Map.of("c", 3)));

		// each instruction finishes some checks after the one before it
		given(nodeInstructionDao.get(queued.get(0).getId())).willReturn(finished.get(0));
		given(nodeInstructionDao.get(queued.get(1).getId())).willReturn(queued.get(1), queued.get(1),
				finished.get(1));
		given(nodeInstructionDao.get(queued.get(2).getId())).willReturn(queued.get(2), queued.get(2),
				queued.get(2), queued.get(2), finished.get(2));

		// WHEN
		final MvcResult response = performExec(nodeIds, 60_000L);

		// THEN
		// @formatter:off
		then(responseData(response))
			.as("Finished instructions returned as soon as all of them are finished, in order")
			.asInstanceOf(LIST)
			.satisfiesExactly(
					i -> then(i).isSameAs(finished.get(0)),
					i -> then(i).isSameAs(finished.get(1)),
					i -> then(i).isSameAs(finished.get(2)))
			;
		// @formatter:on
	}

	@Test
	public void exec_completed_seenWhenTimeIsUp() throws Exception {
		// GIVEN
		final NodeInstruction queued = givenQueued(randomLong());
		final NodeInstruction completed = instruction(queued.getId(), queued.getNodeId(),
				InstructionState.Completed, Map.of("a", 1));
		given(nodeInstructionDao.get(queued.getId())).willReturn(completed);

		// the time allowed is shorter than the delay between checks
		controller.setExecutionResultDelay(Duration.ofMinutes(1));

		// WHEN
		final MvcResult response = performExec(queued.getNodeId(), 200L);

		// THEN
		then(responseData(response)).as("Completed instruction returned").isSameAs(completed);
	}

	@Test
	public void exec_waitEndsOnTime() throws Exception {
		// GIVEN
		final NodeInstruction queued = givenQueued(randomLong());
		given(nodeInstructionDao.get(queued.getId())).willReturn(queued);

		// the next check for a result is long after the time allowed
		controller.setExecutionResultDelay(Duration.ofMinutes(1));

		// WHEN
		final MvcResult response = performExec(queued.getNodeId(), 200L);

		// THEN
		thenIsTimeout(responseData(response), queued);
	}

	@Test
	public void exec_waitEndsOnTime_nodeIds() throws Exception {
		// GIVEN
		final Set<Long> nodeIds = Set.of(randomLong(), randomLong());
		final List<NodeInstruction> queued = givenQueued(nodeIds);
		for ( NodeInstruction instr : queued ) {
			given(nodeInstructionDao.get(instr.getId())).willReturn(instr);
		}

		// the next check for a result is long after the time allowed
		controller.setExecutionResultDelay(Duration.ofMinutes(1));

		// WHEN
		final MvcResult response = performExec(nodeIds, 200L);

		// THEN
		// @formatter:off
		then(responseData(response))
			.as("List of instructions returned")
			.asInstanceOf(LIST)
			.hasSize(2)
			.satisfies(l -> thenIsTimeout(l, queued.get(0)), atIndex(0))
			.satisfies(l -> thenIsTimeout(l, queued.get(1)), atIndex(1))
			;
		// @formatter:on
	}

	@Test
	public void exec_requestTimeout() throws Exception {
		// GIVEN
		final NodeInstruction queued = givenQueued(randomLong());
		controller.setExecutionResultDelay(Duration.ofMinutes(1));

		// WHEN
		final MvcResult response = performExec(queued.getNodeId(), REQUEST_MAX_WAIT_MS);
		timeoutRequest(response);

		// THEN
		thenIsTimeout(responseData(response), queued);
	}

	@Test
	public void exec_requestTimeout_nodeIds() throws Exception {
		// GIVEN
		final Set<Long> nodeIds = Set.of(randomLong(), randomLong());
		final List<NodeInstruction> queued = givenQueued(nodeIds);

		// only the first instruction completes
		final NodeInstruction completed = instruction(queued.get(0).getId(), queued.get(0).getNodeId(),
				InstructionState.Completed, Map.of("a", 1));
		given(nodeInstructionDao.get(completed.getId())).willReturn(completed);

		// both were checked before the second one is checked again
		final CountDownLatch checks = new CountDownLatch(2);
		given(nodeInstructionDao.get(queued.get(1).getId())).willAnswer(_ -> {
			checks.countDown();
			return queued.get(1);
		});

		// WHEN
		final MvcResult response = performExec(nodeIds, REQUEST_MAX_WAIT_MS);
		then(checks.await(RESULT_TIMEOUT_MS, TimeUnit.MILLISECONDS)).as("Instructions checked").isTrue();
		timeoutRequest(response);

		// THEN
		// @formatter:off
		then(responseData(response))
			.as("List of instructions returned")
			.asInstanceOf(LIST)
			.hasSize(2)
			.as("Completed instruction returned")
			.satisfies(l -> then(l).isSameAs(completed), atIndex(0))
			.satisfies(l -> thenIsTimeout(l, queued.get(1)), atIndex(1))
			;
		// @formatter:on
	}

}
