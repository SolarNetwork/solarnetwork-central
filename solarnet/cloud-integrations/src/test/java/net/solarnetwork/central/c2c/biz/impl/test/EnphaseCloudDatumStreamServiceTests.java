/* ==================================================================
 * EnphaseCloudDatumStreamServiceTests.java - 4/03/2025 7:46:05 am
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

package net.solarnetwork.central.c2c.biz.impl.test;

import static java.time.Instant.now;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.API_KEY_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_ID_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_REFRESH_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseCloudDatumStreamService.DEVICE_REPORTING_MAXIMUM_LAG_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseCloudDatumStreamService.END_AT_PARAM;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseCloudDatumStreamService.GRANULARITY_PARAM;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseCloudDatumStreamService.START_AT_PARAM;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseCloudDatumStreamService.SYSTEM_DEVICE_ID;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseCloudIntegrationService.MAX_PAGE_SIZE;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseDeviceType.Inverter;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseDeviceType.Meter;
import static net.solarnetwork.central.c2c.biz.impl.EnphaseGranularity.FifteenMinute;
import static net.solarnetwork.central.c2c.biz.impl.test.CloudIntegrationTestUtils.timeGapValidationMetadata;
import static net.solarnetwork.central.c2c.biz.impl.test.CloudIntegrationTestUtils.timeGapValidationPropertyMetadata;
import static net.solarnetwork.central.c2c.domain.CloudDatumStreamValueType.Reference;
import static net.solarnetwork.central.datum.domain.DatumValidationType.TIME_GAP_VALIDATION_TYPE;
import static net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata.emptyMeta;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.test.CommonTestUtils.utf8StringResource;
import static net.solarnetwork.codec.jackson.JsonUtils.getObjectFromJSON;
import static net.solarnetwork.domain.datum.DatumSamplesType.Instantaneous;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;
import static org.springframework.security.crypto.encrypt.Encryptors.noOpText;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType;
import org.springframework.web.util.UriComponentsBuilder;
import org.threeten.extra.MutableClock;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.BaseCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.BasicCloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.EnphaseCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.EnphaseCloudIntegrationService;
import net.solarnetwork.central.c2c.biz.impl.EnphaseDeviceType;
import net.solarnetwork.central.c2c.biz.impl.EnphaseGranularity;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationsUserEvents;
import net.solarnetwork.central.common.http.HttpUserEvents;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.v2.dao.BasicObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.DatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.test.MockRestClient;
import net.solarnetwork.dao.DateRangeCriteria;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumAuxiliaryRecord;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;
import net.solarnetwork.domain.datum.DatumProperties;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.service.RemoteServiceException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Test cases for the {@link EnphaseCloudDatumStreamService} class.
 *
 * @author matt
 * @version 1.3
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class EnphaseCloudDatumStreamServiceTests implements CloudIntegrationsUserEvents, HttpUserEvents {

	private static final Long TEST_USER_ID = randomLong();

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Captor
	private ArgumentCaptor<LogEventInfo> eventCaptor;

	private MockRestClient http;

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
	private DatumEntityDao datumDao;

	@Captor
	private ArgumentCaptor<DatumCriteria> datumCriteriaCaptor;

	private MutableClock clock = MutableClock.of(Instant.now().truncatedTo(ChronoUnit.DAYS), UTC);

	private CloudIntegrationsExpressionService expressionService;

	private EnphaseCloudDatumStreamService service;

	@BeforeEach
	public void setup() {
		http = MockRestClient.create();
		expressionService = new BasicCloudIntegrationsExpressionService(nodeOwnershipDao);
		service = new EnphaseCloudDatumStreamService(userEventAppenderBiz, encryptor, expressionService,
				integrationDao, datumStreamDao, datumStreamMappingDao, datumStreamPropertyDao,
				http.client(), oauthClientManager, clock, null);

		ResourceBundleMessageSource msg = new ResourceBundleMessageSource();
		msg.setBasenames(EnphaseCloudIntegrationService.class.getName(),
				BaseCloudDatumStreamService.class.getName());
		service.setMessageSource(msg);
	}

	@Test
	public void dataValues_root() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-systems-01.json", getClass()), ObjectNode.class);
		http.respondJson(resJson);

		// WHEN

		Iterable<CloudDataValue> results = service.dataValues(integration.getId(), Map.of());

		// THEN
		// @formatter:off
		then(oauthClientManager).should().authorize(authRequestCaptor.capture());

		and.then(authRequestCaptor.getValue())
			.as("OAuth request provided")
			.isNotNull()
			.as("No OAuth2AuthorizedClient provided")
			.returns(null, from(OAuth2AuthorizeRequest::getAuthorizedClient))
			.as("Client registration ID is configuration system identifier")
			.returns(integration.systemIdentifier(), OAuth2AuthorizeRequest::getClientRegistrationId)
			;

		final URI listSystems = UriComponentsBuilder.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudIntegrationService.LIST_SYSTEMS_PATH)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(EnphaseCloudIntegrationService.PAGE_SIZE_PARAM, MAX_PAGE_SIZE)
				.queryParam(EnphaseCloudIntegrationService.PAGE_PARAM, 1).buildAndExpand().toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystems, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION, "Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		and.then(results)
			.as("Result generated")
			.hasSize(2)
			.satisfies(l -> {
				and.then(l).element(0)
					.as("System name parsed")
					.returns("Site 1", from(CloudDataValue::getName))
					.as("System ID parsed")
					.returns(List.of("2875"), from(CloudDataValue::getIdentifiers))
					.as("Reference not returned for intermediate value")
					.returns(null, from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"tz", "US/Eastern",
							"l", "Anytown",
							"st", "MD",
							"postalCode", "20906",
							"c", "US",
							"lastSeenAt", Instant.ofEpochSecond(1740976229)
							))
					;
				and.then(l).element(1)
					.as("System name parsed")
					.returns("Site 2", from(CloudDataValue::getName))
					.as("System ID parsed")
					.returns(List.of("5254"), from(CloudDataValue::getIdentifiers))
					.as("Reference not returned for intermediate value")
					.returns(null, from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"tz", "US/Eastern",
							"l", "Greenwich",
							"st", "CT",
							"postalCode", "06831",
							"c", "US",
							"lastSeenAt", Instant.ofEpochSecond(1740978304)
							))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void dataValues_root_nullValues() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-systems-02.json", getClass()), ObjectNode.class);
		http.respondJson(resJson);

		// WHEN

		Iterable<CloudDataValue> results = service.dataValues(integration.getId(), Map.of());

		// THEN
		// @formatter:off
		then(oauthClientManager).should().authorize(authRequestCaptor.capture());

		and.then(authRequestCaptor.getValue())
			.as("OAuth request provided")
			.isNotNull()
			.as("No OAuth2AuthorizedClient provided")
			.returns(null, from(OAuth2AuthorizeRequest::getAuthorizedClient))
			.as("Client registration ID is configuration system identifier")
			.returns(integration.systemIdentifier(), OAuth2AuthorizeRequest::getClientRegistrationId)
			;

		final URI listSystems = UriComponentsBuilder.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudIntegrationService.LIST_SYSTEMS_PATH)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(EnphaseCloudIntegrationService.PAGE_SIZE_PARAM, MAX_PAGE_SIZE)
				.queryParam(EnphaseCloudIntegrationService.PAGE_PARAM, 1).buildAndExpand().toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystems, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION, "Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		and.then(results)
			.as("Result generated")
			.hasSize(15)
			.satisfies(l -> {
				and.then(l).element(0)
					.as("System name parsed")
					.returns("Sys 1", from(CloudDataValue::getName))
					.as("System ID parsed")
					.returns(List.of("1000000"), from(CloudDataValue::getIdentifiers))
					.as("Reference not returned for intermediate value")
					.returns(null, from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"tz", "US/Eastern",
							"l", "Washington",
							"st", "DC",
							"postalCode", "20017",
							"c", "US",
							"lastSeenAt", Instant.ofEpochSecond(1775142194)
							))
					;
				and.then(l).element(9)
					.as("System name parsed")
					.returns("Sys 10", from(CloudDataValue::getName))
					.as("System ID parsed")
					.returns(List.of("1000009"), from(CloudDataValue::getIdentifiers))
					.as("Reference not returned for intermediate value")
					.returns(null, from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"tz", "US/Eastern",
							"l", "Washington",
							"st", "DC",
							"postalCode", "20018",
							"c", "US"
							))
					;
			})
			;
		// @formatter:on
	}

	private String refValue(List<String> idents) {
		return idents.stream().collect(Collectors.joining("/", "/", ""));
	}

	@Test
	public void dataValues_system() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final String systemId = randomLong().toString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-devices-01.json", getClass()), ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		Iterable<CloudDataValue> results = service.dataValues(integration.getId(),
				Map.of(EnphaseCloudDatumStreamService.SYSTEM_ID_FILTER, systemId));

		// THEN
		// @formatter:off
		then(oauthClientManager).should().authorize(authRequestCaptor.capture());

		and.then(authRequestCaptor.getValue())
			.as("OAuth request provided")
			.isNotNull()
			.as("No OAuth2AuthorizedClient provided")
			.returns(null, from(OAuth2AuthorizeRequest::getAuthorizedClient))
			.as("Client registration ID is configuration system identifier")
			.returns(integration.systemIdentifier(), OAuth2AuthorizeRequest::getClientRegistrationId)
			;

		final URI listSystemDevices = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.SYSTEM_DEVICES_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for system devices")
			.returns(listSystemDevices, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION, "Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		and.then(results)
			.as("Result generated for system")
			.hasSize(12)
			.satisfies(l -> {
				var siteInvDevRepIdents = List.of(systemId, Inverter.getKey(), SYSTEM_DEVICE_ID, "DevicesReporting");
				and.then(l).element(0)
					.as("Inverter devices reporting")
					.returns("Devices reporting", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteInvDevRepIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteInvDevRepIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteInvWIdents = List.of(systemId, Inverter.getKey(), SYSTEM_DEVICE_ID, "W");
				and.then(l).element(1)
					.as("Inverter power")
					.returns("Active power", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteInvWIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteInvWIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteInvWhIdents = List.of(systemId, Inverter.getKey(), SYSTEM_DEVICE_ID, "Wh");
				and.then(l).element(2)
					.as("Inverter energy")
					.returns("Active energy", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteInvWhIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteInvWhIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetDevRepIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "DevicesReporting");
				and.then(l).element(3)
					.as("Meter devices reporting")
					.returns("Devices reporting", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetDevRepIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetDevRepIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetWIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "W");
				and.then(l).element(4)
					.as("Meter power")
					.returns("Active power", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetWIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetWIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetWhExpIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "WhExp");
				and.then(l).element(5)
					.as("Meter energy")
					.returns("Active energy exported", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetWhExpIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetWhExpIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetPhaseWAIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "PWA");
				and.then(l).element(6)
					.as("Meter phase power A")
					.returns("Phase active power - A", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetPhaseWAIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetPhaseWAIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetPhaseWBIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "PWB");
				and.then(l).element(7)
					.as("Meter phase power B")
					.returns("Phase active power - B", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetPhaseWBIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetPhaseWBIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetPhaseWCIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "PWC");
				and.then(l).element(8)
					.as("Meter phase power C")
					.returns("Phase active power - C", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetPhaseWCIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetPhaseWCIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetPhaseWhExpAIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "PWhExpA");
				and.then(l).element(9)
					.as("Meter phase energy A")
					.returns("Phase active energy exported - A", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetPhaseWhExpAIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetPhaseWhExpAIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetPhaseWhExpBIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "PWhExpB");
				and.then(l).element(10)
					.as("Meter phase energy B")
					.returns("Phase active energy exported - B", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetPhaseWhExpBIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetPhaseWhExpBIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
				var siteMetPhaseWhExpCIdents = List.of(systemId, Meter.getKey(), SYSTEM_DEVICE_ID, "PWhExpC");
				and.then(l).element(11)
					.as("Meter phase energy C")
					.returns("Phase active energy exported - C", from(CloudDataValue::getName))
					.as("Identifiers provided")
					.returns(siteMetPhaseWhExpCIdents, from(CloudDataValue::getIdentifiers))
					.as("Reference provided")
					.returns(refValue(siteMetPhaseWhExpCIdents), from(CloudDataValue::getReference))
					.as("No metadata provided")
					.returns(null, from(CloudDataValue::getMetadata))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					;
			})
			;
		// @formatter:on
	}

	private static String systemComponentValueRef(Long systemId, EnphaseDeviceType type,
			String fieldName) {
		return "/%d/%s/%s/%s".formatted(systemId, type.getKey(), SYSTEM_DEVICE_ID, fieldName);
	}

	private static String systemPlaceholderComponentValueRef(EnphaseDeviceType type, String fieldName) {
		return "/{systemId}/%s/%s/%s".formatted(type.getKey(), SYSTEM_DEVICE_ID, fieldName);
	}

	@Test
	public void datum_systemOnly_inverter() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemComponentValueRef(systemId, Inverter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String fieldName2 = "Wh";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Inverter, fieldName2));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-inverter-01.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1738420800L));
		filter.setEndDate(Instant.ofEpochSecond(1738423200L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request inverter data
		final URI listSystemInverterTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.INVERTER_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(GRANULARITY_PARAM, EnphaseGranularity.forQueryDateRange(filter.getStartDate(), filter.getEndDate()).getKey())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystemInverterTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION, "Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		String expectedSourceId = datumStream.getSourceId() + "/%d/%s/%s".formatted(systemId, Inverter.getKey(), SYSTEM_DEVICE_ID);
		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(3)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(expectedSourceId, from(Datum::getSourceId))
					;
			})
			.satisfies(list -> {
				DatumSamples expectedSamples1 = new DatumSamples();
				expectedSamples1.putInstantaneousSampleValue("watts", 744);
				expectedSamples1.putInstantaneousSampleValue("wh", 62);

				and.then(list)
					.element(0)
					.as("Datum timestampfrom JSON response")
					.returns(Instant.ofEpochSecond(1738421700), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples1, from(Datum::asSampleOperations))
					;

				DatumSamples expectedSamples2 = new DatumSamples();
				expectedSamples2.putInstantaneousSampleValue("watts", 1020);
				expectedSamples2.putInstantaneousSampleValue("wh", 85);

				and.then(list)
					.element(1)
					.as("Datum timestamp from JSON response")
					.returns(Instant.ofEpochSecond(1738422000), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples2, from(Datum::asSampleOperations))
					;

				DatumSamples expectedSamples3 = new DatumSamples();
				expectedSamples3.putInstantaneousSampleValue("watts", 1668);
				expectedSamples3.putInstantaneousSampleValue("wh", 139);

				and.then(list)
					.element(2)
					.as("Datum timestamp from JSON response")
					.returns(Instant.ofEpochSecond(1738422300), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples3, from(Datum::asSampleOperations))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is next 15min tick of filter end date")
			.returns(FifteenMinute.nextTickStart(FifteenMinute.tickStart(filter.getEndDate(), UTC), UTC),
					from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter not provided")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_inverter_mappedSourceId() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		final String inv1SourceId = "inv/1";

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemComponentValueRef(systemId, Inverter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1));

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
				CloudDatumStreamService.SOURCE_ID_MAP_SETTING, Map.of(
						"/%d/%s/%s".formatted(systemId, EnphaseDeviceType.Inverter.getKey(), SYSTEM_DEVICE_ID), inv1SourceId
						)
				));
		// @formatter:on

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-inverter-01.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1738420800L));
		filter.setEndDate(Instant.ofEpochSecond(1738423200L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request inverter data
		final URI listSystemInverterTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.INVERTER_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(GRANULARITY_PARAM, EnphaseGranularity.forQueryDateRange(filter.getStartDate(), filter.getEndDate()).getKey())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystemInverterTelemetry, from(HttpRequest::getURI))
			;

		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(3)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(inv1SourceId, from(Datum::getSourceId))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_inverter_systemIdPlaceholder() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemPlaceholderComponentValueRef(Inverter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);
		datumStream.setServiceProps(
				Map.of(CloudDatumStreamMappingConfiguration.PLACEHOLDERS_SERVICE_PROPERTY,
						Map.of(EnphaseCloudDatumStreamService.SYSTEM_ID_FILTER, systemId)));

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-inverter-01.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1738420800L));
		filter.setEndDate(Instant.ofEpochSecond(1738423200L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request inverter data
		final URI listSystemInverterTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.INVERTER_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(GRANULARITY_PARAM, EnphaseGranularity.forQueryDateRange(filter.getStartDate(), filter.getEndDate()).getKey())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystemInverterTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION, "Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		String expectedSourceId = datumStream.getSourceId() + "/%d/%s/%s".formatted(systemId, Inverter.getKey(), SYSTEM_DEVICE_ID);
		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(3)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(expectedSourceId, from(Datum::getSourceId))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_inverter_upperCase() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemPlaceholderComponentValueRef(Inverter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);
		datumStream.setServiceProps(Map.of(EnphaseCloudDatumStreamService.UPPER_CASE_SOURCE_ID_SETTING,
				true, CloudDatumStreamMappingConfiguration.PLACEHOLDERS_SERVICE_PROPERTY,
				Map.of(EnphaseCloudDatumStreamService.SYSTEM_ID_FILTER, systemId)));

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-inverter-01.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1738420800L));
		filter.setEndDate(Instant.ofEpochSecond(1738423200L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request inverter data
		final URI listSystemInverterTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.INVERTER_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(GRANULARITY_PARAM, EnphaseGranularity.forQueryDateRange(filter.getStartDate(), filter.getEndDate()).getKey())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystemInverterTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		String expectedSourceId = (datumStream.getSourceId() + "/%d/%s/%s".formatted(systemId, Inverter.getKey(), SYSTEM_DEVICE_ID)).toUpperCase();
		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(3)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(expectedSourceId, from(Datum::getSourceId))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_inverter_lastReportAtBeforeQueryEndDate() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemComponentValueRef(systemId, Inverter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-inverter-02.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1738420800L));
		filter.setEndDate(Instant.ofEpochSecond(1738423200L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request inverter data
		final URI listSystemInverterTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.INVERTER_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(GRANULARITY_PARAM, EnphaseGranularity.forQueryDateRange(filter.getStartDate(), filter.getEndDate()).getKey())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystemInverterTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is next 15min tick of filter end date")
			.returns(FifteenMinute.nextTickStart(FifteenMinute.tickStart(filter.getEndDate(), UTC), UTC),
					from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter provided")
			.isNotNull()
			.as("Next query start date is last_report_at value from JSON, aligned to 15min tick")
			.returns(FifteenMinute.tickStart(Instant.ofEpochSecond(1738422360L), UTC), from(DateRangeCriteria::getStartDate))
			.as("Next query end date is not provided")
			.returns(null, from(DateRangeCriteria::getEndDate))
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_inverter_lastEnergyAtBeforeQueryEndDate() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemComponentValueRef(systemId, Inverter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-inverter-03.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1738420800L));
		filter.setEndDate(Instant.ofEpochSecond(1738423200L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request inverter data
		final URI listSystemInverterTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.INVERTER_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(GRANULARITY_PARAM, EnphaseGranularity.forQueryDateRange(filter.getStartDate(), filter.getEndDate()).getKey())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystemInverterTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is next 15min tick of filter end date")
			.returns(FifteenMinute.nextTickStart(FifteenMinute.tickStart(filter.getEndDate(), UTC), UTC),
					from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter provided")
			.isNotNull()
			.as("Next query start date is last_energy_at value from JSON, aligned to 15min tick")
			.returns(FifteenMinute.tickStart(Instant.ofEpochSecond(1738422300L), UTC), from(DateRangeCriteria::getStartDate))
			.as("Next query end date is not provided")
			.returns(null, from(DateRangeCriteria::getEndDate))
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_meter() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemComponentValueRef(systemId, Meter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String fieldName2 = "WhExp";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Meter, fieldName2));
		prop2.setScale(0);
		prop2.setEnabled(true);

		final String fieldName3 = "PWA";
		final CloudDatumStreamPropertyConfiguration prop3 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_a", Reference,
				systemComponentValueRef(systemId, Meter, fieldName3));
		prop3.setScale(0);
		prop3.setEnabled(true);

		final String fieldName4 = "PWB";
		final CloudDatumStreamPropertyConfiguration prop4 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_b", Reference,
				systemComponentValueRef(systemId, Meter, fieldName4));
		prop4.setScale(0);
		prop4.setEnabled(true);

		final String fieldName5 = "PWC";
		final CloudDatumStreamPropertyConfiguration prop5 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_c", Reference,
				systemComponentValueRef(systemId, Meter, fieldName5));
		prop5.setScale(0);
		prop5.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2, prop3, prop4, prop5));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-rgm-01.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1741087800L));
		filter.setEndDate(Instant.ofEpochSecond(1741118400L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request meter data
		final URI listSystemRgmTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.RGM_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(END_AT_PARAM, FifteenMinute.tickStart(filter.getEndDate(), UTC).getEpochSecond())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for RGM telemetry")
			.returns(listSystemRgmTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		String expectedSourceId = datumStream.getSourceId() + "/%d/%s/%s".formatted(systemId, Meter.getKey(), SYSTEM_DEVICE_ID);
		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(34)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(expectedSourceId, from(Datum::getSourceId))
					;
			})
			.satisfies(list -> {
				DatumSamples expectedSamples1 = new DatumSamples();
				expectedSamples1.putInstantaneousSampleValue("watts", (52 + 49 + 45) / 3);
				expectedSamples1.putInstantaneousSampleValue("watts_a", 52);
				expectedSamples1.putInstantaneousSampleValue("watts_b", 49);
				expectedSamples1.putInstantaneousSampleValue("watts_c", 45);
				expectedSamples1.putInstantaneousSampleValue("wh", 21);

				and.then(list)
					.element(2)
					.as("Datum timestampfrom JSON response")
					.returns(Instant.ofEpochSecond(1741090500L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples1, from(Datum::asSampleOperations))
					;

				DatumSamples expectedSamples2 = new DatumSamples();
				expectedSamples2.putInstantaneousSampleValue("watts", (140 + 137) / 2);
				expectedSamples2.putInstantaneousSampleValue("watts_a", 140);
				expectedSamples2.putInstantaneousSampleValue("watts_b", 137);
				expectedSamples2.putInstantaneousSampleValue("wh", 44);

				and.then(list)
					.element(3)
					.as("Datum timestamp from JSON response")
					.returns(Instant.ofEpochSecond(1741091400L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples2, from(Datum::asSampleOperations))
					;

				DatumSamples expectedSamples3 = new DatumSamples();
				expectedSamples3.putInstantaneousSampleValue("watts", (1244 + 1244) / 2);
				expectedSamples3.putInstantaneousSampleValue("watts_a", 1244);
				expectedSamples3.putInstantaneousSampleValue("watts_b", 1244);
				expectedSamples3.putInstantaneousSampleValue("wh", 544);

				and.then(list)
					.element(33)
					.as("Datum timestamp from JSON response")
					.returns(Instant.ofEpochSecond(1741118400L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples3, from(Datum::asSampleOperations))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is 15min tick of filter end date")
			.returns(FifteenMinute.tickStart(filter.getEndDate(), UTC), from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter not provided")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_meter_nullMeterIntervalData() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemComponentValueRef(systemId, Meter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String fieldName2 = "WhExp";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Meter, fieldName2));
		prop2.setScale(0);
		prop2.setEnabled(true);

		final String fieldName3 = "PWA";
		final CloudDatumStreamPropertyConfiguration prop3 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_a", Reference,
				systemComponentValueRef(systemId, Meter, fieldName3));
		prop3.setScale(0);
		prop3.setEnabled(true);

		final String fieldName4 = "PWB";
		final CloudDatumStreamPropertyConfiguration prop4 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_b", Reference,
				systemComponentValueRef(systemId, Meter, fieldName4));
		prop4.setScale(0);
		prop4.setEnabled(true);

		final String fieldName5 = "PWC";
		final CloudDatumStreamPropertyConfiguration prop5 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_c", Reference,
				systemComponentValueRef(systemId, Meter, fieldName5));
		prop5.setScale(0);
		prop5.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2, prop3, prop4, prop5));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-rgm-02.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1741087800L));
		filter.setEndDate(Instant.ofEpochSecond(1741118400L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request meter data
		final URI listSystemRgmTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.RGM_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(END_AT_PARAM, FifteenMinute.tickStart(filter.getEndDate(), UTC).getEpochSecond())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for RGM telemetry")
			.returns(listSystemRgmTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		String expectedSourceId = datumStream.getSourceId() + "/%d/%s/%s".formatted(systemId, Meter.getKey(), SYSTEM_DEVICE_ID);
		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(286)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(expectedSourceId, from(Datum::getSourceId))
					;
			})
			.satisfies(list -> {
				DatumSamples expectedSamples1 = new DatumSamples();
				expectedSamples1.putInstantaneousSampleValue("wh", 183);

				and.then(list)
					.last()
					.as("Datum timestampfrom JSON response")
					.returns(Instant.ofEpochSecond(1747913400L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples1, from(Datum::asSampleOperations))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_meter_devicesReportingLag_withinMaxLag() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "WhExp";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Meter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String fieldName2 = "DevicesReporting";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "deviceCount", Reference,
				systemComponentValueRef(systemId, Meter, fieldName2));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-rgm-03.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		// set time to 15m after latest datum in data
		clock.setInstant(Instant.ofEpochSecond(1741093200L));

		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1741088700L));
		filter.setEndDate(Instant.ofEpochSecond(1741093333L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request meter data
		final URI listSystemRgmTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.RGM_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(END_AT_PARAM, clock.instant().getEpochSecond())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for RGM telemetry")
			.returns(listSystemRgmTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		String expectedSourceId = datumStream.getSourceId() + "/%d/%s/%s".formatted(systemId, Meter.getKey(), SYSTEM_DEVICE_ID);
		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(5)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(expectedSourceId, from(Datum::getSourceId))
					;
			})
			.satisfies(list -> {
				DatumSamples expectedSamples2 = new DatumSamples();
				expectedSamples2.putInstantaneousSampleValue("deviceCount", 2);
				expectedSamples2.putInstantaneousSampleValue("wh", 21);

				and.then(list)
					.element(2)
					.as("Datum timestampfrom JSON response")
					.returns(Instant.ofEpochSecond(1741090500L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples2, from(Datum::asSampleOperations))
					;

				DatumSamples expectedSamples4 = new DatumSamples();
				expectedSamples4.putInstantaneousSampleValue("deviceCount", 1);
				expectedSamples4.putInstantaneousSampleValue("wh", 97);

				and.then(list)
					.element(4)
					.as("Datum timestamp from JSON response")
					.returns(Instant.ofEpochSecond(1741092300L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples4, from(Datum::asSampleOperations))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is capped at clock date")
			.returns(clock.instant(), from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter provided to 'lag' with reported devices < total devices")
			.isNotNull()
			.as("Next query start date is earliest datum with reported_devices < total_devices")
			.returns(Instant.ofEpochSecond(1741090500L), from(DateRangeCriteria::getStartDate))
			.as("Next query end date is not provided")
			.returns(null, from(DateRangeCriteria::getEndDate))
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_meter_devicesReportingLag_partiallyOutsideMaxLag() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "WhExp";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Meter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1));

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
				// adjust the max lag from default of 2h to 30m, to affect resolved "next start" date
				DEVICE_REPORTING_MAXIMUM_LAG_SETTING, "PT30M"
			));
		// @formatter:on

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-rgm-03.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		// set time to 15m after latest datum in data
		clock.setInstant(Instant.ofEpochSecond(1741093200L));

		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1741088700L));
		filter.setEndDate(Instant.ofEpochSecond(1741093333L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request meter data
		final URI listSystemRgmTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.RGM_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(END_AT_PARAM, clock.instant().getEpochSecond())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for RGM telemetry")
			.returns(listSystemRgmTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(5)
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is capped at clock time")
			.returns(clock.instant(), from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter provided to 'lag' with reported devices < total devices")
			.isNotNull()
			.as("Next query start date is earliest datum with reported_devices < total_devices within max lag limit")
			.returns(Instant.ofEpochSecond(1741091400L), from(DateRangeCriteria::getStartDate))
			.as("Next query end date is not provided")
			.returns(null, from(DateRangeCriteria::getEndDate))
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_meter_devicesReportingLag_fullyOutsideMaxLag() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "WhExp";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Meter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-rgm-03.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// WHEN
		// set time to 2d after latest datum in data
		clock.setInstant(Instant.ofEpochSecond(1741092300L).plus(2, ChronoUnit.DAYS));

		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1741088700L));
		filter.setEndDate(Instant.ofEpochSecond(1741093333L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request meter data
		final URI listSystemRgmTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.RGM_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(END_AT_PARAM, FifteenMinute.nextTickStart(
						FifteenMinute.tickStart(filter.getEndDate(), UTC), UTC).getEpochSecond())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for RGM telemetry")
			.returns(listSystemRgmTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION, "Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(5)
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is next 15min tick of filter end date")
			.returns(FifteenMinute.nextTickStart(FifteenMinute.tickStart(filter.getEndDate(), UTC), UTC),
					from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter not provided")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void datum_systemOnly_meterAndInverter_devicesReportingLag_withinMaxLag() {
		// GIVEN
		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "WhExp";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Meter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String fieldName2 = "Wh";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Inverter, fieldName2));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1741088700L));
		filter.setEndDate(Instant.ofEpochSecond(1741093333L));

		// set time to 15m after latest datum in data
		clock.setInstant(Instant.ofEpochSecond(1741093200L));

		// list inverter data
		final URI listSystemInverterTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.INVERTER_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM,
						FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(GRANULARITY_PARAM, EnphaseGranularity
						.forQueryDateRange(filter.getStartDate(), filter.getEndDate()).getKey())
				.buildAndExpand(systemId).toUri();
		final JsonNode invterResJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-inverter-04.json", getClass()),
				ObjectNode.class);

		// request meter data
		final URI listSystemRgmTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.RGM_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM,
						FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(END_AT_PARAM, clock.instant().getEpochSecond()).buildAndExpand(systemId)
				.toUri();
		final JsonNode meterResJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-rgm-03.json", getClass()),
				ObjectNode.class);
		http.respondJson(invterResJson).respondJson(meterResJson);

		// WHEN

		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		and.then(http.requests()).as("HTTP requests made").hasSize(2);
		and.then(http.requests())
			.allSatisfy(req -> {
				and.then(req)
					.as("HTTP method is GET")
					.returns(HttpMethod.GET, from(HttpRequest::getMethod))
					.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
					.as("HTTP request includes OAuth Authorization header")
					.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
					;
			})
			.satisfies(reqs -> {
				and.then(reqs).element(0)
					.as("Request URI for inverter telemetry")
					.returns(listSystemInverterTelemetry, from(HttpRequest::getURI))
					;
				and.then(reqs).element(1)
					.as("Request URI for RGM telemetry")
					.returns(listSystemRgmTelemetry, from(HttpRequest::getURI))
					;
			})
			;

		String inverterExpectedSourceId = datumStream.getSourceId() + "/%d/%s/%s".formatted(systemId, Inverter.getKey(), SYSTEM_DEVICE_ID);
		and.then(result)
			.filteredOn(d -> inverterExpectedSourceId.equals(d.getSourceId()))
			.as("Datum parsed from HTTP response")
			.hasSize(5)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(inverterExpectedSourceId, from(Datum::getSourceId))
					;
			})
			.satisfies(list -> {
				DatumSamples expectedSamples2 = new DatumSamples();
				expectedSamples2.putInstantaneousSampleValue("wh", 139);

				and.then(list)
					.element(2)
					.as("Datum timestampfrom JSON response")
					.returns(Instant.ofEpochSecond(1741090500L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples2, from(Datum::asSampleOperations))
					;

				DatumSamples expectedSamples4 = new DatumSamples();
				expectedSamples4.putInstantaneousSampleValue("wh", 1);

				and.then(list)
					.element(4)
					.as("Datum timestamp from JSON response")
					.returns(Instant.ofEpochSecond(1741092300L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples4, from(Datum::asSampleOperations))
					;
			})
			;

		String meterExpectedSourceId = datumStream.getSourceId() + "/%d/%s/%s".formatted(systemId, Meter.getKey(), SYSTEM_DEVICE_ID);
		and.then(result)
			.filteredOn(d -> meterExpectedSourceId.equals(d.getSourceId()))
			.as("Datum parsed from HTTP response")
			.hasSize(5)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(meterExpectedSourceId, from(Datum::getSourceId))
					;
			})
			.satisfies(list -> {
				DatumSamples expectedSamples2 = new DatumSamples();
				expectedSamples2.putInstantaneousSampleValue("wh", 21);

				and.then(list)
					.element(2)
					.as("Datum timestampfrom JSON response")
					.returns(Instant.ofEpochSecond(1741090500L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples2, from(Datum::asSampleOperations))
					;

				DatumSamples expectedSamples4 = new DatumSamples();
				expectedSamples4.putInstantaneousSampleValue("wh", 97);

				and.then(list)
					.element(4)
					.as("Datum timestamp from JSON response")
					.returns(Instant.ofEpochSecond(1741092300L), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamples4, from(Datum::asSampleOperations))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is capped at clock date", from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter provided to 'lag' with reported devices < total devices")
			.isNotNull()
			.as("Next query start date is earliest inverter datum with reported_devices < total_devices")
			.returns(Instant.ofEpochSecond(1741089600L), from(DateRangeCriteria::getStartDate))
			.as("Next query end date is not provided")
			.returns(null, from(DateRangeCriteria::getEndDate))
			;
		// @formatter:on
	}

	@Test
	public void datum_timeJump_inverter() {
		// GIVEN
		service.setDatumDao(datumDao);

		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemComponentValueRef(systemId, Inverter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String fieldName2 = "Wh";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Inverter, fieldName2));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-inverter-01.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// lookup previous datum for first datum in result set
		final Instant firstDatumTs = Instant.ofEpochSecond(1738421700L);
		final Instant prevDatumTs = firstDatumTs.minus(100, ChronoUnit.HOURS);
		final String deviceRef = "/%d/%s/%s".formatted(systemId, Inverter.getKey(), SYSTEM_DEVICE_ID);
		final String expectedSourceId = datumStream.getSourceId() + deviceRef;
		final var prevDatum = new DatumEntity(new DatumPK(UUID.randomUUID(), prevDatumTs), null,
				new DatumProperties());
		given(datumDao.findFiltered(any()))
				.willReturn(
						new BasicObjectDatumStreamFilterResults<>(
								Map.of(prevDatum.streamId(), emptyMeta(prevDatum.streamId(), "UTC",
										datumStream.getKind(), nodeId, expectedSourceId)),
								List.of(prevDatum)));

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1738420800L));
		filter.setEndDate(Instant.ofEpochSecond(1738423200L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request inverter data
		final URI listSystemInverterTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.INVERTER_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(GRANULARITY_PARAM, EnphaseGranularity.forQueryDateRange(filter.getStartDate(), filter.getEndDate()).getKey())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(listSystemInverterTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION, "Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		// lookup prev datum
		then(datumDao).should().findFiltered(datumCriteriaCaptor.capture());
		and.then(datumCriteriaCaptor.getValue())
			.as("Prev datum query is for most recent")
			.returns(true, from(DatumCriteria::isMostRecent))
			.as("Prev datum query end date is first datum timestamp")
			.returns(firstDatumTs, from(DatumCriteria::getEndDate))
			.as("Prev datum query is for CloudDatumStream kind")
			.returns(datumStream.getKind(), from(DatumCriteria::getObjectKind))
			.as("Prev datum query is for CloudDatumStream object (node) ID")
			.returns(datumStream.getObjectId(), from(DatumCriteria::getNodeId))
			.as("Prev datum query is for expected source ID")
			.returns(expectedSourceId, from(DatumCriteria::getSourceId))
			;

		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(3)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(expectedSourceId, from(Datum::getSourceId))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is next 15min tick of filter end date")
			.returns(FifteenMinute.nextTickStart(FifteenMinute.tickStart(filter.getEndDate(), UTC), UTC),
					from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter not provided")
			.isNull()
			;

		then(userEventAppenderBiz).should(times(2)).addEvent(eq(TEST_USER_ID), eventCaptor.capture());
		var events = eventCaptor.getAllValues();
		and.then(events.get(0))
			.as("Event tags for HTTP req")
			.returns(new String[] {CLOUD_INTEGRATIONS_TAG, CLOUD_INTEGRATION_TAG, HTTP_TAG}, from(LogEventInfo::getTags))
			;
		and.then(events.get(1))
			.as("Event tags for data validation")
			.returns(DATUM_STREAM_DATA_VALIDATION_ERROR_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
			;

		// validate that Mark records created for time gap
		and.then(result.getAuxiliary())
			.as("Auxiliary records created for start/end time gap events")
			.hasSize(2)
			.allSatisfy(r -> {
				and.then(r)
					.as("Event type is Mark")
					.returns(DatumAuxiliaryType.Mark, from(DatumAuxiliaryRecord::getType))
					.as("Event kind is Cloud datum Stream kind")
					.returns(datumStream.getKind(), from(DatumAuxiliaryRecord::getKind))
					.as("Event object ID is Cloud Datum Stream ID")
					.returns(datumStream.getObjectId(), from(DatumAuxiliaryRecord::getObjectId))
					.as("Event for expected source")
					.returns(expectedSourceId, from(DatumAuxiliaryRecord::getSourceId))
					;
			})
			.satisfies(records -> {
				final Instant timeGapStartTs = prevDatumTs;
				final Instant timeGapEndTs = firstDatumTs;

				and.then(records).element(0, type(DatumAuxiliaryRecord.class))
					.as("Timestamp for time-gap start validation event datum")
					.returns(timeGapStartTs, from(DatumAuxiliaryRecord::getTimestamp))
					.extracting(DatumAuxiliaryRecord::getMetadata)
					.satisfies(meta -> {
						and.then(meta.getInfo())
							.as("Metadata for time-gap start event datum")
							.containsExactlyInAnyOrderEntriesOf(timeGapValidationMetadata())
							;
						and.then(meta.getPropertyInfo(TIME_GAP_VALIDATION_TYPE))
							.asInstanceOf(map(String.class, Object.class))
							.as("Property metadata for time-gap start event datum")
							.containsAllEntriesOf(timeGapValidationPropertyMetadata(
									deviceRef, listSystemInverterTelemetry, null, timeGapStartTs, timeGapEndTs, true, null))
							.as("Correlation ID provided")
							.containsKey(CORRELATION_ID_DATA_KEY)
							;
					})
					.extracting(GeneralDatumMetadata::getInfo, map(String.class, Object.class))
					;
				and.then(records).element(1, type(DatumAuxiliaryRecord.class))
					.as("Timestamp for time-gap end validation event datum")
					.returns(timeGapEndTs, from(DatumAuxiliaryRecord::getTimestamp))
					.extracting(DatumAuxiliaryRecord::getMetadata)
					.satisfies(meta -> {
						and.then(meta.getInfo())
							.as("Metadata for time-gap start event datum")
							.containsExactlyInAnyOrderEntriesOf(timeGapValidationMetadata())
							;
						and.then(meta.getPropertyInfo(TIME_GAP_VALIDATION_TYPE))
							.asInstanceOf(map(String.class, Object.class))
							.as("Property metadata for time-gap start event datum")
							.containsExactlyInAnyOrderEntriesOf(timeGapValidationPropertyMetadata(
									deviceRef, listSystemInverterTelemetry, null, timeGapStartTs, timeGapEndTs, false,
									records.toArray(DatumAuxiliaryRecord[]::new)[0].getMetadata().getInfoString(
											TIME_GAP_VALIDATION_TYPE, CORRELATION_ID_DATA_KEY)))
							.as("Correlation ID provided")
							.containsKey(CORRELATION_ID_DATA_KEY)
							;
					})
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datum_timeJump_meter() {
		// GIVEN
		service.setDatumDao(datumDao);

		final String tokenUri = "https://example.com/oauth/token";
		final String apiKey = randomString();
		final String clientId = randomString();
		final String clientSecret = randomString();
		final String accessToken = randomString();
		final String refreshToken = randomString();
		final Long systemId = randomLong();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				API_KEY_SETTING, apiKey,
				OAUTH_CLIENT_ID_SETTING, clientId,
				OAUTH_ACCESS_TOKEN_SETTING, accessToken,
				OAUTH_REFRESH_TOKEN_SETTING, refreshToken
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// NOTE: CLIENT_CREDENTIALS used even though auth-code is technically used, with access/refresh tokens provided
		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(integration.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(clientId)
			.clientSecret(clientSecret)
			.tokenUri(tokenUri)
			.build();
		// @formatter:on

		final OAuth2AccessToken oauthAccessToken = new OAuth2AccessToken(TokenType.BEARER,
				randomString(), now(), now().plusSeconds(60));

		final OAuth2AuthorizedClient oauthAuthClient = new OAuth2AuthorizedClient(oauthClientReg, "Test",
				oauthAccessToken);

		given(oauthClientManager.authorize(any())).willReturn(oauthAuthClient);

		// configure datum stream mapping
		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties
		final String fieldName1 = "W";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "watts", Reference,
				systemComponentValueRef(systemId, Meter, fieldName1));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String fieldName2 = "WhExp";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh", Reference,
				systemComponentValueRef(systemId, Meter, fieldName2));
		prop2.setScale(0);
		prop2.setEnabled(true);

		final String fieldName3 = "PWA";
		final CloudDatumStreamPropertyConfiguration prop3 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_a", Reference,
				systemComponentValueRef(systemId, Meter, fieldName3));
		prop3.setScale(0);
		prop3.setEnabled(true);

		final String fieldName4 = "PWB";
		final CloudDatumStreamPropertyConfiguration prop4 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_b", Reference,
				systemComponentValueRef(systemId, Meter, fieldName4));
		prop4.setScale(0);
		prop4.setEnabled(true);

		final String fieldName5 = "PWC";
		final CloudDatumStreamPropertyConfiguration prop5 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "watts_c", Reference,
				systemComponentValueRef(systemId, Meter, fieldName5));
		prop5.setScale(0);
		prop5.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2, prop3, prop4, prop5));

		// configure datum stream
		final Long nodeId = randomLong();
		final String sourceId = randomString();
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId(sourceId);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("enphase-system-telemetry-rgm-01.json", getClass()),
				ObjectNode.class);
		http.respondJson(resJson);

		// lookup previous datum for first datum in result set
		final Instant firstDatumTs = Instant.ofEpochSecond(1741088700L);
		final Instant prevDatumTs = firstDatumTs.minus(100, ChronoUnit.HOURS);
		final String deviceRef = "/%d/%s/%s".formatted(systemId, Meter.getKey(), SYSTEM_DEVICE_ID);
		final String expectedSourceId = datumStream.getSourceId() + deviceRef;
		final var prevDatum = new DatumEntity(new DatumPK(UUID.randomUUID(), prevDatumTs), null,
				new DatumProperties());
		given(datumDao.findFiltered(any()))
				.willReturn(
						new BasicObjectDatumStreamFilterResults<>(
								Map.of(prevDatum.streamId(), emptyMeta(prevDatum.streamId(), "UTC",
										datumStream.getKind(), nodeId, expectedSourceId)),
								List.of(prevDatum)));

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(Instant.ofEpochSecond(1741087800L));
		filter.setEndDate(Instant.ofEpochSecond(1741118400L));
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		// request meter data
		final URI listSystemRgmTelemetry = UriComponentsBuilder
				.fromUri(EnphaseCloudIntegrationService.BASE_URI)
				.path(EnphaseCloudDatumStreamService.RGM_TELEMETRY_PATH_TEMPLATE)
				.queryParam(EnphaseCloudIntegrationService.API_KEY_PARAM, apiKey)
				.queryParam(START_AT_PARAM, FifteenMinute.tickStart(filter.getStartDate(), UTC).getEpochSecond())
				.queryParam(END_AT_PARAM, FifteenMinute.tickStart(filter.getEndDate(), UTC).getEpochSecond())
				.buildAndExpand(systemId).toUri();

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for RGM telemetry")
			.returns(listSystemRgmTelemetry, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("HTTP request includes OAuth Authorization header")
			.containsEntry(HttpHeaders.AUTHORIZATION,"Bearer %s".formatted(oauthAccessToken.getTokenValue()))
			;

		// lookup prev datum
		then(datumDao).should().findFiltered(datumCriteriaCaptor.capture());
		and.then(datumCriteriaCaptor.getValue())
			.as("Prev datum query is for most recent")
			.returns(true, from(DatumCriteria::isMostRecent))
			.as("Prev datum query end date is first datum timestamp")
			.returns(firstDatumTs, from(DatumCriteria::getEndDate))
			.as("Prev datum query is for CloudDatumStream kind")
			.returns(datumStream.getKind(), from(DatumCriteria::getObjectKind))
			.as("Prev datum query is for CloudDatumStream object (node) ID")
			.returns(datumStream.getObjectId(), from(DatumCriteria::getNodeId))
			.as("Prev datum query is for expected source ID")
			.returns(expectedSourceId, from(DatumCriteria::getSourceId))
			;

		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(34)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream configuration")
					.returns(expectedSourceId, from(Datum::getSourceId))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is 15min tick of filter start date")
			.returns(FifteenMinute.tickStart(filter.getStartDate(), UTC), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is 15min tick of filter end date")
			.returns(FifteenMinute.tickStart(filter.getEndDate(), UTC), from(DateRangeCriteria::getEndDate))
			;

		and.then(result.getNextQueryFilter())
			.as("Next query filter not provided")
			.isNull()
			;

		// validate that Mark records created for time gap
		and.then(result.getAuxiliary())
			.as("Auxiliary records created for start/end time gap events")
			.hasSize(2)
			.allSatisfy(r -> {
				and.then(r)
					.as("Event type is Mark")
					.returns(DatumAuxiliaryType.Mark, from(DatumAuxiliaryRecord::getType))
					.as("Event kind is Cloud datum Stream kind")
					.returns(datumStream.getKind(), from(DatumAuxiliaryRecord::getKind))
					.as("Event object ID is Cloud Datum Stream ID")
					.returns(datumStream.getObjectId(), from(DatumAuxiliaryRecord::getObjectId))
					.as("Event for expected source")
					.returns(expectedSourceId, from(DatumAuxiliaryRecord::getSourceId))
					;
			})
			.satisfies(records -> {
				final Instant timeGapStartTs = prevDatumTs;
				final Instant timeGapEndTs = firstDatumTs;

				and.then(records).element(0, type(DatumAuxiliaryRecord.class))
					.as("Timestamp for time-gap start validation event datum")
					.returns(timeGapStartTs, from(DatumAuxiliaryRecord::getTimestamp))
					.extracting(DatumAuxiliaryRecord::getMetadata)
					.satisfies(meta -> {
						and.then(meta.getInfo())
							.as("Metadata for time-gap start event datum")
							.containsExactlyInAnyOrderEntriesOf(timeGapValidationMetadata())
							;
						and.then(meta.getPropertyInfo(TIME_GAP_VALIDATION_TYPE))
							.asInstanceOf(map(String.class, Object.class))
							.as("Property metadata for time-gap start event datum")
							.containsAllEntriesOf(timeGapValidationPropertyMetadata(
									deviceRef, listSystemRgmTelemetry, null, timeGapStartTs, timeGapEndTs, true, null))
							.as("Correlation ID provided")
							.containsKey(CORRELATION_ID_DATA_KEY)
							;
					})
					;
				and.then(records).element(1, type(DatumAuxiliaryRecord.class))
					.as("Timestamp for time-gap end validation event datum")
					.returns(timeGapEndTs, from(DatumAuxiliaryRecord::getTimestamp))
					.extracting(DatumAuxiliaryRecord::getMetadata)
					.satisfies(meta -> {
						and.then(meta.getInfo())
							.as("Metadata for time-gap start event datum")
							.containsExactlyInAnyOrderEntriesOf(timeGapValidationMetadata())
							;
						and.then(meta.getPropertyInfo(TIME_GAP_VALIDATION_TYPE))
							.asInstanceOf(map(String.class, Object.class))
							.as("Property metadata for time-gap start event datum")
							.containsExactlyInAnyOrderEntriesOf(timeGapValidationPropertyMetadata(
									deviceRef, listSystemRgmTelemetry, null, timeGapStartTs, timeGapEndTs, false,
									records.toArray(DatumAuxiliaryRecord[]::new)[0].getMetadata().getInfoString(
											TIME_GAP_VALIDATION_TYPE, CORRELATION_ID_DATA_KEY)))
							.as("Correlation ID provided")
							.containsKey(CORRELATION_ID_DATA_KEY)
							;
					})
					;
			})
			;
		// @formatter:on
	}

	private CloudIntegrationConfiguration authorizedIntegration() {
		final var result = new CloudIntegrationConfiguration(TEST_USER_ID, randomLong(), now(),
				randomString(), randomString());
		// @formatter:off
		result.setServiceProps(Map.of(
				API_KEY_SETTING, randomString(),
				OAUTH_CLIENT_ID_SETTING, randomString(),
				OAUTH_ACCESS_TOKEN_SETTING, randomString(),
				OAUTH_REFRESH_TOKEN_SETTING, randomString()
			));
		given(integrationDao.get(result.getId())).willReturn(result);

		final ClientRegistration oauthClientReg = ClientRegistration
			.withRegistrationId(result.systemIdentifier())
			.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
			.clientId(randomString())
			.clientSecret(randomString())
			.tokenUri("https://example.com/oauth/token")
			.build();
		// @formatter:on
		given(oauthClientManager.authorize(any())).willReturn(new OAuth2AuthorizedClient(oauthClientReg,
				"Test",
				new OAuth2AccessToken(TokenType.BEARER, randomString(), now(), now().plusSeconds(60))));
		return result;
	}

	/**
	 * Respond to all requests, but stop after some requests, so that a loop
	 * without end does not make a test hang.
	 *
	 * @param json
	 *        a function that gives the response for a requested page
	 */
	private void respondToPages(IntFunction<@Nullable String> json) {
		final var count = new AtomicInteger();
		http.respond(req -> {
			if ( count.incrementAndGet() > 1000 ) {
				throw new AssertionError("Too many requests.");
			}
			final String body = json.apply(requestedPage(req));
			return (body != null ? withSuccess(body, MediaType.APPLICATION_JSON) : withSuccess())
					.createResponse(req);
		});
	}

	private static int requestedPage(HttpRequest req) {
		return Integer.parseInt(UriComponentsBuilder.fromUri(req.getURI()).build().getQueryParams()
				.getFirst(EnphaseCloudIntegrationService.PAGE_PARAM));
	}

	private static String systemsJson(long total, int page, String... systemIds) {
		return """
				{"total":%d,"current_page":%d,"size":2,"count":%d,"items":"systems","systems":[%s]}
				""".formatted(total, page, systemIds.length,
				Stream.of(systemIds).map("{\"system_id\":%s,\"name\":\"Test\"}"::formatted)
						.collect(Collectors.joining(",")));
	}

	/**
	 * All pages of systems are requested, once.
	 */
	@Test
	public void dataValues_root_pages() {
		// GIVEN
		final CloudIntegrationConfiguration integration = authorizedIntegration();
		respondToPages(page -> switch (page) {
			case 1 -> systemsJson(5, 1, "1", "2");
			case 2 -> systemsJson(5, 2, "3", "4");
			default -> systemsJson(5, page, "5");
		});

		// WHEN
		final Iterable<CloudDataValue> result = service.dataValues(integration.getId(), Map.of());

		// THEN
		// @formatter:off
		and.then(http.requests())
			.extracting(EnphaseCloudDatumStreamServiceTests::requestedPage)
			.as("Each page requested")
			.containsExactly(1, 2, 3)
			;
		and.then(result)
			.extracting(v -> v.getIdentifiers().getFirst())
			.as("Systems of all pages returned")
			.containsExactly("1", "2", "3", "4", "5")
			;
		// @formatter:on
	}

	/**
	 * A page without systems is the last one, even if the total says there are
	 * more.
	 */
	@Test
	public void dataValues_root_pages_emptyPage() {
		// GIVEN
		final CloudIntegrationConfiguration integration = authorizedIntegration();
		respondToPages(page -> page == 1 ? systemsJson(5, 1, "1", "2") : systemsJson(5, page));

		// WHEN
		final Iterable<CloudDataValue> result = service.dataValues(integration.getId(), Map.of());

		// THEN
		// @formatter:off
		and.then(http.requests())
			.extracting(EnphaseCloudDatumStreamServiceTests::requestedPage)
			.as("No more pages requested after the empty one")
			.containsExactly(1, 2)
			;
		and.then(result)
			.extracting(v -> v.getIdentifiers().getFirst())
			.as("Systems of first page returned")
			.containsExactly("1", "2")
			;
		// @formatter:on
	}

	/**
	 * No more pages are requested when a response does not say there are more.
	 */
	@ParameterizedTest
	@NullSource
	// @formatter:off
	@ValueSource(strings = {
			"{}",
			"{\"systems\":[]}",
			"{\"systems\":[{\"system_id\":1,\"name\":\"Test\"}]}",
			"{\"total\":1,\"systems\":[{\"system_id\":1,\"name\":\"Test\"}]}",
			"{\"total\":10,\"current_page\":1}",
			})
	// @formatter:on
	public void dataValues_root_pages_noMorePages(@Nullable String json) {
		// GIVEN
		final CloudIntegrationConfiguration integration = authorizedIntegration();
		respondToPages(_ -> json);

		// WHEN
		final Iterable<CloudDataValue> result = service.dataValues(integration.getId(), Map.of());

		// THEN
		// @formatter:off
		and.then(http.requests())
			.as("Only first page requested")
			.hasSize(1)
			;
		and.then(result)
			.as("Systems of response returned")
			.hasSize(json != null && json.contains("system_id") ? 1 : 0)
			;
		// @formatter:on
	}

	/**
	 * Responses that never stop saying there are more pages are an error.
	 */
	@Test
	public void dataValues_root_pages_neverEnds() {
		// GIVEN
		final CloudIntegrationConfiguration integration = authorizedIntegration();
		respondToPages(page -> systemsJson(Long.MAX_VALUE, page, String.valueOf(page)));

		// WHEN
		final Throwable thrown = catchThrowable(() -> service.dataValues(integration.getId(), Map.of()));

		// THEN
		// @formatter:off
		and.then(http.requests())
			.as("Stopped after the maximum number of pages")
			.hasSize(500)
			;
		and.then(thrown)
			.as("Too many pages is an error, to not leave out systems silently")
			.isInstanceOf(RemoteServiceException.class)
			.hasMessageContaining("Too many pages")
			;
		// @formatter:on
	}

}
