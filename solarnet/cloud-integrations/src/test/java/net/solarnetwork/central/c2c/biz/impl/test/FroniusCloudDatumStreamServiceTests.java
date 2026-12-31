/* ==================================================================
 * FroniusCloudDatumStreamServiceTests.java - 3/12/2024 12:26:20 pm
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
import static java.time.temporal.ChronoUnit.DAYS;
import static java.time.temporal.ChronoUnit.HOURS;
import static net.solarnetwork.central.c2c.biz.CloudDatumStreamService.SOURCE_ID_MAP_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.DEFAULT_QUERY_LIMIT;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.DEVICE_HISTORY_URL_TEMPLATE;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.DEVICE_ID_FILTER;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.END_AT_PARAM;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.LIMIT_PARAM;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.OFFSET_PARAM;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.START_AT_PARAM;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.SYSTEM_DEVICES_URL_TEMPLATE;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService.SYSTEM_ID_FILTER;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudIntegrationService.ACCESS_KEY_ID_HEADER;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudIntegrationService.ACCESS_KEY_ID_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudIntegrationService.ACCESS_KEY_SECRET_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudIntegrationService.ACCES_KEY_SECRET_HEADER;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudIntegrationService.BASE_URI;
import static net.solarnetwork.central.c2c.biz.impl.FroniusCloudIntegrationService.LIST_SYSTEMS_URL;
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
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.crypto.encrypt.Encryptors.noOpText;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import javax.cache.Cache;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.web.util.UriComponentsBuilder;
import org.threeten.extra.MutableClock;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.BaseCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.BasicCloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.FroniusCloudIntegrationService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationsUserEvents;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.v2.dao.BasicObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.DatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.central.test.MockRestClient;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.DateRangeCriteria;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumAuxiliaryRecord;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;
import net.solarnetwork.domain.datum.DatumProperties;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.service.RemoteServiceException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Test cases for the {@link FroniusCloudDatumStreamService} class.
 *
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class FroniusCloudDatumStreamServiceTests implements CloudIntegrationsUserEvents {

	private static final Long TEST_USER_ID = randomLong();

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Captor
	private ArgumentCaptor<LogEventInfo> eventCaptor;

	private MockRestClient http;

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
	private Cache<UserLongStringCompositePK, CloudDataValue> systemCache;

	@Mock
	private DatumEntityDao datumDao;

	@Captor
	private ArgumentCaptor<DatumCriteria> datumCriteriaCaptor;

	private CloudIntegrationsExpressionService expressionService;

	private MutableClock clock = MutableClock.of(Instant.now(), UTC);

	private FroniusCloudDatumStreamService service;

	@BeforeEach
	public void setup() {
		http = MockRestClient.create();
		expressionService = new BasicCloudIntegrationsExpressionService(nodeOwnershipDao);
		service = new FroniusCloudDatumStreamService(userEventAppenderBiz, encryptor, expressionService,
				integrationDao, datumStreamDao, datumStreamMappingDao, datumStreamPropertyDao,
				http.client(), clock);

		ResourceBundleMessageSource msg = new ResourceBundleMessageSource();
		msg.setBasenames(FroniusCloudDatumStreamService.class.getName(),
				BaseCloudDatumStreamService.class.getName());
		service.setMessageSource(msg);

		service.setSystemCache(systemCache);

		clock.setInstant(Instant.now().truncatedTo(ChronoUnit.DAYS));
	}

	private static UserLongStringCompositePK cacheKey(CloudIntegrationConfiguration integration,
			Object siteId) {
		return new UserLongStringCompositePK(integration.getUserId(), integration.getConfigId(),
				siteId.toString());
	}

	@Test
	public void dataValues_root() {
		// GIVEN
		final String apiKey = randomString();
		final String apiSecret = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, apiKey,
				ACCESS_KEY_SECRET_SETTING, apiSecret
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("fronius-systems-01.json", getClass()), ObjectNode.class);
		http.respondJson(resJson);

		// WHEN

		Iterable<CloudDataValue> results = service.dataValues(integration.getId(), Map.of());

		// THEN
		// @formatter:off
		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request URI for inverter telemetry")
			.returns(FroniusCloudIntegrationService.BASE_URI.resolve(LIST_SYSTEMS_URL), from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("Request headers contains API key")
			.containsEntry(FroniusCloudIntegrationService.ACCESS_KEY_ID_HEADER, apiKey)
			.as("Request headers contains API secret")
			.containsEntry(FroniusCloudIntegrationService.ACCES_KEY_SECRET_HEADER, apiSecret)
			;

		and.then(results)
			.as("Result generated")
			.hasSize(2)
			.satisfies(l -> {
				and.then(l).element(0)
					.as("System name parsed")
					.returns("Site 1", from(CloudDataValue::getName))
					.as("System ID parsed")
					.returns(List.of("3e210d7d-2b9e-43d6-830a-000000000000"), from(CloudDataValue::getIdentifiers))
					.as("Reference not returned for intermediate value")
					.returns(null, from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"tz", "Europe/Berlin",
							"l", "Anytown",
							"st", "State",
							"postalCode", "12345",
							"street", "123 Main Street",
							"c", "DK",
							"installationDate", Instant.parse("2009-06-15T00:00:00Z"),
							"lastImport", Instant.parse("2025-03-24T00:35:07Z"),
							"peakPower", 98340
							))
					;
				and.then(l).element(1)
					.as("System name parsed")
					.returns("Site 2", from(CloudDataValue::getName))
					.as("System ID parsed")
					.returns(List.of("ced6f980-8907-4128-87ea-000000000000"), from(CloudDataValue::getIdentifiers))
					.as("Reference not returned for intermediate value")
					.returns(null, from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"tz", "Europe/London",
							"installationDate", Instant.parse("2000-01-01T00:00:00Z"),
							"lastImport", Instant.parse("2025-03-23T23:15:08Z"),
							"peakPower", 7600
							))
					;
			})
			;
		// @formatter:on
	}

	private String refValue(String... idents) {
		return Arrays.stream(idents).collect(Collectors.joining("/", "/", ""));
	}

	@Test
	public void dataValues_system() {
		// GIVEN
		final String apiKey = randomString();
		final String apiSecret = randomString();
		final String systemId = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, apiKey,
				ACCESS_KEY_SECRET_SETTING, apiSecret
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("fronius-devices-01.json", getClass()), ObjectNode.class);
		http.respondJson(resJson);

		// WHEN

		Iterable<CloudDataValue> results = service.dataValues(integration.getId(), Map.of(
				SYSTEM_ID_FILTER, systemId));

		// THEN
		// @formatter:off
		URI expectedUri = UriComponentsBuilder.fromUri(BASE_URI)
			.path(SYSTEM_DEVICES_URL_TEMPLATE)
			.buildAndExpand(systemId)
			.toUri()
			;

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request devices for system")
			.returns(expectedUri, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("Request headers contains API key")
			.containsEntry(FroniusCloudIntegrationService.ACCESS_KEY_ID_HEADER, apiKey)
			.as("Request headers contains API secret")
			.containsEntry(FroniusCloudIntegrationService.ACCES_KEY_SECRET_HEADER, apiSecret)
			;

		and.then(results)
			.as("Result generated for supported device types, sorted by identifiers")
			.hasSize(21)
			.satisfies(l -> {
				and.then(l).element(14)
					.as("Inverter device name parsed")
					.returns("Primo GEN24 3.6 Plus", from(CloudDataValue::getName))
					.as("Device ID parsed")
					.returns(List.of(
							systemId,
							"7796944e-b09e-424e-a77f-000000000000"), from(CloudDataValue::getIdentifiers))
					.as("Reference not returned for intermediate value")
					.returns(null, from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"manufacturer", "Fronius",
							"serial", "32555894",
							"active", false,
							"deviceType", "Inverter",
							"numberMPPTrackers", 2,
							"numberPhases", 1,
							"activationDate", Instant.parse("2022-03-23T18:15:23Z"),
							"deactivationDate", Instant.parse("2023-07-28T14:24:06Z")
							))
					;
				and.then(l).element(5)
					.as("Battery device name parsed")
					.returns("BYD Battery-Box Premium HV", from(CloudDataValue::getName))
					.as("Device ID parsed")
					.returns(List.of(
							systemId,
							"3f614216-0d30-4e5f-92e6-000000000000"), from(CloudDataValue::getIdentifiers))
					.as("Reference not returned for intermediate value")
					.returns(null, from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.hasSize(11)
					.as("Metadata extracted")
					.containsAllEntriesOf(Map.of(
							"manufacturer", "BYD",
							"serial", "P030T020Z2009013172",
							"active", false,
							"deviceType", "Battery",
							"activationDate", Instant.parse("2022-05-17T17:54:48Z"),
							"deactivationDate", Instant.parse("2023-07-28T14:24:06Z"),
							"capacity", 7680,
							"maxChargePower", 7680,
							"maxDischargePower", 7680,
							"maxSOC", 100
							))
					.as("Metadata extracted")
					.containsEntry("minSOC", 5)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void dataValues_device() {
		// GIVEN
		final String apiKey = randomString();
		final String apiSecret = randomString();
		final String systemId = randomString();
		final String deviceId = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, apiKey,
				ACCESS_KEY_SECRET_SETTING, apiSecret
			));

		given(integrationDao.get(integration.getId())).willReturn(integration);

		final JsonNode resJson = getObjectFromJSON(
				utf8StringResource("fronius-device-history-inverter-01.json", getClass()), ObjectNode.class);
		http.respondJson(resJson);

		// WHEN

		Iterable<CloudDataValue> results = service.dataValues(integration.getId(), Map.of(
				SYSTEM_ID_FILTER, systemId,
				DEVICE_ID_FILTER, deviceId));

		// THEN
		// @formatter:off
		URI expectedUri = UriComponentsBuilder.fromUri(BASE_URI)
			.path(DEVICE_HISTORY_URL_TEMPLATE)
			.queryParam(START_AT_PARAM, clock.instant().truncatedTo(HOURS).minus(1, DAYS))
			.queryParam(END_AT_PARAM, clock.instant().truncatedTo(HOURS))
			.queryParam(LIMIT_PARAM, 1)
			.buildAndExpand(systemId, deviceId)
			.toUri()
			;

		and.then(http.request())
			.as("HTTP method is GET")
			.returns(HttpMethod.GET, from(HttpRequest::getMethod))
			.as("Request device history for past day, limited to first result")
			.returns(expectedUri, from(HttpRequest::getURI))
			.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
			.as("Request headers contains API key")
			.containsEntry(FroniusCloudIntegrationService.ACCESS_KEY_ID_HEADER, apiKey)
			.as("Request headers contains API secret")
			.containsEntry(FroniusCloudIntegrationService.ACCES_KEY_SECRET_HEADER, apiSecret)
			;

		and.then(results)
			.as("Result generated for device channels, sorted by identifiers")
			.hasSize(11)
			.satisfies(l -> {
				and.then(l).element(0)
					.as("Channel name parsed")
					.returns("ApparentPower", from(CloudDataValue::getName))
					.as("Device ID parsed")
					.returns(List.of(
							systemId,
							deviceId,
							"ApparentPower"), from(CloudDataValue::getIdentifiers))
					.as("Reference returned for reference value")
					.returns(refValue(systemId, deviceId, "ApparentPower"), from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.as("Metadata extracted")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"channelType", "Apparent Power",
							"unit", "VA"
							))
					;
				and.then(l).element(10)
					.as("Channel name name parsed")
					.returns("VoltageDC1", from(CloudDataValue::getName))
					.as("Device ID parsed")
					.returns(List.of(
							systemId,
							deviceId,
							"VoltageDC1"), from(CloudDataValue::getIdentifiers))
					.as("Reference returned for reference value")
					.returns(refValue(systemId, deviceId, "VoltageDC1"), from(CloudDataValue::getReference))
					.as("No children provided")
					.returns(null, from(CloudDataValue::getChildren))
					.extracting(CloudDataValue::getMetadata, map(String.class, Object.class))
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							"channelType", "Voltage",
							"unit", "V"
							))
					;
			})
			;
		// @formatter:on
	}

	private static String systemDevicePlaceholderComponentValueRef(String channelName) {
		return "/{systemId}/{deviceId}/%s".formatted(channelName);
	}

	@Test
	public void mostRecentDatum_mappedSourceIds_withPlaceholders() {
		// GIVEN
		final String accessKeyId = randomString();
		final String accessKeySecret = randomString();
		final String systemId = randomString();
		final String device1Id = randomString();
		final String device2Id = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, accessKeyId,
				ACCESS_KEY_SECRET_SETTING, accessKeySecret
			));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping

		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties for energy imp/exp, that support both inverter and meter channels

		final String channel1Name = "EnergyExported";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "wh_exp", Reference,
				systemDevicePlaceholderComponentValueRef(channel1Name));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String channel2Name = "EnergyImported";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh_imp", Reference,
				systemDevicePlaceholderComponentValueRef(channel2Name));
		prop2.setScale(0);
		prop2.setEnabled(true);

		final String channel3Name = "GridEnergyImported";
		final CloudDatumStreamPropertyConfiguration prop3 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh_imp", Reference,
				systemDevicePlaceholderComponentValueRef(channel3Name));
		prop3.setScale(0);
		prop3.setEnabled(true);

		final String channel4Name = "GridEnergyExported";
		final CloudDatumStreamPropertyConfiguration prop4 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh_exp", Reference,
				systemDevicePlaceholderComponentValueRef(channel4Name));
		prop4.setScale(0);
		prop4.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2, prop3, prop4));

		// configure datum stream
		final Long nodeId = randomLong();
		final String inv1SourceId = "inv/1";
		final String met1SourceId = "met/1";
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId("unused");

		SequencedMap<String, String> sourceIdMap = new LinkedHashMap<>();
		sourceIdMap.put("/%s/%s".formatted(systemId, device1Id), inv1SourceId);
		sourceIdMap.put("/%s/%s".formatted(systemId, device2Id), met1SourceId);
		datumStream.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING, sourceIdMap));

		// look up lastImport date for system; first try is cache miss, second as cache hit
		final Instant lastImportDate = Instant.parse("2025-03-24T16:45:08Z");
		final CloudDataValue systemInfo = CloudDataValue.intermediateDataValue(List.of(systemId),
				randomString(),
				Map.of(FroniusCloudDatumStreamService.LAST_IMPORT_METADATA, lastImportDate));
		given(systemCache.get(cacheKey(integration, systemId))).willReturn(null).willReturn(systemInfo);

		// HTTP requests: first for system info (cache miss), then one for each device

		http.respondJson(getObjectFromJSON(utf8StringResource("fronius-system-01.json", getClass()),
				ObjectNode.class))
				.respondJson(getObjectFromJSON(
						utf8StringResource("fronius-device-history-inverter-01.json", getClass()),
						ObjectNode.class))
				.respondJson(getObjectFromJSON(
						utf8StringResource("fronius-device-history-smartmeter-01.json", getClass()),
						ObjectNode.class));

		// WHEN
		Iterable<Datum> result = service.latestDatum(datumStream);

		// THEN
		// @formatter:off
		and.then(http.requests()).as("HTTP requests made").hasSize(3);

		and.then(http.requests())
			.allSatisfy(req -> {
				and.then(req)
					.as("HTTP method is GET")
					.returns(HttpMethod.GET, from(HttpRequest::getMethod))
					.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
					.as("Request headers contains API key")
					.containsEntry(ACCESS_KEY_ID_HEADER, accessKeyId)
					.as("Request headers contains API secret")
					.containsEntry(ACCES_KEY_SECRET_HEADER, accessKeySecret)
					;
			})
			.satisfies(reqs -> {
				final URI expectedSystemInfoUri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(FroniusCloudDatumStreamService.SYSTEM_URL_TEMPLATE)
						.buildAndExpand(systemId)
						.toUri();

				final URI expectedDevice1Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, lastImportDate.truncatedTo(HOURS))
						.queryParam(END_AT_PARAM, lastImportDate.truncatedTo(HOURS).truncatedTo(HOURS).plus(1, HOURS))
						.queryParam(OFFSET_PARAM, 0L)
						.queryParam(LIMIT_PARAM, 1)
						.buildAndExpand(systemId, device1Id)
						.toUri()
						;

				final URI expectedDevice2Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, lastImportDate.truncatedTo(HOURS))
						.queryParam(END_AT_PARAM, lastImportDate.truncatedTo(HOURS).truncatedTo(HOURS).plus(1, HOURS))
						.queryParam(OFFSET_PARAM, 0L)
						.queryParam(LIMIT_PARAM, 1)
						.buildAndExpand(systemId, device2Id)
						.toUri()
						;
				and.then(reqs).element(0)
					.as("Request system info")
					.returns(expectedSystemInfoUri, from(HttpRequest::getURI))
					;
				and.then(reqs).element(1)
					.as("Request device 1")
					.returns(expectedDevice1Uri, from(HttpRequest::getURI))
					;
				and.then(reqs).element(2)
					.as("Request device 2")
					.returns(expectedDevice2Uri, from(HttpRequest::getURI))
					;
			})
			;

		and.then(result)
			.as("Datum parsed from HTTP response")
			.hasSize(2)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					;
			})
			.satisfies(list -> {
				DatumSamples expectedSamplesInv1 = new DatumSamples();
				expectedSamplesInv1.putInstantaneousSampleValue("wh_exp", 1);
				expectedSamplesInv1.putInstantaneousSampleValue("wh_imp", 2);

				and.then(list)
					.filteredOn(d -> inv1SourceId.equals(d.getSourceId()))
					.as("Most recent inverter datum returned")
					.hasSize(1)
					.element(0)
					.as("Datum timestamp from inverter JSON response")
					.returns(Instant.parse("2025-03-23T01:25:00Z"), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamplesInv1, from(Datum::asSampleOperations))
					;

				DatumSamples expectedSamplesMet1 = new DatumSamples();
				expectedSamplesMet1.putInstantaneousSampleValue("wh_exp", 12);
				expectedSamplesMet1.putInstantaneousSampleValue("wh_imp", 199);

				and.then(list)
					.filteredOn(d -> met1SourceId.equals(d.getSourceId()))
					.as("Most recent meter datum returned")
					.hasSize(1)
					.element(0)
					.as("Datum timestamp from meter JSON response")
					.returns(Instant.parse("2025-03-23T20:25:00Z"), from(Datum::getTimestamp))
					.as("Datum samples from JSON response")
					.returns(expectedSamplesMet1, from(Datum::asSampleOperations))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datum_mappedSourceId_withPlaceholders_multiDay_limitedPageSize_incompleteLastDay() {
		// GIVEN
		final String accessKeyId = randomString();
		final String accessKeySecret = randomString();
		final String systemId = randomString();
		final String device1Id = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, accessKeyId,
				ACCESS_KEY_SECRET_SETTING, accessKeySecret
			));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping

		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties for energy imp/exp, that support both inverter and meter channels

		final String channel1Name = "EnergyExported";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "wh_exp", Reference,
				systemDevicePlaceholderComponentValueRef(channel1Name));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String channel2Name = "EnergyImported";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh_imp", Reference,
				systemDevicePlaceholderComponentValueRef(channel2Name));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String inv1SourceId = "inv/1";
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId("unused");
		datumStream.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING,
				Map.of("/%s/%s".formatted(systemId, device1Id), inv1SourceId)));

		// HTTP requests: 3x for device: 2x first day paginated results, 1x 2nd day incomplete results

		final Instant startDate = clock.instant().minus(48, HOURS);
		final Instant endDate = clock.instant();

		http.respondJson(getObjectFromJSON(
				utf8StringResource("fronius-device-history-inverter-02.json", getClass()),
				ObjectNode.class))
				.respondJson(getObjectFromJSON(
						utf8StringResource("fronius-device-history-inverter-03.json", getClass()),
						ObjectNode.class))
				.respondJson(getObjectFromJSON(
						utf8StringResource("fronius-device-history-inverter-04.json", getClass()),
						ObjectNode.class));

		// WHEN
		service.setQueryLimit(2);

		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(startDate);
		filter.setEndDate(endDate);
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		and.then(http.requests()).as("HTTP requests made").hasSize(3);

		and.then(http.requests())
			.allSatisfy(req -> {
				and.then(req)
					.as("HTTP method is GET")
					.returns(HttpMethod.GET, from(HttpRequest::getMethod))
					.extracting(r -> r.getHeaders().toSingleValueMap(), map(String.class, String.class))
					.as("Request headers contains API key")
					.containsEntry(ACCESS_KEY_ID_HEADER, accessKeyId)
					.as("Request headers contains API secret")
					.containsEntry(ACCES_KEY_SECRET_HEADER, accessKeySecret)
					;
			})
			.satisfies(reqs -> {
				URI expectedDevice1Day1Page1Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, startDate)
						.queryParam(END_AT_PARAM, startDate.plus(24, HOURS))
						.queryParam(OFFSET_PARAM, 0L)
						.queryParam(LIMIT_PARAM, 2)
						.buildAndExpand(systemId, device1Id)
						.toUri()
						;

				URI expectedDevice1Day1Page2Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, startDate)
						.queryParam(END_AT_PARAM, startDate.plus(24, HOURS))
						.queryParam(OFFSET_PARAM, 2L)
						.queryParam(LIMIT_PARAM, 2)
						.buildAndExpand(systemId, device1Id)
						.toUri()
						;

				URI expectedDevice1Day2Page1Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, startDate.plus(24, HOURS))
						.queryParam(END_AT_PARAM, endDate)
						.queryParam(OFFSET_PARAM, 0L)
						.queryParam(LIMIT_PARAM, 2)
						.buildAndExpand(systemId, device1Id)
						.toUri()
						;

				and.then(reqs).element(0)
					.as("Request device 1 day 1 page 1")
					.returns(expectedDevice1Day1Page1Uri, from(HttpRequest::getURI))
					;
				and.then(reqs).element(1)
					.as("Request device 1 day 1 page 2")
					.returns(expectedDevice1Day1Page2Uri, from(HttpRequest::getURI))
					;
				and.then(reqs).element(2)
					.as("Request device 1 day 2 page 1")
					.returns(expectedDevice1Day2Page1Uri, from(HttpRequest::getURI))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is filter start date truncated to hours")
			.returns(filter.getStartDate().truncatedTo(HOURS), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is filter end date truncated to hours")
			.returns(filter.getEndDate().truncatedTo(HOURS), from(DateRangeCriteria::getEndDate))
			;

		and.then(result)
			.as("Datum parsed from HTTP responses")
			.hasSize(5)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream sourceIdMap")
					.returns(inv1SourceId, from(Datum::getSourceId))
					;
			})
			.extracting(Datum::getTimestamp)
			.as("All datum from paginated HTTP requests returned")
			.containsExactly(
					  Instant.parse("2025-03-23T01:25:00Z")
					, Instant.parse("2025-03-23T01:30:00Z")
					, Instant.parse("2025-03-23T01:35:00Z")
					, Instant.parse("2025-03-23T01:40:00Z")
					, Instant.parse("2025-03-24T01:25:00Z")
					)
			;
		// @formatter:on
	}

	@Test
	public void datum_largeDateRange_nextQueryFilter() {
		// GIVEN
		final String accessKeyId = randomString();
		final String accessKeySecret = randomString();
		final String systemId = randomString();
		final String device1Id = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, accessKeyId,
				ACCESS_KEY_SECRET_SETTING, accessKeySecret
			));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping

		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties for energy imp/exp, that support both inverter and meter channels

		final String channel1Name = "EnergyExported";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "wh_exp", Reference,
				systemDevicePlaceholderComponentValueRef(channel1Name));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String channel2Name = "EnergyImported";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh_imp", Reference,
				systemDevicePlaceholderComponentValueRef(channel2Name));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String inv1SourceId = "inv/1";
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId("unused");
		datumStream.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING,
				Map.of("/%s/%s".formatted(systemId, device1Id), inv1SourceId)));

		// HTTP requests: 1x for device day, max 7 days

		final String responseJsonTemplate = """
				{
				  "pvSystemId": "ced6f980-8907-4128-87ea-000000000000",
				  "deviceId": "3b482b62-1754-48f1-a0ca-000000000000",
				  "data": [
				    {
				      "logDateTime": %s,
				      "logDuration": 300,
				      "channels": [
				        {
				          "channelName": "EnergyExported",
				          "channelType": "Energy",
				          "unit": "Wh",
				          "value": 1.0
				        },
				        {
				          "channelName": "EnergyImported",
				          "channelType": "Energy",
				          "unit": "Wh",
				          "value": 2.0
				        }
				      ]
				    }
				  ],
				  "links": {
				    "first": "https://api",
				    "prev": null,
				    "self": "https://api",
				    "next": null,
				    "last": "https://api",
				    "totalItemsCount": 1
				  }
				}
				""";

		final Instant startDate = clock.instant().minus(8, DAYS);
		final Instant endDate = clock.instant();
		final Instant usedEndDate = startDate.plus(7, DAYS);

		List<Instant> datumTimestamps = new ArrayList<>();
		List<URI> expectedUris = new ArrayList<>();

		for ( int i = 0; i < 7; i++ ) {
			// @formatter:off
			URI expectedUri = UriComponentsBuilder.fromUri(BASE_URI)
					.path(DEVICE_HISTORY_URL_TEMPLATE)
					.queryParam(START_AT_PARAM, startDate.plus(i, DAYS))
					.queryParam(END_AT_PARAM, startDate.plus(i + 1, DAYS))
					.queryParam(OFFSET_PARAM, 0L)
					.queryParam(LIMIT_PARAM, DEFAULT_QUERY_LIMIT)
					.buildAndExpand(systemId, device1Id)
					.toUri()
					;
			// @formatter:on
			expectedUris.add(expectedUri);

			Instant datumTimestamp = startDate.plus(i + 1, DAYS).minusSeconds(300);
			datumTimestamps.add(datumTimestamp);

			var res = getObjectFromJSON(
					responseJsonTemplate.formatted(JsonUtils.getJSONString(datumTimestamp.toString())),
					JsonNode.class);
			http.respondJson(res);
		}

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(startDate);
		filter.setEndDate(endDate);
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		and.then(http.requests()).as("HTTP requests made").hasSize(7);

		and.then(http.requests())
			.extracting(HttpRequest::getURI)
			.containsExactlyElementsOf(expectedUris)
			;

		and.then(http.requests())
			.allSatisfy(req -> {
				and.then(req)
					.as("HTTP method is GET")
					.returns(HttpMethod.GET, from(HttpRequest::getMethod))
					;
			})
			.extracting(HttpRequest::getHeaders)
			.allSatisfy(headers -> {
				and.then(headers.toSingleValueMap())
					.as("API ID provided in HTTP request header")
					.containsEntry(ACCESS_KEY_ID_HEADER, accessKeyId)
					.as("API secret provided in HTTP request header")
					.containsEntry(ACCES_KEY_SECRET_HEADER, accessKeySecret)
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is filter start date truncated to hours")
			.returns(filter.getStartDate().truncatedTo(HOURS), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is filter end date truncated to maximum filter time range")
			.returns(usedEndDate, from(DateRangeCriteria::getEndDate))
			;

		and.then(result)
			.as("Datum parsed from HTTP responses (one per day)")
			.hasSize(7)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream sourceIdMap")
					.returns(inv1SourceId, from(Datum::getSourceId))
					;
			})
			.extracting(Datum::getTimestamp)
			.as("All datum from day HTTP requests returned")
			.containsExactlyElementsOf(datumTimestamps)
			;
		// @formatter:on
	}

	@Test
	public void datum_mappedSourceIds_withPlaceholders_multiStreamLag_withinTolerance() {
		// GIVEN
		final String accessKeyId = randomString();
		final String accessKeySecret = randomString();
		final String systemId1 = randomString();
		final String device1Id1 = randomString();
		final String systemId2 = randomString();
		final String device1Id2 = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, accessKeyId,
				ACCESS_KEY_SECRET_SETTING, accessKeySecret
			));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping

		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties for energy imp/exp, that support both inverter and meter channels

		final String channel1Name = "EnergyExported";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "wh_exp", Reference,
				systemDevicePlaceholderComponentValueRef(channel1Name));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String channel2Name = "EnergyImported";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh_imp", Reference,
				systemDevicePlaceholderComponentValueRef(channel2Name));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String inv1SourceId = "inv/1";
		final String inv2SourceId = "inv/2";
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId("unused");

		SequencedMap<String, String> sourceIdMap = new LinkedHashMap<>();
		sourceIdMap.put("/%s/%s".formatted(systemId1, device1Id1), inv1SourceId);
		sourceIdMap.put("/%s/%s".formatted(systemId2, device1Id2), inv2SourceId);
		datumStream.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING, sourceIdMap));

		// setup clock to be near end of requested data period

		final Instant startDate = Instant.parse("2025-03-23T01:00:00Z");
		final Instant endDate = startDate.plus(1L, HOURS);

		clock.setInstant(endDate.plusSeconds(1));

		// HTTP requests: 1x per device

		http.respondJson(getObjectFromJSON(
				utf8StringResource("fronius-device-history-inverter-02.json", getClass()),
				ObjectNode.class))
				.respondJson(getObjectFromJSON(
						utf8StringResource("fronius-device-history-inverter-02a.json", getClass()),
						ObjectNode.class));

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(startDate);
		filter.setEndDate(endDate);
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
					.as("Request headers contains API key")
					.containsEntry(ACCESS_KEY_ID_HEADER, accessKeyId)
					.as("Request headers contains API secret")
					.containsEntry(ACCES_KEY_SECRET_HEADER, accessKeySecret)
					;
			})
			.satisfies(reqs -> {
				URI expectedDevice1Day1Page1Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, startDate)
						.queryParam(END_AT_PARAM, endDate)
						.queryParam(OFFSET_PARAM, 0L)
						.queryParam(LIMIT_PARAM, DEFAULT_QUERY_LIMIT)
						.buildAndExpand(systemId1, device1Id1)
						.toUri()
						;

				URI expectedDevice2Day1Page1Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, startDate)
						.queryParam(END_AT_PARAM, endDate)
						.queryParam(OFFSET_PARAM, 0L)
						.queryParam(LIMIT_PARAM, DEFAULT_QUERY_LIMIT)
						.buildAndExpand(systemId2, device1Id2)
						.toUri()
						;

				and.then(reqs).element(0)
					.as("Request device 1 day 1 page 1")
					.returns(expectedDevice1Day1Page1Uri, from(HttpRequest::getURI))
					;
				and.then(reqs).element(1)
					.as("Request device 2 day 1 page 2")
					.returns(expectedDevice2Day1Page1Uri, from(HttpRequest::getURI))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is filter start date truncated to hours")
			.returns(filter.getStartDate().truncatedTo(HOURS), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is filter end date truncated to hours")
			.returns(filter.getEndDate().truncatedTo(HOURS), from(DateRangeCriteria::getEndDate))
			;

		and.then(result)
			.as("Datum parsed from HTTP responses")
			.hasSize(3)
			.elements(0, 1)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream sourceIdMap")
					.returns(inv1SourceId, from(Datum::getSourceId))
					;
			})
			.extracting(Datum::getTimestamp)
			.as("All datum from HTTP request for stream 1 returned")
			.containsExactly(
					  Instant.parse("2025-03-23T01:25:00Z")
					, Instant.parse("2025-03-23T01:30:00Z")
					)
			;

		and.then(result)
			.as("Datum parsed from HTTP responses")
			.elements(2)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream sourceIdMap")
					.returns(inv2SourceId, from(Datum::getSourceId))
					;
			})
			.extracting(Datum::getTimestamp)
			.as("All datum from HTTP request for stream 2 returned")
			.containsExactly(
					  Instant.parse("2025-03-23T01:25:00Z")
					)
			;


		and.then(result)
			.asInstanceOf(type(CloudDatumStreamQueryResult.class))
			.extracting(CloudDatumStreamQueryResult::getNextQueryFilter)
			.as("Next query filter returned")
			.isNotNull()
			.as("01:25 returned, as the least of all greatest timestamps per stream")
			.returns(Instant.parse("2025-03-23T01:25:00Z"), from(CloudDatumStreamQueryFilter::getStartDate))
			;
		// @formatter:on
	}

	@Test
	public void datum_mappedSourceIds_withPlaceholders_multiStreamLag_outsideTolerance() {
		// GIVEN
		final String accessKeyId = randomString();
		final String accessKeySecret = randomString();
		final String systemId1 = randomString();
		final String device1Id1 = randomString();
		final String systemId2 = randomString();
		final String device1Id2 = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, accessKeyId,
				ACCESS_KEY_SECRET_SETTING, accessKeySecret
			));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping

		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties for energy imp/exp, that support both inverter and meter channels

		final String channel1Name = "EnergyExported";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "wh_exp", Reference,
				systemDevicePlaceholderComponentValueRef(channel1Name));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String channel2Name = "EnergyImported";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh_imp", Reference,
				systemDevicePlaceholderComponentValueRef(channel2Name));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String inv1SourceId = "inv/1";
		final String inv2SourceId = "inv/2";
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId("unused");

		SequencedMap<String, String> sourceIdMap = new LinkedHashMap<>();
		sourceIdMap.put("/%s/%s".formatted(systemId1, device1Id1), inv1SourceId);
		sourceIdMap.put("/%s/%s".formatted(systemId2, device1Id2), inv2SourceId);
		datumStream.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING, sourceIdMap));

		// setup clock to be 1y after end of requested data period

		final Instant startDate = Instant.parse("2025-03-23T01:00:00Z");
		final Instant endDate = startDate.plus(1L, HOURS);

		clock.setInstant(endDate.plus(365, DAYS));

		// HTTP requests: 1x per device

		http.respondJson(getObjectFromJSON(
				utf8StringResource("fronius-device-history-inverter-02.json", getClass()),
				ObjectNode.class))
				.respondJson(getObjectFromJSON(
						utf8StringResource("fronius-device-history-inverter-02a.json", getClass()),
						ObjectNode.class));

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(startDate);
		filter.setEndDate(endDate);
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
					.as("Request headers contains API key")
					.containsEntry(ACCESS_KEY_ID_HEADER, accessKeyId)
					.as("Request headers contains API secret")
					.containsEntry(ACCES_KEY_SECRET_HEADER, accessKeySecret)
					;
			})
			.satisfies(reqs -> {
				URI expectedDevice1Day1Page1Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, startDate)
						.queryParam(END_AT_PARAM, endDate)
						.queryParam(OFFSET_PARAM, 0L)
						.queryParam(LIMIT_PARAM, DEFAULT_QUERY_LIMIT)
						.buildAndExpand(systemId1, device1Id1)
						.toUri()
						;

				URI expectedDevice2Day1Page1Uri = UriComponentsBuilder.fromUri(BASE_URI)
						.path(DEVICE_HISTORY_URL_TEMPLATE)
						.queryParam(START_AT_PARAM, startDate)
						.queryParam(END_AT_PARAM, endDate)
						.queryParam(OFFSET_PARAM, 0L)
						.queryParam(LIMIT_PARAM, DEFAULT_QUERY_LIMIT)
						.buildAndExpand(systemId2, device1Id2)
						.toUri()
						;

				and.then(reqs).element(0)
					.as("Request device 1 day 1 page 1")
					.returns(expectedDevice1Day1Page1Uri, from(HttpRequest::getURI))
					;
				and.then(reqs).element(1)
					.as("Request device 2 day 1 page 2")
					.returns(expectedDevice2Day1Page1Uri, from(HttpRequest::getURI))
					;
			})
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is filter start date truncated to hours")
			.returns(filter.getStartDate().truncatedTo(HOURS), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is filter end date truncated to hours")
			.returns(filter.getEndDate().truncatedTo(HOURS), from(DateRangeCriteria::getEndDate))
			;

		and.then(result)
			.as("Datum parsed from HTTP responses")
			.hasSize(3)
			.elements(0, 1)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream sourceIdMap")
					.returns(inv1SourceId, from(Datum::getSourceId))
					;
			})
			.extracting(Datum::getTimestamp)
			.as("All datum from HTTP request for stream 1 returned")
			.containsExactly(
					  Instant.parse("2025-03-23T01:25:00Z")
					, Instant.parse("2025-03-23T01:30:00Z")
					)
			;

		and.then(result)
			.as("Datum parsed from HTTP responses")
			.elements(2)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream sourceIdMap")
					.returns(inv2SourceId, from(Datum::getSourceId))
					;
			})
			.extracting(Datum::getTimestamp)
			.as("All datum from HTTP request for stream 2 returned")
			.containsExactly(
					  Instant.parse("2025-03-23T01:25:00Z")
					)
			;


		and.then(result)
			.asInstanceOf(type(CloudDatumStreamQueryResult.class))
			.extracting(CloudDatumStreamQueryResult::getNextQueryFilter)
			.as("No next query filter returned because clock is beyond multi stream lag tolerance")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void datum_timeJump() {
		// GIVEN
		service.setDatumDao(datumDao);

		final String accessKeyId = randomString();
		final String accessKeySecret = randomString();
		final String systemId = randomString();
		final String device1Id = randomString();

		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, accessKeyId,
				ACCESS_KEY_SECRET_SETTING, accessKeySecret
			));
		// @formatter:on

		given(integrationDao.get(integration.getId())).willReturn(integration);

		// configure datum stream mapping

		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				TEST_USER_ID, randomLong(), now(), randomString(), integration.getConfigId());

		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// configure datum stream properties for energy imp/exp, that support both inverter and meter channels

		final String channel1Name = "EnergyExported";
		final CloudDatumStreamPropertyConfiguration prop1 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 1, now(), Instantaneous, "wh_exp", Reference,
				systemDevicePlaceholderComponentValueRef(channel1Name));
		prop1.setScale(0);
		prop1.setEnabled(true);

		final String channel2Name = "EnergyImported";
		final CloudDatumStreamPropertyConfiguration prop2 = new CloudDatumStreamPropertyConfiguration(
				TEST_USER_ID, mapping.getConfigId(), 2, now(), Instantaneous, "wh_imp", Reference,
				systemDevicePlaceholderComponentValueRef(channel2Name));
		prop2.setScale(0);
		prop2.setEnabled(true);

		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop1, prop2));

		// configure datum stream
		final Long nodeId = randomLong();
		final String inv1SourceId = "inv/1";
		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(nodeId);
		datumStream.setSourceId("unused");
		datumStream.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING,
				Map.of("/%s/%s".formatted(systemId, device1Id), inv1SourceId)));

		// HTTP requests: 1x for device day, max 7 days

		final String responseJsonTemplate = """
				{
				  "pvSystemId": "ced6f980-8907-4128-87ea-000000000000",
				  "deviceId": "3b482b62-1754-48f1-a0ca-000000000000",
				  "data": [
				    {
				      "logDateTime": %s,
				      "logDuration": 300,
				      "channels": [
				        {
				          "channelName": "EnergyExported",
				          "channelType": "Energy",
				          "unit": "Wh",
				          "value": 1.0
				        },
				        {
				          "channelName": "EnergyImported",
				          "channelType": "Energy",
				          "unit": "Wh",
				          "value": 2.0
				        }
				      ]
				    }
				  ],
				  "links": {
				    "first": "https://api",
				    "prev": null,
				    "self": "https://api",
				    "next": null,
				    "last": "https://api",
				    "totalItemsCount": 1
				  }
				}
				""";

		final Instant startDate = clock.instant().minus(8, DAYS);
		final Instant endDate = clock.instant();
		final Instant usedEndDate = startDate.plus(7, DAYS);

		List<Instant> datumTimestamps = new ArrayList<>();
		List<URI> expectedUris = new ArrayList<>();

		for ( int i = 0; i < 7; i++ ) {
			// @formatter:off
			URI expectedUri = UriComponentsBuilder.fromUri(BASE_URI)
					.path(DEVICE_HISTORY_URL_TEMPLATE)
					.queryParam(START_AT_PARAM, startDate.plus(i, DAYS))
					.queryParam(END_AT_PARAM, startDate.plus(i + 1, DAYS))
					.queryParam(OFFSET_PARAM, 0L)
					.queryParam(LIMIT_PARAM, DEFAULT_QUERY_LIMIT)
					.buildAndExpand(systemId, device1Id)
					.toUri()
					;
			// @formatter:on
			expectedUris.add(expectedUri);

			Instant datumTimestamp = startDate.plus(i + 1, DAYS).minusSeconds(300);
			datumTimestamps.add(datumTimestamp);

			var res = getObjectFromJSON(
					responseJsonTemplate.formatted(JsonUtils.getJSONString(datumTimestamp.toString())),
					JsonNode.class);
			http.respondJson(res);
		}

		// lookup previous datum for first datum in result set
		final Instant firstDatumTs = datumTimestamps.getFirst();
		final Instant prevDatumTs = firstDatumTs.minus(100, ChronoUnit.HOURS);
		final String deviceRef = "/%s/%s".formatted(systemId, device1Id);
		final var prevDatum = new DatumEntity(new DatumPK(UUID.randomUUID(), prevDatumTs), null,
				new DatumProperties());
		given(datumDao
				.findFiltered(any()))
						.willReturn(
								new BasicObjectDatumStreamFilterResults<>(
										Map.of(prevDatum.streamId(),
												emptyMeta(prevDatum.streamId(), "UTC",
														datumStream.getKind(), nodeId, inv1SourceId)),
										List.of(prevDatum)));

		// WHEN
		BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(startDate);
		filter.setEndDate(endDate);
		CloudDatumStreamQueryResult result = service.datum(datumStream, filter);

		// THEN
		// @formatter:off
		and.then(http.requests()).as("HTTP requests made").hasSize(7);

		and.then(http.requests())
			.extracting(HttpRequest::getURI)
			.containsExactlyElementsOf(expectedUris)
			;

		and.then(http.requests())
			.allSatisfy(req -> {
				and.then(req)
					.as("HTTP method is GET")
					.returns(HttpMethod.GET, from(HttpRequest::getMethod))
					;
			})
			.extracting(HttpRequest::getHeaders)
			.allSatisfy(headers -> {
				and.then(headers.toSingleValueMap())
					.as("API ID provided in HTTP request header")
					.containsEntry(ACCESS_KEY_ID_HEADER, accessKeyId)
					.as("API secret provided in HTTP request header")
					.containsEntry(ACCES_KEY_SECRET_HEADER, accessKeySecret)
					;
			})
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
			.returns(inv1SourceId, from(DatumCriteria::getSourceId))
			;

		and.then(result.getUsedQueryFilter())
			.as("Used query filter provided")
			.isNotNull()
			.as("Used query start date is filter start date truncated to hours")
			.returns(filter.getStartDate().truncatedTo(HOURS), from(DateRangeCriteria::getStartDate))
			.as("Used query end date is filter end date truncated to maximum filter time range")
			.returns(usedEndDate, from(DateRangeCriteria::getEndDate))
			;

		and.then(result)
			.as("Datum parsed from HTTP responses (one per day)")
			.hasSize(7)
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind is from DatumStream configuration")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID is from DatumStream configuration")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID is from DatumStream sourceIdMap")
					.returns(inv1SourceId, from(Datum::getSourceId))
					;
			})
			.extracting(Datum::getTimestamp)
			.as("All datum from day HTTP requests returned")
			.containsExactlyElementsOf(datumTimestamps)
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
					.returns(inv1SourceId, from(DatumAuxiliaryRecord::getSourceId))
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
									deviceRef, expectedUris.get(0), null, timeGapStartTs, timeGapEndTs, true, null))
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
									deviceRef, expectedUris.get(0), null, timeGapStartTs, timeGapEndTs, false,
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

	private CloudDatumStreamConfiguration datumStream(String deviceId) {
		final var integration = new CloudIntegrationConfiguration(TEST_USER_ID, randomLong(), now(),
				randomString(), randomString());
		// @formatter:off
		integration.setServiceProps(Map.of(
				ACCESS_KEY_ID_SETTING, randomString(),
				ACCESS_KEY_SECRET_SETTING, randomString()
			));
		// @formatter:on
		given(integrationDao.get(integration.getId())).willReturn(integration);

		final var mapping = new CloudDatumStreamMappingConfiguration(TEST_USER_ID, randomLong(), now(),
				randomString(), integration.getConfigId());
		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		final var prop = new CloudDatumStreamPropertyConfiguration(TEST_USER_ID, mapping.getConfigId(),
				1, now(), Instantaneous, "wh_exp", Reference,
				"/%s/%s/EnergyExported".formatted(randomString(), deviceId));
		prop.setEnabled(true);
		given(datumStreamPropertyDao.findAll(TEST_USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop));

		final var result = new CloudDatumStreamConfiguration(TEST_USER_ID, randomLong(), now(),
				randomString(), randomString(), ObjectDatumKind.Node);
		result.setDatumStreamMappingId(mapping.getConfigId());
		result.setObjectId(randomLong());
		result.setSourceId(randomString());
		return result;
	}

	private BasicQueryFilter filterForLastHour() {
		final var result = new BasicQueryFilter();
		result.setStartDate(clock.instant().minus(1, HOURS));
		result.setEndDate(clock.instant());
		return result;
	}

	/**
	 * Give the same response to all requests, but stop after some requests, so
	 * that a loop without end does not make a test hang.
	 */
	private void respondAlways(@Nullable String json) {
		final var count = new AtomicInteger();
		http.respond(req -> {
			if ( count.incrementAndGet() > 100 ) {
				throw new AssertionError("Too many requests.");
			}
			return (json != null ? withSuccess(json, MediaType.APPLICATION_JSON) : withSuccess())
					.createResponse(req);
		});
	}

	/**
	 * No more pages are requested when a response does not say there are more.
	 */
	@ParameterizedTest
	@NullSource
	// @formatter:off
	@ValueSource(strings = {
			"{}",
			"{\"data\":[]}",
			"{\"links\":null}",
			"{\"links\":{}}",
			"{\"links\":{\"next\":null}}",
			"{\"links\":{\"next\":null,\"totalItemsCount\":10000}}",
			"{\"links\":{\"totalItemsCount\":10000}}",
			"{\"links\":{\"next\":\"http://localhost/\",\"totalItemsCount\":0}}",
			})
	// @formatter:on
	public void datum_paging_noMorePages(@Nullable String json) {
		// GIVEN
		final CloudDatumStreamConfiguration datumStream = datumStream(randomString());
		respondAlways(json);

		// WHEN
		final CloudDatumStreamQueryResult result = service.datum(datumStream, filterForLastHour());

		// THEN
		// @formatter:off
		and.then(http.requests())
			.as("Only first page requested")
			.hasSize(1)
			;
		and.then(result)
			.as("No datum available")
			.isEmpty()
			;
		// @formatter:on
	}

	/**
	 * The link to the next page is enough to request it.
	 */
	@Test
	public void datum_paging_nextWithoutTotal() {
		// GIVEN
		final CloudDatumStreamConfiguration datumStream = datumStream(randomString());
		final String page = """
				{
					"data":[{
						"logDateTime":"%s",
						"channels":[{"channelName":"EnergyExported","value":1}]
					}],
					"links":{"next":%s}
				}
				""";
		final Instant ts = clock.instant().minus(1, HOURS);
		http.respondJson(page.formatted(ts, "\"http://localhost/\""))
				.respondJson(page.formatted(ts.plusSeconds(300), "null")).respond(_ -> {
					throw new AssertionError("Too many requests.");
				});

		// WHEN
		service.setQueryLimit(1);
		final CloudDatumStreamQueryResult result = service.datum(datumStream, filterForLastHour());

		// THEN
		// @formatter:off
		and.then(http.requests())
			.as("Next page requested, and no more after that")
			.hasSize(2)
			;
		and.then(result)
			.extracting(Datum::getTimestamp)
			.as("Datum of both pages returned")
			.containsExactly(ts, ts.plusSeconds(300))
			;
		// @formatter:on
	}

	/**
	 * Responses that never stop saying there are more pages are an error.
	 */
	@ParameterizedTest
	// @formatter:off
	@ValueSource(strings = {
			"{\"links\":{\"next\":\"http://localhost/\"}}",
			"{\"links\":{\"next\":\"http://localhost/\",\"totalItemsCount\":2147483647}}",
			})
	// @formatter:on
	public void datum_paging_neverEnds(String json) {
		// GIVEN
		final CloudDatumStreamConfiguration datumStream = datumStream(randomString());
		respondAlways(json);

		// WHEN
		service.setQueryLimit(20);
		final Throwable thrown = catchThrowable(() -> service.datum(datumStream, filterForLastHour()));

		// THEN
		// @formatter:off
		and.then(thrown)
			.as("Too many pages is an error, to not leave out datum silently")
			.isInstanceOf(RemoteServiceException.class)
			;
		and.then(http.requests())
			.as("Stopped after pages for one entry per minute, both ends of the hour included")
			.hasSize(4)
			;
		// @formatter:on
	}

}
