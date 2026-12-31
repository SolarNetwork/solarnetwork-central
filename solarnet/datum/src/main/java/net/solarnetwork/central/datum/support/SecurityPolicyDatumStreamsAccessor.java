/* ==================================================================
 * SecurityPolicyDatumStreamsAccessor.java - 31/12/2026 5:00:00 pm
 *
 * Copyright 2026 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.support;

import static net.solarnetwork.central.datum.support.DatumUtils.SOURCE_ID_MATCHER;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.datum.biz.DatumStreamsAccessor;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * {@link DatumStreamsAccessor} that restricts another one to the nodes and
 * sources a security policy allows.
 *
 * <p>
 * Asking for a specific node or source that is not allowed results in an
 * {@link AuthorizationException}. When matching sources with a pattern, the
 * ones that are not allowed are left out of the results.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class SecurityPolicyDatumStreamsAccessor implements DatumStreamsAccessor {

	private final DatumStreamsAccessor delegate;
	private final Set<Long> nodeIds;
	private final Set<String> sourceIds;

	/**
	 * Constructor.
	 *
	 * @param delegate
	 *        the accessor to restrict
	 * @param policy
	 *        the policy to restrict the accessor to
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public SecurityPolicyDatumStreamsAccessor(DatumStreamsAccessor delegate, SecurityPolicy policy) {
		super();
		this.delegate = requireNonNullArgument(delegate, "delegate");
		final Set<Long> nodeIds = requireNonNullArgument(policy, "policy").getNodeIds();
		this.nodeIds = (nodeIds != null ? nodeIds : Set.of());
		final Set<String> sourceIds = policy.getSourceIds();
		this.sourceIds = (sourceIds != null ? sourceIds : Set.of());
	}

	private boolean allowsSource(@Nullable String sourceId) {
		// a pattern could match more than what is allowed
		return sourceIds.isEmpty() || (sourceId != null && !SOURCE_ID_MATCHER.isPattern(sourceId)
				&& sourceIds.stream().anyMatch(p -> SOURCE_ID_MATCHER.match(p, sourceId)));
	}

	private void requireObject(ObjectDatumKind kind, Long objectId) {
		if ( kind == ObjectDatumKind.Node && !nodeIds.isEmpty() && !nodeIds.contains(objectId) ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, objectId);
		}
	}

	private void requireSource(ObjectDatumKind kind, Long objectId, String sourceId) {
		requireObject(kind, objectId);
		if ( !allowsSource(sourceId) ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, sourceId);
		}
	}

	private Collection<Datum> allowedDatum(Collection<Datum> datum) {
		if ( sourceIds.isEmpty() ) {
			return datum;
		}
		return datum.stream().filter(d -> allowsSource(d.getSourceId())).toList();
	}

	@Override
	public @Nullable Datum at(ObjectDatumKind kind, Long objectId, String sourceId, Instant timestamp) {
		requireSource(kind, objectId, sourceId);
		return delegate.at(kind, objectId, sourceId, timestamp);
	}

	@Override
	public Collection<Datum> atMatching(ObjectDatumKind kind, Long objectId,
			@Nullable String sourceIdPattern, Instant timestamp) {
		requireObject(kind, objectId);
		return allowedDatum(delegate.atMatching(kind, objectId, sourceIdPattern, timestamp));
	}

	@Override
	public @Nullable Datum offset(ObjectDatumKind kind, Long objectId, String sourceId, int offset) {
		requireSource(kind, objectId, sourceId);
		return delegate.offset(kind, objectId, sourceId, offset);
	}

	@Override
	public Collection<Datum> offsetMatching(ObjectDatumKind kind, Long objectId,
			@Nullable String sourceIdPattern, int offset) {
		requireObject(kind, objectId);
		return allowedDatum(delegate.offsetMatching(kind, objectId, sourceIdPattern, offset));
	}

	@Override
	public @Nullable Datum offset(ObjectDatumKind kind, Long objectId, String sourceId,
			Instant timestamp, int offset) {
		requireSource(kind, objectId, sourceId);
		return delegate.offset(kind, objectId, sourceId, timestamp, offset);
	}

	@Override
	public Collection<Datum> offsetMatching(ObjectDatumKind kind, Long objectId,
			@Nullable String sourceIdPattern, Instant timestamp, int offset) {
		requireObject(kind, objectId);
		return allowedDatum(delegate.offsetMatching(kind, objectId, sourceIdPattern, timestamp, offset));
	}

	@Override
	public Collection<Datum> rangeMatching(ObjectDatumKind kind, Long objectId,
			@Nullable String sourceIdPattern, Instant from, Instant to) {
		requireObject(kind, objectId);
		return allowedDatum(delegate.rangeMatching(kind, objectId, sourceIdPattern, from, to));
	}

	@Override
	public Collection<ObjectDatumStreamMetadata> findStreams(ObjectDatumKind kind, String query,
			@Nullable String sourceIdPattern, String @Nullable... tags) {
		return delegate.findStreams(kind, query, sourceIdPattern, tags).stream()
				.filter(m -> allowsSource(m.getSourceId()) && (m.getKind() != ObjectDatumKind.Node
						|| nodeIds.isEmpty() || nodeIds.contains(m.getObjectId())))
				.toList();
	}

}
