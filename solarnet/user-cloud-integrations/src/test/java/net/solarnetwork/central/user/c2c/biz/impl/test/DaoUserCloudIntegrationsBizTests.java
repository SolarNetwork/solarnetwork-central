/* ==================================================================
 * DaoUserCloudIntegrationsBizTests.java - 4/10/2024 2:11:15 pm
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

package net.solarnetwork.central.user.c2c.biz.impl.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.Instant.EPOCH;
import static java.time.Instant.now;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_ID_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_REFRESH_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.domain.CloudDatumStreamValueType.Reference;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Completed;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Queued;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Unknown;
import static net.solarnetwork.central.test.CommonTestUtils.RNG;
import static net.solarnetwork.central.test.CommonTestUtils.randomBoolean;
import static net.solarnetwork.central.test.CommonTestUtils.randomDecimal;
import static net.solarnetwork.central.test.CommonTestUtils.randomInt;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.domain.datum.DatumSamplesType.Instantaneous;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.as;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import java.time.Instant;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.threeten.extra.MutableClock;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.dao.CloudControlConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPollTaskDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskFilter;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamSettingsEntityDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.dao.UserSettingsEntityDao;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamSettings;
import net.solarnetwork.central.c2c.domain.CloudControlConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettings;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettingsEntity;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.domain.UserSettingsEntity;
import net.solarnetwork.central.common.dao.ClientAccessTokenDao;
import net.solarnetwork.central.dao.BaseIdentifiableUserModifiableEntity;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.domain.UserStringStringCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.ClientAccessTokenEntity;
import net.solarnetwork.central.security.PrefixedTextEncryptor;
import net.solarnetwork.central.user.c2c.biz.impl.DaoUserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamMappingConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPollTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPropertyConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityBaseInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudIntegrationConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.UserSettingsEntityInput;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.datum.DatumSamplesType;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.settings.SettingSpecifier;
import net.solarnetwork.settings.support.BasicTextFieldSettingSpecifier;
import net.solarnetwork.util.StringUtils;

/**
 * Test cases for the {@link DaoUserCloudIntegrationsBiz} class.
 *
 * @author matt
 * @version 1.8
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserCloudIntegrationsBizTests {

	private static final String TEST_SECURE_SETTING = "watchout";

	private static final String TEST_SERVICE_ID = randomString();

	private static final String TEST_SERVICE_ID_2 = randomString();

	@Mock
	private CloudIntegrationConfigurationDao integrationDao;

	@Mock
	private CloudDatumStreamConfigurationDao datumStreamDao;

	@Mock
	private CloudDatumStreamMappingConfigurationDao datumStreamMappingDao;

	@Mock
	private CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao;

	@Mock
	private CloudControlConfigurationDao controlDao;

	@Mock
	private CloudDatumStreamPollTaskDao datumStreamPollTaskDao;

	@Mock
	private CloudDatumStreamRakeTaskDao datumStreamRakeTaskDao;

	@Mock
	private CloudIntegrationService integrationService;

	@Mock
	private CloudDatumStreamService datumStreamService;

	@Mock
	private UserSettingsEntityDao userSettingsDao;

	@Mock
	private CloudDatumStreamSettingsEntityDao datumStreamSettingsDao;

	@Mock
	private ClientAccessTokenDao clientAccessTokenDao;

	@Captor
	private ArgumentCaptor<Locale> localeCaptor;

	@Captor
	private ArgumentCaptor<CloudIntegrationConfiguration> integrationCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamConfiguration> datumStreamCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamMappingConfiguration> datumStreamMappingCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamPropertyConfiguration> datumStreamPropertyCaptor;

	@Captor
	private ArgumentCaptor<CloudControlConfiguration> controlCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamPollTaskEntity> datumStreamPollTaskCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamRakeTaskEntity> datumStreamRakeTaskCaptor;

	@Captor
	private ArgumentCaptor<UserNodeInstructionTaskEntity> controlInstructionTaskCaptor;

	@Captor
	private ArgumentCaptor<UserSettingsEntity> userSettingsCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamSettingsEntity> datumStreamSettingsCaptor;

	@Captor
	private ArgumentCaptor<BasicFilter> filterCaptor;

	@Captor
	private ArgumentCaptor<ClientAccessTokenEntity> clientAccessTokenCaptor;

	@Captor
	private ArgumentCaptor<Map<String, ?>> propsCaptor;

	@Captor
	private ArgumentCaptor<UserLongCompositePK> userLongKeyCaptor;

	private MutableClock clock = MutableClock.of(Instant.now().truncatedTo(ChronoUnit.DAYS), UTC);

	private PrefixedTextEncryptor textEncryptor = PrefixedTextEncryptor.aesTextEncryptor(randomString(),
			randomString());

	private DaoUserCloudIntegrationsBiz biz;

	@BeforeEach
	public void setup() {
		given(integrationService.getId()).willReturn(TEST_SERVICE_ID);
		given(integrationService.getSettingUid()).willReturn(TEST_SERVICE_ID);

		// provide settings to verify masking sensitive values
		List<SettingSpecifier> settings = Arrays.asList(new BasicTextFieldSettingSpecifier("foo", null),
				new BasicTextFieldSettingSpecifier(TEST_SECURE_SETTING, null, true));
		given(integrationService.getSettingSpecifiers()).willReturn(settings);

		// no datum streams use an integration or mapping by default
		lenient().when(datumStreamDao.findFiltered(any()))
				.thenReturn(new BasicFilterResults<>(List.of()));

		biz = createBiz();
	}

	private DaoUserCloudIntegrationsBiz createBiz() {
		final var result = new DaoUserCloudIntegrationsBiz(clock, userSettingsDao, integrationDao,
				datumStreamDao, datumStreamSettingsDao, datumStreamMappingDao, datumStreamPropertyDao,
				controlDao, datumStreamPollTaskDao, datumStreamRakeTaskDao, clientAccessTokenDao,
				textEncryptor, Set.of(integrationService));

		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		result.setValidator(factory.getValidator());
		return result;
	}

	@Test
	public void availableTransformServices() {
		// WHEN
		Iterable<CloudIntegrationService> result = biz.availableIntegrationServices();

		// THEN
		and.then(result).as("Services returned").containsExactly(integrationService);
	}

	@Test
	public void transformService() {
		// WHEN
		CloudIntegrationService result = biz.integrationService(TEST_SERVICE_ID);

		// THEN
		and.then(result).as("Service returned").isSameAs(integrationService);
	}

	@Test
	public void integrationConfigurations_forUser() {
		// GIVEN
		final Long userId = randomLong();
		final Map<String, Object> sprops = Map.of("foo", "bar", TEST_SECURE_SETTING, "should be masked");
		final CloudIntegrationConfiguration conf = new CloudIntegrationConfiguration(userId,
				randomLong(), now(), randomString(), TEST_SERVICE_ID);
		conf.setServiceProps(sprops);
		final var daoResults = new BasicFilterResults<CloudIntegrationConfiguration, UserLongCompositePK>(
				Arrays.asList(conf));
		given(integrationDao.findFiltered(any(), isNull(), isNull(), isNull())).willReturn(daoResults);

		// WHEN
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> result = biz
				.listConfigurationsForUser(userId, null, CloudIntegrationConfiguration.class);

		// THEN
		then(integrationDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(), isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);

		// @formatter:off
		and.then(filterCaptor.getValue())
			.as("Filter has user ID set")
			.isEqualTo(expectedFilter)
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(daoResults)
			.element(0)
			.extracting(BaseIdentifiableUserModifiableEntity::getServiceProps, map(String.class, Object.class))
			.as("Service props from DAO returned")
			.hasSize(2)
			.as("Plain setting returned as-is")
			.containsEntry("foo", "bar")
			.as("Secure setting returned as digest")
			.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
				and.then(v)
					.asInstanceOf(STRING)
					.as("Sensitive value has digest prefix")
					.startsWith("{SSHA-256}")
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datumStreamConfigurations_forUser() {
		// GIVEN
		final Long userId = randomLong();
		final Map<String, Object> sprops = Map.of("foo", "bar", TEST_SECURE_SETTING, "should be masked");
		final CloudDatumStreamConfiguration conf = new CloudDatumStreamConfiguration(userId,
				randomLong(), now(), randomString(), TEST_SERVICE_ID, ObjectDatumKind.Node);
		conf.setServiceProps(sprops);
		final var daoResults = new BasicFilterResults<CloudDatumStreamConfiguration, UserLongCompositePK>(
				Arrays.asList(conf));
		given(datumStreamDao.findFiltered(any(), isNull(), isNull(), isNull())).willReturn(daoResults);

		// WHEN
		FilterResults<CloudDatumStreamConfiguration, UserLongCompositePK> result = biz
				.listConfigurationsForUser(userId, null, CloudDatumStreamConfiguration.class);

		// THEN
		then(datumStreamDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(), isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);

		// @formatter:off
		and.then(filterCaptor.getValue())
			.as("Filter has user ID set")
			.isEqualTo(expectedFilter)
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(daoResults)
			.element(0)
			.extracting(BaseIdentifiableUserModifiableEntity::getServiceProps, map(String.class, Object.class))
			.as("Service props from DAO returned")
			.hasSize(2)
			.as("Plain setting returned as-is")
			.containsEntry("foo", "bar")
			.as("Secure setting returned as digest")
			.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
				and.then(v)
					.asInstanceOf(STRING)
					.as("Sensitive value has digest prefix")
					.startsWith("{SSHA-256}")
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datumStreamMappingConfigurations_forUser() {
		// GIVEN
		final Long userId = randomLong();
		final CloudDatumStreamMappingConfiguration conf = new CloudDatumStreamMappingConfiguration(
				userId, randomLong(), now(), randomString(), randomLong());
		final var daoResults = new BasicFilterResults<CloudDatumStreamMappingConfiguration, UserLongCompositePK>(
				Arrays.asList(conf));
		given(datumStreamMappingDao.findFiltered(any(), isNull(), isNull(), isNull()))
				.willReturn(daoResults);

		// WHEN
		FilterResults<CloudDatumStreamMappingConfiguration, UserLongCompositePK> result = biz
				.listConfigurationsForUser(userId, null, CloudDatumStreamMappingConfiguration.class);

		// THEN
		then(datumStreamMappingDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(),
				isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);

		and.then(filterCaptor.getValue()).as("Filter has user ID set").isEqualTo(expectedFilter);

		and.then(result).as("Result provided from DAO").isSameAs(daoResults);
	}

	@Test
	public void datumStreamPropertyConfigurations_forUser() {
		// GIVEN
		final Long userId = randomLong();
		final CloudDatumStreamPropertyConfiguration conf = new CloudDatumStreamPropertyConfiguration(
				userId, randomLong(), randomInt(), now(), Instantaneous, randomString(), Reference,
				randomString());
		final var daoResults = new BasicFilterResults<CloudDatumStreamPropertyConfiguration, UserLongIntegerCompositePK>(
				Arrays.asList(conf));
		given(datumStreamPropertyDao.findFiltered(any(), isNull(), isNull(), isNull()))
				.willReturn(daoResults);

		// WHEN
		FilterResults<CloudDatumStreamPropertyConfiguration, UserLongIntegerCompositePK> result = biz
				.listConfigurationsForUser(userId, null, CloudDatumStreamPropertyConfiguration.class);

		// THEN
		then(datumStreamPropertyDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(),
				isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);

		and.then(filterCaptor.getValue()).as("Filter has user ID set").isEqualTo(expectedFilter);

		and.then(result).as("Result provided from DAO").isSameAs(daoResults);
	}

	@Test
	public void datumStreamPropertyConfigurations_forUserAndDatumStreamMapping() {
		// GIVEN
		final Long userId = randomLong();
		final CloudDatumStreamPropertyConfiguration conf = new CloudDatumStreamPropertyConfiguration(
				userId, randomLong(), randomInt(), now(), Instantaneous, randomString(), Reference,
				randomString());
		final var daoResults = new BasicFilterResults<CloudDatumStreamPropertyConfiguration, UserLongIntegerCompositePK>(
				Arrays.asList(conf));
		given(datumStreamPropertyDao.findFiltered(any(), isNull(), isNull(), isNull()))
				.willReturn(daoResults);

		// WHEN
		BasicFilter filter = new BasicFilter();
		filter.setUserId(randomLong()); // should be replaced
		filter.setDatumStreamMappingId(conf.getDatumStreamMappingId());
		FilterResults<CloudDatumStreamPropertyConfiguration, UserLongIntegerCompositePK> result = biz
				.listConfigurationsForUser(userId, filter, CloudDatumStreamPropertyConfiguration.class);

		// THEN
		then(datumStreamPropertyDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(),
				isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);
		expectedFilter.setDatumStreamMappingId(conf.getDatumStreamMappingId());

		and.then(filterCaptor.getValue()).as("Filter has user ID and datum stream ID set")
				.isEqualTo(expectedFilter);

		and.then(result).as("Result provided from DAO").isSameAs(daoResults);
	}

	@Test
	public void integrationConfiguration_forId() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		CloudIntegrationConfiguration conf = new CloudIntegrationConfiguration(pk, now(), randomString(),
				TEST_SERVICE_ID);
		conf.setServiceProps(Map.of("foo", "bar", TEST_SECURE_SETTING, "bam"));

		given(integrationDao.get(pk)).willReturn(conf);

		// WHEN
		CloudIntegrationConfiguration result = biz.configurationForId(pk,
				CloudIntegrationConfiguration.class);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			.extracting(BaseIdentifiableUserModifiableEntity::getServiceProps, map(String.class, Object.class))
			.as("Service props from DAO returned")
			.hasSize(2)
			.as("Plain setting returned as-is")
			.containsEntry("foo", "bar")
			.as("Secure setting returned as digest")
			.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
				and.then(v)
					.asInstanceOf(STRING)
					.as("Sensitive value has digest prefix")
					.startsWith("{SSHA-256}")
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datumStreamConfiguration_forId() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		CloudDatumStreamConfiguration conf = new CloudDatumStreamConfiguration(pk, now(), randomString(),
				TEST_SERVICE_ID, ObjectDatumKind.Node);
		conf.setServiceProps(Map.of("foo", "bar", TEST_SECURE_SETTING, "bam"));

		given(datumStreamDao.get(pk)).willReturn(conf);

		// WHEN
		CloudDatumStreamConfiguration result = biz.configurationForId(pk,
				CloudDatumStreamConfiguration.class);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			.extracting(BaseIdentifiableUserModifiableEntity::getServiceProps, map(String.class, Object.class))
			.as("Service props from DAO returned")
			.hasSize(2)
			.as("Plain setting returned as-is")
			.containsEntry("foo", "bar")
			.as("Secure setting returned as digest")
			.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
				and.then(v)
					.asInstanceOf(STRING)
					.as("Sensitive value has digest prefix")
					.startsWith("{SSHA-256}")
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datumStreamMappingConfiguration_forId() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamMappingConfiguration conf = new CloudDatumStreamMappingConfiguration(pk, now(),
				randomString(), randomLong());

		given(datumStreamMappingDao.get(pk)).willReturn(conf);

		// WHEN
		CloudDatumStreamMappingConfiguration result = biz.configurationForId(pk,
				CloudDatumStreamMappingConfiguration.class);

		// THEN
		and.then(result).as("Result provided from DAO").isSameAs(conf);
	}

	@Test
	public void datumStreamPropertyConfiguration_forId() {
		// GIVEN
		Long userId = randomLong();
		Long groupId = randomLong();
		Integer entityId = randomInt();
		UserLongIntegerCompositePK pk = new UserLongIntegerCompositePK(userId, groupId, entityId);
		CloudDatumStreamPropertyConfiguration conf = new CloudDatumStreamPropertyConfiguration(pk, now(),
				Instantaneous, randomString(), Reference, randomString());

		given(datumStreamPropertyDao.get(pk)).willReturn(conf);

		// WHEN
		CloudDatumStreamPropertyConfiguration result = biz.configurationForId(pk,
				CloudDatumStreamPropertyConfiguration.class);

		// THEN
		and.then(result).as("Result provided from DAO").isSameAs(conf);
	}

	@Test
	public void integrationConfiguration_save() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		final Map<String, Object> sprops = Map.of("foo", "bar", TEST_SECURE_SETTING, "should be masked");

		final CloudIntegrationConfiguration conf = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);
		conf.setServiceProps(sprops);

		// save and retrieve
		given(integrationDao.save(any(CloudIntegrationConfiguration.class))).willReturn(pk);
		given(integrationDao.get(pk)).willReturn(conf);

		// WHEN
		CloudIntegrationConfigurationInput input = new CloudIntegrationConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setServiceIdentifier(TEST_SERVICE_ID);
		input.setServiceProperties(sprops);
		UserLongCompositePK unassignedId = UserLongCompositePK.unassignedEntityIdKey(userId);
		CloudIntegrationConfiguration result = biz.saveConfiguration(unassignedId, input);

		// THEN
		// @formatter:off
		then(integrationDao).should().save(integrationCaptor.capture());

		and.then(integrationCaptor.getValue())
			.as("Entity ID unassigned on DAO save")
			.returns(unassignedId, from(CloudIntegrationConfiguration::getId))
			.as("Enabled from input passed to DAO")
			.returns(input.isEnabled(), from(CloudIntegrationConfiguration::isEnabled))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(CloudIntegrationConfiguration::getName))
			.as("Service identifier from input passed to DAO")
			.returns(input.getServiceIdentifier(), from(CloudIntegrationConfiguration::getServiceIdentifier))
			.as("Service properties passed to DAO are changed to encrypt secrets")
			.satisfies(c -> {
				and.then(c.getServiceProps())
					.as("Has same keys provided in input")
					.containsOnlyKeys(sprops.keySet())
					.as("Non-senstive property unchanged")
					.containsEntry("foo", sprops.get("foo"))
					.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
						and.then(v)
							.asInstanceOf(InstanceOfAssertFactories.STRING)
							.as("Sensitive value has encryptor prefix")
							.startsWith(textEncryptor.getPrefix())
							.as("Can decrypt value back to original plain text")
							.satisfies(cipherText -> {
								and.then(textEncryptor.decrypt(cipherText))
									.as("Decrypted value same as original plain text")
									.isEqualTo(sprops.get(TEST_SECURE_SETTING))
									;
							})
							;
					})
					;
			})
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			.extracting(BaseIdentifiableUserModifiableEntity::getServiceProps, map(String.class, Object.class))
			.as("Service props from DAO returned")
			.hasSize(2)
			.as("Plain setting returned as-is")
			.containsEntry("foo", "bar")
			.as("Secure setting returned as digest")
			.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
				and.then(v)
					.asInstanceOf(STRING)
					.as("Sensitive value has digest prefix")
					.startsWith("{SSHA-256}")
					;
			})
			;
		// @formatter:on
	}

	private static final String TEST_ACCESS_TOKEN = """
			eyJhbGciOiJSUzI1NiJ9.eyJhcHBfdHlwZSI6InN5c3RlbSIsInVzZXJfbmFtZSI6Im1p\
			Y2FoLmJyaWxsQHNreXZpZXd2ZW50dXJlcy5jb20iLCJlbmxfY2lkIjoiNTk4MDUxIiwiZ\
			W5sX3Bhc3N3b3JkX2xhc3RfY2hhbmdlZCI6IjE1OTE2Njg4NjYiLCJhdXRob3JpdGllcy\
			I6WyJST0xFX1VTRVIiXSwiY2xpZW50X2lkIjoiYjdjYmU0YjcwYWRjNWRhOTExZWY1MWN\
			hZWFkZWRmMjQiLCJhdWQiOlsib2F1dGgyLXJlc291cmNlIl0sImlzX2ludGVybmFsX2Fw\
			cCI6ZmFsc2UsInNjb3BlIjpbInJlYWQiLCJ3cml0ZSJdLCJleHAiOjE3NDEwMjc2NzYsI\
			mVubF91aWQiOiIxOTk1MjcyIiwiYXBwX0lkIjoiMTQwOTYyNDQ0Njk0NCIsImp0aSI6Im\
			QyZmFhM2IxLTA1NGEtNDljZC1iMDI0LTk5YjVmMDQ2MDM5MCJ9.IlUBREujj0BdZcHsdr\
			LH8XFutmJOvFjJ0O8zyWDz-UVKLMxGUAbAKKgLeyTGP3ym2Wz5_3WlQ3lTcXzogZSh0Q8\
			tjY34qBCA6tR4dSnt8Lw0sRxxL6n3ZQ_pwfGRVw5e5S1UTGRuRIuIIsVVlej4Bg3MuluE\
			Cd1E1AaHLIXe9co""";
	private static final String TEST_REFRESH_TOKEN = """
			eyJhbGciOiJSUzI1NiJ9.eyJhcHBfdHlwZSI6InN5c3RlbSIsInVzZXJfbmFtZSI6Im1p\
			Y2FoLmJyaWxsQHNreXZpZXd2ZW50dXJlcy5jb20iLCJlbmxfY2lkIjoiNTk4MDUxIiwiZ\
			W5sX3Bhc3N3b3JkX2xhc3RfY2hhbmdlZCI6IjE1OTE2Njg4NjYiLCJhdXRob3JpdGllcy\
			I6WyJST0xFX1VTRVIiXSwiY2xpZW50X2lkIjoiYjdjYmU0YjcwYWRjNWRhOTExZWY1MWN\
			hZWFkZWRmMjQiLCJhdWQiOlsib2F1dGgyLXJlc291cmNlIl0sImlzX2ludGVybmFsX2Fw\
			cCI6ZmFsc2UsInNjb3BlIjpbInJlYWQiLCJ3cml0ZSJdLCJhdGkiOiJkMmZhYTNiMS0wN\
			TRhLTQ5Y2QtYjAyNC05OWI1ZjA0NjAzOTAiLCJleHAiOjE3NDM1NzEwMjIsImVubF91aW\
			QiOiIxOTk1MjcyIiwiYXBwX0lkIjoiMTQwOTYyNDQ0Njk0NCIsImp0aSI6ImYyYmM3NGQ\
			0LTMxZTAtNDYzYi1iMjZkLWMxZmI3NjM1NTQyZCJ9.LkbUq7mm6wfW8k9zj_wPZ5IRw8g\
			Uywrn4E1LXMNtBzPxgHRnFKUKwR9-8SMjCod1u5xTY_2KjXg0AbnYAs5dmYUDARVfl2sY\
			HFlck7-sbua9nnpcEya3Py0w6ORadX6cyzpg0HRxEXQo3D0GFLCpc4uxbaQZWtLCGx5Ga\
			HxcYmI""";

	@Test
	public void integrationConfiguration_save_withAccessToken() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final String oauthClientId = randomString();

		final Map<String, Object> sprops = Map.of(OAUTH_CLIENT_ID_SETTING, oauthClientId,
				OAUTH_ACCESS_TOKEN_SETTING, TEST_ACCESS_TOKEN, OAUTH_REFRESH_TOKEN_SETTING,
				TEST_REFRESH_TOKEN);

		final CloudIntegrationConfiguration conf = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);
		conf.setServiceProps(sprops);

		// save and retrieve
		given(integrationDao.save(any())).willReturn(pk);
		given(integrationDao.get(pk)).willReturn(conf);

		final UserStringStringCompositePK accessTokenPk = new UserStringStringCompositePK(userId,
				conf.systemIdentifier(), oauthClientId);
		given(clientAccessTokenDao.save(any())).willReturn(accessTokenPk);

		// WHEN
		CloudIntegrationConfigurationInput input = new CloudIntegrationConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setServiceIdentifier(TEST_SERVICE_ID);
		input.setServiceProperties(sprops);
		UserLongCompositePK unassignedId = UserLongCompositePK.unassignedEntityIdKey(userId);
		CloudIntegrationConfiguration result = biz.saveConfiguration(unassignedId, input);

		// THEN
		// @formatter:off
		then(integrationDao).should().save(integrationCaptor.capture());

		and.then(integrationCaptor.getValue())
			.as("Entity ID unassigned on DAO save")
			.returns(unassignedId, from(CloudIntegrationConfiguration::getId))
			.as("Enabled from input passed to DAO")
			.returns(input.isEnabled(), from(CloudIntegrationConfiguration::isEnabled))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(CloudIntegrationConfiguration::getName))
			.as("Service identifier from input passed to DAO")
			.returns(input.getServiceIdentifier(), from(CloudIntegrationConfiguration::getServiceIdentifier))
			;

		then(clientAccessTokenDao).should().save(clientAccessTokenCaptor.capture());

		and.then(clientAccessTokenCaptor.getValue())
			.as("Token entity ID assigned on save")
			.returns(accessTokenPk, from(ClientAccessTokenEntity::getId))
			.as("Access token as provided from settings")
			.returns(TEST_ACCESS_TOKEN.getBytes(UTF_8), from(ClientAccessTokenEntity::getAccessToken))
			.as("Access token expiration date decoded from JWT")
			.returns(Instant.ofEpochSecond(1741027676L), from(ClientAccessTokenEntity::getAccessTokenExpiresAt))
			.as("Access token issue date not in JWT, defaults to clock time")
			.returns(clock.instant(), from(ClientAccessTokenEntity::getAccessTokenIssuedAt))
			.as("Refresh token as provided from settings")
			.returns(TEST_REFRESH_TOKEN.getBytes(UTF_8), from(ClientAccessTokenEntity::getRefreshToken))
			.as("Refresh token issue date not in JWT, defaults to clock time")
			.returns(clock.instant(), from(ClientAccessTokenEntity::getRefreshTokenIssuedAt))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			;
		// @formatter:on
	}

	private CloudIntegrationConfigurationInput integrationInput(String serviceIdentifier,
			Map<String, Object> serviceProperties) {
		final var input = new CloudIntegrationConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setServiceIdentifier(serviceIdentifier);
		input.setServiceProperties(serviceProperties);
		return input;
	}

	/**
	 * Set up an existing integration.
	 *
	 * @param pk
	 *        the integration ID
	 * @param serviceProperties
	 *        the service properties, with sensitive values encrypted
	 */
	private void givenIntegration(UserLongCompositePK pk, Map<String, Object> serviceProperties) {
		given(integrationDao.get(pk)).willAnswer(_ -> {
			final var conf = new CloudIntegrationConfiguration(pk, now(), randomString(),
					TEST_SERVICE_ID);
			conf.setServiceProps(new LinkedHashMap<>(serviceProperties));
			return conf;
		});
		lenient().when(integrationDao.save(any())).thenReturn(pk);
	}

	private Map<String, Object> savedIntegrationProperties() {
		then(integrationDao).should().save(integrationCaptor.capture());
		final CloudIntegrationConfiguration saved = integrationCaptor.getValue();
		and.then(saved.getServiceProps()).as("Service properties saved").isNotNull();
		return saved.getServiceProps();
	}

	@Test
	public void integrationConfiguration_update_secretNotGiven() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final String encryptedSecret = textEncryptor.encrypt(randomString());
		givenIntegration(pk, Map.of("foo", "bar", "bim", "bam", TEST_SECURE_SETTING, encryptedSecret));

		// WHEN
		biz.saveConfiguration(pk, integrationInput(TEST_SERVICE_ID, Map.of("foo", "new")));

		// THEN
		// @formatter:off
		and.then(savedIntegrationProperties())
			.as("Settings replaced, but secret that is not given is kept as it was")
			.containsOnly(Map.entry("foo", "new"), Map.entry(TEST_SECURE_SETTING, encryptedSecret))
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_update_noServiceProperties() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final String encryptedSecret = textEncryptor.encrypt(randomString());
		givenIntegration(pk, Map.of("foo", "bar", TEST_SECURE_SETTING, encryptedSecret));

		// WHEN
		final var input = new CloudIntegrationConfigurationInput();
		input.setName(randomString());
		input.setServiceIdentifier(TEST_SERVICE_ID);
		biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		and.then(savedIntegrationProperties())
			.as("Only the secret is kept")
			.containsOnly(Map.entry(TEST_SECURE_SETTING, encryptedSecret))
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_update_secretGivenAsDigest() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final String encryptedSecret = textEncryptor.encrypt(randomString());
		givenIntegration(pk, Map.of("foo", "bar", TEST_SECURE_SETTING, encryptedSecret));

		// WHEN
		// save what a client can get
		final Map<String, Object> given = biz.configurationForId(pk, CloudIntegrationConfiguration.class)
				.getServiceProps();
		final CloudIntegrationConfiguration result = biz.saveConfiguration(pk,
				integrationInput(TEST_SERVICE_ID, given));

		// THEN
		// @formatter:off
		and.then(given)
			.as("Secret given as digest")
			.extractingByKey(TEST_SECURE_SETTING, as(STRING))
			.startsWith("{SSHA-256}")
			;
		and.then(savedIntegrationProperties())
			.as("Secret given as digest is kept as it was")
			.containsOnly(Map.entry("foo", "bar"), Map.entry(TEST_SECURE_SETTING, encryptedSecret))
			;
		and.then(result.getServiceProps())
			.as("Kept secret returned as digest")
			.extractingByKey(TEST_SECURE_SETTING, as(STRING))
			.startsWith("{SSHA-256}")
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_update_newSecret() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final String secret = randomString();
		givenIntegration(pk, Map.of(TEST_SECURE_SETTING, textEncryptor.encrypt(randomString())));

		// WHEN
		biz.saveConfiguration(pk,
				integrationInput(TEST_SERVICE_ID, Map.of(TEST_SECURE_SETTING, secret)));

		// THEN
		// @formatter:off
		and.then(savedIntegrationProperties())
			.containsOnlyKeys(TEST_SECURE_SETTING)
			.extractingByKey(TEST_SECURE_SETTING, as(STRING))
			.as("New secret saved encrypted")
			.startsWith(textEncryptor.getPrefix())
			.satisfies(cipherText -> {
				and.then(textEncryptor.decrypt(cipherText))
					.as("Decrypted value is new secret")
					.isEqualTo(secret)
					;
			})
			;
		// @formatter:on
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void integrationConfiguration_update_removeSecret(String value) {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		givenIntegration(pk,
				Map.of("foo", "bar", TEST_SECURE_SETTING, textEncryptor.encrypt(randomString())));

		// WHEN
		final Map<String, Object> given = new LinkedHashMap<>(Map.of("foo", "bar"));
		given.put(TEST_SECURE_SETTING, value);
		biz.saveConfiguration(pk, integrationInput(TEST_SERVICE_ID, given));

		// THEN
		// @formatter:off
		and.then(savedIntegrationProperties())
			.as("Secret given without a value is removed")
			.containsOnly(Map.entry("foo", "bar"))
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_update_otherService() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(integrationDao.get(pk)).willAnswer(_ -> {
			final var conf = new CloudIntegrationConfiguration(pk, now(), randomString(),
					TEST_SERVICE_ID_2);
			conf.setServiceProps(
					Map.of("foo", "bar", TEST_SECURE_SETTING, textEncryptor.encrypt(randomString())));
			return conf;
		});
		given(integrationDao.save(any())).willReturn(pk);

		// WHEN
		biz.saveConfiguration(pk, integrationInput(TEST_SERVICE_ID, Map.of("foo", "new")));

		// THEN
		// @formatter:off
		and.then(savedIntegrationProperties())
			.as("Secret of other service not kept")
			.containsOnly(Map.entry("foo", "new"))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "baseUrl,https://example.com", "authBaseUrl,https://example.com", "baseUrl," })
	public void integrationConfiguration_update_otherUrl(String setting, String url) {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		givenIntegration(pk, Map.of("foo", "bar", setting, "https://cloud.example.com",
				TEST_SECURE_SETTING, textEncryptor.encrypt(randomString())));

		// WHEN
		final Map<String, Object> given = new LinkedHashMap<>(
				biz.configurationForId(pk, CloudIntegrationConfiguration.class).getServiceProps());
		given.put(setting, url);
		final Throwable thrown = catchThrowable(
				() -> biz.saveConfiguration(pk, integrationInput(TEST_SERVICE_ID, given)));

		// THEN
		// @formatter:off
		and.then(thrown)
			.as("Refused without the secret, because that would be sent to another server")
			.isInstanceOf(ValidationException.class)
			;
		// @formatter:on
		then(integrationDao).should(never()).save(any());
	}

	@Test
	public void integrationConfiguration_update_otherUrl_secretGiven() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final String secret = randomString();
		givenIntegration(pk, Map.of(TEST_SECURE_SETTING, textEncryptor.encrypt(secret)));

		// WHEN
		biz.saveConfiguration(pk, integrationInput(TEST_SERVICE_ID,
				Map.of("baseUrl", "https://example.com", TEST_SECURE_SETTING, secret)));

		// THEN
		// @formatter:off
		and.then(textEncryptor.decrypt(savedIntegrationProperties().get(TEST_SECURE_SETTING).toString()))
			.as("Secret that is given again is saved")
			.isEqualTo(secret)
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_create_secretGivenAsDigest() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		givenIntegration(pk, Map.of("foo", "bar"));

		// WHEN
		biz.saveConfiguration(UserLongCompositePK.unassignedEntityIdKey(pk.getUserId()),
				integrationInput(TEST_SERVICE_ID, Map.of("foo", "bar", TEST_SECURE_SETTING,
						StringUtils.sha256Base64Value(randomString()))));

		// THEN
		// @formatter:off
		and.then(savedIntegrationProperties())
			.as("Digest is not saved as the secret")
			.containsOnly(Map.entry("foo", "bar"))
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_update_accessTokenGivenAsDigest() {
		// GIVEN
		given(integrationService.getSettingSpecifiers())
				.willReturn(List.of(new BasicTextFieldSettingSpecifier(OAUTH_CLIENT_ID_SETTING, null),
						new BasicTextFieldSettingSpecifier(OAUTH_ACCESS_TOKEN_SETTING, null, true),
						new BasicTextFieldSettingSpecifier(OAUTH_REFRESH_TOKEN_SETTING, null, true)));
		biz = createBiz();

		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final Map<String, Object> existing = Map.of(OAUTH_CLIENT_ID_SETTING, randomString(),
				OAUTH_ACCESS_TOKEN_SETTING, textEncryptor.encrypt(TEST_ACCESS_TOKEN),
				OAUTH_REFRESH_TOKEN_SETTING, textEncryptor.encrypt(TEST_REFRESH_TOKEN));
		givenIntegration(pk, existing);

		// WHEN
		biz.saveConfiguration(pk, integrationInput(TEST_SERVICE_ID,
				biz.configurationForId(pk, CloudIntegrationConfiguration.class).getServiceProps()));

		// THEN
		and.then(savedIntegrationProperties()).as("Tokens kept").isEqualTo(existing);

		// the saved access token could have been refreshed since the tokens were given
		then(clientAccessTokenDao).shouldHaveNoInteractions();
	}

	@Test
	public void datumStreamConfiguration_update_secretNotGiven() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final String encryptedSecret = textEncryptor.encrypt(randomString());
		given(datumStreamDao.get(pk)).willAnswer(_ -> {
			final var conf = new CloudDatumStreamConfiguration(pk, now(), randomString(),
					TEST_SERVICE_ID, ObjectDatumKind.Node);
			conf.setServiceProps(Map.of("foo", "bar", TEST_SECURE_SETTING, encryptedSecret));
			return conf;
		});
		given(datumStreamDao.save(any())).willReturn(pk);

		// WHEN
		final var input = new CloudDatumStreamConfigurationInput();
		input.setName(randomString());
		input.setServiceIdentifier(TEST_SERVICE_ID);
		input.setServiceProperties(new LinkedHashMap<>(Map.of("foo", "new")));
		input.setKind(ObjectDatumKind.Node);
		input.setObjectId(randomLong());
		input.setSourceId(randomString());
		biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		then(datumStreamDao).should().save(datumStreamCaptor.capture());
		and.then(datumStreamCaptor.getValue().getServiceProps())
			.as("Settings replaced, but secret that is not given is kept as it was")
			.containsOnly(Map.entry("foo", "new"), Map.entry(TEST_SECURE_SETTING, encryptedSecret))
			;
		// @formatter:on
	}

	@Test
	public void datumStreamConfiguration_save() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		final Map<String, Object> sprops = Map.of("foo", "bar", TEST_SECURE_SETTING, "should be masked");

		CloudDatumStreamConfiguration conf = new CloudDatumStreamConfiguration(pk, now(), randomString(),
				TEST_SERVICE_ID, ObjectDatumKind.Node);
		conf.setServiceProps(sprops);

		// save and retrieve
		given(datumStreamDao.save(any(CloudDatumStreamConfiguration.class))).willReturn(pk);
		given(datumStreamDao.get(pk)).willReturn(conf);

		// WHEN
		CloudDatumStreamConfigurationInput input = new CloudDatumStreamConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setServiceIdentifier(TEST_SERVICE_ID);
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		input.setDatumStreamMappingId(randomLong());
		input.setSchedule("600");
		input.setKind(ObjectDatumKind.Node);
		input.setObjectId(randomLong());
		input.setSourceId(randomString());
		UserLongCompositePK unassignedId = UserLongCompositePK.unassignedEntityIdKey(userId);
		CloudDatumStreamConfiguration result = biz.saveConfiguration(unassignedId, input);

		// THEN
		// @formatter:off
		then(datumStreamDao).should().save(datumStreamCaptor.capture());

		and.then(datumStreamCaptor.getValue())
			.as("Entity ID unassigned on DAO save")
			.returns(unassignedId, from(CloudDatumStreamConfiguration::getId))
			.as("Enabled from input passed to DAO")
			.returns(input.isEnabled(), from(CloudDatumStreamConfiguration::isEnabled))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(CloudDatumStreamConfiguration::getName))
			.as("Service identifier from input passed to DAO")
			.returns(input.getServiceIdentifier(), from(CloudDatumStreamConfiguration::getServiceIdentifier))
			.as("Datum steram mapping ID from input passed to DAO")
			.returns(input.getDatumStreamMappingId(), from(CloudDatumStreamConfiguration::getDatumStreamMappingId))
			.as("Schedule from input passed to DAO")
			.returns(input.getSchedule(), from(CloudDatumStreamConfiguration::getSchedule))
			.as("Kind from input passed to DAO")
			.returns(input.getKind(), from(CloudDatumStreamConfiguration::getKind))
			.as("Object ID from input passed to DAO")
			.returns(input.getObjectId(), from(CloudDatumStreamConfiguration::getObjectId))
			.as("Source ID from input passed to DAO")
			.returns(input.getSourceId(), from(CloudDatumStreamConfiguration::getSourceId))
			.as("Service properties passed to DAO are changed to encrypt secrets")
			.satisfies(c -> {
				and.then(c.getServiceProps())
					.as("Has same keys provided in input")
					.containsOnlyKeys(sprops.keySet())
					.as("Non-senstive property unchanged")
					.containsEntry("foo", sprops.get("foo"))
					.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
						and.then(v)
							.asInstanceOf(InstanceOfAssertFactories.STRING)
							.as("Sensitive value has encryptor prefix")
							.startsWith(textEncryptor.getPrefix())
							.as("Can decrypt value back to original plain text")
							.satisfies(cipherText -> {
								and.then(textEncryptor.decrypt(cipherText))
									.as("Decrypted value same as original plain text")
									.isEqualTo(sprops.get(TEST_SECURE_SETTING))
									;
							})
							;
					})
					;
			})
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			.extracting(BaseIdentifiableUserModifiableEntity::getServiceProps, map(String.class, Object.class))
			.as("Service props from DAO returned")
			.hasSize(2)
			.as("Plain setting returned as-is")
			.containsEntry("foo", "bar")
			.as("Secure setting returned as digest")
			.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
				and.then(v)
					.asInstanceOf(STRING)
					.as("Sensitive value has digest prefix")
					.startsWith("{SSHA-256}")
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void datumStreamConfiguration_save_integrationMismtach() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		// validate integration is compatible with stream
		final Long mappingId = randomLong();
		final var integration = new CloudIntegrationConfiguration(userId, randomLong(), EPOCH,
				"Test Integration", TEST_SERVICE_ID);
		given(integrationDao
				.integrationForDatumStreamMapping(new UserLongCompositePK(userId, mappingId)))
						.willReturn(integration);

		given(integrationService.datumStreamServices()).willReturn(List.of(datumStreamService));
		given(datumStreamService.getId()).willReturn(TEST_SERVICE_ID); // mismtach

		final Map<String, Object> sprops = Map.of("foo", "bar", TEST_SECURE_SETTING, "should be masked");
		final CloudDatumStreamConfiguration conf = new CloudDatumStreamConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID, ObjectDatumKind.Node);
		conf.setServiceProps(sprops);
		conf.setDatumStreamMappingId(mappingId); // should not be allowed because integration mismatch

		// WHEN
		CloudDatumStreamConfigurationInput input = new CloudDatumStreamConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setServiceIdentifier(TEST_SERVICE_ID_2); // mismatch
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		input.setDatumStreamMappingId(mappingId);
		input.setSchedule("600");
		input.setKind(ObjectDatumKind.Node);
		input.setObjectId(randomLong());
		input.setSourceId(randomString());
		UserLongCompositePK unassignedId = UserLongCompositePK.unassignedEntityIdKey(userId);

		thenIllegalArgumentException().isThrownBy(() -> {
			biz.saveConfiguration(unassignedId, input);
		}).withMessageContainingAll(TEST_SERVICE_ID, TEST_SERVICE_ID_2);

		// THEN
		then(datumStreamDao).shouldHaveNoInteractions();
	}

	@Test
	public void datumStreamMappingConfiguration_save() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamMappingConfiguration conf = new CloudDatumStreamMappingConfiguration(pk, now(),
				randomString(), randomLong());

		// save and retrieve
		given(datumStreamMappingDao.save(any(CloudDatumStreamMappingConfiguration.class)))
				.willReturn(pk);
		given(datumStreamMappingDao.get(pk)).willReturn(conf);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		CloudDatumStreamMappingConfigurationInput input = new CloudDatumStreamMappingConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		input.setIntegrationId(randomLong());
		UserLongCompositePK unassignedId = UserLongCompositePK.unassignedEntityIdKey(userId);
		CloudDatumStreamMappingConfiguration result = biz.saveConfiguration(unassignedId, input);

		// THEN
		// @formatter:off
		then(datumStreamMappingDao).should().save(datumStreamMappingCaptor.capture());

		and.then(datumStreamMappingCaptor.getValue())
			.as("Entity ID unassigned on DAO save")
			.returns(unassignedId, from(CloudDatumStreamMappingConfiguration::getId))
			.as("Enabled from input passed to DAO")
			.returns(input.isEnabled(), from(CloudDatumStreamMappingConfiguration::isEnabled))
			.as("Name from input passed to DAO")
			.returns(input.getName(), from(CloudDatumStreamMappingConfiguration::getName))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(CloudDatumStreamMappingConfiguration::getServiceProperties))
			.as("Integration ID from input passed to DAO")
			.returns(input.getIntegrationId(), from(CloudDatumStreamMappingConfiguration::getIntegrationId))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamPropertyConfiguration_save() {
		// GIVEN
		Long userId = randomLong();
		Long groupId = randomLong();
		Integer entityId = randomInt();
		UserLongIntegerCompositePK pk = new UserLongIntegerCompositePK(userId, groupId, entityId);
		CloudDatumStreamPropertyConfiguration conf = new CloudDatumStreamPropertyConfiguration(pk, now(),
				Instantaneous, randomString(), Reference, randomString());

		// save and retrieve
		given(datumStreamPropertyDao.save(any(CloudDatumStreamPropertyConfiguration.class)))
				.willReturn(pk);
		given(datumStreamPropertyDao.get(pk)).willReturn(conf);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		CloudDatumStreamPropertyConfigurationInput input = new CloudDatumStreamPropertyConfigurationInput();
		input.setEnabled(true);
		input.setPropertyType(DatumSamplesType.Instantaneous);
		input.setPropertyName(randomString());
		input.setValueReference(randomString());
		input.setMultiplier(randomDecimal());
		input.setScale(RNG.nextInt(10));
		CloudDatumStreamPropertyConfiguration result = biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		then(datumStreamPropertyDao).should().save(datumStreamPropertyCaptor.capture());

		and.then(datumStreamPropertyCaptor.getValue())
			.as("Entity ID from input passed to DAO")
			.returns(pk, from(CloudDatumStreamPropertyConfiguration::getId))
			.as("Enabled from input passed to DAO")
			.returns(input.isEnabled(), from(CloudDatumStreamPropertyConfiguration::isEnabled))
			.as("Property type from input passed to DAO")
			.returns(input.getPropertyType(), from(CloudDatumStreamPropertyConfiguration::getPropertyType))
			.as("Property name from input passed to DAO")
			.returns(input.getPropertyName(), from(CloudDatumStreamPropertyConfiguration::getPropertyName))
			.as("Value reference from input passed to DAO")
			.returns(input.getValueReference(), from(CloudDatumStreamPropertyConfiguration::getValueReference))
			.as("Multiplier from input passed to DAO")
			.returns(input.getMultiplier(), from(CloudDatumStreamPropertyConfiguration::getMultiplier))
			.as("Scale from input passed to DAO")
			.returns(input.getScale(), from(CloudDatumStreamPropertyConfiguration::getScale))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_delete() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudIntegrationConfiguration conf = new CloudIntegrationConfiguration(pk, now(), randomString(),
				TEST_SERVICE_ID);

		given(integrationDao.entityKey(pk)).willReturn(conf);

		// WHEN
		biz.deleteConfiguration(pk, CloudIntegrationConfiguration.class);

		// THEN
		// @formatter:off
		then(integrationDao).should().delete(integrationCaptor.capture());

		and.then(integrationCaptor.getValue())
			.as("Integration ID as provided")
			.returns(pk, from(Entity::getId))
			;
		// @formatter:on
	}

	@Test
	public void datumStreamConfiguration_delete() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamConfiguration conf = new CloudDatumStreamConfiguration(pk, now(), randomString(),
				TEST_SERVICE_ID, ObjectDatumKind.Node);

		given(datumStreamDao.entityKey(pk)).willReturn(conf);

		// WHEN
		biz.deleteConfiguration(pk, CloudDatumStreamConfiguration.class);

		// THEN
		// @formatter:off
		then(datumStreamDao).should().delete(datumStreamCaptor.capture());

		and.then(datumStreamCaptor.getValue())
			.as("DatumStream ID as provided")
			.returns(pk, from(Entity::getId))
			;
		// @formatter:on
	}

	@Test
	public void datumStreamMappingConfiguration_delete() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamMappingConfiguration conf = new CloudDatumStreamMappingConfiguration(pk, now(),
				randomString(), randomLong());

		given(datumStreamMappingDao.entityKey(pk)).willReturn(conf);

		// WHEN
		biz.deleteConfiguration(pk, CloudDatumStreamMappingConfiguration.class);

		// THEN
		// @formatter:off
		then(datumStreamMappingDao).should().delete(datumStreamMappingCaptor.capture());

		and.then(datumStreamMappingCaptor.getValue())
			.as("Datum stream mapping ID as provided")
			.returns(pk, from(Entity::getId))
			;
		// @formatter:on
	}

	@Test
	public void datumStreamPropertyConfiguration_delete() {
		// GIVEN
		Long userId = randomLong();
		Long groupId = randomLong();
		Integer entityId = randomInt();
		UserLongIntegerCompositePK pk = new UserLongIntegerCompositePK(userId, groupId, entityId);
		CloudDatumStreamPropertyConfiguration conf = new CloudDatumStreamPropertyConfiguration(pk, now(),
				Instantaneous, randomString(), Reference, randomString());

		given(datumStreamPropertyDao.entityKey(pk)).willReturn(conf);

		// WHEN
		biz.deleteConfiguration(pk, CloudDatumStreamPropertyConfiguration.class);

		// THEN
		// @formatter:off
		then(datumStreamPropertyDao).should().delete(datumStreamPropertyCaptor.capture());

		and.then(datumStreamPropertyCaptor.getValue())
			.as("DatumStreamProperty ID as provided")
			.returns(pk, from(Entity::getId))
			;
		// @formatter:on
	}

	@Test
	public void datumStreamPollTaskEntity_save() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamPollTaskEntity entity = new CloudDatumStreamPollTaskEntity(pk, Unknown, EPOCH,
				EPOCH);

		// save and retrieve
		given(datumStreamPollTaskDao.save(any(CloudDatumStreamPollTaskEntity.class))).willReturn(pk);
		given(datumStreamPollTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		CloudDatumStreamPollTaskEntityInput input = new CloudDatumStreamPollTaskEntityInput();
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setStartAt(now().minusSeconds(1));
		input.setMessage(randomString());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		CloudDatumStreamPollTaskEntity result = biz.saveDatumStreamPollTask(pk, input);

		// THEN
		// @formatter:off
		then(datumStreamPollTaskDao).should().save(datumStreamPollTaskCaptor.capture());

		and.then(datumStreamPollTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(pk, from(CloudDatumStreamPollTaskEntity::getId))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(CloudDatumStreamPollTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Start date from input passed to DAO")
			.returns(input.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Message from input passed to DAO")
			.returns(input.getMessage(), from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamPollTaskEntity_save_invalidState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		CloudDatumStreamPollTaskEntityInput input = new CloudDatumStreamPollTaskEntityInput();
		input.setExecuteAt(now());
		input.setStartAt(now().minusSeconds(1));

		// WHEN
		for ( BasicClaimableJobState state : EnumSet.complementOf(EnumSet.of(Queued, Completed)) ) {
			input.setState(state);
			ValidationException ex = catchThrowableOfType(ValidationException.class,
					() -> biz.saveDatumStreamPollTask(pk, input));

			// THEN
			// @formatter:off
			and.then(ex)
				.as("Validation exception is thrown because not allowed set %s state", state)
				.isNotNull()
				.extracting(e -> e.getErrors().getFieldError("state"))
				.as("Validation is on the state field")
				.isNotNull()
				;
			// @formatter:on
		}
	}

	@Test
	public void datumStreamPollTaskEntity_save_expectedState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamPollTaskEntity entity = new CloudDatumStreamPollTaskEntity(pk, Unknown, EPOCH,
				EPOCH);

		// save and retrieve
		given(datumStreamPollTaskDao.updateTask(any(CloudDatumStreamPollTaskEntity.class),
				eq(Completed))).willReturn(true);
		given(datumStreamPollTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		CloudDatumStreamPollTaskEntityInput input = new CloudDatumStreamPollTaskEntityInput();
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setStartAt(now().minusSeconds(1));
		input.setMessage(randomString());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		CloudDatumStreamPollTaskEntity result = biz.saveDatumStreamPollTask(pk, input, Completed);

		// THEN
		// @formatter:off
		then(datumStreamPollTaskDao).should().updateTask(datumStreamPollTaskCaptor.capture(), eq(Completed));

		and.then(datumStreamPollTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(pk, from(CloudDatumStreamPollTaskEntity::getId))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(CloudDatumStreamPollTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Start date from input passed to DAO")
			.returns(input.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Message from input passed to DAO")
			.returns(input.getMessage(), from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamPollTaskEntity_updateState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamPollTaskEntity entity = new CloudDatumStreamPollTaskEntity(pk, Unknown, EPOCH,
				EPOCH);

		// save and retrieve
		given(datumStreamPollTaskDao.updateTaskState(pk, Queued)).willReturn(true);
		given(datumStreamPollTaskDao.get(pk)).willReturn(entity);

		// WHEN
		CloudDatumStreamPollTaskEntity result = biz.updateDatumStreamPollTaskState(pk, Queued);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamPollTaskEntity_updateState_expectedState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamPollTaskEntity entity = new CloudDatumStreamPollTaskEntity(pk, Unknown, EPOCH,
				EPOCH);

		// save and retrieve
		given(datumStreamPollTaskDao.updateTaskState(pk, Queued, Completed)).willReturn(true);
		given(datumStreamPollTaskDao.get(pk)).willReturn(entity);

		// WHEN
		CloudDatumStreamPollTaskEntity result = biz.updateDatumStreamPollTaskState(pk, Queued,
				Completed);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamPollTaskEntity_delete() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamPollTaskEntity entity = new CloudDatumStreamPollTaskEntity(pk, Unknown, EPOCH,
				EPOCH);

		given(datumStreamPollTaskDao.entityKey(pk)).willReturn(entity);

		// WHEN
		biz.deleteDatumStreamPollTask(pk);

		// THEN
		// @formatter:off
		then(datumStreamPollTaskDao).should().delete(datumStreamPollTaskCaptor.capture());

		and.then(datumStreamPollTaskCaptor.getValue())
			.as("DAO passed entity returned from entityKey()")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void defaultDatumStreamSettings() {
		// GIVEN
		BasicCloudDatumStreamSettings defaults = new BasicCloudDatumStreamSettings(false, false);
		biz.setDefaultDatumStreamSettings(defaults);

		// WHEN
		CloudDatumStreamSettings result = biz.defaultDatumStreamSettings();

		// THEN
		and.then(result).as("Configured defaults returned").isSameAs(defaults);
	}

	@Test
	public void userSettings() {
		// GIVEN
		Long userId = randomLong();

		UserSettingsEntity entity = new UserSettingsEntity(userId, now());
		given(userSettingsDao.get(userId)).willReturn(entity);

		// WHEN
		UserSettingsEntity result = biz.settingsForUser(userId);

		// THEN
		and.then(result).as("Result from DAO returned").isSameAs(entity);
	}

	@Test
	public void saveUserSettings() {
		// GIVEN
		Long userId = randomLong();
		given(userSettingsDao.save(any())).willReturn(userId);

		UserSettingsEntity entity = new UserSettingsEntity(userId, now());
		given(userSettingsDao.get(userId)).willReturn(entity);

		// WHEN
		UserSettingsEntityInput input = new UserSettingsEntityInput();
		input.setPublishToSolarIn(randomBoolean());
		input.setPublishToSolarFlux(randomBoolean());
		UserSettingsEntity result = biz.saveSettings(userId, input);

		// THEN
		// @formatter:off
		then(userSettingsDao).should().save(userSettingsCaptor.capture());
		and.then(userSettingsCaptor.getValue())
			.as("User ID as provided")
			.returns(userId, from(UserSettingsEntity::getUserId))
			.as("Publish SolarIn as provided")
			.returns(input.isPublishToSolarIn(), from(UserSettingsEntity::isPublishToSolarIn))
			.as("Publish SolarFlux as provided")
			.returns(input.isPublishToSolarFlux(), from(UserSettingsEntity::isPublishToSolarFlux))
			;

		and.then(result)
			.as("Result from DAO returned")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void deleteUserSettings() {
		// GIVEN
		Long userId = randomLong();

		// WHEN
		biz.deleteSettings(userId);

		// THEN
		// @formatter:off
		then(userSettingsDao).should().delete(userSettingsCaptor.capture());
		and.then(userSettingsCaptor.getValue())
			.as("User ID as provided")
			.returns(userId, from(UserSettingsEntity::getUserId))
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_mergeServiceProperties() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		final CloudIntegrationConfiguration conf1 = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);
		final CloudIntegrationConfiguration conf2 = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);

		given(integrationDao.get(pk)).willReturn(conf1, conf2);

		given(integrationDao.mergeServiceProperties(eq(pk), any())).willReturn(true);

		// WHEN
		Map<String, Object> props = Map.of("foo", 1, "bim", "bam");
		CloudIntegrationConfiguration result = biz.mergeConfigurationServiceProperties(pk, props,
				CloudIntegrationConfiguration.class);

		// THEN
		then(integrationDao).should().mergeServiceProperties(eq(pk), eq(props));
		// @formatter:off
		and.then(result)
			.as("2nd DAO result returned")
			.isSameAs(conf2)
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_mergeServiceProperties_secure() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		final CloudIntegrationConfiguration conf1 = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);
		conf1.setServiceIdentifier(TEST_SERVICE_ID);

		final CloudIntegrationConfiguration conf2 = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);
		conf2.setServiceIdentifier(TEST_SERVICE_ID);
		conf2.setServiceProps(Map.of("la", "tee-da", TEST_SECURE_SETTING, "boom"));

		given(integrationDao.get(pk)).willReturn(conf1, conf2);

		given(integrationDao.mergeServiceProperties(eq(pk), any())).willReturn(true);

		// WHEN
		Map<String, Object> props = Map.of("foo", 1, TEST_SECURE_SETTING, "bam");
		CloudIntegrationConfiguration result = biz.mergeConfigurationServiceProperties(pk, props,
				CloudIntegrationConfiguration.class);

		// THEN
		then(integrationDao).should().mergeServiceProperties(eq(pk), propsCaptor.capture());
		// @formatter:off
		and.then(propsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("OAuth tokens merged")
			.hasSize(2)
			.as("Plain token saved as-is")
			.containsEntry("foo", props.get("foo"))
			.as("Secure token saved encrypted")
			.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
				and.then(v)
					.asInstanceOf(STRING)
					.as("Sensitive value has encryptor prefix")
					.startsWith(textEncryptor.getPrefix())
					.as("Can decrypt value back to original plain text")
					.satisfies(cipherText -> {
						and.then(textEncryptor.decrypt(cipherText))
							.as("Decrypted value same as original plain text")
							.isEqualTo(props.get(TEST_SECURE_SETTING))
							;
					})
					;
			})
			;

		and.then(result)
			.as("2nd DAO result returned")
			.isSameAs(conf2)
			.extracting(BaseIdentifiableUserModifiableEntity::getServiceProps, map(String.class, Object.class))
			.as("Service props from DAO returned")
			.hasSize(2)
			.as("Plain setting returned as-is")
			.containsEntry("la", "tee-da")
			.as("Secure setting returned as digest")
			.hasEntrySatisfying(TEST_SECURE_SETTING, v -> {
				and.then(v)
					.asInstanceOf(STRING)
					.as("Sensitive value has digest prefix")
					.startsWith("{SSHA-256}")
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void integrationConfiguration_mergeServiceProperties_withAccessToken() {
		// GIVEN
		final Long userId = randomLong();
		final Long entityId = randomLong();
		final UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		final CloudIntegrationConfiguration conf1 = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);
		final String clientId = randomString();
		conf1.setServiceProps(Map.of(CloudIntegrationService.OAUTH_CLIENT_ID_SETTING, clientId));

		final CloudIntegrationConfiguration conf2 = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);

		given(integrationDao.get(pk)).willReturn(conf1, conf2);

		given(integrationDao.mergeServiceProperties(eq(pk), any())).willReturn(true);

		final UserStringStringCompositePK accessTokenPk = new UserStringStringCompositePK(userId,
				conf2.systemIdentifier(), clientId);
		given(clientAccessTokenDao.save(any())).willReturn(accessTokenPk);

		// WHEN
		Map<String, Object> props = Map.of(CloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING,
				TEST_ACCESS_TOKEN, CloudIntegrationService.OAUTH_REFRESH_TOKEN_SETTING,
				TEST_REFRESH_TOKEN);
		CloudIntegrationConfiguration result = biz.mergeConfigurationServiceProperties(pk, props,
				CloudIntegrationConfiguration.class);

		// THEN
		then(integrationDao).should().mergeServiceProperties(eq(pk), propsCaptor.capture());
		// @formatter:off
		and.then(propsCaptor.getValue())
			.asInstanceOf(map(String.class, Object.class))
			.as("OAuth tokens merged")
			.hasSize(2)
			.as("Access token saved")
			.containsEntry(CloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING, TEST_ACCESS_TOKEN)
			.as("Refresh token saved")
			.containsEntry(CloudIntegrationService.OAUTH_REFRESH_TOKEN_SETTING, TEST_REFRESH_TOKEN)
			;

		then(clientAccessTokenDao).should().save(clientAccessTokenCaptor.capture());

		and.then(clientAccessTokenCaptor.getValue())
			.as("Token entity ID assigned on save")
			.returns(accessTokenPk, from(ClientAccessTokenEntity::getId))
			.as("Access token as provided from settings")
			.returns(TEST_ACCESS_TOKEN.getBytes(UTF_8), from(ClientAccessTokenEntity::getAccessToken))
			.as("Access token expiration date decoded from JWT")
			.returns(Instant.ofEpochSecond(1741027676L), from(ClientAccessTokenEntity::getAccessTokenExpiresAt))
			.as("Access token issue date not in JWT, defaults to clock time")
			.returns(clock.instant(), from(ClientAccessTokenEntity::getAccessTokenIssuedAt))
			.as("Refresh token as provided from settings")
			.returns(TEST_REFRESH_TOKEN.getBytes(UTF_8), from(ClientAccessTokenEntity::getRefreshToken))
			.as("Refresh token issue date not in JWT, defaults to clock time")
			.returns(clock.instant(), from(ClientAccessTokenEntity::getRefreshTokenIssuedAt))
			;


		and.then(result)
			.as("2nd DAO result returned")
			.isSameAs(conf2)
			;
		// @formatter:on
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Test
	public void fetchIntegrationAccessToken() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final String secret = randomString();
		final CloudIntegrationConfiguration conf = new CloudIntegrationConfiguration(pk, now(),
				randomString(), TEST_SERVICE_ID);
		conf.setServiceProps(Map.of("foo", "bar", TEST_SECURE_SETTING, textEncryptor.encrypt(secret)));
		given(integrationDao.get(pk)).willReturn(conf);

		final Map<String, ?> params = Map.of("code", randomString());
		final Map<String, ?> token = Map.of("token", randomString());
		given(integrationService.fetchAccessToken(any(), eq(params), eq(Locale.FRENCH)))
				.willReturn((Map) token);

		// WHEN
		final Map<String, ?> result = biz.fetchIntegrationAccessToken(pk, params, Locale.FRENCH);

		// THEN
		// @formatter:off
		then(integrationService).should().fetchAccessToken(integrationCaptor.capture(), any(), any());
		and.then(integrationCaptor.getValue().getServiceProps())
			.as("Integration provided to service as it is saved")
			.isEqualTo(conf.getServiceProps())
			.extractingByKey(TEST_SECURE_SETTING, as(STRING))
			.as("Service can decrypt the sensitive value")
			.satisfies(v -> and.then(textEncryptor.decrypt(v)).isEqualTo(secret))
			;

		and.then(result)
			.as("Token of service returned")
			.isSameAs(token)
			;
		// @formatter:on
	}

	@Test
	public void fetchIntegrationAccessToken_unknownIntegration() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		// THEN
		// @formatter:off
		and.thenExceptionOfType(AuthorizationException.class)
			.as("Integration that does not exist is an unknown object")
			.isThrownBy(() -> biz.fetchIntegrationAccessToken(pk, Map.of(), Locale.ENGLISH))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		// @formatter:on
	}

	@Test
	public void fetchIntegrationAccessToken_unknownService() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(integrationDao.get(pk)).willReturn(
				new CloudIntegrationConfiguration(pk, now(), randomString(), randomString()));

		// THEN
		// @formatter:off
		and.thenExceptionOfType(AuthorizationException.class)
			.as("Service that does not exist is an unknown object")
			.isThrownBy(() -> biz.fetchIntegrationAccessToken(pk, Map.of(), Locale.ENGLISH))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		// @formatter:on
	}

	@Test
	public void datumStreamRakeTaskEntity_save_create() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamRakeTaskEntity entity = new CloudDatumStreamRakeTaskEntity(pk, now(),
				randomLong(), BasicClaimableJobState.Unknown, now(), Period.ZERO);

		// save and retrieve
		given(datumStreamRakeTaskDao.save(any(CloudDatumStreamRakeTaskEntity.class))).willReturn(pk);
		given(datumStreamRakeTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		CloudDatumStreamRakeTaskEntityInput input = new CloudDatumStreamRakeTaskEntityInput();
		input.setDatumStreamId(randomLong());
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setOffset(Period.ofDays(1));
		input.setMessage(randomString());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		UserLongCompositePK unassignedPk = UserLongCompositePK.unassignedEntityIdKey(userId);
		CloudDatumStreamRakeTaskEntity result = biz.saveDatumStreamRakeTask(unassignedPk, input);

		// THEN
		// @formatter:off
		then(datumStreamRakeTaskDao).should().save(datumStreamRakeTaskCaptor.capture());

		and.then(datumStreamRakeTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(unassignedPk, from(CloudDatumStreamRakeTaskEntity::getId))
			.as("Datum stream ID from input passed to DAO")
			.returns(input.getDatumStreamId(), from(CloudDatumStreamRakeTaskEntity::getDatumStreamId))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(CloudDatumStreamRakeTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(CloudDatumStreamRakeTaskEntity::getExecuteAt))
			.as("Offset from input passed to DAO")
			.returns(input.getOffset(), from(CloudDatumStreamRakeTaskEntity::getOffset))
			.as("Message from input passed to DAO")
			.returns(input.getMessage(), from(CloudDatumStreamRakeTaskEntity::getMessage))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(CloudDatumStreamRakeTaskEntity::getServiceProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamRakeTaskEntity_save_update() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamRakeTaskEntity entity = new CloudDatumStreamRakeTaskEntity(pk, now(),
				randomLong(), BasicClaimableJobState.Unknown, now(), Period.ZERO);

		// save and retrieve
		given(datumStreamRakeTaskDao.save(any(CloudDatumStreamRakeTaskEntity.class))).willReturn(pk);
		given(datumStreamRakeTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		CloudDatumStreamRakeTaskEntityInput input = new CloudDatumStreamRakeTaskEntityInput();
		input.setDatumStreamId(randomLong());
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setOffset(Period.ofDays(1));
		input.setMessage(randomString());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		CloudDatumStreamRakeTaskEntity result = biz.saveDatumStreamRakeTask(pk, input);

		// THEN
		// @formatter:off
		then(datumStreamRakeTaskDao).should().save(datumStreamRakeTaskCaptor.capture());

		and.then(datumStreamRakeTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(pk, from(CloudDatumStreamRakeTaskEntity::getId))
			.as("Datum stream ID from input passed to DAO")
			.returns(input.getDatumStreamId(), from(CloudDatumStreamRakeTaskEntity::getDatumStreamId))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(CloudDatumStreamRakeTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(CloudDatumStreamRakeTaskEntity::getExecuteAt))
			.as("Offset from input passed to DAO")
			.returns(input.getOffset(), from(CloudDatumStreamRakeTaskEntity::getOffset))
			.as("Message from input passed to DAO")
			.returns(input.getMessage(), from(CloudDatumStreamRakeTaskEntity::getMessage))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(CloudDatumStreamRakeTaskEntity::getServiceProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamRakeTaskEntity_save_invalidState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);

		CloudDatumStreamRakeTaskEntityInput input = new CloudDatumStreamRakeTaskEntityInput();
		input.setExecuteAt(now());
		input.setOffset(Period.ofDays(1));

		// WHEN
		for ( BasicClaimableJobState state : EnumSet.complementOf(EnumSet.of(Queued, Completed)) ) {
			input.setState(state);
			ValidationException ex = catchThrowableOfType(ValidationException.class,
					() -> biz.saveDatumStreamRakeTask(pk, input));

			// THEN
			// @formatter:off
			and.then(ex)
				.as("Validation exception is thrown because not allowed set %s state", state)
				.isNotNull()
				.extracting(e -> e.getErrors().getFieldError("state"))
				.as("Validation is on the state field")
				.isNotNull()
				;
			// @formatter:on
		}
	}

	@Test
	public void datumStreamRakeTaskEntity_save_expectedState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamRakeTaskEntity entity = new CloudDatumStreamRakeTaskEntity(pk, now(),
				randomLong(), BasicClaimableJobState.Unknown, now(), Period.ZERO);

		// save and retrieve
		given(datumStreamRakeTaskDao.updateTaskConfiguration(any(CloudDatumStreamRakeTaskEntity.class),
				eq(Completed))).willReturn(true);
		given(datumStreamRakeTaskDao.get(pk)).willReturn(entity);

		// WHEN
		Map<String, Object> sprops = new LinkedHashMap<>(4);
		sprops.put("foo", "bar");

		CloudDatumStreamRakeTaskEntityInput input = new CloudDatumStreamRakeTaskEntityInput();
		input.setDatumStreamId(randomLong());
		input.setState(Queued);
		input.setExecuteAt(now());
		input.setOffset(Period.ofDays(1));
		input.setMessage(randomString());
		input.setServiceProperties(new LinkedHashMap<>(sprops));
		CloudDatumStreamRakeTaskEntity result = biz.saveDatumStreamRakeTask(pk, input, Completed);

		// THEN
		// @formatter:off
		then(datumStreamRakeTaskDao).should().updateTaskConfiguration(datumStreamRakeTaskCaptor.capture(),
				eq(Completed));

		and.then(datumStreamRakeTaskCaptor.getValue())
			.as("Entity ID on DAO save is argument to service")
			.returns(pk, from(CloudDatumStreamRakeTaskEntity::getId))
			.as("Datum stream ID from input passed to DAO")
			.returns(input.getDatumStreamId(), from(CloudDatumStreamRakeTaskEntity::getDatumStreamId))
			.as("State from input passed to DAO")
			.returns(input.getState(), from(CloudDatumStreamRakeTaskEntity::getState))
			.as("Exec date input passed to DAO")
			.returns(input.getExecuteAt(), from(CloudDatumStreamRakeTaskEntity::getExecuteAt))
			.as("Offset from input passed to DAO")
			.returns(input.getOffset(), from(CloudDatumStreamRakeTaskEntity::getOffset))
			.as("Message from input passed to DAO")
			.returns(input.getMessage(), from(CloudDatumStreamRakeTaskEntity::getMessage))
			.as("Service properties from input passed to DAO")
			.returns(input.getServiceProperties(), from(CloudDatumStreamRakeTaskEntity::getServiceProperties))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamRakeTaskEntity_updateState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamRakeTaskEntity entity = new CloudDatumStreamRakeTaskEntity(pk, now(),
				randomLong(), BasicClaimableJobState.Unknown, now(), Period.ZERO);

		// save and retrieve
		given(datumStreamRakeTaskDao.updateTaskState(pk, Queued)).willReturn(true);
		given(datumStreamRakeTaskDao.get(pk)).willReturn(entity);

		// WHEN
		CloudDatumStreamRakeTaskEntity result = biz.updateDatumStreamRakeTaskState(pk, Queued);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamRakeTaskEntity_updateState_expectedState() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamRakeTaskEntity entity = new CloudDatumStreamRakeTaskEntity(pk, now(),
				randomLong(), BasicClaimableJobState.Unknown, now(), Period.ZERO);

		// save and retrieve
		given(datumStreamRakeTaskDao.updateTaskState(pk, Queued, Completed)).willReturn(true);
		given(datumStreamRakeTaskDao.get(pk)).willReturn(entity);

		// WHEN
		CloudDatumStreamRakeTaskEntity result = biz.updateDatumStreamRakeTaskState(pk, Queued,
				Completed);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamRakeTaskEntity_delete() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CloudDatumStreamRakeTaskEntity entity = new CloudDatumStreamRakeTaskEntity(pk, now(),
				randomLong(), BasicClaimableJobState.Unknown, now(), Period.ZERO);

		given(datumStreamRakeTaskDao.entityKey(pk)).willReturn(entity);

		// WHEN
		biz.deleteDatumStreamRakeTask(pk);

		// THEN
		// @formatter:off
		then(datumStreamRakeTaskDao).should().delete(datumStreamRakeTaskCaptor.capture());

		and.then(datumStreamRakeTaskCaptor.getValue())
			.as("DAO passed entity returned from entityKey()")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamRakeTaskEntity_replace() {
		// GIVEN
		final Long userId = randomLong();
		final Long datumStreamId = randomLong();
		final int taskCount = 3;
		final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		final List<CloudDatumStreamRakeTaskEntityBaseInput> inputs = new ArrayList<>(taskCount);
		final List<CloudDatumStreamRakeTaskEntity> outputs = new ArrayList<>(taskCount);
		for ( int i = 0; i < taskCount; i++ ) {

			var input = new CloudDatumStreamRakeTaskEntityBaseInput();
			input.setState(Queued);
			input.setExecuteAt(now);
			input.setOffset(Period.ofDays(i + 1));
			inputs.add(input);

			outputs.add(new CloudDatumStreamRakeTaskEntity(userId, randomLong(), now(), randomLong(),
					BasicClaimableJobState.Unknown, now(), Period.ZERO));
		}

		// delete for filter
		given(datumStreamRakeTaskDao.delete(any(CloudDatumStreamRakeTaskFilter.class))).willReturn(99);

		// insert for each input
		given(datumStreamRakeTaskDao.save(any(CloudDatumStreamRakeTaskEntity.class)))
				.willReturn(outputs.get(0).getId(), outputs.get(1).getId(), outputs.get(2).getId());

		// fetch saved entities
		given(datumStreamRakeTaskDao.get(any())).willReturn(outputs.get(0), outputs.get(1),
				outputs.get(2));

		// WHEN
		final UserLongCompositePK datumStreamPk = new UserLongCompositePK(userId, datumStreamId);
		List<CloudDatumStreamRakeTaskEntity> result = biz.replaceDatumStreamRakeTasks(datumStreamPk,
				inputs);

		// THEN
		// @formatter:off
		then(datumStreamRakeTaskDao).should().delete(filterCaptor.capture());
		and.then(filterCaptor.getValue())
			.as("Delete filter user ID set")
			.returns(userId, from(CloudDatumStreamRakeTaskFilter::getUserId))
			.as("Delete filter datum stream ID set")
			.returns(datumStreamId, from(CloudDatumStreamRakeTaskFilter::getDatumStreamId))
			;

		then(datumStreamRakeTaskDao).should(times(3)).save(datumStreamRakeTaskCaptor.capture());
		and.then(datumStreamRakeTaskCaptor.getAllValues())
			.as("Saved all 3 inputs")
			.hasSize(3)
			.allSatisfy(e -> {
				and.then(e)
					.as("Datum stream ID populated as biz argument PK")
					.returns(datumStreamId, from(CloudDatumStreamRakeTaskEntity::getDatumStreamId))
					.as("State populated from input")
					.returns(Queued, from(CloudDatumStreamRakeTaskEntity::getState))
					.as("Execute at populated from input")
					.returns(now, from(CloudDatumStreamRakeTaskEntity::getExecuteAt))
					;
			})
			.satisfies(l -> {
				for ( int i = 0, len = l.size(); i < len; i++) {
					and.then(l)
						.element(i)
						.as("Offset populated from input")
						.returns(Period.ofDays(i + 1), from(CloudDatumStreamRakeTaskEntity::getOffset))
						;
				}
			})
			;

		then(datumStreamRakeTaskDao).should(times(3)).get(userLongKeyCaptor.capture());
		and.then(userLongKeyCaptor.getAllValues())
			.as("Fetch entities for PKs returned from DAO")
			.containsExactlyElementsOf(outputs.stream().map(CloudDatumStreamRakeTaskEntity::getId).toList())
			;

		and.then(result)
			.as("Return entities returned from DAO")
			.containsExactlyElementsOf(outputs)
			;
		// @formatter:on
	}

}
