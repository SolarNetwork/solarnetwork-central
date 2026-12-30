/* ==================================================================
 * DaoDatumInputEndpointBizTests.java - 24/02/2024 10:55:10 am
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

package net.solarnetwork.central.din.biz.impl.test;

import static java.time.Instant.now;
import static java.util.Arrays.asList;
import static java.util.Collections.singleton;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.domain.datum.DatumId.nodeId;
import static net.solarnetwork.domain.datum.GeneralDatum.nodeDatum;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.util.MimeType;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.biz.DatumProcessor;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.v2.dao.DatumWriteOnlyDao;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.din.biz.DatumInputEndpointBiz;
import net.solarnetwork.central.din.biz.TransformService;
import net.solarnetwork.central.din.biz.impl.DaoDatumInputEndpointBiz;
import net.solarnetwork.central.din.dao.EndpointConfigurationDao;
import net.solarnetwork.central.din.dao.InputDataEntityDao;
import net.solarnetwork.central.din.dao.TransformConfigurationDao;
import net.solarnetwork.central.din.domain.CentralDinUserEvents;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.din.domain.TransformConfiguration;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.Identity;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumId;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.DatumSamplesType;
import net.solarnetwork.domain.datum.GeneralDatum;
import tools.jackson.core.JacksonException;

/**
 * Test cases for the {@link DaoDatumInputEndpointBiz} class.
 *
 * @author matt
 * @version 1.6
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoDatumInputEndpointBizTests implements CentralDinUserEvents {

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private EndpointConfigurationDao endpointDao;

	@Mock
	private TransformConfigurationDao transformDao;

	@Mock
	private DatumWriteOnlyDao datumDao;

	@Mock
	private TransformService xformService;

	@Mock
	private DatumProcessor fluxProcessor;

	@Mock
	private InputDataEntityDao inputDataDao;

	@Mock
	private SecurityTokenDao securityTokenDao;

	@Mock
	private UserEventAppenderBiz userEventAppender;

	@Captor
	private ArgumentCaptor<Map<String, ?>> paramsCaptor;

	@Captor
	private ArgumentCaptor<GeneralNodeDatum> datumCaptor;

	@Captor
	private ArgumentCaptor<Identity<GeneralNodeDatumPK>> fluxDatumCaptor;

	@Captor
	private ArgumentCaptor<byte[]> dataCaptor;

	@Captor
	private ArgumentCaptor<InputStream> inputCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> logEventCaptor;

	private String xformServiceId;
	private DaoDatumInputEndpointBiz service;

	@BeforeEach
	public void setup() {
		xformServiceId = randomString();
		given(xformService.getId()).willReturn(xformServiceId);
		service = new DaoDatumInputEndpointBiz(InstantSource.system(), nodeOwnershipDao, endpointDao,
				transformDao, datumDao, inputDataDao, securityTokenDao, singleton(xformService));
		service.setFluxPublisher(fluxProcessor);
		service.setUserEventAppenderBiz(userEventAppender);
	}

	@Test
	public void inputDatum() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);
		transform.setModified(Instant.now());

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[] { 1, 2, 3 });
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// WHEN
		final Instant start = Instant.now();
		Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				params);

		// THEN
		// @formatter:off
		then(xformService).should().transform(inputCaptor.capture(),  eq(type), eq(transform), paramsCaptor.capture());
		and.then(inputCaptor.getValue())
			.as("Current input supplied as ByteArrayInputStream")
			.satisfies(curr -> {
				byte[] currData = ((ByteArrayInputStream)curr).readAllBytes();
				and.then(currData)
					.as("Current input data provided")
					.containsExactly(1, 2, 3)
					;
			})
			;
		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformService.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformService.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformService.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformService.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("Single result returned for persisted datum")
			.contains(nodeId(nodeId, sourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void inputDatum_solarFlux() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(true);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// publish to SolarFlux
		given(fluxProcessor.isConfigured()).willReturn(true);

		// WHEN
		final Instant start = Instant.now();
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				null);

		// THEN
		// @formatter:off
		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).should().processDatum(fluxDatumCaptor.capture());
		and.then(fluxDatumCaptor.getValue())
			.as("Published datum to SolarFlux")
			.isNotNull()
			.as("Published same datum to SolarFlux as SolarIn")
			.isSameAs(datumCaptor.getValue())
			;

		and.then(result)
			.as("Single result returned for persisted datum")
			.contains(nodeId(nodeId, sourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void nodeSourceInputParameters() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[] { 1, 2, 3 });
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(inputCaptor.capture(), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// WHEN
		final Instant start = Instant.now();
		var parameters = Map.of(DatumInputEndpointBiz.PARAM_NODE_ID, nodeId.toString(),
				DatumInputEndpointBiz.PARAM_SOURCE_ID, sourceId);
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				parameters);

		// THEN
		// @formatter:off
		then(xformService).should().transform(inputCaptor.capture(),  eq(type), eq(transform), paramsCaptor.capture());
		and.then(inputCaptor.getValue())
			.as("Current input supplied as ByteArrayInputStream")
			.satisfies(curr -> {
				byte[] currData = ((ByteArrayInputStream)curr).readAllBytes();
				and.then(currData)
					.as("Current input data provided")
					.containsExactly(1, 2, 3)
					;
			})
			;
		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("Single result returned for persisted datum")
			.contains(nodeId(nodeId, sourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void nodeSourceInputParameters_notAuthorized() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[] { 1, 2, 3 });
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId + 1, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// WHEN
		var parameters = Map.of(DatumInputEndpointBiz.PARAM_NODE_ID, nodeId.toString(),
				DatumInputEndpointBiz.PARAM_SOURCE_ID, sourceId);
		AuthorizationException error = catchThrowableOfType(AuthorizationException.class, () -> {
			service.importDatum(userId, endpoint.getEndpointId(), type, in, parameters);
		});

		// THEN
		// @formatter:off
		then(xformService).should().transform(inputCaptor.capture(),  eq(type), eq(transform),
				paramsCaptor.capture());
		and.then(inputCaptor.getValue())
			.as("Current input supplied as ByteArrayInputStream")
			.satisfies(curr -> {
				byte[] currData = ((ByteArrayInputStream)curr).readAllBytes();
				and.then(currData)
					.as("Current input data provided")
					.containsExactly(1, 2, 3)
					;
			})
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(TRANSFORM_SERVICE_ID_DATA_KEY, xformServiceId)
					.as("Event data contains content type")
					.containsEntry(CONTENT_TYPE_DATA_KEY, type.toString())
					.hasEntrySatisfying(PARAMETERS_DATA_KEY, (p) -> {
						and.then(p)
							.asInstanceOf(InstanceOfAssertFactories.map(String.class, String.class))
							.as("Extra parameters has node ID")
							.containsEntry(DatumInputEndpointBiz.PARAM_NODE_ID, nodeId.toString())
							.as("Extra parameters has source ID")
							.containsEntry(DatumInputEndpointBiz.PARAM_SOURCE_ID, sourceId)
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, with error")
					.contains(DIN_TAG, DATUM_TAG, ERROR_TAG)
					;
			})
			;

		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(error)
			.as("Error reason is denied for node not owned by user")
			.returns(AuthorizationException.Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.as("Object ID is node ID")
			.returns(nodeId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void inputDatum_endpointNodeIdOverride() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final Long xformNodeId = randomLong();
		final String xformSourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input to datum with a node ID different from the endpoint's
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(xformNodeId, xformSourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership of the endpoint's node
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// WHEN
		final Instant start = Instant.now();
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				null);

		// THEN
		// @formatter:off
		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID from endpoint")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID from transform output")
			.returns(xformSourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("Single result returned for persisted datum, with endpoint node ID")
			.containsExactly(nodeId(nodeId, xformSourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void inputDatum_endpointSourceIdOverride() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final String xformSourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input to datum with a source ID different from the endpoint's
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, xformSourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership of the transform output's node
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// WHEN
		final Instant start = Instant.now();
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				null);

		// THEN
		// @formatter:off
		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID from transform output")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID from endpoint")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("Single result returned for persisted datum, with endpoint source ID")
			.containsExactly(nodeId(nodeId, sourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void inputDatum_endpointNodeAndSourceIdOverride() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final Long xformNodeId = randomLong();
		final String xformSourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(true);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input to datum with node and source IDs different from the endpoint's
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(xformNodeId, xformSourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership of the endpoint's node
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// publish to SolarFlux
		given(fluxProcessor.isConfigured()).willReturn(true);

		// WHEN
		final Instant start = Instant.now();
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				null);

		// THEN
		// @formatter:off
		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID from endpoint")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID from endpoint")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).should().processDatum(fluxDatumCaptor.capture());
		and.then(fluxDatumCaptor.getValue())
			.as("Published same datum to SolarFlux as persisted")
			.isSameAs(datumCaptor.getValue())
			;

		and.then(result)
			.as("Single result returned for persisted datum, with endpoint node and source IDs")
			.containsExactly(nodeId(nodeId, sourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void inputDatum_endpointNodeIdOverride_notAuthorized() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final Long xformNodeId = randomLong();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(true);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input to datum with a node ID different from the endpoint's
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(xformNodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership of the endpoint's node, which is owned by another user
		final var owner = new BasicSolarNodeOwnership(nodeId, userId + 1, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// WHEN
		AuthorizationException error = catchThrowableOfType(AuthorizationException.class, () -> {
			service.importDatum(userId, endpoint.getEndpointId(), type, in, null);
		});

		// THEN
		// @formatter:off
		and.then(error)
			.as("Error reason is denied for endpoint node not owned by user")
			.returns(AuthorizationException.Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.as("Object ID is endpoint node ID")
			.returns(nodeId, from(AuthorizationException::getId))
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, with error")
					.contains(DIN_TAG, DATUM_TAG, ERROR_TAG)
					;
			})
			;

		then(datumDao).shouldHaveNoInteractions();
		then(fluxProcessor).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void nodeSourceInputParameters_override() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final Long xformNodeId = randomLong();
		final String xformSourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input to datum with node and source IDs different from the parameters
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(xformNodeId, xformSourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership of the parameter's node
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// WHEN
		final Instant start = Instant.now();
		var parameters = Map.of(DatumInputEndpointBiz.PARAM_NODE_ID, nodeId.toString(),
				DatumInputEndpointBiz.PARAM_SOURCE_ID, sourceId);
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				parameters);

		// THEN
		// @formatter:off
		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID from parameter")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID from parameter")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("Single result returned for persisted datum, with parameter node and source IDs")
			.containsExactly(nodeId(nodeId, sourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void trackPrevious_first() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);
		endpoint.setPreviousInputTracking(true);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[] { 1, 2, 3 });
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);

		// track previous data in cache (not found)
		final UserLongStringCompositePK inputCacheKey = new UserLongStringCompositePK(userId, nodeId,
				sourceId);
		given(inputDataDao.getAndPut(eq(inputCacheKey), any(byte[].class))).willReturn(null);

		// WHEN
		var parameters = Map.of(DatumInputEndpointBiz.PARAM_NODE_ID, nodeId.toString(),
				DatumInputEndpointBiz.PARAM_SOURCE_ID, sourceId);
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				parameters);

		// THEN
		// @formatter:off
		then(inputDataDao).should().getAndPut(eq(inputCacheKey), dataCaptor.capture());
		and.then(dataCaptor.getValue())
			.as("Put input data into tracking cache")
			.containsExactly(1, 2, 3)
			;

		then(datumDao).shouldHaveNoInteractions();
		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("Empty result returned for tracked first datum")
			.isEmpty();
			;
		// @formatter:on
	}

	@Test
	public void trackPrevious_second() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);
		endpoint.setPreviousInputTracking(true);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[] { 1, 2, 3 });
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);

		// track previous data in cache (found)
		final UserLongStringCompositePK inputCacheKey = new UserLongStringCompositePK(userId, nodeId,
				sourceId);
		given(inputDataDao.getAndPut(eq(inputCacheKey), any(byte[].class)))
				.willReturn(new byte[] { 2, 3, 4 });

		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// WHEN
		final Instant start = Instant.now();
		var parameters = Map.of(DatumInputEndpointBiz.PARAM_NODE_ID, nodeId.toString(),
				DatumInputEndpointBiz.PARAM_SOURCE_ID, sourceId);
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				parameters);

		// THEN
		// @formatter:off
		then(inputDataDao).should().getAndPut(eq(inputCacheKey), dataCaptor.capture());
		and.then(dataCaptor.getValue())
			.as("Put input data into tracking cache")
			.containsExactly(1, 2, 3)
			;

		then(xformService).should().transform(inputCaptor.capture(),  eq(type), eq(transform),
				paramsCaptor.capture());
		and.then(inputCaptor.getValue())
			.as("Current input supplied as ByteArrayInputStream")
			.satisfies(curr -> {
				byte[] currData = ((ByteArrayInputStream)curr).readAllBytes();
				and.then(currData)
					.as("Current input data provided")
					.containsExactly(1, 2, 3)
					;
			})
			;

		and.then(paramsCaptor.getValue())
			.as("Previous input provided as ByteArrayInputStream")
			.hasEntrySatisfying(TransformService.PARAM_PREVIOUS_INPUT, prev -> {
				byte[] prevData = ((ByteArrayInputStream)prev).readAllBytes();
				and.then(prevData)
					.as("Previous input data provided")
					.containsExactly(2, 3, 4)
					;
			})
			;

		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;


		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("Single result returned for persisted datum")
			.contains(nodeId(nodeId, sourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void noResponse() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(false);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// WHEN
		final Instant start = Instant.now();
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(), type, in,
				null);

		// THEN
		// @formatter:off
		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("No result returned for persisted datum when includeResponseBody is false")
			.isNull();
			;
		// @formatter:on
	}

	@Test
	public void explicitRequestContentType() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);
		endpoint.setRequestContentType("foo/bar");

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final var in = new ByteArrayInputStream(new byte[0]);
		final MimeType type = MimeType.valueOf(endpoint.getRequestContentType());
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willReturn(asList(xformOutput));

		// verify datum ownership
		final var owner = new BasicSolarNodeOwnership(nodeId, userId, "NZ", ZoneOffset.UTC, false,
				false);
		given(nodeOwnershipDao.ownershipForNodeId(nodeId)).willReturn(owner);

		// persist datum
		final DatumPK datumPk = new DatumPK(UUID.randomUUID(), now().plusSeconds(100));
		given(datumDao.persist(any(GeneralNodeDatum.class))).willReturn(datumPk);

		// WHEN
		final Instant start = Instant.now();
		// posting application/json content type, overridden by foo/bar on endpoint
		Collection<DatumId> result = service.importDatum(userId, endpoint.getEndpointId(),
				MediaType.APPLICATION_JSON, in, null);

		// THEN
		// @formatter:off
		then(datumDao).should().persist(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Persisted datum")
			.isNotNull()
			.as("Persisted node ID")
			.returns(nodeId, GeneralNodeDatum::getNodeId)
			.as("Persisted source ID")
			.returns(sourceId, GeneralNodeDatum::getSourceId)
			.as("Persisted samples")
			.returns(xformOutput.getSamples(), GeneralNodeDatum::getSamples)
			.extracting(GeneralNodeDatum::getCreated)
			.as("Timestamp assigned before passing to DAO")
			.returns(true, from(ts -> !ts.isBefore(start)))
			;

		then(fluxProcessor).shouldHaveNoInteractions();

		and.then(result)
			.as("Single result returned for persisted datum")
			.contains(nodeId(nodeId, sourceId, datumPk.getTimestamp()))
			;
		// @formatter:on
	}

	@Test
	public void transformException() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);
		transform.setModified(Instant.now());

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final String inputValue = "Hello, world.";
		final var in = new ByteArrayInputStream(inputValue.getBytes(StandardCharsets.UTF_8));
		final MimeType type = MediaType.APPLICATION_JSON;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willThrow(JacksonException.wrapWithPath(new RuntimeException("Oops."), "foo", "bar"));

		// WHEN
		Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		and.thenThrownBy(() -> {
			service.importDatum(userId, endpoint.getEndpointId(), type, in, params);
		}).isInstanceOf(JacksonException.class);

		// THEN
		// @formatter:off
		then(xformService).should().transform(inputCaptor.capture(),  eq(type), eq(transform), paramsCaptor.capture());
		and.then(inputCaptor.getValue())
			.as("Current input supplied as ByteArrayInputStream")
			.satisfies(curr -> {
				byte[] currData = ((ByteArrayInputStream)curr).readAllBytes();
				and.then(currData)
					.as("Current input data provided")
					.containsExactly(inputValue.getBytes(StandardCharsets.UTF_8))
					;
			})
			;
		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformService.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformService.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformService.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformService.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(TRANSFORM_SERVICE_ID_DATA_KEY, xformServiceId)
					.as("Event data contains content type")
					.containsEntry(CONTENT_TYPE_DATA_KEY, type.toString())
					.as("Event data contains text content as string")
					.containsEntry(CONTENT_DATA_KEY, inputValue)
					.hasEntrySatisfying(PARAMETERS_DATA_KEY, (p) -> {
						and.then(p)
							.asInstanceOf(InstanceOfAssertFactories.map(String.class, String.class))
							.as("Extra parameters has foo")
							.containsEntry("foo", "bar")
							.as("Extra parameters has bim")
							.containsEntry("bim", "bam")
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, with error")
					.contains(DIN_TAG, DATUM_TAG, ERROR_TAG)
					;
			})
			;

		then(fluxProcessor).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void transformException_binaryContent() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long nodeId = randomLong();
		final String sourceId = randomString();

		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);
		transform.setModified(Instant.now());

		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setNodeId(nodeId);
		endpoint.setSourceId(sourceId);
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setIncludeResponseBody(true);
		endpoint.setPublishToSolarFlux(false);

		// load transform configuration
		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		// transform input
		final String inputValue = "Hello, world.";
		final var in = new ByteArrayInputStream(inputValue.getBytes(StandardCharsets.UTF_8));
		final MimeType type = MediaType.APPLICATION_CBOR;
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(true);
		final GeneralDatum xformOutput = nodeDatum(nodeId, sourceId, null, new DatumSamples());
		xformOutput.putSampleValue(DatumSamplesType.Instantaneous, "foo", randomLong());
		given(xformService.transform(any(ByteArrayInputStream.class), eq(type), eq(transform), any()))
				.willThrow(JacksonException.wrapWithPath(new RuntimeException("Oops."), "foo", "bar"));

		// WHEN
		Map<String, String> params = Map.of("foo", "bar", "bim", "bam");
		and.thenThrownBy(() -> {
			service.importDatum(userId, endpoint.getEndpointId(), type, in, params);
		}).isInstanceOf(JacksonException.class);

		// THEN
		// @formatter:off
		then(xformService).should().transform(inputCaptor.capture(),  eq(type), eq(transform), paramsCaptor.capture());
		and.then(inputCaptor.getValue())
			.as("Current input supplied as ByteArrayInputStream")
			.satisfies(curr -> {
				byte[] currData = ((ByteArrayInputStream)curr).readAllBytes();
				and.then(currData)
					.as("Current input data provided")
					.containsExactly(inputValue.getBytes(StandardCharsets.UTF_8))
					;
			})
			;
		and.then(paramsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("User ID transform parameter provided")
			.containsEntry(TransformService.PARAM_USER_ID, userId)
			.as("Endpoint ID transform parameter provided")
			.containsEntry(TransformService.PARAM_ENDPOINT_ID, endpoint.getEndpointId().toString())
			.as("Transform ID transform parameter provided")
			.containsEntry(TransformService.PARAM_TRANSFORM_ID, transform.getTransformId())
			.as("Transform cache key provided")
			.containsEntry(TransformService.PARAM_CONFIGURATION_CACHE_KEY, transform.ident())
			.as("Service parameters passed as transform parameters")
			.containsAllEntriesOf(params)
			;

		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(logEventCaptor.getValue())
			.satisfies(event -> {
				Map<String, Object> data = JsonUtils.getStringMap(event.getData());
				and.then(data)
					.as("Event data contains endpoint ID")
					.containsEntry(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId().toString())
					.as("Event data contains transform ID")
					.containsEntry(TRANSFORM_ID_DATA_KEY, transform.getTransformId())
					.as("Event data contains transform service ID")
					.containsEntry(TRANSFORM_SERVICE_ID_DATA_KEY, xformServiceId)
					.as("Event data contains content type")
					.containsEntry(CONTENT_TYPE_DATA_KEY, type.toString())
					.as("Event data contains binary content as Base64 encoded string")
					.containsEntry(CONTENT_DATA_KEY, Base64.getEncoder().encodeToString(inputValue.getBytes(StandardCharsets.UTF_8)))
					.hasEntrySatisfying(PARAMETERS_DATA_KEY, (p) -> {
						and.then(p)
							.asInstanceOf(InstanceOfAssertFactories.map(String.class, String.class))
							.as("Extra parameters has foo")
							.containsEntry("foo", "bar")
							.as("Extra parameters has bim")
							.containsEntry("bim", "bam")
							;
					})
					;

				String[] tags = event.getTags();
				and.then(tags)
					.as("Event tags as expected, with error")
					.contains(DIN_TAG, DATUM_TAG, ERROR_TAG)
					;
			})
			;

		then(fluxProcessor).shouldHaveNoInteractions();
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({
	// @formatter:off
			"application/json,         true",
			"application/foo+json,     true",
			"application/xml,          true",
			"application/soap+xml,     true",
			"text/plain,               true",
			"application/octet-stream, false",
	// @formatter:on
	})
	public void contentTypeNotSupported(String contentType, boolean text) {
		// GIVEN
		final Long userId = randomLong();
		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);
		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setTransformId(transform.getTransformId());

		given(endpointDao.get(new UserUuidPK(userId, endpoint.getEndpointId()))).willReturn(endpoint);
		given(transformDao.get(new UserLongCompositePK(userId, transform.getTransformId())))
				.willReturn(transform);

		final MimeType type = MimeType.valueOf(contentType);
		given(xformService.supportsInput(any(ByteArrayInputStream.class), eq(type))).willReturn(false);

		final byte[] input = "Hello, world.".getBytes(StandardCharsets.UTF_8);

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> service.importDatum(userId, endpoint.getEndpointId(), type,
				new ByteArrayInputStream(input), null))
			.as("Content type refused")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage("Transform service %s does not support input type %s.", xformServiceId, type)
			;

		// THEN
		then(userEventAppender).should().addEvent(eq(userId), logEventCaptor.capture());
		and.then(JsonUtils.getStringMap(logEventCaptor.getValue().getData()))
			.as("Event data has content type")
			.containsEntry(CONTENT_TYPE_DATA_KEY, contentType)
			.as("Event data has text content as is, and other content as Base64")
			.containsEntry(CONTENT_DATA_KEY, text
					? "Hello, world."
					: Base64.getEncoder().encodeToString(input))
			;
		// @formatter:on
	}

	/** Node and source IDs, for tests of security policies. */
	private record NodeSource(Long nodeId, String sourceId) {
	}

	private static final String TOKEN_ID = "test-token";

	/** Get a policy that allows node 1 and the sources {@code /a/**}. */
	private static BasicSecurityPolicy.Builder policy() {
		return BasicSecurityPolicy.builder().withNodeIds(Set.of(1L)).withSourceIds(Set.of("/a/**"));
	}

	private static SecurityToken token(Long userId, @Nullable SecurityPolicy policy) {
		return new AuthenticatedToken(new User(TOKEN_ID, "", List.of()), SecurityTokenType.User, userId,
				policy);
	}

	/**
	 * Create an endpoint that was saved with a token.
	 */
	private EndpointConfiguration givenEndpointWithToken(Long userId) {
		final var transform = new TransformConfiguration(userId, randomLong(), now(), randomString(),
				xformServiceId);
		final var endpoint = new EndpointConfiguration(userId, UUID.randomUUID(), now(), randomString());
		endpoint.setTransformId(transform.getTransformId());
		endpoint.setPublishToSolarFlux(true);
		endpoint.setIncludeResponseBody(true);
		endpoint.setTokenId(TOKEN_ID);
		given(endpointDao.get(endpoint.id())).willReturn(endpoint);
		lenient().when(transformDao.get(transform.id())).thenReturn(transform);
		lenient().when(xformService.supportsInput(any(), any())).thenReturn(true);
		return endpoint;
	}

	private void givenTransformOutput(NodeSource... ids) throws IOException {
		final List<Datum> output = Arrays.stream(ids).<Datum> map(id -> nodeDatum(id.nodeId(),
				id.sourceId(), now(), new DatumSamples(Map.of("foo", 1), null, null))).toList();
		lenient().when(xformService.transform(any(), any(), any(), any())).thenReturn(output);
	}

	private Collection<DatumId> importWithToken(EndpointConfiguration endpoint,
			@Nullable Map<String, String> parameters) throws IOException {
		return service.importDatum(endpoint.getUserId(), endpoint.getEndpointId(),
				MediaType.APPLICATION_JSON, new ByteArrayInputStream(new byte[] { 1 }), parameters);
	}

	/**
	 * Verify a post is denied, without saving or publishing anything.
	 */
	private void thenImportDenied(EndpointConfiguration endpoint,
			@Nullable Map<String, String> parameters) {
		// @formatter:off
		and.thenThrownBy(() -> importWithToken(endpoint, parameters))
			.as("Denied")
			.asInstanceOf(InstanceOfAssertFactories.type(AuthorizationException.class))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.extracting(AuthorizationException::getMessage, InstanceOfAssertFactories.STRING)
			.as("Token not disclosed to the client")
			.doesNotContain(TOKEN_ID)
			;

		then(datumDao).shouldHaveNoInteractions();
		then(fluxProcessor).shouldHaveNoInteractions();

		then(userEventAppender).should().addEvent(eq(endpoint.getUserId()), logEventCaptor.capture());
		and.then(logEventCaptor.getValue().getTags())
			.as("Error event added for the user")
			.contains(DIN_TAG, DATUM_TAG, ERROR_TAG)
			;
		and.then(logEventCaptor.getValue().getMessage())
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
				.willReturn(token(userId, restricted ? policy().build() : null));
		givenTransformOutput(new NodeSource(1L, "/a/1"), new NodeSource(1L, "/A/2"));

		given(nodeOwnershipDao.ownershipForNodeId(1L))
				.willReturn(new BasicSolarNodeOwnership(1L, userId, "NZ", ZoneOffset.UTC, false, false));
		given(datumDao.persist(any(GeneralNodeDatum.class)))
				.willReturn(new DatumPK(UUID.randomUUID(), now()));

		// WHEN
		final Collection<DatumId> result = importWithToken(endpoint, null);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Datum that the policy allows saved")
			.extracting(DatumId::getSourceId)
			.containsExactly("/a/1", "/A/2")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(nullValues = "-", textBlock = """
			# endpoint   , parameters   , transform   , what is denied
			-, -         , -, -         , 2, /a/1     , node of transform
			-, -         , -, -         , 1, /b/1     , source of transform
			-, -         , -, -         , 1, /a/*     , source pattern of transform
			-, -         , 2, -         , 1, /a/1     , node of parameter
			-, -         , -, /b/1      , 1, /a/1     , source of parameter
			2, -         , 1, -         , 1, /a/1     , node of endpoint
			-, /b/1      , -, /a/1      , 1, /a/1     , source of endpoint
			""")
	public void token_outsidePolicy(@Nullable Long endpointNodeId, @Nullable String endpointSourceId,
			@Nullable String paramNodeId, @Nullable String paramSourceId, Long nodeId, String sourceId,
			String description) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		endpoint.setNodeId(endpointNodeId);
		endpoint.setSourceId(endpointSourceId);
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(token(userId, policy().build()));

		// first datum is allowed, unless the endpoint or a parameter changes it
		givenTransformOutput(new NodeSource(1L, "/a/1"), new NodeSource(nodeId, sourceId));

		final Map<String, String> parameters = new HashMap<>(4);
		if ( paramNodeId != null ) {
			parameters.put(DatumInputEndpointBiz.PARAM_NODE_ID, paramNodeId);
		}
		if ( paramSourceId != null ) {
			parameters.put(DatumInputEndpointBiz.PARAM_SOURCE_ID, paramSourceId);
		}

		// THEN
		thenImportDenied(endpoint, parameters);
	}

	/** Kinds of tokens that do not allow anything. */
	private enum BadToken {
		/** Deleted or disabled. */
		NotActive,
		Expired,
		OtherUser,
		DataToken;
	}

	@ParameterizedTest
	@EnumSource(BadToken.class)
	public void token_notValid(BadToken kind) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(switch (kind) {
			case NotActive -> null;
			case Expired -> token(userId,
					BasicSecurityPolicy.builder().withNotAfter(Instant.now().minusSeconds(1)).build());
			case OtherUser -> token(randomLong(), null);
			case DataToken -> new AuthenticatedToken(new User(TOKEN_ID, "", List.of()),
					SecurityTokenType.ReadNodeData, userId, null);
		});
		givenTransformOutput(new NodeSource(1L, "/a/1"));

		// THEN
		thenImportDenied(endpoint, null);
		then(xformService).should(never()).transform(any(), any(), any(), any());
	}

	@ParameterizedTest
	@CsvSource({ "2,/a/1", "1,/b/1" })
	public void token_previousInputOutsidePolicy(String nodeId, String sourceId) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final EndpointConfiguration endpoint = givenEndpointWithToken(userId);
		endpoint.setPreviousInputTracking(true);

		// the endpoint has IDs the policy allows, but the previous input is that of the parameters
		endpoint.setNodeId(1L);
		endpoint.setSourceId("/a/1");
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(token(userId, policy().build()));
		givenTransformOutput(new NodeSource(1L, "/a/1"));

		// THEN
		thenImportDenied(endpoint, Map.of(DatumInputEndpointBiz.PARAM_NODE_ID, nodeId,
				DatumInputEndpointBiz.PARAM_SOURCE_ID, sourceId));
		then(inputDataDao).shouldHaveNoInteractions();
	}

}
