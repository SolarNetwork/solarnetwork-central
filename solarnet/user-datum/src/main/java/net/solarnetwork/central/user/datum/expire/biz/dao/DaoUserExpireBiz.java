/* ==================================================================
 * DaoUserExpireBiz.java - 10/07/2018 11:30:28 AM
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

package net.solarnetwork.central.user.datum.expire.biz.dao;

import static net.solarnetwork.central.domain.EntityConstants.isAssigned;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import net.solarnetwork.central.dao.UserRelatedIdentifiableConfigurationEntity;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.dao.UserAuthTokenDao;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireJobBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.datum.expire.support.ExpireSecurityPolicyEnforcer;
import net.solarnetwork.central.user.domain.UserAuthToken;
import net.solarnetwork.domain.BasicLocalizedServiceInfo;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * DAO implementation of {@link UserExpireBiz} and {@link UserExpireJobBiz}.
 *
 * @author matt
 * @version 1.4
 */
public class DaoUserExpireBiz implements UserExpireBiz, UserExpireJobBiz {

	private final InstantSource clock;
	private final ExpireUserDataConfigurationDao dataConfigDao;
	private final UserAuthTokenDao tokenDao;

	private @Nullable MessageSource messageSource;

	/**
	 * Constructor.
	 *
	 * @param clock
	 *        the clock to use
	 * @param dataConfigDao
	 *        the data configuration DAO to use
	 * @param tokenDao
	 *        the security token DAO to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoUserExpireBiz(InstantSource clock, ExpireUserDataConfigurationDao dataConfigDao,
			UserAuthTokenDao tokenDao) {
		super();
		this.clock = requireNonNullArgument(clock, "clock");
		this.tokenDao = requireNonNullArgument(tokenDao, "tokenDao");
		this.dataConfigDao = requireNonNullArgument(dataConfigDao, "dataConfigDao");
	}

	@Override
	public Iterable<LocalizedServiceInfo> availableAggregationTypes(Locale locale) {
		List<LocalizedServiceInfo> results = new ArrayList<>(5);
		List<Aggregation> aggs = Arrays.asList(Aggregation.None, Aggregation.FifteenMinute,
				Aggregation.Hour, Aggregation.Day, Aggregation.Month);
		for ( Aggregation type : aggs ) {
			String name = type.toString();
			String desc = null;
			if ( messageSource != null ) {
				name = messageSource.getMessage("aggregation." + type.name() + ".key", null, name,
						locale);
				desc = messageSource.getMessage("aggregation." + type.name() + ".desc", null, desc,
						locale);
			}
			results.add(new BasicLocalizedServiceInfo(String.valueOf(type.getKey()), locale, name, desc,
					null));
		}
		return results;
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public DatumRecordCounts countExpiredDataForConfiguration(ExpireUserDataConfiguration config) {
		final ExpireUserDataConfiguration allowed;
		try {
			allowed = restrictToToken(config);
		} catch ( AuthorizationException e ) {
			// nothing would be deleted
			final var counts = new DatumRecordCounts();
			counts.setDate(clock.instant());
			counts.setDatumCount(0L);
			return counts;
		}
		return dataConfigDao.countExpiredDataForConfiguration(allowed);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public long deleteExpiredDataForConfiguration(ExpireUserDataConfiguration config) {
		return dataConfigDao.deleteExpiredDataForConfiguration(restrictToToken(config));
	}

	/**
	 * Restrict an expire policy to what its token, if it has one, allows now.
	 *
	 * @param config
	 *        the expire policy to restrict
	 * @return the expire policy to use; a policy without a token is not
	 *         restricted
	 * @throws AuthorizationException
	 *         if the token does not exist or can not be used any more, or it
	 *         does not allow any of the datum of the policy
	 */
	private ExpireUserDataConfiguration restrictToToken(ExpireUserDataConfiguration config) {
		final String tokenId = config.getTokenId();
		if ( tokenId == null ) {
			// not saved with a token, for example in the SolarUser UI
			return config;
		}
		final UserAuthToken token = tokenDao.get(tokenId);
		final SecurityPolicy policy = (token != null ? token.getPolicy() : null);
		if ( token == null || !token.getUserId().equals(config.getUserId())
				|| token.getStatus() != SecurityTokenStatus.Active
				|| (policy != null ? !policy.isValidAt(clock.instant())
						: token.getPolicyJson() != null) ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, tokenId);
		}
		return new ExpireSecurityPolicyEnforcer(policy, tokenId).restrict(config);
	}

	@SuppressWarnings("unchecked")
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public <T extends UserRelatedIdentifiableConfigurationEntity<?>> @Nullable T configurationForUser(
			Long userId, Class<T> configurationClass, Long id) {
		if ( ExpireUserDataConfiguration.class.isAssignableFrom(configurationClass) ) {
			return (T) dataConfigDao.get(id, userId);
		}
		throw new IllegalArgumentException("Unsupported configurationClass: " + configurationClass);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteConfiguration(UserRelatedIdentifiableConfigurationEntity<?> configuration) {
		if ( configuration instanceof ExpireUserDataConfiguration c ) {
			dataConfigDao.delete(c);
		} else {
			throw new IllegalArgumentException("Unsupported configuration type: " + configuration);
		}
	}

	@SuppressWarnings("unchecked")
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public <T extends UserRelatedIdentifiableConfigurationEntity<?>> List<T> configurationsForUser(
			Long userId, Class<T> configurationClass) {
		if ( ExpireUserDataConfiguration.class.isAssignableFrom(configurationClass) ) {
			return (List<T>) dataConfigDao.findConfigurationsForUser(userId);
		}
		throw new IllegalArgumentException("Unsupported configurationClass: " + configurationClass);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public Long saveConfiguration(UserRelatedIdentifiableConfigurationEntity<?> configuration) {
		if ( configuration instanceof ExpireUserDataConfiguration c ) {
			final Long id = c.getId();
			if ( id != null && isAssigned(id) ) {
				requireNonNullObject(dataConfigDao.get(id, c.getUserId()), id);
			}
			c.setTokenId(SecurityUtils.currentTokenId());
			return dataConfigDao.save(c);
		}
		throw new IllegalArgumentException("Unsupported configuration: " + configuration);
	}

	/**
	 * A message source for resolving messages with.
	 *
	 * @param messageSource
	 *        the message source
	 */
	public void setMessageSource(@Nullable MessageSource messageSource) {
		this.messageSource = messageSource;
	}

}
