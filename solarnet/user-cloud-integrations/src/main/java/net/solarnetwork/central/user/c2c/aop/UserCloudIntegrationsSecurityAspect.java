/* ==================================================================
 * UserCloudIntegrationsSecurityAspect.java - 30/09/2024 11:14:37 am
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

package net.solarnetwork.central.user.c2c.aop;

import static net.solarnetwork.central.c2c.support.CloudDatumStreamPolicyUtils.allowsSource;
import static net.solarnetwork.central.c2c.support.CloudDatumStreamPolicyUtils.policyNodeIds;
import static net.solarnetwork.central.c2c.support.CloudDatumStreamPolicyUtils.policySourceIds;
import static net.solarnetwork.central.datum.support.DatumUtils.SOURCE_ID_MATCHER;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationsFilter;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamIdRelated;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingIdRelated;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingRelated;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRelated;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSources;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationIdRelated;
import net.solarnetwork.central.c2c.support.CloudDatumStreamPolicyUtils;
import net.solarnetwork.central.common.dao.NodeCriteria;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao.MergeMode;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.domain.EntityConstants;
import net.solarnetwork.central.domain.NodeIdRelated;
import net.solarnetwork.central.domain.ObjectDatumIdRelated;
import net.solarnetwork.central.domain.UserIdRelated;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationSupport;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamMappingConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamSettingsEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudIntegrationConfigurationInput;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Datum;

/**
 * Security enforcing AOP aspect for {@link UserCloudIntegrationsBiz}.
 *
 * @author matt
 * @version 1.5
 */
@Aspect
@Component
@Profile(SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS)
public class UserCloudIntegrationsSecurityAspect extends AuthorizationSupport {

	private final CloudDatumStreamConfigurationDao datumStreamDao;
	private final CloudDatumStreamMappingConfigurationDao datumStreamMappingDao;
	private final CloudDatumStreamRakeTaskDao datumStreamRakeTaskDao;
	private final Collection<CloudIntegrationService> integrationServices;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 * @param datumStreamDao
	 *        the datum stream DAO
	 * @param datumStreamMappingDao
	 *        the datum stream mapping DAO
	 * @param datumStreamRakeTaskDao
	 *        the datum stream rake task DAO
	 * @param integrationServices
	 *        the integration services, to resolve the sources of datum streams
	 *        with
	 */
	public UserCloudIntegrationsSecurityAspect(SolarNodeOwnershipDao nodeOwnershipDao,
			CloudDatumStreamConfigurationDao datumStreamDao,
			CloudDatumStreamMappingConfigurationDao datumStreamMappingDao,
			CloudDatumStreamRakeTaskDao datumStreamRakeTaskDao,
			Collection<CloudIntegrationService> integrationServices) {
		super(nodeOwnershipDao);
		this.datumStreamDao = requireNonNullArgument(datumStreamDao, "datumStreamDao");
		this.datumStreamMappingDao = requireNonNullArgument(datumStreamMappingDao,
				"datumStreamMappingDao");
		this.datumStreamRakeTaskDao = requireNonNullArgument(datumStreamRakeTaskDao,
				"datumStreamRakeTaskDao");
		this.integrationServices = requireNonNullArgument(integrationServices, "integrationServices");
		setPathMatcher(SOURCE_ID_MATCHER);
	}

	/**
	 * Match read methods given a user-related identifier.
	 *
	 * @param userKey
	 *        the user related identifier
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.*ForId(..)) && args(userKey,..)")
	public void readForUserKey(UserIdRelated userKey) {
	}

	/**
	 * Match read methods given a user ID.
	 *
	 * @param userId
	 *        the user ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.*ForUser(..)) && args(userId,..)")
	public void readForUserId(Long userId) {
	}

	/**
	 * Match list methods given a user-related identifier.
	 *
	 * @param userKey
	 *        the user related identifier
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.list*(..)) && args(userKey,..)")
	public void listForUserKey(UserIdRelated userKey) {
	}

	/**
	 * Match list methods given a user ID.
	 *
	 * @param userId
	 *        the user ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.list*(..)) && args(userId,..)")
	public void listForUserId(Long userId) {
	}

	/**
	 * Match read methods given a user-related identifier.
	 *
	 * @param userId
	 *        the user ID
	 * @param filter
	 *        the search filter
	 * @param entityClass
	 *        the entity class
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.list*(..)) && args(userId,filter,entityClass)")
	public void listForUserIdAndFilterAndClass(Long userId, CloudIntegrationsFilter filter,
			Class<?> entityClass) {
	}

	/**
	 * Match datum stream poll and rake task list methods given a user ID and
	 * filter.
	 *
	 * @param userId
	 *        the user ID
	 * @param filter
	 *        the search filter
	 * @since 1.5
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.list*TasksForUser(..)) && args(userId,filter)")
	public void listTasksForUserIdAndFilter(Long userId, CloudIntegrationsFilter filter) {
	}

	/**
	 * Match merge methods given a user-related identifier.
	 *
	 * @param userKey
	 *        the user related identifier
	 * @param entityClass
	 *        the entity class
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.merge*(..)) && args(userKey,..,entityClass)")
	public void mergeForUserKeyAndClass(UserIdRelated userKey, Class<?> entityClass) {
	}

	/**
	 * Match replace methods given a configuration.
	 *
	 * @param userKey
	 *        the user key
	 * @param inputs
	 *        the list of entity inputs to save
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.replace*(..)) && args(userKey,inputs)")
	public void replaceEntityForUserKey(UserIdRelated userKey, List<?> inputs) {
	}

	/**
	 * Match update methods given an entity.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.update*(..)) && args(userKey,..)")
	public void updateEntityForUserKey(UserIdRelated userKey) {
	}

	/**
	 * Match save methods given an entity.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.save*(..)) && args(userKey,entity,..)")
	public void saveEntityForUserKey(UserIdRelated userKey, Object entity) {
	}

	/**
	 * Match save methods given a user ID.
	 *
	 * @param userId
	 *        the user ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.save*(..)) && args(userId,..)")
	public void saveEntityForUserId(Long userId) {
	}

	/**
	 * Match delete methods given an entity key.
	 *
	 * @param userKey
	 *        the user key
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.delete*(..)) && args(userKey)")
	public void deleteEntityForUserKey(UserIdRelated userKey) {
	}

	/**
	 * Match read methods given a user-related identifier.
	 *
	 * @param userKey
	 *        the user related identifier
	 * @param entityClass
	 *        the entity class
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.*ForId(..)) && args(userKey,entityClass)")
	public void readEntityForUserKeyAndClass(UserIdRelated userKey, Class<?> entityClass) {
	}

	/**
	 * Match delete methods given an entity key and entity class.
	 *
	 * @param userKey
	 *        the user key
	 * @param entityClass
	 *        the entity class
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.delete*(..)) && args(userKey,entityClass)")
	public void deleteEntityForUserKeyAndClass(UserIdRelated userKey, Class<?> entityClass) {
	}

	/**
	 * Match delete methods given a user ID.
	 *
	 * @param userId
	 *        the user ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.delete*(..)) && args(userId,..)")
	public void deleteEntityForUserId(Long userId) {
	}

	/**
	 * Match update methods given an entity key and entity class.
	 *
	 * @param userKey
	 *        the user key
	 * @param entityClass
	 *        the entity class
	 * @since 1.4
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.update*(..)) && args(userKey,..,entityClass)")
	public void updateEntityForUserKeyAndClass(UserIdRelated userKey, Class<?> entityClass) {
	}

	/**
	 * Match datum stream datum methods given a datum stream key.
	 *
	 * @param datumStreamId
	 *        the datum stream key
	 * @since 1.4
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.*DatumStreamDatum*(..)) && args(datumStreamId,..)")
	public void datumStreamDatumForDatumStreamKey(UserLongCompositePK datumStreamId) {
	}

	/**
	 * Match methods that change the poll or rake tasks of a datum stream given
	 * a datum stream key.
	 *
	 * @param datumStreamId
	 *        the datum stream key
	 * @since 1.5
	 */
	@Pointcut("""
			(  execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.*DatumStreamPollTask*(..))
			|| execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.*DatumStreamRakeTasks(..))
			) && args(datumStreamId,..)
			""")
	public void changeTasksForDatumStreamKey(UserLongCompositePK datumStreamId) {
	}

	/**
	 * Match methods that change a rake task given a rake task key.
	 *
	 * @param taskId
	 *        the rake task key
	 * @since 1.5
	 */
	@Pointcut("""
			(  execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.*DatumStreamRakeTask(..))
			|| execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.*DatumStreamRakeTaskState(..))
			) && args(taskId,..)
			""")
	public void changeRakeTaskForTaskKey(UserLongCompositePK taskId) {
	}

	/**
	 * Match methods that replace the properties of a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the datum stream mapping key
	 * @since 1.5
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.replaceDatumStreamPropertyConfiguration(..)) && args(datumStreamMappingId,..)")
	public void replacePropertiesForMappingKey(UserLongCompositePK datumStreamMappingId) {
	}

	/**
	 * Match methods that merge service properties given an entity key and merge
	 * mode.
	 *
	 * @param userKey
	 *        the user key
	 * @param mode
	 *        the merge mode
	 * @param serviceProperties
	 *        the service properties to merge
	 * @param entityClass
	 *        the entity class
	 * @since 1.5
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.mergeConfigurationServiceProperties(..)) && args(userKey,mode,serviceProperties,entityClass)")
	public void mergeServicePropertiesForUserKey(UserIdRelated userKey, MergeMode mode,
			Map<String, ?> serviceProperties, Class<?> entityClass) {
	}

	/**
	 * Match methods that fetch an access token for an integration.
	 *
	 * @param integrationId
	 *        the integration key
	 * @since 1.5
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz.fetchIntegrationAccessToken(..)) && args(integrationId,..)")
	public void fetchAccessTokenForIntegrationKey(UserLongCompositePK integrationId) {
	}

	/**
	 * Require read access to a datum stream.
	 *
	 * @param datumStreamId
	 *        the datum stream to verify
	 * @throws AuthorizationException
	 *         if access is denied
	 */
	public void requireDatumStreamReadAccess(UserLongCompositePK datumStreamId) {
		requireDatumStreamAccess(datumStreamId, this::requireNodeReadAccess);
	}

	/**
	 * Require write access to a datum stream.
	 *
	 * @param datumStreamId
	 *        the datum stream to verify
	 * @throws AuthorizationException
	 *         if access is denied
	 */
	public void requireDatumStreamWriteAccess(UserLongCompositePK datumStreamId) {
		requireDatumStreamAccess(datumStreamId, this::requireNodeWriteAccess);
	}

	private void requireDatumStreamAccess(final UserLongCompositePK datumStreamId,
			final Consumer<Long> nodeIdValidator) {
		if ( datumStreamId == null ) {
			return;
		}
		final CloudDatumStreamConfiguration conf = datumStreamDao.get(datumStreamId);
		if ( conf != null ) {
			requireDatumStreamAccess(conf, nodeIdValidator);
		}
	}

	private void requireDatumStreamAccess(final CloudDatumStreamConfiguration conf,
			final Consumer<Long> nodeIdValidator) {
		if ( conf.hasNodeId() ) {
			nodeIdValidator.accept(conf.nodeId());
		}
		if ( !policyAllowsSources(getActiveSecurityPolicy(), conf) ) {
			throw sourceAccessDenied(conf);
		}
	}

	/**
	 * Require write access to an existing datum stream, if the active policy
	 * restricts nodes or sources.
	 *
	 * <p>
	 * Without such a policy access to the node is not required, so users can
	 * always change what they own, for example after a node is transferred to
	 * another account.
	 * </p>
	 *
	 * @param datumStreamId
	 *        the datum stream to verify
	 * @throws AuthorizationException
	 *         if access is denied
	 */
	private void requirePolicyDatumStreamWriteAccess(final UserLongCompositePK datumStreamId) {
		if ( policyRestrictsDatumStreams(getActiveSecurityPolicy()) ) {
			requireDatumStreamWriteAccess(datumStreamId);
		}
	}

	/**
	 * Require a token with a restricted policy to change only the datum streams
	 * it saved itself.
	 *
	 * <p>
	 * A datum stream is used later with the policy of the token it was last
	 * saved with, so changing one that was saved without a token, or with
	 * another one, could make use of what that allows.
	 * </p>
	 */
	private void requireDatumStreamChangeAccess(final UserLongCompositePK datumStreamId) {
		if ( policyIsUnrestricted() ) {
			return;
		}
		requireAssignedId(datumStreamId.getEntityId());
		final CloudDatumStreamConfiguration conf = datumStreamDao.get(datumStreamId);
		if ( conf != null ) {
			requireSavedTokenAccess(conf.getTokenId(), conf.getConfigId());
		}
	}

	/**
	 * Require a token with a restricted policy to change only the mappings that
	 * are not used by any datum stream it did not save itself.
	 *
	 * <p>
	 * The expressions of a mapping are evaluated with the policy of the token
	 * each datum stream was last saved with, not the one the mapping was saved
	 * with.
	 * </p>
	 */
	private void requireDatumStreamMappingChangeAccess(final Long userId, final Long mappingId) {
		if ( policyIsUnrestricted() ) {
			return;
		}
		requireAssignedId(mappingId);
		for ( CloudDatumStreamConfiguration conf : datumStreamsForMapping(
				new UserLongCompositePK(userId, mappingId)) ) {
			if ( conf != null ) {
				requireSavedTokenAccess(conf.getTokenId(), mappingId);
			}
		}
	}

	/**
	 * Require an ID to be for a single entity, because an unassigned ID is for
	 * all the entities of the account.
	 */
	private void requireAssignedId(final @Nullable Long id) {
		if ( id == null || !EntityConstants.isAssigned(id) ) {
			log.warn("Access DENIED to all entities for token {}: policy restriction",
					SecurityUtils.currentTokenId());
			throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, id);
		}
	}

	private boolean policyIsUnrestricted() {
		return SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy());
	}

	private Iterable<CloudDatumStreamConfiguration> datumStreamsForMapping(
			final UserLongCompositePK datumStreamMappingId) {
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(datumStreamMappingId.getUserId());
		filter.setDatumStreamMappingId(datumStreamMappingId.getEntityId());
		return datumStreamDao.findFiltered(filter);
	}

	private AuthorizationException sourceAccessDenied(CloudDatumStreamConfiguration conf) {
		log.warn("Access DENIED to sources of cloud datum stream {} for token {}: policy restriction",
				conf.id().ident(), SecurityUtils.currentTokenId());
		return new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED,
				conf.id().ident());
	}

	private static boolean policyRestrictsDatumStreams(final @Nullable SecurityPolicy policy) {
		return !(policyNodeIds(policy).isEmpty() && policySourceIds(policy).isEmpty());
	}

	/**
	 * Test if a policy allows every source a datum stream can produce.
	 *
	 * <p>
	 * A datum stream that does not produce any source, or whose sources cannot
	 * be resolved, is not allowed by a policy that restricts sources.
	 * </p>
	 */
	private boolean policyAllowsSources(final @Nullable SecurityPolicy policy,
			final CloudDatumStreamConfiguration conf) {
		return policySourceIds(policy).isEmpty()
				|| CloudDatumStreamPolicyUtils.policyAllowsSources(policy, datumStreamSources(conf));
	}

	/**
	 * Test if a policy might allow any of the sources a datum stream can
	 * produce.
	 */
	private boolean policyMightAllowAnySource(final @Nullable SecurityPolicy policy,
			final CloudDatumStreamConfiguration conf) {
		return policySourceIds(policy).isEmpty() || CloudDatumStreamPolicyUtils
				.policyMightAllowAnySource(policy, datumStreamSources(conf));
	}

	private CloudDatumStreamSources datumStreamSources(final CloudDatumStreamConfiguration conf) {
		for ( CloudIntegrationService integrationService : integrationServices ) {
			for ( CloudDatumStreamService service : integrationService.datumStreamServices() ) {
				if ( conf.getServiceIdentifier().equals(service.getId()) ) {
					return service.datumStreamSources(conf);
				}
			}
		}
		return new CloudDatumStreamSources(Set.of(), Set.of());
	}

	/**
	 * Require read access to all datum streams referencing a datum stream
	 * mapping.
	 *
	 * @param datumStreamMappingId
	 *        the datum stream mapping to verify
	 * @throws AuthorizationException
	 *         if access is denied
	 */
	public void requireDatumStreamMappingReadAccess(UserLongCompositePK datumStreamMappingId) {
		requireDatumStreamMappingAccess(datumStreamMappingId, this::requireNodeReadAccess);
	}

	/**
	 * Require write access to all datum streams referencing a datum stream
	 * mapping.
	 *
	 * @param datumStreamMappingId
	 *        the datum stream mapping to verify
	 * @throws AuthorizationException
	 *         if access is denied
	 */
	public void requireDatumStreamMappingWriteAccess(UserLongCompositePK datumStreamMappingId) {
		requireDatumStreamMappingAccess(datumStreamMappingId, this::requireNodeWriteAccess);
	}

	private void requireDatumStreamMappingAccess(final UserLongCompositePK datumStreamMappingId,
			final Consumer<Long> nodeIdValidator) {
		if ( datumStreamMappingId == null ) {
			return;
		}
		for ( CloudDatumStreamConfiguration conf : datumStreamsForMapping(datumStreamMappingId) ) {
			if ( conf != null ) {
				requireDatumStreamAccess(conf, nodeIdValidator);
			}
		}
	}

	/**
	 * Require access to the datum stream mapping of a property, if the active
	 * policy restricts nodes or sources.
	 */
	private void requirePolicyPropertyAccess(final UserLongIntegerCompositePK propertyId,
			final Consumer<UserLongCompositePK> mappingValidator) {
		if ( policyRestrictsDatumStreams(getActiveSecurityPolicy()) ) {
			mappingValidator
					.accept(new UserLongCompositePK(propertyId.getUserId(), propertyId.getGroupId()));
		}
	}

	@Before(value = "readForUserKey(userKey)", argNames = "userKey")
	public void readForUserKeyAccessCheck(UserIdRelated userKey) {
		requireUserReadAccess(userKey != null ? userKey.getUserId() : null);
	}

	@Before(value = "readEntityForUserKeyAndClass(userKey,entityClass)",
			argNames = "userKey,entityClass")
	public void readEntityForUserKeyAndClassAccessCheck(UserIdRelated userKey, Class<?> entityClass) {
		// requireUserReadAccess already handled by userKeyReadAccessCheck() above
		if ( entityClass == null ) {
			return;
		}
		if ( CloudDatumStreamIdRelated.class.isAssignableFrom(entityClass)
				&& userKey instanceof UserLongCompositePK datumStreamId ) {
			requireDatumStreamReadAccess(datumStreamId);
		} else if ( CloudDatumStreamMappingIdRelated.class.isAssignableFrom(entityClass)
				&& userKey instanceof UserLongCompositePK mappingId ) {
			requireDatumStreamMappingReadAccess(mappingId);
		} else if ( userKey instanceof UserLongIntegerCompositePK propertyId ) {
			requirePolicyPropertyAccess(propertyId, this::requireDatumStreamMappingReadAccess);
		}
	}

	@Before(value = "readForUserId(userId)", argNames = "userId")
	public void readForUserIdAccessCheck(Long userId) {
		requireUserReadAccess(userId);
	}

	@Before(value = "listForUserId(userId)", argNames = "userId")
	public void listForUserIdAccessCheck(Long userId) {
		requireUserReadAccess(userId);
	}

	@Before(value = "listForUserKey(userKey)", argNames = "userKey")
	public void listForUserKeyAccessCheck(UserIdRelated userKey) {
		requireUserReadAccess(userKey != null ? userKey.getUserId() : null);
	}

	@Around(value = "listForUserIdAndFilterAndClass(userId,filter,entityClass)",
			argNames = "pjp,userId,filter,entityClass")
	public Object listForUserIdAndFilterAndClassAccessCheck(ProceedingJoinPoint pjp, Long userId,
			CloudIntegrationsFilter filter, Class<?> entityClass) throws Throwable {
		return proceedWithSecurityPolicyOnFilter(pjp, userId, filter, entityClass);
	}

	/**
	 * Restrict a list of datum stream tasks to the active policy's nodes and
	 * sources.
	 *
	 * @param pjp
	 *        the join point
	 * @param userId
	 *        the user ID
	 * @param filter
	 *        the search filter
	 * @return the list results
	 * @throws Throwable
	 *         if any error occurs
	 * @since 1.5
	 */
	@Around(value = "listTasksForUserIdAndFilter(userId,filter)", argNames = "pjp,userId,filter")
	public Object listTasksForUserIdAndFilterAccessCheck(ProceedingJoinPoint pjp, Long userId,
			CloudIntegrationsFilter filter) throws Throwable {
		return proceedWithSecurityPolicyOnFilter(pjp, userId, filter, CloudDatumStreamIdRelated.class);
	}

	private Object proceedWithSecurityPolicyOnFilter(ProceedingJoinPoint pjp, Long userId,
			@Nullable CloudIntegrationsFilter filter, @Nullable Class<?> entityClass) throws Throwable {
		final SecurityPolicy policy = getActiveSecurityPolicy();
		if ( !policyRestrictsDatumStreams(policy) ) {
			return pjp.proceed();
		}

		// requireUserReadAccess already handled by the list advice
		final CloudIntegrationsFilter nodeFilter = enforceSecurityPolicyOnFilter(policy, filter);

		final @Nullable Object[] args = pjp.getArgs();
		args[1] = restrictFilterToPolicyDatumStreams(policy, userId, nodeFilter, entityClass);
		return pjp.proceed(args);
	}

	/**
	 * Restrict a filter to the datum streams, or datum stream mappings, a
	 * policy allows.
	 *
	 * <p>
	 * The source IDs of a datum stream can not be compared to the policy in the
	 * database, because they depend on the service of the datum stream. The IDs
	 * of the allowed entities are used instead, so that pagination still works.
	 * </p>
	 */
	private @Nullable CloudIntegrationsFilter restrictFilterToPolicyDatumStreams(
			final @Nullable SecurityPolicy policy, final Long userId,
			final @Nullable CloudIntegrationsFilter filter, final @Nullable Class<?> entityClass) {
		if ( entityClass == null ) {
			return filter;
		}
		final boolean restrictsSources = !policySourceIds(policy).isEmpty();
		final BasicFilter result = new BasicFilter(filter);
		if ( CloudDatumStreamIdRelated.class.isAssignableFrom(entityClass) ) {
			if ( !restrictsSources ) {
				// nodes are already handled by the filter
				return filter;
			}
			final Set<Long> allowedIds = new LinkedHashSet<>();
			for ( CloudDatumStreamConfiguration conf : userDatumStreams(userId) ) {
				if ( policyAllowsSources(policy, conf) ) {
					allowedIds.add(conf.getConfigId());
				}
			}
			result.setDatumStreamIds(requestedIds(allowedIds, result.getDatumStreamIds()));
		} else if ( CloudDatumStreamPropertyConfiguration.class.isAssignableFrom(entityClass)
				|| (restrictsSources
						&& CloudDatumStreamMappingIdRelated.class.isAssignableFrom(entityClass)) ) {
			// like when viewing a mapping, all the datum streams that use it must be allowed
			final Set<Long> allowedIds = new LinkedHashSet<>();
			for ( CloudDatumStreamMappingConfiguration conf : datumStreamMappingDao.findAll(userId,
					null) ) {
				allowedIds.add(conf.getConfigId());
			}
			final Set<Long> policyNodeIds = policyNodeIds(policy);
			for ( CloudDatumStreamConfiguration conf : userDatumStreams(userId) ) {
				if ( conf.hasDatumStreamMappingId()
						&& !(policyAllowsSources(policy, conf) && (policyNodeIds.isEmpty()
								|| !conf.hasNodeId() || policyNodeIds.contains(conf.nodeId()))) ) {
					allowedIds.remove(conf.getDatumStreamMappingId());
				}
			}
			result.setDatumStreamMappingIds(requestedIds(allowedIds, result.getDatumStreamMappingIds()));
		} else {
			return filter;
		}
		return result;
	}

	private Iterable<CloudDatumStreamConfiguration> userDatumStreams(Long userId) {
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(userId);
		return datumStreamDao.findFiltered(filter);
	}

	private static Long[] requestedIds(Set<Long> allowedIds, Long @Nullable [] requestedIds) {
		if ( requestedIds != null && requestedIds.length > 0 ) {
			allowedIds.retainAll(Arrays.asList(requestedIds));
		}
		// an empty array would not restrict anything, so without any ID use one that never exists
		return (allowedIds.isEmpty() ? new Long[] { UserLongCompositePK.UNASSIGNED_ENTITY_ID }
				: allowedIds.toArray(Long[]::new));
	}

	private @Nullable CloudIntegrationsFilter enforceSecurityPolicyOnFilter(
			final @Nullable SecurityPolicy policy, final @Nullable CloudIntegrationsFilter filter) {
		final Set<Long> policyNodeIds = policyNodeIds(policy);
		if ( policyNodeIds.isEmpty() ) {
			// no node IDs to enforce
			return filter;
		}

		final Set<Long> filterNodeIds = (filter instanceof NodeCriteria c ? c.nodeIdsUnique()
				: Set.of());

		// create this if we need to modify the filter by populating node IDs
		BasicFilter replacementFilter = null;

		if ( filterNodeIds.isEmpty() ) {
			replacementFilter = new BasicFilter(filter);
			replacementFilter.setNodeIds(policyNodeIds.toArray(Long[]::new));
		} else {
			Set<Long> restrictedNodeIds = new LinkedHashSet<>(filterNodeIds);
			for ( Iterator<Long> itr = restrictedNodeIds.iterator(); itr.hasNext(); ) {
				if ( !policyNodeIds.contains(itr.next()) ) {
					itr.remove();
				}
			}
			if ( restrictedNodeIds.isEmpty() ) {
				// gave node IDs but none allowed by policy
				throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED,
						filterNodeIds);
			}
			if ( restrictedNodeIds.size() < filterNodeIds.size() ) {
				replacementFilter = new BasicFilter(filter);
				replacementFilter.setNodeIds(restrictedNodeIds.toArray(Long[]::new));
			}
		}

		return (replacementFilter != null ? replacementFilter : filter);
	}

	@Before(value = "replaceEntityForUserKey(userKey,inputs)", argNames = "userKey,inputs")
	public void replaceEntityAccessCheck(UserIdRelated userKey, List<?> inputs) {
		requireUserWriteAccess(userKey != null ? userKey.getUserId() : null);
		if ( inputs == null || inputs.isEmpty() ) {
			return;
		}
		Object input = inputs.getFirst();
		if ( input == null ) {
			return;
		}
		if ( input instanceof CloudDatumStreamRelated
				&& userKey instanceof UserLongCompositePK datumStreamId ) {
			requireDatumStreamWriteAccess(datumStreamId);
		} else if ( input instanceof CloudDatumStreamMappingRelated
				&& userKey instanceof UserLongCompositePK datumStreamMappingId ) {
			requireDatumStreamMappingWriteAccess(datumStreamMappingId);
		}
	}

	/**
	 * Require a restricted token to have write access to the datum streams of
	 * the mapping whose properties are being replaced, even if the replacement
	 * is empty.
	 *
	 * @param datumStreamMappingId
	 *        the datum stream mapping key
	 * @since 1.5
	 */
	@Before(value = "replacePropertiesForMappingKey(datumStreamMappingId)",
			argNames = "datumStreamMappingId")
	public void replacePropertiesAccessCheck(UserLongCompositePK datumStreamMappingId) {
		if ( policyRestrictsDatumStreams(getActiveSecurityPolicy()) ) {
			requireDatumStreamMappingWriteAccess(datumStreamMappingId);
		}
		requireDatumStreamMappingChangeAccess(datumStreamMappingId.getUserId(),
				datumStreamMappingId.getEntityId());
	}

	@Before(value = "saveEntityForUserKey(userKey, entity)", argNames = "userKey,entity")
	public void saveEntityAccessCheck(UserIdRelated userKey, Object entity) {
		final Long userId = userKey != null ? userKey.getUserId() : null;
		requireUserWriteAccess(userId);
		if ( userKey == null || userId == null ) {
			// this just to make null analysis happy: requireUserWriteAccess() would
			// have thrown exception if userKey was null
			return;
		}
		if ( entity instanceof CloudIntegrationConfigurationInput
				&& userKey instanceof UserLongCompositePK integrationId
				&& integrationId.entityIdIsAssigned() ) {
			// the same access as for any other change to an existing integration
			writeEntityForUserKeyAndClassAccessCheck(integrationId, CloudIntegrationConfiguration.class);
		}
		if ( entity instanceof CloudDatumStreamConfigurationInput input
				&& userKey instanceof UserLongCompositePK datumStreamId ) {
			requirePolicyDatumStreamSaveAccess(datumStreamId, input);
		}
		if ( entity instanceof NodeIdRelated id && id.getNodeId() != null ) {
			requireNodeWriteAccess(id.getNodeId());
		} else if ( entity instanceof ObjectDatumIdRelated id && id.hasNodeId() ) {
			requireNodeWriteAccess(id.nodeId());
		} else if ( entity instanceof CloudDatumStreamIdRelated id && id.hasDatumStreamId() ) {
			requireDatumStreamWriteAccess(new UserLongCompositePK(userId, id.datumStreamId()));
		} else if ( entity instanceof CloudDatumStreamRelated
				&& userKey instanceof UserLongCompositePK datumStreamId ) {
			requireDatumStreamWriteAccess(datumStreamId);
		} else if ( entity instanceof CloudDatumStreamMappingRelated
				&& userKey instanceof UserLongCompositePK mappingId ) {
			requireDatumStreamMappingWriteAccess(mappingId);
		} else if ( userKey instanceof UserLongIntegerCompositePK propertyId ) {
			requirePolicyPropertyAccess(propertyId, this::requireDatumStreamMappingWriteAccess);
		}

		if ( entity instanceof CloudDatumStreamConfigurationInput
				|| entity instanceof CloudDatumStreamSettingsEntityInput ) {
			if ( userKey instanceof UserLongCompositePK datumStreamId
					&& datumStreamId.entityIdIsAssigned() ) {
				requireDatumStreamChangeAccess(datumStreamId);
			}
		} else if ( entity instanceof CloudDatumStreamMappingConfigurationInput ) {
			if ( userKey instanceof UserLongCompositePK mappingId && mappingId.entityIdIsAssigned() ) {
				requireDatumStreamMappingChangeAccess(userId, mappingId.getEntityId());
			}
		} else if ( userKey instanceof UserLongIntegerCompositePK propertyId ) {
			requireDatumStreamMappingChangeAccess(userId, propertyId.getGroupId());
		}
	}

	private void requirePolicyDatumStreamSaveAccess(UserLongCompositePK datumStreamId,
			CloudDatumStreamConfigurationInput input) {
		if ( datumStreamId.allKeyComponentsAreAssigned() ) {
			// also verify the datum stream as it is now, so it can not be taken over
			requirePolicyDatumStreamWriteAccess(datumStreamId);
		}
		if ( policySourceIds(getActiveSecurityPolicy()).isEmpty() ) {
			return;
		}
		if ( input.getName() == null || input.getServiceIdentifier() == null
				|| input.getKind() == null ) {
			// not valid, so the sources can not be resolved
			throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED,
					datumStreamId.ident());
		}
		final CloudDatumStreamConfiguration conf = input.toEntity(datumStreamId, Instant.EPOCH);
		if ( !policyAllowsSources(getActiveSecurityPolicy(), conf) ) {
			throw sourceAccessDenied(conf);
		}
	}

	/**
	 * Require a restricted token to only change the service properties of a
	 * datum stream in a way that all its sources are still allowed.
	 *
	 * @param userKey
	 *        the user key
	 * @param mode
	 *        the merge mode
	 * @param serviceProperties
	 *        the service properties to merge
	 * @param entityClass
	 *        the entity class
	 * @since 1.5
	 */
	@Before(value = "mergeServicePropertiesForUserKey(userKey,mode,serviceProperties,entityClass)",
			argNames = "userKey,mode,serviceProperties,entityClass")
	public void mergeServicePropertiesAccessCheck(UserIdRelated userKey, MergeMode mode,
			Map<String, ?> serviceProperties, Class<?> entityClass) {
		// access to the existing datum stream already handled by writeEntityForUserKeyAndClassAccessCheck()
		final SecurityPolicy policy = getActiveSecurityPolicy();
		if ( policySourceIds(policy).isEmpty() || serviceProperties == null || entityClass == null
				|| !CloudDatumStreamConfiguration.class.isAssignableFrom(entityClass)
				|| !(userKey instanceof UserLongCompositePK datumStreamId) ) {
			return;
		}
		final CloudDatumStreamConfiguration conf = datumStreamDao.get(datumStreamId);
		if ( conf == null ) {
			return;
		}
		final CloudDatumStreamConfiguration merged = conf.copyWithId(conf.id());
		merged.setServiceProps(
				mergedMap(conf.getServiceProperties() != null ? conf.getServiceProperties() : Map.of(),
						serviceProperties, mode));
		if ( !policyAllowsSources(policy, merged) ) {
			throw sourceAccessDenied(merged);
		}
	}

	/**
	 * Merge maps in the same way as {@link ModifiableServicePropertiesDao}
	 * does.
	 */
	private static Map<String, Object> mergedMap(Map<?, ?> map, Map<?, ?> changes, MergeMode mode) {
		final Map<String, Object> result = new LinkedHashMap<>(map.size() + changes.size());
		map.forEach((k, v) -> result.put(String.valueOf(k), v));
		for ( Map.Entry<?, ?> e : changes.entrySet() ) {
			final String key = String.valueOf(e.getKey());
			final Object oldValue = result.get(key);
			Object newValue = e.getValue();
			if ( mode != MergeMode.Simple && oldValue instanceof Map<?, ?> m
					&& newValue instanceof Map<?, ?> c ) {
				newValue = mergedMap(m, c, mode);
			} else if ( mode == MergeMode.RecursiveObjectsAndArrays
					&& oldValue instanceof Collection<?> l && newValue instanceof Collection<?> c ) {
				final List<Object> list = new ArrayList<>(l);
				list.addAll(c);
				newValue = list;
			}
			result.put(key, newValue);
		}
		return result;
	}

	@Before(value = "saveEntityForUserId(userId)", argNames = "userId")
	public void saveEntityForUserAccessCheck(Long userId) {
		requireUserWriteAccess(userId);

		// also these are global settings so require an unrestricted token
		requireUnrestrictedSecurityPolicy();
	}

	@Before(value = "updateEntityForUserKey(userKey)", argNames = "userKey")
	public void updateEntityAccessCheck(UserIdRelated userKey) {
		requireUserWriteAccess(userKey != null ? userKey.getUserId() : null);
	}

	@Before(value = "deleteEntityForUserKey(userKey)", argNames = "userKey")
	public void deleteEntityAccessCheck(UserIdRelated userKey) {
		requireUserWriteAccess(userKey != null ? userKey.getUserId() : null);
	}

	@Before(value = """
			   deleteEntityForUserKeyAndClass(userKey,entityClass)
			|| mergeForUserKeyAndClass(userKey,entityClass)
			|| updateEntityForUserKeyAndClass(userKey,entityClass)
			""", argNames = "userKey,entityClass")
	public void writeEntityForUserKeyAndClassAccessCheck(UserIdRelated userKey, Class<?> entityClass) {
		requireUserWriteAccess(userKey != null ? userKey.getUserId() : null);
		if ( entityClass == null ) {
			return;
		}
		if ( CloudDatumStreamIdRelated.class.isAssignableFrom(entityClass)
				&& userKey instanceof UserLongCompositePK datumStreamId ) {
			requireDatumStreamWriteAccess(datumStreamId);
			requireDatumStreamChangeAccess(datumStreamId);
		} else if ( CloudDatumStreamMappingIdRelated.class.isAssignableFrom(entityClass)
				&& userKey instanceof UserLongCompositePK mappingId ) {
			requireDatumStreamMappingWriteAccess(mappingId);
			requireDatumStreamMappingChangeAccess(mappingId.getUserId(), mappingId.getEntityId());
		} else if ( CloudIntegrationIdRelated.class.isAssignableFrom(entityClass) ) {
			// require no node/source ID policy because integration has no direct association with either
			requireUnrestrictedNodeSecurityPolicy();
			requireUnrestrictedSourceSecurityPolicy();
		} else if ( userKey instanceof UserLongIntegerCompositePK propertyId ) {
			requirePolicyPropertyAccess(propertyId, this::requireDatumStreamMappingWriteAccess);
			requireDatumStreamMappingChangeAccess(propertyId.getUserId(), propertyId.getGroupId());
		}
	}

	/**
	 * Check access to fetch an access token.
	 *
	 * <p>
	 * An authorization code can only be used once, so the same access is
	 * required as to save the token.
	 * </p>
	 *
	 * @param integrationId
	 *        the integration key
	 * @since 1.5
	 */
	@Before(value = "fetchAccessTokenForIntegrationKey(integrationId)", argNames = "integrationId")
	public void fetchAccessTokenAccessCheck(UserLongCompositePK integrationId) {
		writeEntityForUserKeyAndClassAccessCheck(integrationId, CloudIntegrationConfiguration.class);
	}

	@Before(value = "deleteEntityForUserId(userId)", argNames = "userId")
	public void deleteFoUserIdAccessCheck(Long userId) {
		requireUserWriteAccess(userId);

		// also these are global settings so require an unrestricted token
		requireUnrestrictedSecurityPolicy();
	}

	/**
	 * Require a restricted token to have write access to the datum stream whose
	 * tasks are being changed.
	 *
	 * @param datumStreamId
	 *        the datum stream key
	 * @since 1.5
	 */
	@Before(value = "changeTasksForDatumStreamKey(datumStreamId)", argNames = "datumStreamId")
	public void changeTasksAccessCheck(UserLongCompositePK datumStreamId) {
		// requireUserWriteAccess already handled by the save, update, delete, and replace advice
		requirePolicyDatumStreamWriteAccess(datumStreamId);
	}

	/**
	 * Require a restricted token to have write access to the datum stream of
	 * the existing rake task that is being changed.
	 *
	 * @param taskId
	 *        the rake task key
	 * @since 1.5
	 */
	@Before(value = "changeRakeTaskForTaskKey(taskId)", argNames = "taskId")
	public void changeRakeTaskAccessCheck(UserLongCompositePK taskId) {
		if ( taskId == null || !taskId.allKeyComponentsAreAssigned()
				|| !policyRestrictsDatumStreams(getActiveSecurityPolicy()) ) {
			return;
		}
		final CloudDatumStreamRakeTaskEntity task = datumStreamRakeTaskDao.get(taskId);
		if ( task != null ) {
			changeTasksAccessCheck(new UserLongCompositePK(task.getUserId(), task.getDatumStreamId()));
		}
	}

	/**
	 * Require read access to the node of the datum stream whose datum are being
	 * read, and that the active policy might allow some of its sources.
	 *
	 * @param datumStreamId
	 *        the datum stream key
	 * @since 1.4
	 */
	@Before(value = "datumStreamDatumForDatumStreamKey(datumStreamId)", argNames = "datumStreamId")
	public void datumStreamDatumAccessCheck(UserLongCompositePK datumStreamId) {
		// requireUserReadAccess already handled by the read and list advice
		final CloudDatumStreamConfiguration conf = (datumStreamId != null
				? datumStreamDao.get(datumStreamId)
				: null);
		if ( conf == null ) {
			return;
		}
		if ( conf.hasNodeId() ) {
			requireNodeReadAccess(conf.nodeId());
		}
		if ( !policyMightAllowAnySource(getActiveSecurityPolicy(), conf) ) {
			throw sourceAccessDenied(conf);
		}
	}

	/**
	 * Remove the datum of sources the active policy does not allow.
	 *
	 * @param pjp
	 *        the join point
	 * @param datumStreamId
	 *        the datum stream key
	 * @return the allowed results
	 * @throws Throwable
	 *         if any error occurs
	 * @since 1.5
	 */
	@Around(value = "datumStreamDatumForDatumStreamKey(datumStreamId)", argNames = "pjp,datumStreamId")
	public @Nullable Object datumStreamDatumFilter(ProceedingJoinPoint pjp,
			UserLongCompositePK datumStreamId) throws Throwable {
		final Object result = pjp.proceed();
		final Set<String> policySourceIds = policySourceIds(getActiveSecurityPolicy());
		if ( policySourceIds.isEmpty() ) {
			return result;
		}
		if ( result instanceof CloudDatumStreamQueryResult r ) {
			final List<Datum> datum = allowedDatum(policySourceIds, r);
			final var auxiliary = r.getAuxiliary();
			return new BasicCloudDatumStreamQueryResult(r.getUsedQueryFilter(), r.getNextQueryFilter(),
					datum,
					auxiliary == null ? null
							: auxiliary.stream()
									.filter(d -> allowsSource(policySourceIds, d.getSourceId()))
									.toList());
		} else if ( result instanceof Iterable<?> r ) {
			return allowedDatum(policySourceIds, r);
		}
		return result;
	}

	private static List<Datum> allowedDatum(Set<String> policySourceIds, Iterable<?> results) {
		final List<Datum> result = new ArrayList<>();
		for ( Object o : results ) {
			if ( o instanceof Datum d && allowsSource(policySourceIds, d.getSourceId()) ) {
				result.add(d);
			}
		}
		return result;
	}

	/**
	 * Require read access to the node of a returned entity.
	 *
	 * <p>
	 * Entities like cloud controls are related to a node without being related
	 * to a datum stream, so their node can only be verified once loaded.
	 * </p>
	 *
	 * @param userKey
	 *        the user related identifier
	 * @param result
	 *        the returned entity
	 * @since 1.4
	 */
	@AfterReturning(pointcut = "readForUserKey(userKey)", returning = "result",
			argNames = "userKey,result")
	public void readForUserKeyResultAccessCheck(UserIdRelated userKey, @Nullable Object result) {
		if ( result instanceof NodeIdRelated id && id.getNodeId() != null ) {
			requireNodeReadAccess(id.getNodeId());
		}
	}

}
