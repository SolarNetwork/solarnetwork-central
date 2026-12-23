/* ==================================================================
 * DatumMetadataBizSecurityPolicyTests.java - 22/09/2026 5:23:14 pm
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
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.JSON;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import net.solarnetwork.central.common.dao.jdbc.JdbcLocationRequestDao;
import net.solarnetwork.central.datum.aop.DatumMetadataSecurityAspect;
import net.solarnetwork.central.datum.biz.DatumMetadataBiz;
import net.solarnetwork.central.datum.biz.dao.DaoDatumMetadataBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Verify security policies are enforced on {@link DatumMetadataBiz} with the
 * {@code DatumMetadataSecurityAspect} aspect applied, using the database.
 *
 * @author matt
 * @version 1.3
 */
public class DatumMetadataBizSecurityPolicyTests extends BaseDatumSecurityPolicyTestSupport {

	private static final String META_JSON = "{\"m\":{\"a\":1}}";

	/** The ways to modify the metadata of a node source. */
	private enum MetadataWrite {

		/** Add metadata, merging with any existing metadata. */
		Add("{\"m\":{\"a\":1, \"b\":2}}"),

		/** Replace any existing metadata. */
		Store("{\"m\":{\"b\":2}}"),

		/** Remove all metadata. */
		Remove(null);

		/** The result of the operation on {@link #META_JSON}. */
		private final @Nullable String expectedJson;

		MetadataWrite(@Nullable String expectedJson) {
			this.expectedJson = expectedJson;
		}

		private void perform(DatumMetadataBiz biz, Long nodeId, String sourceId) {
			final var meta = new GeneralDatumMetadata(Map.of("b", 2));
			switch (this) {
				case Add -> biz.addGeneralNodeDatumMetadata(nodeId, sourceId, meta);
				case Store -> biz.storeGeneralNodeDatumMetadata(nodeId, sourceId, meta);
				case Remove -> biz.removeGeneralNodeDatumMetadata(nodeId, sourceId);
			}
		}

	}

	private DatumMetadataBiz biz;

	@BeforeEach
	public void setup() {
		biz = securedProxy(
				(DatumMetadataBiz) new DaoDatumMetadataBiz(datumDao,
						new JdbcLocationRequestDao(jdbcTemplate), JsonUtils.JSON_OBJECT_MAPPER),
				new DatumMetadataSecurityAspect(ownershipDao)).proxy();
	}

	private static BasicDatumCriteria nodes(Long... nodeIds) {
		final BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeIds(nodeIds);
		return filter;
	}

	private static Set<UUID> ids(Collection<ObjectDatumStreamMetadataId> results) {
		return results.stream().map(ObjectDatumStreamMetadataId::getStreamId).collect(toSet());
	}

	private void givenMetadata(Long nodeId) {
		jdbcTemplate.update("UPDATE solardatm.da_datm_meta SET jdata = ?::jsonb WHERE node_id = ?",
				META_JSON, nodeId);
	}

	private List<@Nullable String> savedMetadata(Long nodeId, String sourceId) {
		return jdbcTemplate.queryForList("""
				SELECT jdata::text FROM solardatm.da_datm_meta
				WHERE node_id = ? AND source_id = ?""", String.class, nodeId, sourceId);
	}

	private void thenSavedMetadata(String description, Long nodeId, String sourceId,
			@Nullable String expectedJson) {
		final var saved = then(savedMetadata(nodeId, sourceId)).as(description).singleElement();
		if ( expectedJson == null ) {
			saved.isNull();
		} else {
			saved.asInstanceOf(JSON).isEqualTo(expectedJson);
		}
	}

	@Test
	public void user_streamIds_ownNode() {
		// GIVEN
		a.userActor().become();

		// WHEN
		var results = biz.findDatumStreamMetadataIds(nodes(a.privateNodeId()));

		// THEN
		// @formatter:off
		then(ids(results))
			.as("All streams of the node returned")
			.containsExactlyInAnyOrderElementsOf(streamIds(a, a.privateNodeId()))
			;
		// @formatter:on
	}

	@Test
	public void user_streamIds_userCriteria() {
		// GIVEN
		a.userActor().become();
		final BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setUserId(a.userId());

		// WHEN
		var results = biz.findDatumStreamMetadataIds(filter);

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
	public void restrictedToken_streamIds_policySourcesOnly() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		var results = biz.findDatumStreamMetadataIds(nodes(a.otherPrivateNodeId()));

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Only the policy source stream returned")
			.containsExactlyElementsOf(streamIds(a, a.otherPrivateNodeId(), a.sourceIds().getFirst()))
			;
		// @formatter:on
	}

	@Test
	public void restrictedToken_nodeDatumMetadata_policySourcesOnly() {
		// GIVEN
		jdbcTemplate.update("""
				UPDATE solardatm.da_datm_meta SET jdata = '{"m":{"a":1}}'::jsonb
				WHERE node_id = ?""", a.otherPrivateNodeId());
		a.restrictedTokenActor().become();
		final DatumFilterCommand filter = new DatumFilterCommand();
		filter.setNodeId(a.otherPrivateNodeId());

		// WHEN
		var results = biz.findGeneralNodeDatumMetadata(filter, null, null, null);

		// THEN
		// @formatter:off
		then(StreamSupport.stream(results.spliterator(), false).map(m -> m.getId()).toList())
			.as("Only the policy source metadata returned")
			.containsExactly(new NodeSourcePK(a.otherPrivateNodeId(), a.sourceIds().getFirst()))
			;
		// @formatter:on
	}

	@Test
	public void restrictedToken_streamIds_publicNode() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Public node outside the policy denied")
			.isThrownBy(() -> biz.findDatumStreamMetadataIds(nodes(a.publicNodeId())))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource
	public void restrictedToken_writeNodeDatumMetadata(MetadataWrite write) {
		// GIVEN
		final Long nodeId = a.otherPrivateNodeId();
		final String sourceId = a.sourceIds().getFirst();
		givenMetadata(nodeId);
		a.restrictedTokenActor().become();

		// WHEN
		write.perform(biz, nodeId, sourceId);

		// THEN
		thenSavedMetadata("Metadata of the policy source changed", nodeId, sourceId, write.expectedJson);
	}

	@ParameterizedTest
	@EnumSource
	public void restrictedToken_writeNodeDatumMetadata_otherSource(MetadataWrite write) {
		// GIVEN
		final Long nodeId = a.otherPrivateNodeId();
		final String sourceId = a.sourceIds().get(1);
		givenMetadata(nodeId);
		a.restrictedTokenActor().become();

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Source outside the policy denied, on a node the policy allows")
			.isThrownBy(() -> write.perform(biz, nodeId, sourceId))
			.returns(AuthorizationException.Reason.ACCESS_DENIED, AuthorizationException::getReason)
			;
		// @formatter:on

		// THEN
		thenSavedMetadata("Metadata of the other source is not changed", nodeId, sourceId, META_JSON);
	}

	@ParameterizedTest
	@EnumSource
	public void sourcePatternPolicy_writeNodeDatumMetadata(MetadataWrite write) {
		// GIVEN
		final Long nodeId = a.privateNodeId();
		givenMetadata(nodeId);
		tokenActor(a, SecurityTokenType.User,
				BasicSecurityPolicy.builder().withSourceIds(Set.of("/A/pwr/*")).build()).become();

		// WHEN
		write.perform(biz, nodeId, "/A/pwr/2");

		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Source not matching the policy pattern denied")
			.isThrownBy(() -> write.perform(biz, nodeId, "/A/met/1"))
			;
		// @formatter:on

		// THEN
		thenSavedMetadata("Metadata of source matching the policy pattern changed", nodeId, "/A/pwr/2",
				write.expectedJson);
		thenSavedMetadata("Metadata of source not matching the policy pattern is not changed", nodeId,
				"/A/met/1", META_JSON);
	}

	@ParameterizedTest
	@EnumSource
	public void sourcePatternPolicy_writeNodeDatumMetadata_sourceIsPattern(MetadataWrite write) {
		// GIVEN
		final Long nodeId = a.privateNodeId();
		givenMetadata(nodeId);
		tokenActor(a, SecurityTokenType.User,
				BasicSecurityPolicy.builder().withSourceIds(Set.of("/A/pwr/?")).build()).become();

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Source that is a pattern, so could match more than the policy allows, denied")
			.isThrownBy(() -> write.perform(biz, nodeId, "/A/pwr/*"))
			;

		// THEN
		then(savedMetadata(nodeId, "/A/pwr/*"))
			.as("No stream is created")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource
	public void restrictedToken_writeNodeDatumMetadata_noSource(MetadataWrite write) {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Missing source denied")
			.isThrownBy(() -> write.perform(biz, a.otherPrivateNodeId(), null))
			;
		// @formatter:on
	}

}
