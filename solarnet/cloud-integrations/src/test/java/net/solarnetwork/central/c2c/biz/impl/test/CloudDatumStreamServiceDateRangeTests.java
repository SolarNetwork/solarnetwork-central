/* ==================================================================
 * CloudDatumStreamServiceDateRangeTests.java - 31/12/2026 12:30:00 pm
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

import static java.time.Instant.EPOCH;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.test.CommonTestUtils.RNG;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.fixed.FixedIntervalCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.AlsoEnergyCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.BaseCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.EgaugeCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.EnphaseCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SmaCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SolarEdgeV1CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SolcastIrradianceCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SolrenViewCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.solaredge.SolarEdgeV2CloudDatumStreamService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamValueType;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.common.dao.ClientAccessTokenDao;
import net.solarnetwork.central.support.ExceptionUtils;
import net.solarnetwork.central.test.MockRestClient;
import net.solarnetwork.domain.datum.DatumSamplesType;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the dates of a query, for all {@link CloudDatumStreamService}
 * implementations that need them.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class CloudDatumStreamServiceDateRangeTests {

	private static final String START_DATE_REQUIRED = "The start date is required.";
	private static final String END_DATE_REQUIRED = "The end date is required.";

	private static final Instant TEST_DATE = Instant.parse("2026-12-01T00:00:00Z");

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private TextEncryptor encryptor;

	@Mock
	private CloudIntegrationsExpressionService expressionService;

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

	@Mock
	private ClientAccessTokenDao clientAccessTokenDao;

	private final Clock clock = Clock.fixed(TEST_DATE, UTC);

	// fails on any request, because none are expected
	private final MockRestClient http = MockRestClient.create();

	private static Stream<Named<Function<CloudDatumStreamServiceDateRangeTests, BaseCloudDatumStreamService>>> services() {
		// @formatter:off
		return Stream.of(
				Named.of("SolarEdge V1", t -> new SolarEdgeV1CloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.clock)),
				Named.of("SolarEdge V2", t -> new SolarEdgeV2CloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.clock)),
				Named.of("Solcast", t -> new SolcastIrradianceCloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.clock)),
				Named.of("Fronius", t -> new FroniusCloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.clock)),
				Named.of("SolrenView", t -> new SolrenViewCloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.clock)),
				Named.of("AlsoEnergy", t -> new AlsoEnergyCloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.oauthClientManager, t.clock, null)),
				Named.of("Enphase", t -> new EnphaseCloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.oauthClientManager, t.clock, null)),
				Named.of("SMA", t -> new SmaCloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.oauthClientManager, t.clock, null)),
				Named.of("eGauge", t -> new EgaugeCloudDatumStreamService(
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao, t.http.client(), t.clock, RNG, t.clientAccessTokenDao)),
				Named.of("Fixed", t -> new FixedIntervalCloudDatumStreamService(t.clock,
						t.userEventAppenderBiz, t.encryptor,
						t.expressionService, t.integrationDao, t.datumStreamDao, t.datumStreamMappingDao,
						t.datumStreamPropertyDao))
				);
		// @formatter:on
	}

	private String errorMessage(
			Function<CloudDatumStreamServiceDateRangeTests, BaseCloudDatumStreamService> factory,
			@Nullable Instant startDate, @Nullable Instant endDate) {
		// GIVEN
		final BaseCloudDatumStreamService service = factory.apply(this);
		final ResourceBundleMessageSource msg = new ResourceBundleMessageSource();
		msg.setBasenames(service.getClass().getName(), BaseCloudDatumStreamService.class.getName());
		service.setMessageSource(msg);

		final Long userId = randomLong();
		final CloudIntegrationConfiguration integration = new CloudIntegrationConfiguration(userId,
				randomLong(), EPOCH, randomString(), randomString());
		given(integrationDao.get(integration.getId())).willReturn(integration);

		final CloudDatumStreamMappingConfiguration mapping = new CloudDatumStreamMappingConfiguration(
				userId, randomLong(), EPOCH, randomString(), integration.getConfigId());
		given(datumStreamMappingDao.get(mapping.getId())).willReturn(mapping);

		// a valid SMA reference, for which that service looks up the time zone of the system
		final CloudDatumStreamPropertyConfiguration property = new CloudDatumStreamPropertyConfiguration(
				userId, mapping.getConfigId(), 0, EPOCH, DatumSamplesType.Instantaneous, "watts",
				CloudDatumStreamValueType.Reference, "/1/2/EnergyAndPowerPv/pvGeneration");
		property.setEnabled(true);
		given(datumStreamPropertyDao.findAll(userId, mapping.getConfigId(), null))
				.willReturn(List.of(property));

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(userId,
				randomLong(), EPOCH, randomString(), randomString(), ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(mapping.getConfigId());
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());
		datumStream.setServiceProps(Map.of("deviceId", "device", "lat", "1", "lon", "2"));

		// WHEN
		final BasicQueryFilter filter = new BasicQueryFilter();
		filter.setStartDate(startDate);
		filter.setEndDate(endDate);
		final ValidationException result = catchThrowableOfType(ValidationException.class,
				() -> service.datum(datumStream, filter));

		// THEN
		and.then(result).as("Request is not valid").isNotNull();
		then(oauthClientManager).shouldHaveNoInteractions();
		return ExceptionUtils.generateErrorsMessage(result.getErrors(), Locale.ENGLISH,
				result.getMessageSource());
	}

	@ParameterizedTest
	@MethodSource("services")
	public void datum_noStartDate(
			Function<CloudDatumStreamServiceDateRangeTests, BaseCloudDatumStreamService> factory) {
		and.then(errorMessage(factory, null, TEST_DATE)).isEqualTo(START_DATE_REQUIRED);
	}

	@ParameterizedTest
	@MethodSource("services")
	public void datum_noEndDate(
			Function<CloudDatumStreamServiceDateRangeTests, BaseCloudDatumStreamService> factory) {
		and.then(errorMessage(factory, TEST_DATE, null)).isEqualTo(END_DATE_REQUIRED);
	}

	@ParameterizedTest
	@MethodSource("services")
	public void datum_noDates(
			Function<CloudDatumStreamServiceDateRangeTests, BaseCloudDatumStreamService> factory) {
		and.then(errorMessage(factory, null, null))
				.isEqualTo(START_DATE_REQUIRED + " " + END_DATE_REQUIRED);
	}

}
