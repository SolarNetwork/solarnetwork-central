/* ==================================================================
 * UserCloudIntegrationsBizSourcePolicyTests.java - 26/12/2026 1:15:00 pm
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

package net.solarnetwork.central.user.c2c.aop.test;

import static java.util.stream.Collectors.toSet;
import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import java.time.Clock;
import java.time.Instant;
import java.time.Period;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.dao.UserSettingsEntityDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudControlConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamPollTaskDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamRakeTaskDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamSettingsEntityDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettingsEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSources;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamValueType;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.common.dao.ClientAccessTokenDao;
import net.solarnetwork.central.common.dao.jdbc.JdbcSolarNodeOwnershipDao;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao.MergeMode;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.test.tenant.TestToken;
import net.solarnetwork.central.user.c2c.aop.UserCloudIntegrationsSecurityAspect;
import net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.biz.impl.DaoUserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamMappingConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPollTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPropertyConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityBaseInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamSettingsEntityInput;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.datum.BasicDatumAuxiliaryRecord;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumAuxiliaryRecord;
import net.solarnetwork.domain.datum.DatumId;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.DatumSamplesType;
import net.solarnetwork.domain.datum.GeneralDatum;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the enforcement of the source IDs of a security policy by the
 * {@link UserCloudIntegrationsSecurityAspect}.
 *
 * <p>
 * A datum stream can produce any number of sources, so each datum stream here
 * gets its sources in a different way. Each has its own mapping, settings, poll
 * task, and rake task.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(SecurityContextExtension.class)
public class UserCloudIntegrationsBizSourcePolicyTests extends AbstractJUnit5JdbcDaoTestSupport {

	private static final String INTEGRATION_SERVICE_ID = "test.i";

	/** A service that uses only the datum stream source ID. */
	private static final String SINGLE = "test.ds.single";

	/** A service that maps or generates source IDs for devices. */
	private static final String DEVICES = "test.ds.devices";

	private static final Instant TASK_DATE = Instant.parse("2099-01-02T03:04:05Z");

	private TestTenants tenants;
	private TestTenant a;
	private TestTenant b;

	/** Allows any source under {@code /a}. */
	private TestActor patternToken;

	/** Allows only the exact sources {@code /a/1} and {@code /a/dev}. */
	private TestActor exactToken;

	/** Allows only a source that one device of a datum stream generates. */
	private TestActor deviceToken;

	/** Allows any source under {@code /a}, of just one node. */
	private TestActor nodeAndPatternToken;

	private JdbcCloudIntegrationConfigurationDao integrationDao;
	private JdbcCloudDatumStreamMappingConfigurationDao mappingDao;
	private JdbcCloudDatumStreamPropertyConfigurationDao propertyDao;
	private JdbcCloudDatumStreamConfigurationDao datumStreamDao;
	private JdbcCloudDatumStreamSettingsEntityDao settingsDao;
	private JdbcCloudDatumStreamPollTaskDao pollTaskDao;
	private JdbcCloudDatumStreamRakeTaskDao rakeTaskDao;
	private CloudDatumStreamService singleService;
	private CloudDatumStreamService devicesService;
	private UserCloudIntegrationsBiz biz;

	private Long integrationId;
	private final Map<UserLongCompositePK, UserLongCompositePK> rakeTasks = new LinkedHashMap<>();

	/** {@code /a/1}. */
	private UserLongCompositePK single;

	/** {@code /b/1}. */
	private UserLongCompositePK singleOther;

	/** {@code /a/2} and virtual {@code /b/v}. */
	private UserLongCompositePK virtualOther;

	/** Mapped {@code /a/3}. */
	private UserLongCompositePK mapped;

	/** Mapped {@code /a/4} and {@code /b/4}. */
	private UserLongCompositePK mappedOther;

	/** Generated {@code /a/dev/X/Y}. */
	private UserLongCompositePK devices;

	/** Generated {@code /b/dev/X/Y}. */
	private UserLongCompositePK devicesOther;

	/** A service that is not available. */
	private UserLongCompositePK unknownService;

	private UserLongCompositePK bStream;

	@BeforeEach
	public void setup() {
		tenants = new TestTenants();
		a = tenants.a();
		b = tenants.b();
		patternToken = token("pattern", Set.of("/a/**"));
		exactToken = token("exact", Set.of("/a/1", "/a/dev"));
		deviceToken = token("device", Set.of("/a/dev/INV/1"));
		nodeAndPatternToken = TestActor.token("node and pattern",
				a.newToken(SecurityTokenType.User, BasicSecurityPolicy.builder()
						.withNodeIds(Set.of(a.privateNodeId())).withSourceIds(Set.of("/a/**")).build()));
		tenants.insert(jdbcTemplate);

		integrationDao = new JdbcCloudIntegrationConfigurationDao(jdbcTemplate);
		mappingDao = new JdbcCloudDatumStreamMappingConfigurationDao(jdbcTemplate);
		propertyDao = new JdbcCloudDatumStreamPropertyConfigurationDao(jdbcTemplate);
		datumStreamDao = new JdbcCloudDatumStreamConfigurationDao(jdbcTemplate);
		settingsDao = new JdbcCloudDatumStreamSettingsEntityDao(jdbcTemplate);
		pollTaskDao = new JdbcCloudDatumStreamPollTaskDao(jdbcTemplate);
		rakeTaskDao = new JdbcCloudDatumStreamRakeTaskDao(jdbcTemplate);

		integrationId = integration(a);
		single = datumStream(SINGLE, "/a/1", null);
		singleOther = datumStream(SINGLE, "/b/1", null);
		virtualOther = datumStream(SINGLE, "/a/2", Map.of("virtualSourceIds", List.of("/b/v")));
		mapped = datumStream(DEVICES, "/ignored", Map.of("sourceIdMap", Map.of("/1/1", "/a/3")));
		mappedOther = datumStream(DEVICES, "/a/4",
				Map.of("sourceIdMap", Map.of("/1/1", "/a/4", "/1/2", "/b/4")));
		devices = datumStream(DEVICES, "/a/dev", null);
		devicesOther = datumStream(DEVICES, "/b/dev", null);
		unknownService = datumStream("test.ds.unknown", "/a/5", null);
		bStream = datumStream(b, integration(b), b.privateNodeId(), SINGLE, "/a/1", null);

		singleService = mock(CloudDatumStreamService.class);
		given(singleService.getId()).willReturn(SINGLE);
		given(singleService.getSettingUid()).willReturn(SINGLE);
		given(singleService.datumStreamSources(any())).willCallRealMethod();
		devicesService = mock(CloudDatumStreamService.class);
		given(devicesService.getId()).willReturn(DEVICES);
		given(devicesService.getSettingUid()).willReturn(DEVICES);
		given(devicesService.datumStreamSources(any())).willAnswer(i -> deviceSources(i.getArgument(0)));
		final CloudIntegrationService integrationService = mock(CloudIntegrationService.class);
		given(integrationService.getId()).willReturn(INTEGRATION_SERVICE_ID);
		given(integrationService.getSettingUid()).willReturn(INTEGRATION_SERVICE_ID);
		given(integrationService.datumStreamServices())
				.willReturn(List.of(singleService, devicesService));
		given(integrationService.controlServices()).willReturn(List.of());

		biz = securedProxy(
				(UserCloudIntegrationsBiz) new DaoUserCloudIntegrationsBiz(Clock.systemUTC(),
						mock(UserSettingsEntityDao.class), integrationDao, datumStreamDao, settingsDao,
						mappingDao, propertyDao, new JdbcCloudControlConfigurationDao(jdbcTemplate),
						pollTaskDao, rakeTaskDao, mock(ClientAccessTokenDao.class),
						mock(TextEncryptor.class), List.of(integrationService)),
				new UserCloudIntegrationsSecurityAspect(new JdbcSolarNodeOwnershipDao(jdbcTemplate),
						datumStreamDao, mappingDao, rakeTaskDao, List.of(integrationService))).proxy();
	}

	/** Resolve sources like the services that provide datum for devices do. */
	private static CloudDatumStreamSources deviceSources(CloudDatumStreamConfiguration conf) {
		final Set<String> sourceIds = CloudDatumStreamService.virtualSourceIds(conf);
		final Map<String, String> mapping = conf.servicePropertyStringMap("sourceIdMap");
		if ( mapping != null ) {
			sourceIds.addAll(mapping.values());
			return new CloudDatumStreamSources(sourceIds, Set.of());
		}
		final boolean upperCase = Boolean.TRUE
				.equals(conf.serviceProperty("upperCaseSourceId", Boolean.class));
		return new CloudDatumStreamSources(sourceIds,
				Set.of(upperCase ? conf.getSourceId().toUpperCase(Locale.ENGLISH) : conf.getSourceId()));
	}

	private TestActor token(String name, Set<String> sourceIds) {
		return TestActor.token(name, a.newToken(SecurityTokenType.User,
				BasicSecurityPolicy.builder().withSourceIds(sourceIds).build()));
	}

	private Long integration(TestTenant tenant) {
		final var conf = new CloudIntegrationConfiguration(unassignedEntityIdKey(tenant.userId()),
				Instant.now(), "Test", INTEGRATION_SERVICE_ID);
		conf.setModified(conf.getCreated());
		return integrationDao.save(conf).getEntityId();
	}

	private UserLongCompositePK mapping(TestTenant tenant, Long integrationId) {
		final var conf = new CloudDatumStreamMappingConfiguration(unassignedEntityIdKey(tenant.userId()),
				Instant.now(), "Test", integrationId);
		conf.setModified(conf.getCreated());
		final UserLongCompositePK id = mappingDao.save(conf);
		propertyDao.save(propertyInput("watts").toEntity(property(id)));
		return id;
	}

	private UserLongCompositePK datumStream(String serviceId, String sourceId,
			Map<String, Object> props) {
		return datumStream(a, integrationId, a.privateNodeId(), serviceId, sourceId, props);
	}

	private UserLongCompositePK datumStream(TestTenant tenant, Long integrationId, Long nodeId,
			String serviceId, String sourceId, Map<String, Object> props) {
		final var conf = new CloudDatumStreamConfiguration(unassignedEntityIdKey(tenant.userId()),
				Instant.now(), "Test", serviceId, ObjectDatumKind.Node);
		conf.setModified(conf.getCreated());
		conf.setDatumStreamMappingId(mapping(tenant, integrationId).getEntityId());
		conf.setObjectId(nodeId);
		conf.setSourceId(sourceId);
		conf.setServiceProps(props);
		conf.setEnabled(true);
		final UserLongCompositePK id = datumStreamDao.save(conf);

		final var settings = new CloudDatumStreamSettingsEntity(id, Instant.now());
		settings.setModified(settings.getCreated());
		settings.setPublishToSolarIn(false);
		settingsDao.save(settings);
		pollTaskDao.save(new CloudDatumStreamPollTaskEntity(id, BasicClaimableJobState.Queued, TASK_DATE,
				TASK_DATE));
		rakeTasks.put(id,
				rakeTaskDao.save(new CloudDatumStreamRakeTaskEntity(
						unassignedEntityIdKey(id.getUserId()), TASK_DATE, id.getEntityId(),
						BasicClaimableJobState.Queued, TASK_DATE, Period.ofDays(1))));
		return id;
	}

	private UserLongCompositePK mappingOf(UserLongCompositePK datumStreamId) {
		return new UserLongCompositePK(datumStreamId.getUserId(),
				datumStreamDao.get(datumStreamId).getDatumStreamMappingId());
	}

	private static UserLongIntegerCompositePK property(UserLongCompositePK mappingId) {
		return new UserLongIntegerCompositePK(mappingId.getUserId(), mappingId.getEntityId(), 0);
	}

	private static CloudDatumStreamPropertyConfigurationInput propertyInput(String name) {
		final var input = new CloudDatumStreamPropertyConfigurationInput();
		input.setEnabled(true);
		input.setPropertyType(DatumSamplesType.Instantaneous);
		input.setPropertyName(name);
		input.setValueType(CloudDatumStreamValueType.Reference);
		input.setValueReference("/a/b/c");
		return input;
	}

	private CloudDatumStreamConfigurationInput datumStreamInput(String serviceId, String sourceId,
			Map<String, Object> props) {
		final var input = new CloudDatumStreamConfigurationInput();
		input.setName("Changed");
		input.setServiceIdentifier(serviceId);
		input.setDatumStreamMappingId(mappingOf(single).getEntityId());
		input.setKind(ObjectDatumKind.Node);
		input.setObjectId(a.privateNodeId());
		input.setSourceId(sourceId);
		input.setServiceProperties(props);
		return input;
	}

	private static <T extends CloudDatumStreamRakeTaskEntityBaseInput> T rakeTaskInput(T input) {
		input.setState(BasicClaimableJobState.Queued);
		input.setExecuteAt(TASK_DATE);
		input.setOffset(Period.ofDays(7));
		return input;
	}

	private static CloudDatumStreamRakeTaskEntityInput rakeTaskInput(UserLongCompositePK datumStreamId) {
		final var input = rakeTaskInput(new CloudDatumStreamRakeTaskEntityInput());
		input.setDatumStreamId(datumStreamId.getEntityId());
		return input;
	}

	private List<UserLongCompositePK> aStreams() {
		return List.of(single, singleOther, virtualOther, mapped, mappedOther, devices, devicesOther,
				unknownService);
	}

	private List<UserLongCompositePK> deniedStreams() {
		return List.of(singleOther, virtualOther, mappedOther, devicesOther, unknownService);
	}

	private static BasicFilter streams(UserLongCompositePK... ids) {
		final BasicFilter filter = new BasicFilter();
		filter.setDatumStreamIds(
				Arrays.stream(ids).map(UserLongCompositePK::getEntityId).toArray(Long[]::new));
		return filter;
	}

	private static <K extends Comparable<K>> Set<K> ids(Iterable<? extends Entity<K>> results) {
		return StreamSupport.stream(results.spliterator(), false).map(Entity::getId).collect(toSet());
	}

	/**
	 * Save the active token with datum streams, as if it had saved them last.
	 */
	private void saveActiveToken(Iterable<UserLongCompositePK> datumStreamIds) {
		for ( UserLongCompositePK id : datumStreamIds ) {
			final CloudDatumStreamConfiguration conf = datumStreamDao.get(id);
			conf.setTokenId(SecurityUtils.currentTokenId());
			datumStreamDao.save(conf);
		}
	}

	private void thenDenied(String description, ThrowingCallable call) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(call)
			.returns(AuthorizationException.Reason.ACCESS_DENIED, AuthorizationException::getReason)
			;
		// @formatter:on
	}

	/** Verify every way to list something related to datum streams. */
	private void thenListed(BasicFilter filter, UserLongCompositePK... expected) {
		// @formatter:off
		then(ids(biz.listConfigurationsForUser(a.userId(), filter, CloudDatumStreamConfiguration.class)))
			.as("Datum streams listed for filter %s", filter)
			.containsExactlyInAnyOrder(expected)
			;
		then(ids(biz.listConfigurationsForUser(a.userId(), filter, CloudDatumStreamSettingsEntity.class)))
			.as("Datum stream settings listed for filter %s", filter)
			.containsExactlyInAnyOrder(expected)
			;
		then(ids(biz.listDatumStreamPollTasksForUser(a.userId(), filter)))
			.as("Poll tasks listed for filter %s", filter)
			.containsExactlyInAnyOrder(expected)
			;
		then(ids(biz.listDatumStreamRakeTasksForUser(a.userId(), filter)))
			.as("Rake tasks listed for filter %s", filter)
			.containsExactlyInAnyOrder(Arrays.stream(expected).map(rakeTasks::get)
					.toArray(UserLongCompositePK[]::new))
			;
		// @formatter:on
	}

	@Test
	public void list_unrestricted() {
		for ( TestActor actor : List.of(a.userActor(), a.tokenActor()) ) {
			actor.become();
			thenListed(new BasicFilter(), aStreams().toArray(UserLongCompositePK[]::new));
		}
	}

	@Test
	public void list_pattern() {
		// GIVEN
		patternToken.become();

		// THEN
		thenListed(null, single, mapped, devices);
		thenListed(new BasicFilter(), single, mapped, devices);
		thenListed(streams(single, singleOther, mappedOther), single);
		thenListed(streams(singleOther, virtualOther, mappedOther, devicesOther, unknownService));
	}

	@Test
	public void saveDatumStream_letterCaseIgnored() {
		// GIVEN
		patternToken.become();
		saveActiveToken(aStreams());

		// WHEN
		biz.saveConfiguration(single, datumStreamInput(SINGLE, "/A/1", null));

		// THEN
		// @formatter:off
		then(datumStreamDao.get(single).getSourceId())
			.as("Source that differs only by letter case saved")
			.isEqualTo("/A/1")
			;
		// @formatter:on
	}

	@Test
	public void list_letterCaseIgnored() {
		token("upper case pattern", Set.of("/A/**")).become();
		thenListed(new BasicFilter(), single, mapped, devices);

		token("upper case exact", Set.of("/A/1")).become();
		thenListed(new BasicFilter(), single);
	}

	@Test
	public void list_exact() {
		// GIVEN
		exactToken.become();

		// THEN
		// the devices datum stream generates sources under /a/dev, not /a/dev itself
		thenListed(new BasicFilter(), single);
	}

	@Test
	public void list_nothingAllowed() {
		// GIVEN
		deviceToken.become();

		// THEN
		thenListed(new BasicFilter());
	}

	@Test
	public void list_nodeAndPattern() {
		// GIVEN
		datumStream(a, integrationId, a.otherPrivateNodeId(), SINGLE, "/a/1", null);
		nodeAndPatternToken.become();

		// THEN
		thenListed(new BasicFilter(), single, mapped, devices);
	}

	@Test
	public void list_sourceIdCriteria() {
		// GIVEN
		patternToken.become();
		final BasicFilter filter = new BasicFilter();
		filter.setSourceIds(new String[] { "/a/1", "/a/4", "/b/1" });

		// THEN
		// @formatter:off
		then(ids(biz.listConfigurationsForUser(a.userId(), filter, CloudDatumStreamConfiguration.class)))
			.as("Only an allowed datum stream that matches the criteria returned")
			.containsExactly(single)
			;
		// @formatter:on
	}

	@Test
	public void list_paged() {
		// GIVEN
		patternToken.become();
		final BasicFilter filter = new BasicFilter();
		filter.setMax(2);
		filter.setOffset(1L);

		// WHEN
		final var results = biz.listConfigurationsForUser(a.userId(), filter,
				CloudDatumStreamConfiguration.class);

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Page counts only allowed datum streams")
			.containsExactlyInAnyOrder(mapped, devices)
			;
		// @formatter:on
	}

	@Test
	public void list_otherUser_denied() {
		// GIVEN
		patternToken.become();

		// THEN
		thenDenied("Listing another user's datum streams denied",
				() -> biz.listConfigurationsForUser(b.userId(), new BasicFilter(),
						CloudDatumStreamConfiguration.class));
		thenDenied("Listing another user's poll tasks denied",
				() -> biz.listDatumStreamPollTasksForUser(b.userId(), new BasicFilter()));
	}

	@Test
	public void view_pattern() {
		// GIVEN
		patternToken.become();

		// THEN
		for ( UserLongCompositePK id : List.of(single, mapped, devices) ) {
			// @formatter:off
			then(biz.configurationForId(id, CloudDatumStreamConfiguration.class))
				.as("Datum stream %s returned", id)
				.returns(id, CloudDatumStreamConfiguration::getId)
				;
			then(biz.configurationForId(id, CloudDatumStreamSettingsEntity.class))
				.as("Settings of datum stream %s returned", id)
				.returns(id, CloudDatumStreamSettingsEntity::getId)
				;
			// @formatter:on
		}
		for ( UserLongCompositePK id : deniedStreams() ) {
			thenDenied("Viewing datum stream %s denied".formatted(id),
					() -> biz.configurationForId(id, CloudDatumStreamConfiguration.class));
			thenDenied("Viewing settings of datum stream %s denied".formatted(id),
					() -> biz.configurationForId(id, CloudDatumStreamSettingsEntity.class));
		}
	}

	@Test
	public void view_exact() {
		// GIVEN
		exactToken.become();

		// THEN
		// @formatter:off
		then(biz.configurationForId(single, CloudDatumStreamConfiguration.class))
			.as("Datum stream returned")
			.returns(single, CloudDatumStreamConfiguration::getId)
			;
		// @formatter:on
		thenDenied("Viewing a datum stream that generates other sources denied",
				() -> biz.configurationForId(devices, CloudDatumStreamConfiguration.class));
	}

	private void thenStreamUnchanged(UserLongCompositePK id) {
		// @formatter:off
		then(datumStreamDao.get(id))
			.as("Datum stream %s still exists", id)
			.isNotNull()
			.as("Datum stream %s unchanged", id)
			.returns("Test", CloudDatumStreamConfiguration::getName)
			.returns(true, CloudDatumStreamConfiguration::isEnabled)
			;
		then(settingsDao.get(id))
			.as("Settings of datum stream %s unchanged", id)
			.isNotNull()
			.returns(false, CloudDatumStreamSettingsEntity::isPublishToSolarIn)
			;
		then(pollTaskDao.get(id))
			.as("Poll task of datum stream %s unchanged", id)
			.isNotNull()
			.returns(BasicClaimableJobState.Queued, CloudDatumStreamPollTaskEntity::getState)
			;
		then(rakeTaskDao.get(rakeTasks.get(id)))
			.as("Rake task of datum stream %s unchanged", id)
			.isNotNull()
			.returns(BasicClaimableJobState.Queued, CloudDatumStreamRakeTaskEntity::getState)
			.returns(id.getEntityId(), CloudDatumStreamRakeTaskEntity::getDatumStreamId)
			;
		then(propertyDao.get(property(mappingOf(id))))
			.as("Property of datum stream %s mapping unchanged", id)
			.isNotNull()
			.returns("watts", CloudDatumStreamPropertyConfiguration::getPropertyName)
			;
		// @formatter:on
	}

	private static CloudDatumStreamSettingsEntityInput settingsInput() {
		final var input = new CloudDatumStreamSettingsEntityInput();
		input.setPublishToSolarIn(true);
		return input;
	}

	private static CloudDatumStreamPollTaskEntityInput pollTaskInput() {
		final var input = new CloudDatumStreamPollTaskEntityInput();
		input.setState(BasicClaimableJobState.Completed);
		input.setExecuteAt(TASK_DATE);
		input.setStartAt(TASK_DATE);
		return input;
	}

	@Test
	public void change_pattern_denied() {
		// GIVEN
		patternToken.become();
		saveActiveToken(aStreams());

		// THEN
		for ( UserLongCompositePK id : deniedStreams() ) {
			final UserLongCompositePK rakeTaskId = rakeTasks.get(id);
			thenDenied("Taking over a datum stream denied",
					() -> biz.saveConfiguration(id, datumStreamInput(SINGLE, "/a/1", null)));
			thenDenied("Disabling a datum stream denied", () -> biz.updateConfigurationEnabled(id, false,
					CloudDatumStreamConfiguration.class));
			thenDenied("Merging datum stream service properties denied",
					() -> biz.mergeConfigurationServiceProperties(id, MergeMode.Simple,
							Map.of("foo", "bar"), CloudDatumStreamConfiguration.class));
			thenDenied("Deleting a datum stream denied",
					() -> biz.deleteConfiguration(id, CloudDatumStreamConfiguration.class));
			thenDenied("Saving datum stream settings denied",
					() -> biz.saveConfiguration(id, settingsInput()));
			thenDenied("Deleting datum stream settings denied",
					() -> biz.deleteConfiguration(id, CloudDatumStreamSettingsEntity.class));
			thenDenied("Stopping a poll task denied",
					() -> biz.updateDatumStreamPollTaskState(id, BasicClaimableJobState.Completed));
			thenDenied("Saving a poll task denied",
					() -> biz.saveDatumStreamPollTask(id, pollTaskInput()));
			thenDenied("Deleting a poll task denied", () -> biz.deleteDatumStreamPollTask(id));
			thenDenied("Stopping a rake task denied", () -> biz
					.updateDatumStreamRakeTaskState(rakeTaskId, BasicClaimableJobState.Completed));
			thenDenied("Taking over a rake task denied",
					() -> biz.saveDatumStreamRakeTask(rakeTaskId, rakeTaskInput(single)));
			thenDenied("Moving a rake task denied",
					() -> biz.saveDatumStreamRakeTask(rakeTasks.get(single), rakeTaskInput(id)));
			thenDenied("Deleting a rake task denied", () -> biz.deleteDatumStreamRakeTask(rakeTaskId));
			thenDenied("Removing all rake tasks denied",
					() -> biz.replaceDatumStreamRakeTasks(id, List.of()));
			thenStreamUnchanged(id);
		}
		thenStreamUnchanged(single);
	}

	@Test
	public void change_pattern_allowed() {
		// GIVEN
		patternToken.become();
		saveActiveToken(aStreams());

		// THEN
		for ( UserLongCompositePK id : List.of(single, mapped, devices) ) {
			final UserLongCompositePK rakeTaskId = rakeTasks.get(id);
			// @formatter:off
			then(biz.updateDatumStreamPollTaskState(id, BasicClaimableJobState.Completed))
				.as("Poll task stopped")
				.returns(BasicClaimableJobState.Completed, CloudDatumStreamPollTaskEntity::getState)
				;
			then(biz.updateDatumStreamRakeTaskState(rakeTaskId, BasicClaimableJobState.Completed))
				.as("Rake task stopped")
				.returns(BasicClaimableJobState.Completed, CloudDatumStreamRakeTaskEntity::getState)
				;
			then(biz.replaceDatumStreamRakeTasks(id, List.of()))
				.as("Rake tasks removed")
				.isEmpty()
				;
			then(biz.saveConfiguration(id, settingsInput()))
				.as("Settings saved")
				.returns(true, CloudDatumStreamSettingsEntity::isPublishToSolarIn)
				;
			biz.updateConfigurationEnabled(id, false, CloudDatumStreamConfiguration.class);
			then(datumStreamDao.get(id))
				.as("Datum stream disabled")
				.returns(false, CloudDatumStreamConfiguration::isEnabled)
				;
			biz.deleteConfiguration(id, CloudDatumStreamConfiguration.class);
			then(datumStreamDao.get(id))
				.as("Datum stream deleted")
				.isNull()
				;
			// @formatter:on
		}
	}

	private List<CloudDatumStreamConfigurationInput> deniedInputs() {
		// @formatter:off
		return List.of(
				datumStreamInput(SINGLE, "/b/1", null),
				datumStreamInput(SINGLE, "/ab/1", null),
				datumStreamInput(SINGLE, null, null),
				// patterns
				datumStreamInput(SINGLE, "/a/*", null),
				datumStreamInput(SINGLE, "/a/**", null),
				datumStreamInput(DEVICES, "/a/**", null),
				datumStreamInput(DEVICES, "/a/{id}", null),
				// a source ID mapping is not supported by the service, so does not replace the source ID
				datumStreamInput(SINGLE, "/b/1", Map.of("sourceIdMap", Map.of("/1/1", "/a/1"))),
				datumStreamInput(DEVICES, "/b/1", null),
				datumStreamInput(DEVICES, "/a/1", Map.of("sourceIdMap", Map.of("/1/1", "/b/1"))),
				datumStreamInput(DEVICES, "/a/1", Map.of("sourceIdMap", "/1/1=/a/1,/1/2=/b/1")),
				datumStreamInput(SINGLE, "/a/1", Map.of("virtualSourceIds", List.of("/a/v", "/b/v"))),
				datumStreamInput(SINGLE, "/a/1", Map.of("virtualSourceIds", "/a/v,/b/v")),
				datumStreamInput(SINGLE, "/a/1", Map.of("virtualSourceIds", List.of("/{x}/v"),
						"placeholders", Map.of("x", "b"))),
				datumStreamInput("test.ds.unknown", "/a/1", null)
				);
		// @formatter:on
	}

	@Test
	public void saveDatumStream_pattern_denied() {
		// GIVEN
		patternToken.become();
		saveActiveToken(aStreams());

		// THEN
		for ( CloudDatumStreamConfigurationInput input : deniedInputs() ) {
			final String desc = "%s %s %s".formatted(input.getServiceIdentifier(), input.getSourceId(),
					input.getServiceProperties());
			thenDenied("Creating datum stream denied: " + desc,
					() -> biz.saveConfiguration(unassignedEntityIdKey(a.userId()), input));
			thenDenied("Updating datum stream denied: " + desc,
					() -> biz.saveConfiguration(single, input));
		}
		thenStreamUnchanged(single);
	}

	@Test
	public void saveDatumStream_pattern_allowed() {
		// GIVEN
		patternToken.become();
		saveActiveToken(aStreams());

		// @formatter:off
		final List<CloudDatumStreamConfigurationInput> inputs = List.of(
				datumStreamInput(SINGLE, "/a/1", null),
				datumStreamInput(SINGLE, "/a/1", Map.of("virtualSourceIds", List.of("/{x}/v"),
						"placeholders", Map.of("x", "a"))),
				datumStreamInput(DEVICES, "/a/1", null),
				datumStreamInput(DEVICES, "/ignored", Map.of("sourceIdMap", Map.of("/1/1", "/a/1")))
				);
		for ( CloudDatumStreamConfigurationInput input : inputs ) {
			then(biz.saveConfiguration(unassignedEntityIdKey(a.userId()), input))
				.as("Datum stream created")
				.returns(input.getSourceId(), CloudDatumStreamConfiguration::getSourceId)
				;
			then(biz.saveConfiguration(single, input))
				.as("Datum stream updated")
				.returns("Changed", CloudDatumStreamConfiguration::getName)
				;
		}
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource(MergeMode.class)
	public void mergeServiceProperties_pattern(MergeMode mode) {
		// GIVEN
		patternToken.become();
		saveActiveToken(aStreams());

		// THEN
		thenDenied("Mapping to a source that is not allowed denied",
				() -> biz.mergeConfigurationServiceProperties(mapped, mode,
						Map.of("sourceIdMap", Map.of("/1/2", "/b/1")),
						CloudDatumStreamConfiguration.class));
		thenDenied("Adding a virtual source that is not allowed denied",
				() -> biz.mergeConfigurationServiceProperties(single, mode,
						Map.of("virtualSourceIds", List.of("/b/v")),
						CloudDatumStreamConfiguration.class));
		// @formatter:off
		then(biz.mergeConfigurationServiceProperties(devices, mode,
				Map.of("upperCaseSourceId", true), CloudDatumStreamConfiguration.class))
			.as("Generating upper case sources allowed, as letter case is ignored")
			.containsKey("upperCaseSourceId")
			;
		then(datumStreamDao.get(mapped).getServiceProperties())
			.as("Service properties not changed")
			.isEqualTo(Map.of("sourceIdMap", Map.of("/1/1", "/a/3")))
			;
		then(biz.mergeConfigurationServiceProperties(mapped, mode,
				Map.of("sourceIdMap", Map.of("/1/2", "/a/1"), "foo", "bar"),
				CloudDatumStreamConfiguration.class))
			.as("Allowed service properties merged")
			.containsKey("foo")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource(MergeMode.class)
	public void mergeServiceProperties_pattern_placeholders(MergeMode mode) {
		// GIVEN
		final UserLongCompositePK id = datumStream(SINGLE, "/a/1", Map.of("virtualSourceIds",
				List.of("/{x}/v"), "placeholders", Map.of("x", "a", "y", "b")));
		patternToken.become();
		saveActiveToken(List.of(id));

		// WHEN
		final ThrowingCallable call = () -> biz.mergeConfigurationServiceProperties(id, mode,
				Map.of("virtualSourceIds", List.of("/a/w"), "placeholders", Map.of("x", "b")),
				CloudDatumStreamConfiguration.class);

		// THEN
		if ( mode == MergeMode.RecursiveObjectsAndArrays ) {
			// the existing virtual source is kept, and moved by the new placeholder
			thenDenied("Moving an existing virtual source denied", call);
		} else {
			// @formatter:off
			then(catchThrowable(call))
				.as("Existing virtual source is replaced")
				.isNull()
				;
			// @formatter:on
		}
	}

	@ParameterizedTest
	@EnumSource(MergeMode.class)
	public void mergeServiceProperties_pattern_otherPlaceholder(MergeMode mode) {
		// GIVEN
		final UserLongCompositePK id = datumStream(SINGLE, "/a/1",
				Map.of("virtualSourceIds", List.of("/{x}/v"), "placeholders", Map.of("x", "a")));
		patternToken.become();
		saveActiveToken(List.of(id));

		// WHEN
		final ThrowingCallable call = () -> biz.mergeConfigurationServiceProperties(id, mode,
				Map.of("placeholders", Map.of("y", "b")), CloudDatumStreamConfiguration.class);

		// THEN
		if ( mode == MergeMode.Simple ) {
			// the existing placeholder is lost, so the virtual source can not be resolved anymore
			thenDenied("Removing the placeholder of a virtual source denied", call);
		} else {
			// @formatter:off
			then(catchThrowable(call))
				.as("Existing placeholder is kept")
				.isNull()
				;
			// @formatter:on
		}
	}

	@Test
	public void mappings_pattern() {
		// GIVEN
		final UserLongCompositePK unused = mapping(a, integrationId);
		patternToken.become();
		saveActiveToken(aStreams());
		final UserLongCompositePK[] allowed = Stream
				.concat(Stream.of(single, mapped, devices).map(this::mappingOf), Stream.of(unused))
				.toArray(UserLongCompositePK[]::new);

		// THEN
		// @formatter:off
		then(ids(biz.listConfigurationsForUser(a.userId(), new BasicFilter(),
				CloudDatumStreamMappingConfiguration.class)))
			.as("Only mappings without a datum stream that is not allowed returned")
			.containsExactlyInAnyOrder(allowed)
			;
		then(ids(biz.listConfigurationsForUser(a.userId(), new BasicFilter(),
				CloudDatumStreamPropertyConfiguration.class)))
			.as("Only properties of allowed mappings returned")
			.containsExactlyInAnyOrder(Arrays.stream(allowed)
					.map(UserCloudIntegrationsBizSourcePolicyTests::property)
					.toArray(UserLongIntegerCompositePK[]::new))
			;
		// @formatter:on
		for ( UserLongCompositePK id : deniedStreams() ) {
			final UserLongCompositePK mappingId = mappingOf(id);
			final var input = new CloudDatumStreamMappingConfigurationInput();
			input.setName("Changed");
			input.setIntegrationId(integrationId);
			thenDenied("Viewing a mapping denied",
					() -> biz.configurationForId(mappingId, CloudDatumStreamMappingConfiguration.class));
			thenDenied("Saving a mapping denied", () -> biz.saveConfiguration(mappingId, input));
			thenDenied("Deleting a mapping denied", () -> biz.deleteConfiguration(mappingId,
					CloudDatumStreamMappingConfiguration.class));
			thenDenied("Viewing a property denied", () -> biz.configurationForId(property(mappingId),
					CloudDatumStreamPropertyConfiguration.class));
			thenDenied("Saving a property denied",
					() -> biz.saveConfiguration(property(mappingId), propertyInput("changed")));
			thenDenied("Deleting a property denied", () -> biz.deleteConfiguration(property(mappingId),
					CloudDatumStreamPropertyConfiguration.class));
			thenDenied("Replacing properties denied",
					() -> biz.replaceDatumStreamPropertyConfiguration(mappingId,
							List.of(propertyInput("changed"))));
			thenDenied("Removing all properties denied",
					() -> biz.replaceDatumStreamPropertyConfiguration(mappingId, List.of()));
			thenStreamUnchanged(id);
		}
		// @formatter:off
		then(biz.replaceDatumStreamPropertyConfiguration(mappingOf(single), List.of()))
			.as("Properties of allowed mapping removed")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void mappings_nodeAndPattern() {
		// GIVEN
		nodeAndPatternToken.become();

		// THEN
		// @formatter:off
		then(ids(biz.listConfigurationsForUser(a.userId(), new BasicFilter(),
				CloudDatumStreamMappingConfiguration.class)))
			.as("Both node and source restrictions applied")
			.containsExactlyInAnyOrder(mappingOf(single), mappingOf(mapped), mappingOf(devices))
			;
		// @formatter:on
	}

	private Datum datum(String sourceId) {
		final var samples = new DatumSamples();
		samples.putInstantaneousSampleValue("watts", 1);
		return new GeneralDatum(DatumId.nodeId(a.privateNodeId(), sourceId, TASK_DATE), samples);
	}

	private DatumAuxiliaryRecord auxiliary(String sourceId) {
		return BasicDatumAuxiliaryRecord.createReset(
				DatumId.nodeId(a.privateNodeId(), sourceId, TASK_DATE).toIdentity(), null,
				new DatumSamples(), new DatumSamples(), null);
	}

	private static Set<String> sourceIds(Iterable<Datum> datum) {
		return StreamSupport.stream(datum.spliterator(), false).map(Datum::getSourceId).collect(toSet());
	}

	private void givenDatum(CloudDatumStreamService service, String... sourceIds) {
		given(service.latestDatum(any())).willReturn(Arrays.stream(sourceIds).map(this::datum).toList());
		final var usedFilter = new BasicQueryFilter();
		usedFilter.setStartDate(TASK_DATE);
		final var nextFilter = new BasicQueryFilter();
		nextFilter.setEndDate(TASK_DATE);
		given(service.datum(any(), any())).willReturn(new BasicCloudDatumStreamQueryResult(usedFilter,
				nextFilter, Arrays.stream(sourceIds).map(this::datum).toList(),
				Arrays.stream(sourceIds).map(this::auxiliary).toList()));
	}

	private void thenDatum(UserLongCompositePK id, String... sourceIds) {
		final CloudDatumStreamQueryResult result = biz.listDatumStreamDatum(id, new BasicQueryFilter());
		// @formatter:off
		then(sourceIds(biz.latestDatumStreamDatumForId(id)))
			.as("Latest datum of allowed sources returned")
			.containsExactlyInAnyOrder(sourceIds)
			;
		then(sourceIds(result))
			.as("Datum of allowed sources returned")
			.containsExactlyInAnyOrder(sourceIds)
			;
		then(result.getReturnedResultCount())
			.as("Only allowed datum counted")
			.isEqualTo(sourceIds.length)
			;
		then(result.getAuxiliary())
			.as("Auxiliary records of allowed sources returned")
			.extracting(DatumAuxiliaryRecord::getSourceId)
			.containsExactlyInAnyOrder(sourceIds)
			;
		then(result.getUsedQueryFilter())
			.as("Used filter preserved")
			.returns(TASK_DATE, f -> f.getStartDate())
			;
		then(result.getNextQueryFilter())
			.as("Next filter preserved")
			.returns(TASK_DATE, f -> f.getEndDate())
			;
		// @formatter:on
	}

	@Test
	public void datum_unrestricted() {
		// GIVEN
		givenDatum(devicesService, "/a/4", "/b/4");
		a.tokenActor().become();

		// THEN
		thenDatum(mappedOther, "/a/4", "/b/4");
	}

	@Test
	public void datum_someSourcesAllowed() {
		// GIVEN
		givenDatum(devicesService, "/a/4", "/b/4");
		givenDatum(singleService, "/a/2", "/b/v");
		patternToken.become();

		// THEN
		thenDatum(mappedOther, "/a/4");
		thenDatum(virtualOther, "/a/2");
	}

	@Test
	public void datum_generatedSources() {
		// GIVEN
		givenDatum(devicesService, "/a/dev/INV/1", "/a/dev/INV/2");

		// THEN
		patternToken.become();
		thenDatum(devices, "/a/dev/INV/1", "/a/dev/INV/2");
		deviceToken.become();
		thenDatum(devices, "/a/dev/INV/1");
	}

	@Test
	public void datum_noSourceAllowed_denied() {
		// GIVEN
		patternToken.become();

		// THEN
		for ( UserLongCompositePK id : List.of(singleOther, devicesOther, unknownService) ) {
			thenDenied("Reading latest datum denied", () -> biz.latestDatumStreamDatumForId(id));
			thenDenied("Reading datum denied",
					() -> biz.listDatumStreamDatum(id, new BasicQueryFilter()));
		}
		verify(singleService, never()).latestDatum(any());
		verify(devicesService, never()).datum(any(), any());
	}

	@Test
	public void change_unrestricted() {
		// GIVEN
		a.tokenActor().become();

		// THEN
		for ( UserLongCompositePK id : aStreams() ) {
			// @formatter:off
			then(biz.configurationForId(id, CloudDatumStreamConfiguration.class))
				.as("Datum stream returned")
				.returns(id, CloudDatumStreamConfiguration::getId)
				;
			then(biz.updateDatumStreamPollTaskState(id, BasicClaimableJobState.Completed))
				.as("Poll task stopped")
				.returns(BasicClaimableJobState.Completed, CloudDatumStreamPollTaskEntity::getState)
				;
			then(biz.mergeConfigurationServiceProperties(id, MergeMode.Simple,
					Map.of("virtualSourceIds", List.of("/c/v")), CloudDatumStreamConfiguration.class))
				.as("Service properties merged")
				.containsKey("virtualSourceIds")
				;
			// @formatter:on
		}
		// @formatter:off
		then(biz.saveConfiguration(single, datumStreamInput(DEVICES, "/c/*", null)))
			.as("Datum stream saved")
			.returns("/c/*", CloudDatumStreamConfiguration::getSourceId)
			;
		then(datumStreamDao.get(bStream))
			.as("Other user's datum stream exists")
			.isNotNull()
			;
		// @formatter:on
	}

	private @Nullable String savedTokenId(UserLongCompositePK id) {
		return datumStreamDao.get(id).getTokenId();
	}

	private static CloudDatumStreamMappingConfigurationInput mappingInput(Long integrationId) {
		final var input = new CloudDatumStreamMappingConfigurationInput();
		input.setName("Changed");
		input.setIntegrationId(integrationId);
		return input;
	}

	/**
	 * The token that saves a datum stream is saved with it, and removed when
	 * saved by a user without one.
	 */
	@Test
	public void saveDatumStream_token() {
		// GIVEN
		final var input = datumStreamInput(SINGLE, "/a/1", null);

		// THEN
		// @formatter:off
		patternToken.become();
		final UserLongCompositePK id = biz.saveConfiguration(unassignedEntityIdKey(a.userId()), input)
				.getId();
		then(savedTokenId(id))
			.as("Token saved with new datum stream")
			.isNotNull()
			.isEqualTo(SecurityUtils.currentTokenId())
			;
		a.tokenActor().become();
		then(biz.saveConfiguration(id, input))
			.as("Token that last saved the datum stream returned")
			.returns(SecurityUtils.currentTokenId(), CloudDatumStreamConfiguration::getTokenId)
			;
		biz.updateConfigurationEnabled(id, false, CloudDatumStreamConfiguration.class);
		a.userActor().become();
		biz.updateConfigurationEnabled(id, true, CloudDatumStreamConfiguration.class);
		then(savedTokenId(id))
			.as("Enabling a datum stream does not change the token")
			.isNotNull()
			;
		then(biz.saveConfiguration(id, input))
			.as("Token removed when saved by a user")
			.returns(null, CloudDatumStreamConfiguration::getTokenId)
			;
		// @formatter:on
	}

	/**
	 * Merging service properties changes what a datum stream does, so counts as
	 * saving it.
	 */
	@ParameterizedTest
	@EnumSource(MergeMode.class)
	public void mergeServiceProperties_token(MergeMode mode) {
		// GIVEN
		patternToken.become();
		saveActiveToken(List.of(single));

		// THEN
		// @formatter:off
		biz.mergeConfigurationServiceProperties(single, mode, Map.of("foo", "bar"),
				CloudDatumStreamConfiguration.class);
		then(savedTokenId(single))
			.as("Token that merged properties kept")
			.isEqualTo(SecurityUtils.currentTokenId())
			;
		a.tokenActor().become();
		biz.mergeConfigurationServiceProperties(single, mode, Map.of("foo", "bim"),
				CloudDatumStreamConfiguration.class);
		then(savedTokenId(single))
			.as("Token that last merged properties saved")
			.isEqualTo(SecurityUtils.currentTokenId())
			;
		a.userActor().become();
		biz.mergeConfigurationServiceProperties(single, mode, Map.of("foo", "bam"),
				CloudDatumStreamConfiguration.class);
		then(datumStreamDao.get(single))
			.as("Token removed when properties merged by a user")
			.returns(null, CloudDatumStreamConfiguration::getTokenId)
			.as("Properties merged")
			.returns("bam", ds -> ds.serviceProperty("foo", String.class))
			.as("Nothing else changed")
			.returns("Test", CloudDatumStreamConfiguration::getName)
			.returns("/a/1", CloudDatumStreamConfiguration::getSourceId)
			;
		// @formatter:on
	}

	private void thenChangesDenied(UserLongCompositePK id) {
		final UserLongCompositePK mappingId = mappingOf(id);
		thenDenied("Saving a datum stream denied",
				() -> biz.saveConfiguration(id, datumStreamInput(SINGLE, "/a/1", null)));
		thenDenied("Enabling a datum stream denied",
				() -> biz.updateConfigurationEnabled(id, false, CloudDatumStreamConfiguration.class));
		thenDenied("Merging datum stream service properties denied",
				() -> biz.mergeConfigurationServiceProperties(id, MergeMode.Simple, Map.of("foo", "bar"),
						CloudDatumStreamConfiguration.class));
		thenDenied("Deleting a datum stream denied",
				() -> biz.deleteConfiguration(id, CloudDatumStreamConfiguration.class));
		thenDenied("Saving datum stream settings denied",
				() -> biz.saveConfiguration(id, settingsInput()));
		thenDenied("Deleting datum stream settings denied",
				() -> biz.deleteConfiguration(id, CloudDatumStreamSettingsEntity.class));
		thenMappingChangesDenied(mappingId);
		thenStreamUnchanged(id);
	}

	private void thenMappingChangesDenied(UserLongCompositePK mappingId) {
		thenDenied("Saving a mapping denied",
				() -> biz.saveConfiguration(mappingId, mappingInput(integrationId)));
		thenDenied("Merging mapping service properties denied",
				() -> biz.mergeConfigurationServiceProperties(mappingId, MergeMode.Simple,
						Map.of("foo", "bar"), CloudDatumStreamMappingConfiguration.class));
		thenDenied("Deleting a mapping denied",
				() -> biz.deleteConfiguration(mappingId, CloudDatumStreamMappingConfiguration.class));
		thenDenied("Saving a property denied",
				() -> biz.saveConfiguration(property(mappingId), propertyInput("changed")));
		thenDenied("Adding a property denied", () -> biz.saveConfiguration(
				new UserLongIntegerCompositePK(mappingId.getUserId(), mappingId.getEntityId(), 1),
				propertyInput("added")));
		thenDenied("Disabling a property denied",
				() -> biz.updateConfigurationEnabled(property(mappingId), false,
						CloudDatumStreamPropertyConfiguration.class));
		thenDenied("Deleting a property denied", () -> biz.deleteConfiguration(property(mappingId),
				CloudDatumStreamPropertyConfiguration.class));
		thenDenied("Replacing properties denied", () -> biz
				.replaceDatumStreamPropertyConfiguration(mappingId, List.of(propertyInput("changed"))));
		thenDenied("Removing all properties denied",
				() -> biz.replaceDatumStreamPropertyConfiguration(mappingId, List.of()));
	}

	/**
	 * A limited token can not change a datum stream, or a mapping it uses, that
	 * was saved without a token or with another one.
	 */
	@Test
	public void change_savedWithoutToken_denied() {
		// GIVEN
		patternToken.become();

		// THEN
		thenChangesDenied(single);
	}

	@Test
	public void change_savedWithUnrestrictedToken_denied() {
		// GIVEN
		a.tokenActor().become();
		saveActiveToken(List.of(single));
		patternToken.become();

		// THEN
		thenChangesDenied(single);
	}

	@Test
	public void change_savedWithOtherRestrictedToken_denied() {
		// GIVEN
		exactToken.become();
		saveActiveToken(List.of(single));
		patternToken.become();

		// THEN
		thenChangesDenied(single);
	}

	/**
	 * The expressions of a mapping can read node metadata, so a token that is
	 * limited in another way than by node or source is restricted as well.
	 */
	@Test
	public void change_otherRestriction_denied() {
		// GIVEN
		final TestToken token = a.newToken(SecurityTokenType.User,
				BasicSecurityPolicy.builder().withNodeMetadataPaths(Set.of("/pm/x/**")).build());
		token.insert(jdbcTemplate);
		TestActor.token("node metadata", token).become();

		// THEN
		thenChangesDenied(single);
	}

	/**
	 * The tasks of a datum stream are not saved with a token, so depend only on
	 * its node and sources.
	 */
	@Test
	public void changeTasks_savedWithoutToken_allowed() {
		// GIVEN
		patternToken.become();

		// THEN
		// @formatter:off
		then(biz.updateDatumStreamPollTaskState(single, BasicClaimableJobState.Completed))
			.as("Poll task stopped")
			.returns(BasicClaimableJobState.Completed, CloudDatumStreamPollTaskEntity::getState)
			;
		then(biz.replaceDatumStreamRakeTasks(single, List.of()))
			.as("Rake tasks removed")
			.isEmpty()
			;
		// @formatter:on
	}

	/**
	 * A mapping can be shared, so all the datum streams that use it count.
	 */
	@Test
	public void changeMapping_sharedWithOtherToken_denied() {
		// GIVEN
		final CloudDatumStreamConfiguration conf = datumStreamDao.get(mapped);
		conf.setDatumStreamMappingId(mappingOf(single).getEntityId());
		datumStreamDao.save(conf);
		patternToken.become();
		saveActiveToken(List.of(single));

		// THEN
		thenMappingChangesDenied(mappingOf(single));
		thenStreamUnchanged(single);
	}

	@Test
	public void changeMapping_allowed() {
		// GIVEN
		final UserLongCompositePK unused = mapping(a, integrationId);
		patternToken.become();
		saveActiveToken(List.of(single));

		// THEN
		for ( UserLongCompositePK id : List.of(mappingOf(single), unused) ) {
			// @formatter:off
			then(biz.saveConfiguration(property(id), propertyInput("changed")))
				.as("Property saved")
				.returns("changed", CloudDatumStreamPropertyConfiguration::getPropertyName)
				;
			biz.updateConfigurationEnabled(property(id), false,
					CloudDatumStreamPropertyConfiguration.class);
			then(biz.replaceDatumStreamPropertyConfiguration(id, List.of(propertyInput("replaced"))))
				.as("Properties replaced")
				.hasSize(1)
				;
			then(biz.saveConfiguration(id, mappingInput(integrationId)))
				.as("Mapping saved")
				.returns("Changed", CloudDatumStreamMappingConfiguration::getName)
				;
			biz.deleteConfiguration(id, CloudDatumStreamMappingConfiguration.class);
			then(mappingDao.get(id))
				.as("Mapping deleted")
				.isNull()
				;
			// @formatter:on
		}
	}

	/**
	 * An unassigned ID is for all the entities of an account, which a limited
	 * token can not change.
	 */
	@Test
	public void change_allEntities_restrictedToken_denied() {
		// GIVEN
		final UserLongCompositePK all = unassignedEntityIdKey(a.userId());
		final UserLongIntegerCompositePK allProperties = UserLongIntegerCompositePK
				.unassignedEntityIdKey(a.userId(), UserLongIntegerCompositePK.UNASSIGNED_GROUP_ID);
		patternToken.become();

		// THEN
		thenDenied("Disabling all datum streams denied",
				() -> biz.updateConfigurationEnabled(all, false, CloudDatumStreamConfiguration.class));
		thenDenied("Deleting all datum streams denied",
				() -> biz.deleteConfiguration(all, CloudDatumStreamConfiguration.class));
		thenDenied("Deleting all settings denied",
				() -> biz.deleteConfiguration(all, CloudDatumStreamSettingsEntity.class));
		thenDenied("Deleting all mappings denied",
				() -> biz.deleteConfiguration(all, CloudDatumStreamMappingConfiguration.class));
		thenDenied("Disabling all properties denied", () -> biz.updateConfigurationEnabled(allProperties,
				false, CloudDatumStreamPropertyConfiguration.class));
		thenDenied("Deleting all properties denied", () -> biz.deleteConfiguration(allProperties,
				CloudDatumStreamPropertyConfiguration.class));
		aStreams().forEach(this::thenStreamUnchanged);
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void change_savedWithRestrictedToken_unrestricted(boolean token) {
		// GIVEN
		patternToken.become();
		saveActiveToken(List.of(single));
		(token ? a.tokenActor() : a.userActor()).become();

		// THEN
		// @formatter:off
		then(biz.saveConfiguration(property(mappingOf(single)), propertyInput("changed")))
			.as("Property saved")
			.returns("changed", CloudDatumStreamPropertyConfiguration::getPropertyName)
			;
		biz.updateConfigurationEnabled(single, false, CloudDatumStreamConfiguration.class);
		then(biz.saveConfiguration(single, datumStreamInput(SINGLE, "/c/1", null)))
			.as("Datum stream saved with any source")
			.returns("/c/1", CloudDatumStreamConfiguration::getSourceId)
			;
		biz.deleteConfiguration(single, CloudDatumStreamConfiguration.class);
		then(datumStreamDao.get(single))
			.as("Datum stream deleted")
			.isNull()
			;
		// @formatter:on
	}

}
