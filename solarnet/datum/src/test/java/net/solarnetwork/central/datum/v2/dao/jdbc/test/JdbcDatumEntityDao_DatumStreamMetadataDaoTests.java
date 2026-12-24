/* ==================================================================
 * JdbcDatumEntityDao_DatumStreamMetadataDaoTests.java - 19/11/2020 4:41:41 pm
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.v2.dao.jdbc.test;

import static java.lang.String.format;
import static java.time.Instant.now;
import static java.util.Arrays.asList;
import static java.util.Collections.singleton;
import static java.util.UUID.randomUUID;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;
import static java.util.stream.StreamSupport.stream;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertDatumStream;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.insertObjectDatumStreamMetadata;
import static net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils.loadJsonDatumResource;
import static net.solarnetwork.central.datum.v2.dao.jdbc.test.DatumTestUtils.assertDatumStreamMetadata;
import static net.solarnetwork.central.datum.v2.dao.jdbc.test.DatumTestUtils.assertLocation;
import static net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata.emptyMeta;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomSourceId;
import static net.solarnetwork.codec.jackson.JsonUtils.getStringMap;
import static net.solarnetwork.domain.SimpleSortDescriptor.sorts;
import static net.solarnetwork.domain.datum.DatumProperties.propertiesOf;
import static net.solarnetwork.util.NumberUtils.decimalArray;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.util.StringUtils.commaDelimitedListToStringArray;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import javax.cache.Cache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.datum.dao.jdbc.test.BaseDatumJdbcTestSupport;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataMatch;
import net.solarnetwork.central.datum.domain.LocationSourcePK;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.jdbc.JdbcDatumEntityDao;
import net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata;
import net.solarnetwork.central.datum.v2.support.DatumUtils;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.BasicLocation;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.SimpleLocation;
import net.solarnetwork.domain.SimpleSortDescriptor;
import net.solarnetwork.domain.datum.DatumSamplesType;
import net.solarnetwork.domain.datum.DatumStreamMetadata;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.util.StringUtils;

/**
 * Test cases for the {@link JdbcDatumEntityDao} class' implementation of
 * {@link DatumStreamMetadataDao}.
 *
 * @author matt
 * @version 2.4
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class JdbcDatumEntityDao_DatumStreamMetadataDaoTests extends BaseDatumJdbcTestSupport {

	private JdbcDatumEntityDao dao;

	@Mock
	private Cache<UUID, ObjectDatumStreamMetadata> cache;

	@Mock
	private Cache<net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId, ObjectDatumStreamMetadata> objectCache;

	@Captor
	private ArgumentCaptor<ObjectDatumStreamMetadata> metaCaptor;

	@BeforeEach
	public void setup() {
		dao = new JdbcDatumEntityDao(jdbcTemplate);
	}

	@Test
	public void findObjectMetadata_nodes() {
		// GIVEN
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(3);
		final Set<UUID> streamIds = new LinkedHashSet<>(3);
		for ( int i = 1; i <= 3; i++ ) {
			UUID streamId = UUID.randomUUID();
			streamIds.add(streamId);
			data.add(new BasicObjectDatumStreamMetadata(streamId, "UTC", ObjectDatumKind.Node, (long) i,
					format("s%d", i), new String[] { "a", "b", "c" }, new String[] { "d", "e" },
					new String[] { "f" }));

		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeIds(new Long[] { 1L, 2L, 3L });
		filter.setSourceIds(new String[] { "s1", "s2", "s3" });
		filter.setObjectKind(ObjectDatumKind.Node);
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		assertThat("Results returned", results, notNullValue());
		Map<UUID, ObjectDatumStreamMetadata> metas = StreamSupport.stream(results.spliterator(), false)
				.collect(toMap(DatumStreamMetadata::getStreamId, Function.identity()));
		assertThat("Stream IDs same", metas.keySet(), equalTo(new LinkedHashSet<>(streamIds)));

		for ( ObjectDatumStreamMetadata expected : data ) {
			ObjectDatumStreamMetadata meta = metas.get(expected.getStreamId());
			assertDatumStreamMetadata("location meta", meta, expected);
		}
	}

	@Test
	public void findObjectMetadataIds_nodes() {
		// GIVEN
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(3);
		final Set<UUID> streamIds = new LinkedHashSet<>(3);
		for ( int i = 1; i <= 3; i++ ) {
			UUID streamId = UUID.randomUUID();
			streamIds.add(streamId);
			data.add(new BasicObjectDatumStreamMetadata(streamId, "UTC", ObjectDatumKind.Node, (long) i,
					format("s%d", i), new String[] { "a", "b", "c" }, new String[] { "d", "e" },
					new String[] { "f" }));

		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);
		final Set<ObjectDatumStreamMetadataId> ids = data.stream().map(d -> {
			return new ObjectDatumStreamMetadataId(d.getStreamId(), d.getKind(), d.getObjectId(),
					d.getSourceId());
		}).collect(Collectors.toSet());

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeIds(new Long[] { 1L, 2L, 3L });
		filter.setSourceIds(new String[] { "s1", "s2", "s3" });
		filter.setObjectKind(ObjectDatumKind.Node);
		Iterable<ObjectDatumStreamMetadataId> results = dao.findDatumStreamMetadataIds(filter);

		assertThat("Results returned", results, notNullValue());
		Set<ObjectDatumStreamMetadataId> resultIds = StreamSupport.stream(results.spliterator(), false)
				.collect(Collectors.toCollection(LinkedHashSet::new));
		assertThat("Stream IDs same", resultIds, equalTo(ids));
	}

	@Test
	public void findObjectMetadata_nodes_withJson() {
		// GIVEN
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(3);
		final Set<UUID> streamIds = new LinkedHashSet<>(3);
		final String json = "{\"foo\":\"bar\"}";
		for ( int i = 1; i <= 3; i++ ) {
			UUID streamId = UUID.randomUUID();
			streamIds.add(streamId);
			data.add(new BasicObjectDatumStreamMetadata(streamId, "UTC", ObjectDatumKind.Node, (long) i,
					format("s%d", i), new String[] { "a", "b", "c" }, new String[] { "d", "e" },
					new String[] { "f" }, json));

		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeIds(new Long[] { 1L, 2L, 3L });
		filter.setSourceIds(new String[] { "s1", "s2", "s3" });
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		assertThat("Results returned", results, notNullValue());
		Map<UUID, ObjectDatumStreamMetadata> metas = StreamSupport.stream(results.spliterator(), false)
				.collect(toMap(DatumStreamMetadata::getStreamId, Function.identity()));
		assertThat("Stream IDs same", metas.keySet(), equalTo(new LinkedHashSet<>(streamIds)));

		for ( ObjectDatumStreamMetadata expected : data ) {
			ObjectDatumStreamMetadata meta = metas.get(expected.getStreamId());
			assertDatumStreamMetadata("location meta", meta, expected);
		}
	}

	@Test
	public void findObjectMetadata_nodes_noSort() {
		// GIVEN
		ObjectDatumStreamMetadata meta1 = new BasicObjectDatumStreamMetadata(randomUUID(), "UTC",
				ObjectDatumKind.Node, 1L, "a", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		ObjectDatumStreamMetadata meta2 = new BasicObjectDatumStreamMetadata(randomUUID(), "UTC",
				ObjectDatumKind.Node, 1L, "b", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		ObjectDatumStreamMetadata meta3 = new BasicObjectDatumStreamMetadata(randomUUID(), "UTC",
				ObjectDatumKind.Node, 2L, "b", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		insertObjectDatumStreamMetadata(log, jdbcTemplate, asList(meta1, meta2, meta3));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeId(1L);
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		Set<UUID> metas = StreamSupport.stream(results.spliterator(), false)
				.map(DatumStreamMetadata::getStreamId).collect(toSet());
		assertThat("Results returned in unknown order", metas,
				containsInAnyOrder(meta1.getStreamId(), meta2.getStreamId()));
	}

	@Test
	public void findObjectMetadata_nodes_sortNodeSource() {
		// GIVEN
		ObjectDatumStreamMetadata meta1 = new BasicObjectDatumStreamMetadata(randomUUID(), "UTC",
				ObjectDatumKind.Node, 1L, "z", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		ObjectDatumStreamMetadata meta2 = new BasicObjectDatumStreamMetadata(randomUUID(), "UTC",
				ObjectDatumKind.Node, 1L, "a", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		ObjectDatumStreamMetadata meta3 = new BasicObjectDatumStreamMetadata(randomUUID(), "UTC",
				ObjectDatumKind.Node, 2L, "d", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		ObjectDatumStreamMetadata meta4 = new BasicObjectDatumStreamMetadata(randomUUID(), "UTC",
				ObjectDatumKind.Node, 2L, "z", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		insertObjectDatumStreamMetadata(log, jdbcTemplate, asList(meta1, meta2, meta3, meta4));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeIds(new Long[] { 1L, 2L });
		filter.setSorts(sorts("node", "source"));
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		List<UUID> metas = StreamSupport.stream(results.spliterator(), false)
				.map(DatumStreamMetadata::getStreamId).collect(toList());
		assertThat("Results returned in node/source order", metas, contains(meta2.getStreamId(),
				meta1.getStreamId(), meta3.getStreamId(), meta4.getStreamId()));
	}

	@Test
	public void findObjectMetadata_nodes_sortSource() {
		// GIVEN
		// @formatter:off
		List<ObjectDatumStreamMetadata> metas = asList(
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 1L, "z9/a/100"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 1L, "z10/a/100"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "z9/a/99"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "a/100"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "a/99"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "10"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "9")
				);
		// @formatter:on
		insertObjectDatumStreamMetadata(log, jdbcTemplate, metas);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeIds(new Long[] { 1L, 2L });
		filter.setSorts(sorts("source"));
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN

		metas.sort((l, r) -> StringUtils.naturalSortCompare(l.getSourceId(), r.getSourceId(), false));

		// @formatter:off
		and.then(results)
			.as("Results returned naturally sorted by source ID")
			.containsExactlyElementsOf(metas)
			;
		// @formatter:on
	}

	@Test
	@EnabledIfEnvironmentVariable(named = "PG_COLLATION_FIX", matches = "(1|true)",
			disabledReason = "Postgres ICU collation order not same as Java")
	public void findObjectMetadata_nodes_sortSource_caseComparison() {
		// GIVEN
		// @formatter:off
		List<ObjectDatumStreamMetadata> metas = asList(
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "a/100"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "a/99"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "A/100"),
				emptyMeta(randomUUID(), "UTC", ObjectDatumKind.Node, 2L, "A/99")
				);
		// @formatter:on
		insertObjectDatumStreamMetadata(log, jdbcTemplate, metas);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeIds(new Long[] { 1L, 2L });
		filter.setSorts(sorts("source"));
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN

		metas.sort((l, r) -> StringUtils.naturalSortCompare(l.getSourceId(), r.getSourceId(), false));

		// @formatter:off
		and.then(results)
			.as("Results returned naturally sorted by source ID")
			.containsExactlyElementsOf(metas)
			;
		// @formatter:on
	}

	@Test
	public void findObjectMetadata_nodes_absoluteDates() {
		// GIVEN
		UUID streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				ObjectDatumKind.Node, 1L, "a", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		DatumEntity datum = new DatumEntity(streamId, now(), now(),
				propertiesOf(decimalArray("1.1", "1.2"), decimalArray("2.1"), null, null));
		DatumDbUtils.insertDatum(log, jdbcTemplate, singleton(datum));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeId(1L);
		filter.setStartDate(datum.getCreated());
		filter.setEndDate(datum.getCreated().plusSeconds(1));
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		List<ObjectDatumStreamMetadata> metas = StreamSupport.stream(results.spliterator(), false)
				.collect(toList());
		assertThat("Results returned", metas, hasSize(1));
		assertThat("Result stream", metas.get(0).getStreamId(), equalTo(streamId));
	}

	@Test
	public void findObjectMetadata_nodes_absoluteDates_dateOutOfBounds() throws IOException {
		// GIVEN
		List<GeneralNodeDatum> datums = loadJsonDatumResource("test-datum-01.txt", getClass());
		insertDatumStream(log, jdbcTemplate, datums, TEST_TZ);
		Instant start = datums.get(0).getCreated();

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setNodeId(1L);
		filter.setStartDate(start.minusSeconds(1));
		filter.setEndDate(start);
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN
		List<ObjectDatumStreamMetadata> metas = stream(results.spliterator(), false).collect(toList());
		assertThat("Result returned", metas, hasSize(0));
	}

	@Test
	public void findObjectMetadata_nodes_token_withPolicy() {
		// GIVEN
		UUID streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				ObjectDatumKind.Node, TEST_NODE_ID, "/test/source/102", new String[] { "a", "b" },
				new String[] { "c" }, null, null);
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		setupTestUser(TEST_USER_ID, TEST_USERNAME);
		setupTestLocation(TEST_LOC_ID, "UTC");
		setupTestNode(TEST_NODE_ID, TEST_LOC_ID);
		setupTestUserNode(TEST_USER_ID, TEST_NODE_ID, "test");

		String tokenId = "01234567890123456789";
		SecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new HashSet<>(asList(TEST_NODE_ID)))
				.withSourceIds(new HashSet<>(asList("/test/source/102", "/test/source/104"))).build();
		insertSecurityToken(jdbcTemplate, tokenId, "pass", TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.ReadNodeData.name(),
				JsonUtils.getJSONString(policy, null));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setTokenId(tokenId);
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN
		List<ObjectDatumStreamMetadata> metas = stream(results.spliterator(), false).collect(toList());
		assertThat("Results", metas, hasSize(1));
		assertThat("Result stream", metas.get(0).getStreamId(), equalTo(streamId));
	}

	@Test
	public void findObjectMetadata_nodes_token_withPolicy_noMatchPolicySource() {
		// GIVEN
		UUID streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				ObjectDatumKind.Node, TEST_NODE_ID, "/test/source/102", new String[] { "a", "b" },
				new String[] { "c" }, null, null);
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		setupTestUser(TEST_USER_ID, TEST_USERNAME);
		setupTestLocation(TEST_LOC_ID, "UTC");
		setupTestNode(TEST_NODE_ID, TEST_LOC_ID);
		setupTestUserNode(TEST_USER_ID, TEST_NODE_ID, "test");

		String tokenId = "01234567890123456789";
		SecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new HashSet<>(asList(TEST_NODE_ID)))
				.withSourceIds(new HashSet<>(asList("/test/source/NO"))).build();
		insertSecurityToken(jdbcTemplate, tokenId, "pass", TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.ReadNodeData.name(),
				JsonUtils.getJSONString(policy, null));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setTokenId(tokenId);
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN
		List<ObjectDatumStreamMetadata> metas = stream(results.spliterator(), false).collect(toList());
		assertThat("Results", metas, hasSize(0));
	}

	@Test
	public void findObjectMetadata_nodes_token_withPolicy_noMatchPolicyNode() {
		// GIVEN
		UUID streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				ObjectDatumKind.Node, TEST_NODE_ID, "/test/source/102", new String[] { "a", "b" },
				new String[] { "c" }, null, null);
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		setupTestUser(TEST_USER_ID, TEST_USERNAME);
		setupTestLocation(TEST_LOC_ID, "UTC");
		setupTestNode(TEST_NODE_ID, TEST_LOC_ID);
		setupTestUserNode(TEST_USER_ID, TEST_NODE_ID, "test");

		String tokenId = "01234567890123456789";
		SecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new HashSet<>(asList(TEST_NODE_ID - 1L)))
				.withSourceIds(new HashSet<>(asList("/test/source/102", "/test/source/104"))).build();
		insertSecurityToken(jdbcTemplate, tokenId, "pass", TEST_USER_ID,
				SecurityTokenStatus.Active.name(), SecurityTokenType.ReadNodeData.name(),
				JsonUtils.getJSONString(policy, null));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setTokenId(tokenId);
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN
		List<ObjectDatumStreamMetadata> metas = stream(results.spliterator(), false).collect(toList());
		assertThat("Results", metas, hasSize(0));
	}

	@Test
	public void findObjectMetadata_locations() {
		// GIVEN
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(3);
		final Set<UUID> streamIds = new LinkedHashSet<>(3);
		for ( int i = 1; i <= 3; i++ ) {
			UUID streamId = UUID.randomUUID();
			streamIds.add(streamId);
			data.add(new BasicObjectDatumStreamMetadata(streamId, "UTC", ObjectDatumKind.Location,
					(long) i, format("s%d", i), new String[] { "a", "b", "c" },
					new String[] { "d", "e" }, new String[] { "f" }));

		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setLocationIds(new Long[] { 1L, 2L, 3L });
		filter.setSourceIds(new String[] { "s1", "s2", "s3" });
		filter.setObjectKind(ObjectDatumKind.Location);
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		assertThat("Results returned", results, notNullValue());
		Map<UUID, ObjectDatumStreamMetadata> metas = StreamSupport.stream(results.spliterator(), false)
				.collect(toMap(DatumStreamMetadata::getStreamId, Function.identity()));
		assertThat("Stream IDs same", metas.keySet(), equalTo(streamIds));

		for ( ObjectDatumStreamMetadata expected : data ) {
			ObjectDatumStreamMetadata meta = metas.get(expected.getStreamId());
			assertDatumStreamMetadata("location meta", meta, expected);
		}
	}

	@Test
	public void findObjectMetadata_locations_withJson() {
		// GIVEN
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(3);
		final Set<UUID> streamIds = new LinkedHashSet<>(3);
		final String json = "{\"foo\":\"bar\"}";
		for ( int i = 1; i <= 3; i++ ) {
			UUID streamId = UUID.randomUUID();
			streamIds.add(streamId);
			data.add(new BasicObjectDatumStreamMetadata(streamId, "UTC", ObjectDatumKind.Location,
					(long) i, format("s%d", i), new String[] { "a", "b", "c" },
					new String[] { "d", "e" }, new String[] { "f" }, json));

		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setLocationIds(new Long[] { 1L, 2L, 3L });
		filter.setSourceIds(new String[] { "s1", "s2", "s3" });
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		assertThat("Results returned", results, notNullValue());
		Map<UUID, ObjectDatumStreamMetadata> metas = StreamSupport.stream(results.spliterator(), false)
				.collect(toMap(DatumStreamMetadata::getStreamId, Function.identity()));
		assertThat("Stream IDs same", metas.keySet(), equalTo(streamIds));

		for ( ObjectDatumStreamMetadata expected : data ) {
			ObjectDatumStreamMetadata meta = metas.get(expected.getStreamId());
			assertDatumStreamMetadata("location meta", meta, expected);
		}
	}

	@Test
	public void findObjectMetadata_locations_absoluteDates() {
		// GIVEN
		UUID streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				ObjectDatumKind.Location, 1L, "a", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		DatumEntity datum = new DatumEntity(streamId, now(), now(),
				propertiesOf(decimalArray("1.1", "1.2"), decimalArray("2.1"), null, null));
		DatumDbUtils.insertDatum(log, jdbcTemplate, singleton(datum));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setLocationId(1L);
		filter.setStartDate(datum.getCreated());
		filter.setEndDate(datum.getCreated().plusSeconds(1));
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		List<ObjectDatumStreamMetadata> metas = StreamSupport.stream(results.spliterator(), false)
				.collect(toList());
		assertThat("Results returned", metas, hasSize(1));
		assertThat("Result stream", metas.get(0).getStreamId(), equalTo(streamId));
	}

	@Test
	public void findObjectMetadata_locations_absoluteDates_dateOutOfBounds() {
		// GIVEN
		UUID streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				ObjectDatumKind.Location, 1L, "a", new String[] { "a", "b" }, new String[] { "c" }, null,
				null);
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		DatumEntity datum = new DatumEntity(streamId, now(), now(),
				propertiesOf(decimalArray("1.1", "1.2"), decimalArray("2.1"), null, null));
		DatumDbUtils.insertDatum(log, jdbcTemplate, singleton(datum));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setLocationId(1L);
		filter.setStartDate(datum.getCreated().minusSeconds(1));
		filter.setEndDate(datum.getCreated());
		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		List<ObjectDatumStreamMetadata> metas = StreamSupport.stream(results.spliterator(), false)
				.collect(toList());
		assertThat("Results returned", metas, hasSize(0));
	}

	@Test
	public void findObjectMetadata_locations_geo() {
		// GIVEN
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(3);
		final List<UUID> streamIds = new ArrayList<>(3);
		final List<String> zones = Arrays.asList("Pacific/Auckland", "UTC", "America/Los_Angeles");
		for ( int i = 1; i <= 3; i++ ) {
			setupTestLocation((long) i, zones.get(i - 1));
			UUID streamId = UUID.randomUUID();
			streamIds.add(streamId);
			data.add(new BasicObjectDatumStreamMetadata(streamId, zones.get(i - 1),
					ObjectDatumKind.Location, (long) i, format("s%d", i), new String[] { "a", "b", "c" },
					new String[] { "d", "e" }, new String[] { "f" }));

		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(ObjectDatumKind.Location);
		filter.setSorts(sorts("loc"));
		SimpleLocation locFilter = new SimpleLocation();
		locFilter.setRegion(TEST_LOC_REGION);
		locFilter.setTimeZoneId("UTC");
		filter.setLocation(locFilter);

		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN
		assertThat("Results returned", results, notNullValue());
		List<ObjectDatumStreamMetadata> metas = stream(results.spliterator(), false).collect(toList());
		assertThat("One match for region +  time zone criteria", metas, hasSize(1));
		assertThat("Expected stream match", metas.get(0).getStreamId(), equalTo(streamIds.get(1)));
		assertLocation("Region + time zone location", metas.get(0).getLocation(),
				new BasicLocation(null, TEST_LOC_COUNTRY, TEST_LOC_REGION, null, null,
						TEST_LOC_POSTAL_CODE, null, null, null, null, "UTC"));
	}

	@Test
	public void findObjectMetadata_locations_geo_tags_and() {
		// GIVEN
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(3);
		final List<UUID> streamIds = new ArrayList<>(3);
		final List<String> zones = Arrays.asList("Pacific/Auckland", "UTC", "America/Los_Angeles");
		for ( int i = 1; i <= 3; i++ ) {
			setupTestLocation((long) i, zones.get(i - 1));
			UUID streamId = UUID.randomUUID();
			streamIds.add(streamId);

			// add tags like t1, p
			GeneralDatumMetadata meta = new GeneralDatumMetadata();
			meta.setTags(new LinkedHashSet<>(
					asList(format("t%d", i), zones.get(i - 1).substring(0, 1).toLowerCase())));

			data.add(new BasicObjectDatumStreamMetadata(streamId, zones.get(i - 1),
					ObjectDatumKind.Location, (long) i, format("s%d", i), new String[] { "a", "b", "c" },
					new String[] { "d", "e" }, new String[] { "f" },
					JsonUtils.getJSONString(meta, null)));

		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(ObjectDatumKind.Location);
		filter.setSorts(sorts("loc"));
		SimpleLocation locFilter = new SimpleLocation();
		locFilter.setRegion(TEST_LOC_REGION);
		filter.setLocation(locFilter);
		filter.setSearchFilter("(&(/t=t3)(/t=a))");

		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN
		assertThat("Results returned", results, notNullValue());
		List<ObjectDatumStreamMetadata> metas = stream(results.spliterator(), false).collect(toList());
		assertThat("One match for region +  tag criteria", metas, hasSize(1));
		assertThat("Expected stream match", metas.get(0).getStreamId(), equalTo(streamIds.get(2)));
		assertLocation("Region + tag location", metas.get(0).getLocation(),
				new BasicLocation(null, TEST_LOC_COUNTRY, TEST_LOC_REGION, null, null,
						TEST_LOC_POSTAL_CODE, null, null, null, null, "America/Los_Angeles"));
	}

	@Test
	public void findObjectMetadata_locations_geo_tags_or() {
		// GIVEN
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(3);
		final List<UUID> streamIds = new ArrayList<>(3);
		final List<String> zones = Arrays.asList("Pacific/Auckland", "UTC", "America/Los_Angeles");
		for ( int i = 1; i <= 3; i++ ) {
			setupTestLocation((long) i, zones.get(i - 1));
			UUID streamId = UUID.randomUUID();
			streamIds.add(streamId);

			// add tags like t1, p
			GeneralDatumMetadata meta = new GeneralDatumMetadata();
			meta.setTags(new LinkedHashSet<>(
					asList(format("t%d", i), zones.get(i - 1).substring(0, 1).toLowerCase())));

			data.add(new BasicObjectDatumStreamMetadata(streamId, zones.get(i - 1),
					ObjectDatumKind.Location, (long) i, format("s%d", i), new String[] { "a", "b", "c" },
					new String[] { "d", "e" }, new String[] { "f" },
					JsonUtils.getJSONString(meta, null)));

		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(ObjectDatumKind.Location);
		filter.setSorts(sorts("loc"));
		SimpleLocation locFilter = new SimpleLocation();
		locFilter.setRegion(TEST_LOC_REGION);
		filter.setLocation(locFilter);
		filter.setSearchFilter("(|(/t=t3)(/t=p))");

		Iterable<ObjectDatumStreamMetadata> results = dao.findDatumStreamMetadata(filter);

		// THEN
		assertThat("Results returned", results, notNullValue());
		List<ObjectDatumStreamMetadata> metas = stream(results.spliterator(), false).collect(toList());
		assertThat("Two match for region +  tags criteria", metas, hasSize(2));

		assertThat("Expected stream match", metas.get(0).getStreamId(), equalTo(streamIds.get(0)));
		assertLocation("Region + tags location 1", metas.get(0).getLocation(),
				new BasicLocation(null, TEST_LOC_COUNTRY, TEST_LOC_REGION, null, null,
						TEST_LOC_POSTAL_CODE, null, null, null, null, "Pacific/Auckland"));

		assertThat("Expected stream match", metas.get(1).getStreamId(), equalTo(streamIds.get(2)));
		assertLocation("Region + tags location 1", metas.get(1).getLocation(),
				new BasicLocation(null, TEST_LOC_COUNTRY, TEST_LOC_REGION, null, null,
						TEST_LOC_POSTAL_CODE, null, null, null, null, "America/Los_Angeles"));
	}

	@Test
	public void metadataForStream_notFound() {
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(UUID.randomUUID());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		assertThat("Metadata not found", result, nullValue());
	}

	@Test
	public void metadataForStream_node() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(meta.getStreamId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		assertDatumStreamMetadata("returned meta", result, meta);
	}

	@Test
	public void metadataForObjectStream_node_notFound() {
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, randomLong(), randomSourceId(), new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(meta.getKind());
		filter.setNodeId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// @formatter:off
		and.then(result)
			.as("Metadata not found")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void metadataForObjectStream_node() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(meta.getKind());
		filter.setNodeId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		assertDatumStreamMetadata("returned meta", result, meta);
	}

	@Test
	public void metadataForObjectStream_location_notFound() {
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Location, randomLong(), randomSourceId(), new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(meta.getKind());
		filter.setLocationId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// @formatter:off
		and.then(result)
			.as("Metadata not found")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void metadataForObjectStream_location() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Location, TEST_LOC_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(meta.getKind());
		filter.setLocationId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		assertDatumStreamMetadata("returned meta", result, meta);
	}

	@Test
	public void metadataForStream_node_withJson() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" }, "{\"foo\":\"bar\"}");
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(meta.getStreamId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		assertDatumStreamMetadata("returned meta", result, meta);
	}

	@Test
	public void metadataForStream_cacheMiss() {
		// GIVEN
		dao.setStreamMetadataCache(cache);
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(meta.getStreamId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		then(cache).should().put(eq(meta.getStreamId()), metaCaptor.capture());

		assertDatumStreamMetadata("returned meta", result, meta);
		assertDatumStreamMetadata("cached meta", metaCaptor.getValue(), meta);
	}

	@Test
	public void metadataForStream_cacheHit() {
		// GIVEN
		dao.setStreamMetadataCache(cache);
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });

		given(cache.get(meta.getStreamId())).willReturn(meta);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(meta.getStreamId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		assertThat("Cached metadata returned", result, sameInstance(meta));
	}

	@Test
	public void metadataForObjectStream_node_cacheMiss() {
		// GIVEN
		dao.setStreamObjectMetadataCache(objectCache);
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(meta.getKind());
		filter.setNodeId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		final var key = new net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId(meta.getKind(),
				meta.getObjectId(), meta.getSourceId());
		then(objectCache).should().put(eq(key), metaCaptor.capture());

		assertDatumStreamMetadata("returned meta", result, meta);
		assertDatumStreamMetadata("cached meta", metaCaptor.getValue(), meta);
	}

	@Test
	public void metadataForObjectStream_node_cacheHit() {
		// GIVEN
		dao.setStreamObjectMetadataCache(objectCache);
		final ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, randomLong(), randomSourceId(), new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		final var key = new net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId(meta.getKind(),
				meta.getObjectId(), meta.getSourceId());

		given(objectCache.get(key)).willReturn(meta);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(meta.getKind());
		filter.setNodeId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Cached metadata returned")
			.isSameAs(meta)
			;
		// @formatter:on
	}

	@Test
	public void metadataForObjectStream_location_cacheMiss() {
		// GIVEN
		dao.setStreamObjectMetadataCache(objectCache);
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Location, TEST_LOC_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(meta.getKind());
		filter.setLocationId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		final var key = new net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId(meta.getKind(),
				meta.getObjectId(), meta.getSourceId());
		then(objectCache).should().put(eq(key), metaCaptor.capture());

		assertDatumStreamMetadata("returned meta", result, meta);
		assertDatumStreamMetadata("cached meta", metaCaptor.getValue(), meta);
	}

	@Test
	public void metadataForObjectStream_location_cacheHit() {
		// GIVEN
		dao.setStreamObjectMetadataCache(objectCache);
		final ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(randomUUID(), TEST_TZ,
				ObjectDatumKind.Location, randomLong(), randomSourceId(), new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		final var key = new net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId(meta.getKind(),
				meta.getObjectId(), meta.getSourceId());

		given(objectCache.get(key)).willReturn(meta);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setObjectKind(meta.getKind());
		filter.setLocationId(meta.getObjectId());
		filter.setSourceId(meta.getSourceId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Cached metadata returned")
			.isSameAs(meta)
			;
		// @formatter:on
	}

	@Test
	public void metadataForStream_location() {
		// GIVEN
		setupTestLocation(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Location, TEST_LOC_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(meta.getStreamId());
		ObjectDatumStreamMetadata result = dao.findStreamMetadata(filter);

		// THEN
		assertDatumStreamMetadata("returned meta", result, meta);
	}

	@Test
	public void replaceJson_node_notFound() {
		// GIVEN

		// WHEN
		final String json = "{\"foo\":\"bar\"}";
		dao.replaceJsonMeta(new NodeSourcePK(TEST_NODE_ID, TEST_SOURCE_ID), json);
	}

	private ObjectDatumStreamMetadata metaForStream(UUID streamId) {
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(streamId);
		return dao.findStreamMetadata(filter);
	}

	@Test
	public void replaceJson_node_create() {
		// GIVEN
		setupTestNode(); // for TZ
		UUID streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(streamId, TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		final String json = "{\"foo\":\"bar\"}";
		dao.replaceJsonMeta(new NodeSourcePK(TEST_NODE_ID, TEST_SOURCE_ID), json);

		// THEN
		ObjectDatumStreamMetadata result = metaForStream(streamId);
		assertThat("JSON persisted", getStringMap(result.getMetaJson()), equalTo(getStringMap(json)));
	}

	@Test
	public void replaceJson_node_create_new() {
		// GIVEN

		// WHEN
		final String json = "{\"foo\":\"bar\"}";
		dao.replaceJsonMeta(new NodeSourcePK(TEST_NODE_ID, TEST_SOURCE_ID), json);

		// THEN
		List<ObjectDatumStreamMetadata> metas = DatumDbUtils.listNodeMetadata(jdbcTemplate);
		assertThat("Stream created", metas, hasSize(1));
		assertThat("Stream object ID matches", metas.get(0).getObjectId(), equalTo(TEST_NODE_ID));
		assertThat("Stream source ID matches", metas.get(0).getSourceId(), equalTo(TEST_SOURCE_ID));
		assertThat("JSON persisted", getStringMap(metas.get(0).getMetaJson()),
				equalTo(getStringMap(json)));
	}

	@Test
	public void replaceJson_location_create() {
		// GIVEN
		setupTestLocation(); // for TZ
		UUID streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(streamId, TEST_TZ,
				ObjectDatumKind.Location, TEST_LOC_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		final String json = "{\"foo\":\"bar\"}";
		dao.replaceJsonMeta(new LocationSourcePK(TEST_LOC_ID, TEST_SOURCE_ID), json);

		// THEN
		ObjectDatumStreamMetadata result = metaForStream(streamId);
		assertThat("JSON persisted", getStringMap(result.getMetaJson()), equalTo(getStringMap(json)));
	}

	@Test
	public void replaceJson_location_create_new() {
		// GIVEN

		// WHEN
		final String json = "{\"foo\":\"bar\"}";
		dao.replaceJsonMeta(new LocationSourcePK(TEST_LOC_ID, TEST_SOURCE_ID), json);

		// THEN
		List<ObjectDatumStreamMetadata> metas = DatumDbUtils.listLocationMetadata(jdbcTemplate);
		assertThat("Stream created", metas, hasSize(1));
		assertThat("Stream object ID matches", metas.get(0).getObjectId(), equalTo(TEST_LOC_ID));
		assertThat("Stream source ID matches", metas.get(0).getSourceId(), equalTo(TEST_SOURCE_ID));
		assertThat("JSON persisted", getStringMap(metas.get(0).getMetaJson()),
				equalTo(getStringMap(json)));
	}

	@Test
	public void replaceJson_node_remove() {
		// GIVEN
		dao.replaceJsonMeta(new NodeSourcePK(TEST_NODE_ID, TEST_SOURCE_ID), "{\"foo\":\"bar\"}");

		// WHEN
		dao.replaceJsonMeta(new NodeSourcePK(TEST_NODE_ID, TEST_SOURCE_ID), null);

		// THEN
		// @formatter:off
		and.then(DatumDbUtils.listNodeMetadata(jdbcTemplate))
			.as("Stream kept")
			.singleElement()
			.as("Metadata removed")
			.returns(null, from(ObjectDatumStreamMetadata::getMetaJson))
			;
		// @formatter:on
	}

	@Test
	public void replaceJson_node_remove_unknownSource() {
		// GIVEN
		final String json = "{\"foo\":\"bar\"}";
		dao.replaceJsonMeta(new NodeSourcePK(TEST_NODE_ID, TEST_SOURCE_ID), json);

		// WHEN
		dao.replaceJsonMeta(new NodeSourcePK(TEST_NODE_ID, "not.a.source"), null);

		// THEN
		// @formatter:off
		and.then(DatumDbUtils.listNodeMetadata(jdbcTemplate))
			.as("Stream not created for unknown source")
			.singleElement()
			.as("Existing stream is for other source")
			.returns(TEST_SOURCE_ID, from(ObjectDatumStreamMetadata::getSourceId))
			.as("Metadata of other source unchanged")
			.returns(getStringMap(json), from(m -> getStringMap(m.getMetaJson())))
			;
		// @formatter:on
	}

	@Test
	public void replaceJson_location_remove() {
		// GIVEN
		dao.replaceJsonMeta(new LocationSourcePK(TEST_LOC_ID, TEST_SOURCE_ID), "{\"foo\":\"bar\"}");

		// WHEN
		dao.replaceJsonMeta(new LocationSourcePK(TEST_LOC_ID, TEST_SOURCE_ID), null);

		// THEN
		// @formatter:off
		and.then(DatumDbUtils.listLocationMetadata(jdbcTemplate))
			.as("Stream kept")
			.singleElement()
			.as("Metadata removed")
			.returns(null, from(ObjectDatumStreamMetadata::getMetaJson))
			;
		// @formatter:on
	}

	@Test
	public void replaceJson_location_remove_unknownSource() {
		// WHEN
		dao.replaceJsonMeta(new LocationSourcePK(TEST_LOC_ID, "not.a.source"), null);

		// THEN
		// @formatter:off
		and.then(DatumDbUtils.listLocationMetadata(jdbcTemplate))
			.as("Stream not created for unknown source")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void replaceJson_node_storeVeryBigValues() {
		// GIVEN
		GeneralDatumMetadata m = new GeneralDatumMetadata();
		m.putInfoValue("watt_hours", 39309570293789380L);
		m.putInfoValue("very_big", new BigInteger("93475092039478209375027350293523957"));
		m.putInfoValue("watts", 498475890235787897L);
		m.putInfoValue("floating", new BigDecimal("293487590845639845728947589237.49087"));

		// WHEN
		final String json = JsonUtils.getJSONString(m, null);
		dao.replaceJsonMeta(new NodeSourcePK(TEST_NODE_ID, TEST_SOURCE_ID), json);

		// THEN
		ObjectDatumStreamMetadata meta = DatumDbUtils.listNodeMetadata(jdbcTemplate).get(0);
		assertThat("JSON persisted", getStringMap(meta.getMetaJson()), equalTo(getStringMap(json)));
	}

	@Test
	public void updateIdAttributes_node_object() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		Long newNodeId = UUID.randomUUID().getLeastSignificantBits();
		ObjectDatumStreamMetadataId id = dao.updateIdAttributes(meta.getKind(), meta.getStreamId(),
				newNodeId, null);

		// THEN
		assertThat("Final ID returned", id, is(notNullValue()));
		assertThat("Returned kind matches", id.getKind(), is(meta.getKind()));
		assertThat("Returned stream ID matches", id.getStreamId(), is(meta.getStreamId()));
		assertThat("Returned object ID new value", id.getObjectId(), is(newNodeId));
		assertThat("Returned source ID unchanged", id.getSourceId(), is(meta.getSourceId()));
	}

	@Test
	public void updateIdAttributes_node_object_clearsCache() {
		// GIVEN
		dao.setStreamMetadataCache(cache);
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		given(cache.remove(meta.getStreamId())).willReturn(true);

		// WHEN
		Long newNodeId = UUID.randomUUID().getLeastSignificantBits();
		ObjectDatumStreamMetadataId id = dao.updateIdAttributes(meta.getKind(), meta.getStreamId(),
				newNodeId, null);

		// THEN
		assertThat("Final ID returned", id, is(notNullValue()));
		assertThat("Returned kind matches", id.getKind(), is(meta.getKind()));
		assertThat("Returned stream ID matches", id.getStreamId(), is(meta.getStreamId()));
		assertThat("Returned object ID new value", id.getObjectId(), is(newNodeId));
		assertThat("Returned source ID unchanged", id.getSourceId(), is(meta.getSourceId()));
	}

	@Test
	public void updateIdAttributes_node_objectAndSource() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		Long newNodeId = UUID.randomUUID().getLeastSignificantBits();
		String newSourceId = UUID.randomUUID().toString();
		ObjectDatumStreamMetadataId id = dao.updateIdAttributes(meta.getKind(), meta.getStreamId(),
				newNodeId, newSourceId);

		// THEN
		assertThat("Final ID returned", id, is(notNullValue()));
		assertThat("Returned kind matches", id.getKind(), is(meta.getKind()));
		assertThat("Returned stream ID matches", id.getStreamId(), is(meta.getStreamId()));
		assertThat("Returned object ID new value", id.getObjectId(), is(newNodeId));
		assertThat("Returned source ID new value", id.getSourceId(), is(newSourceId));
	}

	@Test
	public void updateIdAttributes_loc_object() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Location, TEST_PRICE_LOC_ID, TEST_SOURCE_ID,
				new String[] { "a", "b", "c" }, new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		Long newLocId = UUID.randomUUID().getLeastSignificantBits();
		ObjectDatumStreamMetadataId id = dao.updateIdAttributes(meta.getKind(), meta.getStreamId(),
				newLocId, null);

		// THEN
		assertThat("Final ID returned", id, is(notNullValue()));
		assertThat("Returned kind matches", id.getKind(), is(meta.getKind()));
		assertThat("Returned stream ID matches", id.getStreamId(), is(meta.getStreamId()));
		assertThat("Returned object ID new value", id.getObjectId(), is(newLocId));
		assertThat("Returned source ID unchanged", id.getSourceId(), is(meta.getSourceId()));
	}

	@Test
	public void updateIdAttributes_loc_objectAndSource() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Location, TEST_PRICE_LOC_ID, TEST_SOURCE_ID,
				new String[] { "a", "b", "c" }, new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		Long newLocId = UUID.randomUUID().getLeastSignificantBits();
		String newSourceId = UUID.randomUUID().toString();
		ObjectDatumStreamMetadataId id = dao.updateIdAttributes(meta.getKind(), meta.getStreamId(),
				newLocId, newSourceId);

		// THEN
		assertThat("Final ID returned", id, is(notNullValue()));
		assertThat("Returned kind matches", id.getKind(), is(meta.getKind()));
		assertThat("Returned stream ID matches", id.getStreamId(), is(meta.getStreamId()));
		assertThat("Returned object ID new value", id.getObjectId(), is(newLocId));
		assertThat("Returned source ID new value", id.getSourceId(), is(newSourceId));
	}

	@Test
	public void updateAttributes_node_objectAndSourceAndPropNames() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		Long newNodeId = UUID.randomUUID().getLeastSignificantBits();
		String newSourceId = UUID.randomUUID().toString();
		String[] newi = new String[] { "aa", "bb", "cc" };
		String[] newa = new String[] { "dd", "dd" };
		String[] news = new String[] { "ff" };

		ObjectDatumStreamMetadata result = dao.updateAttributes(meta.getKind(), meta.getStreamId(),
				newNodeId, newSourceId, newi, newa, news);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Updated meta returned")
			.isNotNull()
			.as("Returned kind matches")
			.returns(meta.getKind(), from(ObjectDatumStreamMetadata::getKind))
			.as("Returned object ID is new value")
			.returns(newNodeId, from(ObjectDatumStreamMetadata::getObjectId))
			.as("Returned source ID is new value")
			.returns(newSourceId, from(ObjectDatumStreamMetadata::getSourceId))
			.satisfies(r -> {
				and.then(r.propertyNamesForType(DatumSamplesType.Instantaneous))
					.as("Returned i name array is new value")
					.containsExactly(newi)
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Accumulating))
					.as("Returned a name array is new value")
					.containsExactly(newa)
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Status))
					.as("Returned s name array is new value")
					.containsExactly(news)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void updateAttributes_node_objectAndSourceAndPropNames_increaseLength() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		Long newNodeId = UUID.randomUUID().getLeastSignificantBits();
		String newSourceId = UUID.randomUUID().toString();
		String[] newi = new String[] { "aa", "bb", "cc", "i" };
		String[] newa = new String[] { "dd", "dd", "a" };
		String[] news = new String[] { "ff", "s" };

		ObjectDatumStreamMetadata result = dao.updateAttributes(meta.getKind(), meta.getStreamId(),
				newNodeId, newSourceId, newi, newa, news);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Updated meta returned")
			.isNotNull()
			.as("Returned kind matches")
			.returns(meta.getKind(), from(ObjectDatumStreamMetadata::getKind))
			.as("Returned object ID is new value")
			.returns(newNodeId, from(ObjectDatumStreamMetadata::getObjectId))
			.as("Returned source ID is new value")
			.returns(newSourceId, from(ObjectDatumStreamMetadata::getSourceId))
			.satisfies(r -> {
				and.then(r.propertyNamesForType(DatumSamplesType.Instantaneous))
					.as("Returned i name array is new value")
					.containsExactly(newi)
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Accumulating))
					.as("Returned a name array is new value")
					.containsExactly(newa)
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Status))
					.as("Returned s name array is new value")
					.containsExactly(news)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void updateAttributes_node_propNames_tooFewNames_i() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		String[] newNames = new String[] { "aa" };

		ObjectDatumStreamMetadata result = dao.updateAttributes(meta.getKind(), meta.getStreamId(), null,
				null, newNames, null, null);

		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(meta.getStreamId());
		filter.setObjectKind(ObjectDatumKind.Node);
		ObjectDatumStreamMetadata persisted = dao.findStreamMetadata(filter);

		// THEN
		// @formatter:off
		and.then(result)
			.as("No result returned because names_i update array too short")
			.isNull()
			;

		and.then(persisted)
			.as("Persisted meta returned")
			.isNotNull()
			.as("Persisted kind unchanged")
			.returns(meta.getKind(), from(ObjectDatumStreamMetadata::getKind))
			.as("Persisted object ID is unchanged")
			.returns(meta.getObjectId(), from(ObjectDatumStreamMetadata::getObjectId))
			.as("Persisted source ID is unchanged")
			.returns(meta.getSourceId(), from(ObjectDatumStreamMetadata::getSourceId))
			.satisfies(r -> {
				and.then(r.propertyNamesForType(DatumSamplesType.Instantaneous))
					.as("Returned i name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Instantaneous))
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Accumulating))
					.as("Returned a name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Accumulating))
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Status))
					.as("Returned s name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Status))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void updateAttributes_node_propNames_tooFewNames_a() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		String[] newNames = new String[] { "aa" };

		ObjectDatumStreamMetadata result = dao.updateAttributes(meta.getKind(), meta.getStreamId(), null,
				null, null, newNames, null);

		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(meta.getStreamId());
		filter.setObjectKind(ObjectDatumKind.Node);
		ObjectDatumStreamMetadata persisted = dao.findStreamMetadata(filter);

		// THEN
		// @formatter:off
		and.then(result)
			.as("No result returned because names_a update array too short")
			.isNull()
			;

		and.then(persisted)
			.as("Persisted meta returned")
			.isNotNull()
			.as("Persisted kind unchanged")
			.returns(meta.getKind(), from(ObjectDatumStreamMetadata::getKind))
			.as("Persisted object ID is unchanged")
			.returns(meta.getObjectId(), from(ObjectDatumStreamMetadata::getObjectId))
			.as("Persisted source ID is unchanged")
			.returns(meta.getSourceId(), from(ObjectDatumStreamMetadata::getSourceId))
			.satisfies(r -> {
				and.then(r.propertyNamesForType(DatumSamplesType.Instantaneous))
					.as("Returned i name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Instantaneous))
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Accumulating))
					.as("Returned a name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Accumulating))
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Status))
					.as("Returned s name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Status))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void updateAttributes_node_propNames_tooFewNames_s() {
		// GIVEN
		setupTestNode(); // for TZ
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(), TEST_TZ,
				ObjectDatumKind.Node, TEST_NODE_ID, TEST_SOURCE_ID, new String[] { "a", "b", "c" },
				new String[] { "d", "e" }, new String[] { "f", "g" });
		insertObjectDatumStreamMetadata(log, jdbcTemplate, singleton(meta));

		// WHEN
		String[] newNames = new String[] { "aa" };

		ObjectDatumStreamMetadata result = dao.updateAttributes(meta.getKind(), meta.getStreamId(), null,
				null, null, null, newNames);

		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(meta.getStreamId());
		filter.setObjectKind(ObjectDatumKind.Node);
		ObjectDatumStreamMetadata persisted = dao.findStreamMetadata(filter);

		// THEN
		// @formatter:off
		and.then(result)
			.as("No result returned because names_a update array too short")
			.isNull()
			;

		and.then(persisted)
			.as("Persisted meta returned")
			.isNotNull()
			.as("Persisted kind unchanged")
			.returns(meta.getKind(), from(ObjectDatumStreamMetadata::getKind))
			.as("Persisted object ID is unchanged")
			.returns(meta.getObjectId(), from(ObjectDatumStreamMetadata::getObjectId))
			.as("Persisted source ID is unchanged")
			.returns(meta.getSourceId(), from(ObjectDatumStreamMetadata::getSourceId))
			.satisfies(r -> {
				and.then(r.propertyNamesForType(DatumSamplesType.Instantaneous))
					.as("Returned i name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Instantaneous))
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Accumulating))
					.as("Returned a name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Accumulating))
					;
				and.then(r.propertyNamesForType(DatumSamplesType.Status))
					.as("Returned s name array is unchanged")
					.containsExactly(meta.propertyNamesForType(DatumSamplesType.Status))
					;
			})
			;
		// @formatter:on
	}

	/**
	 * Get lists of property names.
	 *
	 * @param lists
	 *        the comma-delimited instantaneous, accumulating, and status names,
	 *        with {@code null} for a missing list
	 * @return the names
	 */
	private static String[][] names(String... lists) {
		return Arrays.stream(lists)
				.map(names -> names != null ? commaDelimitedListToStringArray(names) : null)
				.toArray(String[][]::new);
	}

	private UUID insertStreamWithNames(ObjectDatumKind kind, String[][] names) {
		setupTestNode(); // for TZ
		final UUID streamId = randomUUID();
		insertObjectDatumStreamMetadata(log, jdbcTemplate,
				singleton(new BasicObjectDatumStreamMetadata(streamId, TEST_TZ, kind,
						kind == ObjectDatumKind.Node ? TEST_NODE_ID : TEST_LOC_ID, TEST_SOURCE_ID,
						names[0], names[1], names[2])));
		return streamId;
	}

	private ObjectDatumStreamMetadata persistedStream(ObjectDatumKind kind, UUID streamId) {
		final BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setStreamId(streamId);
		filter.setObjectKind(kind);
		return dao.findStreamMetadata(filter);
	}

	private static void thenHasNames(String msg, ObjectDatumStreamMetadata meta, String[][] expected) {
		// @formatter:off
		and.then(meta)
			.as(msg)
			.isNotNull()
			.extracting(
					  m -> m.propertyNamesForType(DatumSamplesType.Instantaneous)
					, m -> m.propertyNamesForType(DatumSamplesType.Accumulating)
					, m -> m.propertyNamesForType(DatumSamplesType.Status)
					)
			.containsExactly((Object[]) expected)
			;
		// @formatter:on
	}

	private static List<Arguments> updateAttributes_propNames_missingList() {
		final List<Arguments> result = new ArrayList<>();
		for ( ObjectDatumKind kind : ObjectDatumKind.values() ) {
			// @formatter:off
			result.addAll(List.of(
				  // the names of the stream, the names given, and the names expected
				  arguments(kind, names(null, "a", "s"), names("x,y", null, null), names("x,y", "a", "s"))
				, arguments(kind, names("i", null, "s"), names(null, "x,y", null), names("i", "x,y", "s"))
				, arguments(kind, names("i", "a", null), names(null, null, "x,y"), names("i", "a", "x,y"))
				, arguments(kind, names(null, null, null), names("x", "y", "z"), names("x", "y", "z"))
				  // an empty list where there are no names does not stop the other changes
				, arguments(kind, names("i", null, null), names("x", "", ""), names("x", null, null))
				));
			// @formatter:on
		}
		return result;
	}

	@ParameterizedTest
	@MethodSource
	public void updateAttributes_propNames_missingList(ObjectDatumKind kind, String[][] names,
			String[][] newNames, String[][] expected) {
		// GIVEN
		final UUID streamId = insertStreamWithNames(kind, names);

		// WHEN
		final ObjectDatumStreamMetadata result = dao.updateAttributes(kind, streamId, null, null,
				newNames[0], newNames[1], newNames[2]);

		// THEN
		thenHasNames("Updated meta returned with names added", result, expected);
		thenHasNames("Names added", persistedStream(kind, streamId), expected);
	}

	private static List<Arguments> updateAttributes_propNames_missingList_tooFewOtherNames() {
		final List<Arguments> result = new ArrayList<>();
		for ( ObjectDatumKind kind : ObjectDatumKind.values() ) {
			result.add(arguments(kind, names("i,j", null, "s"), names("x", "y", null)));
			result.add(arguments(kind, names("i", null, "s"), names(null, "y", "")));
		}
		return result;
	}

	@ParameterizedTest
	@MethodSource
	public void updateAttributes_propNames_missingList_tooFewOtherNames(ObjectDatumKind kind,
			String[][] names, String[][] newNames) {
		// GIVEN
		final UUID streamId = insertStreamWithNames(kind, names);

		// WHEN
		final ObjectDatumStreamMetadata result = dao.updateAttributes(kind, streamId, null, null,
				newNames[0], newNames[1], newNames[2]);

		// THEN
		// @formatter:off
		and.then(result)
			.as("No result returned because another list has too few names")
			.isNull()
			;
		// @formatter:on
		thenHasNames("All names unchanged", persistedStream(kind, streamId), names);
	}

	private List<ObjectDatumStreamMetadata> insertLocationStreams(Object[][] locSources) {
		final List<ObjectDatumStreamMetadata> data = new ArrayList<>(locSources.length);
		for ( Object[] locSource : locSources ) {
			data.add(BasicObjectDatumStreamMetadata.emptyMeta(randomUUID(), "UTC",
					ObjectDatumKind.Location, (Long) locSource[0], (String) locSource[1]));
		}
		insertObjectDatumStreamMetadata(log, jdbcTemplate, data);
		return data;
	}

	private void updateLocationStreamDates(UUID streamId, Instant created, Instant updated) {
		jdbcTemplate.update(
				"UPDATE solardatm.da_loc_datm_meta SET created = ?, updated = ? WHERE stream_id = ?",
				Timestamp.from(created), Timestamp.from(updated), streamId);
	}

	private FilterResults<GeneralLocationDatumMetadataMatch, LocationSourcePK> findLocationMetadata(
			BasicDatumCriteria filter) {
		filter.setObjectKind(ObjectDatumKind.Location);
		return dao.findFilteredDatumStreamMetadata(filter,
				DatumUtils::toGeneralLocationDatumMetadataMatch);
	}

	@Test
	public void findFilteredMetadata_locations_paged_defaultOrder() {
		// GIVEN
		insertLocationStreams(new Object[][] { { 2L, "b" }, { 1L, "b" }, { 2L, "a" }, { 1L, "a" },
				{ 1L, "c" }, { 3L, "a" } });

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setLocationIds(new Long[] { 1L, 2L });
		filter.setMax(2);
		filter.setOffset(1L);
		filter.setWithoutTotalResultsCount(false);
		var results = findLocationMetadata(filter);

		// THEN
		// @formatter:off
		and.then(results.getTotalResults())
			.as("Total results counted, of every matching stream")
			.isEqualTo(5L)
			;
		and.then(results.getStartingOffset())
			.as("Starting offset returned")
			.isEqualTo(1L)
			;
		and.then(results.getReturnedResultCount())
			.as("Page of results returned")
			.isEqualTo(2)
			;
		and.then(results)
			.extracting(GeneralLocationDatumMetadataMatch::getId)
			.as("Results ordered by location then source, from the offset")
			.containsExactly(new LocationSourcePK(1L, "b"), new LocationSourcePK(1L, "c"))
			;
		// @formatter:on
	}

	@Test
	public void findFilteredMetadata_locations_withoutTotalResultsCount() {
		// GIVEN
		insertLocationStreams(new Object[][] { { 1L, "a" }, { 1L, "b" }, { 1L, "c" } });

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setLocationId(1L);
		filter.setMax(2);
		filter.setWithoutTotalResultsCount(true);
		var results = findLocationMetadata(filter);

		// THEN
		// @formatter:off
		and.then(results.getTotalResults())
			.as("Total results not counted")
			.isNull()
			;
		and.then(results.getReturnedResultCount())
			.as("Page of results returned")
			.isEqualTo(2)
			;
		// @formatter:on
	}

	@Test
	public void findFilteredMetadata_locations_sortCreated() {
		// GIVEN
		final var data = insertLocationStreams(new Object[][] { { 1L, "a" }, { 1L, "b" }, { 1L, "c" } });
		final Instant start = Instant.parse("2026-01-01T00:00:00Z");
		updateLocationStreamDates(data.get(0).getStreamId(), start.plusSeconds(2), start);
		updateLocationStreamDates(data.get(1).getStreamId(), start, start.plusSeconds(1));
		updateLocationStreamDates(data.get(2).getStreamId(), start.plusSeconds(1), start.plusSeconds(2));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setLocationId(1L);
		filter.setSorts(sorts("created"));
		var results = findLocationMetadata(filter);

		// THEN
		// @formatter:off
		and.then(results)
			.extracting(GeneralLocationDatumMetadataMatch::getSourceId)
			.as("Results ordered by created date")
			.containsExactly("b", "c", "a")
			;
		// @formatter:on
	}

	@Test
	public void findFilteredMetadata_locations_sortUpdatedDescending() {
		// GIVEN
		final var data = insertLocationStreams(new Object[][] { { 1L, "a" }, { 1L, "b" }, { 1L, "c" } });
		final Instant start = Instant.parse("2026-01-01T00:00:00Z");
		updateLocationStreamDates(data.get(0).getStreamId(), start.plusSeconds(2), start);
		updateLocationStreamDates(data.get(1).getStreamId(), start, start.plusSeconds(1));
		updateLocationStreamDates(data.get(2).getStreamId(), start.plusSeconds(1), start.plusSeconds(2));

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setLocationId(1L);
		filter.setSorts(List.of(new SimpleSortDescriptor("updated", true)));
		var results = findLocationMetadata(filter);

		// THEN
		// @formatter:off
		and.then(results)
			.extracting(GeneralLocationDatumMetadataMatch::getSourceId)
			.as("Results ordered by updated date, newest first")
			.containsExactly("c", "b", "a")
			;
		// @formatter:on
	}

	@Test
	public void findFilteredMetadata_locations_fts_sortCreated() {
		// GIVEN
		setupTestLocation(1L, "UTC");
		setupTestLocation(2L, "UTC");
		final var data = insertLocationStreams(new Object[][] { { 1L, "a" }, { 2L, "a" }, { 1L, "b" } });
		final Instant start = Instant.parse("2026-01-01T00:00:00Z");
		updateLocationStreamDates(data.get(0).getStreamId(), start.plusSeconds(1), start);
		updateLocationStreamDates(data.get(1).getStreamId(), start, start);
		updateLocationStreamDates(data.get(2).getStreamId(), start.plusSeconds(2), start);

		// WHEN
		BasicDatumCriteria filter = new BasicDatumCriteria();
		SimpleLocation locFilter = new SimpleLocation();
		locFilter.setName(TEST_LOC_REGION);
		filter.setLocation(locFilter);
		filter.setSorts(List.of(new SimpleSortDescriptor("created", true)));
		filter.setMax(2);
		filter.setWithoutTotalResultsCount(false);
		var results = findLocationMetadata(filter);

		// THEN
		// @formatter:off
		and.then(results.getTotalResults())
			.as("Total results counted, of every matching stream")
			.isEqualTo(3L)
			;
		and.then(results)
			.extracting(GeneralLocationDatumMetadataMatch::getId)
			.as("Text search results ordered by created date, newest first")
			.containsExactly(new LocationSourcePK(1L, "b"), new LocationSourcePK(1L, "a"))
			;
		// @formatter:on
	}

}
