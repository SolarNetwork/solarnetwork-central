/* ==================================================================
 * UserNodeInstructionsController.java - 16/11/2025 3:37:54 pm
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

package net.solarnetwork.central.reg.web.api.v1;

import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.security.SecurityUtils.getCurrentActorUserId;
import static net.solarnetwork.central.web.WebUtils.uriWithoutHost;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.net.URI;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskApiDocs;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskApiExamples;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskFindParameters;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskInput;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskStateInput;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskUpdateInput;
import net.solarnetwork.central.user.biz.UserNodeInstructionBiz;
import net.solarnetwork.central.user.config.SolarNetUserConfiguration;
import net.solarnetwork.central.user.dao.BasicUserNodeInstructionTaskFilter;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntityInput;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskSimulationOutput;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskStateInput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Web service API for user node instruction task management.
 *
 * @author matt
 * @version 1.1
 */
@Profile(SolarNetUserConfiguration.USER_INSTRUCTIONS)
@GlobalExceptionRestController
@RestController("v1UserNodeInstructionsController")
@RequestMapping(value = { "/api/v1/sec/user/instr" })
// @formatter:off
@Tag(name = "user-instruction", description = """
		Methods to manage instruction tasks, which give instructions to nodes on a schedule.""",
		externalDocs = @ExternalDocumentation(description = "Queue instruction",
				url = UserApiDocs.USER_API_URL + "#queue-instruction"))
// @formatter:on
public class UserNodeInstructionsController {

	private final UserNodeInstructionBiz biz;

	/**
	 * Constructor.
	 *
	 * @param userInstructionBiz
	 *        the user instruction biz
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserNodeInstructionsController(UserNodeInstructionBiz userInstructionBiz) {
		super();
		this.biz = requireNonNullArgument(userInstructionBiz, "userInstructionBiz");
	}

	/*-=======================
	 * Simulate Instruction
	 *-======================= */

	/**
	 * Simulate an instruction task.
	 *
	 * @param input
	 *        the task to simulate
	 * @return the simulation results
	 */
	// @formatter:off
	@Operation(operationId = "instructionTaskSimulate",
			summary = "Simulate an instruction task",
			description = """
					Try out a task, without saving it or giving an instruction to its node. The task is executed as
					it would be if it was due now, and the response has the instruction the node would be given,
					along with the results of the expressions. The `enabled`, `state`, and `executeAt` values make
					no difference, although `state` and `executeAt` are still required.

					HTTP requests made by the expressions are sent for real.

					**If the task fails**, the response is still a `200`, with a `message` that says why and no
					`instruction`. The `task` is as it would be after a real failure: its `resultProperties` have
					the `source` of the error, for example the expression that failed.""",
			externalDocs = @ExternalDocumentation(description = "Queue instruction",
					url = UserApiDocs.USER_API_URL + "#queue-instruction"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = InstructionTaskInput.class),
					examples = @ExampleObject(name = "task", summary = "A daily task",
							value = InstructionTaskApiExamples.INPUT)))
	@ApiResponse(responseCode = "200", description = "The simulation results.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "simulation", summary = "Simulation results",
							value = InstructionTaskApiExamples.SIMULATION),
					@ExampleObject(name = "failed", summary = "A task that failed",
							value = InstructionTaskApiExamples.FAILED_SIMULATION) }))
	// @formatter:on
	@RequestMapping(value = "/simulate", method = RequestMethod.POST)
	public Result<UserNodeInstructionTaskSimulationOutput> simulateUserNodeInstructionTask(
			@Valid @RequestBody UserNodeInstructionTaskEntityInput input) {
		var result = biz.simulateControlInstructionTaskForUser(getCurrentActorUserId(), input);
		return success(result);
	}

	/*-=======================
	 * Instruction Tasks
	 *-======================= */

	/**
	 * List instruction tasks.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching tasks
	 */
	// @formatter:off
	@Operation(operationId = "instructionTaskList",
			summary = "List instruction tasks",
			description = """
					List the instruction tasks of the account that match search criteria, in order of their IDs. All
					the tasks are listed if no criteria are given.""",
			externalDocs = @ExternalDocumentation(description = "Claimable job state type",
					url = UserApiDocs.ENUMERATED_TYPES_URL + "#claimable-job-state-type"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = InstructionTaskFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching tasks.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Instruction tasks",
					value = InstructionTaskApiExamples.TASK_LIST)))
	// @formatter:on
	@RequestMapping(value = "/tasks", method = RequestMethod.GET)
	public Result<FilterResults<UserNodeInstructionTaskEntity, UserLongCompositePK>> listUserNodeInstructionTasks(
			BasicUserNodeInstructionTaskFilter filter) {
		var result = biz.listControlInstructionTasksForUser(getCurrentActorUserId(), filter);
		return success(result);
	}

	/**
	 * Create an instruction task.
	 *
	 * @param input
	 *        the task to save
	 * @return the saved task
	 */
	// @formatter:off
	@Operation(operationId = "instructionTaskCreate",
			summary = "Create an instruction task",
			description = """
					Create a task that gives instructions to a node on a schedule. The node must be one of the
					account's, or the response is a `403`.

					A task is executed when its `executeAt` date is reached, if it is `enabled` and its `state` is
					`Queued`. An instruction is made from the template and expressions in its `serviceProperties`,
					and given to the node. Then `executeAt` is changed to the next date of its `schedule`.

					**If a task fails**, its `message` and `resultProperties` say why, and its `state` is changed to
					`Completed`, so that it is not executed again until the state is changed back to `Queued`. A
					task that fails because of an HTTP request is tried again a minute later instead.

					Use `/user/instr/simulate` to try out a task before it is saved.""",
			externalDocs = @ExternalDocumentation(description = "Queue instruction",
					url = UserApiDocs.USER_API_URL + "#queue-instruction"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = InstructionTaskInput.class),
					examples = @ExampleObject(name = "task", summary = "A daily task",
							value = InstructionTaskApiExamples.INPUT)))
	@ApiResponse(responseCode = "201", description = "The saved task.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the saved task.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/instr/tasks/15")),
			content = @Content(examples = @ExampleObject(name = "task", summary = "An instruction task",
					value = InstructionTaskApiExamples.TASK)))
	// @formatter:on
	@RequestMapping(value = "/tasks", method = RequestMethod.POST)
	public ResponseEntity<Result<UserNodeInstructionTaskEntity>> createUserNodeInstructionTask(
			@Valid @RequestBody UserNodeInstructionTaskEntityInput input) {
		var id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		var result = biz.saveControlInstructionTask(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserNodeInstructionsController.class)
				.getUserNodeInstructionTask(result.getConfigId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * View an instruction task.
	 *
	 * @param taskId
	 *        the ID of the task to view
	 * @return the task
	 */
	// @formatter:off
	@Operation(operationId = "instructionTaskView",
			summary = "View an instruction task",
			description = "View one instruction task. " + InstructionTaskApiDocs.UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Claimable job state type",
					url = UserApiDocs.ENUMERATED_TYPES_URL + "#claimable-job-state-type"))
	@ApiResponse(responseCode = "200", description = "The task.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "task", summary = "A task that is waiting to be executed",
							value = InstructionTaskApiExamples.TASK),
					@ExampleObject(name = "failed", summary = "A task that failed",
							value = InstructionTaskApiExamples.FAILED_TASK) }))
	// @formatter:on
	@RequestMapping(value = "/tasks/{taskId}", method = RequestMethod.GET)
	public Result<UserNodeInstructionTaskEntity> getUserNodeInstructionTask(
			@Parameter(description = "The ID of the task to view.",
					example = InstructionTaskApiDocs.TASK_ID_EXAMPLE) @PathVariable Long taskId) {
		final var filter = new BasicUserNodeInstructionTaskFilter();
		filter.setTaskId(taskId);
		var result = biz.listControlInstructionTasksForUser(getCurrentActorUserId(), filter);
		return success(requireNonNullObject(
				result.getReturnedResultCount() > 0 ? result.iterator().next() : null, taskId));
	}

	/**
	 * Update an instruction task.
	 *
	 * @param taskId
	 *        the ID of the task to update
	 * @param input
	 *        the task to save
	 * @return the saved task
	 */
	// @formatter:off
	@Operation(operationId = "instructionTaskUpdate",
			summary = "Update an instruction task",
			description = """
					Replace the properties of a task. All of them must be given: `enabled` is changed to `false` if it
					is left out, and `serviceProperties` are removed if they are left out. The results of when the task
					was last executed are not changed. The response has the task after the update. If the task was not
					in one of the `requiredStates`, it is in the response as it was, without a change.

					""" + InstructionTaskApiDocs.UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Queue instruction",
					url = UserApiDocs.USER_API_URL + "#queue-instruction"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = InstructionTaskUpdateInput.class),
					examples = {
							@ExampleObject(name = "task", summary = "A daily task",
									value = InstructionTaskApiExamples.INPUT),
							@ExampleObject(name = "requiredStates",
									summary = "A daily task, unless it is being executed",
									value = InstructionTaskApiExamples.REQUIRED_STATES_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The saved task.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "task", summary = "An instruction task",
					value = InstructionTaskApiExamples.TASK)))
	// @formatter:on
	@RequestMapping(value = "/tasks/{taskId}", method = RequestMethod.PUT)
	public Result<UserNodeInstructionTaskEntity> updateUserNodeInstructionTask(
			@Parameter(description = "The ID of the task to update.",
					example = InstructionTaskApiDocs.TASK_ID_EXAMPLE) @PathVariable Long taskId,
			@Valid @RequestBody UserNodeInstructionTaskEntityInput input) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.saveControlInstructionTask(id, input, requiredStates));
	}

	/**
	 * Delete an instruction task.
	 *
	 * @param taskId
	 *        the ID of the task to delete
	 * @return empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionTaskDelete",
			summary = "Delete an instruction task",
			description = """
					Delete a task. Instructions it has already given to its node are not changed. A task that does
					not exist is ignored.""",
			externalDocs = @ExternalDocumentation(description = "Claimable job state type",
					url = UserApiDocs.ENUMERATED_TYPES_URL + "#claimable-job-state-type"))
	@ApiResponse(responseCode = "200", description = "The task, if there was one, was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/tasks/{taskId}", method = RequestMethod.DELETE)
	public Result<Void> deleteUserNodeInstructionTask(
			@Parameter(description = "The ID of the task to delete.",
					example = InstructionTaskApiDocs.TASK_ID_EXAMPLE) @PathVariable Long taskId) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		biz.deleteControlInstructionTask(id);
		return success();
	}

	/**
	 * Update the state of an instruction task.
	 *
	 * @param taskId
	 *        the ID of the task to update
	 * @param input
	 *        the state to save
	 * @return the task
	 */
	// @formatter:off
	@Operation(operationId = "instructionTaskUpdateState",
			summary = "Update the state of an instruction task",
			description = """
					Change the state of a task, to `Completed` to stop it, or to `Queued` for it to be executed when
					it is next due. The response has the task after the change. If the task was not in one of the
					`requiredStates`, it is in the response as it was, without a change.

					""" + InstructionTaskApiDocs.UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Claimable job state type",
					url = UserApiDocs.ENUMERATED_TYPES_URL + "#claimable-job-state-type"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = InstructionTaskStateInput.class),
					examples = {
							@ExampleObject(name = "stop", summary = "Stop a task",
									value = InstructionTaskApiExamples.STATE_INPUT),
							@ExampleObject(name = "retry", summary = "Start a task, if it is stopped",
									value = InstructionTaskApiExamples.RETRY_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The task.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "stopped", summary = "A stopped task",
					value = InstructionTaskApiExamples.STOPPED_TASK)))
	// @formatter:on
	@RequestMapping(value = "/tasks/{taskId}/state", method = RequestMethod.POST)
	public Result<UserNodeInstructionTaskEntity> updateUserNodeInstructionTaskState(
			@Parameter(description = "The ID of the task to update.",
					example = InstructionTaskApiDocs.TASK_ID_EXAMPLE) @PathVariable Long taskId,
			@Valid @RequestBody UserNodeInstructionTaskStateInput input) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.updateControlInstructionTaskState(id, input.getState(), requiredStates));
	}

	/**
	 * Enable or disable an instruction task.
	 *
	 * @param taskId
	 *        the ID of the task to update
	 * @param enabled
	 *        {@code true} to enable the task, or {@code false} to disable it
	 * @return empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionTaskEnable",
			summary = "Enable or disable an instruction task",
			description = """
					Enable or disable a task. A disabled task is not executed.

					""" + InstructionTaskApiDocs.UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Claimable job state type",
					url = UserApiDocs.ENUMERATED_TYPES_URL + "#claimable-job-state-type"))
	@ApiResponse(responseCode = "200", description = "The task was enabled or disabled.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/tasks/{taskId}/enabled/{enabled}", method = RequestMethod.POST)
	public Result<Void> enableUserNodeInstructionTask(
			@Parameter(description = "The ID of the task to enable or disable.",
					example = InstructionTaskApiDocs.TASK_ID_EXAMPLE) @PathVariable Long taskId,
			@Parameter(description = "`true` to enable the task, or `false` to disable it.",
					example = "true") @PathVariable boolean enabled) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		biz.updateControlInstructionTaskEnabled(id, enabled);
		return success();
	}

}
