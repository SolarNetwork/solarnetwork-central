/* ==================================================================
 * DaoDatumInputEndpointBiz.java - 24/02/2024 8:29:12 am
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

package net.solarnetwork.central.din.biz.impl;

import static net.solarnetwork.central.biz.UserEventAppenderBiz.addUserEvent;
import static net.solarnetwork.central.domain.LogEventInfo.event;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.FileCopyUtils;
import org.springframework.util.MimeType;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.datum.biz.DatumProcessor;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.support.DatumUtils;
import net.solarnetwork.central.datum.v2.dao.DatumWriteOnlyDao;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.din.biz.DatumInputEndpointBiz;
import net.solarnetwork.central.din.biz.TransformService;
import net.solarnetwork.central.din.dao.EndpointConfigurationDao;
import net.solarnetwork.central.din.dao.InputDataEntityDao;
import net.solarnetwork.central.din.dao.TransformConfigurationDao;
import net.solarnetwork.central.din.domain.CentralDinUserEvents;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.din.domain.TransformConfiguration;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityPolicyEnforcer;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.domain.Identity;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumId;

/**
 * DAO implementation of {@link DatumInputEndpointBiz}.
 *
 * @author matt
 * @version 1.9
 */
public class DaoDatumInputEndpointBiz implements DatumInputEndpointBiz, CentralDinUserEvents {

	private final Logger log = LoggerFactory.getLogger(getClass());

	private final InstantSource clock;
	private final SolarNodeOwnershipDao nodeOwnershipDao;
	private final EndpointConfigurationDao endpointDao;
	private final TransformConfigurationDao transformDao;
	private final DatumWriteOnlyDao datumDao;
	private final InputDataEntityDao previousInputDataDao;
	private final SecurityTokenDao securityTokenDao;
	private final Map<String, TransformService> transformServices;
	private @Nullable DatumProcessor fluxPublisher;
	private @Nullable UserEventAppenderBiz userEventAppenderBiz;

	/**
	 * Constructor.
	 *
	 * @param clock
	 *        the clock to use
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 * @param endpointDao
	 *        the endpoint DAO
	 * @param transformDao
	 *        the transform DAO
	 * @param datumDao
	 *        the datum DAO
	 * @param previousInputDataDao
	 *        the previous input data DAO
	 * @param securityTokenDao
	 *        the security token DAO, that must provide active tokens only
	 * @param transformServices
	 *        the transform services
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoDatumInputEndpointBiz(InstantSource clock, SolarNodeOwnershipDao nodeOwnershipDao,
			EndpointConfigurationDao endpointDao, TransformConfigurationDao transformDao,
			DatumWriteOnlyDao datumDao, InputDataEntityDao previousInputDataDao,
			SecurityTokenDao securityTokenDao, Collection<TransformService> transformServices) {
		super();
		this.clock = requireNonNullArgument(clock, "clock");
		this.nodeOwnershipDao = requireNonNullArgument(nodeOwnershipDao, "nodeOwnershipDao");
		this.endpointDao = requireNonNullArgument(endpointDao, "endpointDao");
		this.transformDao = requireNonNullArgument(transformDao, "transformDao");
		this.datumDao = requireNonNullArgument(datumDao, "datumDao");
		this.previousInputDataDao = requireNonNullArgument(previousInputDataDao, "previousInputDataDao");
		this.securityTokenDao = requireNonNullArgument(securityTokenDao, "securityTokenDao");
		this.transformServices = requireNonNullArgument(transformServices, "transformServices").stream()
				.collect(Collectors.toMap(Identity::getId, Function.identity()));
	}

	private static final MimeType TEXT_TYPE = MimeType.valueOf("text/*");

	private static final AntPathMatcher SOURCE_ID_MATCHER;
	static {
		SOURCE_ID_MATCHER = new AntPathMatcher();
		SOURCE_ID_MATCHER.setCachePatterns(false);
		SOURCE_ID_MATCHER.setCaseSensitive(true);
	}

	private static LogEventInfo importErrorEvent(@Nullable String msg, EndpointConfiguration endpoint,
			TransformConfiguration xform, MimeType contentType, byte @Nullable [] content,
			byte @Nullable [] previousContent, @Nullable Map<String, String> parameters) {
		var eventData = new LinkedHashMap<>(8);
		eventData.put(ENDPOINT_ID_DATA_KEY, endpoint.getEndpointId());
		eventData.put(TRANSFORM_ID_DATA_KEY, endpoint.getTransformId());
		eventData.put(TRANSFORM_SERVICE_ID_DATA_KEY, xform.getServiceIdentifier());
		eventData.put(CONTENT_TYPE_DATA_KEY, contentType.toString());

		if ( content != null && content.length > 0 ) {
			String value = eventContentValue(contentType, content);
			eventData.put(CONTENT_DATA_KEY, value);
		}

		if ( previousContent != null && previousContent.length > 0 ) {
			String value = eventContentValue(contentType, previousContent);
			eventData.put(PREVIOUS_CONTENT_DATA_KEY, value);
		}

		if ( parameters != null ) {
			eventData.put(PARAMETERS_DATA_KEY, parameters);
		}
		return event(DATUM_TAGS, msg, getJSONString(eventData, null), ERROR_TAG);
	}

	private static @Nullable String eventContentValue(MimeType contentType, byte @Nullable [] content) {
		if ( content == null ) {
			return null;
		}
		String value;
		if ( TransformService.isJson(contentType) || TransformService.isXml(contentType)
				|| TEXT_TYPE.isCompatibleWith(contentType) ) {
			value = new String(content, contentType.getCharset() != null ? contentType.getCharset()
					: StandardCharsets.UTF_8);
		} else {
			value = Base64.getEncoder().encodeToString(content);
		}
		return value;
	}

	@Override
	public @Nullable Collection<DatumId> importDatum(Long userId, UUID endpointId, MimeType contentType,
			InputStream in, @Nullable Map<String, String> parameters) throws IOException {
		final UserUuidPK endpointPk = new UserUuidPK(requireNonNullArgument(userId, "userId"),
				requireNonNullArgument(endpointId, "endpointId"));
		final EndpointConfiguration endpoint = requireNonNullObject(endpointDao.get(endpointPk),
				endpointPk);

		final UserLongCompositePK xformPk = new UserLongCompositePK(userId,
				requireNonNullArgument(endpoint.getTransformId(), "transformId"));
		final TransformConfiguration xform = requireNonNullObject(transformDao.get(xformPk), xformPk);

		final String xformServiceId = requireNonNullArgument(xform.getServiceIdentifier(),
				"transform.serviceIdentifier");
		final TransformService xformService = requireNonNullObject(transformServices.get(xformServiceId),
				xformServiceId);
		final DatumProcessor fluxPublisher = (endpoint.isPublishToSolarFlux() ? getFluxPublisher()
				: null);

		if ( endpoint.getRequestContentType() != null ) {
			// force content type to endpoint configuration
			contentType = MimeType.valueOf(endpoint.getRequestContentType());
		}

		// load data, so can include in error event if needed
		final byte[] inputData = FileCopyUtils.copyToByteArray(in);
		in = new ByteArrayInputStream(inputData);

		final UserLongStringCompositePK previousInputKey = previousInputKey(userId, endpoint,
				parameters);

		final SecurityPolicy policy;
		try {
			policy = tokenPolicy(endpoint);
			if ( previousInputKey != null ) {
				// the previous input is that of the parameters, even if the endpoint has its own IDs
				verifyPolicy(policy, endpoint, previousInputKey.getGroupId(),
						previousInputKey.getEntityId());
			}
		} catch ( AuthorizationException e ) {
			addUserEvent(userEventAppenderBiz, userId, importErrorEvent(tokenDeniedMessage(endpoint, e),
					endpoint, xform, contentType, inputData, null, parameters));
			throw e;
		}

		if ( !xformService.supportsInput(requireNonNullArgument(in, "in"),
				requireNonNullArgument(contentType, "contentType")) ) {
			String msg = "Transform service %s does not support input type %s.".formatted(xformServiceId,
					contentType);
			addUserEvent(userEventAppenderBiz, userId,
					importErrorEvent(msg, endpoint, xform, contentType, inputData, null, parameters));
			throw new IllegalArgumentException(msg);
		}

		var params = new HashMap<String, Object>(8);
		if ( parameters != null ) {
			params.putAll(parameters);
		}
		params.put(TransformService.PARAM_USER_ID, userId);
		params.put(TransformService.PARAM_ENDPOINT_ID, endpointId.toString());
		params.put(TransformService.PARAM_TRANSFORM_ID, endpoint.getTransformId());
		params.put(TransformService.PARAM_CONFIGURATION_CACHE_KEY, xform.ident());

		byte[] prevInputData = null;
		Iterable<Datum> datum;
		try {
			if ( previousInputKey != null ) {
				// if no previous input has been cached then immediately return an empty
				// result, to wait for next input
				prevInputData = previousInputDataDao.getAndPut(previousInputKey, inputData);
				if ( prevInputData == null ) {
					return List.of();
				}
				params.put(TransformService.PARAM_PREVIOUS_INPUT,
						new ByteArrayInputStream(prevInputData));
			}

			datum = xformService.transform(in, contentType, xform, params);

			if ( log.isTraceEnabled() ) {
				log.trace(
						"Transformed user {} endpoint {} to datum with service {}; parameters {}; previous content [{}]; content [{}]; datum: {}",
						userId, endpointId, xformServiceId, params,
						eventContentValue(contentType, prevInputData),
						eventContentValue(contentType, inputData), datum);
			}
		} catch ( Exception e ) {
			Throwable root = e;
			while ( root.getCause() != null ) {
				root = root.getCause();
			}
			String msg = "Error executing transform: " + root.getMessage();

			if ( log.isWarnEnabled() ) {
				log.warn(
						"Error transforming user {} endpoint {} to datum with service {}; parameters {}; previous content [{}]; content: [{}]",
						userId, endpointId, xformServiceId, params,
						eventContentValue(contentType, prevInputData),
						eventContentValue(contentType, inputData), e);
			}

			addUserEvent(userEventAppenderBiz, userId, importErrorEvent(msg, endpoint, xform,
					contentType, inputData, prevInputData, parameters));
			if ( e instanceof IOException ioe ) {
				throw ioe;
			} else if ( e instanceof RuntimeException re ) {
				throw re;
			} else {
				throw new RuntimeException(e);
			}
		}

		final Instant now = clock.instant();

		final var nodeDatum = new ArrayList<GeneralNodeDatum>(8);
		for ( Datum d : datum ) {
			if ( DatumUtils.convertGeneralDatum(d, now) instanceof GeneralNodeDatum converted ) {
				// use the endpoint's node/source IDs if provided; as the datum ID is
				// immutable, each override replaces gnd with a copy using the new ID
				GeneralNodeDatum gnd = converted;
				if ( endpoint.getNodeId() != null ) {
					gnd = gnd.copyWithId(new GeneralNodeDatumPK(endpoint.getNodeId(), gnd.getCreated(),
							gnd.getSourceId()));
				} else if ( parameters != null && parameters.get(PARAM_NODE_ID) != null ) {
					try {
						gnd = gnd.copyWithId(
								new GeneralNodeDatumPK(Long.valueOf(parameters.get(PARAM_NODE_ID)),
										gnd.getCreated(), gnd.getSourceId()));
					} catch ( IllegalArgumentException e ) {
						// ignore and continue
					}
				}
				if ( endpoint.getSourceId() != null ) {
					gnd = gnd.copyWithId(new GeneralNodeDatumPK(gnd.getNodeId(), gnd.getCreated(),
							endpoint.getSourceId()));
				} else if ( parameters != null && parameters.get(PARAM_SOURCE_ID) != null ) {
					gnd = gnd.copyWithId(new GeneralNodeDatumPK(gnd.getNodeId(), gnd.getCreated(),
							parameters.get(PARAM_SOURCE_ID)));
				}
				nodeDatum.add(gnd);
			}
		}

		// verify all datum before saving any, so nothing is saved from a denied request
		try {
			for ( GeneralNodeDatum gnd : nodeDatum ) {
				verifyPolicy(policy, endpoint, gnd.getNodeId(), gnd.getSourceId());
			}
		} catch ( AuthorizationException e ) {
			addUserEvent(userEventAppenderBiz, userId, importErrorEvent(tokenDeniedMessage(endpoint, e),
					endpoint, xform, contentType, inputData, prevInputData, parameters));
			throw e;
		}

		var result = (endpoint.isIncludeResponseBody() ? new ArrayList<DatumId>(nodeDatum.size())
				: null);
		for ( GeneralNodeDatum gnd : nodeDatum ) {
			// verify ownership node is owner of endpoint
			final Long nodeId = gnd.getNodeId();
			final String sourceId = gnd.getSourceId();
			SolarNodeOwnership owner = requireNonNullObject(nodeOwnershipDao.ownershipForNodeId(nodeId),
					nodeId);
			if ( !userId.equals(owner.getUserId()) ) {
				var ex = new AuthorizationException(Reason.ACCESS_DENIED, nodeId);
				addUserEvent(userEventAppenderBiz, userId, importErrorEvent(ex.getMessage(), endpoint,
						xform, contentType, inputData, prevInputData, parameters));
				throw ex;
			}

			DatumPK pk = datumDao.persist(gnd);
			if ( pk != null && result != null ) {
				result.add(DatumId.nodeId(nodeId, sourceId, pk.getTimestamp()));
			}

			try {
				if ( fluxPublisher != null && fluxPublisher.isConfigured() ) {
					fluxPublisher.processDatum(gnd);
				}
			} catch ( Exception e ) {
				log.warn("Error publishing endpoint {} datum {}: {}", endpoint.getId(), gnd, e, e);
			}
		}
		return result != null ? Collections.unmodifiableList(result) : null;
	}

	/**
	 * Get the key to track the previous input of an endpoint with.
	 *
	 * <p>
	 * The node and source must be provided as parameters.
	 * </p>
	 *
	 * @param userId
	 *        the user ID
	 * @param endpoint
	 *        the endpoint
	 * @param parameters
	 *        the parameters
	 * @return the key, or {@code null} if the previous input is not tracked
	 */
	private static @Nullable UserLongStringCompositePK previousInputKey(Long userId,
			EndpointConfiguration endpoint, @Nullable Map<String, String> parameters) {
		if ( !endpoint.isPreviousInputTracking() || parameters == null
				|| parameters.get(PARAM_NODE_ID) == null || parameters.get(PARAM_SOURCE_ID) == null ) {
			return null;
		}
		try {
			return new UserLongStringCompositePK(userId, Long.valueOf(parameters.get(PARAM_NODE_ID)),
					parameters.get(PARAM_SOURCE_ID));
		} catch ( IllegalArgumentException e ) {
			// ignore and continue
			return null;
		}
	}

	private static String tokenDeniedMessage(EndpointConfiguration endpoint, AuthorizationException e) {
		return "Not allowed by security token %s that the endpoint was saved with: %s"
				.formatted(endpoint.getTokenId(), e.getMessage());
	}

	/**
	 * Get the current security policy of the token an endpoint was last saved
	 * with.
	 *
	 * @param endpoint
	 *        the endpoint
	 * @return the policy, or {@code null} if the endpoint was not saved with a
	 *         token or the token does not have any policy
	 * @throws AuthorizationException
	 *         if the token does not allow anything, because it does not exist
	 *         any more, or is disabled or expired
	 */
	private @Nullable SecurityPolicy tokenPolicy(EndpointConfiguration endpoint) {
		final String tokenId = endpoint.getTokenId();
		if ( tokenId == null ) {
			return null;
		}
		final SecurityToken token = securityTokenDao.securityTokenForId(tokenId);
		final SecurityPolicy policy = (token != null ? token.getPolicy() : null);
		if ( token == null || token.getTokenType() != SecurityTokenType.User
				|| !endpoint.getUserId().equals(token.getUserId())
				|| (policy != null && !policy.isValidAt(clock.instant())) ) {
			log.warn("Access DENIED to endpoint {} saved with token {}; token not valid",
					endpoint.getEndpointId(), tokenId);
			// the token is not for the client that posts data to know about
			throw new AuthorizationException(Reason.ACCESS_DENIED, endpoint.getEndpointId());
		}
		return policy;
	}

	/**
	 * Verify that a security policy allows saving datum for a node and source.
	 *
	 * @param policy
	 *        the policy, or {@code null} if not restricted
	 * @param endpoint
	 *        the endpoint
	 * @param nodeId
	 *        the node ID
	 * @param sourceId
	 *        the source ID
	 * @throws AuthorizationException
	 *         if the policy does not allow the node or source
	 */
	private void verifyPolicy(@Nullable SecurityPolicy policy, EndpointConfiguration endpoint,
			@Nullable Long nodeId, @Nullable String sourceId) {
		if ( policy == null ) {
			return;
		}
		final Set<Long> nodeIds = policy.getNodeIds();
		if ( nodeIds != null && !nodeIds.isEmpty() && (nodeId == null || !nodeIds.contains(nodeId)) ) {
			log.warn("Access DENIED to node {} for endpoint {} saved with token {}; node not included",
					nodeId, endpoint.getEndpointId(), endpoint.getTokenId());
			throw new AuthorizationException(Reason.ACCESS_DENIED, nodeId);
		}
		final Set<String> sourceIds = policy.getSourceIds();
		if ( sourceIds != null && !sourceIds.isEmpty() ) {
			if ( sourceId == null || SOURCE_ID_MATCHER.isPattern(sourceId) ) {
				log.warn("Access DENIED to source {} for endpoint {} saved with token {}", sourceId,
						endpoint.getEndpointId(), endpoint.getTokenId());
				throw new AuthorizationException(Reason.ACCESS_DENIED, sourceId);
			}
			new SecurityPolicyEnforcer(policy, endpoint.getTokenId(), null, SOURCE_ID_MATCHER)
					.verifySourceIds(new String[] { sourceId });
		}
	}

	/**
	 * Get the SolarFlux publisher.
	 *
	 * @return the publisher, or {@code null}
	 */
	public final @Nullable DatumProcessor getFluxPublisher() {
		return fluxPublisher;
	}

	/**
	 * Set the SolarFlux publisher.
	 *
	 * @param fluxPublisher
	 *        the publisher to set
	 */
	public final void setFluxPublisher(@Nullable DatumProcessor fluxPublisher) {
		this.fluxPublisher = fluxPublisher;
	}

	/**
	 * Get the user event appender service.
	 *
	 * @return the service
	 * @since 1.2
	 */
	public final @Nullable UserEventAppenderBiz getUserEventAppenderBiz() {
		return userEventAppenderBiz;
	}

	/**
	 * Set the user event appender service.
	 *
	 * @param userEventAppenderBiz
	 *        the service to set
	 * @since 1.2
	 */
	public final void setUserEventAppenderBiz(@Nullable UserEventAppenderBiz userEventAppenderBiz) {
		this.userEventAppenderBiz = userEventAppenderBiz;
	}

}
