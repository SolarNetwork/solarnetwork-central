/* ==================================================================
 * UserDatumInputSecurityAspect.java - 25/02/2024 12:12:22 pm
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

package net.solarnetwork.central.user.din.aop;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.UUID;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.din.dao.BasicFilter;
import net.solarnetwork.central.din.dao.CredentialConfigurationDao;
import net.solarnetwork.central.din.dao.EndpointAuthConfigurationDao;
import net.solarnetwork.central.din.dao.EndpointConfigurationDao;
import net.solarnetwork.central.din.dao.TransformConfigurationDao;
import net.solarnetwork.central.din.domain.CredentialConfiguration;
import net.solarnetwork.central.din.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.din.domain.TransformConfiguration;
import net.solarnetwork.central.domain.UserIdRelated;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.AuthorizationSupport;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.din.biz.UserDatumInputBiz;
import net.solarnetwork.central.user.din.domain.CredentialConfigurationInput;
import net.solarnetwork.central.user.din.domain.DatumInputConfigurationInput;
import net.solarnetwork.central.user.din.domain.EndpointAuthConfigurationInput;
import net.solarnetwork.central.user.din.domain.EndpointConfigurationInput;
import net.solarnetwork.central.user.din.domain.TransformConfigurationInput;

/**
 * Security enforcing AOP aspect for {@link UserDatumInputBiz}.
 *
 * @author matt
 * @version 1.1
 */
@Aspect
@Component
public class UserDatumInputSecurityAspect extends AuthorizationSupport {

	private final CredentialConfigurationDao credentialDao;
	private final TransformConfigurationDao transformDao;
	private final EndpointConfigurationDao endpointDao;
	private final EndpointAuthConfigurationDao endpointAuthDao;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 * @param credentialDao
	 *        the credential DAO
	 * @param transformDao
	 *        the transform DAO
	 * @param endpointDao
	 *        the endpoint DAO
	 * @param endpointAuthDao
	 *        the endpoint authorization DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserDatumInputSecurityAspect(SolarNodeOwnershipDao nodeOwnershipDao,
			CredentialConfigurationDao credentialDao, TransformConfigurationDao transformDao,
			EndpointConfigurationDao endpointDao, EndpointAuthConfigurationDao endpointAuthDao) {
		super(nodeOwnershipDao);
		this.credentialDao = requireNonNullArgument(credentialDao, "credentialDao");
		this.transformDao = requireNonNullArgument(transformDao, "transformDao");
		this.endpointDao = requireNonNullArgument(endpointDao, "endpointDao");
		this.endpointAuthDao = requireNonNullArgument(endpointAuthDao, "endpointAuthDao");
		AntPathMatcher antMatch = new AntPathMatcher();
		antMatch.setCachePatterns(false);
		antMatch.setCaseSensitive(true);
		setPathMatcher(antMatch);
	}

	/**
	 * Match methods like {@code *ForUser(userId, ...)}.
	 *
	 * @param userId
	 *        the user ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.din.biz.UserDatumInputBiz.*ForUser(..)) && args(userId,..)")
	public void readForUserId(Long userId) {
	}

	/**
	 * Match methods like {@code *ForId(userKey, ...)}.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.din.biz.UserDatumInputBiz.*ForId(..)) && args(userKey,..)")
	public void readForUserKey(UserIdRelated userKey) {
	}

	/**
	 * Match methods like {@code *ForUser(userKey, ...)}.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.din.biz.UserDatumInputBiz.*Configuration(..)) && args(userKey,..)")
	public void updateConfigurationForUserKey(UserIdRelated userKey) {
	}

	/**
	 * Match preview transform.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.din.biz.UserDatumInputBiz.previewTransform(..)) && args(userKey,..)")
	public void previewTransform(UserIdRelated userKey) {
	}

	/**
	 * Match the method that saves a configuration.
	 *
	 * @param userKey
	 *        the user key
	 * @param input
	 *        the configuration to save
	 * @since 1.1
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.din.biz.UserDatumInputBiz.saveConfiguration(..)) && args(userKey,input)")
	public void saveConfiguration(UserIdRelated userKey, DatumInputConfigurationInput<?, ?> input) {
	}

	/**
	 * Match the method that enables or disables configurations.
	 *
	 * @param userKey
	 *        the user key
	 * @param type
	 *        the configuration type
	 * @since 1.1
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.din.biz.UserDatumInputBiz.enableConfiguration(..)) && args(userKey,*,type)")
	public void enableConfiguration(UserIdRelated userKey, Class<?> type) {
	}

	/**
	 * Match the method that deletes configurations.
	 *
	 * @param userKey
	 *        the user key
	 * @param type
	 *        the configuration type
	 * @since 1.1
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.din.biz.UserDatumInputBiz.deleteConfiguration(..)) && args(userKey,type)")
	public void deleteConfiguration(UserIdRelated userKey, Class<?> type) {
	}

	@Before(value = "readForUserId(userId)", argNames = "userId")
	public void userIdReadAccessCheck(Long userId) {
		requireUserReadAccess(userId);
	}

	@Before(value = "readForUserKey(userKey) || previewTransform(userKey)", argNames = "userKey")
	public void userKeyReadAccessCheck(UserIdRelated userKey) {
		requireUserReadAccess(userKey != null ? userKey.getUserId() : null);
	}

	@Before(value = "updateConfigurationForUserKey(userKey)", argNames = "userKey")
	public void userKeyWriteAccessCheck(UserIdRelated userKey) {
		requireUserWriteAccess(userKey != null ? userKey.getUserId() : null);
	}

	/**
	 * Restrict what a token with a security policy can save.
	 *
	 * <p>
	 * A configuration can be updated only with the token that last saved it.
	 * The node and source of an endpoint must be allowed by the policy. An
	 * endpoint without a node or source gets them from each post, so they are
	 * verified then, with the policy of the token the endpoint was saved with.
	 * </p>
	 *
	 * @param userKey
	 *        the key of the configuration
	 * @param input
	 *        the configuration to save
	 * @since 1.1
	 */
	@Before(value = "saveConfiguration(userKey, input)", argNames = "userKey,input")
	public void saveConfigurationAccessCheck(UserIdRelated userKey,
			DatumInputConfigurationInput<?, ?> input) {
		requireUserWriteAccess(userKey.getUserId());
		if ( SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			return;
		}
		requireChangeAccess(userKey, switch (input) {
			case CredentialConfigurationInput _ -> CredentialConfiguration.class;
			case TransformConfigurationInput _ -> TransformConfiguration.class;
			case EndpointConfigurationInput _ -> EndpointConfiguration.class;
			case EndpointAuthConfigurationInput _ -> EndpointAuthConfiguration.class;
			default -> input.getClass();
		}, true);
		if ( input instanceof EndpointConfigurationInput endpoint ) {
			if ( endpoint.getNodeId() != null ) {
				requireNodeWriteAccess(endpoint.getNodeId());
			}
			// a blank source ID is saved as none
			if ( endpoint.getSourceId() != null && !endpoint.getSourceId().isBlank() ) {
				requireSourceAccess(endpoint.getSourceId());
			}
		}
	}

	/**
	 * Restrict what a token with a security policy can enable, disable, or
	 * delete to what was last saved with the same token.
	 *
	 * @param userKey
	 *        the key of the configuration
	 * @param type
	 *        the configuration type
	 * @since 1.1
	 */
	@Before(value = "enableConfiguration(userKey, type) || deleteConfiguration(userKey, type)",
			argNames = "userKey,type")
	public void changeConfigurationAccessCheck(UserIdRelated userKey, Class<?> type) {
		requireUserWriteAccess(userKey.getUserId());
		if ( SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			return;
		}
		requireChangeAccess(userKey, type, false);
	}

	/**
	 * Require the active token to be the one that last saved a configuration,
	 * and all endpoints that use it.
	 *
	 * <p>
	 * Without the check of the endpoints, a token could change what an endpoint
	 * saved otherwise accepts or produces, by changing a credential or
	 * transform of its own that the endpoint uses. Endpoint authorizations are
	 * part of their endpoint.
	 * </p>
	 *
	 * @param userKey
	 *        the key of the configuration
	 * @param type
	 *        the configuration type
	 * @param creatable
	 *        {@code true} if a key without an assigned ID is for a new
	 *        configuration, {@code false} if it is for all configurations
	 * @throws AuthorizationException
	 *         if access is denied
	 */
	private void requireChangeAccess(UserIdRelated userKey, Class<?> type, boolean creatable) {
		if ( userKey instanceof UserUuidLongCompositePK pk && pk.groupIdIsAssigned()
				&& EndpointAuthConfiguration.class.isAssignableFrom(type) ) {
			requireEndpointChangeAccess(pk.getUserId(), pk.getGroupId());
		} else if ( userKey instanceof UserUuidPK pk
				&& EndpointConfiguration.class.isAssignableFrom(type) ) {
			if ( pk.uuidIsAssigned() ) {
				requireEndpointChangeAccess(pk.getUserId(), pk.getUuid());
			} else if ( !creatable ) {
				throw changeDenied(userKey);
			}
		} else if ( userKey instanceof UserLongCompositePK pk
				&& CredentialConfiguration.class.isAssignableFrom(type) ) {
			if ( pk.entityIdIsAssigned() ) {
				requireCredentialChangeAccess(pk);
			} else if ( !creatable ) {
				throw changeDenied(userKey);
			}
		} else if ( userKey instanceof UserLongCompositePK pk
				&& TransformConfiguration.class.isAssignableFrom(type) ) {
			if ( pk.entityIdIsAssigned() ) {
				requireTransformChangeAccess(pk);
			} else if ( !creatable ) {
				throw changeDenied(userKey);
			}
		} else {
			// do not allow what cannot be verified
			throw changeDenied(userKey);
		}
	}

	private AuthorizationException changeDenied(UserIdRelated userKey) {
		log.warn("Access DENIED to change {} for token {}; policy restriction", userKey,
				SecurityUtils.currentTokenId());
		return new AuthorizationException(Reason.ACCESS_DENIED, userKey);
	}

	private void requireEndpointChangeAccess(Long userId, UUID endpointId) {
		final EndpointConfiguration endpoint = endpointDao.get(new UserUuidPK(userId, endpointId));
		if ( endpoint != null ) {
			requireSavedTokenAccess(endpoint.getTokenId(), endpointId);
		}
	}

	private void requireCredentialChangeAccess(UserLongCompositePK id) {
		final CredentialConfiguration credential = credentialDao.get(id);
		if ( credential == null ) {
			return;
		}
		requireSavedTokenAccess(credential.getTokenId(), id.getEntityId());

		final var filter = new BasicFilter();
		filter.setUserId(id.getUserId());
		filter.setCredentialId(id.getEntityId());
		for ( EndpointAuthConfiguration auth : endpointAuthDao.findFiltered(filter) ) {
			requireEndpointChangeAccess(id.getUserId(), auth.getEndpointId());
		}
	}

	private void requireTransformChangeAccess(UserLongCompositePK id) {
		final TransformConfiguration transform = transformDao.get(id);
		if ( transform == null ) {
			return;
		}
		requireSavedTokenAccess(transform.getTokenId(), id.getEntityId());

		for ( EndpointConfiguration endpoint : endpointDao.findAll(id.getUserId(), null) ) {
			if ( id.getEntityId().equals(endpoint.getTransformId()) ) {
				requireSavedTokenAccess(endpoint.getTokenId(), endpoint.getEndpointId());
			}
		}
	}

}
