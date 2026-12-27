/* ==================================================================
 * DaoUserExpireBiz_TokenTests.java - 27/12/2026 2:40:00 pm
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

package net.solarnetwork.central.user.datum.expire.biz.dao.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.domain.EntityConstants;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.dao.UserAuthTokenDao;
import net.solarnetwork.central.user.datum.expire.biz.dao.DaoUserExpireBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.domain.UserAuthToken;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Test cases for how the {@link DaoUserExpireBiz} class uses the security token
 * a configuration was saved with.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserExpireBiz_TokenTests {

	private static final Long NODE_ID = 1L;
	private static final Long NON_POLICY_NODE_ID = 2L;

	@Mock
	private ExpireUserDataConfigurationDao dataConfigDao;

	@Mock
	private UserAuthTokenDao tokenDao;

	@Captor
	private ArgumentCaptor<ExpireUserDataConfiguration> configCaptor;

	private final Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);

	private Long userId;
	private String tokenId;
	private DaoUserExpireBiz biz;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		tokenId = randomString();
		biz = new DaoUserExpireBiz(Clock.fixed(now, ZoneOffset.UTC), dataConfigDao, tokenDao);
	}

	@AfterEach
	public void teardown() {
		SecurityContextHolder.clearContext();
	}

	private ExpireUserDataConfiguration config(Long id, String tokenId, Long... nodeIds) {
		final var config = new ExpireUserDataConfiguration(id, userId, now, randomString(),
				randomString());
		final var filter = new DatumFilterCommand();
		if ( nodeIds.length > 0 ) {
			filter.setNodeIds(nodeIds);
		}
		config.setFilter(filter);
		config.setTokenId(tokenId);
		return config;
	}

	private UserAuthToken token(SecurityPolicy policy) {
		final var token = new UserAuthToken(tokenId, userId, randomString(), SecurityTokenType.User);
		token.setPolicy(policy);
		return token;
	}

	private static BasicSecurityPolicy.Builder nodePolicy() {
		return BasicSecurityPolicy.builder().withNodeIds(Set.of(NODE_ID));
	}

	/** Reasons a token can not be used any more. */
	public enum InvalidToken {
		Deleted,
		Disabled,
		Expired,
		OtherUser,
		InvalidPolicy,
	}

	private UserAuthToken token(InvalidToken reason) {
		return switch (reason) {
			case Deleted -> null;

			case Disabled -> {
				final var token = token(nodePolicy().build());
				token.setStatus(SecurityTokenStatus.Disabled);
				yield token;
			}

			case Expired -> token(nodePolicy().withNotAfter(now.minusMillis(1)).build());

			case OtherUser -> new UserAuthToken(tokenId, randomLong(), randomString(),
					SecurityTokenType.User);

			case InvalidPolicy -> {
				final var token = token((SecurityPolicy) null);
				token.setPolicyJson("not JSON");
				yield token;
			}
		};
	}

	@Test
	public void save_withToken() {
		// GIVEN
		final var config = config(EntityConstants.UNASSIGNED_LONG_ID, null);
		SecurityUtils.becomeToken(tokenId, SecurityTokenType.User, userId, null);

		// WHEN
		biz.saveConfiguration(config);

		// THEN
		then(dataConfigDao).should().save(configCaptor.capture());
		// @formatter:off
		and.then(configCaptor.getValue())
			.as("Active token saved")
			.returns(tokenId, from(ExpireUserDataConfiguration::getTokenId))
			;
		// @formatter:on
	}

	@Test
	public void update_withoutToken() {
		// GIVEN
		// saved by a token before, and now in the SolarUser UI
		final var config = config(randomLong(), tokenId);
		given(dataConfigDao.get(config.getId(), userId)).willReturn(config);

		// WHEN
		biz.saveConfiguration(config);

		// THEN
		then(dataConfigDao).should().save(configCaptor.capture());
		// @formatter:off
		and.then(configCaptor.getValue())
			.as("Not associated with the previous token any more")
			.returns(null, from(ExpireUserDataConfiguration::getTokenId))
			;
		// @formatter:on
	}

	@Test
	public void delete_withoutToken() {
		// GIVEN
		final var config = config(randomLong(), null);
		final long count = randomLong();
		given(dataConfigDao.deleteExpiredDataForConfiguration(same(config))).willReturn(count);

		// WHEN
		final long result = biz.deleteExpiredDataForConfiguration(config);

		// THEN
		verifyNoInteractions(tokenDao);
		and.then(result).as("Applied without any restriction").isEqualTo(count);
	}

	@Test
	public void delete_tokenWithoutPolicy() {
		// GIVEN
		final var config = config(randomLong(), tokenId);
		given(tokenDao.get(tokenId)).willReturn(token((SecurityPolicy) null));
		final long count = randomLong();
		given(dataConfigDao.deleteExpiredDataForConfiguration(same(config))).willReturn(count);

		// WHEN
		final long result = biz.deleteExpiredDataForConfiguration(config);

		// THEN
		and.then(result).as("Applied without any restriction").isEqualTo(count);
	}

	@Test
	public void delete_restricted() {
		// GIVEN
		final var config = config(randomLong(), tokenId, NODE_ID, NON_POLICY_NODE_ID);
		given(tokenDao.get(tokenId)).willReturn(token(nodePolicy().withNotAfter(now).build()));
		final long count = randomLong();
		given(dataConfigDao.deleteExpiredDataForConfiguration(any())).willReturn(count);

		// WHEN
		final long result = biz.deleteExpiredDataForConfiguration(config);

		// THEN
		then(dataConfigDao).should().deleteExpiredDataForConfiguration(configCaptor.capture());
		// @formatter:off
		and.then(configCaptor.getValue().getFilter().getNodeIds())
			.as("Restricted to the nodes the token allows now")
			.containsExactly(NODE_ID)
			;
		and.then(result).as("Delete count returned").isEqualTo(count);
		// @formatter:on
	}

	@Test
	public void count_restricted() {
		// GIVEN
		final var config = config(randomLong(), tokenId, NODE_ID, NON_POLICY_NODE_ID);
		given(tokenDao.get(tokenId)).willReturn(token(nodePolicy().build()));
		final var counts = new DatumRecordCounts();
		given(dataConfigDao.countExpiredDataForConfiguration(any())).willReturn(counts);

		// WHEN
		final DatumRecordCounts result = biz.countExpiredDataForConfiguration(config);

		// THEN
		then(dataConfigDao).should().countExpiredDataForConfiguration(configCaptor.capture());
		// @formatter:off
		and.then(configCaptor.getValue().getFilter().getNodeIds())
			.as("Restricted to the nodes the token allows now")
			.containsExactly(NODE_ID)
			;
		and.then(result).as("Counts returned").isSameAs(counts);
		// @formatter:on
	}

	@Test
	public void nothingAllowed() {
		// GIVEN
		final var config = config(randomLong(), tokenId, NON_POLICY_NODE_ID);
		given(tokenDao.get(tokenId)).willReturn(token(nodePolicy().build()));

		// THEN
		thenNothingDeletedOrCounted(config);
	}

	@ParameterizedTest
	@EnumSource(InvalidToken.class)
	public void invalidToken(InvalidToken reason) {
		// GIVEN
		final var config = config(randomLong(), tokenId, NODE_ID);
		given(tokenDao.get(tokenId)).willReturn(token(reason));

		// THEN
		thenNothingDeletedOrCounted(config);
	}

	private void thenNothingDeletedOrCounted(ExpireUserDataConfiguration config) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Delete denied")
			.isThrownBy(() -> biz.deleteExpiredDataForConfiguration(config))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			;
		and.then(biz.countExpiredDataForConfiguration(config))
			.as("Preview matches the delete, so counts nothing")
			.returns(0L, from(DatumRecordCounts::getDatumTotalCount))
			.returns(0L, from(DatumRecordCounts::getDatumCount))
			.returns(now, from(DatumRecordCounts::getDate))
			;
		// @formatter:on
		then(dataConfigDao).should(never()).deleteExpiredDataForConfiguration(any());
		then(dataConfigDao).should(never()).countExpiredDataForConfiguration(any());
	}

}
