/* ==================================================================
 * UserEventControllerWebTests.java - 23/09/2026 9:58:41 am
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

package net.solarnetwork.central.reg.web.api.v1.test;

import static net.solarnetwork.central.security.SecurityTokenStatus.Active;
import static net.solarnetwork.central.security.SecurityTokenType.User;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static net.solarnetwork.security.AuthorizationUtils.AUTHORIZATION_DATE_HEADER_FORMATTER;
import static net.solarnetwork.security.AuthorizationUtils.SN_DATE_HEADER;
import static org.assertj.core.api.BDDAssertions.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.common.dao.jdbc.JdbcUserEventDao;
import net.solarnetwork.central.domain.UserEvent;
import net.solarnetwork.central.reg.web.api.v1.UserEventController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.security.Snws2AuthorizationBuilder;
import net.solarnetwork.util.TimeBasedV7UuidGenerator;
import net.solarnetwork.util.UuidUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Web API level integration tests for the {@link UserEventController} class.
 *
 * <p>
 * Events have unstructured data, so a security policy cannot be applied to
 * them: only tokens with an unrestricted policy can query them.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
@SpringBootTest
@AutoConfigureMockMvc
public class UserEventControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String EVENTS_PATH = "/api/v1/sec/user/events";

	private static final String START_DATE = "2026-01-01T00:00:00Z";
	private static final String END_DATE = "2026-01-02T00:00:00Z";

	@Autowired
	private MockMvc mvc;

	private Long userId;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		setupTestUser(userId, randomString() + "@localhost");
	}

	private ResultActions performSigned(String tokenId, String tokenSecret) throws Exception {
		return performSigned(tokenId, tokenSecret, MediaType.APPLICATION_JSON_VALUE);
	}

	private ResultActions performSigned(String tokenId, String tokenSecret, @Nullable String accept)
			throws Exception {
		return performSigned(tokenId, tokenSecret, accept,
				Map.of("startDate", START_DATE, "endDate", END_DATE));
	}

	private ResultActions performSigned(String tokenId, String tokenSecret, @Nullable String accept,
			Map<String, String> params) throws Exception {
		final Instant now = Instant.now();

		// @formatter:off
		final Snws2AuthorizationBuilder auth = new Snws2AuthorizationBuilder(tokenId)
				.method(HttpMethod.GET.name())
				.host("localhost")
				.path(EVENTS_PATH)
				.queryParams(params)
				.useSnDate(true).date(now)
				.saveSigningKey(tokenSecret);

		final MockHttpServletRequestBuilder request = get(EVENTS_PATH)
				.header(HttpHeaders.AUTHORIZATION, auth.build())
				.header(SN_DATE_HEADER, AUTHORIZATION_DATE_HEADER_FORMATTER.format(now))
				;
		// @formatter:on
		params.forEach(request::param);
		if ( accept != null ) {
			request.header(HttpHeaders.ACCEPT, accept);
		}
		return mvc.perform(request);
	}

	@Test
	public void listEvents_asUnrestrictedToken() throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);

		// THEN
		performSigned(tokenId, tokenSecret).andExpect(status().isOk());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			# accept                 | response
			application/json         | application/json
			application/cbor         | application/cbor
			*/*                      | application/json
			application/cbor, */*    | application/cbor
			                         | application/json
			""")
	public void listEvents_format(@Nullable String accept, String mediaType) throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);
		final ObjectMapper mapper = (mediaType.equals(MediaType.APPLICATION_CBOR_VALUE)
				? CborUtils.CBOR_OBJECT_MAPPER
				: JsonUtils.JSON_OBJECT_MAPPER);

		// WHEN
		// @formatter:off
		final byte[] result = performSigned(tokenId, tokenSecret, accept)
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(mediaType))
			.andReturn().getResponse().getContentAsByteArray()
			;

		// THEN
		then(mapper.readTree(result).path("success").booleanValue())
			.as("Success returned")
			.isTrue()
			;
		// @formatter:on
	}

	/**
	 * Insert an event for each hour of the test date range, starting from
	 * {@link #START_DATE}.
	 *
	 * @param events
	 *        the event tags, message, and JSON data
	 * @return the event IDs
	 */
	private List<UUID> insertEvents(Object[]... events) {
		final List<UUID> result = new ArrayList<>(events.length);
		final Instant start = Instant.parse(START_DATE);
		for ( Object[] event : events ) {
			final Clock clock = Clock.fixed(start.plus(result.size(), ChronoUnit.HOURS), ZoneOffset.UTC);
			final UUID id = new TimeBasedV7UuidGenerator(new SecureRandom(), clock,
					UuidUtils.V7_MICRO_COUNT_PRECISION).generate();
			new JdbcUserEventDao(jdbcTemplate).persist(new UserEvent(userId, id, (String[]) event[0],
					(String) event[1], (String) event[2]));
			result.add(id);
		}
		return result;
	}

	private JsonNode listEvents(Map<String, String> params) throws Exception {
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);
		final Map<String, String> p = new LinkedHashMap<>(params);
		p.putIfAbsent("startDate", START_DATE);
		p.putIfAbsent("endDate", END_DATE);
		// @formatter:off
		return JsonUtils.JSON_OBJECT_MAPPER.readTree(
				performSigned(tokenId, tokenSecret, MediaType.APPLICATION_JSON_VALUE, p)
					.andExpect(status().isOk())
					.andReturn().getResponse().getContentAsByteArray());
		// @formatter:on
	}

	private static String[] tags(String... tags) {
		return tags;
	}

	@Test
	public void listEvents() throws Exception {
		// GIVEN
		final List<UUID> ids = insertEvents(
				new Object[] { tags("a", "b"), "Hi", "{\"foo\":{\"bar\":1}}" },
				new Object[] { tags("c"), null, null });

		// WHEN
		final JsonNode result = listEvents(Map.of());

		// THEN
		// @formatter:off
		then(result)
			.as("All events in order of their creation, without the properties that have no value")
			.isEqualTo(JsonUtils.JSON_OBJECT_MAPPER.readTree("""
				{
					"success": true,
					"data": [
						{
							"userId": %1$d,
							"created": "2026-01-01 00:00:00Z",
							"eventId": "%2$s",
							"tags": ["a", "b"],
							"message": "Hi",
							"data": {"foo": {"bar": 1}}
						},
						{
							"userId": %1$d,
							"created": "2026-01-01 01:00:00Z",
							"eventId": "%3$s",
							"tags": ["c"]
						}
					]
				}
				""".formatted(userId, ids.get(0), ids.get(1))))
			;
		// @formatter:on
	}

	@Test
	public void listEvents_none() throws Exception {
		// WHEN
		final JsonNode result = listEvents(Map.of());

		// THEN
		// @formatter:off
		then(result)
			.as("Data left out when no event matches")
			.isEqualTo(JsonUtils.JSON_OBJECT_MAPPER.readTree("{\"success\":true}"))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			# parameters                               | indexes of the matching events
			startDate=2026-01-01T01:00:00Z             | 1,2,3
			startDate=2026-01-01 01:00:00.001Z         | 2,3
			endDate=2026-01-01T03:00                   | 0,1,2
			max=2                                      | 0,1
			max=2;offset=2                             | 2,3
			tag=a                                      | 0,1
			tags=b,a                                   | 1
			tag=a;tags=c                               | 2
			searchFilter=(n>1)                         | 1,2
			searchFilter=(n=2)                         | 1
			searchFilter=(n="2")                       | 3
			searchFilter=(o.k=x)                       | 0
			searchFilter=(&(n>1)(!(s~=^fo)))           | 2
			""")
	public void listEvents_criteria(String params, String expected) throws Exception {
		// GIVEN
		// @formatter:off
		final List<UUID> ids = insertEvents(
				new Object[] { tags("a"), null, "{\"n\":1,\"o\":{\"k\":\"x\"}}" },
				new Object[] { tags("a", "b"), null, "{\"n\":2,\"s\":\"foo\"}" },
				new Object[] { tags("c"), null, "{\"n\":3,\"s\":\"bar\"}" },
				new Object[] { tags("d"), null, "{\"n\":\"2\"}" });
		// @formatter:on
		final Map<String, String> criteria = new LinkedHashMap<>();
		for ( String param : params.split(";") ) {
			final int idx = param.indexOf('=');
			criteria.put(param.substring(0, idx), param.substring(idx + 1));
		}

		// WHEN
		final JsonNode result = listEvents(criteria);

		// THEN
		// @formatter:off
		then(result.path("data").valueStream()
				.map(e -> ids.indexOf(UUID.fromString(e.path("eventId").asString()))).toList())
			.as("Events that match the criteria")
			.isEqualTo(Stream.of(expected.split(",")).map(Integer::valueOf).toList())
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(
			strings = { MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_CBOR_VALUE, "text/csv" })
	public void listEvents_queryFails(String accept) throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);
		insertEvents(new Object[] { tags("a"), null, "{\"s\":\"foo\"}" });

		// a regular expression the database does not accept
		final Map<String, String> params = Map.of("startDate", START_DATE, "endDate", END_DATE,
				"searchFilter", "(s~=[)");

		// THEN
		performSigned(tokenId, tokenSecret, accept, params).andExpect(status().isUnprocessableContent());
	}

	@ParameterizedTest
	@ValueSource(strings = { "startDate", "endDate" })
	public void listEvents_dateRangeRequired(String param) throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);

		// WHEN
		// @formatter:off
		final byte[] result = performSigned(tokenId, tokenSecret, MediaType.APPLICATION_JSON_VALUE,
					Map.of(param, START_DATE))
			.andExpect(status().isUnprocessableContent())
			.andReturn().getResponse().getContentAsByteArray()
			;

		// THEN
		then(JsonUtils.JSON_OBJECT_MAPPER.readTree(result).path("message").asString())
			.as("Message says what is missing")
			.isEqualTo("A date range is required.")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(
			strings = { MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_CBOR_VALUE, "text/csv" })
	public void listEvents_asRestrictedToken_denied(String accept) throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, getJSONString(
				BasicSecurityPolicy.builder().withNodeIds(Set.of(randomLong())).build(), null));

		// THEN
		performSigned(tokenId, tokenSecret, accept).andExpect(status().isForbidden());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`',
			textBlock = """
					# filter             | message
					cp=1234ZY            | The filter is not valid at character 1: a condition must be in parentheses, with a name, an operator, and a value, such as (name=value).
					(                    | The filter is not valid: a closing parenthesis is missing at the end. An & in the filter must be encoded as %26 in a URL.
					(name~=\\(x\\))       | The filter is not valid at character 9: a name or value can not contain parentheses.
					(&)                  | The filter is not valid at character 3: a group must have at least one condition, such as (&(name=value)).
					(a=1)(b=2)           | The filter is not valid at character 6: there is more after its end. Combine conditions in a group, such as (&(a=1)(b=2)).
					""")
	public void listEvents_invalidSearchFilter(String filter, String message) throws Exception {
		// GIVEN
		final String tokenId = randomString(20);
		final String tokenSecret = randomString();
		insertSecurityToken(jdbcTemplate, tokenId, tokenSecret, userId, Active, User, null);
		insertEvents(new Object[] { tags("a"), null, "{\"cp\":\"foo\"}" });

		// WHEN
		// @formatter:off
		final byte[] result = performSigned(tokenId, tokenSecret, MediaType.APPLICATION_JSON_VALUE,
					Map.of("startDate", START_DATE, "endDate", END_DATE, "searchFilter", filter))
			.andExpect(status().isUnprocessableContent())
			.andReturn().getResponse().getContentAsByteArray()
			;

		// THEN
		then(JsonUtils.JSON_OBJECT_MAPPER.readTree(result).path("message").asString())
			.as("Message says what is wrong")
			.isEqualTo(message)
			;
		// @formatter:on
	}

}
