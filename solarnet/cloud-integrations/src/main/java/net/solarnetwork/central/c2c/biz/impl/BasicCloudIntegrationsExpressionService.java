/* ==================================================================
 * BasicCloudIntegrationsExpressionService.java - 8/10/2024 8:06:13 am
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

package net.solarnetwork.central.c2c.biz.impl;

import static net.solarnetwork.central.datum.support.DatumUtils.SOURCE_ID_MATCHER;
import static net.solarnetwork.central.datum.support.DatumUtils.WILDCARD_PATTERN_MATCHER;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.cache.Cache;
import org.apache.commons.codec.digest.DigestUtils;
import org.jspecify.annotations.Nullable;
import org.springframework.expression.Expression;
import org.springframework.util.PathMatcher;
import net.solarnetwork.central.c2c.biz.CloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.common.dao.SolarNodeMetadataReadOnlyDao;
import net.solarnetwork.central.common.http.HttpOperations;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.biz.DatumStreamsAccessor;
import net.solarnetwork.central.datum.domain.DatumExpressionRoot;
import net.solarnetwork.central.datum.support.DatumUtils;
import net.solarnetwork.central.domain.SolarNodeMetadata;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityPolicyEnforcer;
import net.solarnetwork.central.security.SecurityPolicyMetadataType;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.dao.UserSecretAccessDao;
import net.solarnetwork.common.expr.spel.SpelExpressionService;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumMetadataOperations;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId;
import net.solarnetwork.domain.tariff.TariffSchedule;
import net.solarnetwork.domain.tariff.TariffUtils;
import net.solarnetwork.service.ExpressionService;

/**
 * Basic implementation of {@link CloudIntegrationsExpressionService}.
 *
 * @author matt
 * @version 1.6
 */
public class BasicCloudIntegrationsExpressionService implements CloudIntegrationsExpressionService {

	private final PathMatcher sourceIdPathMatcher;
	private final ExpressionService expressionService;
	private final SolarNodeOwnershipDao nodeOwnershipDao;

	private @Nullable UserSecretAccessDao userSecretAccessDao;
	private @Nullable Cache<String, Expression> expressionCache;
	private @Nullable SolarNodeMetadataReadOnlyDao metadataDao;
	private @Nullable Cache<ObjectDatumStreamMetadataId, TariffSchedule> tariffScheduleCache;

	/**
	 * Constructor.
	 *
	 * <p>
	 * This uses {@link DatumUtils#SOURCE_ID_MATCHER} and the
	 * {@link SpelExpressionService}.
	 * </p>
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public BasicCloudIntegrationsExpressionService(SolarNodeOwnershipDao nodeOwnershipDao) {
		this(nodeOwnershipDao, SOURCE_ID_MATCHER, new SpelExpressionService());
	}

	/**
	 * Constructor.
	 *
	 * <p>
	 * This uses {@link DatumUtils#SOURCE_ID_MATCHER}.
	 * </p>
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO to use
	 * @param expressionService
	 *        the expression service to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public BasicCloudIntegrationsExpressionService(SolarNodeOwnershipDao nodeOwnershipDao,
			ExpressionService expressionService) {
		this(nodeOwnershipDao, SOURCE_ID_MATCHER, expressionService);
	}

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO to use
	 * @param sourceIdPathMatcher
	 *        the source ID path matcher to use
	 * @param expressionService
	 *        the expression service to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public BasicCloudIntegrationsExpressionService(SolarNodeOwnershipDao nodeOwnershipDao,
			PathMatcher sourceIdPathMatcher, ExpressionService expressionService) {
		super();
		this.nodeOwnershipDao = requireNonNullArgument(nodeOwnershipDao, "nodeOwnershipDao");
		this.sourceIdPathMatcher = requireNonNullArgument(sourceIdPathMatcher, "sourceIdPathMatcher");
		this.expressionService = requireNonNullArgument(expressionService, "expressionService");
	}

	@Override
	public PathMatcher sourceIdPathMatcher() {
		return sourceIdPathMatcher;
	}

	@Override
	public DatumExpressionRoot createDatumExpressionRoot(Long userId, Long integrationId, Datum datum,
			@Nullable Map<String, ?> parameters, @Nullable DatumMetadataOperations metadata,
			@Nullable DatumStreamsAccessor datumStreamsAccessor, @Nullable HttpOperations httpOperations,
			@Nullable SecurityPolicy policy) {
		Map<String, ?> p = parameters;

		// for node datum, lookup ownership so we have access to the node's time zone
		if ( datum != null && datum.getKind() == ObjectDatumKind.Node && datum.getObjectId() != null ) {
			SolarNodeOwnership node = nodeOwnershipDao.ownershipForNodeId(datum.getObjectId());
			if ( node != null ) {
				Map<String, Object> params = new LinkedHashMap<>(
						parameters != null ? parameters : Map.of());
				params.put("node", node);
				p = params;
			}
		}

		if ( policy == null || SecurityUtils.policyIsUnrestricted(policy) ) {
			return new DatumExpressionRoot(userId, datum,
					datum != null ? datum.asSampleOperations() : null, p, metadata, datumStreamsAccessor,
					this::nodeMetadata, this::cachedTariffSchedule, httpOperations,
					this::decryptUserSecret);
		}
		return new DatumExpressionRoot(userId, datum, datum != null ? datum.asSampleOperations() : null,
				p, metadata, datumStreamsAccessor, id -> restrictedNodeMetadata(id, policy),
				BasicCloudIntegrationsExpressionService::tariffSchedule, httpOperations,
				this::decryptUserSecret);
	}

	private byte @Nullable [] decryptUserSecret(Long userId, String key) {
		final var dao = getUserSecretAccessDao();
		if ( dao == null ) {
			return null;
		}
		var secret = dao.getUserSecret(userId, USER_SECRET_TOPIC_ID, key);
		if ( secret == null ) {
			return null;
		}
		return dao.decryptSecretValue(secret);
	}

	private @Nullable DatumMetadataOperations nodeMetadata(ObjectDatumStreamMetadataId id) {
		SolarNodeMetadata meta = (id != null && id.getKind() == ObjectDatumKind.Node
				&& id.getObjectId() != null && metadataDao != null ? metadataDao.get(id.getObjectId())
						: null);
		return (meta != null ? meta.getMetadata() : null);
	}

	private @Nullable DatumMetadataOperations restrictedNodeMetadata(ObjectDatumStreamMetadataId id,
			SecurityPolicy policy) {
		final DatumMetadataOperations meta = nodeMetadata(id);
		if ( !(meta instanceof GeneralDatumMetadata m) ) {
			return null;
		}
		try {
			return new SecurityPolicyEnforcer(policy, null, m, WILDCARD_PATTERN_MATCHER,
					SecurityPolicyMetadataType.Node).verifyMetadata(m);
		} catch ( AuthorizationException e ) {
			// no metadata path allowed
			return null;
		}
	}

	private @Nullable TariffSchedule cachedTariffSchedule(@Nullable DatumMetadataOperations meta,
			@Nullable ObjectDatumStreamMetadataId id) {
		if ( meta == null || id == null || id.getSourceId() == null ) {
			return null;
		}
		final Cache<ObjectDatumStreamMetadataId, TariffSchedule> cache = getTariffScheduleCache();
		TariffSchedule result = null;
		if ( cache != null ) {
			result = cache.get(id);
		}
		if ( result == null ) {
			result = tariffSchedule(meta, id);
			if ( result != null && cache != null ) {
				cache.put(id, result);
			}
		}
		return result;
	}

	/**
	 * Get a tariff schedule from metadata, without using the cache.
	 *
	 * <p>
	 * The cached schedules can come from metadata that a security policy does
	 * not allow, so the cache must not be used with a restricted policy.
	 * </p>
	 */
	private static @Nullable TariffSchedule tariffSchedule(@Nullable DatumMetadataOperations meta,
			@Nullable ObjectDatumStreamMetadataId id) {
		if ( meta == null || id == null || id.getSourceId() == null ) {
			return null;
		}
		final Object tariffData = meta.metadataAtPath(id.getSourceId());
		if ( tariffData == null ) {
			return null;
		}
		final Locale locale = meta.resolveLocale(id.getSourceId());
		try {
			return TariffUtils.parseCsvTemporalRangeSchedule(locale, true, true, null, tariffData);
		} catch ( Exception e ) {
			String msg = "Error parsing tariff schedule at %s %d metadata path [%s]: %s"
					.formatted(id.getKind(), id.getObjectId(), id.getSourceId(), e.getMessage());
			throw new IllegalArgumentException(msg);
		}
	}

	@Override
	public <T> @Nullable T evaluateDatumPropertyExpression(Expression expression, Object root,
			@Nullable Map<String, Object> variables, Class<T> resultClass) {
		return expressionService.evaluateExpression(expression, variables, root,
				SpelExpressionService.DEFAULT_EVALUATION_CONTEXT, resultClass);
	}

	@Override
	public Expression expression(CloudDatumStreamPropertyConfiguration property) {
		final Cache<String, Expression> cache = getExpressionCache();
		Expression result = null;
		String cacheKey = null;
		if ( cache != null ) {
			cacheKey = Base64.getUrlEncoder()
					.encodeToString(DigestUtils.sha512_224(property.getValueReference()));
			result = cache.get(cacheKey);
		}
		if ( result == null ) {
			result = expressionService.parseExpression(property.getValueReference());
			if ( cache != null && cacheKey != null ) {
				cache.put(cacheKey, result);
			}
		}
		return result;
	}

	/**
	 * Get the expression cache.
	 *
	 * <p>
	 * The keys of the cache are SHA hashes of the expression value.
	 * </p>
	 *
	 * @return the expression cache, or {@code null}
	 */
	public final @Nullable Cache<String, Expression> getExpressionCache() {
		return expressionCache;
	}

	/**
	 * Set the expression cache.
	 *
	 * @param expressionCache
	 *        the expression cache to set
	 */
	public final void setExpressionCache(@Nullable Cache<String, Expression> expressionCache) {
		this.expressionCache = expressionCache;
	}

	/**
	 * Get the metadata DAO.
	 *
	 * @return the metadata DAO
	 */
	public final @Nullable SolarNodeMetadataReadOnlyDao getMetadataDao() {
		return metadataDao;
	}

	/**
	 * Set the metadata DAO.
	 *
	 * @param metadataDao
	 *        the DAO to set
	 */
	public final void setMetadataDao(@Nullable SolarNodeMetadataReadOnlyDao metadataDao) {
		this.metadataDao = metadataDao;
	}

	/**
	 * Get the tariff schedule cache.
	 *
	 * @return the cache
	 */
	public final @Nullable Cache<ObjectDatumStreamMetadataId, TariffSchedule> getTariffScheduleCache() {
		return tariffScheduleCache;
	}

	/**
	 * Set the tariff schedule cache.
	 *
	 * @param tariffScheduleCache
	 *        the cache to set
	 */
	public final void setTariffScheduleCache(
			@Nullable Cache<ObjectDatumStreamMetadataId, TariffSchedule> tariffScheduleCache) {
		this.tariffScheduleCache = tariffScheduleCache;
	}

	/**
	 * Get the user secret access DAO.
	 *
	 * @return the DAO
	 * @since 1.3
	 */
	public final @Nullable UserSecretAccessDao getUserSecretAccessDao() {
		return userSecretAccessDao;
	}

	/**
	 * Set the user secret access DAO.
	 *
	 * @param userSecretAccessDao
	 *        the DAO to set
	 * @since 1.3
	 */
	public final void setUserSecretAccessDao(@Nullable UserSecretAccessDao userSecretAccessDao) {
		this.userSecretAccessDao = userSecretAccessDao;
	}

}
