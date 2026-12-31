/* ==================================================================
 * UserOcppSecurityAspect.java - 29/02/2020 8:19:43 pm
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

package net.solarnetwork.central.user.ocpp.aop;

import static net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration.OCPP_V16;
import static net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration.OCPP_V201;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.stereotype.Component;
import net.solarnetwork.central.common.dao.UserCriteria;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.domain.NodeIdRelated;
import net.solarnetwork.central.domain.UserIdRelated;
import net.solarnetwork.central.ocpp.dao.CentralChargePointDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.AuthorizationSupport;
import net.solarnetwork.central.user.ocpp.biz.UserOcppBiz;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;

/**
 * Security enforcing AOP aspect for {@link UserOcppBiz}.
 *
 * <p>
 * A token whose policy restricts nodes can only change the charge points of
 * those nodes, along with their settings and connectors.
 * </p>
 *
 * @author matt
 * @version 2.4
 */
@Aspect
@Component
@Profile({ OCPP_V16, OCPP_V201 })
public class UserOcppSecurityAspect extends AuthorizationSupport {

	private final CentralChargePointDao chargePointDao;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 * @param chargePointDao
	 *        the charge point DAO
	 * @throws IllegalArgumentException
	 *         if {@code chargePointDao} is {@code null}
	 */
	public UserOcppSecurityAspect(SolarNodeOwnershipDao nodeOwnershipDao,
			CentralChargePointDao chargePointDao) {
		super(nodeOwnershipDao);
		this.chargePointDao = requireNonNullArgument(chargePointDao, "chargePointDao");
	}

	/**
	 * Match methods like {@code *ForUser(userId)}.
	 *
	 * @param userId
	 *        the user ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.*ForUser(..)) && args(userId,..)")
	public void readForUser(Long userId) {
	}

	/**
	 * Match methods like {@code incomplete*(userId, ...)}.
	 *
	 * @param userId
	 *        the user ID
	 * @since 2.3
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.incomplete*(..)) && args(userId,..)")
	public void readIncompleteForUser(Long userId) {
	}

	/**
	 * Match methods like {@code save*(entity)}.
	 *
	 * @param entity
	 *        the entity
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.save*(..)) && args(entity,..)")
	public void saveUserRelatedEntity(UserIdRelated entity) {
	}

	/**
	 * Match methods like {@code save*(entity)}.
	 *
	 * @param entity
	 *        the entity
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.save*(..)) && args(entity,..)")
	public void saveUserNodeRelatedEntity(NodeIdRelated entity) {
	}

	/**
	 * Match endChargeSession.
	 *
	 * @param userId
	 *        the owner ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.endChargeSession(..)) && args(userId,..)")
	public void endChargeSession(Long userId) {
	}

	/**
	 * Match methods like {@code deleteUser*(entity)}.
	 *
	 * @param userId
	 *        the user ID
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.deleteUser*(..)) && args(userId,..)")
	public void deleteUserRelatedEntityById(Long userId) {
	}

	/**
	 * Match deleting a charge point, or its settings.
	 *
	 * @param userId
	 *        the user ID
	 * @param chargePointId
	 *        the charge point ID
	 * @since 2.4
	 */
	@Pointcut("(execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.deleteUserChargePoint(..)) || execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.deleteUserChargePointSettings(..))) && args(userId,chargePointId)")
	public void deleteChargePoint(Long userId, Long chargePointId) {
	}

	/**
	 * Match deleting a charge point connector.
	 *
	 * @param userId
	 *        the user ID
	 * @param connectorId
	 *        the connector ID
	 * @since 2.4
	 */
	@Pointcut("execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.deleteUserChargePointConnector(..)) && args(userId,connectorId)")
	public void deleteChargePointConnector(Long userId, ChargePointConnectorKey connectorId) {
	}

	@Pointcut("execution(* net.solarnetwork.central.user.ocpp.biz.UserOcppBiz.findFiltered*(..)) && args(filter,..)")
	public void filterSearch(UserCriteria filter) {
	}

	@Before(value = "readForUser(userId) || readIncompleteForUser(userId)", argNames = "userId")
	public void userReadAccessCheck(Long userId) {
		requireUserReadAccess(userId);
	}

	@Before(value = "saveUserRelatedEntity(entity)", argNames = "entity")
	public void userWriteAccessCheck(UserIdRelated entity) {
		if ( entity == null || entity.getUserId() == null ) {
			throw new IllegalArgumentException("The entity's userId parameter must not be null.");
		}
		requireUserWriteAccess(entity.getUserId());

		// for a charge point this is the existing node, if any; the node it is saved with is verified
		// by userNodeWriteAccessCheck()
		final Long chargePointId = switch (entity) {
			case CentralChargePoint chargePoint -> chargePoint.getId();
			case ChargePointSettings settings -> settings.getId();
			case CentralChargePointConnector connector -> connector.id().getChargePointId();
			default -> null;
		};
		if ( chargePointId != null ) {
			try {
				requirePolicyChargePointWriteAccess(entity.getUserId(), chargePointId);
			} catch ( DataRetrievalFailureException e ) {
				throw new AuthorizationException(Reason.UNKNOWN_OBJECT, chargePointId);
			}
		}
	}

	/**
	 * Require write access to the node of an existing charge point, if the
	 * active policy restricts nodes.
	 *
	 * @param userId
	 *        the owner of the charge point, that the active user must have
	 *        access to
	 * @param chargePointId
	 *        the ID of the charge point
	 * @throws AuthorizationException
	 *         if access is denied
	 * @throws DataRetrievalFailureException
	 *         if the policy restricts nodes and the charge point does not exist
	 */
	private void requirePolicyChargePointWriteAccess(Long userId, Long chargePointId) {
		final SecurityPolicy policy = getActiveSecurityPolicy();
		if ( policy != null && policy.getNodeIds() != null ) {
			requireNodeWriteAccess(chargePointDao.get(userId, chargePointId).getNodeId());
		}
	}

	/**
	 * Verify a charge point, or its settings, can be deleted.
	 *
	 * @param userId
	 *        the owner ID
	 * @param chargePointId
	 *        the charge point ID
	 * @since 2.4
	 */
	@Before(value = "deleteChargePoint(userId, chargePointId)", argNames = "userId,chargePointId")
	public void deleteChargePointAccessCheck(Long userId, Long chargePointId) {
		requireUserWriteAccess(userId);
		requirePolicyChargePointWriteAccess(userId, chargePointId);
	}

	/**
	 * Verify a charge point connector can be deleted.
	 *
	 * @param userId
	 *        the owner ID
	 * @param connectorId
	 *        the connector ID
	 * @since 2.4
	 */
	@Before(value = "deleteChargePointConnector(userId, connectorId)", argNames = "userId,connectorId")
	public void deleteChargePointConnectorAccessCheck(Long userId, ChargePointConnectorKey connectorId) {
		deleteChargePointAccessCheck(userId, connectorId.getChargePointId());
	}

	@Before(value = "saveUserNodeRelatedEntity(entity)", argNames = "entity")
	public void userNodeWriteAccessCheck(NodeIdRelated entity) {
		if ( entity == null || entity.getNodeId() == null ) {
			throw new IllegalArgumentException("The entity's nodeId parameter must not be null.");
		}
		requireNodeWriteAccess(entity.getNodeId());
	}

	@Before(value = "deleteUserRelatedEntityById(userId) || endChargeSession(userId)",
			argNames = "userId")
	public void userIdWriteAccessCheck(Long userId) {
		if ( userId == null ) {
			throw new IllegalArgumentException("The userId parameter must not be null.");
		}
		requireUserWriteAccess(userId);
	}

	/**
	 * Verify user read access on a query filter.
	 *
	 * @param filter
	 *        the search criteria
	 */
	@Before(value = "filterSearch(filter)", argNames = "filter")
	public void filterAccessCheck(UserCriteria filter) {
		if ( !filter.hasUserCriteria() ) {
			throw new IllegalArgumentException("The userId filter criteria must not be null.");
		}
		for ( Long userId : filter.userIds() ) {
			requireUserReadAccess(userId);
		}
	}

}
