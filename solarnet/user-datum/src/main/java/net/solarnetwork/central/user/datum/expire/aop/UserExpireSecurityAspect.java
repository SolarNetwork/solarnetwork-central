/* ==================================================================
 * UserExpireSecurityAspect.java - 9/07/2018 11:01:02 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.datum.expire.aop;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.dao.UserRelatedEntity;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumFilter;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumId;
import net.solarnetwork.central.domain.EntityConstants;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationSupport;
import net.solarnetwork.central.security.SecurityPolicyEnforcer;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.datum.expire.support.ExpireSecurityPolicyEnforcer;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Security enforcing AOP aspect for {@link UserExpireBiz}
 *
 * @author matt
 * @version 2.3
 */
@Aspect
@Component
public class UserExpireSecurityAspect extends AuthorizationSupport {

	private final ExpireUserDataConfigurationDao dataConfigDao;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 * @param dataConfigDao
	 *        the data configuration DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 * @since 2.3
	 */
	public UserExpireSecurityAspect(SolarNodeOwnershipDao nodeOwnershipDao,
			ExpireUserDataConfigurationDao dataConfigDao) {
		super(nodeOwnershipDao);
		this.dataConfigDao = requireNonNullArgument(dataConfigDao, "dataConfigDao");
		AntPathMatcher antMatch = new AntPathMatcher();
		antMatch.setCachePatterns(false);
		antMatch.setCaseSensitive(true);
		setPathMatcher(antMatch);
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.*Biz.*ForUser(..)) && args(userId,..)")
	public void actionForUser(Long userId) {
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz.save*(..)) && args(config,..)")
	public void saveConfiguration(UserRelatedEntity<?> config) {
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz.delete*(..)) && args(config,..)")
	public void deleteConfiguration(UserRelatedEntity<?> config) {
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz.*ForConfiguration(..)) && args(config,..)")
	public void actionForConfiguration(UserRelatedEntity<?> config) {
	}

	/**
	 * Match the method that views one configuration.
	 *
	 * @since 2.3
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz.configurationForUser(..))")
	public void viewConfiguration() {
	}

	/**
	 * Match the method that lists configurations.
	 *
	 * @since 2.3
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz.configurationsForUser(..))")
	public void listConfigurations() {
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.UserDatumDeleteBiz.*(..)) && args(filter,..)")
	public void actionForDatumFilter(GeneralNodeDatumFilter filter) {

	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.UserDatumDeleteBiz.deleteDatum(..)) && args(userId,..)")
	public void deleteDatum(Long userId) {
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.expire.biz.UserDatumDeleteBiz.deleteDatum(..)) && args(userId,ids,..)")
	public void deleteDatumIds(Long userId, Set<ObjectDatumId> ids) {
	}

	@Before(value = "actionForUser(userId)", argNames = "userId")
	public void actionForUserCheck(Long userId) {
		requireUserReadAccess(userId);
	}

	@Before(value = "deleteDatum(userId)", argNames = "userId")
	public void writeActionForUserCheck(Long userId) {
		requireUserWriteAccess(userId);
	}

	/**
	 * Check access to save, delete, or preview a configuration.
	 *
	 * <p>
	 * The active security policy, if there is one, must allow all the datum the
	 * configuration applies to, both as given and as it is saved now, so that
	 * the configuration of other datum cannot be taken over.
	 * </p>
	 *
	 * @param config
	 *        the configuration to check
	 */
	@Before(value = "saveConfiguration(config) || deleteConfiguration(config) || actionForConfiguration(config)",
			argNames = "config")
	public void saveConfigurationCheck(UserRelatedEntity<?> config) {
		final Long userId = (config != null ? config.getUserId() : null);
		requireUserWriteAccess(userId);

		final ExpireSecurityPolicyEnforcer enforcer = expirePolicyEnforcer();
		if ( !enforcer.restrictsDatum() ) {
			return;
		}
		requireConfigurationAccess(enforcer, config);
		if ( config instanceof ExpireUserDataConfiguration c && c.getId() != null
				&& EntityConstants.isAssigned(c.getId()) ) {
			final ExpireUserDataConfiguration existing = dataConfigDao.get(c.getId(), c.getUserId());
			if ( existing != null ) {
				requireConfigurationAccess(enforcer, existing);
			}
		}
	}

	/**
	 * Check that the security token of the active actor can change a stored
	 * configuration.
	 *
	 * <p>
	 * A token with a restricted policy can only change configurations that were
	 * saved with the same token.
	 * </p>
	 *
	 * @param config
	 *        the configuration to save or delete
	 * @since 2.3
	 */
	@Before(value = "saveConfiguration(config) || deleteConfiguration(config)", argNames = "config")
	public void changeConfigurationCheck(UserRelatedEntity<?> config) {
		requireUserWriteAccess(config.getUserId());
		if ( config instanceof ExpireUserDataConfiguration c && c.getId() != null
				&& EntityConstants.isAssigned(c.getId()) ) {
			final ExpireUserDataConfiguration existing = dataConfigDao.get(c.getId(), c.getUserId());
			if ( existing != null ) {
				requireSavedTokenAccess(existing.getTokenId(), c.getId());
			}
		}
	}

	/**
	 * Check access to a configuration that is viewed.
	 *
	 * @param config
	 *        the configuration, or {@code null}
	 * @since 2.3
	 */
	@AfterReturning(pointcut = "viewConfiguration()", returning = "config", argNames = "config")
	public void viewConfigurationCheck(@Nullable Object config) {
		final ExpireSecurityPolicyEnforcer enforcer = expirePolicyEnforcer();
		if ( config != null && enforcer.restrictsDatum() ) {
			requireConfigurationAccess(enforcer, config);
		}
	}

	/**
	 * Remove the configurations the active security policy does not allow from
	 * a list.
	 *
	 * @param pjp
	 *        the join point
	 * @return the allowed configurations
	 * @throws Throwable
	 *         if any error occurs
	 * @since 2.3
	 */
	@Around("listConfigurations()")
	public @Nullable Object listConfigurationsCheck(ProceedingJoinPoint pjp) throws Throwable {
		final Object result = pjp.proceed();
		final ExpireSecurityPolicyEnforcer enforcer = expirePolicyEnforcer();
		if ( !(result instanceof List<?> list) || !enforcer.restrictsDatum() ) {
			return result;
		}
		return list.stream()
				.filter(e -> e instanceof ExpireUserDataConfiguration c && enforcer.allows(c)).toList();
	}

	private ExpireSecurityPolicyEnforcer expirePolicyEnforcer() {
		return new ExpireSecurityPolicyEnforcer(getActiveSecurityPolicy(),
				SecurityUtils.currentTokenId());
	}

	private void requireConfigurationAccess(ExpireSecurityPolicyEnforcer enforcer, Object config) {
		if ( config instanceof ExpireUserDataConfiguration c ) {
			enforcer.requireAllowed(c);
			return;
		}
		// do not allow what cannot be verified
		log.warn("Access DENIED to {} for {}: policy restriction", config,
				SecurityUtils.currentTokenId());
		throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, config);
	}

	/**
	 * Check access to a datum filter, and restrict it to the active security
	 * policy.
	 *
	 * @param pjp
	 *        the join point
	 * @param filter
	 *        the filter to check
	 * @return the result
	 * @throws Throwable
	 *         if any error occurs
	 * @since 2.2
	 */
	@SuppressWarnings("ReferenceEquality")
	@Around(value = "actionForDatumFilter(filter)", argNames = "pjp,filter")
	public Object datumFilterAccessCheck(ProceedingJoinPoint pjp, GeneralNodeDatumFilter filter)
			throws Throwable {
		final GeneralNodeDatumFilter f = datumFilterCheck(filter);
		if ( f == filter ) {
			return pjp.proceed();
		}
		final @Nullable Object[] args = pjp.getArgs();
		args[0] = f;
		return pjp.proceed(args);
	}

	/**
	 * Check access to a datum filter.
	 *
	 * @param filter
	 *        the filter to check
	 * @return the filter to use, restricted to the nodes and sources of the
	 *         active security policy
	 */
	public GeneralNodeDatumFilter datumFilterCheck(GeneralNodeDatumFilter filter) {
		final Long userId = (filter != null ? filter.getUserId() : null);
		requireUserWriteAccess(userId);

		final Long[] nodeIds = (filter != null ? filter.getNodeIds() : null);
		if ( nodeIds != null ) {
			for ( Long nodeId : nodeIds ) {
				requireNodeWriteAccess(nodeId);
			}
		}
		return nonnull(policyEnforcerCheck(filter, true), "Restricted filter");
	}

	/**
	 * Restrict the datum IDs to delete to the active security policy.
	 *
	 * <p>
	 * IDs the policy does not allow are removed from the set to delete. If the
	 * policy allows none of them, access is denied.
	 * </p>
	 *
	 * @param pjp
	 *        the join point
	 * @param userId
	 *        the user ID
	 * @param ids
	 *        the datum IDs to delete
	 * @return the deleted datum IDs
	 * @throws Throwable
	 *         if any error occurs
	 * @since 2.2
	 */
	@SuppressWarnings("ReferenceEquality")
	@Around(value = "deleteDatumIds(userId, ids)", argNames = "pjp,userId,ids")
	public Object deleteDatumIdsAccessCheck(ProceedingJoinPoint pjp, Long userId, Set<ObjectDatumId> ids)
			throws Throwable {
		final Set<ObjectDatumId> allowed = policyRestrictedDatumIds(ids);
		if ( allowed == ids ) {
			return pjp.proceed();
		}
		final @Nullable Object[] args = pjp.getArgs();
		args[1] = allowed;
		return pjp.proceed(args);
	}

	/**
	 * Restrict a set of datum IDs to those allowed by the active security
	 * policy.
	 *
	 * <p>
	 * The policy is applied to the node and source of the datum that would be
	 * deleted. When an ID has a stream ID then only that decides the datum to
	 * delete, so the node and source are those of the stream, not those of the
	 * ID. The kind of an ID is not considered, because only node datum are ever
	 * deleted. IDs that are not fully specified never delete anything, and are
	 * removed.
	 * </p>
	 *
	 * @param ids
	 *        the datum IDs to restrict
	 * @return the allowed datum IDs, or {@code ids} if the policy does not
	 *         restrict nodes or sources
	 * @throws AuthorizationException
	 *         if the policy allows none of the fully specified IDs
	 */
	private Set<ObjectDatumId> policyRestrictedDatumIds(Set<ObjectDatumId> ids) {
		final SecurityPolicy policy = getActiveSecurityPolicy();
		if ( ids == null || ids.isEmpty() || policy == null
				|| (isEmpty(policy.getNodeIds()) && isEmpty(policy.getSourceIds())) ) {
			return ids;
		}

		final Set<ObjectDatumId> result = new LinkedHashSet<>(ids.size());
		final List<ObjectDatumId> completeIds = ids.stream().filter(ObjectDatumId::isFullySpecified)
				.toList();
		if ( completeIds.isEmpty() ) {
			return result;
		}

		// resolve the node and source of the datum each ID would delete
		final UUID[] streamIds = completeIds.stream().map(ObjectDatumId::getStreamId)
				.filter(Objects::nonNull).distinct().toArray(UUID[]::new);
		final Map<UUID, ObjectDatumStreamMetadataId> streams = (streamIds.length > 0
				? getNodeOwnershipDao().getDatumStreamMetadataIds(streamIds)
				: Collections.emptyMap());
		final Map<ObjectDatumId, NodeSource> targets = new LinkedHashMap<>(completeIds.size());
		for ( ObjectDatumId id : completeIds ) {
			final NodeSource target = deleteTarget(id, streams);
			if ( target != null ) {
				targets.put(id, target);
			}
		}

		final Authentication authentication = SecurityUtils.getCurrentAuthentication();
		final Object principal = (authentication != null ? authentication.getPrincipal() : null);
		if ( !targets.isEmpty() ) {
			// verify as a whole: the enforcer denies access if none are allowed
			final var enforcer = new SecurityPolicyEnforcer(policy, principal, null, getPathMatcher());
			final Set<Long> okNodeIds = verified(enforcer.verifyNodeIds(
					targets.values().stream().map(NodeSource::nodeId).distinct().toArray(Long[]::new)));
			final Set<String> okSourceIds = verified(enforcer.verifySourceIds(targets.values().stream()
					.map(NodeSource::sourceId).distinct().toArray(String[]::new)));
			for ( Entry<ObjectDatumId, NodeSource> e : targets.entrySet() ) {
				final NodeSource target = e.getValue();
				if ( okNodeIds.contains(target.nodeId()) && okSourceIds.contains(target.sourceId()) ) {
					result.add(e.getKey());
				}
			}
		}
		if ( result.isEmpty() ) {
			log.warn("Access DENIED to delete datum {} for {}: policy restriction", completeIds,
					principal);
			throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, completeIds);
		}
		return result;
	}

	/**
	 * The node and source of a datum.
	 */
	private record NodeSource(Long nodeId, String sourceId) {
	}

	/**
	 * Get the node and source of the datum an ID would delete.
	 *
	 * @param id
	 *        the fully specified datum ID
	 * @param streams
	 *        the known datum streams
	 * @return the node and source, or {@code null} if {@code id} has a stream
	 *         ID that is not a known node datum stream
	 */
	private static @Nullable NodeSource deleteTarget(ObjectDatumId id,
			Map<UUID, ObjectDatumStreamMetadataId> streams) {
		final UUID streamId = id.getStreamId();
		if ( streamId == null ) {
			return new NodeSource(nonnull(id.getObjectId(), "Node ID"),
					nonnull(id.getSourceId(), "Source ID"));
		}
		final ObjectDatumStreamMetadataId stream = streams.get(streamId);
		return (stream != null && stream.getKind() == ObjectDatumKind.Node
				? new NodeSource(stream.getObjectId(), stream.getSourceId())
				: null);
	}

	private static boolean isEmpty(@Nullable Set<?> set) {
		return (set == null || set.isEmpty());
	}

	private static <T> Set<T> verified(T @Nullable [] values) {
		return (values != null ? Set.of(values) : Collections.emptySet());
	}

}
