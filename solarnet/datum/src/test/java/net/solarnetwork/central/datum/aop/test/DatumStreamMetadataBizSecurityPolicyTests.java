/* ==================================================================
 * DatumStreamMetadataBizSecurityPolicyTests.java - 22/09/2026 5:23:14 pm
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

package net.solarnetwork.central.datum.aop.test;

import static java.util.stream.Collectors.toSet;
import static net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata.emptyMeta;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import net.solarnetwork.central.datum.aop.DatumStreamMetadataSecurityAspect;
import net.solarnetwork.central.datum.biz.DatumStreamMetadataBiz;
import net.solarnetwork.central.datum.biz.dao.DaoDatumStreamMetadataBiz;
import net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasEntity;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamIdentity;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * Verify {@link DatumStreamMetadataBiz} restricts stream metadata to the actor,
 * and updates only node streams, using the database.
 *
 * @author matt
 * @version 1.1
 */
public class DatumStreamMetadataBizSecurityPolicyTests extends BaseDatumSecurityPolicyTestSupport {

	/** The ways to update a stream. */
	private enum StreamUpdate {

		/** Change the source ID. */
		Ids,

		/** Change the instantaneous property names. */
		Names;

		private @Nullable Object perform(DatumStreamMetadataBiz biz, UUID streamId) {
			return switch (this) {
				case Ids -> biz.updateIdAttributes(ObjectDatumKind.Node, streamId, null, "/new");
				case Names -> biz.updateAttributes(ObjectDatumKind.Node, streamId, null, null,
						new String[] { "power" }, null, null);
			};
		}

	}

	private DatumStreamMetadataBiz biz;

	@BeforeEach
	public void setup() {
		biz = securedProxy((DatumStreamMetadataBiz) new DaoDatumStreamMetadataBiz(datumDao),
				new DatumStreamMetadataSecurityAspect(ownershipDao, datumDao)).proxy();
	}

	private static BasicDatumCriteria nodes(Long... nodeIds) {
		final BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeIds(nodeIds);
		return filter;
	}

	private static Set<UUID> ids(Collection<ObjectDatumStreamMetadataId> results) {
		return results.stream().map(ObjectDatumStreamMetadataId::getStreamId).collect(toSet());
	}

	@Test
	public void user_otherUserNodeExcluded() {
		// GIVEN
		a.userActor().become();

		// WHEN
		var results = biz.findDatumStreamMetadataIds(SecurityUtils.getCurrentActor(),
				nodes(a.privateNodeId(), b.privateNodeId()));

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Only the user's node streams returned")
			.containsExactlyInAnyOrderElementsOf(streamIds(a, a.privateNodeId()))
			;
		// @formatter:on
	}

	@Test
	public void user_allOwnStreams() {
		// GIVEN
		a.userActor().become();

		// WHEN
		var results = biz.findDatumStreamMetadataIds(SecurityUtils.getCurrentActor(),
				new BasicDatumCriteria());

		// THEN
		// @formatter:off
		then(results)
			.as("Only streams of the user's nodes returned")
			.isNotEmpty()
			.allMatch(id -> a.ownsNode(id.getObjectId()))
			;
		// @formatter:on
	}

	@Test
	public void otherUser_nothing() {
		// GIVEN
		b.userActor().become();

		// WHEN
		var results = biz.findDatumStreamMetadata(SecurityUtils.getCurrentActor(),
				nodes(a.privateNodeId()));

		// THEN
		// @formatter:off
		then(results)
			.as("No streams of another user's node returned")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void restrictedToken_policyNodeAndSourceOnly() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		var results = biz.findDatumStreamMetadataIds(SecurityUtils.getCurrentActor(),
				new BasicDatumCriteria());
		var metas = biz.findDatumStreamMetadata(SecurityUtils.getCurrentActor(),
				nodes(a.privateNodeId(), a.otherPrivateNodeId(), b.privateNodeId()));

		// THEN
		final UUID policyStreamId = a.stream(a.otherPrivateNodeId(), a.sourceIds().getFirst())
				.getStreamId();
		// @formatter:off
		then(ids(results))
			.as("Only the policy node source stream returned")
			.containsExactly(policyStreamId)
			;
		then(metas.stream().map(ObjectDatumStreamMetadata::getStreamId).collect(toSet()))
			.as("Only the policy node source stream metadata returned")
			.containsExactly(policyStreamId)
			;
		// @formatter:on
	}

	@Test
	public void dataToken_ownStreams() {
		// GIVEN
		b.dataTokenActor().become();

		// WHEN
		var results = biz.findDatumStreamMetadataIds(SecurityUtils.getCurrentActor(),
				nodes(a.privateNodeId(), b.privateNodeId()));

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Only the token user's node streams returned")
			.containsExactlyInAnyOrderElementsOf(streamIds(b, b.privateNodeId()))
			;
		// @formatter:on
	}

	@Test
	public void node_ownStreamsOnly() {
		// GIVEN
		a.nodeActor().become();

		// WHEN
		var results = biz.findDatumStreamMetadataIds(SecurityUtils.getCurrentActor(),
				nodes(b.privateNodeId()));

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Only the node's own streams returned, whatever nodes are requested")
			.containsExactlyInAnyOrderElementsOf(streamIds(a, a.privateNodeId()))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource
	public void update_ownStream(StreamUpdate update) {
		// GIVEN
		a.userActor().become();
		final UUID streamId = a.stream(a.privateNodeId(), a.sourceIds().getFirst()).getStreamId();

		// WHEN
		final Object result = update.perform(biz, streamId);

		// THEN
		// @formatter:off
		then(result)
			.as("The user's own stream is updated")
			.isNotNull()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource
	public void update_alias(StreamUpdate update) {
		// GIVEN
		a.userActor().become();
		final ObjectDatumStreamIdentity stream = a.stream(a.privateNodeId(), a.sourceIds().getFirst());
		final var alias = new ObjectDatumStreamAliasEntity(UUID.randomUUID(), Instant.now(), null,
				ObjectDatumKind.Node, a.privateNodeId(), "/alias", stream.getObjectId(),
				stream.getSourceId());
		DatumDbUtils.insertObjectDatumStreamAliases(log, jdbcTemplate, List.of(alias));

		// WHEN
		// THEN
		thenUnknownStream("Alias of the user's own stream", update, alias.getStreamId());
	}

	@ParameterizedTest
	@EnumSource
	public void update_locationStream(StreamUpdate update) {
		// GIVEN
		a.userActor().become();

		// a location that has the same ID as the user's node
		final ObjectDatumStreamMetadata meta = emptyMeta(UUID.randomUUID(), "UTC",
				ObjectDatumKind.Location, a.privateNodeId(), "/weather");
		DatumDbUtils.insertObjectDatumStreamMetadata(log, jdbcTemplate, List.of(meta));

		// WHEN
		// THEN
		thenUnknownStream("Location stream given as a node stream", update, meta.getStreamId());
	}

	private void thenUnknownStream(String description, StreamUpdate update, UUID streamId) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(() -> update.perform(biz, streamId))
			.returns(AuthorizationException.Reason.UNKNOWN_OBJECT, AuthorizationException::getReason)
			.returns(streamId, AuthorizationException::getId)
			;
		// @formatter:on
	}

}
