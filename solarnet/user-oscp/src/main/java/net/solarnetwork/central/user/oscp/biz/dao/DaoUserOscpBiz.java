/* ==================================================================
 * DaoUserOscpBiz.java - 15/08/2022 10:40:52 am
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

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_CLIENT_ID;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_CLIENT_SECRET;
import static net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties.OAUTH_TOKEN_URL;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.user.oscp.domain.BaseOscpExternalSystemConfigurationInput.HTTP_URL_REGEX;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static net.solarnetwork.util.StringUtils.nonEmptyString;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import net.solarnetwork.central.ValidationException;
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
import net.solarnetwork.central.oscp.domain.AuthRoleInfo;
import net.solarnetwork.central.oscp.domain.BaseOscpExternalSystemConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupSettings;
import net.solarnetwork.central.oscp.domain.CapacityOptimizerConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.oscp.domain.OAuthClientSettings;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.UserSettings;
import net.solarnetwork.central.oscp.util.AuthRoleSecretKeyFormatter;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.user.oscp.biz.UserOscpBiz;
import net.solarnetwork.central.user.oscp.domain.AssetConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.AssetEnergyDatumConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.BaseOscpExternalSystemConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityGroupConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityGroupSettingsInput;
import net.solarnetwork.central.user.oscp.domain.CapacityOptimizerConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityProviderConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.UserSettingsInput;

/**
 * DAO implementation of {@link UserOscpBiz}.
 *
 * @author matt
 * @version 1.2
 */
public class DaoUserOscpBiz implements UserOscpBiz {

	private final UserSettingsDao userSettingsDao;
	private final FlexibilityProviderDao flexibilityProviderDao;
	private final CapacityProviderConfigurationDao capacityProviderDao;
	private final CapacityOptimizerConfigurationDao capacityOptimizerDao;
	private final CapacityGroupConfigurationDao capacityGroupDao;
	private final CapacityGroupSettingsDao capacityGroupSettingsDao;
	private final AssetConfigurationDao assetDao;

	private @Nullable SecretsBiz secretsBiz;
	private Function<AuthRoleInfo, String> configSecretsNameFormatter = AuthRoleSecretKeyFormatter.INSTANCE;

	/**
	 * Constructor.
	 *
	 * @param userSettingsDao
	 *        the user settings DAO
	 * @param flexibilityProviderDao
	 *        the flexibility provider DAO
	 * @param capacityProviderDao
	 *        the capacity provider DAO
	 * @param capacityOptimizerDao
	 *        the capacity optimizer DAO
	 * @param capacityGroupDao
	 *        the capacity group DAO
	 * @param capacityGroupSettingsDao
	 *        the capacity group settings DAO
	 * @param assetDao
	 *        the asset DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoUserOscpBiz(UserSettingsDao userSettingsDao, FlexibilityProviderDao flexibilityProviderDao,
			CapacityProviderConfigurationDao capacityProviderDao,
			CapacityOptimizerConfigurationDao capacityOptimizerDao,
			CapacityGroupConfigurationDao capacityGroupDao,
			CapacityGroupSettingsDao capacityGroupSettingsDao, AssetConfigurationDao assetDao) {
		super();
		this.userSettingsDao = requireNonNullArgument(userSettingsDao, "userSettingsDao");
		this.flexibilityProviderDao = requireNonNullArgument(flexibilityProviderDao,
				"flexibilityProviderDao");
		this.capacityProviderDao = requireNonNullArgument(capacityProviderDao, "capacityProviderDao");
		this.capacityOptimizerDao = requireNonNullArgument(capacityOptimizerDao, "capacityOptimizerDao");
		this.capacityGroupDao = requireNonNullArgument(capacityGroupDao, "capacityGroupDao");
		this.capacityGroupSettingsDao = requireNonNullArgument(capacityGroupSettingsDao,
				"capacityGroupSettingsDao");
		this.assetDao = requireNonNullArgument(assetDao, "assetDao");
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable UserSettings settingsForUser(Long userId) {
		return userSettingsDao.get(userId);
	}

	private <T extends BaseOscpExternalSystemConfiguration<C>, C extends BaseOscpExternalSystemConfiguration<C>> T withoutSensitiveProperties(
			T entity) {
		if ( entity.getServiceProps() != null ) {
			Map<String, Object> props = entity.getServiceProps();

			// remove any OAuth client secret
			props.remove(OAUTH_CLIENT_SECRET);
		}
		return entity;
	}

	private <T extends BaseOscpExternalSystemConfiguration<C>, C extends BaseOscpExternalSystemConfiguration<C>> Collection<T> withoutSensitiveProperties(
			Collection<T> entities) {
		for ( T entity : entities ) {
			withoutSensitiveProperties(entity);
		}
		return entities;
	}

	private CapacityProviderConfiguration capacityProviderForUser(UserLongCompositePK pk) {
		return withoutSensitiveProperties(requireNonNullObject(capacityProviderDao.get(pk), pk));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CapacityProviderConfiguration capacityProviderForUser(Long userId, Long entityId) {
		return capacityProviderForUser(new UserLongCompositePK(userId, entityId));
	}

	private CapacityOptimizerConfiguration capacityOptimizerForUser(UserLongCompositePK pk) {
		return withoutSensitiveProperties(requireNonNullObject(capacityOptimizerDao.get(pk), pk));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CapacityOptimizerConfiguration capacityOptimizerForUser(Long userId, Long entityId) {
		return capacityOptimizerForUser(new UserLongCompositePK(userId, entityId));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CapacityGroupConfiguration capacityGroupForUser(Long userId, Long entityId) {
		return requireNonNullObject(capacityGroupDao.get(new UserLongCompositePK(userId, entityId)),
				entityId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CapacityGroupSettings> capacityGroupSettingsForUser(Long userId) {
		return capacityGroupSettingsDao.findAll(userId, null);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CapacityGroupSettings capacityGroupSettingsForUser(Long userId, Long entityId) {
		return requireNonNullObject(
				capacityGroupSettingsDao.get(new UserLongCompositePK(userId, entityId)), entityId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public AssetConfiguration assetForUser(Long userId, Long entityId) {
		return requireNonNullObject(assetDao.get(new UserLongCompositePK(userId, entityId)), entityId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteUserSettings(Long userId) {
		var key = userSettingsDao.entityKey(userId);
		userSettingsDao.delete(key);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteCapacityProvider(Long userId, Long entityId) {
		final var id = new UserLongCompositePK(userId, entityId);
		final CapacityProviderConfiguration existing = capacityProviderDao.get(id);
		capacityProviderDao.delete(capacityProviderDao.entityKey(id));
		deleteFlexibilityProviderToken(existing);
		deleteOauthClientSecret(OscpRole.CapacityProvider, userId, entityId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteCapacityOptimizer(Long userId, Long entityId) {
		final var id = new UserLongCompositePK(userId, entityId);
		final CapacityOptimizerConfiguration existing = capacityOptimizerDao.get(id);
		capacityOptimizerDao.delete(capacityOptimizerDao.entityKey(id));
		deleteFlexibilityProviderToken(existing);
		deleteOauthClientSecret(OscpRole.CapacityOptimizer, userId, entityId);
	}

	/**
	 * Delete the token that a deleted system authenticated with.
	 *
	 * @param conf
	 *        the deleted configuration, or {@code null} if there was none
	 */
	private void deleteFlexibilityProviderToken(@Nullable BaseOscpExternalSystemConfiguration<?> conf) {
		if ( conf != null ) {
			flexibilityProviderDao.deleteAuthToken(
					new UserLongCompositePK(conf.getUserId(), conf.getFlexibilityProviderId()));
		}
	}

	private void deleteOauthClientSecret(OscpRole role, Long userId, Long entityId) {
		if ( secretsBiz != null ) {
			AuthRoleInfo authRole = new AuthRoleInfo(new UserLongCompositePK(userId, entityId), role);
			String secretName = configSecretsNameFormatter.apply(authRole);
			secretsBiz.deleteSecret(secretName);
		}
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteCapacityGroup(Long userId, Long entityId) {
		final var key = capacityGroupDao.entityKey(new UserLongCompositePK(userId, entityId));
		capacityGroupDao.delete(key);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteCapacityGroupSettings(Long userId, Long entityId) {
		final var key = capacityGroupSettingsDao.entityKey(new UserLongCompositePK(userId, entityId));
		capacityGroupSettingsDao.delete(key);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteAsset(Long userId, Long entityId) {
		final var key = assetDao.entityKey(new UserLongCompositePK(userId, entityId));
		assetDao.delete(key);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CapacityProviderConfiguration> capacityProvidersForUser(Long userId) {
		return withoutSensitiveProperties(
				capacityProviderDao.findAll(requireNonNullArgument(userId, "userId"), null));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CapacityOptimizerConfiguration> capacityOptimizersForUser(Long userId) {
		return withoutSensitiveProperties(
				capacityOptimizerDao.findAll(requireNonNullArgument(userId, "userId"), null));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CapacityGroupConfiguration> capacityGroupsForUser(Long userId) {
		return capacityGroupDao.findAll(requireNonNullArgument(userId, "userId"), null);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<AssetConfiguration> assetsForUser(Long userId) {
		return assetDao.findAll(requireNonNullArgument(userId, "userId"), null);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<AssetConfiguration> assetsForUserCapacityGroup(Long userId, Long groupId) {
		return assetDao.findAllForCapacityGroup(requireNonNullArgument(userId, "userId"),
				requireNonNullArgument(groupId, "groupId"), null);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CapacityProviderConfiguration createCapacityProvider(Long userId,
			CapacityProviderConfigurationInput input) throws AuthorizationException {
		UserLongCompositePK unassignedId = unassignedEntityIdKey(
				requireNonNullArgument(userId, "userId"));

		CapacityProviderConfiguration conf = input.toEntity(unassignedId);

		// the secret has to be saved in SecretsBiz, so this clears it from the properties
		final OAuthClientSettings oauthSettings = extractOauthClientSettings(conf);

		// create auth token
		String token = requireNonNullObject(flexibilityProviderDao.createAuthToken(unassignedId),
				"token");
		UserLongCompositePK authId = requireNonNullObject(
				flexibilityProviderDao.idForToken(token, false), "authId");

		conf.setFlexibilityProviderId(authId.getEntityId());
		UserLongCompositePK pk = capacityProviderDao.create(userId, conf);

		if ( oauthSettings != null && oauthSettings.clientSecret() != null ) {
			saveOauthClientSecret(new AuthRoleInfo(pk, OscpRole.CapacityProvider),
					oauthSettings.asMap());
		}

		CapacityProviderConfiguration result = requireNonNullObject(capacityProviderDao.get(pk), pk);
		result.setToken(token);
		return result;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CapacityOptimizerConfiguration createCapacityOptimizer(Long userId,
			CapacityOptimizerConfigurationInput input) throws AuthorizationException {
		UserLongCompositePK unassignedId = unassignedEntityIdKey(
				requireNonNullArgument(userId, "userId"));

		CapacityOptimizerConfiguration conf = input.toEntity(unassignedId);

		// the secret has to be saved in SecretsBiz, so this clears it from the properties
		final OAuthClientSettings oauthSettings = extractOauthClientSettings(conf);

		// create auth token
		String token = requireNonNullObject(flexibilityProviderDao.createAuthToken(unassignedId),
				"token");
		UserLongCompositePK authId = requireNonNullObject(
				flexibilityProviderDao.idForToken(token, false), "authId");

		conf.setFlexibilityProviderId(authId.getEntityId());
		UserLongCompositePK pk = capacityOptimizerDao.create(userId, conf);

		if ( oauthSettings != null && oauthSettings.clientSecret() != null ) {
			saveOauthClientSecret(new AuthRoleInfo(pk, OscpRole.CapacityOptimizer),
					oauthSettings.asMap());
		}

		CapacityOptimizerConfiguration result = requireNonNullObject(capacityOptimizerDao.get(pk), pk);
		result.setToken(token);
		return result;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CapacityGroupConfiguration createCapacityGroup(Long userId,
			CapacityGroupConfigurationInput input) throws AuthorizationException {
		CapacityGroupConfiguration conf = input
				.toEntity(unassignedEntityIdKey(requireNonNullArgument(userId, "userId")));
		UserLongCompositePK pk = capacityGroupDao.create(userId, conf);
		return requireNonNullObject(capacityGroupDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public AssetConfiguration createAsset(Long userId, AssetConfigurationInput input)
			throws AuthorizationException {
		requireEnergyUnit(input);
		AssetConfiguration conf = input
				.toEntity(unassignedEntityIdKey(requireNonNullArgument(userId, "userId")));
		UserLongCompositePK pk = assetDao.create(userId, conf);
		return requireNonNullObject(assetDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public UserSettings updateUserSettings(Long userId, UserSettingsInput input)
			throws AuthorizationException {
		UserSettings settings = input.toEntity(requireNonNullArgument(userId, "userId"));
		Long pk = requireNonNullObject(userSettingsDao.save(settings), userId);
		return requireNonNullObject(userSettingsDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CapacityProviderConfiguration updateCapacityProvider(Long userId, Long entityId,
			CapacityProviderConfigurationInput input) throws AuthorizationException {
		final var id = new UserLongCompositePK(requireNonNullArgument(userId, "userId"),
				requireNonNullArgument(entityId, "entityId"));
		final CapacityProviderConfiguration existing = requireNonNullObject(capacityProviderDao.get(id),
				entityId);
		final CapacityProviderConfiguration conf = input.toEntity(id);
		keepRegisteredValues(input, conf, existing);

		final Map<String, String> oauthSettings = extractOauthClientSecret(conf, existing);

		UserLongCompositePK pk = requireNonNullObject(capacityProviderDao.save(conf), entityId);
		if ( baseUrlChanged(conf, existing) ) {
			// the system gave the token for its former URL, and can give another one with the new URL
			capacityProviderDao.deleteExternalSystemAuthToken(pk);
		}
		saveOauthClientSecret(conf.getAuthRole(), oauthSettings);
		return capacityProviderForUser(pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CapacityOptimizerConfiguration updateCapacityOptimizer(Long userId, Long entityId,
			CapacityOptimizerConfigurationInput input) throws AuthorizationException {
		final var id = new UserLongCompositePK(requireNonNullArgument(userId, "userId"),
				requireNonNullArgument(entityId, "entityId"));
		final CapacityOptimizerConfiguration existing = requireNonNullObject(
				capacityOptimizerDao.get(id), entityId);
		final CapacityOptimizerConfiguration conf = input.toEntity(id);
		keepRegisteredValues(input, conf, existing);

		final Map<String, String> oauthSettings = extractOauthClientSecret(conf, existing);

		UserLongCompositePK pk = requireNonNullObject(capacityOptimizerDao.save(conf), entityId);
		if ( baseUrlChanged(conf, existing) ) {
			// the system gave the token for its former URL, and can give another one with the new URL
			capacityOptimizerDao.deleteExternalSystemAuthToken(pk);
		}
		saveOauthClientSecret(conf.getAuthRole(), oauthSettings);
		return capacityOptimizerForUser(pk);
	}

	/**
	 * Get the OAuth settings of a configuration, and remove the client secret
	 * from its service properties.
	 *
	 * <p>
	 * The secret is saved with {@link SecretsBiz}. If that is not available
	 * then the secret stays in the service properties. An empty secret is
	 * always removed.
	 * </p>
	 *
	 * @param conf
	 *        the configuration to save
	 * @return the settings, including the secret if it is not empty, or
	 *         {@code null} if there are none
	 * @throws ValidationException
	 *         if the token URL is not valid, or there is a secret without the
	 *         other settings, as then it would not be saved as a secret
	 */
	private @Nullable OAuthClientSettings extractOauthClientSettings(
			BaseOscpExternalSystemConfiguration<?> conf) {
		final Object tokenUrl = conf.getServiceProp(OAUTH_TOKEN_URL);
		if ( tokenUrl != null && !isHttpUrl(tokenUrl.toString()) ) {
			throw oauthValidationException(conf, "error.oscp.oauth.url",
					"The %s setting must be an http or https URL.".formatted(OAUTH_TOKEN_URL),
					OAUTH_TOKEN_URL);
		}
		final Object secret = conf.getServiceProp(OAUTH_CLIENT_SECRET);
		if ( secret == null || secret.toString().isBlank() ) {
			if ( conf.getServiceProps() != null
					&& conf.getServiceProps().containsKey(OAUTH_CLIENT_SECRET) ) {
				conf.putServiceProp(OAUTH_CLIENT_SECRET, null);
			}
			return conf.oauthClientSettings();
		}
		final OAuthClientSettings settings = conf.oauthClientSettings();
		if ( settings == null || settings.tokenUrl().isBlank() || settings.clientId().isBlank() ) {
			throw oauthValidationException(conf, "error.oscp.oauth.incomplete",
					"The %s setting needs the %s and %s settings.".formatted(OAUTH_CLIENT_SECRET,
							OAUTH_TOKEN_URL, OAUTH_CLIENT_ID),
					OAUTH_CLIENT_SECRET, OAUTH_TOKEN_URL, OAUTH_CLIENT_ID);
		}
		if ( secretsBiz != null ) {
			conf.putServiceProp(OAUTH_CLIENT_SECRET, null);
		}
		return settings;
	}

	private static boolean isHttpUrl(String url) {
		try {
			return new URI(url).toString().matches(HTTP_URL_REGEX);
		} catch ( URISyntaxException e ) {
			return false;
		}
	}

	private static ValidationException oauthValidationException(
			BaseOscpExternalSystemConfiguration<?> conf, String code, String message, Object... args) {
		final Errors errors = new BindException(conf, "configuration");
		errors.reject(code, args, message);
		return new ValidationException(errors);
	}

	/**
	 * Get the OAuth settings to save in {@link SecretsBiz} for an update of a
	 * configuration, and remove the client secret from its service properties.
	 *
	 * <p>
	 * Without a secret the saved one is kept, unless a URL is changed: then the
	 * secret, or a login made with it, would be sent to another server than it
	 * was given for, without the actor knowing it. So then it must be given, or
	 * as {@code null} or a blank value to remove it. This includes OAuth
	 * settings that are added, as a secret can be left from former ones.
	 * </p>
	 *
	 * @param conf
	 *        the configuration to save
	 * @param existing
	 *        the existing configuration
	 * @return the settings to save, without a secret if that is to be removed,
	 *         or {@code null} to keep the saved ones
	 * @throws ValidationException
	 *         if the secret must be given and is not, or is given without the
	 *         other OAuth settings
	 */
	private @Nullable Map<String, String> extractOauthClientSecret(
			BaseOscpExternalSystemConfiguration<?> conf,
			BaseOscpExternalSystemConfiguration<?> existing) {
		final Map<String, Object> props = conf.getServiceProps();
		final boolean secretGiven = (props != null && props.containsKey(OAUTH_CLIENT_SECRET));
		final OAuthClientSettings settings = extractOauthClientSettings(conf);
		if ( secretGiven ) {
			return (settings != null ? settings.asMap() : Map.of());
		}
		if ( settings != null && serverChanged(conf, existing) ) {
			throw oauthValidationException(conf, "error.oscp.secret.required",
					"The %s setting must be given, because the server it is sent to is changed."
							.formatted(OAUTH_CLIENT_SECRET),
					OAUTH_CLIENT_SECRET);
		}
		return null;
	}

	/**
	 * Save OAuth settings in {@link SecretsBiz}.
	 *
	 * <p>
	 * To remove a secret the settings are saved without it. They are not
	 * deleted, as it might not be possible to add them again for some time.
	 * </p>
	 *
	 * @param role
	 *        the role to save the settings for
	 * @param settings
	 *        the settings to save, or {@code null} to do nothing
	 */
	private void saveOauthClientSecret(AuthRoleInfo role, @Nullable Map<String, String> settings) {
		if ( settings != null && secretsBiz != null ) {
			secretsBiz.putSecret(configSecretsNameFormatter.apply(role), settings);
		}
	}

	/**
	 * Keep the existing values that a system can set when it registers, if they
	 * are not given.
	 *
	 * @param input
	 *        the input
	 * @param conf
	 *        the configuration to save, from the input
	 * @param existing
	 *        the existing configuration
	 */
	private static void keepRegisteredValues(BaseOscpExternalSystemConfigurationInput<?> input,
			BaseOscpExternalSystemConfiguration<?> conf,
			BaseOscpExternalSystemConfiguration<?> existing) {
		if ( input.getBaseUrl() == null ) {
			conf.setBaseUrl(existing.getBaseUrl());
		}
		if ( input.getOscpVersion() == null ) {
			conf.setOscpVersion(existing.getOscpVersion());
		}
		if ( input.getRegistrationStatus() == null ) {
			conf.setRegistrationStatus(existing.getRegistrationStatus());
		}
	}

	private static boolean baseUrlChanged(BaseOscpExternalSystemConfiguration<?> conf,
			BaseOscpExternalSystemConfiguration<?> existing) {
		return !Objects.equals(nonEmptyString(conf.getBaseUrl()), nonEmptyString(existing.getBaseUrl()));
	}

	private static boolean serverChanged(BaseOscpExternalSystemConfiguration<?> conf,
			BaseOscpExternalSystemConfiguration<?> existing) {
		return baseUrlChanged(conf, existing) || !Objects.equals(conf.getServiceProp(OAUTH_TOKEN_URL),
				existing.getServiceProp(OAUTH_TOKEN_URL));
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CapacityGroupConfiguration updateCapacityGroup(Long userId, Long entityId,
			CapacityGroupConfigurationInput input) throws AuthorizationException {
		CapacityGroupConfiguration conf = input.toEntity(new UserLongCompositePK(
				requireNonNullArgument(userId, "userId"), requireNonNullArgument(entityId, "entityId")));
		UserLongCompositePK pk = requireNonNullObject(capacityGroupDao.save(conf), entityId);
		return requireNonNullObject(capacityGroupDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CapacityGroupSettings updateCapacityGroupSettings(Long userId, Long entityId,
			CapacityGroupSettingsInput input) throws AuthorizationException {
		final var groupId = new UserLongCompositePK(requireNonNullArgument(userId, "userId"),
				requireNonNullArgument(entityId, "entityId"));
		requireNonNullObject(capacityGroupDao.get(groupId), entityId);
		CapacityGroupSettings settings = input.toEntity(groupId);
		UserLongCompositePK pk = requireNonNullObject(capacityGroupSettingsDao.save(settings), entityId);
		return requireNonNullObject(capacityGroupSettingsDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public AssetConfiguration updateAsset(Long userId, Long entityId, AssetConfigurationInput input)
			throws AuthorizationException {
		requireEnergyUnit(input);
		AssetConfiguration conf = input.toEntity(new UserLongCompositePK(
				requireNonNullArgument(userId, "userId"), requireNonNullArgument(entityId, "entityId")));
		UserLongCompositePK pk = requireNonNullObject(assetDao.save(conf), entityId);
		return requireNonNullObject(assetDao.get(pk), pk);
	}

	/**
	 * Verify that the energy measurements of an asset have a unit of energy.
	 *
	 * @param input
	 *        the input
	 * @throws ValidationException
	 *         if the unit is not one of energy, as OSCP does not support that
	 */
	private static void requireEnergyUnit(AssetConfigurationInput input) {
		final AssetEnergyDatumConfigurationInput energy = input.getEnergy();
		if ( energy != null && energy.getUnit() != null && !energy.getUnit().isEnergyUnit() ) {
			final Errors errors = new BindException(input, "assetConfigurationInput");
			errors.rejectValue("energy.unit", "error.oscp.energy.unit",
					"The Asset energy unit must be Wh or kWh.");
			throw new ValidationException(errors);
		}
	}

	/**
	 * Configure a {@link SecretsBiz} to use for storing OAuth client secrets.
	 *
	 * @param secretsBiz
	 *        the service to use
	 */
	public void setSecretsBiz(@Nullable SecretsBiz secretsBiz) {
		this.secretsBiz = secretsBiz;
	}

	/**
	 * Set the configuration secret key name formatter to use.
	 *
	 * @param configSecretsNameFormatter
	 *        the formatter; defaults to
	 *        {@link AuthRoleSecretKeyFormatter#INSTANCE}
	 */
	public void setConfigSecretsNameFormatter(
			@Nullable Function<AuthRoleInfo, String> configSecretsNameFormatter) {
		if ( configSecretsNameFormatter == null ) {
			configSecretsNameFormatter = AuthRoleSecretKeyFormatter.INSTANCE;
		}
		this.configSecretsNameFormatter = configSecretsNameFormatter;
	}

}
