/* ==================================================================
 * JdbcSecurityTokenDaoTests.java - 30/12/2026 6:10:00 pm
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

package net.solarnetwork.central.common.dao.jdbc.test;

import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.common.dao.jdbc.JdbcSecurityTokenDao;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Test cases for the {@link JdbcSecurityTokenDao} class.
 *
 * @author matt
 * @version 1.0
 */
public class JdbcSecurityTokenDaoTests extends AbstractJUnit5JdbcDaoTestSupport {

	private Long userId;
	private String tokenId;
	private JdbcSecurityTokenDao dao;

	@BeforeEach
	public void setup() {
		userId = CommonDbTestUtils.insertUser(jdbcTemplate);
		tokenId = randomString(20);
		dao = new JdbcSecurityTokenDao(jdbcTemplate);
	}

	private void insertToken(SecurityTokenStatus status, SecurityPolicy policy) {
		insertSecurityToken(jdbcTemplate, tokenId, randomString(), userId, status,
				SecurityTokenType.User, JsonUtils.getJSONString(policy, null));
	}

	@Test
	public void activeToken() {
		// GIVEN
		final var policy = BasicSecurityPolicy.builder().withNodeIds(Set.of(1L, 2L))
				.withSourceIds(Set.of("/a/**")).build();
		insertToken(SecurityTokenStatus.Active, policy);

		// WHEN
		final SecurityToken result = dao.securityTokenForId(tokenId);

		// THEN
		// @formatter:off
		then(result)
			.as("Token found")
			.isNotNull()
			.as("Token ID provided")
			.returns(tokenId, from(SecurityToken::getToken))
			.as("Token type provided")
			.returns(SecurityTokenType.User, from(SecurityToken::getTokenType))
			.as("User ID provided")
			.returns(userId, from(SecurityToken::getUserId))
			.extracting(SecurityToken::getPolicy)
			.as("Policy provided")
			.returns(policy.getNodeIds(), from(SecurityPolicy::getNodeIds))
			.returns(policy.getSourceIds(), from(SecurityPolicy::getSourceIds))
			;
		// @formatter:on
	}

	@Test
	public void noPolicy() {
		// GIVEN
		insertToken(SecurityTokenStatus.Active, null);

		// THEN
		// @formatter:off
		then(dao.securityTokenForId(tokenId))
			.as("Token without a policy found")
			.isNotNull()
			.returns(null, from(SecurityToken::getPolicy))
			;
		// @formatter:on
	}

	@Test
	public void disabledToken() {
		// GIVEN
		insertToken(SecurityTokenStatus.Disabled, null);

		// THEN
		then(dao.securityTokenForId(tokenId)).as("Disabled token not provided").isNull();
	}

	@Test
	public void unknownToken() {
		then(dao.securityTokenForId(tokenId)).as("Unknown token not provided").isNull();
	}

}
