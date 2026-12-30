/* ==================================================================
 * DaoUserInstructionInputBizTests.java - 24/09/2026 11:04:37 am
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

package net.solarnetwork.central.user.inin.biz.impl.test;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.Instant.now;
import static java.util.Arrays.asList;
import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.domain.InstructionStatus.InstructionState.Completed;
import static net.solarnetwork.domain.InstructionStatus.InstructionState.Declined;
import static net.solarnetwork.domain.InstructionStatus.InstructionState.Unknown;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.tuple;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.lenient;
import static org.springframework.util.MimeTypeUtils.APPLICATION_JSON;
import static org.springframework.util.MimeTypeUtils.APPLICATION_JSON_VALUE;
import static org.springframework.util.MimeTypeUtils.APPLICATION_OCTET_STREAM;
import static org.springframework.util.MimeTypeUtils.APPLICATION_XML;
import static org.springframework.util.MimeTypeUtils.TEXT_PLAIN;
import static org.springframework.util.MimeTypeUtils.TEXT_PLAIN_VALUE;
import static org.springframework.util.MimeTypeUtils.TEXT_XML;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.assertj.core.groups.Tuple;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.util.MimeType;
import org.springframework.validation.FieldError;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.dao.UserMetadataDao;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserMetadataFilter;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.inin.biz.InstructionInputEndpointBiz;
import net.solarnetwork.central.inin.biz.RequestTransformService;
import net.solarnetwork.central.inin.biz.ResponseTransformService;
import net.solarnetwork.central.inin.biz.TransformConstants;
import net.solarnetwork.central.inin.dao.BasicFilter;
import net.solarnetwork.central.inin.dao.CredentialConfigurationDao;
import net.solarnetwork.central.inin.dao.EndpointAuthConfigurationDao;
import net.solarnetwork.central.inin.dao.EndpointConfigurationDao;
import net.solarnetwork.central.inin.dao.TransformConfigurationDao;
import net.solarnetwork.central.inin.domain.CredentialConfiguration;
import net.solarnetwork.central.inin.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.inin.domain.EndpointConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.RequestTransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.ResponseTransformConfiguration;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.inin.biz.impl.DaoUserInstructionInputBiz;
import net.solarnetwork.central.user.inin.domain.CredentialConfigurationInput;
import net.solarnetwork.central.user.inin.domain.EndpointConfigurationInput;
import net.solarnetwork.central.user.inin.domain.TransformInstructionResults;
import net.solarnetwork.central.user.inin.domain.TransformOutput;
import net.solarnetwork.domain.InstructionStatus.InstructionState;
import net.solarnetwork.service.PasswordEncoder;

/**
 * Test cases for the {@link DaoUserInstructionInputBiz} class.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserInstructionInputBizTests {

	@Mock
	private CredentialConfigurationDao credentialDao;

	@Mock
	private TransformConfigurationDao<RequestTransformConfiguration> requestTransformDao;

	@Mock
	private TransformConfigurationDao<ResponseTransformConfiguration> responseTransformDao;

	@Mock
	private EndpointConfigurationDao endpointDao;

	@Mock
	private EndpointAuthConfigurationDao endpointAuthDao;

	@Mock
	private UserMetadataDao userMetadataDao;

	@Mock
	private RequestTransformService requestTransformService;

	@Mock
	private ResponseTransformService responseTransformService;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Captor
	private ArgumentCaptor<BasicFilter> filterCaptor;

	@Captor
	private ArgumentCaptor<CredentialConfiguration> credentialCaptor;

	@Captor
	private ArgumentCaptor<EndpointConfiguration> endpointCaptor;

	@Captor
	private ArgumentCaptor<UserMetadataFilter> userMetadataFilterCaptor;

	private DaoUserInstructionInputBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoUserInstructionInputBiz(credentialDao, requestTransformDao, responseTransformDao,
				endpointDao, endpointAuthDao, userMetadataDao, Set.of(requestTransformService),
				Set.of(responseTransformService));
		biz.setPasswordEncoder(passwordEncoder);
	}

	private static void thenUnknownObject(ThrowingCallable action) {
		// @formatter:off
		and.thenThrownBy(action)
			.as("Object that does not exist is refused")
			.asInstanceOf(type(AuthorizationException.class))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		// @formatter:on
	}

	private static EndpointConfigurationInput endpointInput() {
		final EndpointConfigurationInput input = new EndpointConfigurationInput();
		input.setName(randomString());
		input.setRequestTransformId(randomLong());
		input.setResponseTransformId(randomLong());
		return input;
	}

	@Test
	public void endpointConfigurationSave_create() {
		// GIVEN
		final Long userId = randomLong();
		final UserUuidPK pk = new UserUuidPK(userId, randomUUID());
		final EndpointConfiguration conf = new EndpointConfiguration(pk, now(), randomString());

		given(endpointDao.save(any(EndpointConfiguration.class))).willReturn(pk);
		given(endpointDao.get(pk)).willReturn(conf);

		// WHEN
		EndpointConfiguration result = biz.saveConfiguration(UserUuidPK.unassignedUuidKey(userId),
				endpointInput());

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			;
		// @formatter:on
	}

	@Test
	public void endpointConfigurationSave_update() {
		// GIVEN
		final UserUuidPK pk = new UserUuidPK(randomLong(), randomUUID());
		final EndpointConfiguration conf = new EndpointConfiguration(pk, now(), randomString());

		given(endpointDao.get(pk)).willReturn(conf);
		given(endpointDao.save(any(EndpointConfiguration.class))).willReturn(pk);

		final EndpointConfigurationInput input = endpointInput();

		// WHEN
		EndpointConfiguration result = biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		then(endpointDao).should().save(endpointCaptor.capture());

		and.then(endpointCaptor.getValue())
			.as("Given ID saved")
			.returns(pk, from(EndpointConfiguration::getId))
			.as("Name from input")
			.returns(input.getName(), from(EndpointConfiguration::getName))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			;
		// @formatter:on
	}

	@Test
	public void endpointConfigurationSave_update_unknown() {
		// GIVEN
		final UserUuidPK pk = new UserUuidPK(randomLong(), randomUUID());

		given(endpointDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.saveConfiguration(pk, endpointInput()));

		// THEN
		then(endpointDao).should(never()).save(any());
	}

	@Test
	public void credentialConfigurationEnable() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		given(credentialDao.get(pk)).willReturn(new CredentialConfiguration(pk, now(), randomString()));

		// WHEN
		biz.enableConfiguration(pk, true, CredentialConfiguration.class);

		// THEN
		// @formatter:off
		then(credentialDao).should().updateEnabledStatus(eq(pk.getUserId()), filterCaptor.capture(),
				eq(true));

		and.then(filterCaptor.getValue())
			.as("Given credential enabled")
			.returns(pk.getEntityId(), from(BasicFilter::getCredentialId))
			;
		// @formatter:on
	}

	@Test
	public void credentialConfigurationEnable_all() {
		// GIVEN
		final Long userId = randomLong();

		// WHEN
		biz.enableConfiguration(UserLongCompositePK.unassignedEntityIdKey(userId), true,
				CredentialConfiguration.class);

		// THEN
		// @formatter:off
		then(credentialDao).should().updateEnabledStatus(eq(userId), filterCaptor.capture(), eq(true));

		and.then(filterCaptor.getValue())
			.as("No credential given, so all are enabled")
			.returns(false, from(BasicFilter::hasCredentialCriteria))
			;
		// @formatter:on
	}

	@Test
	public void credentialConfigurationEnable_unknown() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		given(credentialDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.enableConfiguration(pk, true, CredentialConfiguration.class));

		// THEN
		then(credentialDao).should(never()).updateEnabledStatus(any(), any(), anyBoolean());
	}

	@Test
	public void endpointConfigurationEnable_unknown() {
		// GIVEN
		final UserUuidPK pk = new UserUuidPK(randomLong(), randomUUID());

		given(endpointDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.enableConfiguration(pk, true, EndpointConfiguration.class));

		// THEN
		then(endpointDao).should(never()).updateEnabledStatus(any(), any(), anyBoolean());
	}

	@Test
	public void endpointAuthConfigurationEnable_unknown() {
		// GIVEN
		final UserUuidLongCompositePK pk = new UserUuidLongCompositePK(randomLong(), randomUUID(),
				randomLong());

		given(endpointAuthDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.enableConfiguration(pk, true, EndpointAuthConfiguration.class));

		// THEN
		then(endpointAuthDao).should(never()).updateEnabledStatus(any(), any(), anyBoolean());
	}

	@SuppressWarnings("unchecked")
	@Test
	public void previewTransform_cacheKeysIncludeModificationDate() throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final UUID endpointId = randomUUID();
		final UserUuidPK endpointPk = new UserUuidPK(userId, endpointId);
		final Long reqTransformId = randomLong();
		final Long resTransformId = randomLong();
		final UserLongCompositePK reqXformPk = new UserLongCompositePK(userId, reqTransformId);
		final UserLongCompositePK resXformPk = new UserLongCompositePK(userId, resTransformId);
		final String reqServiceId = randomString();
		final String resServiceId = randomString();

		final EndpointConfiguration endpoint = new EndpointConfiguration(endpointPk, now(),
				randomString());
		endpoint.setRequestTransformId(reqTransformId);
		endpoint.setResponseTransformId(resTransformId);

		final var reqXform = new RequestTransformConfiguration(reqXformPk, now(), randomString(),
				reqServiceId);
		reqXform.setModified(now().truncatedTo(ChronoUnit.SECONDS));

		final var resXform = new ResponseTransformConfiguration(resXformPk, now(), randomString(),
				resServiceId);
		resXform.setModified(now().truncatedTo(ChronoUnit.SECONDS));

		given(endpointDao.get(endpointPk)).willReturn(endpoint);
		given(requestTransformDao.get(reqXformPk)).willReturn(reqXform);
		given(responseTransformDao.get(resXformPk)).willReturn(resXform);

		// the biz reuses and mutates one parameter map for both transforms, so snapshot
		// what each service actually receives at the time it is called
		final Map<String, Object> reqParams = new HashMap<>(8);
		final Map<String, Object> resParams = new HashMap<>(8);

		given(requestTransformService.getId()).willReturn(reqServiceId);
		given(requestTransformService.supportsInput(any(), any())).willReturn(true);
		given(requestTransformService.transformInput(any(), any(), any(), any())).willAnswer(inv -> {
			reqParams.putAll(inv.getArgument(3, Map.class));
			return List.of();
		});

		given(responseTransformService.getId()).willReturn(resServiceId);
		given(responseTransformService.supportsOutputType(any())).willReturn(true);
		willAnswer(inv -> {
			resParams.putAll(inv.getArgument(3, Map.class));
			return null;
		}).given(responseTransformService).transformOutput(any(), any(), any(), any(), any());

		final MimeType contentType = MimeType.valueOf("application/json");
		final MimeType outputType = MimeType.valueOf("application/json");
		final InputStream in = new ByteArrayInputStream("{}".getBytes(UTF_8));

		// WHEN
		TransformOutput result = biz.previewTransform(endpointPk, contentType, in, outputType, null,
				null);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided")
			.isNotNull()
			;

		and.then(reqParams)
			.as("Request cache key is the entity ident, which includes the modification date, so "
					+ "that editing the XSLT does not serve a stale cached stylesheet")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, reqXform.ident())
			.as("Request entity ident differs from the primary key ident")
			.doesNotContainEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, reqXformPk.ident())
			;

		and.then(resParams)
			.as("Response transform receives the assembled parameters, including its own cache key")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, resXform.ident())
			.as("Response entity ident differs from the primary key ident")
			.doesNotContainEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, resXformPk.ident())
			.as("Response transform ID provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID, resTransformId)
			;
		// @formatter:on
	}

	/**
	 * A call of a transform service.
	 *
	 * @param type
	 *        the content type
	 * @param parameters
	 *        the parameters, as they were when the service was called
	 */
	private record TransformCall(MimeType type, Map<String, Object> parameters) {
	}

	/** The endpoint of a preview. */
	private EndpointConfiguration previewEndpoint;

	/** The call of the request transform service of a preview. */
	private TransformCall requestCall;

	/** The call of the response transform service of a preview. */
	private TransformCall responseCall;

	/** The instructions the response transform service of a preview got. */
	private Iterable<NodeInstruction> responseInstructions;

	/**
	 * Set up an endpoint to preview.
	 *
	 * @param instructions
	 *        the instructions the request transform gives
	 * @param response
	 *        the data the response transform gives
	 */
	private void givenPreviewEndpoint(List<NodeInstruction> instructions, byte[] response)
			throws IOException {
		final Long userId = randomLong();
		final var endpoint = new EndpointConfiguration(new UserUuidPK(userId, randomUUID()), now(),
				randomString());
		endpoint.setRequestTransformId(randomLong());
		endpoint.setResponseTransformId(randomLong());
		previewEndpoint = endpoint;

		final var reqXform = new RequestTransformConfiguration(
				new UserLongCompositePK(userId, endpoint.getRequestTransformId()), now(), randomString(),
				randomString());
		final var resXform = new ResponseTransformConfiguration(
				new UserLongCompositePK(userId, endpoint.getResponseTransformId()), now(),
				randomString(), randomString());

		given(endpointDao.get(endpoint.id())).willReturn(endpoint);
		given(requestTransformDao.get(reqXform.id())).willReturn(reqXform);
		given(responseTransformDao.get(resXform.id())).willReturn(resXform);

		given(requestTransformService.getId()).willReturn(reqXform.getServiceIdentifier());
		given(requestTransformService.supportsInput(any(), any())).willReturn(true);
		lenient().when(requestTransformService.transformInput(any(), any(), any(), any()))
				.thenAnswer(inv -> {
					requestCall = new TransformCall(inv.getArgument(1),
							new HashMap<>(inv.getArgument(3)));
					return instructions;
				});

		given(responseTransformService.getId()).willReturn(resXform.getServiceIdentifier());
		given(responseTransformService.supportsOutputType(any())).willReturn(true);
		lenient().doAnswer(inv -> {
			responseInstructions = inv.getArgument(0);
			responseCall = new TransformCall(inv.getArgument(1), new HashMap<>(inv.getArgument(3)));
			inv.<OutputStream> getArgument(4).write(response);
			return null;
		}).when(responseTransformService).transformOutput(any(), any(), any(), any(), any());
	}

	private TransformOutput previewResults(@Nullable TransformInstructionResults... results)
			throws IOException {
		return biz.previewTransform(previewEndpoint.id(), APPLICATION_JSON,
				new ByteArrayInputStream("{}".getBytes(UTF_8)), APPLICATION_JSON, asList(results), null);
	}

	private TransformOutput preview(MimeType contentType, MimeType outputType,
			@Nullable Map<String, ?> parameters) throws IOException {
		return biz.previewTransform(previewEndpoint.id(), contentType,
				new ByteArrayInputStream("{}".getBytes(UTF_8)), outputType, List.of(), parameters);
	}

	private static NodeInstruction instruction(@Nullable Long nodeId) {
		return new NodeInstruction(randomString(), now(), nodeId);
	}

	@Test
	public void previewTransform_parameters() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(), new byte[0]);

		// WHEN
		preview(APPLICATION_JSON, APPLICATION_JSON,
				Map.of("model", "A1", TransformConstants.PARAM_USER_ID, "1",
						TransformConstants.PARAM_ENDPOINT_ID, "2", TransformConstants.PARAM_TRANSFORM_ID,
						"3", TransformConstants.PARAM_PREVIEW, "false"));

		// THEN
		for ( TransformCall call : List.of(requestCall, responseCall) ) {
			// @formatter:off
			and.then(call.parameters())
				.as("Parameter given to transform")
				.containsEntry("model", "A1")
				.as("Parameters can not replace those of the service")
				.containsEntry(TransformConstants.PARAM_USER_ID, previewEndpoint.getUserId())
				.containsEntry(TransformConstants.PARAM_PREVIEW, true)
				.as("Endpoint ID is a string, as for posted messages")
				.containsEntry(TransformConstants.PARAM_ENDPOINT_ID,
						previewEndpoint.getEndpointId().toString())
				;
			// @formatter:on
		}
		// @formatter:off
		and.then(requestCall.parameters())
			.as("Request transform ID provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID,
					previewEndpoint.getRequestTransformId())
			;
		and.then(responseCall.parameters())
			.as("Response transform ID provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID,
					previewEndpoint.getResponseTransformId())
			;
		// @formatter:on
	}

	private static List<Arguments> previewNodeIds() {
		// @formatter:off
		return List.of(
				  arguments("transform", null, null, List.of(1L))
				, arguments("transform, without nodes in endpoint", Set.of(), null, List.of(1L))
				, arguments("transform, blank parameter", null, " ", List.of(1L))
				, arguments("endpoint", Set.of(2L, 3L), null, List.of(2L, 3L))
				, arguments("endpoint, not parameter", Set.of(2L, 3L), "4,5", List.of(2L, 3L))
				, arguments("endpoint, invalid parameter", Set.of(2L, 3L), "a", List.of(2L, 3L))
				, arguments("parameter", null, "4,5", List.of(4L, 5L))
				, arguments("parameter, without nodes in endpoint", Set.of(), "4,5", List.of(4L, 5L))
				, arguments("parameter, a number", null, 4, List.of(4L))
				);
		// @formatter:on
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("previewNodeIds")
	public void previewTransform_nodeIds(String description, @Nullable Set<Long> endpointNodeIds,
			@Nullable Object parameter, List<Long> expected) throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(1L)), new byte[0]);
		previewEndpoint.setNodeIds(endpointNodeIds);

		// WHEN
		final TransformOutput result = preview(APPLICATION_JSON, APPLICATION_JSON,
				parameter != null ? Map.of(InstructionInputEndpointBiz.PARAM_NODE_IDS, parameter)
						: null);

		// THEN
		// @formatter:off
		and.then(result.instructions())
			.as("Same nodes as for a posted message, of %s", description)
			.extracting(NodeInstruction::getNodeId)
			.containsExactlyInAnyOrderElementsOf(expected)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "a", "4,a", "4,,5" })
	public void previewTransform_nodeIds_notValid(String parameter) throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(1L)), new byte[0]);

		// THEN
		// @formatter:off
		and.thenThrownBy(() -> preview(APPLICATION_JSON, APPLICATION_JSON,
				Map.of(InstructionInputEndpointBiz.PARAM_NODE_IDS, parameter)))
			.as("Refused, as for a posted message")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining(InstructionInputEndpointBiz.PARAM_NODE_IDS)
			;
		// @formatter:on
	}

	private static TransformInstructionResults result(@Nullable Long nodeId,
			@Nullable InstructionState state, @Nullable Integer value) {
		return new TransformInstructionResults(nodeId, state, value != null ? Map.of("v", value) : null);
	}

	private static Tuple previewed(@Nullable Long nodeId, InstructionState state,
			@Nullable Integer value) {
		return tuple(nodeId, state, value != null ? Map.of("v", value) : null);
	}

	/**
	 * Verify the instructions of a preview, and that the response transform got
	 * the same.
	 */
	private void thenPreviewed(TransformOutput result, Tuple... expected) {
		// @formatter:off
		and.then(result.message())
			.as("No error")
			.isNull()
			;
		for ( Iterable<NodeInstruction> instructions : List.of(result.instructions(),
				responseInstructions) ) {
			and.then(instructions)
				.as("Each result is for the instruction at the same position")
				.extracting(NodeInstruction::getNodeId, i -> i.getInstruction().getState(),
						i -> i.getInstruction().getResultParameters())
				.containsExactly(expected)
				;
		}
		// @formatter:on
	}

	/**
	 * Verify the results of a preview are refused, showing the instructions
	 * without any result.
	 */
	private void thenResultsRefused(TransformOutput result, String message, Long... nodeIds) {
		// @formatter:off
		and.then(result)
			.as("Message says what is wrong")
			.returns(message, from(TransformOutput::message))
			.as("No response")
			.returns(null, from(TransformOutput::response))
			;
		and.then(result.instructions())
			.as("Instructions provided, to see what the results must be for")
			.extracting(NodeInstruction::getNodeId, i -> i.getInstruction().getState(),
					i -> i.getInstruction().getResultParameters())
			.containsExactly(Arrays.stream(nodeIds).map(id -> previewed(id, Unknown, null))
					.toArray(Tuple[]::new))
			;
		and.then(responseCall).as("Response transform not called").isNull();
		// @formatter:on
	}

	@Test
	public void previewTransform_results_sameNode() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(1L), instruction(2L), instruction(1L)), new byte[0]);

		// WHEN
		final TransformOutput result = previewResults(result(1L, Completed, 10),
				result(2L, Completed, 20), result(1L, Declined, 30));

		// THEN
		thenPreviewed(result, previewed(1L, Completed, 10), previewed(2L, Completed, 20),
				previewed(1L, Declined, 30));
	}

	@Test
	public void previewTransform_results_withoutNodeIds() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(1L), instruction(1L)), new byte[0]);

		// WHEN
		final TransformOutput result = previewResults(result(null, Completed, 10),
				result(null, Declined, null));

		// THEN
		thenPreviewed(result, previewed(1L, Completed, 10), previewed(1L, Declined, null));
	}

	@Test
	public void previewTransform_results_nodesOfEndpoint() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(1L), instruction(1L)), new byte[0]);
		previewEndpoint.setNodeIds(new LinkedHashSet<>(List.of(3L, 2L)));

		// WHEN
		final TransformOutput result = previewResults(result(3L, Completed, 10),
				result(2L, Completed, 20), result(3L, Declined, 30), result(2L, Declined, 40));

		// THEN
		thenPreviewed(result, previewed(3L, Completed, 10), previewed(2L, Completed, 20),
				previewed(3L, Declined, 30), previewed(2L, Declined, 40));
	}

	@Test
	public void previewTransform_results_someMissing() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(1L), instruction(1L), instruction(1L), instruction(1L)),
				new byte[0]);

		// WHEN
		final TransformOutput result = previewResults(null, result(null, null, null),
				result(1L, Completed, 30));

		// THEN
		thenPreviewed(result, previewed(1L, Unknown, null), previewed(1L, Unknown, null),
				previewed(1L, Completed, 30), previewed(1L, Unknown, null));
	}

	@Test
	public void previewTransform_results_noInstructions() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(), new byte[0]);

		// WHEN
		final TransformOutput result = previewResults(result(1L, Completed, 10));

		// THEN
		thenPreviewed(result);
	}

	@Test
	public void previewTransform_results_otherNode() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(1L), instruction(2L)), new byte[0]);

		// WHEN
		final TransformOutput result = previewResults(result(1L, Completed, 10),
				result(1L, Completed, 20));

		// THEN
		thenResultsRefused(result,
				"instructionResults[1] is for node 1, but instructions[1] is for node 2.", 1L, 2L);
	}

	@Test
	public void previewTransform_results_instructionWithoutNode() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(null)), new byte[0]);

		// WHEN
		final TransformOutput result = previewResults(result(1L, Completed, 10));

		// THEN
		thenResultsRefused(result,
				"instructionResults[0] is for node 1, but instructions[0] does not have a node.",
				(Long) null);
	}

	@Test
	public void previewTransform_results_tooMany() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(instruction(1L), instruction(1L)), new byte[0]);

		// WHEN
		final TransformOutput result = previewResults(result(1L, Completed, 10),
				result(1L, Completed, 20), result(1L, Completed, 30));

		// THEN
		thenResultsRefused(result, "There are more instructionResults (3) than instructions (2).", 1L,
				1L);
	}

	@Test
	public void previewTransform_contentTypes() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(), new byte[0]);

		// WHEN
		preview(TEXT_XML, APPLICATION_XML, null);

		// THEN
		then(requestTransformService).should().supportsInput(any(), eq(TEXT_XML));
		then(responseTransformService).should().supportsOutputType(APPLICATION_XML);
		and.then(requestCall.type()).as("Given type used for the message").isEqualTo(TEXT_XML);
		and.then(responseCall.type()).as("Given type used for the response").isEqualTo(APPLICATION_XML);
	}

	@Test
	public void previewTransform_contentTypes_ofEndpoint() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(), new byte[0]);
		previewEndpoint.setRequestContentType(APPLICATION_JSON_VALUE);
		previewEndpoint.setResponseContentType(TEXT_PLAIN_VALUE);

		// WHEN
		preview(TEXT_XML, APPLICATION_XML, null);

		// THEN
		then(requestTransformService).should().supportsInput(any(), eq(APPLICATION_JSON));
		then(responseTransformService).should().supportsOutputType(TEXT_PLAIN);
		and.then(requestCall.type()).as("Type of endpoint used for the message")
				.isEqualTo(APPLICATION_JSON);
		and.then(responseCall.type()).as("Type of endpoint used for the response").isEqualTo(TEXT_PLAIN);
	}

	private static List<Arguments> previewResponses() {
		final byte[] text = "Zoë €".getBytes(UTF_8);
		final byte[] binary = new byte[] { 0x1f, (byte) 0x8b, 0x08, 0x00 };
		final byte[] latin = "Zoë".getBytes(ISO_8859_1);
		final List<Arguments> result = new ArrayList<>();
		for ( MimeType type : List.of(APPLICATION_JSON, APPLICATION_XML, TEXT_XML, TEXT_PLAIN,
				APPLICATION_OCTET_STREAM) ) {
			result.add(arguments("text", type, text, "Zoë €"));
			result.add(arguments("nothing", type, new byte[0], ""));
			result.add(arguments("binary", type, binary, "H4sIAA=="));
			result.add(
					arguments("other encoding", type, latin, Base64.getEncoder().encodeToString(latin)));
		}
		return result;
	}

	@ParameterizedTest(name = "{0} as {1}")
	@MethodSource("previewResponses")
	public void previewTransform_response(String description, MimeType type, byte[] response,
			String expected) throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(), response);

		// WHEN
		final TransformOutput result = preview(type, type, null);

		// THEN
		// @formatter:off
		and.then(result)
			.as("No error")
			.returns(null, from(TransformOutput::message))
			.as("Response is Base64 only if it is not UTF-8 text, whatever its type")
			.returns(expected, from(TransformOutput::response))
			;
		// @formatter:on
	}

	@Test
	public void previewTransform_outputTypeNotSupported() {
		// GIVEN
		final var endpoint = new EndpointConfiguration(new UserUuidPK(randomLong(), randomUUID()), now(),
				randomString());
		endpoint.setRequestTransformId(randomLong());
		endpoint.setResponseTransformId(randomLong());
		previewEndpoint = endpoint;

		given(endpointDao.get(any())).willReturn(endpoint);
		given(requestTransformDao.get(any())).willReturn(new RequestTransformConfiguration(randomLong(),
				randomLong(), now(), randomString(), "request"));
		given(responseTransformDao.get(any())).willReturn(new ResponseTransformConfiguration(
				randomLong(), randomLong(), now(), randomString(), "response"));
		given(requestTransformService.getId()).willReturn("request");
		given(requestTransformService.supportsInput(any(), any())).willReturn(true);
		given(responseTransformService.getId()).willReturn("response");
		given(responseTransformService.supportsOutputType(any())).willReturn(false);

		// THEN
		// @formatter:off
		and.thenIllegalArgumentException()
			.as("Response type that is not supported is refused")
			.isThrownBy(() -> preview(APPLICATION_JSON, APPLICATION_XML, null))
			.withMessage("Response transform service response does not support output type application/xml.")
			;
		// @formatter:on
	}

	@Test
	public void previewTransform_inputTypeNotSupported() {
		// GIVEN
		final var endpoint = new EndpointConfiguration(new UserUuidPK(randomLong(), randomUUID()), now(),
				randomString());
		endpoint.setRequestTransformId(randomLong());
		endpoint.setResponseTransformId(randomLong());
		previewEndpoint = endpoint;

		given(endpointDao.get(any())).willReturn(endpoint);
		given(requestTransformDao.get(any())).willReturn(new RequestTransformConfiguration(randomLong(),
				randomLong(), now(), randomString(), "request"));
		given(responseTransformDao.get(any())).willReturn(new ResponseTransformConfiguration(
				randomLong(), randomLong(), now(), randomString(), "response"));
		given(requestTransformService.getId()).willReturn("request");
		given(requestTransformService.supportsInput(any(), any())).willReturn(false);

		// THEN
		// @formatter:off
		and.thenIllegalArgumentException()
			.as("Data type that is not supported is refused")
			.isThrownBy(() -> preview(TEXT_PLAIN, APPLICATION_JSON, null))
			.withMessage("Request transform service request does not support input type text/plain.")
			;
		// @formatter:on
	}

	@Test
	public void previewTransform_userMetadata() throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(), new byte[0]);
		previewEndpoint.setUserMetadataPath("/pm/foo");

		final String metadata = "{\"bar\":\"bam\"}";
		given(userMetadataDao.jsonMetadataAtPath(any(), eq("/pm/foo"))).willReturn(metadata);

		// WHEN
		preview(APPLICATION_JSON, APPLICATION_JSON,
				Map.of(TransformConstants.PARAM_USER_METADATA_JSON, "{}"));

		// THEN
		then(userMetadataDao).should().jsonMetadataAtPath(userMetadataFilterCaptor.capture(), any());
		// @formatter:off
		and.then(userMetadataFilterCaptor.getValue())
			.as("Metadata of endpoint owner")
			.returns(previewEndpoint.getUserId(), from(UserMetadataFilter::getUserId))
			;
		and.then(requestCall.parameters())
			.as("Metadata given to request transform, and not replaced by parameters")
			.containsEntry(TransformConstants.PARAM_USER_METADATA_JSON, metadata)
			;
		and.then(responseCall.parameters())
			.as("Metadata given to response transform, and not replaced by parameters")
			.containsEntry(TransformConstants.PARAM_USER_METADATA_JSON, metadata)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void previewTransform_userMetadata_noPath(@Nullable String path) throws Exception {
		// GIVEN
		givenPreviewEndpoint(List.of(), new byte[0]);
		previewEndpoint.setUserMetadataPath(path);

		// WHEN
		preview(APPLICATION_JSON, APPLICATION_JSON, null);

		// THEN
		then(userMetadataDao).shouldHaveNoInteractions();
		and.then(requestCall.parameters()).as("No metadata given to transform")
				.doesNotContainKey(TransformConstants.PARAM_USER_METADATA_JSON);
	}

	private static CredentialConfigurationInput credentialInput(@Nullable String password) {
		final CredentialConfigurationInput input = new CredentialConfigurationInput();
		input.setUsername(randomString());
		input.setPassword(password);
		return input;
	}

	private void thenPasswordRequired(UserLongCompositePK id, CredentialConfigurationInput input) {
		// @formatter:off
		and.thenThrownBy(() -> biz.saveConfiguration(id, input))
			.as("Credential without a password refused")
			.asInstanceOf(type(ValidationException.class))
			.extracting(e -> e.getErrors().getFieldErrors(), list(FieldError.class))
			.as("Password is required")
			.extracting(FieldError::getObjectName, FieldError::getField, FieldError::getCode)
			.containsExactly(tuple("credentialConfigurationInput", "password", "NotNull"))
			;
		// @formatter:on
		then(credentialDao).should(never()).save(any());
	}

	private CredentialConfiguration thenCredentialSaved() {
		then(credentialDao).should().save(credentialCaptor.capture());
		return credentialCaptor.getValue();
	}

	@ParameterizedTest
	@NullAndEmptySource
	public void credentialConfigurationSave_create_noPassword(@Nullable String password) {
		thenPasswordRequired(UserLongCompositePK.unassignedEntityIdKey(randomLong()),
				credentialInput(password));
	}

	@ParameterizedTest
	@NullAndEmptySource
	public void credentialConfigurationSave_update_noPassword(@Nullable String password) {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final CredentialConfiguration conf = new CredentialConfiguration(pk, now(), randomString());
		conf.setPassword(randomString());
		given(credentialDao.get(pk)).willReturn(conf);
		given(credentialDao.save(any(CredentialConfiguration.class))).willReturn(pk);

		final CredentialConfigurationInput input = credentialInput(password);

		// WHEN
		biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		and.then(thenCredentialSaved())
			.as("Username from input")
			.returns(input.getUsername(), from(CredentialConfiguration::getUsername))
			.as("No password given to DAO, so that the saved one is kept")
			.returns(null, from(CredentialConfiguration::getPassword))
			;
		then(passwordEncoder).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void credentialConfigurationSave_update_noPassword_noneSaved() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(credentialDao.get(pk)).willReturn(new CredentialConfiguration(pk, now(), randomString()));

		// THEN
		thenPasswordRequired(pk, credentialInput(null));
	}

	@Test
	public void credentialConfigurationSave_update_noPassword_unknown() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(credentialDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.saveConfiguration(pk, credentialInput(null)));

		// THEN
		then(credentialDao).should(never()).save(any());
	}

	@Test
	public void credentialConfigurationSave_update_password() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(credentialDao.save(any(CredentialConfiguration.class))).willReturn(pk);
		given(credentialDao.get(pk)).willReturn(new CredentialConfiguration(pk, now(), randomString()));

		final CredentialConfigurationInput input = credentialInput(randomString());
		final String encodedPassword = randomString();
		given(passwordEncoder.encode(input.getPassword())).willReturn(encodedPassword);

		// WHEN
		biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		and.then(thenCredentialSaved())
			.as("New password encoded")
			.returns(encodedPassword, from(CredentialConfiguration::getPassword))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", "not used" })
	public void credentialConfigurationSave_oauth(@Nullable String password) {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(credentialDao.save(any(CredentialConfiguration.class))).willReturn(pk);
		given(credentialDao.get(pk)).willReturn(new CredentialConfiguration(pk, now(), randomString()));

		final CredentialConfigurationInput input = credentialInput(password);
		input.setOauth(true);

		// WHEN
		biz.saveConfiguration(UserLongCompositePK.unassignedEntityIdKey(pk.getUserId()), input);

		// THEN
		// @formatter:off
		and.then(thenCredentialSaved())
			.as("OAuth from input")
			.returns(true, from(CredentialConfiguration::isOauth))
			.as("No password, as OAuth does not use it")
			.returns(null, from(CredentialConfiguration::getPassword))
			;
		then(passwordEncoder).shouldHaveNoInteractions();
		// @formatter:on
	}

}
