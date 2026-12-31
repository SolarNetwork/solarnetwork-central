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
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.biz.SecretsBiz;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.AssetConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityGroupConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityGroupSettingsDao;
import net.solarnetwork.central.oscp.dao.CapacityOptimizerConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityProviderConfigurationDao;
import net.solarnetwork.central.oscp.dao.FlexibilityProviderDao;
import net.solarnetwork.central.oscp.dao.UserSettingsDao;
import net.solarnetwork.central.oscp.domain.AssetConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityOptimizerConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;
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

}
