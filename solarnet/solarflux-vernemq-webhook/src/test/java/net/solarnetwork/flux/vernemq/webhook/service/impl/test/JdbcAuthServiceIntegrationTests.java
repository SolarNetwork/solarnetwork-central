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

import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import javax.cache.Cache;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.flux.vernemq.webhook.domain.Actor;
import net.solarnetwork.flux.vernemq.webhook.domain.Qos;
import net.solarnetwork.flux.vernemq.webhook.domain.Response;
import net.solarnetwork.flux.vernemq.webhook.domain.ResponseStatus;
import net.solarnetwork.flux.vernemq.webhook.domain.TopicSettings;
import net.solarnetwork.flux.vernemq.webhook.domain.TopicSubscriptionSetting;
import net.solarnetwork.flux.vernemq.webhook.domain.v311.PublishRequest;
import net.solarnetwork.flux.vernemq.webhook.domain.v311.RegisterModifiers;
import net.solarnetwork.flux.vernemq.webhook.domain.v311.RegisterRequest;
import net.solarnetwork.flux.vernemq.webhook.domain.v311.SubscribeRequest;
import net.solarnetwork.flux.vernemq.webhook.service.impl.JdbcAuthService;
import net.solarnetwork.flux.vernemq.webhook.service.impl.SimpleAuthorizationEvaluator;
import net.solarnetwork.flux.vernemq.webhook.test.DbUtils;
import net.solarnetwork.flux.vernemq.webhook.test.TestSupport;

/**
 * JDBC integration tests.
 * 
 * @author matt
 * @version 2.1
 */
@SpringJUnitConfig
@JdbcTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
public class JdbcAuthServiceIntegrationTests extends TestSupport {

	@Autowired
	protected DataSource dataSource;

	protected JdbcOperations jdbcOps;
	protected JdbcAuthService authService;

	@BeforeEach
	public void setup() {
		jdbcOps = new JdbcTemplate(dataSource);
		authService = new JdbcAuthService(jdbcOps, new SimpleAuthorizationEvaluator());
		authService.setMaxDateSkew(-1L);
	}

	private static final String password(long date, String signature) {
		return String.format("%s=%d,%s=%s", JdbcAuthService.DATE_PASSWORD_TOKEN, date,
				JdbcAuthService.SIGNATURE_PASSWORD_TOKEN, signature);
	}

	@Test
	public void authenticateOk() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		final String tokenSecret = "foobar";
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, null);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		RegisterRequest req = RegisterRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.build();

		// when
		Response r = authService.authenticateRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.OK));
		assertThat("No modifiers", r.getModifiers(), nullValue());
	}

	@Test
	public void authenticateOkMissingCleanSessionForced() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		final String tokenSecret = "foobar";
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, null);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		RegisterRequest req = RegisterRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.build();

		authService.setForceCleanSession(true);

		// when
		Response r = authService.authenticateRequest(req);

		// THEN
	// @formatter:off
    then(r)
      .as("Result provided")
      .returns(ResponseStatus.OK, from(Response::getStatus))
      .extracting(Response::getModifiers, type(RegisterModifiers.class))
      .returns(true, from(RegisterModifiers::getCleanSession))
      ;
    // @formatter:on
	}

	@Test
	public void authenticateOkExplicitCleanSessionForced() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		final String tokenSecret = "foobar";
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, null);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		RegisterRequest req = RegisterRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.withCleanSession(false).build();

		authService.setForceCleanSession(true);

		// when
		Response r = authService.authenticateRequest(req);

		// THEN
	// @formatter:off
    then(r)
      .as("Result provided")
      .returns(ResponseStatus.OK, from(Response::getStatus))
      .extracting(Response::getModifiers, type(RegisterModifiers.class))
      .returns(true, from(RegisterModifiers::getCleanSession))
      ;
    // @formatter:on
	}

	@Test
	public void authenticateOkExplicitCleanSessionOk() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		final String tokenSecret = "foobar";
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, null);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		RegisterRequest req = RegisterRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.withCleanSession(true).build();

		authService.setForceCleanSession(true);

		// when
		Response r = authService.authenticateRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.OK));
		assertThat("Modifiers", r.getModifiers(), nullValue());
	}

	@Test
	public void authenticateOkWithClientIdSameAsUsernameAsPrefix() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		final String tokenSecret = "foobar";
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, null);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		RegisterRequest req = RegisterRequest.builder().withClientId(tokenId + "-and-suffix")
				.withUsername(tokenId).withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.build();

		// when
		Response r = authService.authenticateRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.OK));
		assertThat("No modifiers", r.getModifiers(), nullValue());
	}

	@Test
	public void authenticateFailedWithoutClientIdSameAsUsername() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		final String tokenSecret = "foobar";
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, null);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		RegisterRequest req = RegisterRequest.builder().withClientId("not same").withUsername(tokenId)
				.withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.build();

		// when
		Response r = authService.authenticateRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.NEXT));
		assertThat("No modifiers", r.getModifiers(), nullValue());
	}

	@Test
	public void authenticateOkClientIdSameAsUsernameDisabledButDifferent() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		final String tokenSecret = "foobar";
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, null);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		RegisterRequest req = RegisterRequest.builder().withClientId("not same").withUsername(tokenId)
				.withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.build();

		// when
		authService.setRequireTokenClientIdPrefix(false);
		Response r = authService.authenticateRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.OK));
		assertThat("No modifiers", r.getModifiers(), nullValue());
	}

	@Test
	public void authenticateFailedDateSkewTooLarge() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		final String tokenSecret = "foobar";
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, null);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		RegisterRequest req = RegisterRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.build();

		authService.setMaxDateSkew(1000L);

		// when
		Response r = authService.authenticateRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.NEXT));
		assertThat("No modifiers", r.getModifiers(), nullValue());
	}

	@Test
	public void authenticateNodeOk() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);

		final Long nodeId = 1L;
		DbUtils.createUserNode(jdbcOps, userId, nodeId);

		RegisterRequest req = RegisterRequest.builder().withClientId(nodeId.toString())
				.withUsername(authService.getPublishUsername()).build();

		// when
		Response r = authService.authenticateRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.OK));
		assertThat("No modifiers", r.getModifiers(), nullValue());
	}

	@Test
	public void authenticateNodeOkMissingCleanSessionForced() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);

		final Long nodeId = 1L;
		DbUtils.createUserNode(jdbcOps, userId, nodeId);

		RegisterRequest req = RegisterRequest.builder().withClientId(nodeId.toString())
				.withUsername(authService.getPublishUsername()).build();

		authService.setForceCleanSession(true);

		// when
		Response r = authService.authenticateRequest(req);

		// THEN
	// @formatter:off
    then(r)
      .as("Result provided")
      .returns(ResponseStatus.OK, from(Response::getStatus))
      .extracting(Response::getModifiers, type(RegisterModifiers.class))
      .returns(true, from(RegisterModifiers::getCleanSession))
      ;
    // @formatter:on
	}

	@Test
	public void authenticateNodeFailedMissingClientId() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);

		final Long nodeId = 1L;
		DbUtils.createUserNode(jdbcOps, userId, nodeId);

		RegisterRequest req = RegisterRequest.builder().withUsername(authService.getPublishUsername())
				.build();

		// when
		Response r = authService.authenticateRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.NEXT));
		assertThat("No modifiers", r.getModifiers(), nullValue());
	}

	private void savePolicyJson(String tokenId, String policyJson) {
		jdbcOps.update("UPDATE solaruser.user_auth_token SET jpolicy = ?::jsonb WHERE auth_token = ?",
				policyJson, tokenId);
	}

	@ParameterizedTest
	@CsvSource({ "[],NEXT", "5,NEXT", "null,OK" })
	public void authenticateStoredPolicy(String policyJson, ResponseStatus expected) {
		// GIVEN
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		final String tokenId = "test.token";
		DbUtils.createToken(jdbcOps, tokenId, "foobar", userId, true, DbUtils.READ_NODE_DATA_TOKEN_TYPE,
				null);
		savePolicyJson(tokenId, policyJson);
		final long reqDate = LocalDateTime.of(2018, 12, 10, 11, 34).atZone(ZoneOffset.UTC)
				.toEpochSecond();

		final RegisterRequest req = RegisterRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withPassword(password(reqDate,
						"924e73bef6f4a10d0c477ee2205a9dc3709967fb9627617fc8565de50507e41b"))
				.build();

		// WHEN
		final Response r = authService.authenticateRequest(req);

		// THEN
		then(r).as("Token allowed only if its policy can be read").returns(expected,
				from(Response::getStatus));
	}

	private TopicSettings topics(String... topics) {
		List<TopicSubscriptionSetting> settings = Arrays.stream(topics).map(
				s -> TopicSubscriptionSetting.builder().withTopic(s).withQos(Qos.AtLeastOnce).build())
				.collect(toList());
		return new TopicSettings(settings);
	}

	private String createReadToken(Long userId, String tokenSecret, SecurityPolicy policy) {
		final String tokenId = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 20);
		DbUtils.createToken(jdbcOps, tokenId, tokenSecret, userId, true,
				DbUtils.READ_NODE_DATA_TOKEN_TYPE, policy);
		return tokenId;
	}

	@Test
	public void subscribeTokenNotAvailable() {
		// given
		final String tokenId = UUID.randomUUID().toString();

		SubscribeRequest req = SubscribeRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withTopics(topics("node/1/datum/0/foo")).build();

		// when
		Response r = authService.authorizeRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.NEXT));
	}

	@Test
	public void subscribeOkNoPolicy() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);

		final Long nodeId = 1L;
		DbUtils.createUserNode(jdbcOps, userId, nodeId);

		final String tokenId = createReadToken(userId, "secret", null);

		SubscribeRequest req = SubscribeRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withTopics(topics("node/1/datum/0/foo")).build();

		// when
		Response r = authService.authorizeRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.OK));
		assertThat("Topics not customized", r.getTopics(), nullValue());
	}

	private SecurityPolicy policyForNodesAndSources(Long[] nodes, String... sources) {
		return new BasicSecurityPolicy.Builder().withNodeIds(Arrays.stream(nodes).collect(toSet()))
				.withSourceIds(Arrays.stream(sources).collect(toSet())).build();
	}

	@Test
	public void subscribeOkWithPolicyNodeAndSource() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);

		final Long nodeId = 1L;
		DbUtils.createUserNode(jdbcOps, userId, nodeId);

		final SecurityPolicy policy = policyForNodesAndSources(new Long[] { nodeId }, "/foo", "/bar");
		final String tokenId = createReadToken(userId, "secret", policy);

		SubscribeRequest req = SubscribeRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withTopics(topics("node/1/datum/0/foo", "node/1/datum/0/bar")).build();

		// when
		Response r = authService.authorizeRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.OK));
		assertThat("Topics not customized", r.getTopics(), nullValue());
	}

	@Test
	public void subscribeDeniedFromAuthorizedNodesOverridingPolicyNodes() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);

		final Long nodeId = 1L;
		DbUtils.createUserNode(jdbcOps, userId, nodeId);

		final SecurityPolicy policy = policyForNodesAndSources(new Long[] { 1L, 2L }, "/foo");
		final String tokenId = createReadToken(userId, "secret", policy);

		SubscribeRequest req = SubscribeRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withTopics(topics("node/2/datum/0/foo")).build();

		// when
		Response r = authService.authorizeRequest(req);

		// THEN
	// @formatter:off
    then(r)
      .as("Result provided")
      .returns(ResponseStatus.OK, from(Response::getStatus))
      .extracting(Response::getTopics, type(TopicSettings.class))
      .extracting(TopicSettings::getSettings, list(TopicSubscriptionSetting.class))
      .hasSize(1)
      .element(0)
      .returns("node/2/datum/0/foo", from(TopicSubscriptionSetting::getTopic))
      .returns(Qos.NotAllowed, from(TopicSubscriptionSetting::getQos))
      ;
    // @formatter:on
	}

	@Test
	public void subscribeDeniedFromPolicySource() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);

		final Long nodeId = 1L;
		DbUtils.createUserNode(jdbcOps, userId, nodeId);

		final SecurityPolicy policy = policyForNodesAndSources(new Long[] { nodeId }, "/foo");
		final String tokenId = createReadToken(userId, "secret", policy);

		SubscribeRequest req = SubscribeRequest.builder().withClientId(tokenId).withUsername(tokenId)
				.withTopics(topics("node/1/datum/0/foo", "node/1/datum/0/bar")).build();

		// when
		Response r = authService.authorizeRequest(req);

		// THEN
	// @formatter:off
    then(r)
      .as("Result provided")
      .returns(ResponseStatus.OK, from(Response::getStatus))
      .extracting(Response::getTopics, type(TopicSettings.class))
      .extracting(TopicSettings::getSettings, list(TopicSubscriptionSetting.class))
      .hasSize(2)
      .satisfies(l -> {
        then(l).element(0)
          .returns("node/1/datum/0/foo", from(TopicSubscriptionSetting::getTopic))
          .returns(Qos.AtLeastOnce, from(TopicSubscriptionSetting::getQos))
          ;
        then(l).element(1)
          .returns("node/1/datum/0/bar", from(TopicSubscriptionSetting::getTopic))
          .returns(Qos.NotAllowed, from(TopicSubscriptionSetting::getQos))
          ;
      })
      ;
    // @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "[],NEXT", "5,NEXT", "null,OK" })
	public void subscribeStoredPolicy(String policyJson, ResponseStatus expected) {
		// GIVEN
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);
		DbUtils.createUserNode(jdbcOps, userId, 1L);
		final String tokenId = createReadToken(userId, "secret", null);
		savePolicyJson(tokenId, policyJson);

		@SuppressWarnings("unchecked")
		final Cache<String, Actor> actorCache = Mockito.mock(Cache.class);
		authService.setActorCache(actorCache);

		final SubscribeRequest req = SubscribeRequest.builder().withClientId(tokenId)
				.withUsername(tokenId).withTopics(topics("node/1/datum/0/foo")).build();

		// WHEN
		final Response r = authService.authorizeRequest(req);

		// THEN
		then(r).as("Token allowed only if its policy can be read").returns(expected,
				from(Response::getStatus));
		if ( expected == ResponseStatus.NEXT ) {
			verify(actorCache, never()).put(any(), any());
		}
	}

	@Test
	public void publishNodeOk() {
		// given
		final Long userId = 123L;
		DbUtils.createUser(jdbcOps, userId);

		final Long nodeId = 1L;
		DbUtils.createUserNode(jdbcOps, userId, nodeId);

		PublishRequest req = PublishRequest.builder().withClientId(nodeId.toString())
				.withUsername(authService.getPublishUsername()).withTopic("node/1/datum/0/foo")
				.withQos(Qos.AtMostOnce).build();

		// when
		Response r = authService.authorizeRequest(req);

		// then
		assertThat("Result", r.getStatus(), equalTo(ResponseStatus.OK));
		assertThat("Message not modified", r.getModifiers(), nullValue());

	}
}
