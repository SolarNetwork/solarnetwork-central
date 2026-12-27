/* ==================================================================
 * UserDatumDeleteBizSecurityPolicyTests.java - 22/09/2026 5:23:14 pm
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

package net.solarnetwork.central.user.datum.expire.aop.test;

import static net.solarnetwork.central.datum.test.tenant.TenantDatumFixtures.DEFAULT_START;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.BDDMockito;
import org.springframework.core.task.AsyncTaskExecutor;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.common.dao.jdbc.JdbcSolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils;
import net.solarnetwork.central.datum.test.tenant.TenantDatumFixtures;
import net.solarnetwork.central.datum.v2.dao.jdbc.JdbcDatumEntityDao;
import net.solarnetwork.central.datum.v2.domain.Datum;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumId;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.central.user.datum.expire.aop.UserExpireSecurityAspect;
import net.solarnetwork.central.user.datum.expire.biz.UserDatumDeleteBiz;
import net.solarnetwork.central.user.datum.expire.biz.dao.DaoUserDatumDeleteBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.dao.UserDatumDeleteJobInfoDao;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobInfo;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Verify {@link UserDatumDeleteBiz} only deletes datum of the actor's user with
 * the {@code UserExpireSecurityAspect} aspect applied, using the database.
 *
 * @author matt
 * @version 1.2
 */
@ExtendWith(SecurityContextExtension.class)
public class UserDatumDeleteBizSecurityPolicyTests extends AbstractJUnit5JdbcDaoTestSupport {

	private static final int DATUM_COUNT = 3;

	private TestTenants tenants;
	private TestTenant a;
	private TestTenant b;
	private UserDatumDeleteJobInfoDao jobInfoDao;
	private UserDatumDeleteBiz biz;

	@BeforeEach
	public void setup() {
		tenants = new TestTenants();
		a = tenants.a();
		b = tenants.b();
		tenants.insert(jdbcTemplate);
		tenants.insertStreams(jdbcTemplate);
		for ( TestTenant t : List.of(a, b) ) {
			TenantDatumFixtures.insertDatum(jdbcTemplate, t, DEFAULT_START, Duration.ofMinutes(5),
					DATUM_COUNT);
		}
		jobInfoDao = mock(UserDatumDeleteJobInfoDao.class);
		final DaoUserDatumDeleteBiz dao = new DaoUserDatumDeleteBiz(Instant::now,
				mock(UserEventAppenderBiz.class), mock(AsyncTaskExecutor.class), mock(UserNodeDao.class),
				new JdbcDatumEntityDao(jdbcTemplate), jobInfoDao);
		biz = securedProxy((UserDatumDeleteBiz) dao, new UserExpireSecurityAspect(
				new JdbcSolarNodeOwnershipDao(jdbcTemplate), mock(ExpireUserDataConfigurationDao.class)))
						.proxy();
	}

	private ObjectDatumId firstDatumId(TestTenant tenant, Long nodeId) {
		return firstDatumId(tenant, nodeId, tenant.sourceIds().getFirst());
	}

	private ObjectDatumId firstDatumId(TestTenant tenant, Long nodeId, String sourceId) {
		final UUID streamId = tenant.stream(nodeId, sourceId).getStreamId();
		final Datum datum = DatumDbUtils.listDatum(jdbcTemplate).stream()
				.filter(d -> streamId.equals(d.getStreamId())).findFirst().orElseThrow();
		return ObjectDatumId.datumId(ObjectDatumKind.Node, streamId, nodeId, sourceId,
				datum.getTimestamp(), Aggregation.None);
	}

	private List<ObjectDatumId> datumIds(TestTenant tenant, Long nodeId) {
		final String sourceId = tenant.sourceIds().getFirst();
		final UUID streamId = tenant.stream(nodeId, sourceId).getStreamId();
		return DatumDbUtils.listDatum(jdbcTemplate).stream()
				.filter(d -> streamId.equals(d.getStreamId()))
				.map(d -> ObjectDatumId.datumId(ObjectDatumKind.Node, streamId, nodeId, sourceId,
						d.getTimestamp(), Aggregation.None))
				.toList();
	}

	private long datumCount(TestTenant tenant, Long nodeId) {
		return datumCount(tenant, nodeId, tenant.sourceIds().getFirst());
	}

	private long datumCount(TestTenant tenant, Long nodeId, String sourceId) {
		final UUID streamId = tenant.stream(nodeId, sourceId).getStreamId();
		return DatumDbUtils.listDatum(jdbcTemplate).stream()
				.filter(d -> streamId.equals(d.getStreamId())).count();
	}

	private long allDatumCount() {
		return DatumDbUtils.listDatum(jdbcTemplate).size();
	}

	private static ObjectDatumId streamOnly(ObjectDatumId id) {
		return ObjectDatumId.datumId(id.getKind(), id.getStreamId(), null, null, id.getTimestamp(),
				id.getAggregation());
	}

	private static ObjectDatumId sourceOnly(ObjectDatumKind kind, ObjectDatumId id) {
		return ObjectDatumId.datumId(kind, null, id.getObjectId(), id.getSourceId(), id.getTimestamp(),
				id.getAggregation());
	}

	private void becomeToken(SecurityPolicy policy) {
		TestActor.token("limited token", a.newToken(SecurityTokenType.User, policy)).become();
	}

	/**
	 * Get an ID that deletes one datum, while naming the node and source of
	 * another one.
	 */
	private static ObjectDatumId disguised(ObjectDatumKind kind, ObjectDatumId target,
			ObjectDatumId named) {
		return ObjectDatumId.datumId(kind, target.getStreamId(), named.getObjectId(),
				named.getSourceId(), target.getTimestamp(), target.getAggregation());
	}

	private void thenDeleteDenied(String description, ObjectDatumId... ids) {
		final long count = allDatumCount();
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(() -> biz.deleteDatum(a.userId(), Set.of(ids)))
			;
		then(allDatumCount())
			.as("No datum deleted")
			.isEqualTo(count)
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_otherUserDatumNotDeleted() {
		// GIVEN
		final ObjectDatumId ownId = firstDatumId(a, a.privateNodeId());
		final ObjectDatumId otherId = firstDatumId(b, b.privateNodeId());
		a.userActor().become();

		// WHEN
		final Set<ObjectDatumId> result = biz.deleteDatum(a.userId(), Set.of(ownId, otherId));

		// THEN
		// @formatter:off
		then(result)
			.as("Only the user's datum deleted")
			.containsExactly(ownId)
			;
		then(datumCount(a, a.privateNodeId()))
			.as("User's datum deleted")
			.isEqualTo(DATUM_COUNT - 1)
			;
		then(datumCount(b, b.privateNodeId()))
			.as("Other user's datum not deleted")
			.isEqualTo(DATUM_COUNT)
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_otherUser_denied() {
		// GIVEN
		final ObjectDatumId otherId = firstDatumId(b, b.privateNodeId());
		a.userActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Deleting datum as another user denied")
			.isThrownBy(() -> biz.deleteDatum(b.userId(), Set.of(otherId)))
			;
		then(datumCount(b, b.privateNodeId()))
			.as("Other user's datum not deleted")
			.isEqualTo(DATUM_COUNT)
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		final ObjectDatumId id = firstDatumId(a, a.privateNodeId());
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Deleting datum of a node outside the token policy denied")
			.isThrownBy(() -> biz.deleteDatum(a.userId(), Set.of(id)))
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_restrictedToken_nonPolicySource_denied() {
		// GIVEN
		final ObjectDatumId id = firstDatumId(a, a.otherPrivateNodeId(), a.sourceIds().get(1));
		a.restrictedTokenActor().become();

		// THEN
		thenDeleteDenied("Deleting datum of a source outside the token policy denied",
				sourceOnly(ObjectDatumKind.Node, id));
	}

	@Test
	public void deleteDatum_restrictedToken_nonPolicyStream_denied() {
		// GIVEN
		final ObjectDatumId otherNodeId = firstDatumId(a, a.privateNodeId());
		final ObjectDatumId otherSourceId = firstDatumId(a, a.otherPrivateNodeId(),
				a.sourceIds().get(1));
		a.restrictedTokenActor().become();

		// THEN
		thenDeleteDenied("Deleting datum of streams outside the token policy denied",
				streamOnly(otherNodeId), streamOnly(otherSourceId));
	}

	@ParameterizedTest
	@EnumSource(ObjectDatumKind.class)
	public void deleteDatum_restrictedToken_nonPolicyNodeStream_policyNodeAndSource_denied(
			ObjectDatumKind kind) {
		// GIVEN
		final ObjectDatumId policyId = firstDatumId(a, a.otherPrivateNodeId());
		final ObjectDatumId otherNodeId = firstDatumId(a, a.privateNodeId());
		a.restrictedTokenActor().become();

		// THEN
		thenDeleteDenied("Deleting datum by the stream of a node outside the token policy denied",
				disguised(kind, otherNodeId, policyId));
	}

	@ParameterizedTest
	@EnumSource(ObjectDatumKind.class)
	public void deleteDatum_restrictedToken_nonPolicySourceStream_policyNodeAndSource_denied(
			ObjectDatumKind kind) {
		// GIVEN
		final ObjectDatumId policyId = firstDatumId(a, a.otherPrivateNodeId());
		final ObjectDatumId otherSourceId = firstDatumId(a, a.otherPrivateNodeId(),
				a.sourceIds().get(1));
		a.restrictedTokenActor().become();

		// THEN
		thenDeleteDenied("Deleting datum by the stream of a source outside the token policy denied",
				disguised(kind, otherSourceId, policyId));
	}

	@Test
	public void deleteDatum_restrictedToken_nonPolicyNode_locationKind_denied() {
		// GIVEN
		final ObjectDatumId id = firstDatumId(a, a.privateNodeId());
		a.restrictedTokenActor().become();

		// THEN
		thenDeleteDenied("Deleting datum of a node outside the token policy as a location denied",
				sourceOnly(ObjectDatumKind.Location, id));
	}

	@Test
	public void deleteDatum_restrictedToken_nonPolicyNodeAndNonPolicySource_denied() {
		// GIVEN
		// one ID has a policy source, the other a policy node, but neither has both
		final ObjectDatumId otherNodeId = firstDatumId(a, a.privateNodeId());
		final ObjectDatumId otherSourceId = firstDatumId(a, a.otherPrivateNodeId(),
				a.sourceIds().get(1));
		a.restrictedTokenActor().become();

		// THEN
		thenDeleteDenied("Denied when the token policy allows none of the IDs", otherNodeId,
				otherSourceId);
	}

	@Test
	public void deleteDatum_restrictedToken_unknownStream_denied() {
		// GIVEN
		final ObjectDatumId policyId = firstDatumId(a, a.otherPrivateNodeId());
		final ObjectDatumId unknownId = ObjectDatumId.datumId(ObjectDatumKind.Node, UUID.randomUUID(),
				policyId.getObjectId(), policyId.getSourceId(), policyId.getTimestamp(), null);
		a.restrictedTokenActor().become();

		// THEN
		thenDeleteDenied("Deleting datum of an unknown stream denied", unknownId);
	}

	@Test
	public void deleteDatum_restrictedToken_mixed_onlyPolicyDatumDeleted() {
		// GIVEN
		final ObjectDatumId policyId = firstDatumId(a, a.otherPrivateNodeId());
		final ObjectDatumId otherNodeId = firstDatumId(a, a.privateNodeId());
		final ObjectDatumId otherSourceId = firstDatumId(a, a.otherPrivateNodeId(),
				a.sourceIds().get(1));
		final ObjectDatumId otherUserId = firstDatumId(b, b.privateNodeId());
		final long count = allDatumCount();
		a.restrictedTokenActor().become();

		// WHEN
		// @formatter:off
		final Set<ObjectDatumId> result = biz.deleteDatum(a.userId(), Set.of(
				sourceOnly(ObjectDatumKind.Node, policyId),
				streamOnly(otherNodeId),
				disguised(ObjectDatumKind.Node, otherSourceId, policyId),
				disguised(ObjectDatumKind.Location, otherNodeId, policyId),
				sourceOnly(ObjectDatumKind.Location, otherNodeId),
				sourceOnly(ObjectDatumKind.Node, otherSourceId),
				streamOnly(otherUserId)));

		// THEN
		then(result)
			.as("Only the datum the token policy allows deleted")
			.containsExactly(policyId)
			;
		then(datumCount(a, a.otherPrivateNodeId()))
			.as("Policy datum deleted")
			.isEqualTo(DATUM_COUNT - 1)
			;
		then(allDatumCount())
			.as("No other datum deleted")
			.isEqualTo(count - 1)
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_restrictedToken_severalOfOneStream_deleted() {
		// GIVEN
		final List<ObjectDatumId> policyIds = datumIds(a, a.otherPrivateNodeId());
		a.restrictedTokenActor().become();

		// WHEN
		final Set<ObjectDatumId> result = biz.deleteDatum(a.userId(),
				Set.of(sourceOnly(ObjectDatumKind.Node, policyIds.get(0)),
						sourceOnly(ObjectDatumKind.Node, policyIds.get(1)),
						streamOnly(policyIds.get(2))));

		// THEN
		// @formatter:off
		then(result)
			.as("All datum of the policy node and source deleted")
			.containsExactlyInAnyOrderElementsOf(policyIds)
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_restrictedToken_policyStream_otherNodeAndSource_deleted() {
		// GIVEN
		// the node and source are ignored when there is a stream ID
		final ObjectDatumId policyId = firstDatumId(a, a.otherPrivateNodeId());
		final ObjectDatumId namedId = firstDatumId(a, a.privateNodeId(), a.sourceIds().get(1));
		final long count = allDatumCount();
		a.restrictedTokenActor().become();

		// WHEN
		final Set<ObjectDatumId> result = biz.deleteDatum(a.userId(),
				Set.of(disguised(ObjectDatumKind.Node, policyId, namedId)));

		// THEN
		// @formatter:off
		then(result)
			.as("Datum of the stream deleted")
			.containsExactly(policyId)
			;
		then(datumCount(a, a.otherPrivateNodeId()))
			.as("Policy datum deleted")
			.isEqualTo(DATUM_COUNT - 1)
			;
		then(allDatumCount())
			.as("No other datum deleted")
			.isEqualTo(count - 1)
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_restrictedToken_incompleteIds_ignored() {
		// GIVEN
		final ObjectDatumId policyId = firstDatumId(a, a.otherPrivateNodeId());
		final ObjectDatumId nodeOnly = ObjectDatumId.datumId(ObjectDatumKind.Node, null,
				policyId.getObjectId(), null, policyId.getTimestamp(), null);
		final ObjectDatumId sourceOnly = ObjectDatumId.datumId(ObjectDatumKind.Node, null, null,
				policyId.getSourceId(), policyId.getTimestamp(), null);
		a.restrictedTokenActor().become();

		// WHEN
		final Set<ObjectDatumId> noneResult = biz.deleteDatum(a.userId(), Set.of(nodeOnly, sourceOnly));
		final Set<ObjectDatumId> result = biz.deleteDatum(a.userId(),
				Set.of(nodeOnly, sourceOnly, streamOnly(policyId)));

		// THEN
		// @formatter:off
		then(noneResult)
			.as("IDs that are not fully specified ignored, as they are without a policy")
			.isEmpty()
			;
		then(result)
			.as("Only the fully specified ID deleted")
			.containsExactly(policyId)
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_nodeRestrictedToken_nonPolicyNode_denied() {
		// GIVEN
		final ObjectDatumId id = firstDatumId(a, a.privateNodeId());
		final ObjectDatumId policyId = firstDatumId(a, a.otherPrivateNodeId());
		becomeToken(BasicSecurityPolicy.builder().withNodeIds(Set.of(a.otherPrivateNodeId())).build());

		// THEN
		thenDeleteDenied("Deleting datum of a node outside the token policy denied",
				disguised(ObjectDatumKind.Node, id, policyId), sourceOnly(ObjectDatumKind.Location, id));
	}

	@Test
	public void deleteDatum_sourceRestrictedToken_onlyPolicySourceDeleted() {
		// GIVEN
		final String metSourceId = a.sourceIds().get(2);
		final ObjectDatumId id = firstDatumId(a, a.privateNodeId());
		final ObjectDatumId policyId1 = firstDatumId(a, a.privateNodeId(), metSourceId);
		final ObjectDatumId policyId2 = firstDatumId(a, a.publicNodeId(), metSourceId);
		final long count = allDatumCount();
		becomeToken(BasicSecurityPolicy.builder().withSourceIds(Set.of(metSourceId)).build());

		// WHEN
		// @formatter:off
		final Set<ObjectDatumId> result = biz.deleteDatum(a.userId(), Set.of(
				streamOnly(policyId1),
				sourceOnly(ObjectDatumKind.Node, policyId2),
				disguised(ObjectDatumKind.Node, id, policyId1)));

		// THEN
		then(result)
			.as("Datum of the policy source deleted, on any node")
			.containsExactlyInAnyOrder(policyId1, policyId2)
			;
		then(allDatumCount())
			.as("No other datum deleted")
			.isEqualTo(count - 2)
			;
		// @formatter:on
	}

	/**
	 * The {@code /A/pwr/1} and {@code /A/pwr/2} sources, but not
	 * {@code /A/met/1}.
	 */
	private String powerSources() {
		return "/%s/pwr/*".formatted(a.name());
	}

	private void becomePowerSourcesToken() {
		becomeToken(BasicSecurityPolicy.builder().withSourceIds(Set.of(powerSources())).build());
	}

	@Test
	public void deleteDatum_sourcePatternToken_onlyMatchingSourceDeleted() {
		// GIVEN
		final ObjectDatumId id1 = firstDatumId(a, a.privateNodeId());
		final ObjectDatumId id2 = firstDatumId(a, a.publicNodeId(), a.sourceIds().get(1));
		final ObjectDatumId otherId = firstDatumId(a, a.privateNodeId(), a.sourceIds().get(2));
		final long count = allDatumCount();
		becomePowerSourcesToken();

		// WHEN
		// @formatter:off
		final Set<ObjectDatumId> result = biz.deleteDatum(a.userId(), Set.of(
				sourceOnly(ObjectDatumKind.Node, id1),
				streamOnly(id2),
				otherId,
				disguised(ObjectDatumKind.Node, otherId, id1)));

		// THEN
		then(result)
			.as("Datum of sources that match the policy pattern deleted")
			.containsExactlyInAnyOrder(id1, id2)
			;
		then(allDatumCount())
			.as("No other datum deleted")
			.isEqualTo(count - 2)
			;
		// @formatter:on
	}

	@Test
	public void deleteDatum_sourcePatternToken_otherSource_denied() {
		// GIVEN
		final ObjectDatumId otherId = firstDatumId(a, a.privateNodeId(), a.sourceIds().get(2));
		becomePowerSourcesToken();

		// THEN
		thenDeleteDenied(
				"Deleting datum of a source that does not match the token policy pattern denied",
				otherId);
	}

	private DatumFilterCommand filter(String... sourceIds) {
		final DatumFilterCommand filter = new DatumFilterCommand();
		filter.setUserId(a.userId());
		filter.setNodeId(a.privateNodeId());
		if ( sourceIds.length > 0 ) {
			filter.setSourceIds(sourceIds);
		}
		filter.setLocalStartDate(DEFAULT_START.toLocalDateTime().minusDays(1));
		filter.setLocalEndDate(DEFAULT_START.toLocalDateTime().plusDays(1));
		return filter;
	}

	private static Stream<Arguments> sourcePatternToken() {
		// @formatter:off
		return Stream.of(
				arguments(List.of("/A/pwr/1"), List.of("/A/pwr/1"), 1),
				arguments(List.of("/A/pwr/1", "/A/pwr/2"), List.of("/A/pwr/1", "/A/pwr/2"), 2),
				arguments(List.of("/A/pwr/1", "/A/met/1"), List.of("/A/pwr/1"), 1),
				arguments(List.of("/A/pwr/*"), List.of("/A/pwr/*"), 2),
				arguments(List.of("/A/pwr/?"), List.of("/A/pwr/?"), 2),
				arguments(List.of("/A/pwr/1", "/A/**"), List.of("/A/pwr/1"), 1),
				arguments(List.of("/a/PWR/*"), List.of("/a/PWR/*"), 2),
				arguments(List.of(), List.of("/A/pwr/*"), 2)
			);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("sourcePatternToken")
	public void countDatumRecords_sourcePatternToken(List<String> sourceIds,
			List<String> allowedSourceIds, int allowedSourceCount) {
		// GIVEN
		becomePowerSourcesToken();

		// WHEN
		final DatumRecordCounts result = biz.countDatumRecords(filter(sourceIds.toArray(String[]::new)));

		// THEN
		// @formatter:off
		then(result.getDatumCount())
			.as("Only datum of sources that match the policy pattern counted")
			.isEqualTo(allowedSourceCount * DATUM_COUNT)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("sourcePatternToken")
	public void submitDatumDeleteRequest_sourcePatternToken(List<String> sourceIds,
			List<String> allowedSourceIds, int allowedSourceCount) {
		// GIVEN
		final AtomicReference<DatumDeleteJobInfo> saved = new AtomicReference<>();
		given(jobInfoDao.save(any())).willAnswer(inv -> {
			saved.set(inv.getArgument(0));
			return saved.get().id();
		});
		given(jobInfoDao.get(any())).willAnswer(_ -> saved.get());
		becomePowerSourcesToken();

		// WHEN
		biz.submitDatumDeleteRequest(filter(sourceIds.toArray(String[]::new)));

		// THEN
		// @formatter:off
		then(saved.get().getConfiguration().getSourceIds())
			.as("Job restricted to sources that match the policy pattern")
			.containsExactlyInAnyOrderElementsOf(allowedSourceIds)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/A/met/1", "/a/met/1", "/A/**", "/A/*/1", "/**", "/A/pwr/*\u0001*" })
	public void datumFilter_sourcePatternToken_otherSource_denied(String sourceId) {
		// GIVEN
		becomePowerSourcesToken();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Counting datum of sources the policy pattern does not match denied")
			.isThrownBy(() -> biz.countDatumRecords(filter(sourceId)))
			;
		thenExceptionOfType(AuthorizationException.class)
			.as("Deleting datum of sources the policy pattern does not match denied")
			.isThrownBy(() -> biz.submitDatumDeleteRequest(filter(sourceId)))
			;
		// @formatter:on
		BDDMockito.then(jobInfoDao).shouldHaveNoInteractions();
	}

}
