/* ========================================================================
 * Copyright 2018 SolarNetwork Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *     http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * ========================================================================
 */

package net.solarnetwork.flux.vernemq.webhook.service.impl.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.flux.vernemq.webhook.service.impl.SnTokenDetails;
import net.solarnetwork.flux.vernemq.webhook.service.impl.SnTokenDetailsRowMapper;
import net.solarnetwork.flux.vernemq.webhook.test.TestSupport;
import tools.jackson.core.JacksonException;

/**
 * Test cases for the {@link SnTokenDetailsRowMapper} class.
 * 
 * @author matt
 * @version 2.1
 */
@ExtendWith(MockitoExtension.class)
public class SnTokenDetailsRowMapperTests extends TestSupport {

	@Mock
	private ResultSet resultSet;

	@Test
	public void rowWithoutPolicy() throws SQLException {
		// given
		final Long userId = (long) (Math.random() * Double.MAX_VALUE);
		given(resultSet.getLong(SnTokenDetailsRowMapper.DEFAULT_USER_ID_COL)).willReturn(userId);

		final String tokenType = "ReadNodeData";
		given(resultSet.getString(SnTokenDetailsRowMapper.DEFAULT_TOKEN_TYPE_COL)).willReturn(tokenType);

		given(resultSet.getString(SnTokenDetailsRowMapper.DEFAULT_POLICY_COL)).willReturn(null);

		final String tokenId = UUID.randomUUID().toString();

		// when
		SnTokenDetails result = new SnTokenDetailsRowMapper(tokenId).mapRow(resultSet, 1);

		// then
		assertThat("Token ID", result.getTokenId(), equalTo(tokenId));
		assertThat("User ID", result.getUserId(), equalTo(userId));
		assertThat("Token type", result.getTokenType(), equalTo(tokenType));
		assertThat("Policy", result.getPolicy(), nullValue());
	}

	@Test
	public void rowWithPolicy() throws SQLException {
		// given
		final Long userId = (long) (Math.random() * Double.MAX_VALUE);
		given(resultSet.getLong(SnTokenDetailsRowMapper.DEFAULT_USER_ID_COL)).willReturn(userId);

		final String tokenType = "ReadNodeData";
		given(resultSet.getString(SnTokenDetailsRowMapper.DEFAULT_TOKEN_TYPE_COL)).willReturn(tokenType);

		given(resultSet.getString(SnTokenDetailsRowMapper.DEFAULT_POLICY_COL))
				.willReturn(classResourceAsString("security-policy-01.json", StandardCharsets.UTF_8));

		final String tokenId = UUID.randomUUID().toString();

		// when
		SnTokenDetails result = new SnTokenDetailsRowMapper(tokenId).mapRow(resultSet, 1);

		// THEN
	// @formatter:off
    then(result)
      .isNotNull()
      .returns(tokenId, from(SnTokenDetails::getTokenId))
      .returns(userId, from(SnTokenDetails::getUserId))
      .returns(tokenType, from(SnTokenDetails::getTokenType))
      .extracting(SnTokenDetails::getPolicy, type(SecurityPolicy.class))
      .returns(Set.of(1L, 2L, 3L), from(SecurityPolicy::getNodeIds))
      .returns(Set.of("one", "two", "three"), from(SecurityPolicy::getSourceIds))
      .returns(Aggregation.Month, from(SecurityPolicy::getMinAggregation))
      .returns(Instant.ofEpochMilli(1544388330000L), from(SecurityPolicy::getNotAfter))
      ;
    // @formatter:on
	}

	@Test
	public void rowWithJsonNullPolicy() throws SQLException {
		// GIVEN
		given(resultSet.getString(SnTokenDetailsRowMapper.DEFAULT_TOKEN_TYPE_COL))
				.willReturn("ReadNodeData");
		given(resultSet.getString(SnTokenDetailsRowMapper.DEFAULT_POLICY_COL)).willReturn("null");

		// WHEN
		final SnTokenDetails result = new SnTokenDetailsRowMapper("token").mapRow(resultSet, 1);

		// THEN
		then(result.getPolicy()).as("JSON null is the same as no policy").isNull();
	}

	@ParameterizedTest
	@ValueSource(strings = { "[]", "\"x\"", "5", "{\"nodeIds\":[2]" })
	public void rowWithUnreadablePolicy(String policyJson) throws SQLException {
		// GIVEN
		given(resultSet.getString(SnTokenDetailsRowMapper.DEFAULT_TOKEN_TYPE_COL))
				.willReturn("ReadNodeData");
		given(resultSet.getString(SnTokenDetailsRowMapper.DEFAULT_POLICY_COL)).willReturn(policyJson);

		// THEN
		// @formatter:off
		thenThrownBy(() -> new SnTokenDetailsRowMapper("token").mapRow(resultSet, 1))
			.as("Policy that can not be read is an error")
			.isInstanceOf(JacksonException.class)
			;
		// @formatter:on
	}

}
