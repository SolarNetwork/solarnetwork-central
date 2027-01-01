/* ==================================================================
 * DaoUserOscpBizTests.java - 15/08/2022 10:41:21 am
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

package net.solarnetwork.central.user.oscp.biz.dao;

import static java.time.Instant.now;
import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_CLIENT_ID;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_CLIENT_SECRET;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_TOKEN_URL;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.validation.ObjectError;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.biz.SecretsBiz;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.AssetConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityGroupConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityGroupSettingsDao;
import net.solarnetwork.central.oscp.dao.CapacityOptimizerConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityProviderConfigurationDao;
import net.solarnetwork.central.oscp.dao.ExternalSystemConfigurationDao;
import net.solarnetwork.central.oscp.dao.FlexibilityProviderDao;
import net.solarnetwork.central.oscp.dao.UserSettingsDao;
import net.solarnetwork.central.oscp.domain.AssetConfiguration;
import net.solarnetwork.central.oscp.domain.AuthRoleInfo;
import net.solarnetwork.central.oscp.domain.BaseOscpExternalSystemConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityOptimizerConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;
import net.solarnetwork.central.oscp.util.AuthRoleSecretKeyFormatter;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.oscp.domain.BaseOscpExternalSystemConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityGroupSettingsInput;
import net.solarnetwork.central.user.oscp.domain.CapacityOptimizerConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityProviderConfigurationInput;

/**
 * Test cases for the {@link DaoUserOscpBiz} class.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserOscpBizTests {

	@Mock
	private UserSettingsDao userSettingsDao;

	@Mock
	private FlexibilityProviderDao flexibilityProviderDao;

	@Mock
	private CapacityProviderConfigurationDao capacityProviderDao;

	@Mock
	private CapacityOptimizerConfigurationDao capacityOptimizerDao;

	@Mock
	private CapacityGroupConfigurationDao capacityGroupDao;

	@Mock
	private CapacityGroupSettingsDao capacityGroupSettingsDao;

	@Mock
	private AssetConfigurationDao assetDao;

	@Mock
	private SecretsBiz secretBiz;

	@Captor
	private ArgumentCaptor<CapacityProviderConfiguration> cpConfCaptor;

	@Captor
	private ArgumentCaptor<CapacityOptimizerConfiguration> coConfCaptor;

	private DaoUserOscpBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoUserOscpBiz(userSettingsDao, flexibilityProviderDao, capacityProviderDao,
				capacityOptimizerDao, capacityGroupDao, capacityGroupSettingsDao, assetDao);
		biz.setSecretsBiz(secretBiz);
	}

	@Test
	public void listCapacityProviders() {
		// GIVEN
		final Long userId = randomUUID().getMostSignificantBits();

		final List<CapacityProviderConfiguration> confs = new ArrayList<>();
		given(capacityProviderDao.findAll(userId, null)).willReturn(confs);

		// WHEN
		Collection<CapacityProviderConfiguration> results = biz.capacityProvidersForUser(userId);

		// THEN
		assertThat("DAO results returned", results, is(sameInstance(confs)));
	}

	@Test
	public void listCapacityProviders_oauthSecretRemoved() {
		// GIVEN
		final Long userId = randomUUID().getMostSignificantBits();

		final List<CapacityProviderConfiguration> confs = new ArrayList<>();
		CapacityProviderConfiguration conf = new CapacityProviderConfiguration(userId,
				randomUUID().getMostSignificantBits(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		conf.putServiceProp(OAUTH_CLIENT_SECRET, "secret!");
		confs.add(conf);
		given(capacityProviderDao.findAll(userId, null)).willReturn(confs);

		// WHEN
		Collection<CapacityProviderConfiguration> results = biz.capacityProvidersForUser(userId);

		// THEN
		assertThat("DAO results returned", results, is(sameInstance(confs)));
		assertThat("Secret property removed", conf.getServiceProp(OAUTH_CLIENT_SECRET), is(nullValue()));
	}

	@Test
	public void listCapacityOptimizers() {
		// GIVEN
		final Long userId = randomUUID().getMostSignificantBits();

		final List<CapacityOptimizerConfiguration> confs = new ArrayList<>();
		given(capacityOptimizerDao.findAll(userId, null)).willReturn(confs);

		// WHEN
		Collection<CapacityOptimizerConfiguration> results = biz.capacityOptimizersForUser(userId);

		// THEN
		assertThat("DAO results returned", results, is(sameInstance(confs)));
	}

	@Test
	public void listCapacityOptimizers_oauthSecretRemoved() {
		// GIVEN
		final Long userId = randomUUID().getMostSignificantBits();

		final List<CapacityOptimizerConfiguration> confs = new ArrayList<>();
		CapacityOptimizerConfiguration conf = new CapacityOptimizerConfiguration(userId,
				randomUUID().getMostSignificantBits(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		conf.putServiceProp(OAUTH_CLIENT_SECRET, "secret!");
		confs.add(conf);
		given(capacityOptimizerDao.findAll(userId, null)).willReturn(confs);

		// WHEN
		Collection<CapacityOptimizerConfiguration> results = biz.capacityOptimizersForUser(userId);

		// THEN
		assertThat("DAO results returned", results, is(sameInstance(confs)));
		assertThat("Secret property removed", conf.getServiceProp(OAUTH_CLIENT_SECRET), is(nullValue()));
	}

	@Test
	public void listCapacityGroups() {
		// GIVEN
		final Long userId = randomUUID().getMostSignificantBits();

		final List<CapacityGroupConfiguration> confs = new ArrayList<>();
		given(capacityGroupDao.findAll(userId, null)).willReturn(confs);

		// WHEN
		Collection<CapacityGroupConfiguration> results = biz.capacityGroupsForUser(userId);

		// THEN
		assertThat("DAO results returned", results, is(sameInstance(confs)));
	}

	@Test
	public void listAssets() {
		// GIVEN
		final Long userId = randomUUID().getMostSignificantBits();

		final List<AssetConfiguration> confs = new ArrayList<>();
		given(assetDao.findAll(userId, null)).willReturn(confs);

		// WHEN
		Collection<AssetConfiguration> results = biz.assetsForUser(userId);

		// THEN
		assertThat("DAO results returned", results, is(sameInstance(confs)));
	}

	@Test
	public void createCapacityProvider() {
		// GIVEN
		final Long userId = randomUUID().getMostSignificantBits();

		// create new auth token
		String newToken = randomUUID().toString();
		given(flexibilityProviderDao.createAuthToken(UserLongCompositePK.unassignedEntityIdKey(userId)))
				.willReturn(newToken);
		UserLongCompositePK authId = new UserLongCompositePK(userId,
				randomUUID().getMostSignificantBits());
		given(flexibilityProviderDao.idForToken(newToken, false)).willReturn(authId);

		final CapacityProviderConfiguration entity = new CapacityProviderConfiguration(userId,
				randomUUID().getMostSignificantBits(), now(), randomString(), randomLong(),
				RegistrationStatus.Registered);
		given(capacityProviderDao.create(eq(userId), any())).willReturn(entity.getId());
		given(capacityProviderDao.get(entity.getId())).willReturn(entity);

		// WHEN
		final CapacityProviderConfigurationInput input = new CapacityProviderConfigurationInput();
		input.setBaseUrl(URI.create("http://example.com/oscp/cp/2.0"));
		input.setEnabled(true);
		input.setName("Test CP");
		input.setRegistrationStatus(RegistrationStatus.Pending);

		CapacityProviderConfiguration result = biz.createCapacityProvider(userId, input);

		// THEN
		assertThat("Conf returned from DAO", result, is(sameInstance(entity)));
		assertThat("Token returned", result.getToken(), is(equalTo(newToken)));

		then(capacityProviderDao).should().create(eq(userId), cpConfCaptor.capture());
		CapacityProviderConfiguration saved = cpConfCaptor.getValue();
		assertThat("Saved FP ID", saved.getFlexibilityProviderId(), is(equalTo(authId.getEntityId())));
	}

	@Test
	public void updateCapacityProvider_preserveExistingOauthSecret() {
		// GIVEN
		final Long userId = randomUUID().getMostSignificantBits();
		final Long entityId = randomUUID().getMostSignificantBits();
		final Long fpId = randomUUID().getMostSignificantBits();
		final CapacityProviderConfiguration entity = new CapacityProviderConfiguration(userId, entityId,
				now(), randomString(), randomLong(), RegistrationStatus.Registered);
		entity.setBaseUrl("http://example.com/oscp/cp/2.0");
		entity.setEnabled(true);
		entity.setName("Test CP");
		entity.setRegistrationStatus(RegistrationStatus.Registered);
		entity.setFlexibilityProviderId(fpId);

		entity.putServiceProp(OAUTH_TOKEN_URL, "http://oauth.example.com/token");
		entity.putServiceProp(OAUTH_CLIENT_ID, UUID.randomUUID().toString());

		given(capacityProviderDao.save(any())).willReturn(entity.getId());

		final CapacityProviderConfiguration resultEntity = entity.clone();
		given(capacityProviderDao.get(entity.getId())).willReturn(resultEntity);

		// WHEN
		final String newBaseUrl = "http://example.com/oscp/cp/2.0/updated";
		final CapacityProviderConfigurationInput input = new CapacityProviderConfigurationInput();
		input.setBaseUrl(URI.create(newBaseUrl));
		input.setEnabled(false);
		input.setName("Test CP Updated");
		input.setRegistrationStatus(RegistrationStatus.Failed);
		CapacityProviderConfiguration result = biz.updateCapacityProvider(userId, entityId, input);

		// THEN
		then(secretBiz).shouldHaveNoInteractions();

		then(capacityProviderDao).should().save(cpConfCaptor.capture());
		CapacityProviderConfiguration saved = cpConfCaptor.getValue();
		assertThat("baseUrl updated", saved.getBaseUrl(), is(equalTo(newBaseUrl)));
		assertThat("enabled updated", saved.isEnabled(), is(equalTo(input.isEnabled())));
		assertThat("name updated", saved.getName(), is(equalTo(input.getName())));
		assertThat("registrationStatus updated", saved.getRegistrationStatus(),
				is(equalTo(input.getRegistrationStatus())));
		assertThat("service properties updated", saved.getServiceProps(),
				is(equalTo(input.getServiceProps())));

		assertThat("result from DAO", result, is(sameInstance(resultEntity)));
	}

	private static <T extends BaseOscpExternalSystemConfigurationInput<?>> T withoutRegistrationStatus(
			T input) {
		input.setBaseUrl(URI.create("http://example.com/oscp/2.0"));
		input.setEnabled(true);
		input.setName("Test");
		input.setServiceProps(new HashMap<>(Map.of(OAUTH_TOKEN_URL, "http://oauth.example.com/token",
				OAUTH_CLIENT_ID, "client", OAUTH_CLIENT_SECRET, randomString())));
		return input;
	}

	private CapacityProviderConfiguration newProvider(Long userId, RegistrationStatus status) {
		return new CapacityProviderConfiguration(userId, randomLong(), now(), randomString(),
				randomLong(), status);
	}

	private CapacityOptimizerConfiguration newOptimizer(Long userId, RegistrationStatus status) {
		return new CapacityOptimizerConfiguration(userId, randomLong(), now(), randomString(),
				randomLong(), status);
	}

	private void givenNewToken(Long userId) {
		final String token = randomString();
		given(flexibilityProviderDao.createAuthToken(UserLongCompositePK.unassignedEntityIdKey(userId)))
				.willReturn(token);
		given(flexibilityProviderDao.idForToken(token, false))
				.willReturn(new UserLongCompositePK(userId, randomLong()));
	}

	@Test
	public void createCapacityProvider_withoutRegistrationStatus() {
		// GIVEN
		final Long userId = randomLong();
		givenNewToken(userId);
		final var entity = newProvider(userId, RegistrationStatus.Pending);
		given(capacityProviderDao.create(eq(userId), any())).willReturn(entity.getId());
		given(capacityProviderDao.get(entity.getId())).willReturn(entity);

		// WHEN
		biz.createCapacityProvider(userId,
				withoutRegistrationStatus(new CapacityProviderConfigurationInput()));

		// THEN
		// @formatter:off
		then(capacityProviderDao).should().create(eq(userId), cpConfCaptor.capture());
		and.then(cpConfCaptor.getValue())
			.as("A new provider is pending")
			.returns(RegistrationStatus.Pending, from(CapacityProviderConfiguration::getRegistrationStatus))
			;
		// @formatter:on
	}

	@Test
	public void createCapacityOptimizer_withoutRegistrationStatus() {
		// GIVEN
		final Long userId = randomLong();
		givenNewToken(userId);
		final var entity = newOptimizer(userId, RegistrationStatus.Pending);
		given(capacityOptimizerDao.create(eq(userId), any())).willReturn(entity.getId());
		given(capacityOptimizerDao.get(entity.getId())).willReturn(entity);

		// WHEN
		biz.createCapacityOptimizer(userId,
				withoutRegistrationStatus(new CapacityOptimizerConfigurationInput()));

		// THEN
		// @formatter:off
		then(capacityOptimizerDao).should().create(eq(userId), coConfCaptor.capture());
		and.then(coConfCaptor.getValue())
			.as("A new optimizer is pending")
			.returns(RegistrationStatus.Pending, from(CapacityOptimizerConfiguration::getRegistrationStatus))
			;
		// @formatter:on
	}

	@Test
	public void updateCapacityProvider_withoutRegistrationStatus() {
		// GIVEN
		final Long userId = randomLong();
		final var entity = newProvider(userId, RegistrationStatus.Registered);
		given(capacityProviderDao.get(entity.getId())).willReturn(entity);
		given(capacityProviderDao.save(any())).willReturn(entity.getId());

		// WHEN
		biz.updateCapacityProvider(userId, entity.getEntityId(),
				withoutRegistrationStatus(new CapacityProviderConfigurationInput()));

		// THEN
		// @formatter:off
		then(capacityProviderDao).should().save(cpConfCaptor.capture());
		and.then(cpConfCaptor.getValue())
			.as("Existing status kept")
			.returns(RegistrationStatus.Registered, from(CapacityProviderConfiguration::getRegistrationStatus))
			;
		// @formatter:on
	}

	@Test
	public void updateCapacityOptimizer_withoutRegistrationStatus() {
		// GIVEN
		final Long userId = randomLong();
		final var entity = newOptimizer(userId, RegistrationStatus.Registered);
		given(capacityOptimizerDao.get(entity.getId())).willReturn(entity);
		given(capacityOptimizerDao.save(any())).willReturn(entity.getId());

		// WHEN
		biz.updateCapacityOptimizer(userId, entity.getEntityId(),
				withoutRegistrationStatus(new CapacityOptimizerConfigurationInput()));

		// THEN
		// @formatter:off
		then(capacityOptimizerDao).should().save(coConfCaptor.capture());
		and.then(coConfCaptor.getValue())
			.as("Existing status kept")
			.returns(RegistrationStatus.Registered, from(CapacityOptimizerConfiguration::getRegistrationStatus))
			;
		// @formatter:on
	}

	@Test
	public void updateCapacityProvider_unknown() {
		// GIVEN
		final var input = withoutRegistrationStatus(new CapacityProviderConfigurationInput());
		input.setRegistrationStatus(RegistrationStatus.Pending);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Provider that does not exist denied")
			.isThrownBy(() -> biz.updateCapacityProvider(randomLong(), randomLong(), input))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;

		// THEN
		then(secretBiz).shouldHaveNoInteractions();
		then(capacityProviderDao).should(never()).save(any());
		// @formatter:on
	}

	@Test
	public void updateCapacityOptimizer_unknown() {
		// GIVEN
		final var input = withoutRegistrationStatus(new CapacityOptimizerConfigurationInput());
		input.setRegistrationStatus(RegistrationStatus.Pending);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Optimizer that does not exist denied")
			.isThrownBy(() -> biz.updateCapacityOptimizer(randomLong(), randomLong(), input))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;

		// THEN
		then(secretBiz).shouldHaveNoInteractions();
		then(capacityOptimizerDao).should(never()).save(any());
		// @formatter:on
	}

	@Test
	public void capacityGroupSettings_unknown() {
		// GIVEN
		final var input = new CapacityGroupSettingsInput();
		input.setNodeId(randomLong());

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Settings that do not exist denied")
			.isThrownBy(() -> biz.capacityGroupSettingsForUser(randomLong(), randomLong()))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		thenExceptionOfType(AuthorizationException.class)
			.as("Settings for a group that does not exist denied")
			.isThrownBy(() -> biz.updateCapacityGroupSettings(randomLong(), randomLong(), input))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		then(capacityGroupSettingsDao).should(never()).save(any());
		// @formatter:on
	}

	private static final String BASE_URL = "https://oscp.example.com/2.0";
	private static final String TOKEN_URL = "https://auth.example.com/token";

	/** Get service properties, without the ones given as {@code "-"}. */
	private static Map<String, Object> oauthProps(String tokenUrl, String clientId, Object secret) {
		final Map<String, Object> result = new HashMap<>(4);
		if ( !"-".equals(tokenUrl) ) {
			result.put(OAUTH_TOKEN_URL, tokenUrl);
		}
		if ( !"-".equals(clientId) ) {
			result.put(OAUTH_CLIENT_ID, clientId);
		}
		if ( !"-".equals(secret) ) {
			result.put(OAUTH_CLIENT_SECRET, secret);
		}
		return result;
	}

	private <T extends BaseOscpExternalSystemConfigurationInput<?>> T systemInput(T input,
			String baseUrl, Map<String, Object> serviceProps) {
		input.setName("Test");
		input.setBaseUrl(URI.create(baseUrl));
		input.setServiceProps(serviceProps);
		return input;
	}

	private BaseOscpExternalSystemConfiguration<?> givenSystem(OscpRole role, Long userId,
			Map<String, Object> serviceProps) {
		if ( role == OscpRole.CapacityProvider ) {
			final CapacityProviderConfiguration conf = newProvider(userId,
					RegistrationStatus.Registered);
			conf.setBaseUrl(BASE_URL);
			conf.setServiceProps(serviceProps);
			given(capacityProviderDao.get(conf.getId())).willReturn(conf);
			lenient().when(capacityProviderDao.save(any())).thenReturn(conf.getId());
			return conf;
		}
		final CapacityOptimizerConfiguration conf = newOptimizer(userId, RegistrationStatus.Registered);
		conf.setBaseUrl(BASE_URL);
		conf.setServiceProps(serviceProps);
		given(capacityOptimizerDao.get(conf.getId())).willReturn(conf);
		lenient().when(capacityOptimizerDao.save(any())).thenReturn(conf.getId());
		return conf;
	}

	private void updateSystem(BaseOscpExternalSystemConfiguration<?> conf, String baseUrl,
			Map<String, Object> serviceProps) {
		if ( conf instanceof CapacityProviderConfiguration ) {
			biz.updateCapacityProvider(conf.getUserId(), conf.getEntityId(),
					systemInput(new CapacityProviderConfigurationInput(), baseUrl, serviceProps));
		} else {
			biz.updateCapacityOptimizer(conf.getUserId(), conf.getEntityId(),
					systemInput(new CapacityOptimizerConfigurationInput(), baseUrl, serviceProps));
		}
	}

	private BaseOscpExternalSystemConfiguration<?> savedSystem(OscpRole role) {
		if ( role == OscpRole.CapacityProvider ) {
			then(capacityProviderDao).should().save(cpConfCaptor.capture());
			return cpConfCaptor.getValue();
		}
		then(capacityOptimizerDao).should().save(coConfCaptor.capture());
		return coConfCaptor.getValue();
	}

	private ExternalSystemConfigurationDao<?> systemDao(OscpRole role) {
		return (role == OscpRole.CapacityProvider ? capacityProviderDao : capacityOptimizerDao);
	}

	private static String secretName(OscpRole role, BaseOscpExternalSystemConfiguration<?> conf) {
		return AuthRoleSecretKeyFormatter.INSTANCE.apply(new AuthRoleInfo(conf.getId(), role));
	}

	private void thenNothingSaved() {
		then(secretBiz).shouldHaveNoInteractions();
		then(flexibilityProviderDao).shouldHaveNoInteractions();
		then(capacityProviderDao).should(never()).save(any());
		then(capacityProviderDao).should(never()).create(any(), any());
		then(capacityOptimizerDao).should(never()).save(any());
		then(capacityOptimizerDao).should(never()).create(any(), any());
	}

	/**
	 * The saved secret must not be sent to another server than it was given
	 * for.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|',
			textBlock = """
					CapacityProvider  | https://auth.example.com/token | https://oscp.example.com/2.0 | https://other.example.com/token
					CapacityProvider  | https://auth.example.com/token | https://other.example.com    | https://auth.example.com/token
					CapacityProvider  | -                              | https://oscp.example.com/2.0 | https://other.example.com/token
					CapacityOptimizer | https://auth.example.com/token | https://oscp.example.com/2.0 | https://other.example.com/token
					CapacityOptimizer | https://auth.example.com/token | https://other.example.com    | https://auth.example.com/token
					CapacityOptimizer | -                              | https://oscp.example.com/2.0 | https://other.example.com/token
					""")
	public void updateSystem_otherUrl_withoutSecret(OscpRole role, String existingTokenUrl,
			String baseUrl, String tokenUrl) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(existingTokenUrl, "client", "-"));

		// WHEN, THEN
		// @formatter:off
		thenExceptionOfType(ValidationException.class)
			.as("Secret must be given for another URL")
			.isThrownBy(() -> updateSystem(conf, baseUrl, oauthProps(tokenUrl, "client", "-")))
			.extracting(e -> e.getErrors().getAllErrors(), list(ObjectError.class))
			.singleElement()
			.returns("error.oscp.secret.required", from(ObjectError::getCode))
			.returns(new Object[] { OAUTH_CLIENT_SECRET }, from(ObjectError::getArguments))
			;
		// @formatter:on
		thenNothingSaved();
	}

	@ParameterizedTest
	@EnumSource(value = OscpRole.class, names = { "CapacityProvider", "CapacityOptimizer" })
	public void updateSystem_otherUrl_withSecret(OscpRole role) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(TOKEN_URL, "client", "-"));
		final String tokenUrl = "https://other.example.com/token";
		final Map<String, Object> props = oauthProps(tokenUrl, "client", "new");

		// WHEN
		updateSystem(conf, "https://other.example.com", new HashMap<>(props));

		// THEN
		then(secretBiz).should().putSecret(secretName(role, conf), props);
		// @formatter:off
		and.then(savedSystem(role))
			.as("New URL saved")
			.returns("https://other.example.com", from(BaseOscpExternalSystemConfiguration::getBaseUrl))
			.as("Secret is not in the configuration")
			.returns(oauthProps(tokenUrl, "client", "-"),
					from(BaseOscpExternalSystemConfiguration::getServiceProps))
			;
		// @formatter:on
	}

	/**
	 * A system that registers sets its URL, version, and status, so an update
	 * that does not have them must not remove them.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', nullValues = "-", textBlock = """
			CapacityProvider  | -                         | -   | https://oscp.example.com/2.0 | 2.0
			CapacityProvider  | https://other.example.com | -   | https://other.example.com    | 2.0
			CapacityProvider  | -                         | 3.0 | https://oscp.example.com/2.0 | 3.0
			CapacityOptimizer | -                         | -   | https://oscp.example.com/2.0 | 2.0
			CapacityOptimizer | https://other.example.com | 3.0 | https://other.example.com    | 3.0
			""")
	public void updateSystem_registeredValuesKept(OscpRole role, String baseUrl, String oscpVersion,
			String expectedBaseUrl, String expectedVersion) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(TOKEN_URL, "client", "-"));
		conf.setOscpVersion("2.0");

		final BaseOscpExternalSystemConfigurationInput<?> input = (role == OscpRole.CapacityProvider
				? new CapacityProviderConfigurationInput()
				: new CapacityOptimizerConfigurationInput());
		input.setName("New name");
		input.setBaseUrl(baseUrl != null ? URI.create(baseUrl) : null);
		input.setOscpVersion(oscpVersion);
		// a changed URL needs the secret, or null to remove it
		input.setServiceProps(oauthProps(TOKEN_URL, "client", baseUrl != null ? null : "-"));

		// WHEN
		if ( input instanceof CapacityProviderConfigurationInput provider ) {
			biz.updateCapacityProvider(conf.getUserId(), conf.getEntityId(), provider);
		} else if ( input instanceof CapacityOptimizerConfigurationInput optimizer ) {
			biz.updateCapacityOptimizer(conf.getUserId(), conf.getEntityId(), optimizer);
		}

		// THEN
		// @formatter:off
		and.then(savedSystem(role))
			.as("Given values saved, and others kept")
			.returns("New name", from(BaseOscpExternalSystemConfiguration::getName))
			.returns(expectedBaseUrl, from(BaseOscpExternalSystemConfiguration::getBaseUrl))
			.returns(expectedVersion, from(BaseOscpExternalSystemConfiguration::getOscpVersion))
			.returns(RegistrationStatus.Registered, from(BaseOscpExternalSystemConfiguration::getRegistrationStatus))
			;
		// @formatter:on
		then(systemDao(role)).should(baseUrl != null ? times(1) : never())
				.deleteExternalSystemAuthToken(any());
	}

	/**
	 * The token that a system gave when it registered must not be sent to
	 * another server.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			CapacityProvider  | https://other.example.com    | true
			CapacityProvider  | https://oscp.example.com/3.0 | true
			CapacityProvider  | https://oscp.example.com/2.0 | false
			CapacityOptimizer | https://other.example.com    | true
			CapacityOptimizer | https://oscp.example.com/2.0 | false
			""")
	public void updateSystem_registrationToken(OscpRole role, String baseUrl, boolean removed) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), new HashMap<>());

		// WHEN
		updateSystem(conf, baseUrl, null);

		// THEN
		final var dao = systemDao(role);
		if ( removed ) {
			final InOrder order = inOrder(dao);
			then(dao).should(order).save(any());
			then(dao).should(order).deleteExternalSystemAuthToken(conf.getId());
		} else {
			then(dao).should().save(any());
			then(dao).should(never()).deleteExternalSystemAuthToken(any());
		}
	}

	/**
	 * A change of only the OAuth token URL does not affect the registration.
	 */
	@ParameterizedTest
	@EnumSource(value = OscpRole.class, names = { "CapacityProvider", "CapacityOptimizer" })
	public void updateSystem_otherTokenUrl_registrationTokenKept(OscpRole role) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(TOKEN_URL, "client", "-"));

		// WHEN
		updateSystem(conf, BASE_URL, oauthProps("https://other.example.com/token", "client", "new"));

		// THEN
		then(systemDao(role)).should(never()).deleteExternalSystemAuthToken(any());
	}

	/** An update that fails must not leave the new secret with the old URL. */
	@ParameterizedTest
	@EnumSource(value = OscpRole.class, names = { "CapacityProvider", "CapacityOptimizer" })
	public void updateSystem_failed_secretNotSaved(OscpRole role) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(TOKEN_URL, "client", "-"));
		final var failure = new DuplicateKeyException("URL");
		given(systemDao(role).save(any())).willThrow(failure);

		// WHEN, THEN
		// @formatter:off
		thenExceptionOfType(DuplicateKeyException.class)
			.as("Failure of save thrown")
			.isThrownBy(() -> updateSystem(conf, "https://other.example.com",
					oauthProps(TOKEN_URL, "client", "new")))
			.isSameAs(failure)
			;
		// @formatter:on
		then(secretBiz).shouldHaveNoInteractions();
		then(systemDao(role)).should(never()).deleteExternalSystemAuthToken(any());
	}

	/** An empty secret removes the saved one, and lets the URL be changed. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', nullValues = "null", quoteCharacter = '"', textBlock = """
			CapacityProvider  | https://auth.example.com/token  | null
			CapacityProvider  | https://other.example.com/token | null
			CapacityProvider  | https://other.example.com/token | " "
			CapacityOptimizer | https://other.example.com/token | null
			""")
	public void updateSystem_removeSecret(OscpRole role, String tokenUrl, String secret) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(TOKEN_URL, "client", "-"));

		// WHEN
		updateSystem(conf, BASE_URL, oauthProps(tokenUrl, "client", secret));

		// THEN
		final Map<String, Object> expected = oauthProps(tokenUrl, "client", "-");
		then(secretBiz).should().putSecret(secretName(role, conf), expected);
		// @formatter:off
		and.then(savedSystem(role))
			.as("Secret is not in the configuration")
			.returns(expected, from(BaseOscpExternalSystemConfiguration::getServiceProps))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource(value = OscpRole.class, names = { "CapacityProvider", "CapacityOptimizer" })
	public void updateSystem_sameUrl_withoutSecret(OscpRole role) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(TOKEN_URL, "client", "-"));

		// WHEN
		updateSystem(conf, BASE_URL, oauthProps(TOKEN_URL, "other", "-"));

		// THEN
		then(secretBiz).shouldHaveNoInteractions();
		// @formatter:off
		and.then(savedSystem(role))
			.as("Client ID saved")
			.returns(oauthProps(TOKEN_URL, "other", "-"),
					from(BaseOscpExternalSystemConfiguration::getServiceProps))
			;
		// @formatter:on
	}

	/** Without the other settings the secret would be saved as plain text. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', nullValues = "null", quoteCharacter = '"', textBlock = """
			CapacityProvider  | -                              | -
			CapacityProvider  | https://auth.example.com/token | -
			CapacityProvider  | -                              | client
			CapacityProvider  | null                           | client
			CapacityProvider  | https://auth.example.com/token | " "
			CapacityOptimizer | -                              | -
			CapacityOptimizer | https://auth.example.com/token | -
			""")
	public void saveSystem_secretAlone(OscpRole role, String tokenUrl, String clientId) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(TOKEN_URL, "client", "-"));
		final Map<String, Object> props = oauthProps(tokenUrl, clientId, "secret");

		// WHEN, THEN
		for ( ThrowingCallable save : List.<ThrowingCallable> of(
				() -> updateSystem(conf, BASE_URL, new HashMap<>(props)),
				() -> createSystem(role, conf.getUserId(), new HashMap<>(props))) ) {
			// @formatter:off
			thenExceptionOfType(ValidationException.class)
				.as("Secret needs the other OAuth settings")
				.isThrownBy(save)
				.extracting(e -> e.getErrors().getAllErrors(), list(ObjectError.class))
				.singleElement()
				.returns("error.oscp.oauth.incomplete", from(ObjectError::getCode))
				;
			// @formatter:on
		}
		thenNothingSaved();
	}

	/** OAuth can only work with a token URL that requests can be sent to. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			CapacityProvider  | foo                      | client
			CapacityProvider  | ''                       | client
			CapacityProvider  | https:///token           | client
			CapacityProvider  | https://a b/token        | client
			CapacityProvider  | ftp://auth.example.com   | client
			CapacityProvider  | foo                      | -
			CapacityOptimizer | foo                      | client
			""")
	public void saveSystem_invalidTokenUrl(OscpRole role, String tokenUrl, String clientId) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), oauthProps(TOKEN_URL, "client", "-"));
		final Map<String, Object> props = oauthProps(tokenUrl, clientId, "-");

		// WHEN, THEN
		for ( ThrowingCallable save : List.<ThrowingCallable> of(
				() -> updateSystem(conf, BASE_URL, new HashMap<>(props)),
				() -> createSystem(role, conf.getUserId(), new HashMap<>(props))) ) {
			// @formatter:off
			thenExceptionOfType(ValidationException.class)
				.as("Token URL must be an http or https URL")
				.isThrownBy(save)
				.extracting(e -> e.getErrors().getAllErrors(), list(ObjectError.class))
				.singleElement()
				.returns("error.oscp.oauth.url", from(ObjectError::getCode))
				;
			// @formatter:on
		}
		thenNothingSaved();
	}

	private void createSystem(OscpRole role, Long userId, Map<String, Object> serviceProps) {
		if ( role == OscpRole.CapacityProvider ) {
			biz.createCapacityProvider(userId,
					systemInput(new CapacityProviderConfigurationInput(), BASE_URL, serviceProps));
		} else {
			biz.createCapacityOptimizer(userId,
					systemInput(new CapacityOptimizerConfigurationInput(), BASE_URL, serviceProps));
		}
	}

	/**
	 * The secret must be saved with the name that the system is looked up by,
	 * because a provider and an optimizer can have the same ID.
	 */
	@ParameterizedTest
	@EnumSource(value = OscpRole.class, names = { "CapacityProvider", "CapacityOptimizer" })
	public void createSystem_secretSaved(OscpRole role) {
		// GIVEN
		final Long userId = randomLong();
		givenNewToken(userId);
		final BaseOscpExternalSystemConfiguration<?> conf;
		if ( role == OscpRole.CapacityProvider ) {
			final var provider = newProvider(userId, RegistrationStatus.Pending);
			given(capacityProviderDao.create(eq(userId), any())).willReturn(provider.getId());
			given(capacityProviderDao.get(provider.getId())).willReturn(provider);
			conf = provider;
		} else {
			final var optimizer = newOptimizer(userId, RegistrationStatus.Pending);
			given(capacityOptimizerDao.create(eq(userId), any())).willReturn(optimizer.getId());
			given(capacityOptimizerDao.get(optimizer.getId())).willReturn(optimizer);
			conf = optimizer;
		}
		final Map<String, Object> props = oauthProps(TOKEN_URL, "client", "secret");

		// WHEN
		createSystem(role, userId, new HashMap<>(props));

		// THEN
		then(secretBiz).should().putSecret(AuthRoleSecretKeyFormatter.INSTANCE.apply(conf.getAuthRole()),
				props);
		then(secretBiz).shouldHaveNoMoreInteractions();
	}

	/** The token that the system authenticates with is of no use without it. */
	@ParameterizedTest
	@EnumSource(value = OscpRole.class, names = { "CapacityProvider", "CapacityOptimizer" })
	public void deleteSystem_tokenDeleted(OscpRole role) {
		// GIVEN
		final var conf = givenSystem(role, randomLong(), new HashMap<>());

		// WHEN
		deleteSystem(role, conf.getId());

		// THEN
		final InOrder order = inOrder(systemDao(role), flexibilityProviderDao);
		then(systemDao(role)).should(order).delete(any());
		then(flexibilityProviderDao).should(order).deleteAuthToken(
				new UserLongCompositePK(conf.getUserId(), conf.getFlexibilityProviderId()));
		then(secretBiz).should().deleteSecret(secretName(role, conf));
	}

	@ParameterizedTest
	@EnumSource(value = OscpRole.class, names = { "CapacityProvider", "CapacityOptimizer" })
	public void deleteSystem_unknown(OscpRole role) {
		// WHEN
		deleteSystem(role, new UserLongCompositePK(randomLong(), randomLong()));

		// THEN
		then(flexibilityProviderDao).shouldHaveNoInteractions();
	}

	private void deleteSystem(OscpRole role, UserLongCompositePK id) {
		if ( role == OscpRole.CapacityProvider ) {
			biz.deleteCapacityProvider(id.getUserId(), id.getEntityId());
		} else {
			biz.deleteCapacityOptimizer(id.getUserId(), id.getEntityId());
		}
	}

	/** An empty secret, or empty settings, are the same as none. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', nullValues = "null", textBlock = """
			https://auth.example.com/token | client
			null                           | client
			null                           | null
			""")
	public void createCapacityProvider_emptySecret(String tokenUrl, String clientId) {
		// GIVEN
		final Long userId = randomLong();
		givenNewToken(userId);
		final CapacityProviderConfiguration conf = newProvider(userId, RegistrationStatus.Pending);
		given(capacityProviderDao.create(eq(userId), any())).willReturn(conf.getId());
		given(capacityProviderDao.get(conf.getId())).willReturn(conf);

		// WHEN
		createSystem(OscpRole.CapacityProvider, userId, oauthProps(tokenUrl, clientId, null));

		// THEN
		then(secretBiz).shouldHaveNoInteractions();
		then(capacityProviderDao).should().create(eq(userId), cpConfCaptor.capture());
		// @formatter:off
		and.then(cpConfCaptor.getValue().getServiceProps())
			.as("Empty secret is not saved")
			.isEqualTo(oauthProps(tokenUrl, clientId, "-"))
			;
		// @formatter:on
	}

}
