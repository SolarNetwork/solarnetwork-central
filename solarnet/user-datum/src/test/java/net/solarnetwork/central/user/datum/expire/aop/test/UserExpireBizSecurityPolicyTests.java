/* ==================================================================
 * UserExpireBizSecurityPolicyTests.java - 27/12/2026 2:50:00 pm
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

import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import net.solarnetwork.central.common.dao.jdbc.JdbcSolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.datum.test.dao.jdbc.DatumDbUtils;
import net.solarnetwork.central.datum.test.tenant.TenantDatumFixtures;
import net.solarnetwork.central.domain.EntityConstants;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.test.tenant.TestToken;
import net.solarnetwork.central.user.dao.mybatis.MyBatisUserAuthTokenDao;
import net.solarnetwork.central.user.datum.expire.aop.UserExpireSecurityAspect;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireJobBiz;
import net.solarnetwork.central.user.datum.expire.biz.dao.DaoUserExpireBiz;
import net.solarnetwork.central.user.datum.expire.dao.mybatis.MyBatisExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.dao.mybatis.test.AbstractMyBatisUserDaoTestSupport;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.domain.UserAuthToken;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Verify that datum expire policies follow the security policy of tokens, both
 * when they are accessed with the {@code UserExpireSecurityAspect} aspect
 * applied and when they are executed, using the database.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(SecurityContextExtension.class)
public class UserExpireBizSecurityPolicyTests extends AbstractMyBatisUserDaoTestSupport {

	private static final int DATUM_COUNT = 3;
	private static final int EXPIRE_DAYS = 30;

	private TestTenants tenants;
	private TestTenant a;
	private MyBatisExpireUserDataConfigurationDao configDao;
	private MyBatisUserAuthTokenDao tokenDao;
	private UserExpireBiz biz;
	private UserExpireJobBiz jobBiz;

	@BeforeEach
	public void setupTenants() {
		tenants = new TestTenants();
		a = tenants.a();
		tenants.insert(jdbcTemplate);
		tenants.insertStreams(jdbcTemplate);
		final ZonedDateTime start = ZonedDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.HOURS)
				.minusDays(EXPIRE_DAYS * 2);
		for ( TestTenant t : List.of(a, tenants.b()) ) {
			TenantDatumFixtures.insertDatum(jdbcTemplate, t, start, Duration.ofMinutes(5), DATUM_COUNT);
		}

		configDao = new MyBatisExpireUserDataConfigurationDao();
		configDao.setSqlSessionFactory(getSqlSessionFactory());
		tokenDao = new MyBatisUserAuthTokenDao();
		tokenDao.setSqlSessionFactory(getSqlSessionFactory());

		final DaoUserExpireBiz dao = new DaoUserExpireBiz(Clock.systemUTC(), configDao, tokenDao);
		jobBiz = dao;
		biz = securedProxy((UserExpireBiz) dao,
				new UserExpireSecurityAspect(new JdbcSolarNodeOwnershipDao(jdbcTemplate), configDao))
						.proxy();
	}

	private String sourceId() {
		return a.sourceIds().getFirst();
	}

	private String otherSourceId() {
		return a.sourceIds().get(1);
	}

	private ExpireUserDataConfiguration config(Long id, Long[] nodeIds, String[] sourceIds) {
		final var config = new ExpireUserDataConfiguration(id, a.userId(), Instant.now(), "Test",
				"test.service");
		config.setExpireDays(EXPIRE_DAYS);
		config.setActive(true);
		if ( nodeIds != null || sourceIds != null ) {
			final var filter = new DatumFilterCommand();
			filter.setNodeIds(nodeIds);
			filter.setSourceIds(sourceIds);
			config.setFilter(filter);
		}
		return config;
	}

	/** Save a configuration without any checks. */
	private ExpireUserDataConfiguration given(String tokenId, Long[] nodeIds, String[] sourceIds) {
		final var config = config(EntityConstants.UNASSIGNED_LONG_ID, nodeIds, sourceIds);
		config.setTokenId(tokenId);
		return configDao.get(configDao.save(config), a.userId());
	}

	private TestToken becomeToken(SecurityPolicy policy) {
		final TestToken token = a.newToken(SecurityTokenType.User, policy);
		token.insert(jdbcTemplate);
		TestActor.token("token", token).become();
		return token;
	}

	private void changeToken(TestToken token, SecurityPolicy policy, SecurityTokenStatus status) {
		final UserAuthToken t = tokenDao.get(token.tokenId());
		t.setPolicy(policy);
		t.setStatus(status);
		tokenDao.save(t);
	}

	private BasicSecurityPolicy.Builder policy(Long... nodeIds) {
		return BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeIds));
	}

	private long datumCount(TestTenant tenant, Long nodeId, String sourceId) {
		final UUID streamId = tenant.stream(nodeId, sourceId).getStreamId();
		return DatumDbUtils.listDatum(jdbcTemplate).stream()
				.filter(d -> streamId.equals(d.getStreamId())).count();
	}

	private long allDatumCount() {
		return DatumDbUtils.listDatum(jdbcTemplate).size();
	}

	/**
	 * Execute a configuration as the job does, and verify that only the datum
	 * of some streams of tenant A are deleted.
	 */
	private void thenDatumDeleted(ExpireUserDataConfiguration config, List<Long> nodeIds,
			List<String> sourceIds) {
		SecurityContextHolder.clearContext();
		final long before = allDatumCount();
		final long expected = (long) nodeIds.size() * sourceIds.size() * DATUM_COUNT;
		a.userActor().become();
		final DatumRecordCounts preview = biz.countExpiredDataForConfiguration(config);
		SecurityContextHolder.clearContext();
		final long deleted = jobBiz.deleteExpiredDataForConfiguration(config);
		// @formatter:off
		then(deleted)
			.as("Datum of the expected streams deleted")
			.isEqualTo(expected)
			;
		then(preview.getDatumTotalCount())
			.as("Preview matches")
			.isEqualTo(expected)
			;
		then(before - allDatumCount())
			.as("No other datum deleted")
			.isEqualTo(expected)
			;
		for ( Long nodeId : nodeIds ) {
			for ( String sourceId : sourceIds ) {
				then(datumCount(a, nodeId, sourceId))
					.as("Datum of node %d source %s deleted", nodeId, sourceId)
					.isZero()
					;
			}
		}
		// @formatter:on
	}

	private void thenNothingDeleted(ExpireUserDataConfiguration config) {
		SecurityContextHolder.clearContext();
		final long before = allDatumCount();
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Execution denied")
			.isThrownBy(() -> jobBiz.deleteExpiredDataForConfiguration(config))
			;
		a.userActor().become();
		then(biz.countExpiredDataForConfiguration(config))
			.as("Preview matches")
			.returns(0L, from(DatumRecordCounts::getDatumTotalCount))
			;
		then(allDatumCount())
			.as("No datum deleted")
			.isEqualTo(before)
			;
		// @formatter:on
	}

	private void thenDenied(String description, Runnable action) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(action::run)
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			;
		// @formatter:on
	}

	@Test
	public void save_restrictedToken_outsidePolicy_denied() {
		// GIVEN
		a.restrictedTokenActor().become();
		final Long[] nodeIds = new Long[] { a.otherPrivateNodeId() };
		final String[] sourceIds = new String[] { sourceId() };

		// THEN
		thenDenied("No filter",
				() -> biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, null, null)));
		thenDenied("No nodes", () -> biz
				.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, null, sourceIds)));
		thenDenied("No sources",
				() -> biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, nodeIds, null)));
		thenDenied("Another node as well",
				() -> biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID,
						new Long[] { a.otherPrivateNodeId(), a.privateNodeId() }, sourceIds)));
		thenDenied("Another source as well",
				() -> biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, nodeIds,
						new String[] { sourceId(), otherSourceId() })));
		thenDenied("A pattern that also matches another source",
				() -> biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, nodeIds,
						new String[] { "/%s/pwr/*".formatted(a.name()) })));
		// @formatter:off
		then(configDao.findConfigurationsForUser(a.userId()))
			.as("Nothing saved")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void save_restrictedToken_withinPolicy() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		final Long id = biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID,
				new Long[] { a.otherPrivateNodeId() }, new String[] { sourceId() }));
		final var saved = biz.configurationForUser(a.userId(), ExpireUserDataConfiguration.class, id);

		// THEN
		// @formatter:off
		then(saved)
			.as("Token saved")
			.returns(a.restrictedUserToken().tokenId(), from(ExpireUserDataConfiguration::getTokenId))
			;
		// @formatter:on
		thenDatumDeleted(saved, List.of(a.otherPrivateNodeId()), List.of(sourceId()));
	}

	@Test
	public void save_sourcePatternWithinPolicy() {
		// GIVEN
		becomeToken(BasicSecurityPolicy.builder().withSourceIds(Set.of("/%s/pwr/**".formatted(a.name())))
				.build());

		// WHEN
		final Long id = biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, null,
				new String[] { "/%s/pwr/*".formatted(a.name()) }));

		// THEN
		thenDatumDeleted(configDao.get(id, a.userId()), a.nodeIds(),
				List.of(sourceId(), otherSourceId()));
	}

	@Test
	public void existing_outsidePolicy_restrictedToken() {
		// GIVEN
		final var other = given(null, new Long[] { a.privateNodeId() }, new String[] { sourceId() });
		final var everything = given(null, null, null);
		final var allowed = given(a.restrictedUserToken().tokenId(),
				new Long[] { a.otherPrivateNodeId() }, new String[] { sourceId() });
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Cannot be replaced by an allowed one",
				() -> biz.saveConfiguration(config(other.getId(), new Long[] { a.otherPrivateNodeId() },
						new String[] { sourceId() })));
		thenDenied("Cannot be deleted", () -> biz.deleteConfiguration(other));
		thenDenied("Cannot be deleted by pretending it is an allowed one",
				() -> biz.deleteConfiguration(config(other.getId(),
						new Long[] { a.otherPrivateNodeId() }, new String[] { sourceId() })));
		thenDenied("Cannot be previewed", () -> biz.countExpiredDataForConfiguration(other));
		thenDenied("Cannot be viewed", () -> biz.configurationForUser(a.userId(),
				ExpireUserDataConfiguration.class, everything.getId()));
		// @formatter:off
		then(biz.configurationsForUser(a.userId(), ExpireUserDataConfiguration.class))
			.as("Only the allowed one listed")
			.containsExactly(allowed)
			;
		then(biz.configurationForUser(a.userId(), ExpireUserDataConfiguration.class, allowed.getId()))
			.as("Allowed one viewed")
			.isEqualTo(allowed)
			;
		// @formatter:on
		biz.deleteConfiguration(allowed);
		// @formatter:off
		then(configDao.findConfigurationsForUser(a.userId()))
			.as("Only the allowed one deleted")
			.containsExactlyInAnyOrder(other, everything)
			;
		// @formatter:on
	}

	@Test
	public void existing_restrictedToken_savedByOthers() {
		// GIVEN
		final Long[] nodeIds = new Long[] { a.otherPrivateNodeId() };
		final String[] sourceIds = new String[] { sourceId() };
		final var byUser = given(null, nodeIds, sourceIds);
		final var byToken = given(a.userToken().tokenId(), nodeIds, sourceIds);
		final TestToken otherToken = a.newToken(SecurityTokenType.User,
				a.restrictedUserToken().policy());
		otherToken.insert(jdbcTemplate);
		final var byOtherRestrictedToken = given(otherToken.tokenId(), nodeIds, sourceIds);
		final var others = List.of(byUser, byToken, byOtherRestrictedToken);
		a.restrictedTokenActor().become();

		// THEN
		for ( var other : others ) {
			thenDenied("Cannot be updated, although it is within the policy",
					() -> biz.saveConfiguration(config(other.getId(), nodeIds, sourceIds)));
			thenDenied("Cannot be deleted", () -> biz.deleteConfiguration(other));
			// @formatter:off
			then(biz.configurationForUser(a.userId(), ExpireUserDataConfiguration.class, other.getId()))
				.as("Can be viewed, as it is within the policy")
				.isEqualTo(other)
				;
			then(configDao.get(other.getId(), a.userId()))
				.as("Not changed")
				.returns(other.getTokenId(), from(ExpireUserDataConfiguration::getTokenId))
				;
			// @formatter:on
		}
		// @formatter:off
		then(biz.configurationsForUser(a.userId(), ExpireUserDataConfiguration.class))
			.as("Can be listed")
			.containsExactlyInAnyOrderElementsOf(others)
			;
		// @formatter:on
	}

	@Test
	public void existing_restrictedToken_own() {
		// GIVEN
		final var own = given(a.restrictedUserToken().tokenId(), new Long[] { a.otherPrivateNodeId() },
				new String[] { sourceId() });
		final var update = config(own.getId(), new Long[] { a.otherPrivateNodeId() },
				new String[] { sourceId() });
		update.setExpireDays(EXPIRE_DAYS + 1);
		a.restrictedTokenActor().become();

		// WHEN
		biz.saveConfiguration(update);

		// THEN
		// @formatter:off
		then(configDao.get(own.getId(), a.userId()))
			.as("Own policy updated")
			.returns(EXPIRE_DAYS + 1, from(ExpireUserDataConfiguration::getExpireDays))
			.as("Token kept")
			.returns(a.restrictedUserToken().tokenId(), from(ExpireUserDataConfiguration::getTokenId))
			;
		// @formatter:on
	}

	@Test
	public void existing_unrestrictedActors() {
		// GIVEN
		final var everything = given(null, null, null);

		for ( TestActor actor : List.of(a.userActor(), a.tokenActor()) ) {
			actor.become();
			// @formatter:off
			then(biz.configurationsForUser(a.userId(), ExpireUserDataConfiguration.class))
				.as("Listed for %s", actor)
				.containsExactly(everything)
				;
			then(biz.configurationForUser(a.userId(), ExpireUserDataConfiguration.class,
					everything.getId()))
				.as("Viewed by %s", actor)
				.isEqualTo(everything)
				;
			// @formatter:on
			biz.saveConfiguration(everything);
			// @formatter:off
			then(configDao.get(everything.getId(), a.userId()))
				.as("Only a token is saved, for %s", actor)
				.returns(actor == a.tokenActor() ? a.userToken().tokenId() : null,
						from(ExpireUserDataConfiguration::getTokenId))
				;
			// @formatter:on
		}
	}

	@Test
	public void execute_noToken_notRestricted() {
		// saved in the SolarUser UI, for example
		thenDatumDeleted(given(null, null, null), a.nodeIds(), a.sourceIds());
	}

	@Test
	public void execute_unrestrictedToken_notRestricted() {
		thenDatumDeleted(given(a.userToken().tokenId(), null, null), a.nodeIds(), a.sourceIds());
	}

	@Test
	public void execute_tokenPolicyChanged_nodes() {
		// GIVEN
		final TestToken token = becomeToken(policy(a.privateNodeId(), a.otherPrivateNodeId()).build());
		final Long id = biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID,
				new Long[] { a.privateNodeId(), a.otherPrivateNodeId() }, null));

		// WHEN
		changeToken(token, policy(a.otherPrivateNodeId()).build(), SecurityTokenStatus.Active);

		// THEN
		thenDatumDeleted(configDao.get(id, a.userId()), List.of(a.otherPrivateNodeId()), a.sourceIds());
	}

	@Test
	public void execute_tokenPolicyAdded() {
		// GIVEN
		final TestToken token = becomeToken(null);
		final Long id = biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, null, null));

		// WHEN
		changeToken(
				token, policy(a.otherPrivateNodeId())
						.withSourceIds(Set.of("/%s/pwr/*".formatted(a.name()))).build(),
				SecurityTokenStatus.Active);

		// THEN
		thenDatumDeleted(configDao.get(id, a.userId()), List.of(a.otherPrivateNodeId()),
				List.of(sourceId(), otherSourceId()));
	}

	@Test
	public void execute_tokenPolicyWidened_onlyFilterApplies() {
		// GIVEN
		final TestToken token = becomeToken(policy(a.otherPrivateNodeId()).build());
		final Long id = biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID,
				new Long[] { a.otherPrivateNodeId() }, new String[] { sourceId() }));

		// WHEN
		changeToken(token, null, SecurityTokenStatus.Active);

		// THEN
		thenDatumDeleted(configDao.get(id, a.userId()), List.of(a.otherPrivateNodeId()),
				List.of(sourceId()));
	}

	@Test
	public void execute_tokenPolicyChanged_nothingAllowed() {
		// GIVEN
		final TestToken token = becomeToken(policy(a.privateNodeId()).build());
		final Long id = biz.saveConfiguration(
				config(EntityConstants.UNASSIGNED_LONG_ID, new Long[] { a.privateNodeId() }, null));

		// WHEN
		changeToken(token, policy(a.otherPrivateNodeId()).build(), SecurityTokenStatus.Active);

		// THEN
		thenNothingDeleted(configDao.get(id, a.userId()));
	}

	@Test
	public void execute_tokenDisabled() {
		// GIVEN
		final TestToken token = becomeToken(null);
		final Long id = biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, null, null));

		// WHEN
		changeToken(token, null, SecurityTokenStatus.Disabled);

		// THEN
		thenNothingDeleted(configDao.get(id, a.userId()));
	}

	@Test
	public void deleteToken_inUse() {
		// GIVEN
		final TestToken token = becomeToken(null);
		biz.saveConfiguration(config(EntityConstants.UNASSIGNED_LONG_ID, null, null));

		// THEN
		// @formatter:off
		thenExceptionOfType(DataIntegrityViolationException.class)
			.as("Token of a policy can not be deleted, as the policy would delete nothing without it")
			.isThrownBy(() -> tokenDao.delete(tokenDao.get(token.tokenId())))
			;
		// @formatter:on
	}

	@Test
	public void execute_emptyNodeList_matchesNothing() {
		// GIVEN
		final var config = given(a.restrictedUserToken().tokenId(), new Long[0], null);

		// THEN
		thenDatumDeleted(config, List.of(), List.of());
	}

}
