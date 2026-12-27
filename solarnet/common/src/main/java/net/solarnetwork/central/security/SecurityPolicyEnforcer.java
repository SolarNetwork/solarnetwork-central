/* ==================================================================
 * SecurityPolicyEnforcer.java - 10/10/2016 8:33:46 PM
 *
 * Copyright 2007-2016 SolarNetwork.net Dev Team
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

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.ClassUtils;
import org.springframework.util.PathMatcher;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.support.AntPatternUtils;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Support for enforcing a {@link SecurityPolicy} on domain objects.
 *
 * @author matt
 * @version 3.4
 * @since 1.12
 */
public class SecurityPolicyEnforcer implements InvocationHandler {

	/**
	 * A character the {@code solarcommon.ant_pattern_to_regexp()} database
	 * function removes from source ID patterns, so the database would use a
	 * different pattern than the one verified here.
	 */
	private static final char DATABASE_REMOVED_CHARACTER = '\u0001';

	private final @Nullable Object delegate;
	private final @Nullable SecurityPolicy policy;
	private final @Nullable Object principal;
	private final @Nullable PathMatcher pathMatcher;
	private final @Nullable SecurityPolicyMetadataType metadataType;
	private final @Nullable Consumer<Long> nodeIdValidator;
	private final @Nullable Function<UUID[], Map<UUID, ObjectDatumStreamMetadataId>> streamIdProvider;

	private Long @Nullable [] cachedNodeIds;
	private String @Nullable [] cachedSourceIds;
	private UUID @Nullable [] cachedStreamIds;
	private @Nullable GeneralDatumMetadata cachedMetadata;
	private boolean filtered;

	private static final Logger LOG = LoggerFactory.getLogger(SecurityPolicyEnforcer.class);

	/**
	 * Construct a new enforcer.
	 *
	 * @param policy
	 *        The policy to enforce.
	 * @param principal
	 *        The active principal.
	 * @param delegate
	 *        The domain object to enforce the policy on.
	 */
	public SecurityPolicyEnforcer(@Nullable SecurityPolicy policy, @Nullable Object principal,
			@Nullable Object delegate) {
		this(policy, principal, delegate, null);
	}

	/**
	 * Construct a new enforcer with patch matching support.
	 *
	 * @param policy
	 *        The policy to enforce.
	 * @param principal
	 *        The active principal.
	 * @param delegate
	 *        The domain object to enforce the policy on.
	 * @param pathMatcher
	 *        The path matcher to use.
	 * @since 1.1
	 */
	public SecurityPolicyEnforcer(@Nullable SecurityPolicy policy, @Nullable Object principal,
			@Nullable Object delegate, @Nullable PathMatcher pathMatcher) {
		this(policy, principal, delegate, pathMatcher, null);
	}

	/**
	 * Construct a new enforcer with patch matching support.
	 *
	 * @param policy
	 *        The policy to enforce.
	 * @param principal
	 *        The active principal.
	 * @param delegate
	 *        The domain object to enforce the policy on.
	 * @param pathMatcher
	 *        The path matcher to use.
	 * @param metadataType
	 *        The type of metadata associated with {@code delegate}, or
	 *        {@code null}.
	 * @since 1.2
	 */
	public SecurityPolicyEnforcer(@Nullable SecurityPolicy policy, @Nullable Object principal,
			@Nullable Object delegate, @Nullable PathMatcher pathMatcher,
			@Nullable SecurityPolicyMetadataType metadataType) {
		this(policy, principal, delegate, pathMatcher, metadataType, null, null);
	}

	/**
	 * Construct a new enforcer with patch matching support.
	 *
	 * @param policy
	 *        The optional policy to enforce.
	 * @param principal
	 *        The active principal.
	 * @param delegate
	 *        The domain object to enforce the policy on.
	 * @param pathMatcher
	 *        The path matcher to use.
	 * @param metadataType
	 *        The type of metadata associated with {@code delegate}, or
	 *        {@code null}.
	 * @param nodeIdValidator
	 *        an optional node ID validator
	 * @param streamIdProvider
	 *        and optional stream ID provider
	 * @since 3.1
	 */
	public SecurityPolicyEnforcer(@Nullable SecurityPolicy policy, @Nullable Object principal,
			@Nullable Object delegate, @Nullable PathMatcher pathMatcher,
			@Nullable SecurityPolicyMetadataType metadataType, @Nullable Consumer<Long> nodeIdValidator,
			@Nullable Function<UUID[], Map<UUID, ObjectDatumStreamMetadataId>> streamIdProvider) {
		super();
		this.delegate = delegate;
		this.policy = policy;
		this.principal = principal;
		this.pathMatcher = pathMatcher;
		this.metadataType = metadataType;
		this.nodeIdValidator = nodeIdValidator;
		this.streamIdProvider = streamIdProvider;
	}

	/**
	 * Wrap an object with a {@link SecurityPolicyEnforcer}, enforcing policy
	 * properties.
	 *
	 * <p>
	 * This will return a proxy object that implements all interfaces on the
	 * provided enforcer's {@code delegate} property.
	 * </p>
	 *
	 * @param <T>
	 *        the return object type
	 * @param enforcer
	 *        The policy enforcer.
	 * @return A new wrapped object.
	 * @throws IllegalArgumentException
	 *         if {@code enforcer.delegate} is {@code null}
	 */
	@SuppressWarnings({ "unchecked", "TypeParameterUnusedInFormals" })
	public static <T> T createSecurityPolicyProxy(SecurityPolicyEnforcer enforcer) {
		final Object delegate = requireNonNullArgument(
				requireNonNullArgument(enforcer, "enforcer").getDelegate(), "delegate");
		Class<?>[] interfaces = ClassUtils.getAllInterfaces(delegate);
		return (T) Proxy.newProxyInstance(delegate.getClass().getClassLoader(), interfaces, enforcer);
	}

	private static final String[] GETTERS_TO_VERIFY = new String[] { "getNodeIds", "getSourceIds",
			"getStreamIds", "getAggregation", "getMetadata" };

	/**
	 * Verify the security policy on all supported properties immediately.
	 *
	 * @return {@code true} if no filtering is required on the delegate,
	 *         {@code false} if filtering is required (and
	 *         {@link #createSecurityPolicyProxy(SecurityPolicyEnforcer)} should
	 *         be called for example)
	 * @throws AuthorizationException
	 *         if any policy fails, or a property cannot be verified
	 */
	public boolean verify() {
		final Object delegate = getDelegate();
		if ( delegate == null ) {
			return true;
		}
		for ( String methodName : GETTERS_TO_VERIFY ) {
			try {
				Method m = delegate.getClass().getMethod(methodName);
				invoke(null, m, null);
			} catch ( AuthorizationException e ) {
				throw e;
			} catch ( NoSuchMethodException | IllegalAccessException e ) {
				// delegate does not provide this property, so nothing to verify
			} catch ( Throwable e ) {
				// do not treat a property that cannot be verified as verified
				final Throwable cause = (e instanceof InvocationTargetException ite
						&& ite.getCause() != null ? ite.getCause() : e);
				LOG.warn("Access DENIED to {} for {}: error verifying policy: {}", methodName, principal,
						cause.toString());
				throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, methodName,
						cause);
			}
		}
		return !filtered;
	}

	@Override
	public @Nullable Object invoke(@Nullable Object proxy, Method method, Object @Nullable [] args)
			throws Throwable {
		final String methodName = method.getName();
		if ( proxy != null && method.isDefault() && !isOverriddenByDelegate(method) ) {
			// invoke default methods on the proxy, so the properties they derive
			// from, such as the object IDs of a datum criteria, are verified
			return InvocationHandler.invokeDefault(proxy, method, args);
		}
		final Object delegateResult = method.invoke(delegate, args);
		if ( "getNodeIds".equals(methodName) || "getNodeId".equals(methodName) ) {
			Long[] nodeIds;
			if ( methodName.endsWith("s") ) {
				nodeIds = (Long[]) delegateResult;
			} else {
				nodeIds = (delegateResult != null ? new Long[] { (Long) delegateResult } : null);
			}
			Long[] result = verifyNodeIds(nodeIds);
			if ( result == null || result.length < 1 || methodName.endsWith("s") ) {
				return result;
			}
			return result[0];
		} else if ( "getSourceIds".equals(methodName) || "getSourceId".equals(methodName) ) {
			String[] sourceIds;
			if ( methodName.endsWith("s") ) {
				sourceIds = (String[]) delegateResult;
			} else {
				sourceIds = (delegateResult != null ? new String[] { (String) delegateResult } : null);
			}
			String[] result = verifySourceIds(sourceIds, true);
			if ( result == null || result.length < 1 || methodName.endsWith("s") ) {
				return result;
			}
			return result[0];
		} else if ( "getStreamIds".equals(methodName) || "getStreamId".equals(methodName) ) {
			UUID[] streamIds;
			if ( methodName.endsWith("s") ) {
				streamIds = (UUID[]) delegateResult;
			} else {
				streamIds = (delegateResult != null ? new UUID[] { (UUID) delegateResult } : null);
			}
			UUID[] result = verifyStreamIds(streamIds);
			if ( result == null || result.length < 1 || methodName.endsWith("s") ) {
				return result;
			}
			return result[0];
		} else if ( "getAggregation".equals(methodName) ) {
			Aggregation agg = (Aggregation) delegateResult;
			return verifyAggregation(agg);
		} else if ( "getMetadata".equals(methodName) ) {
			GeneralDatumMetadata meta = (GeneralDatumMetadata) delegateResult;
			return verifyMetadata(meta, true);
		}
		return delegateResult;
	}

	/**
	 * Test if a default interface method is overridden by the delegate.
	 *
	 * @param method
	 *        the method being invoked
	 * @return {@code true} if the delegate class provides its own
	 *         implementation of {@code method}
	 */
	private boolean isOverriddenByDelegate(Method method) {
		final Object d = delegate;
		if ( d == null ) {
			return false;
		}
		try {
			return !d.getClass().getMethod(method.getName(), method.getParameterTypes()).isDefault();
		} catch ( NoSuchMethodException e ) {
			return false;
		}
	}

	/**
	 * Verify an arbitrary list of node IDs against the configured policy.
	 *
	 * @param nodeIds
	 *        The node IDs to verify.
	 * @return The allowed node IDs.
	 * @throws AuthorizationException
	 *         if no node IDs are allowed
	 */
	public Long @Nullable [] verifyNodeIds(Long @Nullable [] nodeIds) {
		return verifyNodeIds(nodeIds, true);
	}

	private Long @Nullable [] verifyNodeIds(Long @Nullable [] nodeIds, boolean cacheResults) {
		if ( cacheResults && cachedNodeIds != null ) {
			return (cachedNodeIds.length == 0 ? null : cachedNodeIds);
		}
		final Set<Long> policyNodeIds = (policy != null ? policy.getNodeIds() : null);

		if ( (policyNodeIds == null || policyNodeIds.isEmpty()) && nodeIdValidator == null ) {
			return nodeIds;
		}

		if ( (nodeIds == null || nodeIds.length < 1) && policyNodeIds != null
				&& !policyNodeIds.isEmpty() ) {
			// no node IDs provided, set to policy node IDs
			nodeIds = policyNodeIds.toArray(Long[]::new);
			filtered = true;
		}

		if ( nodeIds != null && nodeIds.length > 0 ) {
			// remove any node IDs not in the policy or failing validation
			Set<Long> nodeIdsSet = new LinkedHashSet<>(Arrays.asList(nodeIds));
			List<Long> removedNodeIds = null;
			for ( Iterator<Long> itr = nodeIdsSet.iterator(); itr.hasNext(); ) {
				Long nodeId = itr.next();
				if ( policyNodeIds != null && !policyNodeIds.contains(nodeId) ) {
					if ( removedNodeIds == null ) {
						removedNodeIds = new ArrayList<>(8);
					}
					removedNodeIds.add(nodeId);
					itr.remove();
				} else if ( nodeIdValidator != null ) {
					try {
						nodeIdValidator.accept(nodeId);
					} catch ( AuthorizationException e ) {
						if ( removedNodeIds == null ) {
							removedNodeIds = new ArrayList<>(8);
						}
						removedNodeIds.add(nodeId);
						itr.remove();
					}
				}
			}
			if ( nodeIdsSet.isEmpty() ) {
				LOG.warn("Access DENIED to nodes {} for {}: policy restriction", nodeIds, principal);
				throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, nodeIds);
			} else if ( nodeIdsSet.size() < nodeIds.length ) {
				LOG.warn("Access REMOVED to nodes {} for {}: policy and/or validation restriction",
						removedNodeIds, principal);
				filtered = true;
				nodeIds = nodeIdsSet.toArray(Long[]::new);
			}
		}

		if ( cacheResults ) {
			cachedNodeIds = (nodeIds == null ? new Long[0] : nodeIds);
		}
		return nodeIds;
	}

	/**
	 * Verify an arbitrary list of stream IDs against the configured policy.
	 *
	 * @param streamIds
	 *        The stream IDs to verify.
	 * @return The allowed stream IDs.
	 * @throws AuthorizationException
	 *         if no stream IDs are allowed
	 */
	public UUID @Nullable [] verifyStreamIds(UUID @Nullable [] streamIds) {
		if ( streamIdProvider == null ) {
			return streamIds;
		}

		if ( cachedStreamIds != null ) {
			return (cachedStreamIds.length == 0 ? null : cachedStreamIds);
		}

		if ( streamIds != null && streamIds.length > 0 ) {
			// resolve node IDs and source IDs from stream IDs, then validate those
			final Map<UUID, ObjectDatumStreamMetadataId> ids = streamIdProvider.apply(streamIds);

			// remove any stream IDs not in the policy or failing validation
			Set<Long> nodeIdsSet = new HashSet<>(ids != null ? ids.size() : 8);
			Set<String> sourceIdSet = new HashSet<>(ids != null ? ids.size() : 8);

			if ( ids != null ) {
				for ( ObjectDatumStreamMetadataId id : ids.values() ) {
					if ( ObjectDatumKind.Node == id.getKind() ) {
						nodeIdsSet.add(id.getObjectId());
					}
					sourceIdSet.add(id.getSourceId());
				}
			}

			Set<Long> verifiedNodeIds = new HashSet<>(
					Arrays.asList(verifyNodeIds(nodeIdsSet.toArray(Long[]::new), false)));
			Set<String> verifiedSourceIds = new HashSet<>(
					Arrays.asList(verifySourceIds(sourceIdSet.toArray(String[]::new), false)));

			Set<UUID> resolvedStreamIds = new LinkedHashSet<>(Arrays.asList(streamIds));
			List<UUID> removedStreamIds = null;
			for ( Iterator<UUID> itr = resolvedStreamIds.iterator(); itr.hasNext(); ) {
				UUID streamId = itr.next();
				ObjectDatumStreamMetadataId id = (ids != null ? ids.get(streamId) : null);
				if ( id == null
						|| (ObjectDatumKind.Node == id.getKind()
								&& !verifiedNodeIds.contains(id.getObjectId()))
						|| !verifiedSourceIds.contains(id.getSourceId()) ) {
					if ( removedStreamIds == null ) {
						removedStreamIds = new ArrayList<>(8);
					}
					removedStreamIds.add(streamId);
					itr.remove();
				}
			}
			if ( resolvedStreamIds.isEmpty() ) {
				LOG.warn("Access DENIED to streams {} for {}: policy restriction", streamIds, principal);
				throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, streamIds);
			} else if ( resolvedStreamIds.size() < streamIds.length ) {
				LOG.warn("Access REMOVED to streams {} for {}: policy and/or validation restriction",
						removedStreamIds, principal);
				filtered = true;
				streamIds = resolvedStreamIds.toArray(UUID[]::new);
			}
		}

		cachedStreamIds = (streamIds == null ? new UUID[0] : streamIds);
		return streamIds;
	}

	private boolean matchesPattern(Set<String> patterns, String value) {
		if ( pathMatcher != null ) {
			for ( String pattern : patterns ) {
				if ( pathMatcher.match(pattern, value) ) {
					return true;
				}
			}
		}
		return false;
	}

	private boolean matchesSourcePattern(Set<String> patterns, String sourceId) {
		if ( pathMatcher != null ) {
			final String value = sourceId.toLowerCase(Locale.ROOT);
			for ( String pattern : patterns ) {
				if ( pathMatcher.match(pattern.toLowerCase(Locale.ROOT), value) ) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean coversSourcePattern(Set<String> patterns, String sourceIdPattern) {
		final String value = sourceIdPattern.toLowerCase(Locale.ROOT);
		for ( String pattern : patterns ) {
			if ( AntPatternUtils.covers(pattern.toLowerCase(Locale.ROOT), value) ) {
				return true;
			}
		}
		return false;
	}

	private static boolean containsSource(Set<String> sourceIds, String sourceId) {
		return sourceIds.contains(sourceId) || sourceIds.stream().anyMatch(sourceId::equalsIgnoreCase);
	}

	private boolean matchesPatternStart(Set<String> patterns, String value) {
		if ( pathMatcher != null ) {
			for ( String pattern : patterns ) {
				if ( pathMatcher.matchStart(pattern, value) ) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Verify an arbitrary list of source IDs against the configured policy.
	 *
	 * <p>
	 * A source ID pattern is only allowed if a policy pattern matches
	 * everything it can match. Any other pattern is replaced by the policy
	 * source IDs it matches, not including policy patterns.
	 * </p>
	 *
	 * <p>
	 * Letter case is ignored, as it is when querying source ID patterns.
	 * </p>
	 *
	 * @param sourceIds
	 *        The source IDs to verify.
	 * @return The allowed source IDs.
	 * @throws AuthorizationException
	 *         if no source IDs are allowed
	 */
	public String @Nullable [] verifySourceIds(String @Nullable [] sourceIds) {
		return verifySourceIds(sourceIds, false);
	}

	private String @Nullable [] verifySourceIds(String @Nullable [] sourceIds,
			final boolean cacheResults) {
		Set<String> policySourceIds = (policy != null ? policy.getSourceIds() : null);

		// verify source IDs
		if ( policySourceIds == null || policySourceIds.isEmpty() ) {
			return sourceIds;
		}
		if ( cacheResults && cachedSourceIds != null ) {
			return (cachedSourceIds.length == 0 ? null : cachedSourceIds);
		}

		if ( sourceIds != null && sourceIds.length > 0 ) {
			Set<String> sourceIdsSet = new LinkedHashSet<>(Arrays.asList(sourceIds));

			// extract policy source ID patterns
			Set<String> policySourceIdPatterns = null;

			// extract input source ID patterns
			Set<String> sourceIdPatterns = null;

			if ( pathMatcher != null ) {
				for ( String policySourceId : policySourceIds ) {
					if ( pathMatcher.isPattern(policySourceId) ) {
						if ( policySourceIdPatterns == null ) {
							policySourceIdPatterns = new LinkedHashSet<>(policySourceIds.size());
						}
						policySourceIdPatterns.add(policySourceId);
					}
				}
				if ( policySourceIdPatterns != null ) {
					Set<String> mutablePolicySourceIds = new LinkedHashSet<>(policySourceIds);
					mutablePolicySourceIds.removeAll(policySourceIdPatterns);
					policySourceIds = mutablePolicySourceIds;
				}

				for ( String sourceId : sourceIds ) {
					if ( pathMatcher.isPattern(sourceId) ) {
						if ( sourceIdPatterns == null ) {
							sourceIdPatterns = new LinkedHashSet<>(sourceIds.length);
						}
						sourceIdPatterns.add(sourceId);
						sourceIdsSet.remove(sourceId);
					}
				}
			}

			// remove any source IDs not in the policy (or not matching a pattern)
			List<String> removedSourceIds = null;
			for ( Iterator<String> itr = sourceIdsSet.iterator(); itr.hasNext(); ) {
				final String sourceId = itr.next();
				if ( containsSource(policySourceIds, sourceId) || (policySourceIdPatterns != null
						&& sourceId.indexOf(DATABASE_REMOVED_CHARACTER) < 0
						&& matchesSourcePattern(policySourceIdPatterns, sourceId)) ) {
					continue;
				}
				if ( removedSourceIds == null ) {
					removedSourceIds = new ArrayList<>(8);
				}
				removedSourceIds.add(sourceId);
				itr.remove();
			}

			// resolve source ID patterns against policy
			if ( sourceIdPatterns != null ) {
				// if a policy source ID pattern matches everything a source ID pattern
				// can match, allow
				if ( policySourceIdPatterns != null ) {
					for ( String sourceIdPattern : sourceIdPatterns ) {
						if ( policySourceIdPatterns.contains(sourceIdPattern)
								|| (sourceIdPattern.indexOf(DATABASE_REMOVED_CHARACTER) < 0
										&& coversSourcePattern(policySourceIdPatterns,
												sourceIdPattern)) ) {
							sourceIdsSet.add(sourceIdPattern);
							continue;
						}
						if ( removedSourceIds == null ) {
							removedSourceIds = new ArrayList<>(8);
						}
						removedSourceIds.add(sourceIdPattern);
					}
				}
				// if a source ID pattern matches a policy source ID and does not match
				// an existing resolved source ID, fill in that policy ID
				// (comparing letter case with the resolved source IDs, because an exact
				// source ID is queried with its letter case)
				for ( String policySourceId : policySourceIds ) {
					if ( matchesSourcePattern(sourceIdPatterns, policySourceId)
							&& !matchesPattern(sourceIdsSet, policySourceId) ) {
						sourceIdsSet.add(policySourceId);

					}
				}
			}

			if ( sourceIdsSet.isEmpty() ) {
				LOG.warn("Access DENIED to sources {} for {}: policy restriction", sourceIds, principal);
				throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, sourceIds);
			} else if ( !sourceIdsSet.equals(new HashSet<>(Arrays.asList(sourceIds))) ) {
				if ( removedSourceIds != null ) {
					LOG.warn("Access REMOVED to sources {} for {}: policy restriction", removedSourceIds,
							principal);
				}
				filtered = true;
				sourceIds = sourceIdsSet.toArray(String[]::new);
			}
		} else {
			// no source IDs provided, set to policy source IDs
			LOG.info("Access RESTRICTED to sources {} for {}: policy restriction", policySourceIds,
					principal);
			filtered = true;
			sourceIds = policySourceIds.toArray(String[]::new);
		}
		if ( cacheResults ) {
			cachedSourceIds = (sourceIds == null ? new String[0] : sourceIds);
		}
		return sourceIds;
	}

	private @Nullable Aggregation verifyAggregation(@Nullable Aggregation agg) {
		final Aggregation min = (policy != null ? policy.getMinAggregation() : null);
		if ( min != null ) {
			if ( agg == null || agg.compareLevel(min) < 0 ) {
				LOG.info("Access RESTRICTED from aggregation {} to {} for {}", agg, min, principal);
				filtered = true;
				return min;
			}
			return agg;
		}
		final Set<Aggregation> allowed = (policy != null ? policy.getAggregations() : null);
		if ( allowed == null || allowed.isEmpty() || allowed.contains(agg) ) {
			return agg;
		}
		LOG.warn("Access DENIED to aggregation {} for {}", agg, principal);
		throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, agg);
	}

	/**
	 * Verify an arbitrary metadata instance against the configured policy.
	 *
	 * @param metadata
	 *        The metadata to verify.
	 * @return The allowed metadata.
	 * @throws AuthorizationException
	 *         if no metadata access is allowed
	 */
	public @Nullable GeneralDatumMetadata verifyMetadata(@Nullable GeneralDatumMetadata metadata) {
		return verifyMetadata(metadata, false);
	}

	private @Nullable GeneralDatumMetadata verifyMetadata(final @Nullable GeneralDatumMetadata meta,
			final boolean cacheResults) {
		final Set<String> policyMetadataPaths = switch (metadataType) {
			case Node -> (policy != null ? policy.getNodeMetadataPaths() : null);

			case User -> (policy != null ? policy.getUserMetadataPaths() : null);

			case null -> null;

			default -> null;
		};

		// verify metadata
		if ( meta == null || policyMetadataPaths == null || policyMetadataPaths.isEmpty() ) {
			return meta;
		}
		if ( cacheResults && cachedMetadata != null ) {
			return cachedMetadata;
		}

		Map<String, Object> infoMap = null;
		if ( meta.getInfo() != null ) {
			infoMap = enforceMetadataPaths(policyMetadataPaths, meta.getInfo(), "/m");
		}

		Map<String, Object> propMap = null;
		if ( meta.getPropertyInfo() != null ) {
			@SuppressWarnings({ "rawtypes", "unchecked" })
			Map<String, Object> pm = (Map) meta.getPropertyInfo();
			propMap = enforceMetadataPaths(policyMetadataPaths, pm, "/pm");
		}

		@SuppressWarnings({ "unchecked", "rawtypes" })
		Map<String, Map<String, Object>> pm = (Map) propMap;
		GeneralDatumMetadata result = new GeneralDatumMetadata(infoMap, pm);
		result.setTags(meta.getTags());
		if ( result.equals(meta) ) {
			return meta;
		}

		if ( infoMap == null && propMap == null ) {
			// no metadata matches any path, so throw exception
			LOG.warn("Access DENIED to metadata {} on {} for {}", meta, delegate, principal);
			throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, meta);
		}

		filtered = true;

		if ( cacheResults ) {
			cachedMetadata = result;
		}
		return result;
	}

	private @Nullable Map<String, Object> enforceMetadataPaths(Set<String> policyPaths,
			@Nullable Map<String, Object> meta, String path) {
		if ( meta == null ) {
			return null;
		}
		Map<String, Object> result = null;
		for ( Map.Entry<String, Object> me : meta.entrySet() ) {
			String entryPath = path + "/" + me.getKey();
			Object val = me.getValue();
			if ( val instanceof Map ) {
				// object node; try to remove entire trees from checking if the path start doesn't match
				if ( !matchesPatternStart(policyPaths, entryPath) ) {
					continue;
				}
				// descend into map path for verification
				@SuppressWarnings("unchecked")
				Map<String, Object> mapVal = (Map<String, Object>) val;
				mapVal = enforceMetadataPaths(policyPaths, mapVal, entryPath);
				if ( mapVal != null ) {
					if ( result == null ) {
						result = new LinkedHashMap<>(meta.size());
					}
					result.put(me.getKey(), mapVal);
				}
			} else {
				// leaf node
				if ( matchesPattern(policyPaths, entryPath) ) {
					if ( result == null ) {
						result = new LinkedHashMap<>(meta.size());
					}
					result.put(me.getKey(), val);
				}
			}
		}
		if ( result == null || result.isEmpty() ) {
			return null;
		}
		return result;
	}

	public @Nullable Object getDelegate() {
		return delegate;
	}

}
