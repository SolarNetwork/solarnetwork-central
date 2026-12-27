/* ==================================================================
 * AuthorizationSupport.java - Oct 3, 2014 4:24:23 PM
 *
 * Copyright 2007-2014 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.security;

import static net.solarnetwork.central.security.AuthorizationException.Reason.ACCESS_DENIED;
import static net.solarnetwork.central.security.AuthorizationException.Reason.UNKNOWN_OBJECT;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.util.PathMatcher;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Helper class for authorization needs, e.g. aspect implementations.
 *
 * @author matt
 * @version 2.4
 */
public class AuthorizationSupport {

	private final SolarNodeOwnershipDao nodeOwnershipDao;
	private @Nullable PathMatcher pathMatcher;

	protected final Logger log = LoggerFactory.getLogger(getClass());

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the ownership DAO to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public AuthorizationSupport(SolarNodeOwnershipDao nodeOwnershipDao) {
		super();
		this.nodeOwnershipDao = requireNonNullArgument(nodeOwnershipDao, "nodeOwnershipDao");
	}

	/**
	 * Get the {@link SolarNodeOwnershipDao}.
	 *
	 * @return The {@link SolarNodeOwnershipDao}.
	 */
	public SolarNodeOwnershipDao getNodeOwnershipDao() {
		return nodeOwnershipDao;
	}

	/**
	 * Require the active user have "write" access to a given node ID. If the
	 * active user is not authorized, a {@link AuthorizationException} will be
	 * thrown.
	 *
	 * @param nodeId
	 *        the node ID to check
	 * @throws AuthorizationException
	 *         if the authorization check fails
	 */
	protected void requireNodeWriteAccess(@Nullable Long nodeId) {
		requireNodeWriteAccess(nodeId, log);
	}

	/**
	 * Require the active user have "write" access to a given node ID. If the
	 * active user is not authorized, a {@link AuthorizationException} will be
	 * thrown.
	 *
	 * @param nodeId
	 *        the node ID to check
	 * @param log
	 *        the logger to use
	 * @throws AuthorizationException
	 *         if the authorization check fails
	 * @since 1.1
	 */
	public void requireNodeWriteAccess(@Nullable Long nodeId, Logger log) {
		final SolarNodeOwnership ownership = (nodeId != null
				? nodeOwnershipDao.ownershipForNodeId(nodeId)
				: null);
		if ( ownership == null ) {
			log.warn("Access DENIED to node {}; owner not found", nodeId);
			throw new AuthorizationException(UNKNOWN_OBJECT, nodeId);
		}

		final SecurityActor actor;
		try {
			actor = SecurityUtils.getCurrentActor();
		} catch ( BasicSecurityException e ) {
			log.warn("Access DENIED to node {} for non-authenticated user", nodeId);
			throw new AuthorizationException(ACCESS_DENIED, nodeId);
		}

		// node requires authentication
		if ( actor instanceof SecurityNode node ) {
			if ( ownership.isArchived() ) {
				throw new AuthorizationException(UNKNOWN_OBJECT, nodeId);
			}
			if ( !node.getNodeId().equals(nodeId) ) {
				log.warn("Access DENIED to node {} for node {}; wrong node", nodeId, node.getNodeId());
				throw new AuthorizationException(ACCESS_DENIED, nodeId);
			}
			return;
		}

		if ( actor instanceof SecurityUser user ) {
			if ( !user.getUserId().equals(ownership.getUserId()) ) {
				log.warn("Access DENIED to node {} for user {}; wrong user", nodeId, user.getEmail());
				throw new AuthorizationException(ACCESS_DENIED, nodeId);
			}
			return;
		}

		if ( actor instanceof SecurityToken token ) {
			if ( SecurityTokenType.User.equals(token.getTokenType()) ) {
				// node must be owned by token user
				if ( !token.getUserId().equals(ownership.getUserId()) ) {
					log.warn("Access DENIED to node {} for token {}; wrong user", nodeId,
							token.getToken());
					throw new AuthorizationException(ACCESS_DENIED, nodeId);
				}
				if ( token.getPolicy() != null && token.getPolicy().getNodeIds() != null
						&& !token.getPolicy().getNodeIds().contains(nodeId) ) {
					// policy specifies nodes, so policy must include the requested node ID
					log.warn("Access DENIED to node {} for token {}; node not included", nodeId,
							token.getToken());
					throw new AuthorizationException(ACCESS_DENIED, nodeId);
				}
				return;
			}
		}

		log.warn("Access DENIED to node {} for actor {}", nodeId, actor);
		throw new AuthorizationException(ACCESS_DENIED, nodeId);
	}

	/**
	 * Require the active user have "read" access to a given node ID. If the
	 * active user is not authorized, a {@link AuthorizationException} will be
	 * thrown.
	 *
	 * @param nodeId
	 *        the node ID to check
	 * @throws AuthorizationException
	 *         if the authorization check fails
	 */
	protected void requireNodeReadAccess(@Nullable Long nodeId) {
		requireNodeReadAccess(nodeId, log);
	}

	/**
	 * Require the active user have "read" access to a given node ID. If the
	 * active user is not authorized, a {@link AuthorizationException} will be
	 * thrown.
	 *
	 * @param nodeId
	 *        the node ID to check
	 * @param log
	 *        the logger to use
	 * @throws AuthorizationException
	 *         if the authorization check fails
	 * @since 1.1
	 */
	public void requireNodeReadAccess(@Nullable Long nodeId, Logger log) {
		final SolarNodeOwnership ownership = (nodeId != null
				? nodeOwnershipDao.ownershipForNodeId(nodeId)
				: null);
		if ( ownership == null ) {
			log.warn("Access DENIED to node {}; owner not found", nodeId);
			throw new AuthorizationException(UNKNOWN_OBJECT, nodeId);
		}
		if ( !ownership.isRequiresAuthorization() ) {
			return;
		}

		final SecurityActor actor;
		try {
			actor = SecurityUtils.getCurrentActor();
		} catch ( BasicSecurityException e ) {
			log.warn("Access DENIED to node {} for non-authenticated user", nodeId);
			throw new AuthorizationException(ACCESS_DENIED, nodeId);
		}

		// node requires authentication
		if ( actor instanceof SecurityNode node ) {
			if ( ownership.isArchived() ) {
				throw new AuthorizationException(UNKNOWN_OBJECT, nodeId);
			}
			if ( !node.getNodeId().equals(nodeId) ) {
				log.warn("Access DENIED to node {} for node {}; wrong node", nodeId, node.getNodeId());
				throw new AuthorizationException(ACCESS_DENIED, nodeId);
			}
			return;
		}

		if ( actor instanceof SecurityUser user ) {
			if ( !user.getUserId().equals(ownership.getUserId()) ) {
				log.warn("Access DENIED to node {} for user {}; wrong user", nodeId, user.getEmail());
				throw new AuthorizationException(ACCESS_DENIED, nodeId);
			}
			return;
		}

		if ( actor instanceof SecurityToken token ) {
			if ( SecurityTokenType.ReadNodeData.equals(token.getTokenType()) ) {
				if ( ownership.isArchived() ) {
					throw new AuthorizationException(UNKNOWN_OBJECT, nodeId);
				}
			}
			// node must be owned by token user
			if ( !token.getUserId().equals(ownership.getUserId()) ) {
				log.warn("Access DENIED to node {} for token {}; wrong user", nodeId, token.getToken());
				throw new AuthorizationException(ACCESS_DENIED, nodeId);
			}
			if ( token.getPolicy() != null && token.getPolicy().getNodeIds() != null
					&& !token.getPolicy().getNodeIds().contains(nodeId) ) {
				// policy specifies nodes, so policy must include the requested node ID
				log.warn("Access DENIED to node {} for token {}; node not included", nodeId,
						token.getToken());
				throw new AuthorizationException(ACCESS_DENIED, nodeId);
			}
			return;
		}

		log.warn("Access DENIED to node {} for actor {}", nodeId, actor);
		throw new AuthorizationException(ACCESS_DENIED, nodeId);
	}

	/**
	 * Require the active user have "write" access to a given user ID. If the
	 * active user is not authorized, a {@link AuthorizationException} will be
	 * thrown.
	 *
	 * @param userId
	 *        the user ID to check
	 * @throws AuthorizationException
	 *         if the authorization check fails
	 */
	protected void requireUserWriteAccess(@Nullable Long userId) {
		requireUserWriteAccess(userId, log);
	}

	/**
	 * Require the active user have "write" access to a given user ID. If the
	 * active user is not authorized, a {@link AuthorizationException} will be
	 * thrown.
	 *
	 * @param userId
	 *        the user ID to check
	 * @param log
	 *        the logger to use
	 * @throws AuthorizationException
	 *         if the authorization check fails
	 * @since 1.1
	 */
	public void requireUserWriteAccess(@Nullable Long userId, Logger log) {
		final SecurityActor actor;
		try {
			actor = SecurityUtils.getCurrentActor();
		} catch ( BasicSecurityException e ) {
			log.warn("Access DENIED to user {} for non-authenticated user", userId);
			throw new AuthorizationException(ACCESS_DENIED, userId);
		}

		if ( actor instanceof SecurityUser user ) {
			if ( !user.getUserId().equals(userId) ) {
				log.warn("Access DENIED to user {} for user {}; wrong user", userId, user.getEmail());
				throw new AuthorizationException(ACCESS_DENIED, userId);
			}
			return;
		}

		if ( actor instanceof SecurityToken token ) {
			if ( SecurityTokenType.User.equals(token.getTokenType()) ) {
				// user token, so user ID must match node user's ID
				if ( !token.getUserId().equals(userId) ) {
					log.warn("Access DENIED to user {} for token {}; wrong user", userId,
							token.getToken());
					throw new AuthorizationException(ACCESS_DENIED, userId);
				}
				return;
			}
		}

		log.warn("Access DENIED to user {} for actor {}", userId, actor);
		throw new AuthorizationException(ACCESS_DENIED, userId);
	}

	/**
	 * Get a {@link SecurityPolicy} for the active user, if available.
	 *
	 * @return The active user's policy, or {@code null}.
	 */
	public @Nullable SecurityPolicy getActiveSecurityPolicy() {
		return SecurityUtils.getActiveSecurityPolicy();
	}

	/**
	 * Require the active user to have an unrestricted policy, or no policy at
	 * all.
	 * 
	 * @since 2.1
	 */
	public void requireUnrestrictedSecurityPolicy() {
		if ( !SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, SecurityUtils.currentTokenId());
		}
	}

	/**
	 * Require the active user to not have any node ID restriction in a security
	 * policy.
	 * 
	 * @since 2.2
	 */
	public void requireUnrestrictedNodeSecurityPolicy() {
		final SecurityPolicy policy = getActiveSecurityPolicy();
		if ( policy == null ) {
			return;
		}
		if ( policy.getNodeIds() != null && !policy.getNodeIds().isEmpty() ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, SecurityUtils.currentTokenId());
		}
	}

	/**
	 * Require the active user to not have any source ID restriction in a
	 * security policy.
	 * 
	 * @since 2.2
	 */
	public void requireUnrestrictedSourceSecurityPolicy() {
		final SecurityPolicy policy = getActiveSecurityPolicy();
		if ( policy == null ) {
			return;
		}
		if ( policy.getSourceIds() != null && !policy.getSourceIds().isEmpty() ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, SecurityUtils.currentTokenId());
		}
	}

	/**
	 * Require the security policy of the active user to allow access to a given
	 * source ID.
	 *
	 * <p>
	 * When the policy restricts source IDs then a source ID pattern is never
	 * allowed, as that could match sources the policy does not allow.
	 * </p>
	 *
	 * @param sourceId
	 *        the source ID to check
	 * @throws AuthorizationException
	 *         if the policy restricts source IDs and does not allow
	 *         {@code sourceId}
	 * @since 2.4
	 */
	public void requireSourceAccess(@Nullable String sourceId) {
		final SecurityPolicy policy = getActiveSecurityPolicy();
		if ( policy == null || policy.getSourceIds() == null || policy.getSourceIds().isEmpty() ) {
			return;
		}
		final Authentication authentication = SecurityUtils.getCurrentAuthentication();
		final Object principal = (authentication != null ? authentication.getPrincipal() : null);
		if ( sourceId == null || (pathMatcher != null && pathMatcher.isPattern(sourceId)) ) {
			log.warn("Access DENIED to source {} for {}: policy restriction", sourceId, principal);
			throw new AuthorizationException(ACCESS_DENIED, sourceId);
		}
		new SecurityPolicyEnforcer(policy, principal, null, pathMatcher)
				.verifySourceIds(new String[] { sourceId });
	}

	/**
	 * Require the active actor to be allowed to change something that was saved
	 * along with the ID of the security token used to save it.
	 *
	 * <p>
	 * Things that are saved to be used later, such as a schedule to do
	 * something, are restricted to the security policy of the token they were
	 * saved with. A token with a restricted policy can thus only change what
	 * was saved with the same token, or else it could make use of what another
	 * token is allowed. A token with an unrestricted policy, or an actor that
	 * is not a token, can change everything.
	 * </p>
	 *
	 * @param savedTokenId
	 *        the ID of the token used to save the object to change, or
	 *        {@code null} if it was not saved with a token
	 * @param id
	 *        the ID of the object to change
	 * @throws AuthorizationException
	 *         if the active actor is a token with a restricted policy that is
	 *         not {@code savedTokenId}
	 * @since 2.4
	 */
	public void requireSavedTokenAccess(@Nullable String savedTokenId, @Nullable Object id) {
		if ( SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			return;
		}
		final String tokenId = SecurityUtils.currentTokenId();
		if ( tokenId == null || !tokenId.equals(savedTokenId) ) {
			log.warn("Access DENIED to {} for token {}; saved with token {}", id, tokenId, savedTokenId);
			throw new AuthorizationException(ACCESS_DENIED, id);
		}
	}

	/**
	 * Require the active user have "read" access to a given user ID. If the
	 * active user is not authorized, a {@link AuthorizationException} will be
	 * thrown.
	 *
	 * @param userId
	 *        the user ID to check
	 * @throws AuthorizationException
	 *         if the authorization check fails
	 */
	protected void requireUserReadAccess(@Nullable Long userId) {
		requireUserReadAccess(userId, log);
	}

	/**
	 * Require the active user have "read" access to a given user ID. If the
	 * active user is not authorized, a {@link AuthorizationException} will be
	 * thrown.
	 *
	 * @param userId
	 *        the user ID to check
	 * @param log
	 *        the logger to use
	 * @throws AuthorizationException
	 *         if the authorization check fails
	 * @since 1.1
	 */
	public void requireUserReadAccess(@Nullable Long userId, Logger log) {
		final SecurityActor actor;
		try {
			actor = SecurityUtils.getCurrentActor();
		} catch ( BasicSecurityException e ) {
			log.warn("Access DENIED to user {} for non-authenticated user", userId);
			throw new AuthorizationException(ACCESS_DENIED, userId);
		}

		// node requires authentication
		if ( actor instanceof SecurityNode node ) {
			final SolarNodeOwnership ownership = (node.getNodeId() != null
					? nodeOwnershipDao.ownershipForNodeId(node.getNodeId())
					: null);
			if ( ownership == null ) {
				log.warn("Access DENIED to user {} for node {}; not found", userId, node.getNodeId());
				throw new AuthorizationException(UNKNOWN_OBJECT, userId);
			}
			if ( !ownership.getUserId().equals(userId) ) {
				log.warn("Access DENIED to user {} for node {}; wrong node", userId, node.getNodeId());
				throw new AuthorizationException(ACCESS_DENIED, userId);
			}
			return;
		}

		if ( actor instanceof SecurityUser user ) {
			if ( !user.getUserId().equals(userId) ) {
				log.warn("Access DENIED to user {} for user {}; wrong user", userId, user.getEmail());
				throw new AuthorizationException(ACCESS_DENIED, userId);
			}
			return;
		}

		if ( actor instanceof SecurityToken token ) {
			// token, so user ID must match token owner's ID
			if ( !token.getUserId().equals(userId) ) {
				log.warn("Access DENIED to user {} for token {}; wrong user", userId, token.getToken());
				throw new AuthorizationException(ACCESS_DENIED, userId);
			}
			if ( SecurityTokenType.ReadNodeData.equals(token.getTokenType()) ) {
				// data token, the token must include a user metadata policy that can be enforced
				if ( token.getPolicy() == null || token.getPolicy().getUserMetadataPaths() == null
						|| token.getPolicy().getUserMetadataPaths().isEmpty() ) {
					log.warn(
							"Access DENIED to user {} for token {}; user metadata not included in policy",
							userId, token.getToken());
					throw new AuthorizationException(ACCESS_DENIED, userId);
				}
			}
			return;
		}

		log.warn("Access DENIED to user {} for actor {}", userId, actor);
		throw new AuthorizationException(ACCESS_DENIED, userId);
	}

	/**
	 * Enforce a security policy on a domain object and
	 * {@code SecurityPolicyMetadataType#Node} metadata type.
	 *
	 * @param <T>
	 *        the domain object type
	 * @param domainObject
	 *        The domain object to enforce the active policy on.
	 * @return the domain object to use, or {@code null} if {@code domainObject}
	 *         is {@code null}
	 * @throws AuthorizationException
	 *         If the policy check fails.
	 */
	public <T> @Nullable T policyEnforcerCheck(@Nullable T domainObject) {
		return policyEnforcerCheck(domainObject, SecurityPolicyMetadataType.Node);
	}

	/**
	 * Enforce a security policy on a domain object and
	 * {@code SecurityPolicyMetadataType#Node} metadata type.
	 *
	 * @param <T>
	 *        the domain object type
	 * @param domainObject
	 *        The domain object to enforce the active policy on.
	 * @return the domain object to use, or {@code null} if {@code domainObject}
	 *         is {@code null}
	 * @param writeAccess
	 *        {@code true} to require write-level access
	 * @throws AuthorizationException
	 *         If the policy check fails.
	 * @since 2.1
	 */
	public <T> @Nullable T policyEnforcerCheck(@Nullable T domainObject, boolean writeAccess) {
		return policyEnforcerCheck(domainObject, SecurityPolicyMetadataType.Node, writeAccess);
	}

	/**
	 * Enforce a security policy on a domain object or collection of domain
	 * objects.
	 *
	 * <p>
	 * The {@link FilterResults} API is supported, as is {@link List}.
	 * </p>
	 *
	 * @param <T>
	 *        the domain object type
	 * @param domainObject
	 *        The domain object to enforce the active policy on.
	 * @param metadataType
	 *        The metadata type to enforce the active policy on.
	 * @return the domain object to use, or {@code null} if {@code domainObject}
	 *         is {@code null}
	 * @throws AuthorizationException
	 *         If the policy check fails.
	 */
	public <T> @Nullable T policyEnforcerCheck(@Nullable T domainObject,
			SecurityPolicyMetadataType metadataType) {
		return policyEnforcerCheck(domainObject, metadataType, false);
	}

	/**
	 * Enforce a security policy on a domain object or collection of domain
	 * objects.
	 *
	 * <p>
	 * The {@link FilterResults} API is supported, as is {@link List}.
	 * </p>
	 *
	 * @param <T>
	 *        the domain object type
	 * @param domainObject
	 *        The domain object to enforce the active policy on.
	 * @param metadataType
	 *        The metadata type to enforce the active policy on.
	 * @param writeAccess
	 *        {@code true} to require write-level access
	 * @return the domain object to use, or {@code null} if {@code domainObject}
	 *         is {@code null}
	 * @throws AuthorizationException
	 *         If the policy check fails.
	 * @since 2.1
	 */
	public <T> @Nullable T policyEnforcerCheck(@Nullable T domainObject,
			SecurityPolicyMetadataType metadataType, boolean writeAccess) {
		Authentication authentication = SecurityUtils.getCurrentAuthentication();
		SecurityPolicy policy = getActiveSecurityPolicy();
		if ( domainObject == null ) {
			return domainObject;
		}

		final Object principal = (authentication != null ? authentication.getPrincipal() : null);

		if ( domainObject instanceof FilterResults<?, ?> filterResults ) {
			Collection<?> filteredObjects = policyEnforcedCollection(filterResults, policy, principal,
					metadataType, writeAccess);
			@SuppressWarnings({ "rawtypes", "unchecked" })
			T result = (T) new BasicFilterResults(filteredObjects, filterResults.getTotalResults(),
					filterResults.getStartingOffset(), filteredObjects.size());
			return result;
		} else if ( domainObject instanceof List<?> collectionResults ) {
			@SuppressWarnings("unchecked")
			T filteredObjects = (T) policyEnforcedCollection(collectionResults, policy, principal,
					metadataType, writeAccess);
			return filteredObjects;
		}

		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, principal, domainObject,
				pathMatcher, metadataType,
				(writeAccess ? this::requireNodeWriteAccess : this::requireNodeReadAccess),
				nodeOwnershipDao::getDatumStreamMetadataIds);
		if ( enforcer.verify() ) {
			return domainObject;
		}
		return SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
	}

	private Collection<?> policyEnforcedCollection(Iterable<?> input, @Nullable SecurityPolicy policy,
			@Nullable Object principal, SecurityPolicyMetadataType metadataType, boolean writeAccess) {
		List<Object> enforced = new ArrayList<>();
		for ( Object obj : input ) {
			SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, principal, obj,
					pathMatcher, metadataType,
					(writeAccess ? this::requireNodeWriteAccess : this::requireNodeReadAccess),
					nodeOwnershipDao::getDatumStreamMetadataIds);
			try {
				enforcer.verify();
			} catch ( AuthorizationException e ) {
				// element denied by the policy, so remove it from the results
				continue;
			}
			enforced.add(SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer));
		}
		return enforced;
	}

	/**
	 * Get the path matcher to use.
	 *
	 * @return the path matcher
	 */
	public @Nullable PathMatcher getPathMatcher() {
		return pathMatcher;
	}

	/**
	 * Set the path matcher to use.
	 *
	 * @param pathMatcher
	 *        the matcher to use
	 */
	public void setPathMatcher(@Nullable PathMatcher pathMatcher) {
		this.pathMatcher = pathMatcher;
	}

}
