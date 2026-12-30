/* ==================================================================
 * DaoInstructionInputEndpointBizTests.java - 31/03/2024 6:33:41 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.inin.biz.impl.test;

import static java.time.Instant.now;
import static java.util.Arrays.asList;
import static java.util.Collections.singleton;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.util.MimeType;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.dao.UserMetadataDao;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserMetadataFilter;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.inin.biz.InstructionInputEndpointBiz;
import net.solarnetwork.central.inin.biz.RequestTransformService;
import net.solarnetwork.central.inin.biz.ResponseTransformService;
import net.solarnetwork.central.inin.biz.TransformConstants;
import net.solarnetwork.central.inin.biz.impl.DaoInstructionInputEndpointBiz;
import net.solarnetwork.central.inin.dao.EndpointConfigurationDao;
import net.solarnetwork.central.inin.dao.TransformConfigurationDao;
import net.solarnetwork.central.inin.domain.CentralInstructionInputUserEvents;
import net.solarnetwork.central.inin.domain.EndpointConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.RequestTransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.ResponseTransformConfiguration;
import net.solarnetwork.central.instructor.biz.InstructorBiz;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.InstructionStatus.InstructionState;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Test cases for the {@link DaoInstructionInputEndpointBiz} class.
 *
 * @author matt
 * @version 1.4
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoInstructionInputEndpointBizTests implements CentralInstructionInputUserEvents {

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private EndpointConfigurationDao endpointDao;

	@Mock
	private TransformConfigurationDao<RequestTransformConfiguration> requestTransformDao;

	@Mock
	private TransformConfigurationDao<ResponseTransformConfiguration> responseTransformDao;

	@Mock
	private UserMetadataDao userMetadataDao;

	@Mock
	private SecurityTokenDao securityTokenDao;

	@Mock
	private RequestTransformService requestXformService;

	@Mock
	private ResponseTransformService responseXformService;

	@Mock
	private UserEventAppenderBiz userEventAppender;

	@Mock
	private InstructorBiz instructor;

	@Captor
	private ArgumentCaptor<Map<String, ?>> paramsCaptor;

	@Captor
	private ArgumentCaptor<byte[]> dataCaptor;

	@Captor
	private ArgumentCaptor<InputStream> inputCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> logEventCaptor;

	@Captor
	private ArgumentCaptor<Iterable<NodeInstruction>> instructionsCaptor;

	@Captor
	private ArgumentCaptor<UserMetadataFilter> userMetadataFilterCaptor;

	@Captor
	private ArgumentCaptor<Long> nodeIdCaptor;

	private String requestXformServiceId;
	private String responseXformServiceId;
	private DaoInstructionInputEndpointBiz service;

	@BeforeEach
	public void setup() {
		requestXformServiceId = randomString();
		given(requestXformService.getId()).willReturn(requestXformServiceId);
		responseXformServiceId = randomString();
		given(responseXformService.getId()).willReturn(responseXformServiceId);
		service = new DaoInstructionInputEndpointBiz(InstantSource.system(),
				new SimpleAsyncTaskExecutor(), instructor, nodeOwnershipDao, endpointDao,
				requestTransformDao, responseTransformDao, userMetadataDao, securityTokenDao,
				singleton(requestXformService), singleton(responseXformService));
		service.setUserEventAppenderBiz(userEventAppender);
	}

	/**
	 * Give an endpoint a response transform, that supports any content type.
	 */
	private ResponseTransformConfiguration givenResponseTransform(EndpointConfiguration endpoint) {
		final var transform = new ResponseTransformConfiguration(endpoint.getUserId(), randomLong(),
				now(), randomString(), responseXformServiceId);
		endpoint.setResponseTransformId(transform.getTransformId());
		lenient().when(responseTransformDao.get(transform.id())).thenReturn(transform);
		lenient().when(responseXformService.supportsOutputType(any())).thenReturn(true);
		return transform;
	}

	@Test
	public void inputInstruction() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		final var transform = new RequestTransformConfiguration(userId, randomLong(), now(), "", "");
		transform.setServiceIdentifier(requestXformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), "");
		endpoint.setNodeIds(Set.of(nodeId));
		endpoint.setRequestTransformId(transform.getTransformId());
		givenResponseTransform(endpoint);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(requestTransformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(requestXformService.supportsInput(in, type)).willReturn(true);
		final NodeInstruction xformOutput = new NodeInstruction(randomString(), Instant.now(), nodeId);
		given(requestXformService.transformInput(eq(in), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// enqueue instruction
		final NodeInstruction queuedInstruction = xformOutput.clone();
		queuedInstruction.setId(randomLong());
		queuedInstruction.getInstruction().setState(InstructionState.Queuing);
		given(instructor.queueInstruction(eq(nodeId), same(xformOutput.getInstruction())))
				.willReturn(queuedInstruction);

		// WHEN
		Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		Collection<NodeInstruction> result = service.importInstructions(userId, endpoint.getEndpointId(),
				type, in, MediaType.APPLICATION_JSON, params);

		// THEN
		// @formatter:off
		then(requestXformService).should().transformInput(eq(in),  eq(type), eq(transform), paramsCaptor.capture());
		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Event published for instruction input")
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(REQ_TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(REQ_TRANSFORM_SERVICE_ID_DATA_KEY, requestXformServiceId)
					.as("Event data contains content type")
					.containsEntry(CONTENT_TYPE_DATA_KEY, type.toString())
					.containsEntry(PARAMETERS_DATA_KEY, params)
					.hasEntrySatisfying(INSTRUCTION_DATA_KEY, o -> {
						and.then(o)
							.asInstanceOf(map(String.class, Object.class))
							.as("Event data instruction has ID")
							.containsEntry("id", queuedInstruction.getId())
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, for input")
					.containsExactly(INSTRUCTION_TAG, ININ_TAG, INSTRUCTION_IMPORTED_TAG)
					;
			})
			;

		and.then(result)
			.as("Single result returned for queued instruction")
			.hasSize(1)
			.element(0)
			.isSameAs(queuedInstruction)
			;
		// @formatter:on
	}

	@Test
	public void inputInstruction_withUserMetadataPath() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		final var transform = new RequestTransformConfiguration(userId, randomLong(), now(), "", "");
		transform.setServiceIdentifier(requestXformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), "");
		endpoint.setNodeIds(Set.of(nodeId));
		endpoint.setRequestTransformId(transform.getTransformId());
		givenResponseTransform(endpoint);
		endpoint.setUserMetadataPath("/pm/foo");

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(requestTransformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// get metadata
		final String userMetaJson = """
				{"meta":"data"}
				""";
		given(userMetadataDao.jsonMetadataAtPath(any(), eq(endpoint.getUserMetadataPath())))
				.willReturn(userMetaJson);

		// transform input
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(requestXformService.supportsInput(in, type)).willReturn(true);
		final NodeInstruction xformOutput = new NodeInstruction(randomString(), Instant.now(), nodeId);
		given(requestXformService.transformInput(eq(in), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// enqueue instruction
		final NodeInstruction queuedInstruction = xformOutput.clone();
		queuedInstruction.setId(randomLong());
		queuedInstruction.getInstruction().setState(InstructionState.Queuing);
		given(instructor.queueInstruction(eq(nodeId), same(xformOutput.getInstruction())))
				.willReturn(queuedInstruction);

		// WHEN
		Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		Collection<NodeInstruction> result = service.importInstructions(userId, endpoint.getEndpointId(),
				type, in, MediaType.APPLICATION_JSON, params);

		// THEN
		// @formatter:off
		then(userMetadataDao).should()
			.jsonMetadataAtPath(userMetadataFilterCaptor.capture(), eq(endpoint.getUserMetadataPath()))
			;
		and.then(userMetadataFilterCaptor.getValue())
			.as("User ID used to find metadata")
			.returns(userId, from(UserMetadataFilter::getUserId))
			.as("No token ID available")
			.returns(null, from(UserMetadataFilter::getTokenId))
			;

		then(requestXformService).should().transformInput(eq(in),  eq(type), eq(transform), paramsCaptor.capture());
		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("User metadata provided")
			.containsEntry(TransformConstants.PARAM_USER_METADATA_JSON, userMetaJson)
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Event published for instruction input")
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(REQ_TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(REQ_TRANSFORM_SERVICE_ID_DATA_KEY, requestXformServiceId)
					.as("Event data contains content type")
					.containsEntry(CONTENT_TYPE_DATA_KEY, type.toString())
					.containsEntry(PARAMETERS_DATA_KEY, params)
					.hasEntrySatisfying(INSTRUCTION_DATA_KEY, o -> {
						and.then(o)
							.asInstanceOf(map(String.class, Object.class))
							.as("Event data instruction has ID")
							.containsEntry("id", queuedInstruction.getId())
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, for input")
					.containsExactly(INSTRUCTION_TAG, ININ_TAG, INSTRUCTION_IMPORTED_TAG)
					;
			})
			;

		and.then(result)
			.as("Single result returned for queued instruction")
			.hasSize(1)
			.element(0)
			.isSameAs(queuedInstruction)
			;
		// @formatter:on
	}

	@Test
	public void outputResult() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		final var transform = new ResponseTransformConfiguration(userId, randomLong(), now(), "", "");
		transform.setServiceIdentifier(responseXformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), "");
		endpoint.setNodeIds(singleton(nodeId));
		endpoint.setResponseTransformId(transform.getTransformId());

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(responseTransformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform instruction
		final MimeType type = MediaType.APPLICATION_JSON;
		given(responseXformService.supportsOutputType(type)).willReturn(true);

		final var instruction = new NodeInstruction(randomString(), Instant.now(), nodeId);
		instruction.setId(randomLong());
		instruction.getInstruction().setState(InstructionState.Queuing);

		// lookup instruction result
		final var finishedInstruction = instruction.clone();
		finishedInstruction.getInstruction().setState(InstructionState.Completed);
		finishedInstruction.getInstruction().setResultParameters(Map.of("all", "done"));
		given(instructor.getInstruction(instruction.getId())).willReturn(finishedInstruction);

		// WHEN
		final Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		final List<NodeInstruction> instructions = asList(instruction);
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		service.generateResponse(userId, endpoint.getEndpointId(), instructions, type, out, params);

		// THEN
		// @formatter:off
		final String response = "Hello, world.";
		then(responseXformService).should()
			.transformOutput(
					instructionsCaptor.capture(),
					eq(type),
					same(transform),
					paramsCaptor.capture(),
					assertArg((OutputStream _) -> {
						if (out.size() < 1 ) {
							out.write(response.getBytes(StandardCharsets.UTF_8));
						}
					}));


		and.then(instructionsCaptor.getValue())
			.as("Transform passed finished instruction")
			.hasSize(1)
			.element(0)
			.as("Finished instruction instance passed to transform")
			.isSameAs(finishedInstruction)
			;

		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Event published for instruction input")
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(RES_TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(RES_TRANSFORM_SERVICE_ID_DATA_KEY, responseXformServiceId)
					.as("Event data contains content type")
					.containsEntry(OUTPUT_TYPE_DATA_KEY, type.toString())
					.containsEntry(PARAMETERS_DATA_KEY, params)
					.hasEntrySatisfying(INSTRUCTION_DATA_KEY, o -> {
						and.then(o)
							.asInstanceOf(map(String.class, Object.class))
							.as("Event data instruction has ID")
							.containsEntry("id", finishedInstruction.getId())
							.as("Event data instruction state from finished instance")
							.containsEntry("state", finishedInstruction.getInstruction().getState().toString())
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, for input")
					.containsExactly(INSTRUCTION_TAG, ININ_TAG, INSTRUCTION_EXECUTED_TAG)
					;
			})
			;

		and.then(out.toString(StandardCharsets.UTF_8))
			.as("Response generated")
			.isEqualTo(response)
			;
		// @formatter:on
	}

	@Test
	public void outputResult_withUserMetadataPath() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		final var transform = new ResponseTransformConfiguration(userId, randomLong(), now(), "", "");
		transform.setServiceIdentifier(responseXformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), "");
		endpoint.setNodeIds(singleton(nodeId));
		endpoint.setResponseTransformId(transform.getTransformId());
		endpoint.setUserMetadataPath("/pm/foo");

		// get metadata
		final String userMetaJson = """
				{"meta":"data"}
				""";
		given(userMetadataDao.jsonMetadataAtPath(any(), eq(endpoint.getUserMetadataPath())))
				.willReturn(userMetaJson);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(responseTransformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform instruction
		final MimeType type = MediaType.APPLICATION_JSON;
		given(responseXformService.supportsOutputType(type)).willReturn(true);

		final var instruction = new NodeInstruction(randomString(), Instant.now(), nodeId);
		instruction.setId(randomLong());
		instruction.getInstruction().setState(InstructionState.Queuing);

		// lookup instruction result
		final var finishedInstruction = instruction.clone();
		finishedInstruction.getInstruction().setState(InstructionState.Completed);
		finishedInstruction.getInstruction().setResultParameters(Map.of("all", "done"));
		given(instructor.getInstruction(instruction.getId())).willReturn(finishedInstruction);

		// WHEN
		final Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		final List<NodeInstruction> instructions = asList(instruction);
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		service.generateResponse(userId, endpoint.getEndpointId(), instructions, type, out, params);

		// THEN
		// @formatter:off
		then(userMetadataDao).should()
			.jsonMetadataAtPath(userMetadataFilterCaptor.capture(), eq(endpoint.getUserMetadataPath()))
			;
		and.then(userMetadataFilterCaptor.getValue())
			.as("User ID used to find metadata")
			.returns(userId, from(UserMetadataFilter::getUserId))
			.as("No token ID available")
			.returns(null, from(UserMetadataFilter::getTokenId))
			;

		final String response = "Hello, world.";
		then(responseXformService).should()
			.transformOutput(
					instructionsCaptor.capture(),
					eq(type),
					same(transform),
					paramsCaptor.capture(),
					assertArg((OutputStream _) -> {
						if (out.size() < 1 ) {
							out.write(response.getBytes(StandardCharsets.UTF_8));
						}
					}));


		and.then(instructionsCaptor.getValue())
			.as("Transform passed finished instruction")
			.hasSize(1)
			.element(0)
			.as("Finished instruction instance passed to transform")
			.isSameAs(finishedInstruction)
			;

		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("User metadata provided")
			.containsEntry(TransformConstants.PARAM_USER_METADATA_JSON, userMetaJson)
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Event published for instruction input")
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(RES_TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(RES_TRANSFORM_SERVICE_ID_DATA_KEY, responseXformServiceId)
					.as("Event data contains content type")
					.containsEntry(OUTPUT_TYPE_DATA_KEY, type.toString())
					.containsEntry(PARAMETERS_DATA_KEY, params)
					.hasEntrySatisfying(INSTRUCTION_DATA_KEY, o -> {
						and.then(o)
							.asInstanceOf(map(String.class, Object.class))
							.as("Event data instruction has ID")
							.containsEntry("id", finishedInstruction.getId())
							.as("Event data instruction state from finished instance")
							.containsEntry("state", finishedInstruction.getInstruction().getState().toString())
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, for input")
					.containsExactly(INSTRUCTION_TAG, ININ_TAG, INSTRUCTION_EXECUTED_TAG)
					;
			})
			;

		and.then(out.toString(StandardCharsets.UTF_8))
			.as("Response generated")
			.isEqualTo(response)
			;
		// @formatter:on
	}

	@Test
	public void inputInstruction_withContentType() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		final var transform = new RequestTransformConfiguration(userId, randomLong(), now(), "", "");
		transform.setServiceIdentifier(requestXformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), "");
		endpoint.setNodeIds(Set.of(nodeId));
		endpoint.setRequestTransformId(transform.getTransformId());
		givenResponseTransform(endpoint);
		endpoint.setRequestContentType("foo/bar");

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(requestTransformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType reqType = MimeType.valueOf(endpoint.getRequestContentType());
		given(requestXformService.supportsInput(in, reqType)).willReturn(true);
		final NodeInstruction xformOutput = new NodeInstruction(randomString(), Instant.now(), nodeId);
		given(requestXformService.transformInput(eq(in), eq(reqType), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// enqueue instruction
		final NodeInstruction queuedInstruction = xformOutput.clone();
		queuedInstruction.setId(randomLong());
		queuedInstruction.getInstruction().setState(InstructionState.Queuing);
		given(instructor.queueInstruction(eq(nodeId), same(xformOutput.getInstruction())))
				.willReturn(queuedInstruction);

		// WHEN
		// post application/json type but use endpoint foo/bar type
		Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		Collection<NodeInstruction> result = service.importInstructions(userId, endpoint.getEndpointId(),
				MediaType.APPLICATION_JSON, in, MediaType.APPLICATION_JSON, params);

		// THEN
		// @formatter:off
		then(requestXformService).should().transformInput(eq(in),  eq(reqType), eq(transform), paramsCaptor.capture());
		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Event published for instruction input")
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(REQ_TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(REQ_TRANSFORM_SERVICE_ID_DATA_KEY, requestXformServiceId)
					.as("Event data contains content type")
					.containsEntry(CONTENT_TYPE_DATA_KEY, reqType.toString())
					.containsEntry(PARAMETERS_DATA_KEY, params)
					.hasEntrySatisfying(INSTRUCTION_DATA_KEY, o -> {
						and.then(o)
							.asInstanceOf(map(String.class, Object.class))
							.as("Event data instruction has ID")
							.containsEntry("id", queuedInstruction.getId())
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, for input")
					.containsExactly(INSTRUCTION_TAG, ININ_TAG, INSTRUCTION_IMPORTED_TAG)
					;
			})
			;

		and.then(result)
			.as("Single result returned for queued instruction")
			.hasSize(1)
			.element(0)
			.isSameAs(queuedInstruction)
			;
		// @formatter:on
	}

	@Test
	public void outputResult_withContentType() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();

		final var transform = new ResponseTransformConfiguration(userId, randomLong(), now(), "", "");
		transform.setServiceIdentifier(responseXformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), "");
		endpoint.setNodeIds(singleton(nodeId));
		endpoint.setResponseTransformId(transform.getTransformId());
		endpoint.setResponseContentType("bim/bam");

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(responseTransformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform instruction
		final MimeType type = MimeType.valueOf(endpoint.getResponseContentType());
		given(responseXformService.supportsOutputType(type)).willReturn(true);

		final var instruction = new NodeInstruction(randomString(), Instant.now(), nodeId);
		instruction.setId(randomLong());
		instruction.getInstruction().setState(InstructionState.Queuing);

		// lookup instruction result
		final var finishedInstruction = instruction.clone();
		finishedInstruction.getInstruction().setState(InstructionState.Completed);
		finishedInstruction.getInstruction().setResultParameters(Map.of("all", "done"));
		given(instructor.getInstruction(instruction.getId())).willReturn(finishedInstruction);

		// WHEN
		final Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		final List<NodeInstruction> instructions = asList(instruction);
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		// post application/json type but use endpoint bim/bam type
		service.generateResponse(userId, endpoint.getEndpointId(), instructions,
				MediaType.APPLICATION_JSON, out, params);

		// THEN
		// @formatter:off
		final String response = "Hello, world.";
		then(responseXformService).should()
			.transformOutput(
					instructionsCaptor.capture(),
					eq(type),
					same(transform),
					paramsCaptor.capture(),
					assertArg((OutputStream _) -> {
						if (out.size() < 1 ) {
							out.write(response.getBytes(StandardCharsets.UTF_8));
						}
					}));


		and.then(instructionsCaptor.getValue())
			.as("Transform passed finished instruction")
			.hasSize(1)
			.element(0)
			.as("Finished instruction instance passed to transform")
			.isSameAs(finishedInstruction)
			;

		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Event published for instruction input")
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(RES_TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(RES_TRANSFORM_SERVICE_ID_DATA_KEY, responseXformServiceId)
					.as("Event data contains content type")
					.containsEntry(OUTPUT_TYPE_DATA_KEY, type.toString())
					.containsEntry(PARAMETERS_DATA_KEY, params)
					.hasEntrySatisfying(INSTRUCTION_DATA_KEY, o -> {
						and.then(o)
							.asInstanceOf(map(String.class, Object.class))
							.as("Event data instruction has ID")
							.containsEntry("id", finishedInstruction.getId())
							.as("Event data instruction state from finished instance")
							.containsEntry("state", finishedInstruction.getInstruction().getState().toString())
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, for input")
					.containsExactly(INSTRUCTION_TAG, ININ_TAG, INSTRUCTION_EXECUTED_TAG)
					;
			})
			;

		and.then(out.toString(StandardCharsets.UTF_8))
			.as("Response generated")
			.isEqualTo(response)
			;
		// @formatter:on
	}

	private EndpointConfiguration givenResponseEndpoint(int maxExecutionSeconds) {
		final Long userId = randomLong();

		final var transform = new ResponseTransformConfiguration(userId, randomLong(), now(), "", "");
		transform.setServiceIdentifier(responseXformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), "");
		endpoint.setResponseTransformId(transform.getTransformId());
		endpoint.setMaxExecutionSeconds(maxExecutionSeconds);

		given(endpointDao.get(endpoint.getId())).willReturn(endpoint);
		given(responseTransformDao.get(transform.getId())).willReturn(transform);
		given(responseXformService.supportsOutputType(MediaType.APPLICATION_JSON)).willReturn(true);

		return endpoint;
	}

	private static NodeInstruction instruction(Long id, Long nodeId, InstructionState state,
			Map<String, Object> resultParameters) {
		final var result = new NodeInstruction("Test", now(), nodeId);
		result.setId(id);
		result.getInstruction().setState(state);
		result.getInstruction().setResultParameters(resultParameters);
		return result;
	}

	private void generateResponse(EndpointConfiguration endpoint, List<NodeInstruction> instructions)
			throws IOException {
		service.generateResponse(endpoint.getUserId(), endpoint.getEndpointId(), instructions,
				MediaType.APPLICATION_JSON, new ByteArrayOutputStream(), null);
	}

	private List<NodeInstruction> thenInstructionsTransformed() throws IOException {
		then(responseXformService).should().transformOutput(instructionsCaptor.capture(), any(), any(),
				any(), any());
		return StreamSupport.stream(instructionsCaptor.getValue().spliterator(), false).toList();
	}

	@Test
	public void outputResult_nodesFinishAtDifferentTimes() throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenResponseEndpoint(3);
		final NodeInstruction queued1 = instruction(randomLong(), randomLong(), InstructionState.Queued,
				null);
		final NodeInstruction queued2 = instruction(randomLong(), randomLong(), InstructionState.Queued,
				null);
		final NodeInstruction finished1 = instruction(queued1.getId(), queued1.getNodeId(),
				InstructionState.Completed, Map.of("a", 1));
		final NodeInstruction finished2 = instruction(queued2.getId(), queued2.getNodeId(),
				InstructionState.Declined, Map.of("b", 2));

		// the second instruction finishes some checks after the first
		given(instructor.getInstruction(queued1.getId())).willReturn(finished1);
		given(instructor.getInstruction(queued2.getId())).willReturn(queued2, queued2, finished2);

		service.setExecutionResultDelay(Duration.ofMillis(10));

		// WHEN
		final long start = System.nanoTime();
		generateResponse(endpoint, List.of(queued1, queued2));
		final Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

		// THEN
		// @formatter:off
		and.then(thenInstructionsTransformed())
			.as("Finished instructions passed to transform, in order")
			.satisfiesExactly(
					i -> and.then(i).isSameAs(finished1),
					i -> and.then(i).isSameAs(finished2))
			;
		and.then(elapsed)
			.as("Response generated as soon as all instructions are finished")
			.isLessThan(Duration.ofSeconds(2))
			;
		// @formatter:on
	}

	@Test
	public void outputResult_finished_seenWhenTimeIsUp() throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenResponseEndpoint(1);
		final NodeInstruction queued = instruction(randomLong(), randomLong(), InstructionState.Queued,
				null);
		final NodeInstruction finished = instruction(queued.getId(), queued.getNodeId(),
				InstructionState.Completed, Map.of("a", 1));
		given(instructor.getInstruction(queued.getId())).willReturn(finished);

		// WHEN
		generateResponse(endpoint, List.of(queued));

		// THEN
		// @formatter:off
		and.then(thenInstructionsTransformed())
			.as("Finished instruction passed to transform")
			.satisfiesExactly(i -> and.then(i).isSameAs(finished))
			;
		// @formatter:on
	}

	@Test
	public void outputResult_timeout() throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenResponseEndpoint(1);
		final NodeInstruction queued = instruction(randomLong(), randomLong(), InstructionState.Queued,
				null);
		given(instructor.getInstruction(queued.getId())).willReturn(queued);

		// the next check for a result is long after the time allowed
		service.setExecutionResultDelay(Duration.ofSeconds(4));

		// WHEN
		final long start = System.nanoTime();
		generateResponse(endpoint, List.of(queued));
		final Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

		// THEN
		// @formatter:off
		and.then(thenInstructionsTransformed())
			.as("Instruction passed to transform")
			.hasSize(1)
			.element(0)
			.as("Is the queued instruction")
			.returns(queued.getId(), from(NodeInstruction::getId))
			.extracting(NodeInstruction::getInstruction)
			.returns(InstructionState.Queued, from(Instruction::getState))
			.as("Result parameters have timeout message")
			.returns(Map.of("message", "Timeout waiting for instruction result."),
					from(Instruction::getResultParameters))
			;
		and.then(elapsed)
			.as("Wait ends when the time is up")
			.isBetween(Duration.ofSeconds(1), Duration.ofSeconds(3))
			;

		then(userEventAppender).should().addEvent(eq(endpoint.getUserId()), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Event published for timeout")
			.returns("Timeout waiting for instruction [%d] to complete.".formatted(queued.getId()),
					from(LogEventInfo::getMessage))
			.returns(new String[] {INSTRUCTION_TAG, ININ_TAG, ERROR_TAG}, from(LogEventInfo::getTags))
			;
		// @formatter:on
	}

	private static final String TOKEN_ID = "test-token";

	private static SecurityToken token(Long userId, @Nullable SecurityPolicy policy) {
		return new AuthenticatedToken(new User(TOKEN_ID, "", List.of()), SecurityTokenType.User, userId,
				policy);
	}

	private static SecurityPolicy nodePolicy(Long... nodeIds) {
		return BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeIds)).build();
	}

	private static SecurityPolicy metadataPolicy(String... paths) {
		return BasicSecurityPolicy.builder().withUserMetadataPaths(Set.of(paths)).build();
	}

	/**
	 * Create an endpoint that was saved with a token.
	 */
	private EndpointConfiguration givenEndpointWithToken(Long userId) {
		final EndpointConfiguration endpoint = givenEndpoint(userId);
		endpoint.setTokenId(TOKEN_ID);
		return endpoint;
	}

	/**
	 * Create an endpoint that was not saved with a token.
	 */
	private EndpointConfiguration givenEndpoint(Long userId) {
		final var transform = new RequestTransformConfiguration(userId, randomLong(), now(),
				randomString(), requestXformServiceId);
		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setRequestTransformId(transform.getTransformId());
		givenResponseTransform(endpoint);
		given(endpointDao.get(endpoint.id())).willReturn(endpoint);
		lenient().when(requestTransformDao.get(transform.id())).thenReturn(transform);
		lenient().when(requestXformService.supportsInput(any(), any())).thenReturn(true);
		return endpoint;
	}

	private void givenNodes(Long userId, Long... nodeIds) {
		for ( Long nodeId : nodeIds ) {
			lenient().when(nodeOwnershipDao.ownershipForNodeId(nodeId)).thenReturn(
					new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false, false));
		}
	}

	private void givenTransformOutput(Long... nodeIds) throws IOException {
		lenient().when(requestXformService.transformInput(any(), any(), any(), any())).thenReturn(
				Arrays.stream(nodeIds).map(id -> new NodeInstruction("Test", now(), id)).toList());
		lenient().when(instructor.queueInstruction(any(), any()))
				.thenAnswer(invocation -> new NodeInstruction("Test", now(), invocation.getArgument(0)));
	}

	private List<NodeInstruction> importWithToken(EndpointConfiguration endpoint) throws IOException {
		return importInstructions(endpoint, null);
	}

	private List<NodeInstruction> importInstructions(EndpointConfiguration endpoint,
			@Nullable Map<String, String> parameters) throws IOException {
		return service.importInstructions(endpoint.getUserId(), endpoint.getEndpointId(),
				MediaType.APPLICATION_JSON, new ByteArrayInputStream(new byte[] { 1 }),
				MediaType.APPLICATION_JSON, parameters);
	}

	private void thenImportDenied(EndpointConfiguration endpoint) {
		thenImportDenied(endpoint, null);
	}

	/**
	 * Verify a post is denied, without giving any instruction.
	 */
	private void thenImportDenied(EndpointConfiguration endpoint,
			@Nullable Map<String, String> parameters) {
		// @formatter:off
		and.thenThrownBy(() -> importInstructions(endpoint, parameters))
			.as("Denied")
			.asInstanceOf(type(AuthorizationException.class))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.extracting(AuthorizationException::getMessage, STRING)
			.as("Token not disclosed to the client")
			.doesNotContain(TOKEN_ID)
			;

		then(instructor).shouldHaveNoInteractions();

		then(userEventAppender).should().addEvent(eq(endpoint.getUserId()), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Error event added for the user")
			.returns(new String[] {INSTRUCTION_TAG, ININ_TAG, ERROR_TAG}, from(LogEventInfo::getTags))
			.extracting(LogEventInfo::getMessage, STRING)
			.as("Event names the token")
			.contains(TOKEN_ID)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void token_allowed(boolean restricted) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		given(securityTokenDao.securityTokenForId(TOKEN_ID))
				.willReturn(token(userId, restricted ? nodePolicy(1L, 2L) : null));
		givenNodes(userId, 1L, 2L);
		givenTransformOutput(1L, 2L);

		// WHEN
		final List<NodeInstruction> result = importWithToken(endpoint);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Instructions for nodes that the policy allows queued")
			.extracting(NodeInstruction::getNodeId)
			.containsExactly(1L, 2L)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void token_nodeOutsidePolicy(boolean endpointNodes) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(token(userId, nodePolicy(1L)));
		givenNodes(userId, 1L, 2L);
		if ( endpointNodes ) {
			endpoint.setNodeIds(Set.of(1L, 2L));
			givenTransformOutput(1L);
		} else {
			givenTransformOutput(1L, 2L);
		}

		// THEN
		thenImportDenied(endpoint);
	}

	@Test
	public void token_nodeOfParameterOutsidePolicy() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(token(userId, nodePolicy(1L)));
		givenNodes(userId, 1L, 2L);
		givenTransformOutput(1L);

		// THEN
		thenImportDenied(endpoint, Map.of(InstructionInputEndpointBiz.PARAM_NODE_IDS, "1,2"));
	}

	/** Kinds of tokens that do not allow anything. */
	private enum BadToken {
		/** Deleted or disabled. */
		NotActive,
		Expired,
		OtherUser,
		DataToken;
	}

	private static @Nullable SecurityToken badToken(BadToken kind, Long userId) {
		return switch (kind) {
			case NotActive -> null;
			case Expired -> token(userId,
					BasicSecurityPolicy.builder().withNotAfter(Instant.now().minusSeconds(1)).build());
			case OtherUser -> token(randomLong(), null);
			case DataToken -> new AuthenticatedToken(new User(TOKEN_ID, "", List.of()),
					SecurityTokenType.ReadNodeData, userId, null);
		};
	}

	@ParameterizedTest
	@EnumSource(BadToken.class)
	public void token_notValid(BadToken kind) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		endpoint.setUserMetadataPath("/pm/foo");
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(badToken(kind, userId));
		givenNodes(userId, 1L);
		givenTransformOutput(1L);

		// THEN
		thenImportDenied(endpoint);
		then(requestXformService).should(never()).transformInput(any(), any(), any(), any());
		then(userMetadataDao).shouldHaveNoInteractions();
	}

	@Test
	public void token_userMetadataPathOutsidePolicy() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		endpoint.setUserMetadataPath("/pm/foo");
		given(securityTokenDao.securityTokenForId(TOKEN_ID))
				.willReturn(token(userId, metadataPolicy("/pm/bar/**")));
		givenNodes(userId, 1L);
		givenTransformOutput(1L);

		// THEN
		thenImportDenied(endpoint);
		then(requestXformService).should(never()).transformInput(any(), any(), any(), any());
		then(userMetadataDao).shouldHaveNoInteractions();
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void token_userMetadata(boolean restricted) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		endpoint.setUserMetadataPath("/pm/foo");
		given(securityTokenDao.securityTokenForId(TOKEN_ID))
				.willReturn(token(userId, restricted ? metadataPolicy("/pm/foo/a") : nodePolicy(1L)));
		givenNodes(userId, 1L);
		givenTransformOutput(1L);

		// WHEN
		importWithToken(endpoint);

		// THEN
		// @formatter:off
		then(userMetadataDao).should().jsonMetadataAtPath(userMetadataFilterCaptor.capture(),
				eq("/pm/foo"));
		and.then(userMetadataFilterCaptor.getValue())
			.as("Metadata of the account")
			.returns(userId, from(UserMetadataFilter::getUserId))
			.as("Restricted to the policy of the token, if that has metadata paths")
			.returns(restricted ? TOKEN_ID : null, from(UserMetadataFilter::getTokenId))
			;
		// @formatter:on
	}

	/**
	 * Create an endpoint that was saved with a token, for generating a response
	 * with user metadata.
	 */
	private EndpointConfiguration givenResponseEndpointWithToken() {
		final EndpointConfiguration endpoint = givenResponseEndpoint(1);
		endpoint.setTokenId(TOKEN_ID);
		endpoint.setUserMetadataPath("/pm/foo");
		return endpoint;
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void outputResult_token_userMetadata(boolean restricted) throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenResponseEndpointWithToken();
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(
				token(endpoint.getUserId(), restricted ? metadataPolicy("/pm/foo/a") : nodePolicy(1L)));

		// WHEN
		generateResponse(endpoint, List.of());

		// THEN
		// @formatter:off
		then(userMetadataDao).should().jsonMetadataAtPath(userMetadataFilterCaptor.capture(),
				eq("/pm/foo"));
		and.then(userMetadataFilterCaptor.getValue())
			.as("Restricted to the policy of the token, if that has metadata paths")
			.returns(restricted ? TOKEN_ID : null, from(UserMetadataFilter::getTokenId))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource(BadToken.class)
	public void outputResult_token_notValid(BadToken kind) throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenResponseEndpointWithToken();
		given(securityTokenDao.securityTokenForId(TOKEN_ID))
				.willReturn(badToken(kind, endpoint.getUserId()));

		// THEN
		// @formatter:off
		and.thenThrownBy(() -> generateResponse(endpoint, List.of()))
			.as("Denied")
			.asInstanceOf(type(AuthorizationException.class))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			;
		// @formatter:on
		then(userMetadataDao).shouldHaveNoInteractions();
		then(responseXformService).should(never()).transformOutput(any(), any(), any(), any(), any());
	}

	/** Problems that prevent an endpoint from generating a response. */
	private enum BadResponse {
		/** The endpoint has no transform, because it was deleted. */
		NoTransform,

		/** The transform does not exist. */
		UnknownTransform,

		/** The service of the transform does not exist. */
		UnknownService,

		/** The response content type of the endpoint is not valid. */
		InvalidType,

		/** The service does not support the response content type. */
		UnsupportedType;
	}

	@ParameterizedTest
	@EnumSource(BadResponse.class)
	public void inputInstruction_noResponsePossible(BadResponse kind) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		endpoint.setTokenId(null);
		givenNodes(userId, 1L);
		givenTransformOutput(1L);

		switch (kind) {
			case NoTransform -> endpoint.setResponseTransformId(null);
			case UnknownTransform -> endpoint.setResponseTransformId(randomLong());
			case UnknownService -> givenResponseTransform(endpoint).setServiceIdentifier("unknown");
			case InvalidType -> endpoint.setResponseContentType("json");
			case UnsupportedType -> given(
					responseXformService.supportsOutputType(MediaType.APPLICATION_JSON))
							.willReturn(false);
		}

		// THEN
		// @formatter:off
		and.thenThrownBy(() -> importWithToken(endpoint))
			.as("Refused, as no response can be generated")
			.isInstanceOf(switch (kind) {
				case UnknownTransform, UnknownService -> AuthorizationException.class;
				default -> IllegalArgumentException.class;
			})
			;
		// @formatter:on
		then(instructor).shouldHaveNoInteractions();
		then(requestXformService).should(never()).transformInput(any(), any(), any(), any());
	}

	@Test
	public void inputInstruction_responseContentType() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		endpoint.setTokenId(null);
		endpoint.setResponseContentType("foo/bar");
		givenNodes(userId, 1L);
		givenTransformOutput(1L);

		// WHEN
		final List<NodeInstruction> result = importWithToken(endpoint);

		// THEN
		// @formatter:off
		then(responseXformService).should().supportsOutputType(MimeType.valueOf("foo/bar"));
		then(responseXformService).should(never()).supportsOutputType(MediaType.APPLICATION_JSON);
		and.then(result)
			.as("Instruction queued")
			.hasSize(1)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(nullValues = "-", value = { "-, application/json", "'', application/json",
			"text/xml, text/xml", "text/plain;charset=UTF-8, text/plain;charset=UTF-8" })
	public void responseContentType(@Nullable String endpointType, String expected) {
		// GIVEN
		final EndpointConfiguration endpoint = new EndpointConfiguration(randomLong(), UUID.randomUUID(),
				now(), randomString());
		endpoint.setResponseContentType(endpointType);
		given(endpointDao.get(endpoint.id())).willReturn(endpoint);

		// WHEN
		final MimeType result = service.responseContentType(endpoint.getUserId(),
				endpoint.getEndpointId(), MediaType.APPLICATION_JSON);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Type of the endpoint used if available, otherwise the requested one")
			.isEqualTo(MimeType.valueOf(expected))
			;
		// @formatter:on
	}

	@Test
	public void responseContentType_unknownEndpoint() {
		// @formatter:off
		and.thenThrownBy(() -> service.responseContentType(randomLong(), UUID.randomUUID(),
				MediaType.APPLICATION_JSON))
			.as("Unknown endpoint refused")
			.isInstanceOf(AuthorizationException.class)
			.extracting(e -> ((AuthorizationException) e).getReason())
			.isEqualTo(AuthorizationException.Reason.UNKNOWN_OBJECT)
			;
		// @formatter:on
	}

	@Test
	public void inputInstruction_contentTypeNotSupported() throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenEndpoint(randomLong());
		given(requestXformService.supportsInput(any(), eq(MediaType.APPLICATION_JSON)))
				.willReturn(false);
		final String expected = "Transform service %s does not support input type application/json."
				.formatted(requestXformServiceId);

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> importInstructions(endpoint, null))
			.as("Content type refused")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage(expected)
			;

		// THEN
		then(instructor).shouldHaveNoInteractions();
		then(userEventAppender).should().addEvent(eq(endpoint.getUserId()), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Error event added for the user")
			.returns(new String[] {INSTRUCTION_TAG, ININ_TAG, ERROR_TAG}, from(LogEventInfo::getTags))
			.returns(expected, from(LogEventInfo::getMessage))
			;
		// @formatter:on
	}

	private static List<Arguments> inputNodeIds() {
		// @formatter:off
		return List.of(
				  arguments("transform", null, null, asList(1L, 2L), List.of(1L, 2L))
				, arguments("transform, blank parameter", null, " ", asList(1L, 2L), List.of(1L, 2L))
				, arguments("endpoint", Set.of(3L), null, asList(1L), List.of(3L))
				, arguments("endpoint, not parameter", Set.of(3L), "4,5", asList(1L), List.of(3L))
				, arguments("endpoint, invalid parameter", Set.of(3L), "a", asList(1L), List.of(3L))
				, arguments("parameter, not transform", null, "4,5", asList(1L), List.of(4L, 5L))
				, arguments("parameter, without nodes in endpoint", Set.of(), "4,5", asList(1L),
						List.of(4L, 5L))
				, arguments("parameter, transform gives none", null, "4,5", asList((Long) null),
						List.of(4L, 5L))
				, arguments("parameter, one node", null, "4", asList((Long) null), List.of(4L))
				, arguments("parameter, with spaces and a duplicate", null, " 4 , 5,4 ", asList(1L),
						List.of(4L, 5L))
				, arguments("parameter, many instructions", null, "4,5", asList(1L, 2L),
						List.of(4L, 5L, 4L, 5L))
				);
		// @formatter:on
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("inputNodeIds")
	public void inputInstruction_nodeIds(String description, @Nullable Set<Long> endpointNodeIds,
			@Nullable String parameter, List<@Nullable Long> transformNodeIds, List<Long> expected)
			throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenEndpoint(randomLong());
		endpoint.setNodeIds(endpointNodeIds);
		givenNodes(endpoint.getUserId(), 1L, 2L, 3L, 4L, 5L);
		givenTransformOutput(transformNodeIds.toArray(Long[]::new));

		// WHEN
		final List<NodeInstruction> result = importInstructions(endpoint,
				parameter != null ? Map.of(InstructionInputEndpointBiz.PARAM_NODE_IDS, parameter)
						: null);

		// THEN
		then(instructor).should(times(expected.size())).queueInstruction(nodeIdCaptor.capture(), any());
		// @formatter:off
		and.then(nodeIdCaptor.getAllValues())
			.as("Instructions given to nodes of %s", description)
			.isEqualTo(expected)
			;
		and.then(result)
			.as("Instructions for nodes of %s returned", description)
			.extracting(NodeInstruction::getNodeId)
			.isEqualTo(expected)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "a", "4,a", "4,,5", "4 5", "4.5", "4;5", "*" })
	public void inputInstruction_nodeIds_notValid(String parameter) throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenEndpoint(randomLong());
		givenNodes(endpoint.getUserId(), 1L, 4L, 5L);
		givenTransformOutput(1L);

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> importInstructions(endpoint,
				Map.of(InstructionInputEndpointBiz.PARAM_NODE_IDS, parameter)))
			.as("Refused, instead of giving the instruction to other nodes than asked for")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining(InstructionInputEndpointBiz.PARAM_NODE_IDS)
			;

		// THEN
		then(instructor).shouldHaveNoInteractions();
		then(userEventAppender).should().addEvent(eq(endpoint.getUserId()), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.as("Error event added for the user")
			.returns(new String[] {INSTRUCTION_TAG, ININ_TAG, ERROR_TAG}, from(LogEventInfo::getTags))
			.extracting(LogEventInfo::getMessage, STRING)
			.as("Event names the parameter")
			.contains(InstructionInputEndpointBiz.PARAM_NODE_IDS)
			;
		// @formatter:on
	}

	@Test
	public void inputInstruction_nodeIds_otherAccount() throws IOException {
		// GIVEN
		final EndpointConfiguration endpoint = givenEndpoint(randomLong());
		givenNodes(endpoint.getUserId(), 1L, 4L);
		givenNodes(randomLong(), 5L);
		givenTransformOutput(1L);

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> importInstructions(endpoint,
				Map.of(InstructionInputEndpointBiz.PARAM_NODE_IDS, "4,5")))
			.as("Node of another account denied")
			.asInstanceOf(type(AuthorizationException.class))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.returns(5L, from(AuthorizationException::getId))
			;
		// @formatter:on

		// THEN
		then(instructor).shouldHaveNoInteractions();
	}

}
