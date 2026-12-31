/* ==================================================================
 * ExpireDatumJob.java - 10/07/2018 7:15:11 AM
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

package net.solarnetwork.central.user.datum.expire.jobs;

import static net.solarnetwork.central.domain.CommonUserEvents.eventForUserRelatedKey;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.QueryTimeoutException;
import net.solarnetwork.central.scheduler.JobSupport;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireJobBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.DatumExpireUserEvents;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.domain.UserLongPK;
import net.solarnetwork.codec.jackson.JsonUtils;

/**
 * Job to delete datum for user defined expire policies.
 * 
 * <p>
 * A policy without a filter applies to all the datum of its user, the same as a
 * policy with an empty filter. A policy that was saved with a security token
 * that does not allow any of the datum now is skipped.
 * </p>
 * 
 * <p>
 * User events are generated when a policy is started, when it ends, and when it
 * is skipped or fails.
 * </p>
 * 
 * @author matt
 * @version 2.3
 */
public class ExpireDatumJob extends JobSupport implements DatumExpireUserEvents {

	private final ExpireUserDataConfigurationDao configDao;
	private final UserExpireJobBiz expireBiz;

	/**
	 * Constructor.
	 * 
	 * @param configDao
	 *        the DAO to use
	 * @param expireBiz
	 *        the service to delete datum with
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public ExpireDatumJob(ExpireUserDataConfigurationDao configDao, UserExpireJobBiz expireBiz) {
		super("UserExpire", "ExpireDatum");
		this.configDao = requireNonNullArgument(configDao, "configDao");
		this.expireBiz = requireNonNullArgument(expireBiz, "expireBiz");
	}

	@Override
	public void run() {
		Collection<ExpireUserDataConfiguration> configs = configDao.getAll(null);
		if ( configs == null ) {
			return;
		}
		for ( ExpireUserDataConfiguration config : configs ) {
			if ( isStopRequested() ) {
				break;
			}
			if ( !config.isActive() ) {
				continue;
			}
			long start = System.currentTimeMillis();
			try {
				addUserEvent(config.getUserId(),
						eventForUserRelatedKey(new UserLongPK(config.getUserId(), config.getId()),
								DATUM_EXPIRE_TAGS, "Expire datum", startUserEventData(config)));
				long count = expireBiz.deleteExpiredDataForConfiguration(config);
				addUserEvent(config.getUserId(),
						eventForUserRelatedKey(new UserLongPK(config.getUserId(), config.getId()),
								DATUM_EXPIRE_TAGS, "Expire datum end",
								Map.of(DATUM_COUNT_DATA_KEY, count)));
				if ( count > 0 && log.isInfoEnabled() ) {
					log.info("Deleted {} datum in {}s for user {} older than {} days matching policy {}",
							count, (System.currentTimeMillis() - start) / 1000, config.getUserId(),
							config.getExpireDays(), config.getFilterJson());
				}
			} catch ( AuthorizationException e ) {
				final String reason = skippedReason(config, e);
				log.warn("Expire policy {} skipped for user {} with token {}: {}", config.getId(),
						config.getUserId(), config.getTokenId(), reason);
				addUserEvent(config.getUserId(),
						eventForUserRelatedKey(new UserLongPK(config.getUserId(), config.getId()),
								DATUM_EXPIRE_ERROR_TAGS, "Expire datum skipped",
								errorUserEventData(config, reason)));
			} catch ( RuntimeException e ) {
				log.error(
						"Exception deleting datum after {}s for user {} older than {} days matching policy {}: {}",
						(System.currentTimeMillis() - start) / 1000, config.getUserId(),
						config.getExpireDays(), config.getFilterJson(), e, e.getCause());
				addUserEvent(config.getUserId(),
						eventForUserRelatedKey(new UserLongPK(config.getUserId(), config.getId()),
								DATUM_EXPIRE_ERROR_TAGS, "Expire datum failed",
								errorUserEventData(config, failedReason(e))));
			}
		}
	}

	private static Map<String, Object> startUserEventData(ExpireUserDataConfiguration config) {
		final Map<String, Object> filter = JsonUtils.getStringMap(config.getFilterJson());
		final Map<String, Object> data = new LinkedHashMap<>(4);
		data.put(CONFIGURATION_DATA_KEY, filter != null ? filter : Map.of());
		data.put(EXPIRE_DAYS_DATA_KEY, config.getExpireDays());
		if ( config.getTokenId() != null ) {
			data.put(TOKEN_ID_DATA_KEY, config.getTokenId());
		}
		return data;
	}

	private static Map<String, Object> errorUserEventData(ExpireUserDataConfiguration config,
			String reason) {
		final Map<String, Object> data = new LinkedHashMap<>(4);
		if ( config.getTokenId() != null ) {
			data.put(TOKEN_ID_DATA_KEY, config.getTokenId());
		}
		data.put(MESSAGE_DATA_KEY, reason);
		return data;
	}

	private static String skippedReason(ExpireUserDataConfiguration config, AuthorizationException e) {
		return (config.getTokenId() != null && config.getTokenId().equals(e.getId())
				? "The security token does not exist, is disabled, or has expired."
				: "The policy of the security token does not allow any of the datum.");
	}

	private static String failedReason(RuntimeException e) {
		// do not show the details of the error to the user
		return (e instanceof QueryTimeoutException
				? "The datum could not be deleted because it took too long."
				: "The datum could not be deleted because of an internal error.");
	}
}
