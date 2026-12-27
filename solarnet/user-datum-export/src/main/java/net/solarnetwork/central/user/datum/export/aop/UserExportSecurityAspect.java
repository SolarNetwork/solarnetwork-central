/* ==================================================================
 * UserExportSecurityAspect.java - 28/03/2018 4:14:55 PM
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

package net.solarnetwork.central.user.datum.export.aop;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.dao.UserRelatedEntity;
import net.solarnetwork.central.datum.domain.AggregateGeneralNodeDatumFilter;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.export.domain.Configuration;
import net.solarnetwork.central.datum.export.domain.DataConfiguration;
import net.solarnetwork.central.datum.support.DatumFilterSecurityPolicyEnforcer;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.AuthorizationSupport;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.datum.export.biz.UserExportBiz;
import net.solarnetwork.central.user.datum.export.dao.UserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.BaseExportConfigurationEntity;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;

/**
 * Security enforcing AOP aspect for {@link UserExportBiz}.
 *
 * @author matt
 * @version 2.1
 */
@Aspect
@Component
public class UserExportSecurityAspect extends AuthorizationSupport {

	private final UserDatumExportConfigurationDao datumExportConfigDao;
	private final UserDataConfigurationDao dataConfigDao;
	private final UserDestinationConfigurationDao destinationConfigDao;
	private final UserOutputConfigurationDao outputConfigDao;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 * @param datumExportConfigDao
	 *        the datum export configuration DAO
	 * @param dataConfigDao
	 *        the data configuration DAO
	 * @param destinationConfigDao
	 *        the destination configuration DAO
	 * @param outputConfigDao
	 *        the output configuration DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserExportSecurityAspect(SolarNodeOwnershipDao nodeOwnershipDao,
			UserDatumExportConfigurationDao datumExportConfigDao, UserDataConfigurationDao dataConfigDao,
			UserDestinationConfigurationDao destinationConfigDao,
			UserOutputConfigurationDao outputConfigDao) {
		super(nodeOwnershipDao);
		this.datumExportConfigDao = requireNonNullArgument(datumExportConfigDao, "datumExportConfigDao");
		this.dataConfigDao = requireNonNullArgument(dataConfigDao, "dataConfigDao");
		this.destinationConfigDao = requireNonNullArgument(destinationConfigDao, "destinationConfigDao");
		this.outputConfigDao = requireNonNullArgument(outputConfigDao, "outputConfigDao");
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.export.biz.UserExportBiz.*ForUser(..)) && args(userId,..)")
	public void actionForUser(Long userId) {
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.export.biz.UserExportBiz.save*(..)) && args(config,..)")
	public void saveConfiguration(UserRelatedEntity<?> config) {
	}

	@Pointcut("execution(* net.solarnetwork.central.user.datum.export.biz.UserExportBiz.delete*(..)) && args(config,..)")
	public void deleteConfiguration(UserRelatedEntity<?> config) {
	}

	/**
	 * Match methods that change stored configurations.
	 *
	 * @param config
	 *        the configuration
	 * @since 2.1
	 */
	@Pointcut("""
			(execution(* net.solarnetwork.central.user.datum.export.biz.UserExportBiz.saveDatumExportConfiguration(..))
			|| execution(* net.solarnetwork.central.user.datum.export.biz.UserExportBiz.saveConfiguration(..))
			|| execution(* net.solarnetwork.central.user.datum.export.biz.UserExportBiz.delete*(..)))
			&& args(config,..)
			""")
	public void changeConfiguration(UserRelatedEntity<?> config) {
	}

	/**
	 * Match methods that store configurations.
	 *
	 * @param config
	 *        the configuration
	 * @since 2.1
	 */
	@Pointcut("""
			(execution(* net.solarnetwork.central.user.datum.export.biz.UserExportBiz.saveDatumExportConfiguration(..))
			|| execution(* net.solarnetwork.central.user.datum.export.biz.UserExportBiz.saveConfiguration(..)))
			&& args(config,..)
			""")
	public void storeConfiguration(UserRelatedEntity<?> config) {
	}

	@Before(value = "actionForUser(userId)", argNames = "userId")
	public void actionForUserCheck(Long userId) {
		requireUserReadAccess(userId);
	}

	@Before(value = "saveConfiguration(config) || deleteConfiguration(config)", argNames = "config")
	public void saveConfigurationCheck(UserRelatedEntity<?> config) {
		final Long userId = config != null && config.userIdIsAssigned() ? config.getUserId() : null;
		requireUserWriteAccess(userId);

		DataConfiguration dataConfiguration = null;
		if ( config instanceof Configuration fullConfig ) {
			dataConfiguration = fullConfig.getDataConfiguration();
		}

		if ( dataConfiguration != null ) {
			AggregateGeneralNodeDatumFilter filter = dataConfiguration.getDatumFilter();
			if ( filter != null ) {
				Long[] nodeIds = filter.getNodeIds();
				if ( nodeIds != null ) {
					for ( Long nodeId : nodeIds ) {
						requireNodeReadAccess(nodeId);
					}
				}
			}
		}
	}

	/**
	 * Check that the security token of the active actor can change a stored
	 * configuration.
	 *
	 * <p>
	 * A token with a restricted policy can only change configurations that were
	 * saved with the same token. It cannot change them either while an export
	 * that was saved otherwise uses them, as that would change what that export
	 * does.
	 * </p>
	 *
	 * @param config
	 *        the configuration to save or delete
	 * @throws AuthorizationException
	 *         if the configuration cannot be changed
	 * @since 2.1
	 */
	@Before(value = "changeConfiguration(config)", argNames = "config")
	public void changeConfigurationCheck(UserRelatedEntity<?> config) {
		final Long userId = config.getUserId();
		requireUserWriteAccess(userId);
		if ( SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			return;
		}
		if ( config instanceof UserDatumExportConfiguration c ) {
			if ( c.id().entityIdIsAssigned() ) {
				final UserDatumExportConfiguration existing = datumExportConfigDao.get(c.id(), userId);
				if ( existing != null ) {
					requireSavedTokenAccess(existing.getTokenId(), c.getConfigId());
				}
			}
			return;
		}
		if ( !(config instanceof BaseExportConfigurationEntity<?> c) ) {
			// do not allow what cannot be verified
			throw new AuthorizationException(Reason.ACCESS_DENIED, config.getId());
		}
		if ( !c.id().entityIdIsAssigned() ) {
			return;
		}
		final Long id = c.getConfigId();
		final BaseExportConfigurationEntity<?> existing = switch (c) {
			case UserDataConfiguration e -> dataConfigDao.get(e.id(), userId);
			case UserDestinationConfiguration e -> destinationConfigDao.get(e.id(), userId);
			case UserOutputConfiguration e -> outputConfigDao.get(e.id(), userId);
			default -> throw new AuthorizationException(Reason.ACCESS_DENIED, id);
		};
		if ( existing == null ) {
			return;
		}
		requireSavedTokenAccess(existing.getTokenId(), id);
		for ( UserDatumExportConfiguration export : datumExportConfigDao
				.findConfigurationsForUser(userId) ) {
			final Long usedId = switch (c) {
				case UserDataConfiguration _ -> export.getUserDataConfigurationId();
				case UserDestinationConfiguration _ -> export.getUserDestinationConfigurationId();
				default -> export.getUserOutputConfigurationId();
			};
			if ( id.equals(usedId) ) {
				requireSavedTokenAccess(export.getTokenId(), id);
			}
		}
	}

	/**
	 * Check that the security policy of the active actor allows all the datum
	 * of a configuration to store.
	 *
	 * @param config
	 *        the configuration to save
	 * @throws AuthorizationException
	 *         if the policy does not allow all the datum
	 * @since 2.1
	 */
	@Before(value = "storeConfiguration(config)", argNames = "config")
	public void storeConfigurationCheck(UserRelatedEntity<?> config) {
		final var enforcer = new DatumFilterSecurityPolicyEnforcer(getActiveSecurityPolicy(),
				SecurityUtils.currentTokenId());
		if ( !enforcer.restrictsDatum() ) {
			return;
		}
		UserDataConfiguration dataConfig = null;
		if ( config instanceof UserDataConfiguration c ) {
			dataConfig = c;
		} else if ( config instanceof UserDatumExportConfiguration c
				&& c.getUserDataConfiguration() != null ) {
			// the export only refers to its data configuration, so check the stored one
			dataConfig = dataConfigDao.get(c.getUserDataConfiguration().id(), c.getUserId());
		}
		if ( dataConfig != null && !allows(enforcer, dataConfig) ) {
			log.warn("Access DENIED to {} for {}: policy restriction", dataConfig,
					SecurityUtils.currentTokenId());
			throw new AuthorizationException(Reason.ACCESS_DENIED,
					dataConfig.id().entityIdIsAssigned() ? dataConfig.getConfigId()
							: dataConfig.getName());
		}
	}

	private static boolean allows(DatumFilterSecurityPolicyEnforcer enforcer,
			UserDataConfiguration config) {
		DatumFilterCommand filter = config.getFilter();
		if ( filter == null ) {
			// do not treat a filter that cannot be parsed as one that matches everything
			return config.getFilterJson() == null && enforcer.allows(null);
		}
		if ( filter.getNodeId() == null ) {
			// without a node ID, not even in an empty list, all nodes are exported
			filter = new DatumFilterCommand(filter);
			filter.setNodeIds(null);
		}
		return enforcer.allows(filter);
	}

}
