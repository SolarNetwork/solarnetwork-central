/* ==================================================================
 * SecurityPolicyDatumStreamsAccessorTests.java - 31/12/2026 5:00:00 pm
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

package net.solarnetwork.central.datum.support.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.datum.biz.DatumStreamsAccessor;
import net.solarnetwork.central.datum.support.SecurityPolicyDatumStreamsAccessor;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.datum.BasicObjectDatumStreamMetadata;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.GeneralDatum;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * Test cases for the {@link SecurityPolicyDatumStreamsAccessor} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class SecurityPolicyDatumStreamsAccessorTests {

	private static final ObjectDatumKind NODE = ObjectDatumKind.Node;

	@Mock
	private DatumStreamsAccessor delegate;

	private final Instant ts = Instant.parse("2026-12-31T00:00:00Z");
	private final Long nodeId = randomLong();

	@BeforeEach
	public void setup() {
		// provide datum for everything asked for
		lenient().when(delegate.at(any(), any(), any(), any())).thenAnswer(i -> datum(i.getArgument(2)));
		lenient().when(delegate.offset(any(), any(), any(), anyInt()))
				.thenAnswer(i -> datum(i.getArgument(2)));
		lenient().when(delegate.offset(any(), any(), any(), any(), anyInt()))
				.thenAnswer(i -> datum(i.getArgument(2)));
	}

	private Datum datum(String sourceId) {
		return GeneralDatum.nodeDatum(nodeId, sourceId, ts, new DatumSamples());
	}

	private static SecurityPolicyDatumStreamsAccessor accessor(DatumStreamsAccessor delegate,
			Set<Long> nodeIds, Set<String> sourceIds) {
		return new SecurityPolicyDatumStreamsAccessor(delegate,
				BasicSecurityPolicy.builder().withNodeIds(nodeIds).withSourceIds(sourceIds).build());
	}

	private static void thenDenied(String description, ThrowingCallable call) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(call)
			.returns(AuthorizationException.Reason.ACCESS_DENIED, AuthorizationException::getReason)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/A/1", "/a/1", "/A/1/2" })
	public void source_allowed(String sourceId) {
		// GIVEN
		final var accessor = accessor(delegate, null, Set.of("/A/**"));

		// THEN
		// @formatter:off
		and.then(List.of(
				accessor.at(NODE, nodeId, sourceId, ts),
				accessor.offset(NODE, nodeId, sourceId, 0),
				accessor.offset(NODE, nodeId, sourceId, ts, 0),
				accessor.latest(NODE, nodeId, sourceId),
				accessor.latest(NODE, nodeId, sourceId, ts)
				))
			.as("Datum of delegate returned")
			.allSatisfy(d -> and.then(d.getSourceId()).isEqualTo(sourceId))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/B/1", "/AB/1", "/A/**", "/A/*", "/**", "/A/{x}" })
	public void source_denied(String sourceId) {
		// GIVEN
		final var accessor = accessor(delegate, null, Set.of("/A/**"));

		// THEN
		thenDenied("At date", () -> accessor.at(NODE, nodeId, sourceId, ts));
		thenDenied("Offset", () -> accessor.offset(NODE, nodeId, sourceId, 0));
		thenDenied("Offset from date", () -> accessor.offset(NODE, nodeId, sourceId, ts, 0));
		thenDenied("Latest", () -> accessor.latest(NODE, nodeId, sourceId));
		thenDenied("Latest before date", () -> accessor.latest(NODE, nodeId, sourceId, ts));
		then(delegate).shouldHaveNoInteractions();
	}

	@Test
	public void source_matching_filtered() {
		// GIVEN
		final Collection<Datum> all = Stream.of("/A/1", "/B/1", "/a/2").map(this::datum).toList();
		given(delegate.atMatching(NODE, nodeId, "/**", ts)).willReturn(all);
		given(delegate.offsetMatching(NODE, nodeId, "/**", 0)).willReturn(all);
		given(delegate.offsetMatching(NODE, nodeId, "/**", ts, 0)).willReturn(all);
		given(delegate.rangeMatching(NODE, nodeId, "/**", ts, ts)).willReturn(all);
		final var accessor = accessor(delegate, null, Set.of("/A/**"));

		// THEN
		// @formatter:off
		and.then(List.of(
				accessor.atMatching(NODE, nodeId, "/**", ts),
				accessor.offsetMatching(NODE, nodeId, "/**", 0),
				accessor.offsetMatching(NODE, nodeId, "/**", ts, 0),
				accessor.rangeMatching(NODE, nodeId, "/**", ts, ts)
				))
			.as("Datum of sources that are not allowed left out")
			.allSatisfy(l -> and.then(l).extracting(Datum::getSourceId).containsExactly("/A/1", "/a/2"))
			;
		// @formatter:on
	}

	@Test
	public void node_denied() {
		// GIVEN
		final var accessor = accessor(delegate, Set.of(randomLong()), null);

		// THEN
		thenDenied("At date", () -> accessor.at(NODE, nodeId, "/A/1", ts));
		thenDenied("Offset", () -> accessor.offset(NODE, nodeId, "/A/1", 0));
		thenDenied("Offset from date", () -> accessor.offset(NODE, nodeId, "/A/1", ts, 0));
		thenDenied("At date matching", () -> accessor.atMatching(NODE, nodeId, null, ts));
		thenDenied("Offset matching", () -> accessor.offsetMatching(NODE, nodeId, null, 0));
		thenDenied("Offset from date matching",
				() -> accessor.offsetMatching(NODE, nodeId, null, ts, 0));
		thenDenied("Range matching", () -> accessor.rangeMatching(NODE, nodeId, null, ts, ts));
		then(delegate).shouldHaveNoInteractions();
	}

	@Test
	public void node_allowed() {
		// GIVEN
		final var accessor = accessor(delegate, Set.of(nodeId), null);

		// THEN
		// @formatter:off
		and.then(accessor.at(NODE, nodeId, "/B/1", ts))
			.as("Any source of allowed node available")
			.isNotNull()
			;
		// @formatter:on
	}

	@Test
	public void findStreams_filtered() {
		// GIVEN
		final Long otherNodeId = randomLong();
		final List<ObjectDatumStreamMetadata> all = Stream
				.of(meta(nodeId, "/A/1"), meta(nodeId, "/B/1"), meta(otherNodeId, "/A/1")).toList();
		given(delegate.findStreams(NODE, "q", "/**", "t")).willReturn(all);
		final var accessor = accessor(delegate, Set.of(nodeId), Set.of("/A/**"));

		// THEN
		// @formatter:off
		and.then(accessor.findStreams(NODE, "q", "/**", "t"))
			.as("Streams of other nodes and sources left out")
			.containsExactly(all.getFirst())
			;
		// @formatter:on
	}

	private static ObjectDatumStreamMetadata meta(Long nodeId, String sourceId) {
		return BasicObjectDatumStreamMetadata.emptyMeta(UUID.randomUUID(), "UTC", NODE, nodeId,
				sourceId);
	}

}
