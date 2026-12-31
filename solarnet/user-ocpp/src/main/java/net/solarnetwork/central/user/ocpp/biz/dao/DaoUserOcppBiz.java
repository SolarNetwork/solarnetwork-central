/* ==================================================================
 * DaoUserOcppBiz.java - 29/02/2020 4:48:40 pm
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.ocpp.biz.dao;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.io.Serializable;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindException;
import org.springframework.validation.Validator;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.dao.UserRelatedEntity;
import net.solarnetwork.central.ocpp.dao.CentralAuthorizationDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointConnectorDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointDao;
import net.solarnetwork.central.ocpp.dao.CentralChargeSessionDao;
import net.solarnetwork.central.ocpp.dao.CentralSystemUserDao;
import net.solarnetwork.central.ocpp.dao.ChargePointActionStatusDao;
import net.solarnetwork.central.ocpp.dao.ChargePointActionStatusFilter;
import net.solarnetwork.central.ocpp.dao.ChargePointSettingsDao;
import net.solarnetwork.central.ocpp.dao.ChargePointStatusDao;
import net.solarnetwork.central.ocpp.dao.ChargePointStatusFilter;
import net.solarnetwork.central.ocpp.dao.ChargeSessionFilter;
import net.solarnetwork.central.ocpp.dao.UserSettingsDao;
import net.solarnetwork.central.ocpp.domain.BasicOcppFilter;
import net.solarnetwork.central.ocpp.domain.CentralAuthorization;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;
import net.solarnetwork.central.ocpp.domain.CentralChargePointFilter;
import net.solarnetwork.central.ocpp.domain.CentralSystemUser;
import net.solarnetwork.central.ocpp.domain.ChargePointActionStatus;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.ocpp.domain.ChargePointStatus;
import net.solarnetwork.central.ocpp.domain.UserSettings;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.ocpp.biz.UserOcppBiz;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.dao.FilteredResultsProcessor;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;
import net.solarnetwork.ocpp.domain.ChargeSession;
import net.solarnetwork.ocpp.domain.ChargeSessionEndReason;
import net.solarnetwork.service.PasswordEncoder;

/**
 * DAO-based implementation of {@link UserOcppBiz}.
 *
 * @author matt
 * @version 2.5
 */
public class DaoUserOcppBiz implements UserOcppBiz {

	private final CentralSystemUserDao systemUserDao;
	private final CentralChargePointDao chargePointDao;
	private final CentralChargePointConnectorDao connectorDao;
	private final CentralAuthorizationDao authorizationDao;
	private final CentralChargeSessionDao chargeSessionDao;
	private final UserSettingsDao userSettingsDao;
	private final ChargePointSettingsDao chargePointSettingsDao;
	private final ChargePointStatusDao chargePointStatusDao;
	private final ChargePointActionStatusDao chargePointActionStatusDao;
	private final PasswordEncoder passwordEncoder;
	private @Nullable Validator validator;
	private @Nullable Validator chargePointStatusFilterValidator;
	private @Nullable Validator chargePointActionStatusFilterValidator;

	/**
	 * Constructor.
	 *
	 * @param systemUserDao
	 *        the system user DAO
	 * @param chargePointDao
	 *        the charge point DAO
	 * @param connectorDao
	 *        the connector DAO
	 * @param authorizationDao
	 *        the authorization DAO
	 * @param chargeSessionDao
	 *        the session DAO
	 * @param userSettingsDao
	 *        the user settings DAo
	 * @param chargePointSettingsDao
	 *        the charge point settings DAO
	 * @param chargePointStatusDao
	 *        the charge point status DAO
	 * @param chargePointActionStatusDao
	 *        the charge point action status DAO
	 * @param passwordEncoder
	 *        the system user password encoder to use
	 * @throws IllegalArgumentException
	 *         if any parameter is {@code null}
	 */
	public DaoUserOcppBiz(CentralSystemUserDao systemUserDao, CentralChargePointDao chargePointDao,
			CentralChargePointConnectorDao connectorDao, CentralAuthorizationDao authorizationDao,
			CentralChargeSessionDao chargeSessionDao, UserSettingsDao userSettingsDao,
			ChargePointSettingsDao chargePointSettingsDao, ChargePointStatusDao chargePointStatusDao,
			ChargePointActionStatusDao chargePointActionStatusDao, PasswordEncoder passwordEncoder) {
		super();
		this.systemUserDao = requireNonNullArgument(systemUserDao, "systemUserDao");
		this.chargePointDao = requireNonNullArgument(chargePointDao, "chargePointDao");
		this.connectorDao = requireNonNullArgument(connectorDao, "connectorDao");
		this.authorizationDao = requireNonNullArgument(authorizationDao, "authorizationDao");
		this.chargeSessionDao = requireNonNullArgument(chargeSessionDao, "chargeSessionDao");
		this.userSettingsDao = requireNonNullArgument(userSettingsDao, "userSettingsDao");
		this.chargePointSettingsDao = requireNonNullArgument(chargePointSettingsDao,
				"chargePointSettingsDao");
		this.chargePointActionStatusDao = requireNonNullArgument(chargePointActionStatusDao,
				"chargePointActionStatusDao");
		this.chargePointStatusDao = requireNonNullArgument(chargePointStatusDao, "chargePointStatusDao");
		this.passwordEncoder = requireNonNullArgument(passwordEncoder, "passwordEncoder");
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CentralSystemUser> systemUsersForUser(Long userId) {
		return systemUserDao.findAllForOwner(userId);
	}

	private static String generateRandomToken(int byteCount) {
		SecureRandom rng;
		try {
			rng = SecureRandom.getInstance("SHA1PRNG");
		} catch ( NoSuchAlgorithmException e ) {
			throw new RuntimeException("Unable to generate password.", e);
		}
		return generateRandomToken(rng, byteCount);
	}

	private static String generateRandomToken(SecureRandom rng, int byteCount) {
		byte[] randomBytes = new byte[byteCount];
		rng.nextBytes(randomBytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
	}

	/**
	 * Validate a result user-related entity has the same owner as an input
	 * entity.
	 *
	 * <p>
	 * The DAO update methods might only update a matching user ID, and then
	 * return the (unchanged) record without having actually updated anything.
	 * </p>
	 *
	 * @param in
	 *        the entity that was passed in
	 * @param out
	 *        the entity that will be returned
	 * @return {@code out}
	 * @throws AuthorizationException
	 *         if {@code in} has no user ID, or its user ID does not match that
	 *         in {@code out}
	 */
	private static <T extends UserRelatedEntity<K>, K extends Comparable<K> & Serializable> T verifyUserRelatedEntityResult(
			T in, @Nullable T out) {
		if ( out == null ) {
			throw new AuthorizationException(in.id().toString(), Reason.UNKNOWN_OBJECT);
		} else if ( in.getUserId() == null ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, null);
		}
		if ( !in.getUserId().equals(out.getUserId()) ) {
			throw new AuthorizationException(in.getUserId().toString(), Reason.ACCESS_DENIED);
		}
		return out;
	}

	/**
	 * Get a single entity by its ID.
	 *
	 * @param <T>
	 *        the entity type
	 * @param id
	 *        the ID of the entity
	 * @param query
	 *        the query to run
	 * @return the entity
	 * @throws AuthorizationException
	 *         with {@link Reason#UNKNOWN_OBJECT} if the query does not find the
	 *         entity
	 */
	private static <T> T entityForId(Object id, Supplier<T> query) {
		try {
			return query.get();
		} catch ( DataRetrievalFailureException e ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, id);
		}
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CentralSystemUser saveSystemUser(CentralSystemUser systemUser) {
		systemUser = requireNonNullArgument(systemUser, "systemUser");
		String generatedPassword = null;
		if ( systemUser.getPassword() == null && systemUser.getId() == null ) {
			// generate new password
			generatedPassword = generateRandomToken(16);
			systemUser.setPassword(passwordEncoder.encode(generatedPassword));

		} else if ( systemUser.getPassword() != null ) {
			// encrypt password
			systemUser.setPassword(passwordEncoder.encode(systemUser.getPassword()));
		}
		validateInput(systemUser, "credentials");
		CentralSystemUser result = verifyUserRelatedEntityResult(systemUser,
				(CentralSystemUser) systemUserDao.get(systemUserDao.save(systemUser)));
		if ( generatedPassword != null ) {
			// return password to caller
			result.setPassword(generatedPassword);
		}
		return result;
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CentralSystemUser systemUserForUser(Long userId, String username) {
		return entityForId(username, () -> systemUserDao.getForUsername(userId, username));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CentralSystemUser systemUserForUser(Long userId, Long id) {
		return entityForId(id, () -> systemUserDao.get(userId, id));
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteUserSystemUser(Long userId, Long id) {
		systemUserDao.delete(userId, id);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CentralAuthorization> authorizationsForUser(Long userId) {
		return authorizationDao.findAllForOwner(userId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CentralAuthorization authorizationForUser(Long userId, Long id) {
		return entityForId(id, () -> authorizationDao.get(userId, id));
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteUserAuthorization(Long userId, Long id) {
		authorizationDao.delete(userId, id);
	}

	private void validateInput(@Nullable Object input, String name) {
		validateInput(input, name, getValidator());
	}

	private static void validateInput(@Nullable Object input, String name, @Nullable Validator v) {
		if ( input == null || v == null || !v.supports(input.getClass()) ) {
			return;
		}
		BindException errors = new BindException(input, name);
		v.validate(input, errors);
		if ( errors.hasErrors() ) {
			throw new ValidationException(errors);
		}
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CentralAuthorization saveAuthorization(CentralAuthorization authorization) {
		authorization = requireNonNullArgument(authorization, "authorization");
		validateInput(authorization, "authorization");
		CentralAuthorization result = (CentralAuthorization) authorizationDao
				.get(authorizationDao.save(authorization));
		return verifyUserRelatedEntityResult(authorization, result);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CentralChargePoint> chargePointsForUser(Long userId) {
		return chargePointDao.findAllForOwner(userId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<CentralChargePoint, Long> listChargePointsForUser(Long userId,
			@Nullable CentralChargePointFilter filter) {
		var f = new BasicOcppFilter(filter);
		f.setUserId(requireNonNullArgument(userId, "userId"));
		return chargePointDao.findFiltered(f);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CentralChargePoint saveChargePoint(CentralChargePoint chargePoint) {
		chargePoint = requireNonNullArgument(chargePoint, "chargePoint");
		validateInput(chargePoint, "chargePoint");
		CentralChargePoint result = (CentralChargePoint) chargePointDao
				.get(chargePointDao.save(chargePoint));
		return verifyUserRelatedEntityResult(chargePoint, result);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CentralChargePoint chargePointForUser(Long userId, Long id) {
		return entityForId(id, () -> chargePointDao.get(userId, id));
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteUserChargePoint(Long userId, Long id) {
		chargePointDao.delete(userId, id);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public CentralChargePointConnector chargePointConnectorForUser(Long userId,
			ChargePointConnectorKey id) {
		return entityForId(requireNonNullArgument(id, "id"),
				() -> connectorDao.get(requireNonNullArgument(userId, "userId"), id));
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteUserChargePointConnector(Long userId, ChargePointConnectorKey id) {
		connectorDao.delete(requireNonNullArgument(userId, "userId"), requireNonNullArgument(id, "id"));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CentralChargePointConnector> chargePointConnectorsForUser(Long userId) {
		return connectorDao.findAllForOwner(requireNonNullArgument(userId, "userId"));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<CentralChargePointConnector> chargePointConnectorsForUser(Long userId,
			long chargePointId) {
		return connectorDao.findByChargePointId(requireNonNullArgument(userId, "userId"), chargePointId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public CentralChargePointConnector saveChargePointConnector(CentralChargePointConnector entity) {
		entity = requireNonNullArgument(entity, "entity");
		validateInput(entity, "connector");

		// the connector DAO does not verify the owner, so the user must have the charge point
		chargePointForUser(entity.getUserId(), nonnull(entity.getId(), "ID").getChargePointId());

		return (CentralChargePointConnector) nonnull(connectorDao.get(connectorDao.save(entity)),
				"Entity");
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public ChargePointSettings chargePointSettingsForUser(Long userId, Long chargePointId) {
		return entityForId(chargePointId, () -> chargePointSettingsDao.get(userId, chargePointId));
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteUserChargePointSettings(Long userId, Long chargePointId) {
		chargePointSettingsDao.delete(userId, chargePointId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<ChargePointSettings> chargePointSettingsForUser(Long userId) {
		return chargePointSettingsDao.findAllForOwner(userId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public ChargePointSettings saveChargePointSettings(ChargePointSettings settings) {
		settings = requireNonNullArgument(settings, "settings");
		validateInput(settings, "settings");
		ChargePointSettings result = chargePointSettingsDao.get(chargePointSettingsDao.save(settings));
		return verifyUserRelatedEntityResult(settings, result);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable UserSettings settingsForUser(Long userId) {
		return userSettingsDao.get(userId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteUserSettings(Long userId) {
		userSettingsDao.delete(userId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public UserSettings saveSettings(UserSettings settings) {
		settings = requireNonNullArgument(settings, "settings");
		validateInput(settings, "settings");
		return nonnull(userSettingsDao.get(userSettingsDao.save(settings)), "Entity");
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable ChargeSession chargeSessionForUser(Long userId, UUID sessionId) {
		return chargeSessionDao.get(sessionId, userId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<ChargeSession> incompleteChargeSessionsForChargePoint(Long userId,
			Long chargePointId) {
		return chargeSessionDao.getIncompleteChargeSessionsForUserForChargePoint(userId, chargePointId);
	}

	// a transaction is required for the driver to stream the results, instead of reading them all
	// into memory first
	@Transactional(readOnly = true, propagation = Propagation.REQUIRED)
	@Override
	public void findFilteredChargePointStatus(ChargePointStatusFilter filter,
			FilteredResultsProcessor<ChargePointStatus> processor,
			@Nullable List<SortDescriptor> sortDescriptors, @Nullable Long offset, @Nullable Integer max)
			throws IOException {
		validateInput(filter, "filter", getChargePointStatusFilterValidator());
		chargePointStatusDao.findFilteredStream(filter, processor, sortDescriptors, offset, max);
	}

	// a transaction is required for the driver to stream the results, instead of reading them all
	// into memory first
	@Transactional(readOnly = true, propagation = Propagation.REQUIRED)
	@Override
	public void findFilteredChargePointActionStatus(ChargePointActionStatusFilter filter,
			FilteredResultsProcessor<ChargePointActionStatus> processor,
			@Nullable List<SortDescriptor> sortDescriptors, @Nullable Long offset, @Nullable Integer max)
			throws IOException {
		validateInput(filter, "filter", getChargePointActionStatusFilterValidator());
		chargePointActionStatusDao.findFilteredStream(filter, processor, sortDescriptors, offset, max);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<ChargeSession, UUID> findFilteredChargeSessions(ChargeSessionFilter filter) {
		return chargeSessionDao.findFiltered(filter);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public boolean endChargeSession(Long userId, UUID sessionId, ChargeSessionEndReason reason,
			@Nullable String endAuthId) {
		return chargeSessionDao.endSession(userId, sessionId, reason, endAuthId);
	}

	/**
	 * Get the validator.
	 *
	 * @return the validator
	 */
	public final @Nullable Validator getValidator() {
		return validator;
	}

	/**
	 * Set the validator to validate model objects with.
	 *
	 * @param validator
	 *        the validator to set
	 */
	public final void setValidator(@Nullable Validator validator) {
		this.validator = validator;
	}

	/**
	 * Get the charge point status filter validator.
	 *
	 * @return the validator
	 * @since 2.1
	 */
	public final @Nullable Validator getChargePointStatusFilterValidator() {
		return chargePointStatusFilterValidator;
	}

	/**
	 * Set the charge point status filter validator.
	 *
	 * @param chargePointStatusFilterValidator
	 *        the validator to set
	 * @since 2.1
	 */
	public final void setChargePointStatusFilterValidator(
			@Nullable Validator chargePointStatusFilterValidator) {
		this.chargePointStatusFilterValidator = chargePointStatusFilterValidator;
	}

	/**
	 * Get the charge point action status filter validator.
	 *
	 * @return the validator
	 * @since 2.1
	 */
	public final @Nullable Validator getChargePointActionStatusFilterValidator() {
		return chargePointActionStatusFilterValidator;
	}

	/**
	 * Set the charge point action status filter validator.
	 *
	 * @param chargePointActionStatusFilterValidator
	 *        the validator to set
	 * @since 2.1
	 */
	public final void setChargePointActionStatusFilterValidator(
			@Nullable Validator chargePointActionStatusFilterValidator) {
		this.chargePointActionStatusFilterValidator = chargePointActionStatusFilterValidator;
	}

}
