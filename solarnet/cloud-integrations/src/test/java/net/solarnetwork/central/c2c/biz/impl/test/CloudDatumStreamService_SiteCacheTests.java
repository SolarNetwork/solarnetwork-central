/* ==================================================================
 * CloudDatumStreamService_SiteCacheTests.java - 31/12/2026 4:10:00 pm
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

package net.solarnetwork.central.c2c.biz.impl.test;

import static java.time.Instant.now;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.c2c.domain.CloudDatumStreamValueType.Reference;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.domain.datum.DatumSamplesType.Instantaneous;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.security.crypto.encrypt.Encryptors.noOpText;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.AlsoEnergyCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.BaseRestClientCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.BasicCloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.FroniusCloudIntegrationService;
import net.solarnetwork.central.c2c.biz.impl.SmaCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SolarEdgeV1CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.solaredge.SolarEdgeV2CloudDatumStreamService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.support.SimpleCache;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.service.RemoteServiceException;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Test cases for the caches of site information in the
 * {@link CloudDatumStreamService} implementations.
 *
 * <p>
 * The information about a site must come from the integration it is used for.
 * Otherwise one account could provide it for the datum streams of another, by
 * using the same site ID with a server of its own, or see it without having
 * access to the site.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class CloudDatumStreamService_SiteCacheTests {

	private static final Long TEST_USER_ID = randomLong();

	// the server paths of the two integrations
	private static final String ONE = "one";
	private static final String TWO = "two";

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private CloudIntegrationConfigurationDao integrationDao;

	@Mock
	private CloudDatumStreamConfigurationDao datumStreamDao;

	@Mock
	private CloudDatumStreamMappingConfigurationDao datumStreamMappingDao;

	@Mock
	private CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao;

	@Mock
	private OAuth2AuthorizedClientManager oauthClientManager;

	private final TextEncryptor encryptor = noOpText();
	private final Clock clock = Clock.fixed(Instant.now().truncatedTo(ChronoUnit.HOURS), UTC);
	private final Long siteId = randomLong();

	private CloudIntegrationsExpressionService expressionService;
	private RestClient restClient;
	private MockWebServer server;

	@BeforeEach
	public void setup() {
		server = new MockWebServer();
		restClient = RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()).build();
		expressionService = new BasicCloudIntegrationsExpressionService(nodeOwnershipDao);
	}

	@AfterEach
	public void teardown() throws IOException {
		server.close();
	}

	private void respondWith(String body) {
		server.setDispatcher(new Dispatcher() {

			@Override
			public MockResponse dispatch(RecordedRequest request) {
				return jsonResponse(HttpStatus.OK, body);
			}
		});
	}

	private static MockResponse jsonResponse(HttpStatus status, String body) {
		return new MockResponse().setResponseCode(status.value())
				.setHeader(CONTENT_TYPE, APPLICATION_JSON_VALUE).setBody(body);
	}

	private void authorizeOAuth() {
		// @formatter:off
		final ClientRegistration registration = ClientRegistration.withRegistrationId("test")
				.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
				.clientId(randomString())
				.clientSecret(randomString())
				.tokenUri("https://example.com/oauth/token")
				.build();
		// @formatter:on
		given(oauthClientManager.authorize(any())).willReturn(new OAuth2AuthorizedClient(registration,
				"Test",
				new OAuth2AccessToken(TokenType.BEARER, randomString(), now(), now().plusSeconds(60))));
	}

	private CloudIntegrationConfiguration integration(Long userId, String path) {
		final var result = new CloudIntegrationConfiguration(userId, randomLong(), now(), randomString(),
				randomString());
		// @formatter:off
		result.setServiceProps(Map.of(
				CloudIntegrationService.BASE_URL_SETTING, server.url(path).toString(),
				CloudIntegrationService.API_KEY_SETTING, "test",
				FroniusCloudIntegrationService.ACCESS_KEY_ID_SETTING, "test",
				FroniusCloudIntegrationService.ACCESS_KEY_SECRET_SETTING, "test"
				));
		// @formatter:on
		given(integrationDao.get(result.getId())).willReturn(result);
		return result;
	}

	private CloudDatumStreamConfiguration datumStream(Long userId, String path, String valueRef) {
		final CloudIntegrationConfiguration integration = integration(userId, path);

		final var mapping = new CloudDatumStreamMappingConfiguration(userId, randomLong(), now(),
				randomString(), integration.getConfigId());
		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		final var prop = new CloudDatumStreamPropertyConfiguration(userId, mapping.getConfigId(), 1,
				now(), Instantaneous, "watts", Reference, valueRef);
		prop.setEnabled(true);
		given(datumStreamPropertyDao.findAll(userId, mapping.getConfigId(), null))
				.willReturn(List.of(prop));

		final var result = new CloudDatumStreamConfiguration(userId, randomLong(), now(), randomString(),
				randomString(), ObjectDatumKind.Node);
		result.setDatumStreamMappingId(mapping.getConfigId());
		result.setObjectId(randomLong());
		result.setSourceId(randomString());
		return result;
	}

	private void queryDatum(CloudDatumStreamService service, CloudDatumStreamConfiguration datumStream) {
		final var filter = new BasicQueryFilter();
		filter.setStartDate(clock.instant().minus(Duration.ofHours(1)));
		filter.setEndDate(clock.instant());
		service.datum(datumStream, filter);
	}

	/**
	 * Use the same site with two integrations, the first one twice.
	 *
	 * @param service
	 *        the service
	 * @param sameAccount
	 *        {@code true} if both integrations are of the same account
	 * @param valueRef
	 *        the value reference of a property of the site
	 * @param action
	 *        what to do with a datum stream
	 * @param siteInfoPaths
	 *        the paths of the site information, that should be asked for once
	 *        with each integration
	 */
	private void verifySiteInfoPerIntegration(BaseRestClientCloudDatumStreamService service,
			boolean sameAccount, String valueRef, Consumer<CloudDatumStreamConfiguration> action,
			String... siteInfoPaths) throws Exception {
		// GIVEN
		service.setAllowLocalHosts(true);
		service.setMessageSource(new StaticMessageSource());
		final Long otherUserId = (sameAccount ? TEST_USER_ID : randomLong());
		final CloudDatumStreamConfiguration datumStream = datumStream(TEST_USER_ID, ONE, valueRef);
		final CloudDatumStreamConfiguration otherDatumStream = datumStream(otherUserId, TWO, valueRef);

		// WHEN
		action.accept(datumStream);
		action.accept(datumStream);
		action.accept(otherDatumStream);

		// THEN
		final List<String> expected = new ArrayList<>();
		for ( String serverPath : List.of(ONE, TWO) ) {
			for ( String siteInfoPath : siteInfoPaths ) {
				expected.add("/" + serverPath + siteInfoPath);
			}
		}
		final List<String> requests = new ArrayList<>();
		for ( int i = 0, len = server.getRequestCount(); i < len; i++ ) {
			final String path = server.takeRequest().getRequestUrl().encodedPath();
			if ( expected.contains(path) ) {
				requests.add(path);
			}
		}
		// @formatter:off
		then(requests)
			.as("Site information asked for once with each integration")
			.containsExactlyInAnyOrderElementsOf(expected)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void alsoEnergy(boolean sameAccount) throws Exception {
		final var service = new AlsoEnergyCloudDatumStreamService(userEventAppenderBiz, encryptor,
				expressionService, integrationDao, datumStreamDao, datumStreamMappingDao,
				datumStreamPropertyDao, restClient, oauthClientManager, clock, null);
		service.setSiteInventoryCache(new SimpleCache<>("Inventory"));
		authorizeOAuth();
		respondWith("{}");

		verifySiteInfoPerIntegration(service, sameAccount, "/%d/1/KW/Last".formatted(siteId),
				ds -> queryDatum(service, ds), "/sites/%d/hardware".formatted(siteId));
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void fronius(boolean sameAccount) throws Exception {
		final var service = new FroniusCloudDatumStreamService(userEventAppenderBiz, encryptor,
				expressionService, integrationDao, datumStreamDao, datumStreamMappingDao,
				datumStreamPropertyDao, restClient, clock);
		service.setSystemCache(new SimpleCache<>("System"));
		respondWith("""
				{"pvSystemId":"%d","name":"Test","links":{"next":null,"totalItemsCount":0}}
				""".formatted(siteId));

		// only the latest datum need the system information
		verifySiteInfoPerIntegration(service, sameAccount, "/%d/1/EnergyExported".formatted(siteId),
				service::latestDatum, "/swqapi/pvsystems/%d".formatted(siteId));
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void sma(boolean sameAccount) throws Exception {
		final var service = new SmaCloudDatumStreamService(userEventAppenderBiz, encryptor,
				expressionService, integrationDao, datumStreamDao, datumStreamMappingDao,
				datumStreamPropertyDao, restClient, oauthClientManager, clock, null);
		service.setSystemTimeZoneCache(new SimpleCache<>("Time Zone"));
		service.setSystemInventoryCache(new SimpleCache<>("Inventory"));
		authorizeOAuth();
		respondWith("""
				{"timezone":"America/New_York"}
				""");

		verifySiteInfoPerIntegration(service, sameAccount,
				"/%d/1/EnergyAndPowerPv/pvGeneration".formatted(siteId), ds -> queryDatum(service, ds),
				"/v1/plants/%d".formatted(siteId), "/v1/plants/%d/devices/lean".formatted(siteId));
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void solarEdgeV1(boolean sameAccount) throws Exception {
		final var service = new SolarEdgeV1CloudDatumStreamService(userEventAppenderBiz, encryptor,
				expressionService, integrationDao, datumStreamDao, datumStreamMappingDao,
				datumStreamPropertyDao, restClient, clock);
		service.setSiteTimeZoneCache(new SimpleCache<>("Time Zone"));
		service.setSiteInventoryCache(new SimpleCache<>("Inventory"));
		respondWith("""
				{"details":{"location":{"timeZone":"America/New_York"}}}
				""");

		verifySiteInfoPerIntegration(service, sameAccount, "/%d/inv/*/W".formatted(siteId),
				ds -> queryDatum(service, ds), "/site/%d/details".formatted(siteId),
				"/site/%d/inventory".formatted(siteId));
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void solarEdgeV2(boolean sameAccount) throws Exception {
		final var service = new SolarEdgeV2CloudDatumStreamService(userEventAppenderBiz, encryptor,
				expressionService, integrationDao, datumStreamDao, datumStreamMappingDao,
				datumStreamPropertyDao, restClient, clock);
		service.setSiteTimeZoneCache(new SimpleCache<>("Time Zone"));
		service.setSiteInventoryCache(new SimpleCache<>("Inventory"));
		respondWith("{}");

		verifySiteInfoPerIntegration(service, sameAccount, "/%d/inv/*/Pdel".formatted(siteId),
				ds -> queryDatum(service, ds), "/sites/%d".formatted(siteId),
				"/sites/%d/devices".formatted(siteId));
	}

	/**
	 * The devices of a site are not listed with an integration that does not
	 * have access to the site.
	 */
	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void solarEdgeV2_dataValues_withoutAccess(boolean sameAccount) {
		// GIVEN
		final var service = new SolarEdgeV2CloudDatumStreamService(userEventAppenderBiz, encryptor,
				expressionService, integrationDao, datumStreamDao, datumStreamMappingDao,
				datumStreamPropertyDao, restClient, clock);
		service.setAllowLocalHosts(true);
		service.setSiteInventoryCache(new SimpleCache<>("Inventory"));

		final Long otherUserId = (sameAccount ? TEST_USER_ID : randomLong());
		final CloudIntegrationConfiguration integration = integration(TEST_USER_ID, ONE);
		final CloudIntegrationConfiguration otherIntegration = integration(otherUserId, TWO);
		server.setDispatcher(new Dispatcher() {

			@Override
			public MockResponse dispatch(RecordedRequest request) {
				if ( request.getRequestUrl().pathSegments().getFirst().equals(TWO) ) {
					return jsonResponse(HttpStatus.FORBIDDEN, "{}");
				}
				return jsonResponse(HttpStatus.OK, """
						[{"type":"INVERTER","serialNumber":"ABC123","name":"Inverter 1"}]
						""");
			}
		});

		// WHEN
		final Map<String, ?> filters = Map.of(SolarEdgeV2CloudDatumStreamService.SITE_ID_FILTER, siteId);
		final var result = service.dataValues(integration.getId(), filters);
		final Throwable thrown = catchThrowable(
				() -> service.dataValues(otherIntegration.getId(), filters));

		// THEN
		// @formatter:off
		then(result)
			.as("Devices listed with integration that has access")
			.isNotEmpty()
			;
		then(thrown)
			.as("Devices not listed with integration that does not have access")
			.isInstanceOf(RemoteServiceException.class)
			;
		// @formatter:on
	}

}
