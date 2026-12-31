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
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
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
import net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties;
import net.solarnetwork.central.oscp.domain.OAuthClientSettings;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.UserSettings;
import net.solarnetwork.central.oscp.util.AuthRoleSecretKeyFormatter;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.user.oscp.biz.UserOscpBiz;
import net.solarnetwork.central.user.oscp.domain.AssetConfigurationInput;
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
			props.remove(ExternalSystemServiceProperties.OAUTH_CLIENT_SECRET);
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
		final var key = capacityProviderDao.entityKey(new UserLongCompositePK(userId, entityId));
		capacityProviderDao.delete(key);
		deleteOauthClientSecret(OscpRole.CapacityProvider, userId, entityId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteCapacityOptimizer(Long userId, Long entityId) {
		final var key = capacityOptimizerDao.entityKey(new UserLongCompositePK(userId, entityId));
		capacityOptimizerDao.delete(key);
		deleteOauthClientSecret(OscpRole.CapacityOptimizer, userId, entityId);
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

		OAuthClientSettings oauthSettings = null;
		if ( conf.hasOauthClientSettings() ) {
			oauthSettings = nonnull(conf.oauthClientSettings(), "OAuth Client Settings");
			if ( oauthSettings.clientSecret() != null && secretsBiz != null ) {
				// have to save this in SecretsBiz so clear from props
				conf.putServiceProp(ExternalSystemServiceProperties.OAUTH_CLIENT_SECRET, null);
			}
		}

		// create auth token
		String token = requireNonNullObject(flexibilityProviderDao.createAuthToken(unassignedId),
				"token");
		UserLongCompositePK authId = requireNonNullObject(
				flexibilityProviderDao.idForToken(token, false), "authId");

		conf.setFlexibilityProviderId(authId.getEntityId());
		UserLongCompositePK pk = capacityProviderDao.create(userId, conf);

		if ( oauthSettings != null && oauthSettings.clientSecret() != null && secretsBiz != null ) {
			AuthRoleInfo role = new AuthRoleInfo(pk, OscpRole.CapacityProvider);
			String secretName = configSecretsNameFormatter.apply(role);
			secretsBiz.putSecret(secretName, oauthSettings.asMap());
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

		OAuthClientSettings oauthSettings = null;
		if ( conf.hasOauthClientSettings() ) {
			oauthSettings = nonnull(conf.oauthClientSettings(), "OAuth Client Settings");
			if ( oauthSettings.clientSecret() != null && secretsBiz != null ) {
				// have to save this in SecretsBiz so clear from props
				conf.putServiceProp(ExternalSystemServiceProperties.OAUTH_CLIENT_SECRET, null);
			}
		}

		// create auth token
		String token = requireNonNullObject(flexibilityProviderDao.createAuthToken(unassignedId),
				"token");
		UserLongCompositePK authId = requireNonNullObject(
				flexibilityProviderDao.idForToken(token, false), "authId");

		conf.setFlexibilityProviderId(authId.getEntityId());
		UserLongCompositePK pk = capacityOptimizerDao.create(userId, conf);

		if ( oauthSettings != null && oauthSettings.clientSecret() != null && secretsBiz != null ) {
			AuthRoleInfo role = new AuthRoleInfo(pk, OscpRole.CapacityProvider);
			String secretName = configSecretsNameFormatter.apply(role);
			secretsBiz.putSecret(secretName, oauthSettings.asMap());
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
		if ( input.getRegistrationStatus() == null ) {
			conf.setRegistrationStatus(existing.getRegistrationStatus());
		}

		saveOauthClientSecret(conf);

		UserLongCompositePK pk = requireNonNullObject(capacityProviderDao.save(conf), entityId);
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
		if ( input.getRegistrationStatus() == null ) {
			conf.setRegistrationStatus(existing.getRegistrationStatus());
		}

		saveOauthClientSecret(conf);

		UserLongCompositePK pk = requireNonNullObject(capacityOptimizerDao.save(conf), entityId);
		return capacityOptimizerForUser(pk);
	}

	private void saveOauthClientSecret(BaseOscpExternalSystemConfiguration<?> conf) {
		if ( conf.hasOauthClientSettings() ) {
			var oauthSettings = nonnull(conf.oauthClientSettings(), "OAuth Client Settings");
			if ( oauthSettings.clientSecret() != null && secretsBiz != null ) {
				AuthRoleInfo role = conf.getAuthRole();
				String secretName = configSecretsNameFormatter.apply(role);
				secretsBiz.putSecret(secretName, oauthSettings.asMap());
				conf.putServiceProp(ExternalSystemServiceProperties.OAUTH_CLIENT_SECRET, null);
			}
		}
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
		AssetConfiguration conf = input.toEntity(new UserLongCompositePK(
				requireNonNullArgument(userId, "userId"), requireNonNullArgument(entityId, "entityId")));
		UserLongCompositePK pk = requireNonNullObject(assetDao.save(conf), entityId);
		return requireNonNullObject(assetDao.get(pk), pk);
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
