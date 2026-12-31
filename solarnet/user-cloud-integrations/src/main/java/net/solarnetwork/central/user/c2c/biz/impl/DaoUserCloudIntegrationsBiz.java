/* ==================================================================
 * DaoUserCloudIntegrationsBiz.java - 30/09/2024 11:24:58 am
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

package net.solarnetwork.central.user.c2c.biz.impl;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.Instant.now;
import static java.util.Comparator.comparing;
import static java.util.stream.Collectors.toUnmodifiableMap;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.AUTHORIZATION_BASE_URL_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.BASE_URL_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_ID_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_CLIENT_SECRET_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_REFRESH_TOKEN_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.PASSWORD_SETTING;
import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.USERNAME_SETTING;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.util.CollectionUtils.getMapString;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static net.solarnetwork.util.StringUtils.nonEmptyString;
import static net.solarnetwork.util.StringUtils.sha256MaskedMap;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import com.nimbusds.jwt.JWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.JWTParser;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.c2c.biz.CloudControlService;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.dao.CloudControlConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPollTaskDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPollTaskFilter;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskFilter;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamSettingsEntityDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationsFilter;
import net.solarnetwork.central.c2c.dao.UserSettingsEntityDao;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamSettings;
import net.solarnetwork.central.c2c.domain.CloudControlConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettings;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettingsEntity;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationsConfigurationEntity;
import net.solarnetwork.central.c2c.domain.UserSettingsEntity;
import net.solarnetwork.central.common.dao.ClientAccessTokenDao;
import net.solarnetwork.central.dao.BaseIdentifiableUserModifiableEntity;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao.MergeMode;
import net.solarnetwork.central.dao.UserModifiableEnabledStatusDao;
import net.solarnetwork.central.dao.UserRelatedStdIdentifiableConfigurationEntity;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserIdentifiableSystem;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.domain.UserRelatedCompositeKey;
import net.solarnetwork.central.domain.UserStringStringCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.ClientAccessTokenEntity;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.support.ExceptionUtils;
import net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPollTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPropertyConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityBaseInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudIntegrationsConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.UserSettingsEntityInput;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.dao.FilterableDao;
import net.solarnetwork.dao.GenericDao;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.service.IdentifiableConfiguration;
import net.solarnetwork.service.ServiceConfiguration;
import net.solarnetwork.settings.SettingSpecifierProvider;
import net.solarnetwork.settings.support.SettingUtils;

/**
 * DAO based implementation of {@link UserCloudIntegrationsBiz}.
 *
 * @author matt
 * @version 1.14
 */
public class DaoUserCloudIntegrationsBiz implements UserCloudIntegrationsBiz {

	/** The {@code defaultDatumStreamSettings} default value. */
	public static final CloudDatumStreamSettings DEFAULT_DATUM_STREAM_SETTINGS = new BasicCloudDatumStreamSettings(
			true, false);

	/**
	 * The service properties with a URL that requests to the cloud service,
	 * along with its credentials, are sent to.
	 */
	private static final Set<String> CLOUD_SERVICE_URL_SETTINGS = Set.of(BASE_URL_SETTING,
			AUTHORIZATION_BASE_URL_SETTING);

	/** The sensitive settings that come from logging in to the server. */
	private static final Set<String> OAUTH_TOKEN_SETTINGS = Set.of(OAUTH_ACCESS_TOKEN_SETTING,
			OAUTH_REFRESH_TOKEN_SETTING);

	/** The start of the digest a client gets in place of a sensitive value. */
	private static final String SENSITIVE_VALUE_DIGEST_PREFIX = "{SSHA-256}";

	private final InstantSource clock;
	private final UserSettingsEntityDao userSettingsDao;
	private final CloudIntegrationConfigurationDao integrationDao;
	private final CloudDatumStreamConfigurationDao datumStreamDao;
	private final CloudDatumStreamSettingsEntityDao datumStreamSettingsDao;
	private final CloudDatumStreamMappingConfigurationDao datumStreamMappingDao;
	private final CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao;
	private final CloudControlConfigurationDao controlDao;
	private final CloudDatumStreamPollTaskDao datumStreamPollTaskDao;
	private final CloudDatumStreamRakeTaskDao datumStreamRakeTaskDao;
	private final ClientAccessTokenDao clientAccessTokenDao;
	private final TextEncryptor textEncryptor;
	private final Map<String, CloudIntegrationService> integrationServices;
	private final Map<String, CloudDatumStreamService> datumStreamServices;
	private final Map<String, CloudControlService> controlServices;
	private final Map<String, Set<String>> serviceSecureKeys;

	private @Nullable Validator validator;
	private CloudDatumStreamSettings defaultDatumStreamSettings = DEFAULT_DATUM_STREAM_SETTINGS;

	/**
	 * Constructor.
	 *
	 * @param clock
	 *        the clock
	 * @param userSettingsDao
	 *        the user settings DAO
	 * @param integrationDao
	 *        the configuration DAO
	 * @param datumStreamDao
	 *        the datum stream DAO
	 * @param datumStreamSettingsDao
	 *        the datum stream settings DAO
	 * @param datumStreamMappingDao
	 *        the datum stream mapping DAO
	 * @param datumStreamPropertyDao
	 *        the datum stream property DAO
	 * @param controlDao
	 *        the control DAO
	 * @param datumStreamPollTaskDao
	 *        the datum stream poll task DAO
	 * @param datumStreamRakeTaskDao
	 *        the datum stream rake task DAO
	 * @param clientAccessTokenDao
	 *        the client access token DAO
	 * @param textEncryptor
	 *        the encryptor to handle sensitive properties with
	 * @param integrationServices
	 *        the integration services
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoUserCloudIntegrationsBiz(InstantSource clock, UserSettingsEntityDao userSettingsDao,
			CloudIntegrationConfigurationDao integrationDao,
			CloudDatumStreamConfigurationDao datumStreamDao,
			CloudDatumStreamSettingsEntityDao datumStreamSettingsDao,
			CloudDatumStreamMappingConfigurationDao datumStreamMappingDao,
			CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao,
			CloudControlConfigurationDao controlDao, CloudDatumStreamPollTaskDao datumStreamPollTaskDao,
			CloudDatumStreamRakeTaskDao datumStreamRakeTaskDao,
			ClientAccessTokenDao clientAccessTokenDao, TextEncryptor textEncryptor,
			Collection<CloudIntegrationService> integrationServices) {
		super();
		this.clock = requireNonNullArgument(clock, "clock");
		this.userSettingsDao = requireNonNullArgument(userSettingsDao, "userSettingsDao");
		this.integrationDao = requireNonNullArgument(integrationDao, "integrationDao");
		this.datumStreamDao = requireNonNullArgument(datumStreamDao, "datumStreamDao");
		this.datumStreamSettingsDao = requireNonNullArgument(datumStreamSettingsDao,
				"datumStreamSettingsDao");
		this.datumStreamMappingDao = requireNonNullArgument(datumStreamMappingDao,
				"datumStreamMappingDao");
		this.datumStreamPropertyDao = requireNonNullArgument(datumStreamPropertyDao,
				"datumStreamPropertyDao");
		this.controlDao = requireNonNullArgument(controlDao, "controlDao");
		this.datumStreamPollTaskDao = requireNonNullArgument(datumStreamPollTaskDao,
				"datumStreamPollTaskDao");
		this.datumStreamRakeTaskDao = requireNonNullArgument(datumStreamRakeTaskDao,
				"datumStreamRakeTaskDao");
		this.clientAccessTokenDao = requireNonNullArgument(clientAccessTokenDao, "clientAccessTokenDao");
		this.textEncryptor = requireNonNullArgument(textEncryptor, "textEncryptor");
		this.integrationServices = Collections
				.unmodifiableMap(requireNonNullArgument(integrationServices, "integrationServices")
						.stream().sorted(comparing(CloudIntegrationService::getId))
						.collect(Collectors.toMap(CloudIntegrationService::getId, Function.identity(),
								(l, _) -> l, LinkedHashMap::new)));
		this.datumStreamServices = Collections.unmodifiableMap(integrationServices.stream()
				.flatMap(s -> StreamSupport.stream(s.datumStreamServices().spliterator(), false))
				.sorted(comparing(CloudDatumStreamService::getId))
				.collect(Collectors.toMap(CloudDatumStreamService::getId, Function.identity(),
						(l, _) -> l, LinkedHashMap::new)));
		this.controlServices = Collections.unmodifiableMap(integrationServices.stream()
				.flatMap(s -> StreamSupport.stream(s.controlServices().spliterator(), false))
				.sorted(comparing(CloudControlService::getId))
				.collect(Collectors.toMap(CloudControlService::getId, Function.identity(), (l, _) -> l,
						LinkedHashMap::new)));

		// create a map of all services to their corresponding secure keys
		// we assume here that all integration and datum stream identifiers are globally unique
		this.serviceSecureKeys = Stream
				.of(integrationServices, datumStreamServices.values(), controlServices.values())
				.flatMap(Collection::stream).map(SettingSpecifierProvider.class::cast)
				.collect(toUnmodifiableMap(SettingSpecifierProvider::getSettingUid,
						s -> SettingUtils.secureKeys(s.getSettingSpecifiers())));

	}

	@Override
	public Iterable<CloudIntegrationService> availableIntegrationServices() {
		return integrationServices.values();
	}

	@Override
	public @Nullable CloudIntegrationService integrationService(String identifier) {
		return integrationServices.get(requireNonNullArgument(identifier, "identifier"));
	}

	@Override
	public @Nullable CloudDatumStreamService datumStreamService(String identifier) {
		return datumStreamServices.get(requireNonNullArgument(identifier, "identifier"));
	}

	@Override
	public @Nullable CloudControlService controlService(String identifier) {
		return controlServices.get(requireNonNullArgument(identifier, "identifier"));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable UserSettingsEntity settingsForUser(Long userId) {
		return userSettingsDao.get(requireNonNullArgument(userId, "userId"));
	}

	@Override
	public UserSettingsEntity saveSettings(Long userId, UserSettingsEntityInput input) {
		UserSettingsEntity entity = requireNonNullArgument(input, "input").toEntity(userId, now());
		return requireNonNullObject(userSettingsDao.get(userSettingsDao.save(entity)), entity.getId());
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteSettings(Long userId) {
		UserSettingsEntity key = new UserSettingsEntity(requireNonNullArgument(userId, "userId"), now());
		userSettingsDao.delete(key);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CloudDatumStreamSettings defaultDatumStreamSettings() {
		return defaultDatumStreamSettings;
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> FilterResults<C, K> listConfigurationsForUser(
			Long userId, @Nullable CloudIntegrationsFilter filter, Class<C> configurationClass) {
		requireNonNullArgument(userId, "userId");
		requireNonNullArgument(configurationClass, "configurationClass");
		BasicFilter f = new BasicFilter(filter);
		f.setUserId(userId);
		FilterableDao<C, K, CloudIntegrationsFilter> dao = filterableDao(configurationClass);
		return digestSensitiveInformation(dao.findFiltered(f, f.getSorts(), f.getOffset(), f.getMax()));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> C configurationForId(
			K id, Class<C> configurationClass) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(configurationClass, "configurationClass");
		if ( !id.userIdIsAssigned() ) {
			throw new IllegalArgumentException("The userId must be provided.");
		}

		GenericDao<C, K> dao = genericDao(configurationClass);

		return requireNonNullObject(digestSensitiveInformation(dao.get(id)), id);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public <T extends CloudIntegrationsConfigurationInput<C, K>, C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> C saveConfiguration(
			K id, T input) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(input, "input");
		if ( !id.userIdIsAssigned() ) {
			throw new IllegalArgumentException("The userId must be provided.");
		}

		validateInput(input);

		C config = input.toEntity(id);
		if ( config instanceof CloudDatumStreamConfiguration ds ) {
			// a token is removed when saved by a user without one
			ds.setTokenId(SecurityUtils.currentTokenId());
		}

		// validate a Datum Stream is compatible with its Integration
		if ( config instanceof CloudDatumStreamConfiguration ds
				&& ds.getDatumStreamMappingId() != null ) {

			final CloudIntegrationConfiguration integration = integrationDao
					.integrationForDatumStreamMapping(
							new UserLongCompositePK(ds.getUserId(), ds.getDatumStreamMappingId()));
			if ( integration != null ) {
				CloudIntegrationService intService = integrationService(
						integration.getServiceIdentifier());
				if ( intService == null ) {
					throw new IllegalArgumentException("Cloud Integration service [%s] is not available."
							.formatted(integration.getServiceIdentifier()));
				}
				boolean supported = false;
				for ( CloudDatumStreamService dsService : intService.datumStreamServices() ) {
					if ( ds.getServiceIdentifier().equals(dsService.getId()) ) {
						supported = true;
						break;
					}
				}
				if ( !supported ) {
					throw new IllegalArgumentException(
							"Cloud Integration service [%s] does not support Cloud Datum Stream service [%s]."
									.formatted(intService.getId(), ds.getServiceIdentifier()));
				}
			}
		}

		@SuppressWarnings("unchecked")
		GenericDao<C, K> dao = genericDao((Class<C>) config.getClass());

		final Object configObject = config;
		final Object existing = (id.allKeyComponentsAreAssigned()
				&& (configObject instanceof IdentifiableConfiguration
						|| configObject instanceof CloudDatumStreamMappingConfiguration) ? dao.get(id)
								: null);

		// find the existing sensitive properties to keep
		final Map<String, Object> keptSensitiveProps = resolveSensitiveProperties(config, existing);

		// handle OAuth raw token values
		Map<String, Object> oauthTokenProperties = null;
		if ( config instanceof CloudIntegrationConfiguration integration
				&& integration.hasServiceProperty(OAUTH_CLIENT_ID_SETTING)
				&& integration.hasServiceProperty(OAUTH_ACCESS_TOKEN_SETTING)
				&& integration.hasServiceProperty(OAUTH_REFRESH_TOKEN_SETTING) ) {
			oauthTokenProperties = new HashMap<>(integration.getServiceProps());
		}

		// make sensitive properties
		config.maskSensitiveInformation(serviceSecureKeys::get, textEncryptor);

		// add after masking, as these are encrypted already
		addServiceProperties(config, keptSensitiveProps);

		final List<DatumStreamLogin> datumStreamLogins = datumStreamLoginsForChange(existing, config);

		K updatedId = requireNonNullObject(dao.save(config), id);
		C result = dao.get(updatedId);

		deleteOutdatedAccessTokens(existing, result);
		removeOutdatedDatumStreamLogins(datumStreamLogins);

		if ( result instanceof UserIdentifiableSystem uis ) {
			saveOAuthTokens(uis, oauthTokenProperties);
		}

		return requireNonNullObject(digestSensitiveInformation(result), updatedId);
	}

	/**
	 * Resolve the sensitive service properties of a configuration to save.
	 *
	 * <p>
	 * Clients never get sensitive values, only a digest of them. So if an
	 * existing configuration is updated, the sensitive properties that are not
	 * given, or given as a digest, must keep the values they have, as long as
	 * the service stays the same. A digest is never saved as the value.
	 * Sensitive properties given as {@code null} or a blank value are removed.
	 * </p>
	 *
	 * <p>
	 * If the change causes them to be sent to another server, then they must be
	 * given again.
	 * </p>
	 *
	 * @param config
	 *        the configuration to save; digests and blank sensitive values are
	 *        removed from its service properties
	 * @param existingConfig
	 *        the existing configuration, or {@code null} if there is none
	 * @return the existing sensitive properties to keep, with their encrypted
	 *         values; never {@code null}
	 * @throws ValidationException
	 *         if the sensitive properties must be given again, and are not
	 */
	private Map<String, Object> resolveSensitiveProperties(Object config,
			@Nullable Object existingConfig) {
		if ( !(config instanceof BaseIdentifiableUserModifiableEntity<?, ?> conf)
				|| conf.getServiceIdentifier() == null ) {
			return Map.of();
		}
		final Set<String> secureKeys = serviceSecureKeys.get(conf.getServiceIdentifier());
		if ( secureKeys == null || secureKeys.isEmpty() ) {
			return Map.of();
		}

		final Map<String, Object> props = withoutSensitiveDigests(conf.getServiceProps(), secureKeys);

		final Map<String, Object> result = new LinkedHashMap<>(secureKeys.size());
		if ( existingConfig instanceof BaseIdentifiableUserModifiableEntity<?, ?> existing
				&& existing.getServiceProps() != null
				&& conf.getServiceIdentifier().equals(existing.getServiceIdentifier()) ) {
			if ( serverChanged(existing, config) ) {
				requireSensitiveProperties(existing, props, secureKeys);
			} else {
				for ( Entry<String, Object> e : existing.getServiceProps().entrySet() ) {
					if ( e.getValue() != null && secureKeys.contains(e.getKey())
							&& !props.containsKey(e.getKey()) ) {
						result.put(e.getKey(), e.getValue());
					}
				}
			}
		}

		if ( conf.getServiceProps() != null ) {
			props.entrySet().removeIf(e -> secureKeys.contains(e.getKey())
					&& (e.getValue() == null || e.getValue().toString().isBlank()));
			conf.setServiceProps(props);
		}

		return result;
	}

	/**
	 * Test if a URL that requests to the cloud service are sent to is changed.
	 *
	 * <p>
	 * The saved credentials must not be used after such a change, unless they
	 * are given again: otherwise anyone who can change the integration could
	 * have credentials they do not know sent to a server of their own.
	 * </p>
	 *
	 * @param existing
	 *        the existing service properties
	 * @param updated
	 *        the service properties after the change
	 * @return {@code true} if a URL is changed
	 */
	private static boolean cloudServiceUrlChanged(Map<String, ?> existing, Map<String, ?> updated) {
		for ( String key : CLOUD_SERVICE_URL_SETTINGS ) {
			if ( !Objects.equals(nonEmptyString(getMapString(key, existing)),
					nonEmptyString(getMapString(key, updated))) ) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Test if a change of a configuration causes its sensitive properties to be
	 * sent to another server.
	 *
	 * @param existingConfig
	 *        the existing configuration
	 * @param updatedConfig
	 *        the configuration after the change
	 * @return {@code true} if the sensitive properties are sent to another
	 *         server
	 */
	private boolean serverChanged(@Nullable Object existingConfig, @Nullable Object updatedConfig) {
		if ( existingConfig instanceof CloudIntegrationConfiguration existing
				&& updatedConfig instanceof CloudIntegrationConfiguration updated ) {
			return cloudServiceUrlChanged(
					Objects.requireNonNullElseGet(existing.getServiceProps(), Map::of),
					Objects.requireNonNullElseGet(updated.getServiceProps(), Map::of));
		} else if ( existingConfig instanceof CloudDatumStreamConfiguration existing
				&& updatedConfig instanceof CloudDatumStreamConfiguration updated ) {
			return !Objects.equals(accessTokenRegistrationId(existing),
					accessTokenRegistrationId(updated));
		}
		return false;
	}

	/**
	 * Verify that the sensitive properties of a configuration are given again,
	 * for a change that causes them to be sent to another server.
	 *
	 * <p>
	 * A sensitive property that is given as {@code null} is fine, as then it is
	 * removed. The OAuth tokens are not required, because they come from the
	 * server: new ones are only available after the change.
	 * </p>
	 *
	 * @param existing
	 *        the existing configuration
	 * @param givenProperties
	 *        the given service properties, without digests
	 * @param secureKeys
	 *        the keys of the sensitive properties
	 * @throws ValidationException
	 *         if a sensitive property is not given
	 */
	private static void requireSensitiveProperties(BaseIdentifiableUserModifiableEntity<?, ?> existing,
			Map<String, Object> givenProperties, Set<String> secureKeys) {
		final Map<String, Object> existingProps = existing.getServiceProps();
		if ( existingProps == null ) {
			return;
		}
		final Errors errors = new BindException(existing, "configuration");
		for ( String key : new TreeSet<>(secureKeys) ) {
			if ( !OAUTH_TOKEN_SETTINGS.contains(key) && !givenProperties.containsKey(key)
					&& nonEmptyString(getMapString(key, existingProps)) != null ) {
				errors.reject("error.c2c.secret.required", new Object[] { key },
						"The %s setting must be given again, because the server it is sent to is changed."
								.formatted(key));
			}
		}
		if ( errors.hasErrors() ) {
			throw new ValidationException(errors);
		}
	}

	/**
	 * Get a copy of a configuration that has its own server, with service
	 * properties merged into the existing ones.
	 *
	 * <p>
	 * Properties given as {@code null} are ignored, like the DAO does.
	 * </p>
	 *
	 * @param config
	 *        the configuration
	 * @param properties
	 *        the service properties to merge
	 * @return the copy, or {@code null} if {@code config} is not an integration
	 *         or datum stream
	 */
	private static @Nullable BaseIdentifiableUserModifiableEntity<?, ?> copyWithServiceProperties(
			Object config, Map<String, Object> properties) {
		final BaseIdentifiableUserModifiableEntity<?, ?> result = switch (config) {
			case CloudIntegrationConfiguration c -> c.copyWithId(c.id());
			case CloudDatumStreamConfiguration c -> c.copyWithId(c.id());
			default -> null;
		};
		if ( result != null ) {
			final Map<String, Object> props = new LinkedHashMap<>(
					Objects.requireNonNullElseGet(result.getServiceProps(), Map::of));
			for ( Entry<String, Object> e : properties.entrySet() ) {
				if ( e.getValue() != null ) {
					props.put(e.getKey(), e.getValue());
				}
			}
			result.setServiceProps(props);
		}
		return result;
	}

	/**
	 * Remove sensitive properties from a saved configuration.
	 *
	 * <p>
	 * They are removed from the saved configuration, because a merge of service
	 * properties can only add or replace properties.
	 * </p>
	 *
	 * @param config
	 *        the existing configuration
	 * @param keysToRemove
	 *        the keys of the sensitive properties to remove
	 */
	private void removeSavedServiceProperties(Object config, Set<String> keysToRemove) {
		final BaseIdentifiableUserModifiableEntity<?, ?> update = copyWithServiceProperties(config,
				Map.of());
		if ( update == null || update.getServiceProps() == null
				|| Collections.disjoint(update.getServiceProps().keySet(), keysToRemove) ) {
			return;
		}
		final Map<String, Object> keptProps = new LinkedHashMap<>(update.getServiceProps());
		keptProps.keySet().removeAll(keysToRemove);
		update.setServiceProps(keptProps);
		update.setModified(clock.instant());
		if ( update instanceof CloudIntegrationConfiguration integration ) {
			integrationDao.save(integration);
		} else if ( update instanceof CloudDatumStreamConfiguration datumStream ) {
			datumStreamDao.save(datumStream);
		}
	}

	/**
	 * A datum stream that has sensitive properties of its own.
	 *
	 * @param datumStream
	 *        the datum stream
	 * @param registrationId
	 *        the ID its access tokens are saved with, which depends on the
	 *        server they are for
	 */
	private record DatumStreamLogin(CloudDatumStreamConfiguration datumStream,
			@Nullable String registrationId) {
	}

	/**
	 * Get the datum streams with sensitive properties of their own, that a
	 * change of an integration or a mapping can cause to use another server.
	 *
	 * <p>
	 * This must be called before the change is saved.
	 * </p>
	 *
	 * @param existingConfig
	 *        the existing configuration, or {@code null} if there is none
	 * @param updatedConfig
	 *        the configuration after the change
	 * @return the datum streams to pass to
	 *         {@link #removeOutdatedDatumStreamLogins(List)} after the change;
	 *         never {@code null}
	 */
	private List<DatumStreamLogin> datumStreamLoginsForChange(@Nullable Object existingConfig,
			@Nullable Object updatedConfig) {
		final var filter = new BasicFilter();
		if ( existingConfig instanceof CloudIntegrationConfiguration existing
				&& serverChanged(existing, updatedConfig) ) {
			filter.setUserId(existing.getUserId());
			filter.setIntegrationId(existing.getConfigId());
		} else if ( existingConfig instanceof CloudDatumStreamMappingConfiguration existing
				&& updatedConfig instanceof CloudDatumStreamMappingConfiguration updated
				&& !Objects.equals(existing.getIntegrationId(), updated.getIntegrationId()) ) {
			filter.setUserId(existing.getUserId());
			filter.setDatumStreamMappingId(existing.getConfigId());
		} else {
			return List.of();
		}
		final List<DatumStreamLogin> result = new ArrayList<>();
		for ( CloudDatumStreamConfiguration datumStream : datumStreamDao.findFiltered(filter) ) {
			final Set<String> secureKeys = serviceSecureKeys.get(datumStream.getServiceIdentifier());
			if ( secureKeys != null && !secureKeys.isEmpty() ) {
				result.add(new DatumStreamLogin(datumStream, accessTokenRegistrationId(datumStream)));
			}
		}
		return result;
	}

	/**
	 * Remove the sensitive properties and saved access tokens of datum streams
	 * that use another server after a change of their integration or mapping.
	 *
	 * @param logins
	 *        the datum streams, from before the change
	 */
	private void removeOutdatedDatumStreamLogins(List<DatumStreamLogin> logins) {
		for ( DatumStreamLogin login : logins ) {
			final CloudDatumStreamConfiguration datumStream = login.datumStream();
			final String registrationId = login.registrationId();
			if ( Objects.equals(registrationId, accessTokenRegistrationId(datumStream)) ) {
				continue;
			}
			removeSavedServiceProperties(datumStream,
					serviceSecureKeys.getOrDefault(datumStream.getServiceIdentifier(), Set.of()));
			if ( registrationId != null ) {
				clientAccessTokenDao.deleteForRegistration(datumStream.getUserId(), registrationId);
			}
		}
	}

	/**
	 * The settings an integration logs in to its cloud service with.
	 */
	private record IntegrationCredentials(@Nullable String serviceIdentifier, @Nullable String clientId,
			@Nullable String clientSecret, @Nullable String username, @Nullable String password,
			@Nullable String refreshToken) {

		private static IntegrationCredentials forProperties(@Nullable String serviceIdentifier,
				Map<String, ?> props) {
			return new IntegrationCredentials(serviceIdentifier,
					nonEmptyString(getMapString(OAUTH_CLIENT_ID_SETTING, props)),
					nonEmptyString(getMapString(OAUTH_CLIENT_SECRET_SETTING, props)),
					nonEmptyString(getMapString(USERNAME_SETTING, props)),
					nonEmptyString(getMapString(PASSWORD_SETTING, props)),
					nonEmptyString(getMapString(OAUTH_REFRESH_TOKEN_SETTING, props)));
		}

		/**
		 * Test if a username and password are used to log in.
		 *
		 * @return {@code true} if a new login is possible at any time
		 */
		private boolean passwordLogin() {
			return username != null && password != null;
		}

		/**
		 * Get the name access tokens are saved with.
		 *
		 * <p>
		 * This must match the name {@code OAuth2Utils} uses to authorize
		 * requests of an integration.
		 * </p>
		 *
		 * @return the name
		 */
		private @Nullable String principalName() {
			return (passwordLogin() ? username : clientId);
		}

		/**
		 * Test if access tokens that were saved with these credentials must not
		 * be used with other credentials.
		 *
		 * <p>
		 * Without a username and password, the saved access token can have a
		 * refresh token that a person had to authorize, and that is the only
		 * way to log in. It can be used with a new client secret, so it is kept
		 * then.
		 * </p>
		 *
		 * @param updated
		 *        the credentials that replace these
		 * @return {@code true} if the access tokens are outdated
		 */
		private boolean accessTokensOutdatedBy(IntegrationCredentials updated) {
			if ( !Objects.equals(serviceIdentifier, updated.serviceIdentifier)
					|| !Objects.equals(principalName(), updated.principalName())
					|| (refreshToken != null && updated.refreshToken == null) ) {
				return true;
			}
			return passwordLogin() && (!Objects.equals(clientId, updated.clientId)
					|| !Objects.equals(clientSecret, updated.clientSecret)
					|| !Objects.equals(password, updated.password));
		}

	}

	private Map<String, ?> decryptedServiceProperties(BaseIdentifiableUserModifiableEntity<?, ?> conf) {
		final Set<String> secureKeys = (conf.getServiceIdentifier() != null
				? serviceSecureKeys.get(conf.getServiceIdentifier())
				: null);
		final Map<String, Object> result = SecurityUtils.decryptedMap(conf.getServiceProps(), secureKeys,
				textEncryptor);
		return (result != null ? result : Map.of());
	}

	/**
	 * Delete the saved access tokens of a configuration, if its credentials
	 * have changed.
	 *
	 * @param existingConfig
	 *        the configuration before the change, or {@code null} if there was
	 *        none
	 * @param updatedConfig
	 *        the configuration after the change
	 */
	private void deleteOutdatedAccessTokens(@Nullable Object existingConfig,
			@Nullable Object updatedConfig) {
		if ( existingConfig instanceof CloudIntegrationConfiguration existing
				&& updatedConfig instanceof CloudIntegrationConfiguration updated ) {
			final Map<String, ?> before = decryptedServiceProperties(existing);
			final Map<String, ?> after = decryptedServiceProperties(updated);
			if ( cloudServiceUrlChanged(before, after)
					|| IntegrationCredentials.forProperties(existing.getServiceIdentifier(), before)
							.accessTokensOutdatedBy(IntegrationCredentials
									.forProperties(updated.getServiceIdentifier(), after)) ) {
				deleteAccessTokens(existing);
			}
		} else if ( existingConfig instanceof CloudDatumStreamConfiguration existing
				&& updatedConfig instanceof CloudDatumStreamConfiguration updated ) {
			final String registrationId = accessTokenRegistrationId(existing);
			if ( registrationId == null ) {
				return;
			}
			final Map<String, ?> before = decryptedServiceProperties(existing);
			final Map<String, ?> after = decryptedServiceProperties(updated);
			if ( !registrationId.equals(accessTokenRegistrationId(updated))
					|| !Objects.equals(before.get(USERNAME_SETTING), after.get(USERNAME_SETTING))
					|| !Objects.equals(before.get(PASSWORD_SETTING), after.get(PASSWORD_SETTING)) ) {
				clientAccessTokenDao.deleteForRegistration(existing.getUserId(), registrationId);
			}
		}
	}

	/**
	 * Delete all saved access tokens of a configuration.
	 *
	 * @param config
	 *        the configuration
	 */
	private void deleteAccessTokens(@Nullable Object config) {
		if ( config instanceof UserIdentifiableSystem system ) {
			clientAccessTokenDao.deleteForRegistration(system.getUserId(), system.systemIdentifier());
		}
		if ( config instanceof CloudDatumStreamConfiguration datumStream ) {
			final String registrationId = accessTokenRegistrationId(datumStream);
			if ( registrationId != null ) {
				clientAccessTokenDao.deleteForRegistration(datumStream.getUserId(), registrationId);
			}
		}
	}

	private @Nullable String accessTokenRegistrationId(CloudDatumStreamConfiguration datumStream) {
		final CloudDatumStreamService service = datumStreamServices
				.get(datumStream.getServiceIdentifier());
		return (service != null ? service.accessTokenRegistrationId(datumStream) : null);
	}

	private static void addServiceProperties(Object config, Map<String, Object> serviceProperties) {
		if ( serviceProperties.isEmpty()
				|| !(config instanceof BaseIdentifiableUserModifiableEntity<?, ?> conf) ) {
			return;
		}
		final Map<String, Object> props = new LinkedHashMap<>();
		if ( conf.getServiceProps() != null ) {
			props.putAll(conf.getServiceProps());
		}
		props.putAll(serviceProperties);
		conf.setServiceProps(props);
	}

	/**
	 * Get a copy of service properties without the sensitive ones whose value
	 * is a digest.
	 *
	 * @param serviceProperties
	 *        the service properties
	 * @param secureKeys
	 *        the keys of the sensitive properties
	 * @return the copy; never {@code null}
	 */
	private static Map<String, Object> withoutSensitiveDigests(
			@Nullable Map<String, Object> serviceProperties, @Nullable Set<String> secureKeys) {
		if ( serviceProperties == null ) {
			return new LinkedHashMap<>();
		}
		final Map<String, Object> result = new LinkedHashMap<>(serviceProperties);
		if ( secureKeys != null ) {
			result.entrySet().removeIf(e -> secureKeys.contains(e.getKey())
					&& e.getValue() instanceof String s && s.startsWith(SENSITIVE_VALUE_DIGEST_PREFIX));
		}
		return result;
	}

	private void saveOAuthTokens(@Nullable UserIdentifiableSystem config,
			@Nullable Map<String, ?> oauthTokenProperties) {
		if ( config == null ) {
			return;
		}
		final String clientId = getMapString(OAUTH_CLIENT_ID_SETTING, oauthTokenProperties);
		final String accessTokenValue = getMapString(OAUTH_ACCESS_TOKEN_SETTING, oauthTokenProperties);
		final String refreshTokenValue = getMapString(OAUTH_REFRESH_TOKEN_SETTING, oauthTokenProperties);
		if ( clientId == null || accessTokenValue == null || refreshTokenValue == null ) {
			return;
		}

		// try to extract expiration date from JWT
		Instant accessTokenIssuedAt = null;
		Instant accessTokenExpiresAt = null;
		try {
			JWT jwt = JWTParser.parse(accessTokenValue);
			JWTClaimsSet claims = jwt.getJWTClaimsSet();
			if ( claims != null ) {
				Date exp = claims.getExpirationTime();
				if ( exp != null ) {
					accessTokenExpiresAt = exp.toInstant();
				}
				Date iat = claims.getIssueTime();
				if ( iat != null ) {
					accessTokenIssuedAt = iat.toInstant();
				}
			}
		} catch ( Exception e ) {
			// assume not a JWT, so abort as we have no
		}
		if ( accessTokenIssuedAt == null ) {
			accessTokenIssuedAt = clock.instant();
		}
		if ( accessTokenExpiresAt == null ) {
			accessTokenExpiresAt = accessTokenIssuedAt;
		}

		// try to extract issue date from JWT
		Instant refreshTokenIssuedAt = null;
		try {
			JWT jwt = JWTParser.parse(refreshTokenValue);
			JWTClaimsSet claims = jwt.getJWTClaimsSet();
			if ( claims != null ) {
				Date iat = claims.getIssueTime();
				if ( iat != null ) {
					refreshTokenIssuedAt = iat.toInstant();
				}
			}
		} catch ( Exception e ) {
			// assume not a JWT, so abort as we have no
		}
		if ( refreshTokenIssuedAt == null ) {
			refreshTokenIssuedAt = clock.instant();
		}

		var tokenId = new UserStringStringCompositePK(config.getUserId(), config.systemIdentifier(),
				clientId);
		var registration = new ClientAccessTokenEntity(tokenId, clock.instant(), "Bearer",
				accessTokenValue.getBytes(UTF_8), accessTokenIssuedAt, accessTokenExpiresAt);
		registration.setRefreshToken(refreshTokenValue.getBytes(UTF_8));
		registration.setRefreshTokenIssuedAt(refreshTokenIssuedAt);
		clientAccessTokenDao.save(registration);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> C mergeConfigurationServiceProperties(
			K id, Map<String, ?> serviceProperties, Class<C> configurationClass) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(serviceProperties, "serviceProperties");
		if ( !id.userIdIsAssigned() ) {
			throw new IllegalArgumentException("The userId must be provided.");
		}

		// currently the only configuration this is supported on is Integration
		if ( !CloudIntegrationConfiguration.class.isAssignableFrom(configurationClass) ) {
			throw new UnsupportedOperationException(
					"Configuration class %s is not supported".formatted(configurationClass.getName()));
		}

		CloudIntegrationConfiguration config = requireNonNullObject(
				integrationDao.get((UserLongCompositePK) id), id);

		// handle OAuth raw token values
		Map<String, Object> oauthTokenProperties = null;
		if ( serviceProperties.get(OAUTH_ACCESS_TOKEN_SETTING) != null
				&& serviceProperties.get(OAUTH_REFRESH_TOKEN_SETTING) != null ) {
			oauthTokenProperties = new LinkedHashMap<>(serviceProperties);
			if ( config.hasServiceProperty(OAUTH_CLIENT_ID_SETTING, String.class) ) {
				oauthTokenProperties.put(OAUTH_CLIENT_ID_SETTING,
						config.serviceProp(OAUTH_CLIENT_ID_SETTING, String.class));
			}
		}

		if ( config.getServiceProps() == null ) {
			config.setServiceProps(new LinkedHashMap<>(serviceProperties));
		} else {
			var props = new LinkedHashMap<>(config.getServiceProps());
			props.putAll(serviceProperties);
			config.setServiceProps(props);
		}

		// make sensitive properties
		config.maskSensitiveInformation(serviceSecureKeys::get, textEncryptor);

		Map<String, Object> propsToMerge = new LinkedHashMap<>(serviceProperties.size());
		if ( config.getServiceProps() != null ) {
			for ( Entry<String, Object> e : config.getServiceProps().entrySet() ) {
				String key = e.getKey();
				if ( !serviceProperties.containsKey(key) ) {
					continue;
				}
				propsToMerge.put(key, e.getValue());
			}
		}

		integrationDao.mergeServiceProperties(config.id(), propsToMerge);

		@SuppressWarnings("unchecked")
		C result = (C) integrationDao.get(config.id());

		saveOAuthTokens((UserIdentifiableSystem) result, oauthTokenProperties);

		return requireNonNullObject(digestSensitiveInformation(result), config.id());
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public <C extends CloudIntegrationsConfigurationEntity<C, K> & ServiceConfiguration, K extends UserRelatedCompositeKey<K>> Map<String, ?> mergeConfigurationServiceProperties(
			final K id, final MergeMode mode, final Map<String, Object> serviceProperties,
			Class<C> configurationClass) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(mode, "mode");
		requireNonNullArgument(serviceProperties, "serviceProperties");
		if ( !id.userIdIsAssigned() ) {
			throw new IllegalArgumentException("The userId must be provided.");
		}

		//@SuppressWarnings("unchecked")
		final ModifiableServicePropertiesDao<K> propsDao = servicePropertiesDao(configurationClass);
		final GenericDao<C, K> dao = genericDao(configurationClass);

		final C config = requireNonNullObject(dao.get(id), id);
		final Set<String> secureKeys = (config instanceof IdentifiableConfiguration identConfig
				? serviceSecureKeys.get(identConfig.getServiceIdentifier())
				: null);

		// a digest is not the sensitive value, so keep the existing one
		final Map<String, Object> givenProperties = withoutSensitiveDigests(serviceProperties,
				secureKeys);

		final Object merged = copyWithServiceProperties(config, givenProperties);
		if ( secureKeys != null && serverChanged(config, merged)
				&& (Object) config instanceof BaseIdentifiableUserModifiableEntity<?, ?> existing ) {
			requireSensitiveProperties(existing, givenProperties, secureKeys);

			// a merge ignores null values, so those must be removed here as well
			final Set<String> outdatedKeys = new HashSet<>(secureKeys);
			outdatedKeys.removeIf(key -> givenProperties.get(key) != null);
			removeSavedServiceProperties(config, outdatedKeys);
		}
		final List<DatumStreamLogin> datumStreamLogins = datumStreamLoginsForChange(config, merged);

		// handle OAuth raw token values
		Map<String, Object> oauthTokenProperties = null;
		final String clientId = (givenProperties.containsKey(OAUTH_CLIENT_ID_SETTING)
				? getMapString(OAUTH_CLIENT_ID_SETTING, givenProperties)
				: config.serviceProperty(OAUTH_CLIENT_ID_SETTING, String.class));
		if ( clientId != null && givenProperties.get(OAUTH_ACCESS_TOKEN_SETTING) != null
				&& givenProperties.get(OAUTH_REFRESH_TOKEN_SETTING) != null ) {
			oauthTokenProperties = new LinkedHashMap<>(3);
			oauthTokenProperties.put(OAUTH_CLIENT_ID_SETTING, clientId);
			oauthTokenProperties.put(OAUTH_ACCESS_TOKEN_SETTING,
					givenProperties.get(OAUTH_ACCESS_TOKEN_SETTING));
			oauthTokenProperties.put(OAUTH_REFRESH_TOKEN_SETTING,
					givenProperties.get(OAUTH_REFRESH_TOKEN_SETTING));
		}

		final Map<String, Object> propsToMerge = SecurityUtils.encryptedMap(givenProperties, secureKeys,
				textEncryptor);

		if ( propsToMerge == null ) {
			return Map.of();
		}

		final Map<String, Object> result = propsDao.mergeServiceProperties(id, mode, propsToMerge);

		final Object updated = config.copyWithId(id);
		if ( updated instanceof BaseIdentifiableUserModifiableEntity<?, ?> conf ) {
			conf.setServiceProps(result);
			deleteOutdatedAccessTokens(config, updated);
		}
		removeOutdatedDatumStreamLogins(datumStreamLogins);
		updateDatumStreamToken(id, configurationClass);

		if ( oauthTokenProperties != null && config instanceof UserIdentifiableSystem oauthConfig ) {
			saveOAuthTokens(oauthConfig, oauthTokenProperties);
		}

		return requireNonNullObject(sha256MaskedMap(result, secureKeys), id);
	}

	/**
	 * Save the active security token with a datum stream that was changed
	 * without saving all of it.
	 */
	private void updateDatumStreamToken(Object id, Class<?> configurationClass) {
		if ( !(CloudDatumStreamConfiguration.class.isAssignableFrom(configurationClass)
				&& id instanceof UserLongCompositePK datumStreamId) ) {
			return;
		}
		final CloudDatumStreamConfiguration datumStream = datumStreamDao.get(datumStreamId);
		// a token is removed when saved by a user without one
		final String tokenId = SecurityUtils.currentTokenId();
		if ( datumStream != null && !Objects.equals(tokenId, datumStream.getTokenId()) ) {
			datumStream.setTokenId(tokenId);
			datumStreamDao.save(datumStream);
		}
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public List<CloudDatumStreamPropertyConfiguration> replaceDatumStreamPropertyConfiguration(
			UserLongCompositePK datumStreamMappingId,
			List<CloudDatumStreamPropertyConfigurationInput> inputs) {
		requireNonNullArgument(datumStreamMappingId, "datumStreamMappingId");
		if ( !(datumStreamMappingId.userIdIsAssigned() && datumStreamMappingId.entityIdIsAssigned()) ) {
			throw new IllegalArgumentException("The userId and entityId components must be provided.");
		}

		requireNonNullArgument(inputs, "inputs");

		// delete all for given datum stream ID
		final UserLongIntegerCompositePK deleteId = UserLongIntegerCompositePK.unassignedEntityIdKey(
				datumStreamMappingId.getUserId(), datumStreamMappingId.getEntityId());
		datumStreamPropertyDao.delete(datumStreamPropertyDao.entityKey(deleteId));

		// then insert properties
		final Instant now = now();
		int idx = 0;
		for ( var input : inputs ) {
			validateInput(input);
			var config = input.toEntity(new UserLongIntegerCompositePK(datumStreamMappingId.getUserId(),
					datumStreamMappingId.getEntityId(), idx++), now);
			datumStreamPropertyDao.save(config);
		}
		return List.copyOf(datumStreamPropertyDao.findAll(datumStreamMappingId.getUserId(),
				datumStreamMappingId.getEntityId(), null));
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> void updateConfigurationEnabled(
			K id, boolean enabled, Class<C> configurationClass) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(id.getUserId(), "id.userId");
		requireNonNullArgument(configurationClass, "configurationClass");
		if ( !id.userIdIsAssigned() ) {
			throw new IllegalArgumentException("The userId must be provided.");
		}

		BasicFilter filter = new BasicFilter();
		filter.setUserId(id.getUserId());
		if ( id instanceof UserLongCompositePK pk && pk.entityIdIsAssigned() ) {
			if ( CloudIntegrationConfiguration.class.isAssignableFrom(configurationClass) ) {
				filter.setIntegrationId(pk.getEntityId());
			} else if ( CloudDatumStreamConfiguration.class.isAssignableFrom(configurationClass) ) {
				filter.setDatumStreamId(pk.getEntityId());
			} else if ( CloudControlConfiguration.class.isAssignableFrom(configurationClass) ) {
				filter.setCloudControlId(pk.getEntityId());
			}
		} else if ( id instanceof UserLongIntegerCompositePK pk
				&& CloudDatumStreamPropertyConfiguration.class.isAssignableFrom(configurationClass) ) {
			if ( pk.groupIdIsAssigned() ) {
				filter.setDatumStreamMappingId(pk.getGroupId());
				if ( pk.entityIdIsAssigned() ) {
					filter.setIndex(pk.getEntityId());
				}
			}
		}

		UserModifiableEnabledStatusDao<CloudIntegrationsFilter> dao = statusDao(configurationClass);
		final int updated = dao.updateEnabledStatus(id.getUserId(), filter, enabled);
		if ( updated < 1 && id.allKeyComponentsAreAssigned() ) {
			throw new AuthorizationException(AuthorizationException.Reason.UNKNOWN_OBJECT, id);
		}
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> void deleteConfiguration(
			K id, Class<C> configurationClass) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(id.getUserId(), "id.userId");
		requireNonNullArgument(configurationClass, "configurationClass");
		GenericDao<C, K> dao = genericDao(configurationClass);
		C pk = dao.entityKey(id);
		// which access tokens a datum stream has depends on its settings
		final Object config = (CloudDatumStreamConfiguration.class.isAssignableFrom(configurationClass)
				? dao.get(id)
				: pk);
		dao.delete(pk);
		deleteAccessTokens(config);
	}

	@Override
	public Iterable<CloudDataValue> listDatumStreamDataValues(UserLongCompositePK integrationId,
			String datumStreamServiceIdentifier, @Nullable Map<String, ?> filters) {
		var integration = requireNonNullObject(
				integrationDao.get(requireNonNullArgument(integrationId, "integrationId")),
				"integration");
		var service = resolveDatumStreamService(integration.getServiceIdentifier(),
				datumStreamServiceIdentifier);
		return service.dataValues(integration.id(), filters);
	}

	private CloudDatumStreamService resolveDatumStreamService(String integrationServiceIdentifier,
			@Nullable String datumStreamServiceIdentifier) {
		CloudDatumStreamService result = null;
		if ( datumStreamServiceIdentifier != null ) {
			result = datumStreamServices.get(datumStreamServiceIdentifier);
			if ( result != null && integrationServiceIdentifier != null ) {
				// verify service belongs to integration
				CloudIntegrationService integrationService = integrationServices
						.get(integrationServiceIdentifier);
				if ( integrationService != null ) {
					boolean found = false;
					for ( CloudDatumStreamService service : integrationService.datumStreamServices() ) {
						if ( datumStreamServiceIdentifier.equals(service.getId()) ) {
							found = true;
							break;
						}
					}
					if ( !found ) {
						throw new IllegalArgumentException(
								"CloudDatumStreamService [%s] not supported by CloudIntegrationService [%s]"
										.formatted(datumStreamServiceIdentifier,
												integrationService.getId()));
					}
				}
			}
		} else if ( integrationServiceIdentifier != null ) {
			// get first provided by integration
			CloudIntegrationService integrationService = integrationServices
					.get(integrationServiceIdentifier);
			if ( integrationService != null ) {
				try {
					result = integrationService.datumStreamServices().iterator().next();
				} catch ( NoSuchElementException e ) {
					// none available
				}
			}
		}
		return requireNonNullObject(result,
				datumStreamServiceIdentifier != null ? datumStreamServiceIdentifier
						: integrationServiceIdentifier);
	}

	@Override
	public Iterable<CloudDataValue> listControlDataValues(UserLongCompositePK integrationId,
			String controlServiceIdentifier, @Nullable Map<String, ?> filters) {
		var integration = requireNonNullObject(
				integrationDao.get(requireNonNullArgument(integrationId, "integrationId")),
				"integration");
		var service = resolveControlService(integration.getServiceIdentifier(),
				controlServiceIdentifier);
		return service.dataValues(integration.id(), filters);
	}

	private CloudControlService resolveControlService(String integrationServiceIdentifier,
			@Nullable String controlServiceIdentifier) {
		CloudControlService result = null;
		if ( controlServiceIdentifier != null ) {
			result = controlServices.get(controlServiceIdentifier);
			if ( result != null && integrationServiceIdentifier != null ) {
				// verify service belongs to integration
				CloudIntegrationService integrationService = integrationServices
						.get(integrationServiceIdentifier);
				if ( integrationService != null ) {
					boolean found = false;
					for ( CloudControlService service : integrationService.controlServices() ) {
						if ( controlServiceIdentifier.equals(service.getId()) ) {
							found = true;
							break;
						}
					}
					if ( !found ) {
						throw new IllegalArgumentException(
								"CloudControlService [%s] not supported by CloudIntegrationService [%s]"
										.formatted(controlServiceIdentifier,
												integrationService.getId()));
					}
				}
			}
		} else if ( integrationServiceIdentifier != null ) {
			// get first provided by integration
			CloudIntegrationService integrationService = integrationServices
					.get(integrationServiceIdentifier);
			if ( integrationService != null ) {
				try {
					result = integrationService.controlServices().iterator().next();
				} catch ( NoSuchElementException e ) {
					// none available
				}
			}
		}
		return requireNonNullObject(result, controlServiceIdentifier != null ? controlServiceIdentifier
				: integrationServiceIdentifier);
	}

	@Override
	public Map<String, ?> fetchIntegrationAccessToken(UserLongCompositePK id, Map<String, ?> parameters,
			Locale locale) {
		requireNonNullArgument(parameters, "parameters");
		final CloudIntegrationConfiguration conf = requireNonNullObject(
				integrationDao.get(requireNonNullArgument(id, "id")), id);
		final CloudIntegrationService service = requireNonNullObject(
				integrationServices.get(conf.getServiceIdentifier()), conf.getServiceIdentifier());
		return service.fetchAccessToken(conf, parameters, locale);
	}

	@Override
	public Result<Void> validateIntegrationConfigurationForId(UserLongCompositePK id, Locale locale) {
		final CloudIntegrationConfiguration conf = requireNonNullObject(
				integrationDao.get(requireNonNullArgument(id, "id")), id);

		final CloudIntegrationService service = requireNonNullObject(
				integrationServices.get(conf.getServiceIdentifier()), conf.getServiceIdentifier());

		return service.validate(conf, locale != null ? locale : Locale.getDefault());
	}

	@Override
	public Iterable<Datum> latestDatumStreamDatumForId(UserLongCompositePK id) {
		var datumStream = requireNonNullObject(datumStreamDao.get(requireNonNullArgument(id, "id")),
				"datumStream");
		var service = requireNonNullObject(datumStreamService(datumStream.getServiceIdentifier()),
				"datumStreamService");
		return service.latestDatum(datumStream);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<CloudDatumStreamPollTaskEntity, UserLongCompositePK> listDatumStreamPollTasksForUser(
			Long userId, @Nullable CloudDatumStreamPollTaskFilter filter) {
		requireNonNullArgument(userId, "userId");
		BasicFilter f = new BasicFilter(filter);
		f.setUserId(userId);
		return datumStreamPollTaskDao.findFiltered(f, f.getSorts(), f.getOffset(), f.getMax());
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CloudDatumStreamPollTaskEntity updateDatumStreamPollTaskState(UserLongCompositePK id,
			BasicClaimableJobState desiredState, BasicClaimableJobState @Nullable... expectedStates) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(desiredState, "desiredState");
		if ( !id.allKeyComponentsAreAssigned() ) {
			throw new IllegalArgumentException(
					"The userId and datumStreamId components must be provided.");
		}
		// only update state if a user-settable value (start, stop)
		if ( desiredState == BasicClaimableJobState.Queued
				|| desiredState == BasicClaimableJobState.Completed ) {
			datumStreamPollTaskDao.updateTaskState(id, desiredState, expectedStates);
		}
		return requireNonNullObject(datumStreamPollTaskDao.get(id), id);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CloudDatumStreamPollTaskEntity saveDatumStreamPollTask(UserLongCompositePK id,
			CloudDatumStreamPollTaskEntityInput input,
			BasicClaimableJobState @Nullable... expectedStates) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(input, "input");
		if ( !id.allKeyComponentsAreAssigned() ) {
			throw new IllegalArgumentException(
					"The userId and datumStreamId components must be provided.");
		}

		validateInput(input);

		CloudDatumStreamPollTaskEntity entity = input.toEntity(id);
		if ( expectedStates == null || expectedStates.length < 1 ) {
			datumStreamPollTaskDao.save(entity);
		} else {
			datumStreamPollTaskDao.updateTask(entity, expectedStates);
		}
		return requireNonNullObject(datumStreamPollTaskDao.get(id), id);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteDatumStreamPollTask(UserLongCompositePK id) {
		requireNonNullArgument(id, "id");
		if ( !id.allKeyComponentsAreAssigned() ) {
			throw new IllegalArgumentException(
					"The userId and datumStreamId components must be provided.");
		}
		datumStreamPollTaskDao.delete(datumStreamPollTaskDao.entityKey(id));
	}

	@Override
	public CloudDatumStreamQueryResult listDatumStreamDatum(UserLongCompositePK id,
			CloudDatumStreamQueryFilter filter) {
		var datumStream = requireNonNullObject(datumStreamDao.get(requireNonNullArgument(id, "id")),
				"datumStream");
		var service = requireNonNullObject(datumStreamService(datumStream.getServiceIdentifier()),
				"datumStreamService");
		return service.datum(datumStream, filter);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<CloudDatumStreamRakeTaskEntity, UserLongCompositePK> listDatumStreamRakeTasksForUser(
			Long userId, @Nullable CloudDatumStreamRakeTaskFilter filter) {
		requireNonNullArgument(userId, "userId");
		BasicFilter f = new BasicFilter(filter);
		f.setUserId(userId);
		return datumStreamRakeTaskDao.findFiltered(f, f.getSorts(), f.getOffset(), f.getMax());
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CloudDatumStreamRakeTaskEntity updateDatumStreamRakeTaskState(UserLongCompositePK id,
			BasicClaimableJobState desiredState, BasicClaimableJobState @Nullable... expectedStates) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(desiredState, "desiredState");
		if ( !id.allKeyComponentsAreAssigned() ) {
			throw new IllegalArgumentException("The userId and configId components must be provided.");
		}
		// only update state if a user-settable value (start, stop)
		if ( desiredState == BasicClaimableJobState.Queued
				|| desiredState == BasicClaimableJobState.Completed ) {
			datumStreamRakeTaskDao.updateTaskState(id, desiredState, expectedStates);
		}
		return requireNonNullObject(datumStreamRakeTaskDao.get(id), id);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CloudDatumStreamRakeTaskEntity saveDatumStreamRakeTask(UserLongCompositePK id,
			CloudDatumStreamRakeTaskEntityInput input,
			BasicClaimableJobState @Nullable... expectedStates) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(input, "input");

		validateInput(input);

		CloudDatumStreamRakeTaskEntity entity = input.toEntity(id);
		UserLongCompositePK pk = id;
		if ( expectedStates == null || expectedStates.length < 1 ) {
			pk = datumStreamRakeTaskDao.save(entity);
		} else {
			if ( !id.allKeyComponentsAreAssigned() ) {
				throw new IllegalArgumentException(
						"The userId and configId components must be provided.");
			}
			datumStreamRakeTaskDao.updateTaskConfiguration(entity, expectedStates);
		}
		return requireNonNullObject(datumStreamRakeTaskDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteDatumStreamRakeTask(UserLongCompositePK id) {
		requireNonNullArgument(id, "id");
		requireNonNullArgument(id.getUserId(), "id.userId");
		datumStreamRakeTaskDao.delete(datumStreamRakeTaskDao.entityKey(id));
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public List<CloudDatumStreamRakeTaskEntity> replaceDatumStreamRakeTasks(
			UserLongCompositePK datumStreamId, List<CloudDatumStreamRakeTaskEntityBaseInput> inputs) {
		requireNonNullArgument(datumStreamId, "datumStreamId");
		if ( !(datumStreamId.userIdIsAssigned() && datumStreamId.entityIdIsAssigned()) ) {
			throw new IllegalArgumentException(
					"The datum stream userId and entityId components must be provided.");
		}

		requireNonNullArgument(inputs, "inputs");

		// delete all for given datum stream ID
		final var deleteFilter = new BasicFilter();
		deleteFilter.setUserId(datumStreamId.getUserId());
		deleteFilter.setDatumStreamId(datumStreamId.getEntityId());
		datumStreamRakeTaskDao.delete(deleteFilter);

		// then insert properties
		final UserLongCompositePK unassignedId = UserLongCompositePK
				.unassignedEntityIdKey(datumStreamId.getUserId());
		final var result = new ArrayList<CloudDatumStreamRakeTaskEntity>(inputs.size());
		for ( var input : inputs ) {
			// force datum stream ID
			validateInput(input);
			var task = input.toEntity(unassignedId);
			task.setDatumStreamId(datumStreamId.getEntityId());
			result.add(datumStreamRakeTaskDao.get(datumStreamRakeTaskDao.save(task)));
		}
		return result;
	}

	private void validateInput(final @Nullable Object input) {
		validateInput(input, getValidator());
	}

	private static void validateInput(final @Nullable Object input, final @Nullable Validator v) {
		if ( input == null || v == null ) {
			return;
		}
		var violations = v.validate(input);
		if ( violations == null || violations.isEmpty() ) {
			return;
		}
		BindingResult errors = ExceptionUtils
				.toBindingResult(new ConstraintViolationException(violations), v);
		if ( errors.hasErrors() ) {
			throw new ValidationException(errors);
		}
	}

	@SuppressWarnings("unchecked")
	private <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> GenericDao<C, K> genericDao(
			Class<C> clazz) {
		GenericDao<C, K> result = null;
		if ( CloudIntegrationConfiguration.class.isAssignableFrom(clazz) ) {
			result = (GenericDao<C, K>) integrationDao;
		} else if ( CloudDatumStreamConfiguration.class.isAssignableFrom(clazz) ) {
			result = (GenericDao<C, K>) datumStreamDao;
		} else if ( CloudDatumStreamMappingConfiguration.class.isAssignableFrom(clazz) ) {
			result = (GenericDao<C, K>) datumStreamMappingDao;
		} else if ( CloudDatumStreamPropertyConfiguration.class.isAssignableFrom(clazz) ) {
			result = (GenericDao<C, K>) datumStreamPropertyDao;
		} else if ( CloudControlConfiguration.class.isAssignableFrom(clazz) ) {
			result = (GenericDao<C, K>) controlDao;
		} else if ( CloudDatumStreamSettingsEntity.class.isAssignableFrom(clazz) ) {
			result = (GenericDao<C, K>) datumStreamSettingsDao;
		}
		if ( result != null ) {
			return result;
		}
		throw new UnsupportedOperationException("Configuration type %s not supported.".formatted(clazz));
	}

	@SuppressWarnings("unchecked")
	private <F extends CloudIntegrationsFilter> UserModifiableEnabledStatusDao<F> statusDao(
			Class<?> clazz) {
		UserModifiableEnabledStatusDao<F> result = null;
		if ( CloudIntegrationConfiguration.class.isAssignableFrom(clazz) ) {
			result = (UserModifiableEnabledStatusDao<F>) integrationDao;
		} else if ( CloudDatumStreamConfiguration.class.isAssignableFrom(clazz) ) {
			result = (UserModifiableEnabledStatusDao<F>) datumStreamDao;
		} else if ( CloudDatumStreamPropertyConfiguration.class.isAssignableFrom(clazz) ) {
			result = (UserModifiableEnabledStatusDao<F>) datumStreamPropertyDao;
		} else if ( CloudControlConfiguration.class.isAssignableFrom(clazz) ) {
			result = (UserModifiableEnabledStatusDao<F>) controlDao;
		}
		if ( result != null ) {
			return result;
		}
		throw new UnsupportedOperationException("Configuration type %s not supported.".formatted(clazz));
	}

	@SuppressWarnings("unchecked")
	private <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>, F extends CloudIntegrationsFilter> FilterableDao<C, K, F> filterableDao(
			Class<C> clazz) {
		FilterableDao<C, K, F> result = null;
		if ( CloudIntegrationConfiguration.class.isAssignableFrom(clazz) ) {
			result = (FilterableDao<C, K, F>) integrationDao;
		} else if ( CloudDatumStreamConfiguration.class.isAssignableFrom(clazz) ) {
			result = (FilterableDao<C, K, F>) datumStreamDao;
		} else if ( CloudDatumStreamMappingConfiguration.class.isAssignableFrom(clazz) ) {
			result = (FilterableDao<C, K, F>) datumStreamMappingDao;
		} else if ( CloudDatumStreamPropertyConfiguration.class.isAssignableFrom(clazz) ) {
			result = (FilterableDao<C, K, F>) datumStreamPropertyDao;
		} else if ( CloudControlConfiguration.class.isAssignableFrom(clazz) ) {
			result = (FilterableDao<C, K, F>) controlDao;
		} else if ( CloudDatumStreamSettingsEntity.class.isAssignableFrom(clazz) ) {
			result = (FilterableDao<C, K, F>) datumStreamSettingsDao;
		}
		if ( result != null ) {
			return result;
		}
		throw new UnsupportedOperationException("Configuration type %s not supported.".formatted(clazz));
	}

	@SuppressWarnings("unchecked")
	private <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> ModifiableServicePropertiesDao<K> servicePropertiesDao(
			Class<C> clazz) {
		ModifiableServicePropertiesDao<K> result = null;
		if ( CloudIntegrationConfiguration.class.isAssignableFrom(clazz) ) {
			result = (ModifiableServicePropertiesDao<K>) integrationDao;
		} else if ( CloudDatumStreamConfiguration.class.isAssignableFrom(clazz) ) {
			result = (ModifiableServicePropertiesDao<K>) datumStreamDao;
		} else if ( CloudDatumStreamMappingConfiguration.class.isAssignableFrom(clazz) ) {
			result = (ModifiableServicePropertiesDao<K>) datumStreamMappingDao;
		}
		if ( result != null ) {
			return result;
		}
		throw new UnsupportedOperationException("Configuration type %s not supported.".formatted(clazz));
	}

	// note ECJ says rawtypes is not needed, but javac does so it is ignored here
	@SuppressWarnings({ "unchecked", "rawtypes", "NullAway" })
	private <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> @Nullable C digestSensitiveInformation(
			@Nullable C entity) {
		if ( entity == null ) {
			return null;
		}
		if ( entity instanceof UserRelatedStdIdentifiableConfigurationEntity u ) {
			u.digestSensitiveInformation(serviceSecureKeys::get);
		}
		return entity;
	}

	private <C extends CloudIntegrationsConfigurationEntity<C, K>, K extends UserRelatedCompositeKey<K>> FilterResults<C, K> digestSensitiveInformation(
			FilterResults<C, K> results) {
		if ( results.getReturnedResultCount() < 1 ) {
			return results;
		}
		for ( C entity : results ) {
			digestSensitiveInformation(entity);
		}
		return results;
	}

	/**
	 * Get the validator.
	 *
	 * @return the validator
	 */
	public @Nullable Validator getValidator() {
		return validator;
	}

	/**
	 * Set the validator.
	 *
	 * @param validator
	 *        the validator to set
	 */
	public void setValidator(@Nullable Validator validator) {
		this.validator = validator;
	}

	/**
	 * Get the default datum stream settings.
	 *
	 * @return the settings, never {@code null}
	 * @since 1.4
	 */
	public final CloudDatumStreamSettings getDefaultDatumStreamSettings() {
		return defaultDatumStreamSettings;
	}

	/**
	 * Set the default datum stream settings.
	 *
	 * @param defaultDatumStreamSettings
	 *        the settings to set; if {@code null} then
	 *        {@link #DEFAULT_DATUM_STREAM_SETTINGS} will be used
	 * @since 1.4
	 */
	public final void setDefaultDatumStreamSettings(
			CloudDatumStreamSettings defaultDatumStreamSettings) {
		this.defaultDatumStreamSettings = (defaultDatumStreamSettings != null
				? defaultDatumStreamSettings
				: DEFAULT_DATUM_STREAM_SETTINGS);
	}

}
