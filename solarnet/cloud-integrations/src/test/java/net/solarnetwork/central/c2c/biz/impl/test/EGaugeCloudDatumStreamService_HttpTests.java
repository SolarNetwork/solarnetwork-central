/* ==================================================================
 * EGaugeCloudDatumStreamService_HttpTests.java - 31/10/2024 6:57:41 am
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

package net.solarnetwork.central.c2c.biz.impl.test;

import static java.time.Instant.now;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.c2c.biz.impl.EgaugeCloudDatumStreamService.REGISTER_URL_PATH;
import static net.solarnetwork.central.c2c.biz.impl.EgaugeRestClientHelper.AUTH_LOGIN_PATH;
import static net.solarnetwork.central.c2c.biz.impl.EgaugeRestClientHelper.AUTH_UNAUTHORIZED_PATH;
import static net.solarnetwork.central.c2c.biz.impl.EgaugeRestClientHelper.CLOUD_INTEGRATION_SYSTEM_IDENTIFIER;
import static net.solarnetwork.central.c2c.biz.impl.EgaugeRestClientHelper.accessTokenRegistrationId;
import static net.solarnetwork.central.c2c.domain.CloudDataValue.dataValue;
import static net.solarnetwork.central.c2c.domain.CloudDatumStreamValueType.Reference;
import static net.solarnetwork.central.domain.UserIdentifiableSystem.userIdSystemIdentifier;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.test.CommonTestUtils.utf8StringResource;
import static net.solarnetwork.domain.datum.DatumSamplesType.Instantaneous;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.TEXT_HTML_VALUE;
import static org.springframework.security.crypto.encrypt.Encryptors.noOpText;
import static org.springframework.web.util.UriComponentsBuilder.fromUriString;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.threeten.extra.MutableClock;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.BaseCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.BasicCloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.EgaugeCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SolarEdgeV1CloudDatumStreamService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.common.dao.ClientAccessTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.domain.UserStringStringCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.ClientAccessTokenEntity;
import net.solarnetwork.central.support.SimpleCache;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.service.RemoteServiceException;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * HTTP integration test cases for the {@link EGaugeCloudDatumStreamService}
 * class.
 *
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class EGaugeCloudDatumStreamService_HttpTests {

	private static final Long TEST_USER_ID = randomLong();

	@Mock
	SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private OAuth2AuthorizedClientManager oauthClientManager;

	@Captor
	private ArgumentCaptor<OAuth2AuthorizeRequest> authRequestCaptor;

	private TextEncryptor encryptor = noOpText();

	@Mock
	private CloudIntegrationConfigurationDao integrationDao;

	@Mock
	private CloudDatumStreamConfigurationDao datumStreamDao;

	@Mock
	private CloudDatumStreamMappingConfigurationDao datumStreamMappingDao;

	@Mock
	private CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao;

	@Mock
	private ClientAccessTokenDao clientAccessTokenDao;

	@Captor
	private ArgumentCaptor<ClientAccessTokenEntity> clientAccessTokenCaptor;

	private CloudIntegrationsExpressionService expressionService;

	private MutableClock clock = MutableClock.of(Instant.now().truncatedTo(ChronoUnit.DAYS), UTC);

	private SimpleCache<String, CloudDataValue[]> deviceRegistersCache;
	private EgaugeCloudDatumStreamService service;

	private MockWebServer server;

	@BeforeEach
	public void setup() {
		server = new MockWebServer();

		expressionService = new BasicCloudIntegrationsExpressionService(nodeOwnershipDao);
		service = new EgaugeCloudDatumStreamService(userEventAppenderBiz, encryptor, expressionService,
				integrationDao, datumStreamDao, datumStreamMappingDao, datumStreamPropertyDao,
				RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()).build(), clock,
				new SecureRandom(), clientAccessTokenDao);
		service.setAllowLocalHosts(true);

		ResourceBundleMessageSource msg = new ResourceBundleMessageSource();
		msg.setBasenames(SolarEdgeV1CloudDatumStreamService.class.getName(),
				BaseCloudDatumStreamService.class.getName());
		service.setMessageSource(msg);

		deviceRegistersCache = new SimpleCache<>("Device Registers");
		deviceRegistersCache.setTimeUnit(TimeUnit.MINUTES);
		deviceRegistersCache.setTtl(60);
		service.setDeviceRegistersCache(deviceRegistersCache);
	}

	@AfterEach
	public void teardown() throws IOException {
		server.close();
	}

	private static String componentValueRef(Object deviceId, String registerName) {
		return "/%s/%s".formatted(deviceId, registerName);
	}

	private String urlPath(String deviceId, String path) {
		return "/" + deviceId + path;
	}

	@Test
	public void datum_auth404() throws Exception {
		// GIVEN
		final String deviceId = randomString();

		final String baseUrl = server.url("").toString() + "/{deviceId}";

		// configure integration
		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				CloudIntegrationService.BASE_URL_SETTING, baseUrl
		));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final CloudDatumStreamPropertyConfiguration c1p1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "temp", Reference,
				componentValueRef(deviceId, "temp"));
		c1p1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(c1p1));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);
		// @formatter:off
		datumStream.setServiceProps(Map.of(
				EgaugeCloudDatumStreamService.DEVICE_ID_FILTER, deviceId,
				CloudIntegrationService.USERNAME_SETTING, "owner",
				CloudIntegrationService.PASSWORD_SETTING, "Secret123",
				EgaugeCloudDatumStreamService.GRANULARITY_SETTING, "60"
		));
		// @formatter:on

		given(integrationDao.integrationForDatumStream(datumStream.getId())).willReturn(integration);

		// pre-populate device register cache to avoid HTTP request
		CloudDataValue tempReg = dataValue(List.of(deviceId, "temp"), "temp",
				Map.of("type", "T", "idx", 8));
		deviceRegistersCache.put(accessTokenRegistrationId(datumStream, integration),
				new CloudDataValue[] { tempReg });

		// no access token available, so must authenticate to /api/auth/unauthorized
		server.enqueue(new MockResponse().setResponseCode(HttpStatus.NOT_FOUND.value())
				.setHeader(CONTENT_TYPE, TEXT_HTML_VALUE).setBody("""
						<html>
						This should have been JSON, but eGauge returns HTML.
						</html>
						"""));

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> {
				service.latestDatum(datumStream);
			}, "Should throw RemoteServiceException")
			.isInstanceOf(RemoteServiceException.class)
			.cause()
			.as("Cause is a HttpClientErrorException")
			.asInstanceOf(type( HttpClientErrorException.class))
			.returns(HttpStatus.NOT_FOUND, from(HttpClientErrorException::getStatusCode))
			;

		// THEN
		and.then(server.getRequestCount())
			.as("Single HTTP request made")
			.isEqualTo(1)
			;

		and.then(server.takeRequest())
			.isNotNull()
			.returns(urlPath(deviceId, AUTH_UNAUTHORIZED_PATH), from(RecordedRequest::getPath))
			;
		// @formatter:on
	}

	@Test
	public void datum_authExpired() throws Exception {
		// GIVEN
		final String deviceId = randomString();

		final String baseUrl = server.url("").toString() + "/{deviceId}";

		// configure integration
		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				CloudIntegrationService.BASE_URL_SETTING, baseUrl
		));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final CloudDatumStreamPropertyConfiguration c1p1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "temp", Reference,
				componentValueRef(deviceId, "temp"));
		c1p1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(c1p1));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);
		// @formatter:off
		datumStream.setServiceProps(Map.of(
				EgaugeCloudDatumStreamService.DEVICE_ID_FILTER, deviceId,
				CloudIntegrationService.USERNAME_SETTING, "owner",
				CloudIntegrationService.PASSWORD_SETTING, "Secret123",
				EgaugeCloudDatumStreamService.GRANULARITY_SETTING, "60"
		));
		// @formatter:on

		given(integrationDao.integrationForDatumStream(datumStream.getId())).willReturn(integration);

		// pre-populate device register cache to avoid HTTP request
		CloudDataValue tempReg = dataValue(List.of(deviceId, "temp"), "temp",
				Map.of("type", "T", "idx", 8));
		deviceRegistersCache.put(accessTokenRegistrationId(datumStream, integration),
				new CloudDataValue[] { tempReg });

		// make access token available
		ClientAccessTokenEntity accessToken = new ClientAccessTokenEntity(TEST_USER_ID,
				accessTokenRegistrationId(datumStream, integration), "owner", Instant.now(), "Bearer",
				"TOKEN".getBytes(StandardCharsets.UTF_8), clock.instant().minus(5L, ChronoUnit.MINUTES),
				clock.instant().plus(1, ChronoUnit.HOURS));
		given(clientAccessTokenDao.get(accessToken.getId())).willReturn(accessToken);

		// list registers fails with 401
		server.enqueue(new MockResponse().setResponseCode(HttpStatus.UNAUTHORIZED.value())
				.setHeader(CONTENT_TYPE, APPLICATION_JSON_VALUE).setBody("""
						{"rlm":"eGauge Administration","nnc":"eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.\
						eyJubmMiOiJmMjUzMTUwM2FmOTE4MTA2IiwiYmVnIjoxNzMwMzE1Mjg0LCJsdG0iOjYwfQ.kFq3\
						9D6E9qZfmoidLXrm2lHhqh7Rv-FfpZd6lmJGEKo","error":"Authentication required."}
						"""));

		// and so login and get new token
		final String jwt = """
				eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJybG0iOiJlR2F1Z2UgQWRtaW5pc3RyYXRpb24iLCJ1c\
				3IiOiJvd25lciIsImJlZyI6MTczMDMxNTI4NCwibHRtIjo2MDAsImdlbiI6MH0.BKuK9KGnXfhL7y8wv1u\
				-TTKd_bsnzZjpdWvFopznT3s""";
		server.enqueue(new MockResponse().setResponseCode(HttpStatus.OK.value())
				.setHeader(CONTENT_TYPE, APPLICATION_JSON_VALUE).setBody("""
						{"jwt":"%s","rights":["save"]}
						""".formatted(jwt)));

		// and finally request the register data again
		server.enqueue(new MockResponse().setResponseCode(HttpStatus.OK.value())
				.setHeader(CONTENT_TYPE, APPLICATION_JSON_VALUE)
				.setBody(utf8StringResource("egauge-register-data-02.json", getClass())));

		// then save the new token
		given(clientAccessTokenDao.save(any())).willReturn(accessToken.getId());

		// WHEN
		Iterable<Datum> result = service.latestDatum(datumStream);

		// THEN
		// @formatter:off
		then(clientAccessTokenDao).should().save(clientAccessTokenCaptor.capture());
		and.then(clientAccessTokenCaptor.getValue())
			.as("Access token saved for client")
			.isEqualTo(accessToken)
			.as("JWT from login response saved as token")
			.returns(jwt, from(ClientAccessTokenEntity::getAccessTokenValue))
			;

		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(1)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), Datum::getKind)
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), Datum::getObjectId)
					.as("Datum source ID is from DatumStream configuration")
					.returns(datumStream.getSourceId(), Datum::getSourceId)
					;
			})
			.satisfies(list -> {
				// inverter
				and.then(list).element(0)
					.as("Timestamp from register data delta difference, leading value")
					.returns(Instant.ofEpochSecond(1678391100L), from(Datum::getTimestamp))
					.as("Datum samples from register data")
					.returns(new DatumSamples(Map.of(
								"temp", new BigDecimal("5.335")
							),null , null),
						Datum::asSampleOperations)
					;
			})
			;

		and.then(server.getRequestCount())
			.as("HTTP requests made")
			.isEqualTo(3)
			;

		final Instant endDate = clock.instant();
		final Instant startDate = endDate.minusSeconds(60);
		final URI registerDataUri = fromUriString(baseUrl)
			.path(REGISTER_URL_PATH)
			.queryParam("raw")
			.queryParam("virtual", "value")
			.queryParam("reg", "8")
			.queryParam("time", "%s:60:%s".formatted(startDate.getEpochSecond(), endDate.getEpochSecond()))
			.buildAndExpand(deviceId)
			.toUri();

		and.then(server.takeRequest())
			.isNotNull()
			.as("HTTP request to list registers for 'most recent' time period")
			.returns(registerDataUri, from(req -> req.getRequestUrl().uri()))
			;

		final URI loginUri = fromUriString(baseUrl)
			.path(AUTH_LOGIN_PATH)
			.buildAndExpand(deviceId)
			.toUri();

		and.then(server.takeRequest())
			.isNotNull()
			.as("HTTP request to get token, using nonce from previous response")
			.returns(loginUri, from(req -> req.getRequestUrl().uri()))
			// TODO verify computed credentials
			;

		and.then(server.takeRequest())
			.isNotNull()
			.as("HTTP request to retry list registers")
			.returns(registerDataUri, from(req -> req.getRequestUrl().uri()))
			.as("Includes bearer JWT token Authorization header")
			.returns("Bearer " +jwt, from(req -> req.getHeader(HttpHeaders.AUTHORIZATION)))
			;

		// @formatter:on
	}

	private CloudIntegrationConfiguration integration(String path) {
		final var result = new CloudIntegrationConfiguration(TEST_USER_ID, randomLong(), now(),
				randomString(), randomString());
		result.setServiceProps(Map.of(CloudIntegrationService.BASE_URL_SETTING,
				server.url(path).toString() + "/{deviceId}"));
		return result;
	}

	private CloudDatumStreamConfiguration datumStream(CloudIntegrationConfiguration integration,
			String deviceId) {
		final var result = new CloudDatumStreamConfiguration(TEST_USER_ID, randomLong(), now(),
				randomString(), randomString(), ObjectDatumKind.Node);
		result.setDatumStreamMappingId(randomLong());
		result.setObjectId(randomLong());
		result.setSourceId(randomString());
		// @formatter:off
		result.setServiceProps(Map.of(
				EgaugeCloudDatumStreamService.DEVICE_ID_FILTER, deviceId,
				CloudIntegrationService.USERNAME_SETTING, "owner",
				CloudIntegrationService.PASSWORD_SETTING, "Secret123"
		));
		// @formatter:on
		given(datumStreamDao.get(result.getId())).willReturn(result);
		given(integrationDao.integrationForDatumStream(result.getId())).willReturn(integration);
		return result;
	}

	/**
	 * The login of a datum stream is not sent to the server of an integration
	 * it does not use.
	 */
	@Test
	public void dataValues_otherIntegration() {
		// GIVEN
		final CloudIntegrationConfiguration integration = integration("own");
		final CloudIntegrationConfiguration otherIntegration = integration("other");
		final CloudDatumStreamConfiguration datumStream = datumStream(integration, randomString());
		given(integrationDao.get(otherIntegration.getId())).willReturn(otherIntegration);

		// a saved login that is not expired
		lenient().when(clientAccessTokenDao.get(any())).thenAnswer(invocation -> {
			final UserStringStringCompositePK id = invocation.getArgument(0);
			return new ClientAccessTokenEntity(id, clock.instant(), "Bearer",
					"TOKEN".getBytes(StandardCharsets.UTF_8), clock.instant(),
					clock.instant().plus(1, ChronoUnit.HOURS));
		});
		server.enqueue(new MockResponse().setResponseCode(HttpStatus.OK.value())
				.setHeader(CONTENT_TYPE, APPLICATION_JSON_VALUE).setBody("{}"));

		// WHEN
		final Map<String, ?> filters = Map.of(CloudDatumStreamService.DATUM_STREAM_ID_FILTER,
				datumStream.getConfigId());
		final Throwable thrown = catchThrowable(
				() -> service.dataValues(otherIntegration.getId(), filters));

		// THEN
		// @formatter:off
		and.then(server.getRequestCount())
			.as("Nothing sent to the server of the other integration")
			.isZero()
			;
		and.then(thrown)
			.as("Datum stream does not exist in the integration")
			.isInstanceOf(AuthorizationException.class)
			.hasFieldOrPropertyWithValue("reason", AuthorizationException.Reason.UNKNOWN_OBJECT)
			;
		// @formatter:on
	}

	/**
	 * A login of the same device and user on another server is not used.
	 */
	@Test
	public void dataValues_loginOfOtherServer() throws Exception {
		// GIVEN
		final String deviceId = randomString();
		final CloudIntegrationConfiguration integration = integration("own");
		final CloudDatumStreamConfiguration datumStream = datumStream(integration, deviceId);
		given(integrationDao.get(integration.getId())).willReturn(integration);

		// a saved login of the default eGauge server that is not expired
		final var savedLogin = new ClientAccessTokenEntity(TEST_USER_ID,
				userIdSystemIdentifier(TEST_USER_ID, CLOUD_INTEGRATION_SYSTEM_IDENTIFIER, deviceId),
				"owner", clock.instant(), "Bearer", "TOKEN".getBytes(StandardCharsets.UTF_8),
				clock.instant(), clock.instant().plus(1, ChronoUnit.HOURS));
		given(clientAccessTokenDao.get(any())).willAnswer(
				invocation -> savedLogin.getId().equals(invocation.getArgument(0)) ? savedLogin : null);

		for ( String body : List.of("{\"rlm\":\"r\",\"nnc\":\"n\"}", "{\"jwt\":\"NEW\"}", "{}") ) {
			server.enqueue(new MockResponse().setResponseCode(HttpStatus.OK.value())
					.setHeader(CONTENT_TYPE, APPLICATION_JSON_VALUE).setBody(body));
		}

		// WHEN
		service.dataValues(integration.getId(),
				Map.of(CloudDatumStreamService.DATUM_STREAM_ID_FILTER, datumStream.getConfigId()));

		// THEN
		final List<@Nullable String> authorizations = new ArrayList<>();
		for ( int i = 0, len = server.getRequestCount(); i < len; i++ ) {
			authorizations.add(server.takeRequest().getHeader(HttpHeaders.AUTHORIZATION));
		}
		// @formatter:off
		and.then(authorizations)
			.as("Logged in to the server of the integration, whose login is used")
			.containsExactly(null, null, "Bearer NEW")
			;
		// @formatter:on
	}

	private CloudDatumStreamConfiguration tempDatumStream(Long userId, String path, String deviceId) {
		final var integration = new CloudIntegrationConfiguration(userId, randomLong(), now(),
				randomString(), randomString());
		integration.setServiceProps(Map.of(CloudIntegrationService.BASE_URL_SETTING,
				server.url(path).toString() + "/{deviceId}"));
		given(integrationDao.get(integration.getId())).willReturn(integration);

		final var mapping = new CloudDatumStreamMappingConfiguration(userId, randomLong(), now(),
				randomString(), integration.getConfigId());
		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		final var prop = new CloudDatumStreamPropertyConfiguration(userId, mapping.getConfigId(), 1,
				now(), Instantaneous, "temp", Reference, componentValueRef(deviceId, "temp"));
		prop.setEnabled(true);
		given(datumStreamPropertyDao.findAll(userId, mapping.getConfigId(), null))
				.willReturn(List.of(prop));

		final var result = new CloudDatumStreamConfiguration(userId, randomLong(), now(), randomString(),
				randomString(), ObjectDatumKind.Node);
		result.setDatumStreamMappingId(mapping.getConfigId());
		result.setObjectId(randomLong());
		result.setSourceId(randomString());
		// @formatter:off
		result.setServiceProps(Map.of(
				EgaugeCloudDatumStreamService.DEVICE_ID_FILTER, deviceId,
				CloudIntegrationService.USERNAME_SETTING, "owner",
				CloudIntegrationService.PASSWORD_SETTING, "Secret123"
		));
		// @formatter:on
		given(integrationDao.integrationForDatumStream(result.getId())).willReturn(integration);
		return result;
	}

	/**
	 * The registers of a device are cached per account and server, so that one
	 * account can not provide the registers for the datum streams of another by
	 * using the same device ID with a server of its own.
	 */
	@ParameterizedTest
	// @formatter:off
	@CsvSource(delimiter = '|', textBlock = """
			# same account | same server | registers listed again
			true           | true        | false
			true           | false       | true
			false          | true        | true
			false          | false       | true
			""")
	// @formatter:on
	public void datum_registersCache(boolean sameAccount, boolean sameServer, boolean listedAgain)
			throws Exception {
		// GIVEN
		final String deviceId = randomString();
		final Long otherUserId = (sameAccount ? TEST_USER_ID : randomLong());
		final String otherPath = (sameServer ? "one" : "two");
		final CloudDatumStreamConfiguration datumStream = tempDatumStream(TEST_USER_ID, "one", deviceId);
		final CloudDatumStreamConfiguration otherDatumStream = tempDatumStream(otherUserId, otherPath,
				deviceId);

		// saved logins that are not expired
		given(clientAccessTokenDao.get(any())).willAnswer(invocation -> {
			final UserStringStringCompositePK id = invocation.getArgument(0);
			return new ClientAccessTokenEntity(id, clock.instant(), "Bearer",
					"TOKEN".getBytes(StandardCharsets.UTF_8), clock.instant(),
					clock.instant().plus(1, ChronoUnit.HOURS));
		});

		// the servers have different indexes for the same register
		final Map<String, Integer> registerIndexes = Map.of("one", 1, "two", 2);
		server.setDispatcher(new Dispatcher() {

			@Override
			public MockResponse dispatch(RecordedRequest request) {
				final var url = request.getRequestUrl();
				final String body = (url.queryParameter("reg") != null ? "{}" : """
						{"registers":[{"name":"temp","type":"T","idx":%d}]}
						""".formatted(registerIndexes.get(url.pathSegments().getFirst())));
				return new MockResponse().setResponseCode(HttpStatus.OK.value())
						.setHeader(CONTENT_TYPE, APPLICATION_JSON_VALUE).setBody(body);
			}
		});

		// WHEN
		service.latestDatum(datumStream);
		service.latestDatum(otherDatumStream);

		// THEN
		final List<String> requests = new ArrayList<>();
		for ( int i = 0, len = server.getRequestCount(); i < len; i++ ) {
			final var url = server.takeRequest().getRequestUrl();
			requests.add("%s: %s".formatted(url.pathSegments().getFirst(), url.queryParameter("reg")));
		}
		final List<String> expected = new ArrayList<>(List.of("one: null", "one: 1"));
		if ( listedAgain ) {
			expected.add("%s: null".formatted(otherPath));
		}
		expected.add("%s: %d".formatted(otherPath, registerIndexes.get(otherPath)));
		// @formatter:off
		and.then(requests)
			.as("Registers of own account and server used in data requests")
			.containsExactlyElementsOf(expected)
			;
		// @formatter:on
	}

	@Test
	public void datum_registers404() throws Exception {
		// GIVEN
		final String deviceId = randomString();

		final String baseUrl = server.url("").toString() + "/{deviceId}";

		// configure integration
		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				CloudIntegrationService.BASE_URL_SETTING, baseUrl
		));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final CloudDatumStreamPropertyConfiguration c1p1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "temp", Reference,
				componentValueRef(deviceId, "temp"));
		c1p1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(c1p1));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);
		// @formatter:off
		datumStream.setServiceProps(Map.of(
				EgaugeCloudDatumStreamService.DEVICE_ID_FILTER, deviceId,
				CloudIntegrationService.USERNAME_SETTING, "owner",
				CloudIntegrationService.PASSWORD_SETTING, "Secret123",
				EgaugeCloudDatumStreamService.GRANULARITY_SETTING, "60"
		));
		// @formatter:on

		given(integrationDao.integrationForDatumStream(datumStream.getId())).willReturn(integration);

		// pre-populate device register cache to avoid HTTP request
		CloudDataValue tempReg = dataValue(List.of(deviceId, "temp"), "temp",
				Map.of("type", "T", "idx", 8));
		deviceRegistersCache.put(accessTokenRegistrationId(datumStream, integration),
				new CloudDataValue[] { tempReg });

		// make access token available
		ClientAccessTokenEntity accessToken = new ClientAccessTokenEntity(TEST_USER_ID,
				accessTokenRegistrationId(datumStream, integration), "owner", Instant.now(), "Bearer",
				"TOKEN".getBytes(StandardCharsets.UTF_8), clock.instant().minus(5L, ChronoUnit.MINUTES),
				clock.instant().plus(1, ChronoUnit.HOURS));
		given(clientAccessTokenDao.get(accessToken.getId())).willReturn(accessToken);

		// list registers fails with 404
		server.enqueue(new MockResponse().setResponseCode(HttpStatus.NOT_FOUND.value())
				.setHeader(CONTENT_TYPE, TEXT_HTML_VALUE).setBody("""
						<html>
						This should have been JSON, but eGauge returns HTML.
						</html>
						"""));

		// WHEN
		// @formatter:off
		and.thenThrownBy(() -> {
				service.latestDatum(datumStream);
			}, "Should throw RemoteServiceException")
			.isInstanceOf(RemoteServiceException.class)
			.cause()
			.as("Cause is a HttpClientErrorException")
			.asInstanceOf(type( HttpClientErrorException.class))
			.returns(HttpStatus.NOT_FOUND, from(HttpClientErrorException::getStatusCode))
			;

		// THEN
		and.then(server.getRequestCount())
			.as("Single HTTP request made")
			.isEqualTo(1)
			;

		final Instant endDate = clock.instant();
		final Instant startDate = endDate.minusSeconds(60);
		final URI registerDataUri = fromUriString(baseUrl)
			.path(REGISTER_URL_PATH)
			.queryParam("raw")
			.queryParam("virtual", "value")
			.queryParam("reg", "8")
			.queryParam("time", "%s:60:%s".formatted(startDate.getEpochSecond(), endDate.getEpochSecond()))
			.buildAndExpand(deviceId)
			.toUri();

		and.then(server.takeRequest())
			.isNotNull()
			.as("HTTP request to list registers for 'most recent' time period")
			.returns(registerDataUri, from(req -> req.getRequestUrl().uri()))
			;
		// @formatter:on
	}

}
