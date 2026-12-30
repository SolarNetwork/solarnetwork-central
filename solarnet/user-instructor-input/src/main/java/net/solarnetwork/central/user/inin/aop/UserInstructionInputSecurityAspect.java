/* ==================================================================
 * UserInstructionInputSecurityAspect.java - 29/03/2024 9:37:06 am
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

package net.solarnetwork.central.user.inin.aop;

import static net.solarnetwork.central.inin.config.SolarNetInstructionInputConfiguration.INSTRUCTION_INPUT_REQUEST;
import static net.solarnetwork.central.inin.config.SolarNetInstructionInputConfiguration.INSTRUCTION_INPUT_RESPONSE;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.domain.UserIdRelated;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.inin.dao.BasicFilter;
import net.solarnetwork.central.inin.dao.CredentialConfigurationDao;
import net.solarnetwork.central.inin.dao.EndpointAuthConfigurationDao;
import net.solarnetwork.central.inin.dao.EndpointConfigurationDao;
import net.solarnetwork.central.inin.dao.TransformConfigurationDao;
import net.solarnetwork.central.inin.domain.CredentialConfiguration;
import net.solarnetwork.central.inin.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.inin.domain.EndpointConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.RequestTransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.ResponseTransformConfiguration;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.AuthorizationSupport;
import net.solarnetwork.central.security.SecurityPolicyUtils;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz;
import net.solarnetwork.central.user.inin.domain.CredentialConfigurationInput;
import net.solarnetwork.central.user.inin.domain.EndpointAuthConfigurationInput;
import net.solarnetwork.central.user.inin.domain.EndpointConfigurationInput;
import net.solarnetwork.central.user.inin.domain.InstructionInputConfigurationInput;
import net.solarnetwork.central.user.inin.domain.TransformConfigurationInput.RequestTransformConfigurationInput;
import net.solarnetwork.central.user.inin.domain.TransformConfigurationInput.ResponseTransformConfigurationInput;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Security enforcing AOP aspect for {@link UserInstructionInputBiz}.
 *
 * @author matt
 * @version 1.1
 */
@Aspect
@Component
public class UserInstructionInputSecurityAspect extends AuthorizationSupport {

	private final CredentialConfigurationDao credentialDao;
	private final TransformConfigurationDao<RequestTransformConfiguration> requestTransformDao;
	private final TransformConfigurationDao<ResponseTransformConfiguration> responseTransformDao;
	private final EndpointConfigurationDao endpointDao;
	private final EndpointAuthConfigurationDao endpointAuthDao;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 * @param credentialDao
	 *        the credential DAO
	 * @param requestTransformDao
	 *        the request transform DAO
	 * @param responseTransformDao
	 *        the response transform DAO
	 * @param endpointDao
	 *        the endpoint DAO
	 * @param endpointAuthDao
	 *        the endpoint authorization DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserInstructionInputSecurityAspect(SolarNodeOwnershipDao nodeOwnershipDao,
			CredentialConfigurationDao credentialDao,
			@Qualifier(INSTRUCTION_INPUT_REQUEST) TransformConfigurationDao<RequestTransformConfiguration> requestTransformDao,
			@Qualifier(INSTRUCTION_INPUT_RESPONSE) TransformConfigurationDao<ResponseTransformConfiguration> responseTransformDao,
			EndpointConfigurationDao endpointDao, EndpointAuthConfigurationDao endpointAuthDao) {
		super(nodeOwnershipDao);
		this.credentialDao = requireNonNullArgument(credentialDao, "credentialDao");
		this.requestTransformDao = requireNonNullArgument(requestTransformDao, "requestTransformDao");
		this.responseTransformDao = requireNonNullArgument(responseTransformDao, "responseTransformDao");
		this.endpointDao = requireNonNullArgument(endpointDao, "endpointDao");
		this.endpointAuthDao = requireNonNullArgument(endpointAuthDao, "endpointAuthDao");
	}

	/**
	 * Match methods like {@code *ForUser(userId, ...)}.
	 *
	 * @param userId
	 *        the user ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz.*ForUser(..)) && args(userId,..)")
	public void readForUserId(Long userId) {
	}

	/**
	 * Match methods like {@code *ForId(userKey, ...)}.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz.*ForId(..)) && args(userKey,..)")
	public void readForUserKey(UserIdRelated userKey) {
	}

	/**
	 * Match methods like {@code *ForUser(userKey, ...)}.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz.*Configuration(..)) && args(userKey,..)")
	public void updateConfigurationForUserKey(UserIdRelated userKey) {
	}

	/**
	 * Match preview transform.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz.previewTransform(..)) && args(userKey,..)")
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
	@Pointcut("execution(* net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz.saveConfiguration(..)) && args(userKey,input)")
	public void saveConfiguration(UserIdRelated userKey,
			InstructionInputConfigurationInput<?, ?> input) {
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
	@Pointcut("execution(* net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz.enableConfiguration(..)) && args(userKey,*,type)")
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
	@Pointcut("execution(* net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz.deleteConfiguration(..)) && args(userKey,type)")
	public void deleteConfiguration(UserIdRelated userKey, Class<?> type) {
	}

	@Before(value = "readForUserId(userId)", argNames = "userId")
	public void userIdReadAccessCheck(Long userId) {
		requireUserReadAccess(userId);
	}

	@Before(value = "readForUserKey(userKey)", argNames = "userKey")
	public void userKeyReadAccessCheck(UserIdRelated userKey) {
		requireUserReadAccess(userKey != null ? userKey.getUserId() : null);
	}

	/**
	 * Restrict what a token with a security policy can preview.
	 *
	 * <p>
	 * The policy must allow some of the user metadata of the endpoint, if that
	 * has any. The transforms get only the values the policy allows.
	 * </p>
	 *
	 * @param userKey
	 *        the key of the endpoint
	 */
	@Before(value = "previewTransform(userKey)", argNames = "userKey")
	public void previewAccessCheck(UserIdRelated userKey) {
		requireUserReadAccess(userKey != null ? userKey.getUserId() : null);
		if ( SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			return;
		}
		if ( userKey instanceof UserUuidPK pk ) {
			final EndpointConfiguration endpoint = endpointDao.get(pk);
			if ( endpoint != null ) {
				requireUserMetadataPathAccess(endpoint.getUserMetadataPath());
			}
		}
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
	 * The nodes and user metadata path of an endpoint must be allowed by the
	 * policy. An endpoint without nodes gets them from its request transform,
	 * so they are verified for each post, with the policy of the token the
	 * endpoint was saved with.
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
			InstructionInputConfigurationInput<?, ?> input) {
		requireUserWriteAccess(userKey.getUserId());
		if ( SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			return;
		}
		requireChangeAccess(userKey, switch (input) {
			case CredentialConfigurationInput _ -> CredentialConfiguration.class;
			case RequestTransformConfigurationInput _ -> RequestTransformConfiguration.class;
			case ResponseTransformConfigurationInput _ -> ResponseTransformConfiguration.class;
			case EndpointConfigurationInput _ -> EndpointConfiguration.class;
			case EndpointAuthConfigurationInput _ -> EndpointAuthConfiguration.class;
			default -> input.getClass();
		}, true);
		if ( input instanceof EndpointConfigurationInput endpoint ) {
			final Set<Long> nodeIds = endpoint.getNodeIds();
			if ( nodeIds != null ) {
				for ( Long nodeId : nodeIds ) {
					requireNodeWriteAccess(nodeId);
				}
			}
			requireUserMetadataPathAccess(endpoint.getUserMetadataPath());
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
	 * Require the active security policy to allow some user metadata at a path.
	 *
	 * @param path
	 *        the path; a blank path is for no metadata
	 * @throws AuthorizationException
	 *         if access is denied
	 */
	private void requireUserMetadataPathAccess(@Nullable String path) {
		final SecurityPolicy policy = getActiveSecurityPolicy();
		if ( policy == null || path == null || path.isBlank()
				|| SecurityPolicyUtils.metadataPathMayBeAllowed(policy.getUserMetadataPaths(), path) ) {
			return;
		}
		log.warn("Access DENIED to user metadata {} for token {}; policy restriction", path,
				SecurityUtils.currentTokenId());
		throw new AuthorizationException(Reason.ACCESS_DENIED, path);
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
				&& (CredentialConfiguration.class.isAssignableFrom(type)
						|| TransformConfiguration.class.isAssignableFrom(type)) ) {
			if ( !pk.entityIdIsAssigned() ) {
				if ( !creatable ) {
					throw changeDenied(userKey);
				}
			} else if ( CredentialConfiguration.class.isAssignableFrom(type) ) {
				requireCredentialChangeAccess(pk);
			} else if ( RequestTransformConfiguration.class.isAssignableFrom(type) ) {
				requireTransformChangeAccess(pk, requestTransformDao.get(pk),
						EndpointConfiguration::getRequestTransformId);
			} else if ( ResponseTransformConfiguration.class.isAssignableFrom(type) ) {
				requireTransformChangeAccess(pk, responseTransformDao.get(pk),
						EndpointConfiguration::getResponseTransformId);
			} else {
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

	private void requireTransformChangeAccess(UserLongCompositePK id,
			@Nullable TransformConfiguration<?> transform,
			Function<EndpointConfiguration, @Nullable Long> transformIdFn) {
		if ( transform == null ) {
			return;
		}
		requireSavedTokenAccess(transform.getTokenId(), id.getEntityId());

		for ( EndpointConfiguration endpoint : endpointDao.findAll(id.getUserId(), null) ) {
			if ( id.getEntityId().equals(transformIdFn.apply(endpoint)) ) {
				requireSavedTokenAccess(endpoint.getTokenId(), endpoint.getEndpointId());
			}
		}
	}

}
