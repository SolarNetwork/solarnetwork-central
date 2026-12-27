/* ==================================================================
 * NodeInstructionController.java - Nov 26, 2012 4:16:58 PM
 *
 * Copyright 2007-2012 SolarNetwork.net Dev Team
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
import static net.solarnetwork.central.web.WebUtils.throwUnlessCommitted;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.async.DeferredResult;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import net.solarnetwork.central.instructor.biz.InstructorBiz;
import net.solarnetwork.central.instructor.dao.NodeInstructionDao;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.central.instructor.support.NodeInstructionSerializer;
import net.solarnetwork.central.instructor.support.SimpleInstructionFilter;
import net.solarnetwork.central.reg.config.JsonConfig;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionApiDocs;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionApiExamples;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionInput;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionCriteriaInput;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionFindParameters;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionFindResultResponse;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionFormParameters;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionInput;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionJsonParameters;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionListResultResponse;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionStateUpdateParameters;
import net.solarnetwork.central.reg.web.domain.instruction.NodeInstructionStateUpdateResultResponse;
import net.solarnetwork.central.reg.web.domain.instruction.TopicInstructionFormParameters;
import net.solarnetwork.central.reg.web.domain.instruction.TopicInstructionJsonParameters;
import net.solarnetwork.central.support.OutputSerializationSupportContext;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.codec.PropertySerializerRegistrar;
import net.solarnetwork.dao.FilteredResultsProcessor;
import net.solarnetwork.domain.InstructionStatus;
import net.solarnetwork.domain.InstructionStatus.InstructionState;
import net.solarnetwork.domain.Result;
import tools.jackson.databind.ObjectMapper;

/**
 * Controller for node instruction web service API.
 *
 * @author matt
 * @version 3.3
 */
@GlobalExceptionRestController
@Controller("v1nodeInstructionController")
@RequestMapping(value = "/api/v1/sec/instr")
// @formatter:off
@Tag(name = "node-instruction", description = """
		Methods to give instructions to nodes, such as to turn a switch on or change a setting, and to
		view their progress and results.""",
		externalDocs = @ExternalDocumentation(description = "Node instruction topics",
				url = UserApiDocs.ENUMERATED_TYPES_URL + "#node-instruction-topics"))
// @formatter:on
public class NodeInstructionController {

	/** The {@code executionResultDelay} property default value. */
	public static final Duration DEFAULT_EXECUTION_RESULT_DELAY = Duration.ofMillis(500);

	/** The {@code executionResultMaxWait} property default value. */
	public static final Duration DEFAULT_EXECUTION_RESULT_MAX_WAIT = Duration.ofSeconds(60);

	private static final Map<String, Object> INSTRUCTION_EXEC_TIMEOUT_MESSAGE = Map
			.of(InstructionStatus.MESSAGE_RESULT_PARAM, "Timeout waiting for instruction result.");

	/**
	 * The maximum time to wait for the last check of the instructions, which is
	 * made when the time allowed is up.
	 */
	private static final long LAST_CHECK_MAX_WAIT_MS = 100L;

	private final TaskExecutor taskExecutor;
	private final ObjectMapper objectMapper;
	private final ObjectMapper cborObjectMapper;
	private final PropertySerializerRegistrar propertySerializerRegistrar;
	private final InstructorBiz instructorBiz;
	private final NodeInstructionDao nodeInstructionDao;
	private final Validator validator;

	private Duration executionResultDelay = DEFAULT_EXECUTION_RESULT_DELAY;
	private Duration executionResultMaxWait = DEFAULT_EXECUTION_RESULT_MAX_WAIT;

	/**
	 * Constructor.
	 *
	 * @param taskExecutor
	 *        the task executor
	 * @param instructorBiz
	 *        the instructor service
	 * @param nodeInstructionDao
	 *        the instruction DAO
	 * @param objectMapper
	 *        the object mapper to use for JSON
	 * @param cborObjectMapper
	 *        the mapper to use for CBOR
	 * @param propertySerializerRegistrar
	 *        the registrar to use (may be {@code null}
	 * @param validator
	 *        the validator to use for instructions from JSON
	 */
	public NodeInstructionController(TaskExecutor taskExecutor, InstructorBiz instructorBiz,
			NodeInstructionDao nodeInstructionDao,
			@Qualifier(JsonConfig.JSON_STREAMING_MAPPER) ObjectMapper objectMapper,
			@Qualifier(JsonConfig.CBOR_STREAMING_MAPPER) ObjectMapper cborObjectMapper,
			PropertySerializerRegistrar propertySerializerRegistrar, Validator validator) {
		super();
		this.taskExecutor = requireNonNullArgument(taskExecutor, "taskExecutor");
		this.instructorBiz = requireNonNullArgument(instructorBiz, "instructorBiz");
		this.nodeInstructionDao = requireNonNullArgument(nodeInstructionDao, "nodeInstructionDao");
		this.objectMapper = requireNonNullArgument(objectMapper, "objectMapper");
		this.cborObjectMapper = requireNonNullArgument(cborObjectMapper, "cborObjectMapper");
		this.propertySerializerRegistrar = propertySerializerRegistrar;
		this.validator = requireNonNullArgument(validator, "validator");
	}

	/**
	 * View a single instruction, based on its primary key.
	 *
	 * @param instructionId
	 *        the ID of the instruction to view
	 * @return the instruction
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionView",
			summary = "View instructions by their IDs",
			description = """
					View one instruction with `id`, or a list of instructions with `ids`. The `data` of the
					response is then one instruction, or a list of them.

					An instruction that does not exist gets a `403` response with `id`, and is left out of the
					list with `ids`. An instruction for another account's node gets a `403` response either
					way.""",
			externalDocs = @ExternalDocumentation(description = "View instruction",
					url = UserApiDocs.USER_API_URL + "#view-instruction"),
			parameters = {
					@Parameter(name = "id", in = ParameterIn.QUERY, description = """
							The ID of an instruction to view. Required unless `ids` is given.""",
							schema = @Schema(implementation = Long.class), example = "4316548"),
					@Parameter(name = "ids", in = ParameterIn.QUERY, description = """
							A list of IDs of the instructions to view. This takes precedence over `id`.
							""" + ApiDocs.LIST_FORMS, schema = @Schema(implementation = Long[].class)) })
	@ApiResponse(responseCode = "200", description = "The instruction or instructions.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class),
					examples = {
							@ExampleObject(name = "completed", summary = "A completed instruction",
									value = InstructionApiExamples.COMPLETED),
							@ExampleObject(name = "declined", summary = "A declined instruction",
									value = InstructionApiExamples.DECLINED),
							@ExampleObject(name = "list", summary = "Instructions, with ids given",
									value = InstructionApiExamples.LIST) }),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/view", method = RequestMethod.GET, params = "!ids")
	@ResponseBody
	public Result<NodeInstruction> viewInstruction(
			@Parameter(hidden = true) @RequestParam("id") Long instructionId) {
		return success(requireNonNullObject(instructorBiz.getInstruction(instructionId), instructionId));
	}

	/**
	 * View a set of instructions, based on their primary keys.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #viewInstruction(Long)}, which has the same path.
	 * </p>
	 *
	 * @param instructionIds
	 *        the IDs of the instructions to view
	 * @param accept
	 *        the HTTP accept header value
	 * @param request
	 *        the HTTP request
	 * @param response
	 *        the HTTP response
	 * @since 1.2
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/view", method = RequestMethod.GET, params = "ids")
	@ResponseBody
	public void viewInstructions(
	// @formatter:off
			@RequestParam("ids") Set<Long> instructionIds,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) final String accept,
			final WebRequest request,
			final HttpServletResponse response
			// @formatter:on
	) throws IOException {
		final var filter = new SimpleInstructionFilter();
		filter.setInstructionIds(instructionIds.toArray(Long[]::new));
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		try (FilteredResultsProcessor<NodeInstruction> processor = WebUtils
				.filteredResultsProcessorForType(acceptTypes, response,
						new OutputSerializationSupportContext<>(objectMapper, cborObjectMapper,
								NodeInstructionSerializer.INSTANCE, propertySerializerRegistrar))) {
			instructorBiz.findFilteredNodeInstructions(filter, processor);
		} catch ( RuntimeException e ) {
			throwUnlessCommitted(e, request, response);
		}
	}

	/**
	 * Get a list of all active instructions for a specific node.
	 *
	 * @param nodeId
	 *        the ID of the node to get instructions for
	 * @param accept
	 *        the HTTP accept header value
	 * @param request
	 *        the HTTP request
	 * @param response
	 *        the HTTP response
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionListActive",
			summary = "List active instructions",
			description = """
					List the instructions that nodes have not received yet: those in the `Queued` state. At
					least one node ID is required.""",
			externalDocs = @ExternalDocumentation(description = "View active instructions",
					url = UserApiDocs.USER_API_URL + "#view-active-instructions"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.QUERY,
							description = InstructionApiDocs.LIST_NODE_ID,
							schema = @Schema(implementation = Long.class), example = "123"),
					@Parameter(name = "nodeIds", in = ParameterIn.QUERY,
							description = InstructionApiDocs.LIST_NODE_IDS,
							schema = @Schema(implementation = Long[].class)) })
	@ApiResponse(responseCode = "200", description = "The active instructions.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "Active instructions",
							value = InstructionApiExamples.ACTIVE_LIST)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = NodeInstructionListResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/viewActive", method = RequestMethod.GET, params = "!nodeIds")
	@ResponseBody
	public void activeInstructions(
	// @formatter:off
			@Parameter(hidden = true) @RequestParam("nodeId") Long nodeId,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) final String accept,
			final WebRequest request,
			final HttpServletResponse response
			// @formatter:on
	) throws IOException {
		activeInstructions(Set.of(nodeId), accept, request, response);
	}

	/**
	 * Get a list of all active instructions for a set of nodes.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #activeInstructions(Long, String, WebRequest, HttpServletResponse)},
	 * which has the same path.
	 * </p>
	 *
	 * @param nodeIds
	 *        the IDs of the nodes to get instructions for
	 * @param accept
	 *        the HTTP accept header value
	 * @param request
	 *        the HTTP request
	 * @param response
	 *        the HTTP response
	 * @since 1.2
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/viewActive", method = RequestMethod.GET, params = "nodeIds")
	@ResponseBody
	public void activeInstructions(
	// @formatter:off
			@RequestParam("nodeIds") Set<Long> nodeIds,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) final String accept,
			final WebRequest request,
			final HttpServletResponse response
			// @formatter:on
	) throws IOException {
		final var filter = new SimpleInstructionFilter();
		filter.setNodeIds(nodeIds.toArray(Long[]::new));
		filter.setState(InstructionState.Queued);
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		try (FilteredResultsProcessor<NodeInstruction> processor = WebUtils
				.filteredResultsProcessorForType(acceptTypes, response,
						new OutputSerializationSupportContext<>(objectMapper, cborObjectMapper,
								NodeInstructionSerializer.INSTANCE, propertySerializerRegistrar))) {
			instructorBiz.findFilteredNodeInstructions(filter, processor);
		} catch ( RuntimeException e ) {
			throwUnlessCommitted(e, request, response);
		}
	}

	/**
	 * Get a list of all pending instructions for a specific node.
	 *
	 * @param nodeId
	 *        the ID of the node to get instructions for
	 * @param accept
	 *        the HTTP accept header value
	 * @param request
	 *        the HTTP request
	 * @param response
	 *        the HTTP response
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionListPending",
			summary = "List pending instructions",
			description = """
					List the instructions that nodes have not finished: those in the `Queued`, `Received`, or
					`Executing` state. At least one node ID is required.""",
			externalDocs = @ExternalDocumentation(description = "View pending instructions",
					url = UserApiDocs.USER_API_URL + "#view-pending-instructions"),
			parameters = {
					@Parameter(name = "nodeId", in = ParameterIn.QUERY,
							description = InstructionApiDocs.LIST_NODE_ID,
							schema = @Schema(implementation = Long.class), example = "123"),
					@Parameter(name = "nodeIds", in = ParameterIn.QUERY,
							description = InstructionApiDocs.LIST_NODE_IDS,
							schema = @Schema(implementation = Long[].class)) })
	@ApiResponse(responseCode = "200", description = "The pending instructions.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "Pending instructions",
							value = InstructionApiExamples.PENDING_LIST)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = NodeInstructionListResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/viewPending", method = RequestMethod.GET, params = "!nodeIds")
	@ResponseBody
	public void pendingInstructions(
	// @formatter:off
			@Parameter(hidden = true) @RequestParam("nodeId") final Long nodeId,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) final String accept,
			final WebRequest request,
			final HttpServletResponse response
			// @formatter:on
	) throws IOException {
		pendingInstructions(Set.of(nodeId), accept, request, response);
	}

	/**
	 * Get a list of all pending instructions for a set of nodes.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #pendingInstructions(Long, String, WebRequest, HttpServletResponse)},
	 * which has the same path.
	 * </p>
	 *
	 * @param nodeIds
	 *        the IDs of the nodes to get instructions for
	 * @param accept
	 *        the HTTP accept header value
	 * @param request
	 *        the HTTP request
	 * @param response
	 *        the HTTP response
	 * @since 1.2
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/viewPending", method = RequestMethod.GET, params = "nodeIds")
	@ResponseBody
	public void pendingInstructions(
	// @formatter:off
			@RequestParam("nodeIds") final Set<Long> nodeIds,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) final String accept,
			final WebRequest request,
			final HttpServletResponse response
			// @formatter:on
	) throws IOException {
		final var filter = new SimpleInstructionFilter();
		filter.setNodeIds(nodeIds.toArray(Long[]::new));
		filter.setStateSet(EnumSet.of(InstructionState.Queued, InstructionState.Received,
				InstructionState.Executing));
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		try (FilteredResultsProcessor<NodeInstruction> processor = WebUtils
				.filteredResultsProcessorForType(acceptTypes, response,
						new OutputSerializationSupportContext<>(objectMapper, cborObjectMapper,
								NodeInstructionSerializer.INSTANCE, propertySerializerRegistrar))) {
			instructorBiz.findFilteredNodeInstructions(filter, processor);
		} catch ( RuntimeException e ) {
			throwUnlessCommitted(e, request, response);
		}
	}

	/**
	 * Enqueue a new instruction.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #queueInstructionBody(NodeInstruction)}, which has the same path.
	 * </p>
	 *
	 * @param nodeId
	 *        the ID of the node to enqueue the instruction on
	 * @param input
	 *        the instruction data to add to the queue
	 * @return the node instruction
	 * @since 3.0
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/add", method = RequestMethod.POST, params = "!nodeIds",
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public Result<NodeInstruction> queueInstruction(@RequestParam("nodeId") Long nodeId,
			@Valid InstructionInput input) {
		return success(instructorBiz.queueInstruction(nodeId, input.toInstruction()));
	}

	/**
	 * Enqueue a new instruction.
	 *
	 * @param input
	 *        the instruction data to add to the queue
	 * @return the node instruction
	 * @throws BindException
	 *         if the instruction is not valid
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionQueue",
			summary = "Queue an instruction",
			description = """
					Give an instruction to a node. The response has the queued instruction, without waiting
					for the node, which receives and executes it some time later. The `state` of the
					instruction changes as that happens, usually from `Queued` to `Received`, `Executing`,
					and then `Completed` or `Declined`. Use `/instr/view` to follow its progress, or
					`/instr/exec` in place of this method to wait for its result.

					**To give many nodes the same instruction**, use a form with `nodeIds`. One instruction
					is queued for each node, and the `data` of the response is a list of instructions. JSON
					can be used for one node only.

					**To have the node wait** until a date before it executes the instruction, give an
					`executionDate` parameter: see
					[deferred instruction](""" + UserApiDocs.USER_API_URL + """
					#deferred-instruction).

					""" + InstructionApiDocs.NODE_ACCESS_NOTE,
			externalDocs = @ExternalDocumentation(description = "Queue instruction",
					url = UserApiDocs.USER_API_URL + "#queue-instruction"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionJsonParameters.class),
					examples = {
							@ExampleObject(name = "params", summary = "Set a control value",
									value = InstructionApiExamples.INPUT),
							@ExampleObject(name = "parameters",
									summary = "Change two settings, with parameters of the same name",
									value = InstructionApiExamples.INPUT_PARAMETERS) }),
			@Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = NodeInstructionFormParameters.class),
					examples = @ExampleObject(name = "params", summary = "Set a control value",
							value = InstructionApiExamples.FORM_INPUT)) })
	@ApiResponse(responseCode = "200", description = "The queued instruction or instructions.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class),
					examples = {
							@ExampleObject(name = "queued", summary = "A queued instruction",
									value = InstructionApiExamples.QUEUED),
							@ExampleObject(name = "list", summary = "Instructions for many nodes, with nodeIds given",
									value = InstructionApiExamples.QUEUED_LIST) }),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/add", method = RequestMethod.POST,
			consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public Result<NodeInstruction> queueInstructionBody(@RequestBody NodeInstruction input)
			throws BindException {
		validateInstruction(new NodeInstructionInput(input));
		return success(instructorBiz.queueInstruction(input.getNodeId(), input.getInstruction()));
	}

	/**
	 * Enqueue a new instruction.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #queueInstructionBody(String, NodeInstruction)}, which has the
	 * same path.
	 * </p>
	 *
	 * @param topic
	 *        the instruction topic
	 * @param nodeId
	 *        the ID of the node to enqueue the instruction on
	 * @param input
	 *        the other instruction data
	 * @return the node instruction
	 * @throws BindException
	 *         if the instruction is not valid
	 * @since 3.0
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/add/{topic}", method = RequestMethod.POST, params = "!nodeIds",
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public Result<NodeInstruction> queueInstruction(@PathVariable String topic,
			@RequestParam("nodeId") Long nodeId, InstructionInput input) throws BindException {
		input.setTopic(topic);
		validateInstruction(input);
		return queueInstruction(nodeId, input);
	}

	/**
	 * Enqueue a new instruction.
	 *
	 * <p>
	 * This API call exists to help with API path-based security policy
	 * restrictions, to allow a policy to restrict which topics can be enqueued.
	 * </p>
	 *
	 * @param topic
	 *        the instruction topic
	 * @param input
	 *        the other instruction data
	 * @return the node instruction
	 * @throws BindException
	 *         if the instruction is not valid
	 * @since 1.4
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionQueueForTopic",
			summary = "Queue an instruction for a topic",
			description = """
					Give an instruction to a node. This does the same as `/instr/add`, with the topic in the
					request path.

					""" + InstructionApiDocs.TOPIC_PATH_NOTE,
			externalDocs = @ExternalDocumentation(description = "Queue instruction",
					url = UserApiDocs.USER_API_URL + "#queue-instruction"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = TopicInstructionJsonParameters.class),
					examples = @ExampleObject(name = "params", summary = "Set a control value",
							value = InstructionApiExamples.TOPIC_INPUT)),
			@Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = TopicInstructionFormParameters.class),
					examples = @ExampleObject(name = "params", summary = "Set a control value",
							value = InstructionApiExamples.TOPIC_FORM_INPUT)) })
	@ApiResponse(responseCode = "200", description = "The queued instruction or instructions.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class),
					examples = {
							@ExampleObject(name = "queued", summary = "A queued instruction",
									value = InstructionApiExamples.QUEUED),
							@ExampleObject(name = "list", summary = "Instructions for many nodes, with nodeIds given",
									value = InstructionApiExamples.QUEUED_LIST) }),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/add/{topic}", method = RequestMethod.POST,
			consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public Result<NodeInstruction> queueInstructionBody(
			@Parameter(description = InstructionApiDocs.TOPIC, schema = @Schema(maxLength = 128),
					example = "SetControlParameter") @PathVariable String topic,
			@RequestBody NodeInstruction input) throws BindException {
		input.getInstruction().setTopic(topic);
		return queueInstructionBody(input);
	}

	/**
	 * Enqueue one instruction for multiple nodes.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #queueInstructionBody(NodeInstruction)}, which has the same path.
	 * </p>
	 *
	 * @param nodeIds
	 *        a set of node IDs to enqueue the instruction on
	 * @param input
	 *        the instruction data to add to the queue
	 * @return the node instructions
	 * @since 1.2
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/add", method = RequestMethod.POST, params = "nodeIds",
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public Result<List<NodeInstruction>> queueInstruction(@RequestParam("nodeIds") Set<Long> nodeIds,
			@Valid InstructionInput input) {
		validateNodeIds(nodeIds);
		return success(instructorBiz.queueInstructions(nodeIds, input.toInstruction()));
	}

	/**
	 * Enqueue one instruction for multiple nodes.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #queueInstructionBody(String, NodeInstruction)}, which has the
	 * same path.
	 * </p>
	 *
	 * @param topic
	 *        the instruction topic
	 * @param nodeIds
	 *        a set of node IDs to enqueue the instruction on
	 * @param input
	 *        the instruction data to add to the queue
	 * @return the node instructions
	 * @throws BindException
	 *         if the instruction is not valid
	 * @since 3.0
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/add/{topic}", method = RequestMethod.POST, params = "nodeIds",
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public Result<List<NodeInstruction>> queueInstruction(@PathVariable String topic,
			@RequestParam("nodeIds") Set<Long> nodeIds, InstructionInput input) throws BindException {
		input.setTopic(topic);
		validateInstruction(input);
		return queueInstruction(nodeIds, input);
	}

	private void validateNodeIds(Set<Long> nodeIds) {
		if ( nodeIds.isEmpty() ) {
			throw new IllegalArgumentException("The nodeId parameter is required.");
		}
	}

	/**
	 * Validate an instruction from JSON, or with a topic from the request path.
	 *
	 * @param input
	 *        the instruction to validate
	 * @throws BindException
	 *         if the instruction is not valid
	 */
	private void validateInstruction(InstructionInput input) throws BindException {
		// named like a form that Spring validates, to share its error messages
		final var errors = new BeanPropertyBindingResult(input, "instructionInput");
		ValidationUtils.invokeValidator(validator, input, errors);
		if ( errors.hasErrors() ) {
			throw new BindException(errors);
		}
	}

	/**
	 * Update the state of an existing instruction.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #updateInstructionsState(NodeInstructionCriteriaInput, InstructionState)},
	 * which has the same path.
	 * </p>
	 *
	 * @param instructionId
	 *        the ID of the instruction to update
	 * @param state
	 *        the desired state
	 * @return the response
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/updateState", method = RequestMethod.POST, params = { "id", "!ids" })
	@ResponseBody
	public Result<Void> updateInstructionState(@RequestParam("id") Long instructionId,
			@RequestParam("state") InstructionState state) {
		requireNonNullObject(instructorBiz.getInstruction(instructionId), instructionId);
		instructorBiz.updateInstructionState(instructionId, state);
		return success();
	}

	/**
	 * Update the state of a set of existing instructions.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #updateInstructionsState(NodeInstructionCriteriaInput, InstructionState)},
	 * which has the same path.
	 * </p>
	 *
	 * @param instructionIds
	 *        the IDs of the instructions to update
	 * @param state
	 *        the desired state
	 * @return the response
	 * @since 1.2
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/updateState", method = RequestMethod.POST, params = "ids")
	@ResponseBody
	public Result<Void> updateInstructionsState(@RequestParam("ids") Set<Long> instructionIds,
			@RequestParam("state") InstructionState state) {
		instructorBiz.updateInstructionsState(instructionIds, state);
		return success();
	}

	/**
	 * Update the state of instructions matching search criteria.
	 *
	 * @param criteria
	 *        the search criteria of the instructions to update; at least one is
	 *        required
	 * @param state
	 *        the desired state
	 * @return the updated instruction IDs
	 * @since 2.7
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionUpdateState",
			summary = "Update the state of instructions",
			description = """
					Change the state of instructions, for example to `Declined` to cancel an instruction that
					its node has not received yet. Choose the instructions with **one** of these:

					 * **`id`**, for one instruction. An instruction that does not exist gets a `403` response.
					 * **`ids`**, for a list of instructions. Those that do not exist are ignored.
					 * **Criteria**, for all the instructions of the account that match: at least one of
					   `nodeId`, `nodeIds`, `instructionId`, `instructionIds`, `states`, `startDate`, and
					   `endDate`. An instruction must match all the criteria given. Without `states`,
					   instructions in any state match, including those that are already `Completed` or
					   `Declined`. The `data` of the response is the IDs of the instructions that were
					   changed, which does not include those already in the new state.""",
			externalDocs = @ExternalDocumentation(description = "Update instruction state",
					url = UserApiDocs.USER_API_URL + "#update-instruction-state"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = NodeInstructionStateUpdateParameters.class),
					examples = {
							@ExampleObject(name = "id", summary = "Cancel one instruction",
									value = InstructionApiExamples.STATE_UPDATE_INPUT),
							@ExampleObject(name = "criteria",
									summary = "Cancel all the instructions a node has not received",
									value = InstructionApiExamples.STATE_UPDATE_CRITERIA_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The instructions, if any, were updated.",
			content = @Content(
					schema = @Schema(implementation = NodeInstructionStateUpdateResultResponse.class),
					examples = {
							@ExampleObject(name = "success", summary = "Success, with id or ids given",
									value = ApiExamples.SUCCESS),
							@ExampleObject(name = "criteria", summary = "Updated IDs, with criteria given",
									value = InstructionApiExamples.UPDATED_IDS) }))
	// @formatter:on
	@RequestMapping(value = "/updateState", method = RequestMethod.POST, params = { "!id", "!ids" })
	@ResponseBody
	public Result<Collection<Long>> updateInstructionsState(
			@Parameter(hidden = true) @Valid final NodeInstructionCriteriaInput criteria,
			@Parameter(hidden = true) @RequestParam("state") InstructionState state) {
		return success(instructorBiz.updateInstructionsStateForUser(getCurrentActorUserId(),
				criteria.toFilter(), state));
	}

	/**
	 * Query for a listing of instructions.
	 *
	 * @param filter
	 *        the search criteria
	 * @param accept
	 *        the HTTP accept header value
	 * @param request
	 *        the HTTP request
	 * @param response
	 *        the HTTP response
	 * @since 2.1
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionList",
			summary = "List instructions",
			description = """
					List the instructions that match search criteria, in order of their IDs. At least one
					node ID or instruction ID is required, or the response is a `403`. An instruction must
					match all the criteria given; the dates match the `instructionDate` of an instruction.

					The results are not paged, so use a date range for nodes with many instructions.""",
			externalDocs = @ExternalDocumentation(description = "List instructions",
					url = UserApiDocs.USER_API_URL + "#list-instructions"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = NodeInstructionFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching instructions.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "Instructions",
							value = InstructionApiExamples.LIST)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = NodeInstructionListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "", method = RequestMethod.GET)
	public void listInstructions(
	// @formatter:off
			final SimpleInstructionFilter filter,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) final String accept,
			final WebRequest request,
			final HttpServletResponse response
			// @formatter:on
	) throws IOException {
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		try (FilteredResultsProcessor<NodeInstruction> processor = WebUtils
				.filteredResultsProcessorForType(acceptTypes, response,
						new OutputSerializationSupportContext<>(objectMapper, cborObjectMapper,
								NodeInstructionSerializer.INSTANCE, propertySerializerRegistrar))) {
			instructorBiz.findFilteredNodeInstructions(filter, processor);
		} catch ( RuntimeException e ) {
			throwUnlessCommitted(e, request, response);
		}
	}

	/**
	 * Execute an instruction.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #execInstructionBody(Long, NodeInstruction)}, which has the same
	 * path.
	 * </p>
	 *
	 * @param maxWaitMs
	 *        the maximum number of milliseconds to wait for the results
	 * @param nodeId
	 *        the ID of the node to execute the instruction on
	 * @param input
	 *        the instruction data to add to the queue
	 * @return the node instruction
	 * @since 2.1
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/exec", method = RequestMethod.POST, params = "!nodeIds",
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public DeferredResult<Result<NodeInstruction>> execInstruction(
			@RequestParam(name = "resultMaxWait", required = false) Long maxWaitMs,
			@RequestParam("nodeId") Long nodeId, @Valid InstructionInput input) {
		return handleAsyncResult(instructorBiz.queueInstruction(nodeId, input.toInstruction()),
				maxWaitMs);
	}

	/**
	 * Execute an instruction.
	 *
	 * @param maxWaitMs
	 *        the maximum number of milliseconds to wait for the results
	 * @param input
	 *        the instruction data to add to the queue
	 * @return the node instruction
	 * @throws BindException
	 *         if the instruction is not valid
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionExecute",
			summary = "Execute an instruction",
			description = """
					Give an instruction to a node, and wait for the node to finish it: until its `state` is
					`Completed` or `Declined`. The response then has the instruction along with its results,
					in `resultParameters`. The request body is the same as for `/instr/add`: use a form with
					`nodeIds` to give many nodes the same instruction, and wait for all of them.

					**An instruction that does not finish in time** is in the response as it was queued, with
					a `message` in its `resultParameters` that says so. It is not cancelled: the node can still
					receive and execute it. Use `/instr/view` to see what became of it.

					""" + InstructionApiDocs.NODE_ACCESS_NOTE,
			externalDocs = @ExternalDocumentation(description = "Execute instruction",
					url = UserApiDocs.USER_API_URL + "#execute-instruction"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionJsonParameters.class),
					examples = {
							@ExampleObject(name = "params", summary = "Set a control value",
									value = InstructionApiExamples.INPUT),
							@ExampleObject(name = "parameters",
									summary = "Change two settings, with parameters of the same name",
									value = InstructionApiExamples.INPUT_PARAMETERS) }),
			@Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = NodeInstructionFormParameters.class),
					examples = @ExampleObject(name = "params", summary = "Set a control value",
							value = InstructionApiExamples.FORM_INPUT)) })
	@ApiResponse(responseCode = "200", description = "The finished instruction or instructions.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class),
					examples = {
							@ExampleObject(name = "completed", summary = "A completed instruction",
									value = InstructionApiExamples.COMPLETED),
							@ExampleObject(name = "timeout", summary = "An instruction that did not finish in time",
									value = InstructionApiExamples.TIMEOUT) }),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/exec", method = RequestMethod.POST,
			consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public DeferredResult<Result<NodeInstruction>> execInstructionBody(
			@Parameter(description = InstructionApiDocs.RESULT_MAX_WAIT,
					schema = @Schema(type = "integer", format = "int64", minimum = "0",
							maximum = "60000", defaultValue = "60000")) @RequestParam(
									name = "resultMaxWait", required = false) Long maxWaitMs,
			@RequestBody NodeInstruction input) throws BindException {
		validateInstruction(new NodeInstructionInput(input));
		return handleAsyncResult(
				instructorBiz.queueInstruction(input.getNodeId(), input.getInstruction()), maxWaitMs);
	}

	/**
	 * Execute an instruction.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #execInstructionBody(String, Long, NodeInstruction)}, which has
	 * the same path.
	 * </p>
	 *
	 * @param topic
	 *        the instruction topic
	 * @param maxWaitMs
	 *        the maximum number of milliseconds to wait for the results
	 * @param nodeId
	 *        the ID of the node to execute the instruction on
	 * @param input
	 *        the other instruction data
	 * @return the node instruction
	 * @throws BindException
	 *         if the instruction is not valid
	 * @since 2.3
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/exec/{topic}", method = RequestMethod.POST, params = "!nodeIds",
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public DeferredResult<Result<NodeInstruction>> execInstruction(@PathVariable String topic,
			@RequestParam(name = "resultMaxWait", required = false) Long maxWaitMs,
			@RequestParam("nodeId") Long nodeId, InstructionInput input) throws BindException {
		input.setTopic(topic);
		validateInstruction(input);
		return execInstruction(maxWaitMs, nodeId, input);
	}

	/**
	 * Execute an instruction.
	 *
	 * <p>
	 * This API call exists to help with API path-based security policy
	 * restrictions, to allow a policy to restrict which topics can be enqueued.
	 * </p>
	 *
	 * @param topic
	 *        the instruction topic
	 * @param maxWaitMs
	 *        the maximum number of milliseconds to wait for the results
	 * @param input
	 *        the other instruction data
	 * @return the node instruction
	 * @throws BindException
	 *         if the instruction is not valid
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "nodeInstructionExecuteForTopic",
			summary = "Execute an instruction for a topic",
			description = """
					Give an instruction to a node, and wait for the node to finish it. This does the same as
					`/instr/exec`, with the topic in the request path.

					""" + InstructionApiDocs.TOPIC_PATH_NOTE,
			externalDocs = @ExternalDocumentation(description = "Execute instruction",
					url = UserApiDocs.USER_API_URL + "#execute-instruction"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = TopicInstructionJsonParameters.class),
					examples = @ExampleObject(name = "params", summary = "Set a control value",
							value = InstructionApiExamples.TOPIC_INPUT)),
			@Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = TopicInstructionFormParameters.class),
					examples = @ExampleObject(name = "params", summary = "Set a control value",
							value = InstructionApiExamples.TOPIC_FORM_INPUT)) })
	@ApiResponse(responseCode = "200", description = "The finished instruction or instructions.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class),
					examples = {
							@ExampleObject(name = "completed", summary = "A completed instruction",
									value = InstructionApiExamples.COMPLETED),
							@ExampleObject(name = "timeout", summary = "An instruction that did not finish in time",
									value = InstructionApiExamples.TIMEOUT) }),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = NodeInstructionFindResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/exec/{topic}", method = RequestMethod.POST,
			consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public DeferredResult<Result<NodeInstruction>> execInstructionBody(
			@Parameter(description = InstructionApiDocs.TOPIC, schema = @Schema(maxLength = 128),
					example = "SetControlParameter") @PathVariable String topic,
			@Parameter(description = InstructionApiDocs.RESULT_MAX_WAIT,
					schema = @Schema(type = "integer", format = "int64", minimum = "0",
							maximum = "60000", defaultValue = "60000")) @RequestParam(
									name = "resultMaxWait", required = false) Long maxWaitMs,
			@RequestBody NodeInstruction input) throws BindException {
		input.getInstruction().setTopic(topic);
		return execInstructionBody(maxWaitMs, input);
	}

	/**
	 * Execute one instruction on multiple nodes.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #execInstructionBody(Long, NodeInstruction)}, which has the same
	 * path.
	 * </p>
	 *
	 * @param nodeIds
	 *        a set of node IDs to enqueue the instruction on
	 * @param maxWaitMs
	 *        an optional maximum number of milliseconds to wait for results
	 * @param input
	 *        the instruction data to add to the queue
	 * @return the node instructions
	 * @since 2.3
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/exec", method = RequestMethod.POST, params = "nodeIds",
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public DeferredResult<Result<List<NodeInstruction>>> execInstruction(
			@RequestParam("nodeIds") Set<Long> nodeIds,
			@RequestParam(name = "resultMaxWait", required = false) Long maxWaitMs,
			@Valid InstructionInput input) {
		validateNodeIds(nodeIds);
		return handleAsyncResult(instructorBiz.queueInstructions(nodeIds, input.toInstruction()),
				maxWaitMs);
	}

	/**
	 * Execute one instruction on multiple nodes.
	 *
	 * <p>
	 * The API documentation of this form is part of
	 * {@link #execInstructionBody(String, Long, NodeInstruction)}, which has
	 * the same path.
	 * </p>
	 *
	 * @param topic
	 *        the instruction topic
	 * @param nodeIds
	 *        a set of node IDs to enqueue the instruction on
	 * @param maxWaitMs
	 *        an optional maximum number of milliseconds to wait for results
	 * @param input
	 *        the instruction data to add to the queue
	 * @return the node instructions
	 * @throws BindException
	 *         if the instruction is not valid
	 * @since 2.3
	 */
	@Operation(hidden = true)
	@RequestMapping(value = "/exec/{topic}", method = RequestMethod.POST, params = "nodeIds",
			consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@ResponseBody
	public DeferredResult<Result<List<NodeInstruction>>> execInstruction(@PathVariable String topic,
			@RequestParam("nodeIds") Set<Long> nodeIds,
			@RequestParam(name = "resultMaxWait", required = false) Long maxWaitMs,
			InstructionInput input) throws BindException {
		input.setTopic(topic);
		validateInstruction(input);
		return execInstruction(nodeIds, maxWaitMs, input);
	}

	private DeferredResult<Result<NodeInstruction>> handleAsyncResult(final NodeInstruction instruction,
			final Long maxWaitMs) {
		return handleAsyncResult(instruction != null ? List.of(instruction) : List.of(), maxWaitMs,
				results -> results.isEmpty() ? null : results.getFirst());
	}

	private DeferredResult<Result<List<NodeInstruction>>> handleAsyncResult(
			final List<NodeInstruction> instructions, final Long maxWaitMs) {
		return handleAsyncResult(instructions, maxWaitMs, Function.identity());
	}

	/**
	 * Wait for instructions to finish, without blocking the calling thread.
	 *
	 * @param <T>
	 *        the response data type
	 * @param instructions
	 *        the instructions to wait for
	 * @param maxWaitMs
	 *        the maximum number of milliseconds to wait, or {@code null} for
	 *        the maximum allowed
	 * @param dataFn
	 *        a function to get the response data from the instructions
	 * @return the deferred response
	 */
	private <T> DeferredResult<Result<T>> handleAsyncResult(final List<NodeInstruction> instructions,
			final Long maxWaitMs, final Function<List<NodeInstruction>, T> dataFn) {
		final long allowedMaxWait = executionResultMaxWait.toMillis();
		final long maxWait = (maxWaitMs == null ? allowedMaxWait
				: Math.max(0, Math.min(allowedMaxWait, maxWaitMs)));
		final ConcurrentMap<Long, NodeInstruction> results = new ConcurrentHashMap<>(
				instructions.size());

		// if the request times out before the wait ends, respond like the wait does
		final var deferred = new DeferredResult<Result<T>>(maxWait + 200L,
				() -> success(dataFn.apply(finishedOrTimedOut(instructions, results))));

		// use a virtual thread that can deal with long periods of waiting
		Thread.startVirtualThread(() -> {
			try {
				List<NodeInstruction> result = waitForResults(instructions, maxWait, results);
				deferred.setResult(success(dataFn.apply(result)));
			} catch ( Throwable t ) {
				// ignore
			}
		});
		return deferred;
	}

	private List<NodeInstruction> waitForResults(final List<NodeInstruction> instructions,
			final long maxWaitMs, final ConcurrentMap<Long, NodeInstruction> results) {
		if ( instructions.isEmpty() || maxWaitMs < 100 ) {
			return instructions;
		}
		final long delay = executionResultDelay.toMillis();
		final long backOff = delay / 4;
		final long expire = System.currentTimeMillis() + maxWaitMs;

		// block the calling thread, while spawning tasks to check each instruction
		List<NodeInstruction> pending = instructions;
		long currDelay = delay;
		long remaining = maxWaitMs;
		while ( remaining > 0 && !pending.isEmpty() ) {
			try {
				// do not sleep past the maximum wait, so the last check is when it ends
				Thread.sleep(Math.min(currDelay, remaining));
			} catch ( InterruptedException e ) {
				// ignore
			}
			final CountDownLatch latch = new CountDownLatch(pending.size());
			for ( NodeInstruction instruction : pending ) {
				taskExecutor.execute(() -> {
					try {
						var instr = nodeInstructionDao.get(instruction.getId());
						if ( instr == null ) {
							String msg = "Instruction [%d] not found".formatted(instruction.getId());
							throw new IllegalStateException(msg);
						} else if ( instr.getInstruction().getState() == InstructionState.Completed
								|| instr.getInstruction().getState() == InstructionState.Declined ) {
							results.put(instruction.getId(), instr);
						}
					} finally {
						latch.countDown();
					}
				});
			}
			try {
				latch.await(Math.max(LAST_CHECK_MAX_WAIT_MS, expire - System.currentTimeMillis()),
						TimeUnit.MILLISECONDS);
			} catch ( InterruptedException e ) {
				// ignore and continue
			}
			pending = pending.stream().filter(i -> !results.containsKey(i.getId())).toList();
			currDelay += backOff;
			remaining = expire - System.currentTimeMillis();
		}

		return finishedOrTimedOut(instructions, results);
	}

	/**
	 * Get the finished form of instructions, or their original form with a
	 * timeout message for those that are not finished.
	 *
	 * @param instructions
	 *        the original instructions
	 * @param results
	 *        the finished instructions
	 * @return the instructions, in the same order
	 */
	private static List<NodeInstruction> finishedOrTimedOut(final List<NodeInstruction> instructions,
			final Map<Long, NodeInstruction> results) {
		var finalInstructions = new ArrayList<NodeInstruction>(instructions.size());
		for ( NodeInstruction instr : instructions ) {
			NodeInstruction updated = results.get(instr.getId());
			if ( updated != null ) {
				instr = updated;
			} else {
				instr = instr.clone();
				instr.getInstruction().setResultParameters(INSTRUCTION_EXEC_TIMEOUT_MESSAGE);
			}
			finalInstructions.add(instr);
		}
		return finalInstructions;
	}

	/**
	 * Set the length of time to delay checking for instruction execution
	 * results.
	 *
	 * @param executionResultDelay
	 *        the execution delay to set; defaults to
	 *        {@link #DEFAULT_EXECUTION_RESULT_DELAY} if {@code null} or not
	 *        positive
	 */
	public void setExecutionResultDelay(Duration executionResultDelay) {
		this.executionResultDelay = (executionResultDelay != null && executionResultDelay.isPositive()
				? executionResultDelay
				: DEFAULT_EXECUTION_RESULT_DELAY);
	}

	/**
	 * Set the maximum length of time allowed to wait for instruction results.
	 *
	 * @param executionResultMaxWait
	 *        the maximum time to set
	 */
	public void setExecutionResultMaxWait(Duration executionResultMaxWait) {
		this.executionResultMaxWait = executionResultMaxWait;
	}

}
