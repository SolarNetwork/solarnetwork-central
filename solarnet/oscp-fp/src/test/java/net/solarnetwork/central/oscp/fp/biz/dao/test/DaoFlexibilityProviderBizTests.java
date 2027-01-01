/* ==================================================================
 * DaoFlexibilityProviderBizTests.java - 17/08/2022 8:26:20 am
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.fp.biz.dao.test;

import static java.time.Instant.now;
import static java.util.Collections.emptyList;
import static java.util.Collections.singleton;
import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.oscp.domain.MeasurementPeriod.FifteenMinute;
import static net.solarnetwork.central.oscp.domain.OscpUserEvents.CAPACITY_PROVIDER_TAG;
import static net.solarnetwork.central.oscp.domain.OscpUserEvents.ERROR_TAG;
import static net.solarnetwork.central.oscp.domain.OscpUserEvents.HTTP_TAG;
import static net.solarnetwork.central.oscp.domain.OscpUserEvents.OSCP_TAG;
import static net.solarnetwork.central.oscp.domain.OscpUserEvents.REGISTER_TAG;
import static net.solarnetwork.central.oscp.domain.OscpUserEvents.UPDATE_GROUP_CAPACITY_FORECAST_TAG;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.CORRELATION_ID_HEADER;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.REGISTER_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.REQUEST_ID_HEADER;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.GROUP_CAPACITY_COMPLIANCE_ERROR_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.tokenAuthorizationHeader;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.ADJUST_GROUP_CAPACITY_FORECAST_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.HANDSHAKE_ACK_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.UPDATE_GROUP_CAPACITY_FORECAST_URL_PATH;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static org.assertj.core.api.InstanceOfAssertFactories.array;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.springframework.http.HttpHeaders.ACCEPT;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.InstantSource;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.CapacityGroupConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityGroupSettingsDao;
import net.solarnetwork.central.oscp.dao.CapacityOptimizerConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityProviderConfigurationDao;
import net.solarnetwork.central.oscp.dao.ConfigurationFilter;
import net.solarnetwork.central.oscp.dao.FlexibilityProviderDao;
import net.solarnetwork.central.oscp.domain.AuthRoleInfo;
import net.solarnetwork.central.oscp.domain.CapacityForecast;
import net.solarnetwork.central.oscp.domain.BaseOscpExternalSystemConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupSettings;
import net.solarnetwork.central.oscp.domain.CapacityOptimizerConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.oscp.domain.DatumPublishEvent;
import net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties;
import net.solarnetwork.central.oscp.domain.ForecastType;
import net.solarnetwork.central.oscp.domain.MeasurementStyle;
import net.solarnetwork.central.oscp.domain.MeasurementUnit;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.OscpUserEvents;
import net.solarnetwork.central.oscp.domain.Phase;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;
import net.solarnetwork.central.oscp.domain.SystemSettings;
import net.solarnetwork.central.oscp.domain.TimeBlockAmount;
import net.solarnetwork.central.oscp.domain.UserSettings;
import net.solarnetwork.central.oscp.fp.biz.dao.DaoFlexibilityProviderBiz;
import net.solarnetwork.central.oscp.http.RestClientExternalSystemClient;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.KeyValuePair;
import net.solarnetwork.test.CallingThreadExecutorService;
import net.solarnetwork.web.jakarta.support.LoggingHttpRequestInterceptor;
import oscp.v20.AdjustGroupCapacityForecast;
import oscp.v20.GroupCapacityComplianceError;
import oscp.v20.HandshakeAcknowledge;
import oscp.v20.Register;
import oscp.v20.UpdateGroupCapacityForecast;
import oscp.v20.VersionUrl;
import tools.jackson.databind.ObjectMapper;

/**
 * Test cases for the {@link DaoFlexibilityProviderBiz} class.
 *
 * @author matt
 * @version 1.3
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoFlexibilityProviderBizTests {

	private static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private FlexibilityProviderDao flexibilityProviderDao;

	@Mock
	private CapacityProviderConfigurationDao capacityProviderDao;

	@Mock
	private CapacityOptimizerConfigurationDao capacityOptimizerDao;

	@Mock
	private CapacityGroupConfigurationDao capacityGroupDao;

	@Mock
	private CapacityGroupSettingsDao capacitySettingsDao;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private Consumer<DatumPublishEvent> fluxPublisher;

	@Mock
	private PlatformTransactionManager txManager;

	@Captor
	private ArgumentCaptor<ConfigurationFilter> cpFilterCaptor;

	@Captor
	private ArgumentCaptor<ConfigurationFilter> coFilterCaptor;

	@Captor
	private ArgumentCaptor<String> tokenCaptor;

	@Captor
	private ArgumentCaptor<GeneralNodeDatum> datumCaptor;

	@Captor
	private ArgumentCaptor<DatumPublishEvent> datumPublishEventCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> logEventInfoCaptor;

	private ObjectMapper objectMapper;
	private CallingThreadExecutorService executor;
	private MockRestServiceServer mockExternalSystem;
	private DaoFlexibilityProviderBiz biz;

	@BeforeEach
	public void setup() {
		objectMapper = JsonUtils.JSON_OBJECT_MAPPER;
		executor = new CallingThreadExecutorService();
		RestClient.Builder restClient = RestClient.builder()
				.requestInterceptor(new LoggingHttpRequestInterceptor());

		mockExternalSystem = MockRestServiceServer.bindTo(restClient).build();
		biz = new DaoFlexibilityProviderBiz(executor,
				new RestClientExternalSystemClient(restClient.build(), userEventAppenderBiz),
				userEventAppenderBiz, flexibilityProviderDao, capacityProviderDao, capacityOptimizerDao,
				capacityGroupDao, capacitySettingsDao, nodeOwnershipDao);
		biz.setTaskStartDelay(0);
		biz.setTaskStartDelayRandomness(0);
		biz.setClock(InstantSource.fixed(NOW));
		biz.setDatumDao(datumDao);
		biz.setFluxPublisher(fluxPublisher);
		// no biz.setTxTemplate(tt); to use test transaction
	}

	@AfterEach
	public void teardown() {
		mockExternalSystem.verify();
	}

	@Test
	public void register_cp_configurationNotFound() {
		// GIVEN
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityProvider);
		final String sysToken = randomUUID().toString();
		final KeyValuePair versionUrl = new KeyValuePair("2.0", "http://localhost:9991/oscp/cp/2.0");

		final FilterResults<CapacityProviderConfiguration, UserLongCompositePK> cpResults = new BasicFilterResults<>(
				emptyList());
		given(capacityProviderDao.findFiltered(any())).willReturn(cpResults);

		// WHEN
		CompletableFuture<Void> sysReady = new CompletableFuture<>();
		AuthorizationException ex = assertThrows(AuthorizationException.class, () -> {
			biz.register(authInfo, sysToken, versionUrl, sysReady);
		}, "Exception thrown when CP configuration not found");

		// THEN
		assertThat("Reason is Registration Not Confirmed", ex.getReason(),
				is(equalTo(AuthorizationException.Reason.REGISTRATION_NOT_CONFIRMED)));

		then(capacityProviderDao).should().findFiltered(cpFilterCaptor.capture());
		ConfigurationFilter cpFilter = cpFilterCaptor.getValue();
		assertThat("CP filter included user criteria from auth info", cpFilter.getUserId(),
				is(equalTo(authInfo.id().getUserId())));
		assertThat("CP filter included conf criteria from auth info", cpFilter.getConfigurationId(),
				is(equalTo(authInfo.id().getEntityId())));
	}

	@Test
	public void register_co_configurationNotFound() {
		// GIVEN
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityOptimizer);
		final String sysToken = randomUUID().toString();
		final KeyValuePair versionUrl = new KeyValuePair("2.0", "http://localhost:9991/oscp/co/2.0");

		final FilterResults<CapacityOptimizerConfiguration, UserLongCompositePK> cpResults = new BasicFilterResults<>(
				emptyList());
		given(capacityOptimizerDao.findFiltered(any())).willReturn(cpResults);

		// WHEN
		CompletableFuture<Void> sysReady = new CompletableFuture<>();
		AuthorizationException ex = assertThrows(AuthorizationException.class, () -> {
			biz.register(authInfo, sysToken, versionUrl, sysReady);
		}, "Exception thrown when CP configuration not found");

		// THEN
		assertThat("Reason is Registration Not Confirmed", ex.getReason(),
				is(equalTo(AuthorizationException.Reason.REGISTRATION_NOT_CONFIRMED)));

		then(capacityOptimizerDao).should().findFiltered(coFilterCaptor.capture());
		ConfigurationFilter coFilter = coFilterCaptor.getValue();
		assertThat("CO filter included user criteria from auth info", coFilter.getUserId(),
				is(equalTo(authInfo.id().getUserId())));
		assertThat("CO filter included conf criteria from auth info", coFilter.getConfigurationId(),
				is(equalTo(authInfo.id().getEntityId())));
	}

	/**
	 * The modification date is loaded with a configuration, so it has to be
	 * updated each time the configuration is saved again.
	 */
	private static void thenModifiedNow(BaseOscpExternalSystemConfiguration<?>... confs) {
		// @formatter:off
		and.then(confs)
			.as("Modification date updated")
			.extracting(BaseOscpExternalSystemConfiguration::getModified)
			.containsOnly(NOW)
			;
		// @formatter:on
	}

	@Test
	public void register_cp() throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final AuthRoleInfo authInfo = new AuthRoleInfo(new UserLongCompositePK(userId, randomLong()),
				OscpRole.CapacityProvider);
		final String sysToken = randomUUID().toString();
		final String oscpVersion = "2.0";
		final KeyValuePair sysVersionUrl = new KeyValuePair(oscpVersion,
				"http://oscp.example.com/oscp/cp/2.0");

		final CapacityProviderConfiguration cp = new CapacityProviderConfiguration(userId, randomLong(),
				now(), randomString(), randomLong(), RegistrationStatus.Pending);
		cp.setFlexibilityProviderId(randomLong());
		final FilterResults<CapacityProviderConfiguration, UserLongCompositePK> cpResults = new BasicFilterResults<>(
				singleton(cp));
		given(capacityProviderDao.findFiltered(any())).willReturn(cpResults);

		// save system versionUrl details
		given(capacityProviderDao.save(same(cp))).willReturn(cp.getId());

		// generate new auth token
		final UserLongCompositePK fpId = new UserLongCompositePK(userId, cp.getFlexibilityProviderId());
		final String fpToken = randomUUID().toString();
		given(flexibilityProviderDao.createAuthToken(fpId)).willReturn(fpToken);

		// the rest happens in async task (but we have forced to calling thread here)

		// get the conf for updating
		final CapacityProviderConfiguration cp2 = cp.clone();
		cp2.setOscpVersion(sysVersionUrl.getKey());
		cp2.setBaseUrl(sysVersionUrl.getValue());
		given(capacityProviderDao.getForUpdate(cp2.getId())).willReturn(cp2);

		given(capacityProviderDao.getExternalSystemAuthToken(cp2.getId())).willReturn(sysToken);

		// call out to the external system registration endpoint
		Entry<String, String> fpVersionUrl = biz.getVersionUrlMap().entrySet().iterator().next();
		Register expectedPost = new Register(fpToken, Collections
				.singletonList(new VersionUrl(fpVersionUrl.getKey(), fpVersionUrl.getValue())));
		String expectedPostJson = objectMapper.writeValueAsString(expectedPost);
		mockExternalSystem.expect(once(), requestTo(sysVersionUrl.getValue() + REGISTER_URL_PATH))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(header(ACCEPT,
						"application/json, application/cbor, application/yaml, application/*+json"))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(expectedPostJson)).andRespond(withNoContent());

		// save system versionUrl details
		given(capacityProviderDao.save(same(cp2))).willReturn(cp2.getId());

		// WHEN
		CompletableFuture<Void> sysReady = CompletableFuture.completedFuture(null);
		biz.register(authInfo, sysToken, sysVersionUrl, sysReady);

		// THEN
		then(capacityProviderDao).should().findFiltered(cpFilterCaptor.capture());
		ConfigurationFilter cpFilter = cpFilterCaptor.getValue();
		assertThat("CP filter included user criteria from auth info", cpFilter.getUserId(),
				is(equalTo(authInfo.id().getUserId())));
		assertThat("CP filter included conf criteria from auth info", cpFilter.getConfigurationId(),
				is(equalTo(authInfo.id().getEntityId())));

		// save system auth token
		then(capacityProviderDao).should().saveExternalSystemAuthToken(cp.getId(), sysToken);

		assertThat("Configuration status updated", cp2.getRegistrationStatus(),
				is(equalTo(RegistrationStatus.Registered)));
		thenModifiedNow(cp, cp2);

		// post events
		then(userEventAppenderBiz).should(times(2)).addEvent(eq(userId), logEventInfoCaptor.capture());
		// @formatter:off
		and.then(logEventInfoCaptor.getAllValues())
			.as("Event 1")
			.element(0)
			.as("Appropriate event tags used")
			.returns(new String[] {OSCP_TAG, CAPACITY_PROVIDER_TAG, REGISTER_TAG}, from(LogEventInfo::getTags))
			.extracting(e -> JsonUtils.getStringMap(e.getData()), map(String.class, Object.class))
			.as("Event data includes config ID")
			.containsEntry(OscpUserEvents.CONFIG_ID_DATA_KEY, cp.getConfigId())
			.as("Event data includes registration status")
			.containsEntry(OscpUserEvents.REGISTRATION_STATUS_DATA_KEY, String.valueOf((char)cp.getRegistrationStatus().getCode()))
			.as("Event data includes version")
			.containsEntry(OscpUserEvents.VERSION_DATA_KEY, oscpVersion)
			.as("Event data includes URL")
			.containsEntry(OscpUserEvents.URL_DATA_KEY, sysVersionUrl.getValue())
			;
		and.then(logEventInfoCaptor.getAllValues())
			.as("Event 2")
			.element(1)
			.as("Appropriate event tags used")
			.returns(new String[] {OSCP_TAG, CAPACITY_PROVIDER_TAG, REGISTER_TAG, HTTP_TAG}, from(LogEventInfo::getTags))
			.extracting(e -> JsonUtils.getStringMap(e.getData()), map(String.class, Object.class))
			.as("Event data includes config ID")
			.containsEntry(OscpUserEvents.CONFIG_ID_DATA_KEY, cp.getConfigId())
			.as("Event data includes registration status")
			.containsEntry(OscpUserEvents.REGISTRATION_STATUS_DATA_KEY, String.valueOf((char)cp.getRegistrationStatus().getCode()))
			.as("Event data includes version")
			.containsEntry(OscpUserEvents.VERSION_DATA_KEY, oscpVersion)
			.as("Event data includes URL")
			.containsEntry(OscpUserEvents.URL_DATA_KEY, sysVersionUrl.getValue() + REGISTER_URL_PATH)
			.as("Event data includes HTTP method")
			.containsEntry(OscpUserEvents.METHOD_DATA_KEY, HttpMethod.POST.toString())
			.as("Event data includes request ID")
			.containsKey(OscpUserEvents.REQUEST_ID_DATA_KEY)
			.hasEntrySatisfying(OscpUserEvents.CONTENT_DATA_KEY, content -> {
				and.then(content)
					.as("Content is Map")
					.isInstanceOf(Map.class)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void register_co() throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final AuthRoleInfo authInfo = new AuthRoleInfo(new UserLongCompositePK(userId, randomLong()),
				OscpRole.CapacityOptimizer);
		final String sysToken = randomUUID().toString();
		final KeyValuePair sysVersionUrl = new KeyValuePair("2.0",
				"http://oscp.example.com/oscp/co/2.0");

		final CapacityOptimizerConfiguration co = new CapacityOptimizerConfiguration(userId,
				randomLong(), now(), randomString(), randomLong(), RegistrationStatus.Pending);
		final FilterResults<CapacityOptimizerConfiguration, UserLongCompositePK> coResults = new BasicFilterResults<>(
				singleton(co));
		given(capacityOptimizerDao.findFiltered(any())).willReturn(coResults);

		// save reg status
		given(capacityOptimizerDao.save(same(co))).willReturn(co.getId());

		// generate new auth token
		final UserLongCompositePK fpId = new UserLongCompositePK(userId, co.getFlexibilityProviderId());
		final String fpToken = randomUUID().toString();
		given(flexibilityProviderDao.createAuthToken(fpId)).willReturn(fpToken);

		// the rest happens in async task (but we have forced to calling thread here)

		// get the conf for updating
		final CapacityOptimizerConfiguration co2 = co.clone();
		co2.setOscpVersion(sysVersionUrl.getKey());
		co2.setBaseUrl(sysVersionUrl.getValue());
		given(capacityOptimizerDao.getForUpdate(co2.getId())).willReturn(co2);

		given(capacityOptimizerDao.getExternalSystemAuthToken(co2.getId())).willReturn(sysToken);

		// call out to the external system registration endpoint
		Entry<String, String> fpVersionUrl = biz.getVersionUrlMap().entrySet().iterator().next();
		Register expectedPost = new Register(fpToken, Collections
				.singletonList(new VersionUrl(fpVersionUrl.getKey(), fpVersionUrl.getValue())));
		String expectedPostJson = objectMapper.writeValueAsString(expectedPost);
		mockExternalSystem.expect(once(), requestTo(sysVersionUrl.getValue() + REGISTER_URL_PATH))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(expectedPostJson)).andRespond(withNoContent());

		// save system versionUrl details
		given(capacityOptimizerDao.save(same(co2))).willReturn(co2.getId());

		// WHEN
		CompletableFuture<Void> sysReady = CompletableFuture.completedFuture(null);
		biz.register(authInfo, sysToken, sysVersionUrl, sysReady);

		// THEN
		then(capacityOptimizerDao).should().findFiltered(coFilterCaptor.capture());
		ConfigurationFilter coFilter = coFilterCaptor.getValue();
		assertThat("CO filter included user criteria from auth info", coFilter.getUserId(),
				is(equalTo(authInfo.id().getUserId())));
		assertThat("CO filter included conf criteria from auth info", coFilter.getConfigurationId(),
				is(equalTo(authInfo.id().getEntityId())));

		// save system auth token
		then(capacityOptimizerDao).should().saveExternalSystemAuthToken(co.getId(), sysToken);

		assertThat("Configuration status updated", co2.getRegistrationStatus(),
				is(equalTo(RegistrationStatus.Registered)));
	}

	private void thenRegistrationFailed(BaseOscpExternalSystemConfiguration<?> conf, int eventCount) {
		// @formatter:off
		and.then(conf.getRegistrationStatus())
			.as("Registration failed")
			.isEqualTo(RegistrationStatus.Failed)
			;

		// the saved status is lost if the transaction is rolled back
		then(txManager).should().commit(any());
		then(txManager).should(never()).rollback(any());

		then(userEventAppenderBiz).should(times(eventCount)).addEvent(eq(conf.getUserId()),
				logEventInfoCaptor.capture());
		and.then(logEventInfoCaptor.getAllValues())
			.as("Error event added after the event of the request")
			.last()
			.extracting(LogEventInfo::getTags, array(String[].class))
			.contains(OSCP_TAG, CAPACITY_PROVIDER_TAG, REGISTER_TAG, ERROR_TAG)
			;
		// @formatter:on
	}

	@Test
	public void register_cp_invalidUrl() {
		// GIVEN
		biz.setTxTemplate(new TransactionTemplate(txManager));

		final Long userId = randomLong();
		final CapacityProviderConfiguration cp = new CapacityProviderConfiguration(userId, randomLong(),
				now(), randomString(), randomLong(), RegistrationStatus.Registered);
		given(capacityProviderDao.findFiltered(any()))
				.willReturn(new BasicFilterResults<>(singleton(cp)));
		given(flexibilityProviderDao.createAuthToken(any())).willReturn(randomString());
		given(capacityProviderDao.getForUpdate(cp.getId())).willReturn(cp);

		// WHEN
		biz.register(new AuthRoleInfo(cp.getId(), OscpRole.CapacityProvider), randomString(),
				new KeyValuePair("2.0", "http://not a valid url"),
				CompletableFuture.completedFuture(null));

		// THEN
		then(capacityProviderDao).should(times(2)).save(same(cp));
		thenModifiedNow(cp);
		// the client adds an error event for the URL as well
		thenRegistrationFailed(cp, 3);
	}

	@Test
	public void register_co_unsupportedVersion() {
		// GIVEN
		biz.setTxTemplate(new TransactionTemplate(txManager));

		final Long userId = randomLong();
		final CapacityOptimizerConfiguration co = new CapacityOptimizerConfiguration(userId,
				randomLong(), now(), randomString(), randomLong(), RegistrationStatus.Pending);
		given(capacityOptimizerDao.findFiltered(any()))
				.willReturn(new BasicFilterResults<>(singleton(co)));
		given(flexibilityProviderDao.createAuthToken(any())).willReturn(randomString());
		given(capacityOptimizerDao.getForUpdate(co.getId())).willReturn(co);

		// WHEN
		biz.register(new AuthRoleInfo(co.getId(), OscpRole.CapacityOptimizer), randomString(),
				new KeyValuePair("1.0", "http://oscp.example.com/oscp/co/1.0"),
				CompletableFuture.completedFuture(null));

		// THEN
		then(capacityOptimizerDao).should(times(2)).save(same(co));
		thenModifiedNow(co);
		thenRegistrationFailed(co, 2);
	}

	/**
	 * A system that can not be registered with in any of the tries is saved as
	 * failed, unless the status was changed, or the system registered again, in
	 * the meantime.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Pending    | false | Failed
			Pending    | true  | Pending
			Registered | false | Registered
			""")
	public void register_cp_lastTryFails(RegistrationStatus currentStatus, boolean registeredAgain,
			RegistrationStatus expectedStatus) {
		// GIVEN
		biz.setTxTemplate(new TransactionTemplate(txManager));

		final Long userId = randomLong();
		final String sysToken = randomString();
		final KeyValuePair sysVersionUrl = new KeyValuePair("2.0", "http://oscp.example.com/oscp/2.0");
		final CapacityProviderConfiguration cp = new CapacityProviderConfiguration(userId, randomLong(),
				now(), randomString(), randomLong(), RegistrationStatus.Pending);
		given(capacityProviderDao.findFiltered(any()))
				.willReturn(new BasicFilterResults<>(singleton(cp)));
		given(flexibilityProviderDao.createAuthToken(any())).willReturn(randomString());

		// the tries use one instance, and the current one is loaded after the last try
		final CapacityProviderConfiguration tryConf = cp.clone();
		tryConf.setOscpVersion(sysVersionUrl.getKey());
		tryConf.setBaseUrl(sysVersionUrl.getValue());
		final CapacityProviderConfiguration currentConf = tryConf.clone();
		currentConf.setRegistrationStatus(currentStatus);
		given(capacityProviderDao.getForUpdate(cp.getId())).willReturn(tryConf, currentConf);

		given(capacityProviderDao.getExternalSystemAuthToken(cp.getId())).willReturn(sysToken, sysToken,
				sysToken, registeredAgain ? randomString() : sysToken);

		mockExternalSystem
				.expect(ExpectedCount.times(3), requestTo(sysVersionUrl.getValue() + REGISTER_URL_PATH))
				.andRespond(withServerError());

		// WHEN
		biz.register(new AuthRoleInfo(cp.getId(), OscpRole.CapacityProvider), sysToken, sysVersionUrl,
				CompletableFuture.completedFuture(null));

		// THEN
		// @formatter:off
		then(txManager).should(times(3)).rollback(any());
		then(txManager).should().commit(any());

		then(capacityProviderDao).should(times(expectedStatus == currentStatus ? 0 : 1))
			.save(same(currentConf))
			;
		then(capacityProviderDao).should(never()).save(same(tryConf));
		and.then(currentConf.getRegistrationStatus())
			.as("Status after the last try")
			.isEqualTo(expectedStatus)
			;
		// @formatter:on
		if ( expectedStatus != currentStatus ) {
			thenModifiedNow(currentConf);
		}
	}

	@Test
	public void handshake_cp() throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final AuthRoleInfo authInfo = new AuthRoleInfo(new UserLongCompositePK(userId, randomLong()),
				OscpRole.CapacityProvider);
		final SystemSettings settings = new SystemSettings(123, EnumSet.of(MeasurementStyle.Continuous));

		// load the configuration
		final CapacityProviderConfiguration cp = new CapacityProviderConfiguration(authInfo.id(), now(),
				randomString(), randomLong(), RegistrationStatus.Registered);
		cp.setOscpVersion("2.0");
		cp.setBaseUrl("http://localhost/" + randomString());
		final FilterResults<CapacityProviderConfiguration, UserLongCompositePK> cpResults = new BasicFilterResults<>(
				singleton(cp));
		given(capacityProviderDao.findFiltered(any())).willReturn(cpResults);

		// the rest happens in async task (but we have forced to calling thread here)

		// get the conf, not for updating
		final CapacityProviderConfiguration cp2 = cp.clone();
		given(capacityProviderDao.get(cp2.getId())).willReturn(cp2);

		// get the system auth token
		final String sysToken = randomUUID().toString();
		given(capacityProviderDao.getExternalSystemAuthToken(cp2.getId())).willReturn(sysToken);

		final String requestId = randomUUID().toString();

		// call out to the external system handshake endpoint
		HandshakeAcknowledge expectedPost = new HandshakeAcknowledge();
		String expectedPostJson = objectMapper.writeValueAsString(expectedPost);
		mockExternalSystem.expect(once(), requestTo(cp2.getBaseUrl() + HANDSHAKE_ACK_URL_PATH))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(header(CORRELATION_ID_HEADER, requestId))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(expectedPostJson)).andRespond(withNoContent());

		// WHEN
		CompletableFuture<Void> sysReady = CompletableFuture.completedFuture(null);
		biz.handshake(authInfo, settings, requestId, sysReady);

		// THEN
		then(capacityProviderDao).should().findFiltered(cpFilterCaptor.capture());
		ConfigurationFilter cpFilter = cpFilterCaptor.getValue();
		assertThat("CP filter included user criteria from auth info", cpFilter.getUserId(),
				is(equalTo(authInfo.id().getUserId())));
		assertThat("CP filter included conf criteria from auth info", cpFilter.getConfigurationId(),
				is(equalTo(authInfo.id().getEntityId())));

		then(capacityProviderDao).should().saveSettings(eq(authInfo.id()), same(settings));
	}

	@Test
	public void handshake_co() throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final AuthRoleInfo authInfo = new AuthRoleInfo(new UserLongCompositePK(userId, randomLong()),
				OscpRole.CapacityOptimizer);
		final SystemSettings settings = new SystemSettings(123, EnumSet.of(MeasurementStyle.Continuous));

		// load the configuration
		final CapacityOptimizerConfiguration cp = new CapacityOptimizerConfiguration(authInfo.id(),
				now(), randomString(), randomLong(), RegistrationStatus.Registered);
		cp.setOscpVersion("2.0");
		cp.setBaseUrl("http://localhost/" + randomString());
		final FilterResults<CapacityOptimizerConfiguration, UserLongCompositePK> cpResults = new BasicFilterResults<>(
				singleton(cp));
		given(capacityOptimizerDao.findFiltered(any())).willReturn(cpResults);

		// the rest happens in async task (but we have forced to calling thread here)

		// get the conf, not for updating
		final CapacityOptimizerConfiguration cp2 = cp.clone();
		given(capacityOptimizerDao.get(cp2.getId())).willReturn(cp2);

		// get the system auth token
		final String sysToken = randomUUID().toString();
		given(capacityOptimizerDao.getExternalSystemAuthToken(cp2.getId())).willReturn(sysToken);

		final String requestId = randomUUID().toString();

		// call out to the external system handshake endpoint
		HandshakeAcknowledge expectedPost = new HandshakeAcknowledge();
		String expectedPostJson = objectMapper.writeValueAsString(expectedPost);
		mockExternalSystem.expect(once(), requestTo(cp2.getBaseUrl() + HANDSHAKE_ACK_URL_PATH))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(header(CORRELATION_ID_HEADER, requestId))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(expectedPostJson)).andRespond(withNoContent());

		// WHEN
		CompletableFuture<Void> sysReady = CompletableFuture.completedFuture(null);
		biz.handshake(authInfo, settings, requestId, sysReady);

		// THEN
		then(capacityOptimizerDao).should().findFiltered(cpFilterCaptor.capture());
		ConfigurationFilter cpFilter = cpFilterCaptor.getValue();
		assertThat("CP filter included user criteria from auth info", cpFilter.getUserId(),
				is(equalTo(authInfo.id().getUserId())));
		assertThat("CP filter included conf criteria from auth info", cpFilter.getConfigurationId(),
				is(equalTo(authInfo.id().getEntityId())));

		then(capacityOptimizerDao).should().saveSettings(eq(authInfo.id()), same(settings));
	}

	@Test
	public void heartbeat_cp() {
		// GIVEN
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityProvider);
		final Instant expires = Instant.now().plusSeconds(1);

		// WHEN
		biz.heartbeat(authInfo, expires);

		// THEN
		then(capacityProviderDao).should().updateOfflineDate(authInfo.id(), expires);
	}

	@Test
	public void heartbeat_co() {
		// GIVEN
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityOptimizer);
		final Instant expires = Instant.now().plusSeconds(1);

		// WHEN
		biz.heartbeat(authInfo, expires);

		// THEN
		then(capacityOptimizerDao).should().updateOfflineDate(authInfo.id(), expires);
	}

	@Test
	public void updateGroupCapacityForecast() throws Exception {
		// GIVEN
		final String groupIdentifier = randomUUID().toString();
		final Long userId = randomLong();
		final AuthRoleInfo authInfo = new AuthRoleInfo(new UserLongCompositePK(userId, randomLong()),
				OscpRole.CapacityProvider);
		final Instant topOfHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
		TimeBlockAmount amount = new TimeBlockAmount(topOfHour, topOfHour.plus(1, ChronoUnit.HOURS),
				Phase.All, new BigDecimal("3.3"), MeasurementUnit.kW);
		final CapacityForecast forecast = new CapacityForecast(ForecastType.Consumption,
				List.of(amount));

		// find the group
		CapacityGroupConfiguration group = new CapacityGroupConfiguration(authInfo.userId(),
				randomLong(), now(), randomString(), groupIdentifier, randomLong(), randomLong(),
				FifteenMinute, FifteenMinute);
		group.setEnabled(true);
		given(capacityGroupDao.findForCapacityProvider(authInfo.userId(), authInfo.entityId(),
				groupIdentifier)).willReturn(group);

		// get the optimizer
		CapacityOptimizerConfiguration conf = new CapacityOptimizerConfiguration(authInfo.userId(),
				group.getCapacityOptimizerId(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		conf.setOscpVersion("2.0");
		conf.setBaseUrl("http://localhost/" + randomString());
		conf.setRegistrationStatus(RegistrationStatus.Registered);
		conf.setFlexibilityProviderId(randomLong());
		given(capacityOptimizerDao.get(conf.getId())).willReturn(conf);

		// get the system auth token
		final String sysToken = randomUUID().toString();
		given(capacityOptimizerDao.getExternalSystemAuthToken(conf.getId())).willReturn(sysToken);

		final String requestId = randomUUID().toString();

		// call out to the external system UpdateGroupCapacityForecast endpoint
		UpdateGroupCapacityForecast expectedPost = forecast
				.toOscp20UpdateGroupCapacityValue(groupIdentifier);
		String expectedPostJson = objectMapper.writeValueAsString(expectedPost);
		mockExternalSystem
				.expect(once(), requestTo(conf.getBaseUrl() + UPDATE_GROUP_CAPACITY_FORECAST_URL_PATH))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(header(REQUEST_ID_HEADER, requestId))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(expectedPostJson)).andRespond(withNoContent());

		// WHEN
		biz.updateGroupCapacityForecast(authInfo, groupIdentifier, requestId, forecast);

		// post events
		then(userEventAppenderBiz).should(times(1)).addEvent(eq(userId), logEventInfoCaptor.capture());
		// @formatter:off
		and.then(logEventInfoCaptor.getAllValues())
			.as("Event 1")
			.element(0)
			.as("Appropriate event tags used")
			.returns(new String[] {OSCP_TAG, CAPACITY_PROVIDER_TAG, UPDATE_GROUP_CAPACITY_FORECAST_TAG, HTTP_TAG},
					from(LogEventInfo::getTags))
			.extracting(e -> JsonUtils.getStringMap(e.getData()), map(String.class, Object.class))
			.as("Event data includes CO config ID")
			.containsEntry(OscpUserEvents.CONFIG_ID_DATA_KEY, conf.getConfigId())
			.as("Event data includes registration status")
			.containsEntry(OscpUserEvents.REGISTRATION_STATUS_DATA_KEY, String.valueOf((char)conf.getRegistrationStatus().getCode()))
			.as("Event data includes version")
			.containsEntry(OscpUserEvents.VERSION_DATA_KEY, "2.0")
			.as("Event data includes URL")
			.containsEntry(OscpUserEvents.URL_DATA_KEY, conf.getBaseUrl() + UPDATE_GROUP_CAPACITY_FORECAST_URL_PATH)
			.as("Event data includes HTTP method")
			.containsEntry(OscpUserEvents.METHOD_DATA_KEY, HttpMethod.POST.toString())
			.as("Event data includes request ID")
			.containsKey(OscpUserEvents.REQUEST_ID_DATA_KEY)
			.hasEntrySatisfying(OscpUserEvents.CONTENT_DATA_KEY, content -> {
				and.then(content)
					.as("Content is Map")
					.isInstanceOf(Map.class)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void updateGroupCapacityForecast_customUrl() throws Exception {
		// GIVEN
		final String groupIdentifier = randomUUID().toString();
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityProvider);
		final Instant topOfHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
		TimeBlockAmount amount = new TimeBlockAmount(topOfHour, topOfHour.plus(1, ChronoUnit.HOURS),
				Phase.All, new BigDecimal("3.3"), MeasurementUnit.kW);
		final CapacityForecast forecast = new CapacityForecast(ForecastType.Consumption,
				List.of(amount));
		final String customUrlPath = "/" + randomUUID().toString();

		// find the group
		CapacityGroupConfiguration group = new CapacityGroupConfiguration(authInfo.userId(),
				randomLong(), now(), randomString(), groupIdentifier, randomLong(), randomLong(),
				FifteenMinute, FifteenMinute);
		group.setEnabled(true);
		given(capacityGroupDao.findForCapacityProvider(authInfo.userId(), authInfo.entityId(),
				groupIdentifier)).willReturn(group);

		// get the optimizer
		CapacityOptimizerConfiguration conf = new CapacityOptimizerConfiguration(authInfo.userId(),
				group.getCapacityOptimizerId(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		conf.setOscpVersion("2.0");
		conf.setBaseUrl("http://localhost/" + randomString());
		conf.setServiceProps(Map.of(ExternalSystemServiceProperties.URL_PATHS,
				Map.of("UpdateGroupCapacityForecast", customUrlPath)));
		given(capacityOptimizerDao.get(conf.getId())).willReturn(conf);

		// get the system auth token
		final String sysToken = randomUUID().toString();
		given(capacityOptimizerDao.getExternalSystemAuthToken(conf.getId())).willReturn(sysToken);

		final String requestId = randomUUID().toString();

		// call out to the external system UpdateGroupCapacityForecast endpoint
		UpdateGroupCapacityForecast expectedPost = forecast
				.toOscp20UpdateGroupCapacityValue(groupIdentifier);
		String expectedPostJson = objectMapper.writeValueAsString(expectedPost);
		mockExternalSystem.expect(once(), requestTo(conf.getBaseUrl() + customUrlPath))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(header(REQUEST_ID_HEADER, requestId))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(expectedPostJson)).andRespond(withNoContent());

		// WHEN
		biz.updateGroupCapacityForecast(authInfo, groupIdentifier, requestId, forecast);
	}

	@Test
	public void updateGroupCapacityForecast_withSourceId() throws Exception {
		// GIVEN
		final String groupIdentifier = randomUUID().toString();
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityProvider);
		final Instant topOfHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
		TimeBlockAmount amount = new TimeBlockAmount(topOfHour, topOfHour.plus(1, ChronoUnit.HOURS),
				Phase.All, new BigDecimal("3.3"), MeasurementUnit.kW);
		final CapacityForecast forecast = new CapacityForecast(ForecastType.Consumption,
				List.of(amount));

		// find the group
		CapacityGroupConfiguration group = new CapacityGroupConfiguration(authInfo.userId(),
				randomLong(), now(), randomString(), groupIdentifier, randomLong(), randomLong(),
				FifteenMinute, FifteenMinute);
		group.setEnabled(true);
		given(capacityGroupDao.findForCapacityProvider(authInfo.userId(), authInfo.entityId(),
				groupIdentifier)).willReturn(group);

		// get the optimizer
		CapacityOptimizerConfiguration conf = new CapacityOptimizerConfiguration(authInfo.userId(),
				group.getCapacityOptimizerId(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		conf.setOscpVersion("2.0");
		conf.setBaseUrl("http://localhost/" + randomString());
		given(capacityOptimizerDao.get(conf.getId())).willReturn(conf);

		// get the provider
		var provider = new CapacityProviderConfiguration(authInfo.userId(),
				group.getCapacityProviderId(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		provider.setOscpVersion("2.0");
		provider.setBaseUrl(null);
		given(capacityProviderDao.get(provider.getId())).willReturn(provider);

		// get the group publish settings
		var settings = new CapacityGroupSettings(authInfo.userId(), group.getEntityId(), now());
		settings.setPublishToSolarIn(true);
		settings.setPublishToSolarFlux(true);
		settings.setSourceIdTemplate(UserSettings.DEFAULT_SOURCE_ID_TEMPLATE);
		settings.setNodeId(randomLong());
		given(capacitySettingsDao.resolveDatumPublishSettings(authInfo.userId(), groupIdentifier))
				.willReturn(settings);

		// verify node ID owned by user
		var owner = BasicSolarNodeOwnership.ownershipFor(settings.getNodeId(), authInfo.userId());
		given(nodeOwnershipDao.ownershipForNodeId(settings.getNodeId())).willReturn(owner);

		// get the system auth token
		final String sysToken = randomUUID().toString();
		given(capacityOptimizerDao.getExternalSystemAuthToken(conf.getId())).willReturn(sysToken);

		final String requestId = randomUUID().toString();

		// call out to the external system UpdateGroupCapacityForecast endpoint
		UpdateGroupCapacityForecast expectedPost = forecast
				.toOscp20UpdateGroupCapacityValue(groupIdentifier);
		String expectedPostJson = objectMapper.writeValueAsString(expectedPost);
		mockExternalSystem
				.expect(once(), requestTo(conf.getBaseUrl() + UPDATE_GROUP_CAPACITY_FORECAST_URL_PATH))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(header(REQUEST_ID_HEADER, requestId))
				.andExpect(header(ExternalSystemServiceProperties.SOURCE_ID_HEADER,
						"/oscp/cp/UpdateGroupCapacityForecast/%d/%d/%s/c".formatted(
								group.getCapacityProviderId(), group.getCapacityOptimizerId(),
								group.getIdentifier())))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(expectedPostJson)).andRespond(withNoContent());

		// WHEN
		biz.updateGroupCapacityForecast(authInfo, groupIdentifier, requestId, forecast);
	}

	@Test
	public void updateGroupCapacityForecast_noOptimizerUriWithDatumPublish() throws Exception {
		// GIVEN
		final String groupIdentifier = randomUUID().toString();
		final var authInfo = new AuthRoleInfo(new UserLongCompositePK(randomLong(), randomLong()),
				OscpRole.CapacityProvider);
		final var topOfHour = now().truncatedTo(ChronoUnit.HOURS);
		final var amount1 = new TimeBlockAmount(topOfHour, topOfHour.plus(1, ChronoUnit.HOURS),
				Phase.All, new BigDecimal("1.1"), MeasurementUnit.kW);
		final var amount2 = new TimeBlockAmount(amount1.end(), amount1.end().plus(1, ChronoUnit.HOURS),
				Phase.All, new BigDecimal("2.2"), MeasurementUnit.kW);
		final CapacityForecast forecast = new CapacityForecast(ForecastType.Consumption,
				Arrays.asList(amount1, amount2));

		// find the group
		var group = new CapacityGroupConfiguration(authInfo.userId(), randomLong(), now(),
				randomString(), groupIdentifier, randomLong(), randomLong(), FifteenMinute,
				FifteenMinute);
		group.setEnabled(true);
		given(capacityGroupDao.findForCapacityProvider(authInfo.userId(), authInfo.entityId(),
				groupIdentifier)).willReturn(group);

		// get the optimizer
		var optimizer = new CapacityOptimizerConfiguration(authInfo.userId(),
				group.getCapacityOptimizerId(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		optimizer.setOscpVersion("2.0");
		optimizer.setBaseUrl(null);
		given(capacityOptimizerDao.get(optimizer.getId())).willReturn(optimizer);

		// get the provider
		var provider = new CapacityProviderConfiguration(authInfo.userId(),
				group.getCapacityProviderId(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		provider.setOscpVersion("2.0");
		provider.setBaseUrl(null);
		given(capacityProviderDao.get(provider.getId())).willReturn(provider);

		// get the group publish settings
		var settings = new CapacityGroupSettings(authInfo.userId(), group.getEntityId(), now());
		settings.setPublishToSolarIn(true);
		settings.setPublishToSolarFlux(true);
		settings.setSourceIdTemplate(UserSettings.DEFAULT_SOURCE_ID_TEMPLATE);
		settings.setNodeId(randomLong());
		given(capacitySettingsDao.resolveDatumPublishSettings(authInfo.userId(), groupIdentifier))
				.willReturn(settings);

		// verify node ID owned by user
		var owner = BasicSolarNodeOwnership.ownershipFor(settings.getNodeId(), authInfo.userId());
		given(nodeOwnershipDao.ownershipForNodeId(settings.getNodeId())).willReturn(owner);

		final String requestId = randomUUID().toString();

		// WHEN
		biz.updateGroupCapacityForecast(authInfo, groupIdentifier, requestId, forecast);

		// THEN
		then(datumDao).should(times(2)).store(datumCaptor.capture());
		String expectedSourceId = "/oscp/cp/UpdateGroupCapacityForecast/%d/%d/%s/%c".formatted(
				provider.getEntityId(), optimizer.getEntityId(), group.getIdentifier(),
				(char) forecast.type().getCode());
		for ( int i = 0; i < 2; i++ ) {
			GeneralNodeDatum d = datumCaptor.getAllValues().get(i);
			assertThat("Datum %d node ID from settings".formatted(i), d.getNodeId(),
					is(equalTo(settings.getNodeId())));
			assertThat("Datum %d source ID from template".formatted(i), d.getSourceId(),
					is(equalTo(expectedSourceId)));
			assertThat("Datum %d date from time block start".formatted(i), d.getCreated(),
					is(equalTo(topOfHour.plus(i, ChronoUnit.HOURS))));
			assertThat("Datum %d duration property is time block seconds".formatted(i),
					d.getSamples().getInstantaneousSampleLong("duration"),
					is(equalTo(TimeUnit.HOURS.toSeconds(1))));
			assertThat("Datum %d amount property from time block".formatted(i),
					d.getSamples().getInstantaneousSampleBigDecimal("amount"),
					is(equalTo(new BigDecimal("%d.%1$d".formatted(i + 1)))));
			assertThat("Datum %d unit property from time block".formatted(i),
					d.getSamples().getStatusSampleString("unit"),
					is(equalTo(MeasurementUnit.kW.toString())));
			assertThat("Datum forecastIdentifier from request ID",
					d.getSamples().getStatusSampleString("forecastIdentifier"), is(equalTo(requestId)));
			// FIXME: define constants for property names
		}

		then(fluxPublisher).should(times(1)).accept(datumPublishEventCaptor.capture());
		DatumPublishEvent pubEvent = datumPublishEventCaptor.getValue();
		assertThat("Pub event role is provider", pubEvent.role(),
				is(equalTo(OscpRole.CapacityProvider)));
		assertThat("Pub event action", pubEvent.action(),
				is(equalTo(UpdateGroupCapacityForecast.class.getSimpleName())));
		assertThat("Pub event source is provider", pubEvent.src(), is(sameInstance(provider)));
		assertThat("Pub event dest is optimizer", pubEvent.dest(), is(sameInstance(optimizer)));
		assertThat("Pub event group", pubEvent.group(), is(sameInstance(group)));
		assertThat("Pub event settings", pubEvent.settings(), is(sameInstance(settings)));
		assertThat("Pub event params has ForecastType alias", pubEvent.params(), is(arrayContaining(
				new KeyValuePair(DatumPublishEvent.FORECAST_TYPE_PARAM, forecast.type().getAlias()))));
	}

	@Test
	public void adjustGroupCapacityForecast() throws Exception {
		// GIVEN
		final String groupIdentifier = randomUUID().toString();
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityOptimizer);
		final Instant topOfHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
		TimeBlockAmount amount = new TimeBlockAmount(topOfHour, topOfHour.plus(1, ChronoUnit.HOURS),
				Phase.All, new BigDecimal("3.3"), MeasurementUnit.kW);
		final CapacityForecast forecast = new CapacityForecast(ForecastType.Consumption,
				List.of(amount));

		// find the group
		CapacityGroupConfiguration group = new CapacityGroupConfiguration(authInfo.userId(),
				randomLong(), now(), randomString(), groupIdentifier, randomLong(), randomLong(),
				FifteenMinute, FifteenMinute);
		group.setEnabled(true);
		given(capacityGroupDao.findForCapacityOptimizer(authInfo.userId(), authInfo.entityId(),
				groupIdentifier)).willReturn(group);

		// get the optimizer
		CapacityProviderConfiguration conf = new CapacityProviderConfiguration(authInfo.userId(),
				group.getCapacityProviderId(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		conf.setOscpVersion("2.0");
		conf.setBaseUrl("http://localhost/" + randomString());
		given(capacityProviderDao.get(conf.getId())).willReturn(conf);

		// get the system auth token
		final String sysToken = randomUUID().toString();
		given(capacityProviderDao.getExternalSystemAuthToken(conf.getId())).willReturn(sysToken);

		final String requestId = randomUUID().toString();

		// call out to the external system AdjustGroupCapacityForecast endpoint
		AdjustGroupCapacityForecast expectedPost = forecast
				.toOscp20AdjustGroupCapacityValue(groupIdentifier);
		String expectedPostJson = objectMapper.writeValueAsString(expectedPost);
		mockExternalSystem
				.expect(once(), requestTo(conf.getBaseUrl() + ADJUST_GROUP_CAPACITY_FORECAST_URL_PATH))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(header(REQUEST_ID_HEADER, requestId))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(expectedPostJson)).andRespond(withNoContent());

		// WHEN
		biz.adjustGroupCapacityForecast(authInfo, groupIdentifier, requestId, forecast);
	}

	/** The messages for a group that other systems can send. */
	private enum GroupMessage {
		UpdateForecast,
		AdjustForecast,
	}

	/** A group that is not enabled is the same as one that does not exist. */
	@ParameterizedTest
	@EnumSource(GroupMessage.class)
	public void groupNotEnabled(GroupMessage message) {
		// GIVEN
		final OscpRole role = (message == GroupMessage.UpdateForecast ? OscpRole.CapacityProvider
				: OscpRole.CapacityOptimizer);
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), role);
		final var group = new CapacityGroupConfiguration(authInfo.userId(), randomLong(), now(),
				randomString(), randomString(), randomLong(), randomLong(), FifteenMinute,
				FifteenMinute);
		group.setEnabled(false);
		if ( role == OscpRole.CapacityProvider ) {
			given(capacityGroupDao.findForCapacityProvider(authInfo.userId(), authInfo.entityId(),
					group.getIdentifier())).willReturn(group);
		} else {
			given(capacityGroupDao.findForCapacityOptimizer(authInfo.userId(), authInfo.entityId(),
					group.getIdentifier())).willReturn(group);
		}
		final CapacityForecast forecast = new CapacityForecast(ForecastType.Consumption,
				List.of(new TimeBlockAmount(NOW, NOW.plusSeconds(3600), Phase.All, BigDecimal.ONE,
						MeasurementUnit.kW)));

		// WHEN, THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Message for a group that is not enabled refused")
			.isThrownBy(() -> {
				switch (message) {
					case UpdateForecast -> biz.updateGroupCapacityForecast(authInfo,
							group.getIdentifier(), randomString(), forecast);
					case AdjustForecast -> biz.adjustGroupCapacityForecast(authInfo,
							group.getIdentifier(), randomString(), forecast);
				}
			})
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			;
		// @formatter:on
		then(capacityProviderDao).shouldHaveNoInteractions();
		then(capacityOptimizerDao).shouldHaveNoInteractions();
		then(datumDao).shouldHaveNoInteractions();
		then(fluxPublisher).shouldHaveNoInteractions();
	}

	private static CapacityGroupConfiguration group(AuthRoleInfo optimizer, Long providerId,
			boolean enabled) {
		final var result = new CapacityGroupConfiguration(optimizer.userId(), randomLong(), now(),
				randomString(), randomString(), providerId, optimizer.entityId(), FifteenMinute,
				FifteenMinute);
		result.setEnabled(enabled);
		return result;
	}

	/**
	 * The message does not have the group, so it is forwarded to the provider
	 * of all enabled groups of the optimizer.
	 */
	@Test
	public void groupCapacityComplianceError() throws Exception {
		// GIVEN
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityOptimizer);
		final var conf = new CapacityProviderConfiguration(authInfo.userId(), randomLong(), now(),
				randomString(), randomLong(), RegistrationStatus.Registered);
		conf.setOscpVersion("2.0");
		conf.setBaseUrl("http://localhost/" + randomString());
		given(capacityGroupDao.findAllForCapacityOptimizer(authInfo.userId(), authInfo.entityId()))
				.willReturn(List.of(group(authInfo, conf.getEntityId(), true),
						group(authInfo, conf.getEntityId(), true),
						group(authInfo, randomLong(), false)));
		given(capacityProviderDao.get(conf.getId())).willReturn(conf);
		final String sysToken = randomString();
		given(capacityProviderDao.getExternalSystemAuthToken(conf.getId())).willReturn(sysToken);

		final var block = new TimeBlockAmount(NOW, NOW.plusSeconds(3600), Phase.All, BigDecimal.ONE,
				MeasurementUnit.kW);
		final var expectedPost = new GroupCapacityComplianceError("Whoops!");
		expectedPost.setForecastedBlocks(List.of(block.toOscp20ForecastValue()));
		final String forecastId = randomString();
		mockExternalSystem
				.expect(once(), requestTo(conf.getBaseUrl() + GROUP_CAPACITY_COMPLIANCE_ERROR_URL_PATH))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(AUTHORIZATION, tokenAuthorizationHeader(sysToken)))
				.andExpect(header(CORRELATION_ID_HEADER, forecastId))
				.andExpect(content().json(objectMapper.writeValueAsString(expectedPost)))
				.andRespond(withNoContent());

		// WHEN
		biz.groupCapacityComplianceError(authInfo, forecastId, "Whoops!", List.of(block));

		// THEN
		// the request is verified after the test
	}

	@Test
	public void groupCapacityComplianceError_severalProviders() {
		// GIVEN
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityOptimizer);
		given(capacityGroupDao.findAllForCapacityOptimizer(authInfo.userId(), authInfo.entityId()))
				.willReturn(List.of(group(authInfo, randomLong(), true),
						group(authInfo, randomLong(), true)));

		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.as("Not sent to a provider that the message might not be for")
			.isThrownBy(() -> biz.groupCapacityComplianceError(authInfo, randomString(), "Whoops!", null))
			;
		// @formatter:on
		then(capacityProviderDao).shouldHaveNoInteractions();
	}

	@Test
	public void groupCapacityComplianceError_noGroup() {
		// GIVEN
		final AuthRoleInfo authInfo = new AuthRoleInfo(
				new UserLongCompositePK(randomLong(), randomLong()), OscpRole.CapacityOptimizer);
		given(capacityGroupDao.findAllForCapacityOptimizer(authInfo.userId(), authInfo.entityId()))
				.willReturn(List.of(group(authInfo, randomLong(), false)));

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Refused without any enabled group")
			.isThrownBy(() -> biz.groupCapacityComplianceError(authInfo, randomString(), "Whoops!", null))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			;
		// @formatter:on
		then(capacityProviderDao).shouldHaveNoInteractions();
	}

}
