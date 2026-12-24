/* ==================================================================
 * ActorDetailsRowMapperTests.java - 24/12/2026 3:20:31 pm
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

package net.solarnetwork.flux.vernemq.webhook.service.impl.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.mockito.BDDMockito.given;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.flux.vernemq.webhook.domain.Actor;
import net.solarnetwork.flux.vernemq.webhook.domain.ActorType;
import net.solarnetwork.flux.vernemq.webhook.service.impl.ActorDetailsRowMapper;
import tools.jackson.core.JacksonException;

/**
 * Test cases for the {@link ActorDetailsRowMapper} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class ActorDetailsRowMapperTests {

	@Mock
	private ResultSet resultSet;

	@Mock
	private Array nodeIds;

	@Test
	public void rowWithPolicy() throws SQLException {
		// GIVEN
		given(resultSet.getLong(ActorDetailsRowMapper.DEFAULT_USER_ID_COL)).willReturn(1L);
		given(resultSet.getString(ActorDetailsRowMapper.DEFAULT_TOKEN_TYPE_COL)).willReturn("User");
		given(resultSet.getString(ActorDetailsRowMapper.DEFAULT_POLICY_COL))
				.willReturn("{\"nodeIds\":[2]}");
		given(resultSet.getArray(ActorDetailsRowMapper.DEFAULT_NODE_IDS_COL)).willReturn(nodeIds);
		given(nodeIds.getArray()).willReturn(new Long[] { 2L, 3L });

		// WHEN
		final Actor result = new ActorDetailsRowMapper("token").mapRow(resultSet, 1);

		// THEN
		// @formatter:off
		then(result)
			.as("Token ID provided")
			.returns("token", from(Actor::getTokenId))
			.as("User ID provided")
			.returns(1L, from(Actor::getUserId))
			.as("Token type provided")
			.returns(ActorType.UserToken, from(Actor::getActorType))
			.as("Policy node IDs restrict the allowed nodes")
			.returns(Set.of(2L), from(Actor::getAllowedNodeIds))
			;
		// @formatter:on
	}

	@Test
	public void rowWithJsonNullPolicy() throws SQLException {
		// GIVEN
		given(resultSet.getString(ActorDetailsRowMapper.DEFAULT_TOKEN_TYPE_COL)).willReturn("User");
		given(resultSet.getString(ActorDetailsRowMapper.DEFAULT_POLICY_COL)).willReturn("null");

		// WHEN
		final Actor result = new ActorDetailsRowMapper("token").mapRow(resultSet, 1);

		// THEN
		then(result.getPolicy()).as("JSON null is the same as no policy").isNull();
	}

	@ParameterizedTest
	@ValueSource(strings = { "[]", "\"x\"", "5", "{\"nodeIds\":[2]" })
	public void rowWithUnreadablePolicy(String policyJson) throws SQLException {
		// GIVEN
		given(resultSet.getString(ActorDetailsRowMapper.DEFAULT_TOKEN_TYPE_COL)).willReturn("User");
		given(resultSet.getString(ActorDetailsRowMapper.DEFAULT_POLICY_COL)).willReturn(policyJson);

		// THEN
		// @formatter:off
		thenThrownBy(() -> new ActorDetailsRowMapper("token").mapRow(resultSet, 1))
			.as("Policy that can not be read is an error")
			.isInstanceOf(JacksonException.class)
			;
		// @formatter:on
	}

}
