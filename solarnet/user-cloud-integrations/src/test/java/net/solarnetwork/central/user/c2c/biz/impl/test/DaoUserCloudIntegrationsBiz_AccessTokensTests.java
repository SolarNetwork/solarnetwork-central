/* ==================================================================
 * DaoUserCloudIntegrationsBiz_AccessTokensTests.java - 31/12/2026 2:00:00 pm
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

package net.solarnetwork.central.user.c2c.biz.impl.test;

import static java.time.Instant.EPOCH;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_SECRET_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_REFRESH_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.PASSWORD_SETTING;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import java.time.Clock;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.ObjectError;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.dao.CloudControlConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamFilter;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPollTaskDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamSettingsEntityDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.dao.UserSettingsEntityDao;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.common.dao.ClientAccessTokenDao;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao.MergeMode;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.ClientAccessTokenEntity;
import net.solarnetwork.central.security.PrefixedTextEncryptor;
import net.solarnetwork.central.user.c2c.biz.impl.DaoUserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamMappingConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudIntegrationConfigurationInput;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.settings.SettingSpecifier;
import net.solarnetwork.settings.support.BasicTextFieldSettingSpecifier;

/**
 * Test cases for the saved access tokens of cloud integrations and datum
 * streams in the {@link DaoUserCloudIntegrationsBiz} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserCloudIntegrationsBiz_AccessTokensTests {

	private static final String SERVICE_ID = randomString();
	private static final String OTHER_SERVICE_ID = randomString();
	private static final String DATUM_STREAM_SERVICE_ID = randomString();

	private static final String DEVICE_ID_SETTING = "deviceId";

	private static final Set<String> SECURE_SETTINGS = Set.of(PASSWORD_SETTING,
			OAUTH_CLIENT_SECRET_SETTING, OAUTH_ACCESS_TOKEN_SETTING, OAUTH_REFRESH_TOKEN_SETTING);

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
	private CloudDatumStreamSettingsEntityDao datumStreamSettingsDao;

	@Mock
	private UserSettingsEntityDao userSettingsDao;

	@Mock
	private ClientAccessTokenDao clientAccessTokenDao;

	@Mock
	private CloudIntegrationService integrationService;

	@Mock
	private CloudIntegrationService otherIntegrationService;

	@Mock
	private CloudDatumStreamService datumStreamService;

	@Captor
	private ArgumentCaptor<ClientAccessTokenEntity> accessTokenCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamConfiguration> datumStreamCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamFilter> filterCaptor;

	private final PrefixedTextEncryptor textEncryptor = PrefixedTextEncryptor
			.aesTextEncryptor(randomString(), randomString());

	private UserLongCompositePK pk;
	private DaoUserCloudIntegrationsBiz biz;

	@BeforeEach
	public void setup() {
		pk = new UserLongCompositePK(randomLong(), randomLong());

		final List<SettingSpecifier> settings = SECURE_SETTINGS.stream()
				.<SettingSpecifier> map(key -> new BasicTextFieldSettingSpecifier(key, null, true))
				.toList();
		given(integrationService.getId()).willReturn(SERVICE_ID);
		given(integrationService.getSettingUid()).willReturn(SERVICE_ID);
		given(integrationService.getSettingSpecifiers()).willReturn(settings);
		given(integrationService.datumStreamServices()).willReturn(List.of(datumStreamService));
		given(otherIntegrationService.getId()).willReturn(OTHER_SERVICE_ID);
		given(otherIntegrationService.getSettingUid()).willReturn(OTHER_SERVICE_ID);
		given(datumStreamService.getId()).willReturn(DATUM_STREAM_SERVICE_ID);
		given(datumStreamService.getSettingUid()).willReturn(DATUM_STREAM_SERVICE_ID);
		given(datumStreamService.getSettingSpecifiers()).willReturn(settings);

		// no datum streams use an integration or mapping by default
		lenient().when(datumStreamDao.findFiltered(any()))
				.thenReturn(new BasicFilterResults<>(List.of()));

		biz = new DaoUserCloudIntegrationsBiz(Clock.fixed(EPOCH, UTC), userSettingsDao, integrationDao,
				datumStreamDao, datumStreamSettingsDao, datumStreamMappingDao, datumStreamPropertyDao,
				controlDao, datumStreamPollTaskDao, datumStreamRakeTaskDao, clientAccessTokenDao,
				textEncryptor, Set.of(integrationService, otherIntegrationService));
	}

	/**
	 * Parse settings.
	 *
	 * @param text
	 *        the settings, like {@code key=value;key=value}, where {@code -} is
	 *        {@code null}
	 * @return the settings
	 */
	private static Map<String, Object> settings(@Nullable String text) {
		final Map<String, Object> result = new LinkedHashMap<>();
		if ( text != null ) {
			for ( String pair : text.split(";") ) {
				final String[] kv = pair.split("=");
				result.put(kv[0], "-".equals(kv[1]) ? null : kv[1]);
			}
		}
		return result;
	}

	private Map<String, Object> encrypted(Map<String, Object> settings) {
		final Map<String, Object> result = new LinkedHashMap<>(settings);
		result.replaceAll(
				(k, v) -> v != null && SECURE_SETTINGS.contains(k) ? textEncryptor.encrypt(v.toString())
						: v);
		return result;
	}

	private CloudIntegrationConfiguration integration(Map<String, Object> settings) {
		final var conf = new CloudIntegrationConfiguration(pk, EPOCH, "Test", SERVICE_ID);
		conf.setServiceProps(encrypted(settings));
		return conf;
	}

	/**
	 * Update an integration.
	 *
	 * @param merge
	 *        {@code true} to merge the changes, or {@code false} to replace the
	 *        integration with all its settings
	 * @param serviceIdentifier
	 *        the service identifier to save
	 * @param before
	 *        the existing settings
	 * @param changes
	 *        the changes
	 */
	private void updateIntegration(boolean merge, String serviceIdentifier, Map<String, Object> before,
			Map<String, Object> changes) {
		final Map<String, Object> after = new LinkedHashMap<>(before);
		after.putAll(changes);
		if ( merge ) {
			given(integrationDao.get(pk)).willAnswer(_ -> integration(before));
			given(integrationDao.mergeServiceProperties(any(), any(), any()))
					.willReturn(encrypted(after));
			biz.mergeConfigurationServiceProperties(pk, MergeMode.Simple, changes,
					CloudIntegrationConfiguration.class);
			return;
		}
		after.values().removeIf(v -> v == null);
		given(integrationDao.save(any())).willReturn(pk);
		given(integrationDao.get(pk)).willReturn(integration(before)).willAnswer(_ -> {
			final var saved = new CloudIntegrationConfiguration(pk, EPOCH, "Test", serviceIdentifier);
			saved.setServiceProps(encrypted(after));
			return saved;
		});
		final var input = new CloudIntegrationConfigurationInput();
		input.setName("Test");
		input.setServiceIdentifier(serviceIdentifier);
		final Map<String, Object> props = new LinkedHashMap<>(before);
		props.putAll(changes);
		input.setServiceProperties(props);
		biz.saveConfiguration(pk, input);
	}

	private void thenIntegrationAccessTokensDeleted(boolean deleted) {
		if ( deleted ) {
			then(clientAccessTokenDao).should().deleteForRegistration(pk.getUserId(),
					integration(Map.of()).systemIdentifier());
		} else {
			then(clientAccessTokenDao).shouldHaveNoInteractions();
		}
	}

	private static final String PASSWORD_LOGIN = "oauthClientId=c;oauthClientSecret=s;username=u;password=p";

	@ParameterizedTest
	@CsvSource({ "password=p2,true", "username=u2,true", "oauthClientId=c2,true",
			"oauthClientSecret=s2,true", "password=-,true", "partnerId=1,false", "password=p,false",
			// the login is for the server it was made with, also if the password is given again
			"baseUrl=https://example.com;password=p;oauthClientSecret=s,true",
			"baseUrl=https://example.com;password=-;oauthClientSecret=-,true" })
	public void updateIntegration_password(String changes, boolean deleted) {
		for ( boolean merge : new boolean[] { false, true } ) {
			// GIVEN
			clearInvocations(clientAccessTokenDao);

			// WHEN
			updateIntegration(merge, SERVICE_ID, settings(PASSWORD_LOGIN), settings(changes));

			// THEN
			thenIntegrationAccessTokensDeleted(deleted);
		}
	}

	private static final String REFRESH_TOKEN_LOGIN = "oauthClientId=c;oauthClientSecret=s;oauthAccessToken=a;oauthRefreshToken=r";

	@ParameterizedTest
	@CsvSource({ "oauthClientId=c2,true", "oauthRefreshToken=-,true",
			// the new server gives new tokens, so they can not be asked for
			"baseUrl=https://example.com;oauthClientSecret=s,true",
			"authBaseUrl=https://example.com;oauthClientSecret=s,true",
			// the saved login has the only valid refresh token, and can be used with a new client secret
			"oauthClientSecret=s2,false", "apiKey=1,false" })
	public void updateIntegration_refreshToken(String changes, boolean deleted) {
		// WHEN
		updateIntegration(true, SERVICE_ID, settings(REFRESH_TOKEN_LOGIN), settings(changes));

		// THEN
		thenIntegrationAccessTokensDeleted(deleted);
	}

	@ParameterizedTest
	@CsvSource({ "oauthClientId=c2,true",
			// the refresh token could be in the saved login only, so that must be kept
			"oauthClientSecret=s2,false", "apiKey=1,false" })
	public void updateIntegration_clientOnly(String changes, boolean deleted) {
		// WHEN
		updateIntegration(true, SERVICE_ID, settings("oauthClientId=c;oauthClientSecret=s"),
				settings(changes));

		// THEN
		thenIntegrationAccessTokensDeleted(deleted);
	}

	@Test
	public void updateIntegration_otherService() {
		// WHEN
		updateIntegration(false, OTHER_SERVICE_ID, settings(PASSWORD_LOGIN), settings("partnerId=1"));

		// THEN
		thenIntegrationAccessTokensDeleted(true);
	}

	@ParameterizedTest
	@CsvSource({ "oauthClientId=c2;oauthAccessToken=a2;oauthRefreshToken=r2,c2",
			"baseUrl=https://example.com;oauthClientSecret=s;oauthAccessToken=a2;oauthRefreshToken=r2,c" })
	public void updateIntegration_newTokens(String changes, String clientId) {
		// GIVEN
		lenient().when(clientAccessTokenDao.save(any())).thenReturn(null);

		// WHEN
		updateIntegration(true, SERVICE_ID, settings(REFRESH_TOKEN_LOGIN), settings(changes));

		// THEN
		// @formatter:off
		final var ordered = inOrder(clientAccessTokenDao);
		then(clientAccessTokenDao).should(ordered).deleteForRegistration(pk.getUserId(),
				integration(Map.of()).systemIdentifier());
		then(clientAccessTokenDao).should(ordered).save(accessTokenCaptor.capture());
		and.then(accessTokenCaptor.getValue())
			.as("Tokens saved with the client ID that later requests look for")
			.returns(clientId, from(ClientAccessTokenEntity::getPrincipalName))
			.as("New access token saved")
			.returns("a2", from(ClientAccessTokenEntity::getAccessTokenValue))
			;
		// @formatter:on
	}

	@Test
	public void createIntegration() {
		// GIVEN
		given(integrationDao.save(any())).willReturn(pk);
		given(integrationDao.get(pk)).willReturn(integration(settings(PASSWORD_LOGIN)));

		// WHEN
		final var input = new CloudIntegrationConfigurationInput();
		input.setName("Test");
		input.setServiceIdentifier(SERVICE_ID);
		input.setServiceProperties(settings(PASSWORD_LOGIN));
		biz.saveConfiguration(UserLongCompositePK.unassignedEntityIdKey(pk.getUserId()), input);

		// THEN
		then(clientAccessTokenDao).shouldHaveNoInteractions();
	}

	@Test
	public void deleteIntegration() {
		// GIVEN
		given(integrationDao.entityKey(pk)).willReturn(integration(Map.of()));

		// WHEN
		biz.deleteConfiguration(pk, CloudIntegrationConfiguration.class);

		// THEN
		thenIntegrationAccessTokensDeleted(true);
	}

	private CloudDatumStreamConfiguration datumStream(Map<String, Object> settings) {
		final var conf = new CloudDatumStreamConfiguration(pk, EPOCH, "Test", DATUM_STREAM_SERVICE_ID,
				ObjectDatumKind.Node);
		conf.setServiceProps(encrypted(settings));
		return conf;
	}

	/** Set up a datum stream service whose access tokens are for a device. */
	private void givenDatumStreamServiceWithAccessTokens() {
		given(datumStreamService.accessTokenRegistrationId(any())).willAnswer(invocation -> {
			final CloudDatumStreamConfiguration conf = invocation.getArgument(0);
			return "device-" + conf.serviceProperty(DEVICE_ID_SETTING, String.class);
		});
	}

	@ParameterizedTest
	@CsvSource({ "password=p2,true", "username=u2,true", "deviceId=d2;password=p,true",
			"granularity=1,false" })
	public void updateDatumStream(String changes, boolean deleted) {
		givenDatumStreamServiceWithAccessTokens();
		for ( boolean merge : new boolean[] { false, true } ) {
			// GIVEN
			clearInvocations(clientAccessTokenDao);
			final Map<String, Object> before = settings("deviceId=d;username=u;password=p");
			final Map<String, Object> after = new LinkedHashMap<>(before);
			after.putAll(settings(changes));

			// WHEN
			if ( merge ) {
				given(datumStreamDao.get(pk)).willAnswer(_ -> datumStream(before));
				given(datumStreamDao.mergeServiceProperties(any(), any(), any()))
						.willReturn(encrypted(after));
				biz.mergeConfigurationServiceProperties(pk, MergeMode.Simple, settings(changes),
						CloudDatumStreamConfiguration.class);
			} else {
				given(datumStreamDao.save(any())).willReturn(pk);
				given(datumStreamDao.get(pk)).willReturn(datumStream(before), datumStream(after));
				final var input = new CloudDatumStreamConfigurationInput();
				input.setName("Test");
				input.setServiceIdentifier(DATUM_STREAM_SERVICE_ID);
				input.setKind(ObjectDatumKind.Node);
				input.setServiceProperties(after);
				biz.saveConfiguration(pk, input);
			}

			// THEN
			if ( deleted ) {
				then(clientAccessTokenDao).should().deleteForRegistration(pk.getUserId(), "device-d");
			} else {
				then(clientAccessTokenDao).shouldHaveNoInteractions();
			}
		}
	}

	private static void thenPasswordRequired(@Nullable Throwable thrown) {
		// @formatter:off
		and.then(thrown)
			.as("Refused without the password, because that would be sent to another server")
			.isInstanceOf(ValidationException.class)
			.extracting(t -> ((ValidationException)t).getErrors().getAllErrors(), list(ObjectError.class))
			.extracting(ObjectError::getDefaultMessage)
			.containsExactly("The password setting must be given again, because the server it is sent to is changed.")
			;
		// @formatter:on
	}

	/**
	 * The password of a datum stream is not sent to another server, unless it
	 * is given again.
	 */
	@ParameterizedTest
	@CsvSource(nullValues = "-", textBlock = """
			deviceId=d2,             -,  true
			deviceId=d2;password=p2, p2, false
			deviceId=d2;password=-,  -,  false
			username=u2,             p,  false
			""")
	public void updateDatumStream_password(String changes, @Nullable String password, boolean refused) {
		givenDatumStreamServiceWithAccessTokens();
		for ( boolean merge : new boolean[] { false, true } ) {
			// GIVEN
			clearInvocations(datumStreamDao);
			final Map<String, Object> before = settings("deviceId=d;username=u;password=p");
			final Map<String, Object> given = settings(changes);
			given(datumStreamDao.get(pk)).willAnswer(_ -> datumStream(before));
			lenient().when(datumStreamDao.save(any())).thenReturn(pk);
			lenient().when(datumStreamDao.mergeServiceProperties(any(), any(), any()))
					.thenReturn(Map.of());
			final Map<String, Object> all = new LinkedHashMap<>(before);
			all.remove(PASSWORD_SETTING);
			all.putAll(given);

			// WHEN
			final Throwable thrown = catchThrowable(() -> {
				if ( merge ) {
					biz.mergeConfigurationServiceProperties(pk, MergeMode.Simple, given,
							CloudDatumStreamConfiguration.class);
				} else {
					biz.saveConfiguration(pk, datumStreamInput(null, all));
				}
			});

			// THEN
			if ( refused ) {
				thenPasswordRequired(thrown);
				then(datumStreamDao).should(never()).save(any());
				then(datumStreamDao).should(never()).mergeServiceProperties(any(), any(), any());
				continue;
			}
			and.then(thrown).isNull();
			if ( merge && password != null ) {
				then(datumStreamDao).should(never()).save(any());
			} else {
				then(datumStreamDao).should().save(datumStreamCaptor.capture());
				and.then(password(datumStreamCaptor.getValue()))
						.as("Password kept for the same device, given again, or removed")
						.isEqualTo(password);
			}
		}
	}

	private static CloudDatumStreamConfigurationInput datumStreamInput(@Nullable Long mappingId,
			Map<String, Object> settings) {
		final var input = new CloudDatumStreamConfigurationInput();
		input.setName("Test");
		input.setServiceIdentifier(DATUM_STREAM_SERVICE_ID);
		input.setKind(ObjectDatumKind.Node);
		input.setDatumStreamMappingId(mappingId);
		input.setServiceProperties(settings);
		return input;
	}

	private @Nullable String password(CloudDatumStreamConfiguration conf) {
		final String result = conf.serviceProperty(PASSWORD_SETTING, String.class);
		return (result != null ? textEncryptor.decrypt(result) : null);
	}

	/**
	 * Set up a datum stream service whose access tokens are for a server, that
	 * the mapping decides.
	 *
	 * @param servers
	 *        the server of each mapping, or none for the default one
	 */
	private void givenDatumStreamServiceWithServers(Map<Long, String> servers) {
		given(datumStreamService.accessTokenRegistrationId(any())).willAnswer(invocation -> {
			final CloudDatumStreamConfiguration conf = invocation.getArgument(0);
			return "server-" + servers.get(conf.getDatumStreamMappingId());
		});
	}

	/**
	 * The mapping of a datum stream decides which integration, and so which
	 * server, it uses.
	 */
	@ParameterizedTest
	@CsvSource(nullValues = "-", textBlock = """
			1, -,  -,  true
			1, p2, p2, false
			2, -,  p,  false
			""")
	public void updateDatumStream_otherMapping(Long mappingId, @Nullable String givenPassword,
			@Nullable String password, boolean refused) {
		// GIVEN
		givenDatumStreamServiceWithServers(Map.of(0L, "a", 1L, "b", 2L, "a"));
		final CloudDatumStreamConfiguration existing = datumStream(settings("username=u;password=p"));
		existing.setDatumStreamMappingId(0L);
		given(datumStreamDao.get(pk)).willReturn(existing);
		lenient().when(datumStreamDao.save(any())).thenReturn(pk);

		// WHEN
		final Map<String, Object> settings = settings("username=u");
		if ( givenPassword != null ) {
			settings.put(PASSWORD_SETTING, givenPassword);
		}
		final Throwable thrown = catchThrowable(
				() -> biz.saveConfiguration(pk, datumStreamInput(mappingId, settings)));

		// THEN
		if ( refused ) {
			thenPasswordRequired(thrown);
			then(datumStreamDao).should(never()).save(any());
			return;
		}
		and.then(thrown).isNull();
		// @formatter:off
		then(datumStreamDao).should().save(datumStreamCaptor.capture());
		and.then(password(datumStreamCaptor.getValue()))
			.as("Password kept for the same server only, or given along with the new one")
			.isEqualTo(password)
			;
		// @formatter:on
	}

	/**
	 * Set up a datum stream whose server is another one after a DAO method
	 * saves a configuration.
	 */
	private CloudDatumStreamConfiguration givenDatumStreamOfOtherServerAfterSave(AtomicBoolean saved) {
		given(datumStreamService.accessTokenRegistrationId(any()))
				.willAnswer(_ -> saved.get() ? "server-b" : "server-a");
		final var id = new UserLongCompositePK(pk.getUserId(), randomLong());
		final CloudDatumStreamConfiguration result = datumStream(settings("username=u;password=p"))
				.copyWithId(id);
		given(datumStreamDao.findFiltered(any())).willReturn(new BasicFilterResults<>(List.of(result)));
		return result;
	}

	private void thenPasswordRemovedAndLoginDeleted(CloudDatumStreamConfiguration datumStream) {
		// @formatter:off
		then(datumStreamDao).should().save(datumStreamCaptor.capture());
		and.then(datumStreamCaptor.getValue())
			.as("Datum stream that uses the integration is saved")
			.returns(datumStream.id(), from(CloudDatumStreamConfiguration::id))
			.as("Password removed, so it can not be sent to the new server")
			.returns(settings("username=u"), from(CloudDatumStreamConfiguration::getServiceProps))
			;
		then(clientAccessTokenDao).should().deleteForRegistration(pk.getUserId(), "server-a");
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void updateIntegration_otherUrl_datumStreamPassword(boolean merge) {
		// GIVEN
		final var saved = new AtomicBoolean();
		final CloudDatumStreamConfiguration datumStream = givenDatumStreamOfOtherServerAfterSave(saved);
		if ( merge ) {
			given(integrationDao.get(pk)).willAnswer(_ -> integration(Map.of()));
			given(integrationDao.mergeServiceProperties(any(), any(), any())).willAnswer(_ -> {
				saved.set(true);
				return settings("baseUrl=https://example.com");
			});

			// WHEN
			biz.mergeConfigurationServiceProperties(pk, MergeMode.Simple,
					settings("baseUrl=https://example.com"), CloudIntegrationConfiguration.class);
		} else {
			given(integrationDao.get(pk)).willReturn(integration(Map.of()),
					integration(settings("baseUrl=https://example.com")));
			given(integrationDao.save(any())).willAnswer(_ -> {
				saved.set(true);
				return pk;
			});
			final var input = new CloudIntegrationConfigurationInput();
			input.setName("Test");
			input.setServiceIdentifier(SERVICE_ID);
			input.setServiceProperties(settings("baseUrl=https://example.com"));

			// WHEN
			biz.saveConfiguration(pk, input);
		}

		// THEN
		then(datumStreamDao).should().findFiltered(filterCaptor.capture());
		and.then(filterCaptor.getValue()).as("Datum streams of the integration")
				.returns(pk.getUserId(), from(CloudDatumStreamFilter::getUserId))
				.returns(pk.getEntityId(), from(CloudDatumStreamFilter::getIntegrationId));
		thenPasswordRemovedAndLoginDeleted(datumStream);
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	public void updateMapping_datumStreamPassword(boolean otherIntegration) {
		// GIVEN
		final Long integrationId = randomLong();
		final var existing = new CloudDatumStreamMappingConfiguration(pk, EPOCH, "Test", integrationId);
		given(datumStreamMappingDao.get(pk)).willReturn(existing);
		final var saved = new AtomicBoolean();
		final CloudDatumStreamConfiguration datumStream = (otherIntegration
				? givenDatumStreamOfOtherServerAfterSave(saved)
				: null);
		given(datumStreamMappingDao.save(any())).willAnswer(_ -> {
			saved.set(true);
			return pk;
		});

		final var input = new CloudDatumStreamMappingConfigurationInput();
		input.setName("New name");
		input.setIntegrationId(otherIntegration ? randomLong() : integrationId);

		// WHEN
		biz.saveConfiguration(pk, input);

		// THEN
		if ( datumStream == null ) {
			then(datumStreamDao).shouldHaveNoInteractions();
			return;
		}
		then(datumStreamDao).should().findFiltered(filterCaptor.capture());
		and.then(filterCaptor.getValue()).as("Datum streams of the mapping")
				.returns(pk.getUserId(), from(CloudDatumStreamFilter::getUserId))
				.returns(pk.getEntityId(), from(CloudDatumStreamFilter::getDatumStreamMappingId));
		thenPasswordRemovedAndLoginDeleted(datumStream);
	}

	@Test
	public void deleteDatumStream() {
		// GIVEN
		givenDatumStreamServiceWithAccessTokens();
		given(datumStreamDao.entityKey(pk)).willReturn(datumStream(Map.of()));
		given(datumStreamDao.get(pk)).willReturn(datumStream(settings("deviceId=d;username=u")));

		// WHEN
		biz.deleteConfiguration(pk, CloudDatumStreamConfiguration.class);

		// THEN
		then(datumStreamDao).should().delete(any());
		for ( String registrationId : Arrays.asList("device-d",
				datumStream(Map.of()).systemIdentifier()) ) {
			then(clientAccessTokenDao).should().deleteForRegistration(pk.getUserId(), registrationId);
		}
	}

}
