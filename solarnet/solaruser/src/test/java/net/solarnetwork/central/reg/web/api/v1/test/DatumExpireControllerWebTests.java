/* ==================================================================
 * DatumExpireControllerWebTests.java - 2 Oct 2026 8:30:12 am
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

import static net.solarnetwork.central.test.security.WithMockSecurityUser.DEFAULT_NAME;
import static net.solarnetwork.central.test.security.WithMockSecurityUser.DEFAULT_USERNAME;
import static net.solarnetwork.central.test.security.WithMockSecurityUser.DEFAULT_USER_ID;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumId;
import net.solarnetwork.central.domain.EntityConstants;
import net.solarnetwork.central.reg.web.api.v1.DatumExpireController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.user.datum.expire.biz.UserDatumDeleteBiz;
import net.solarnetwork.central.user.datum.expire.biz.UserExpireBiz;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobInfo;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobState;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * Web API level integration tests for the {@link DatumExpireController} class.
 *
 * <p>
 * The tests that save a policy post the JSON the SolarUser expire policy form
 * submits, which does not include a user ID: the policy is saved for the acting
 * user.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class DatumExpireControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	/** The expire policy save URL. */
	private static final String DATA_CONFIGS_URL = "/api/v1/sec/user/expire/configs/data";

	/** The datum delete jobs URL. */
	private static final String DELETE_JOBS_URL = "/api/v1/sec/user/expire/datum-delete/jobs";

	/** The datum delete by ID URL. */
	private static final String DELETE_IDS_URL = "/api/v1/sec/user/expire/datum-delete/ids";

	/** The service identifier the SolarUser expire policy form submits. */
	private static final String SERVICE_ID = "net.solarnetwork.central.user.expire.standard.DefaultUserExpireDataFilterService";

	/** The ID the mock service assigns to a saved policy. */
	private static final Long SAVED_ID = 123L;

	/** The creation date of a saved policy. */
	private static final Instant SAVED_DATE = Instant.parse("2026-12-24T02:30:00Z");

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private UserExpireBiz userExpireBiz;

	@MockitoBean
	private UserDatumDeleteBiz userDatumDeleteBiz;

	private static Authentication user() {
		var user = new User(DEFAULT_USERNAME, "password",
				AuthorityUtils.createAuthorityList("ROLE_USER"));
		var principal = new AuthenticatedUser(user, DEFAULT_USER_ID, DEFAULT_NAME, false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	private MockHttpServletRequestBuilder saveDataConfigRequest(String json) {
		// @formatter:off
		return post(DATA_CONFIGS_URL)
				.content(json)
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(user()))
				.with(csrf())
				;
		// @formatter:on
	}

	/**
	 * Mock saving a policy, capturing the policy and the ID it had when saved.
	 *
	 * <p>
	 * The saved policy can then be viewed, with its creation date set to
	 * {@link #SAVED_DATE} as the service would not change the date of a policy
	 * that exists.
	 * </p>
	 *
	 * @param config
	 *        the reference to capture the saved policy in
	 * @param configId
	 *        the reference to capture the ID of the saved policy in
	 */
	private void givenSaveConfiguration(AtomicReference<ExpireUserDataConfiguration> config,
			AtomicReference<Long> configId) {
		given(userExpireBiz.saveConfiguration(any())).willAnswer(invocation -> {
			ExpireUserDataConfiguration conf = invocation.getArgument(0);
			config.set(conf);
			configId.set(conf.getId());
			return SAVED_ID;
		});
		given(userExpireBiz.configurationForUser(DEFAULT_USER_ID, ExpireUserDataConfiguration.class,
				SAVED_ID)).willAnswer(_ -> {
					final var conf = config.get();
					final var saved = new ExpireUserDataConfiguration(SAVED_ID, conf.getUserId(),
							SAVED_DATE, conf.getName(), conf.getServiceIdentifier());
					saved.setActive(conf.isActive());
					saved.setExpireDays(conf.getExpireDays());
					saved.setFilter(conf.getFilter());
					return saved;
				});
	}

	private MockHttpServletRequestBuilder getRequest(String url) {
		return get(url).accept(MediaType.APPLICATION_JSON).with(authentication(user()));
	}

	@Test
	public void saveDataConfiguration_create() throws Exception {
		// GIVEN
		final var config = new AtomicReference<ExpireUserDataConfiguration>();
		final var configId = new AtomicReference<Long>();
		givenSaveConfiguration(config, configId);

		// WHEN
		// the form submits all values as strings, without any user ID
		// @formatter:off
		mvc.perform(saveDataConfigRequest("""
				{
					"name":"Test Policy",
					"serviceIdentifier":"%s",
					"expireDays":"730",
					"active":"true",
					"datumFilter":{
						"nodeIds":[1,2],
						"sourceIds":["/test/a","/test/b"],
						"aggregationKey":"d"
					}
				}
				""".formatted(SERVICE_ID)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.id").value(SAVED_ID))
			.andExpect(jsonPath("$.data.userId").value(DEFAULT_USER_ID))
			.andExpect(jsonPath("$.data.name").value("Test Policy"))
			.andExpect(jsonPath("$.data.expireDays").value(730))
			.andExpect(jsonPath("$.data.active").value(true))
			;

		// THEN
		and.then(configId.get())
			.as("A policy without an ID is saved with the unassigned ID, to create it")
			.isSameAs(EntityConstants.UNASSIGNED_LONG_ID)
			;

		and.then(config.get())
			.as("Policy saved for the acting user")
			.returns(DEFAULT_USER_ID, from(ExpireUserDataConfiguration::getUserId))
			.as("Name from input")
			.returns("Test Policy", from(ExpireUserDataConfiguration::getName))
			.as("Service identifier from input")
			.returns(SERVICE_ID, from(ExpireUserDataConfiguration::getServiceIdentifier))
			.as("Expire days from input")
			.returns(730, from(ExpireUserDataConfiguration::getExpireDays))
			.as("Active from input")
			.returns(true, from(ExpireUserDataConfiguration::isActive))
			.as("Creation date assigned")
			.doesNotReturn(null, from(ExpireUserDataConfiguration::getCreated))
			.extracting(ExpireUserDataConfiguration::getFilter)
			.as("Node IDs from input")
			.returns(new Long[] { 1L, 2L }, from(DatumFilterCommand::getNodeIds))
			.as("Source IDs from input")
			.returns(new String[] { "/test/a", "/test/b" }, from(DatumFilterCommand::getSourceIds))
			.as("Aggregation from input")
			.returns(Aggregation.Day, from(DatumFilterCommand::getAggregation))
			;
		// @formatter:on
	}

	@Test
	public void saveDataConfiguration_create_defaults() throws Exception {
		// GIVEN
		final var config = new AtomicReference<ExpireUserDataConfiguration>();
		final var configId = new AtomicReference<Long>();
		givenSaveConfiguration(config, configId);

		// WHEN
		// @formatter:off
		mvc.perform(saveDataConfigRequest("""
				{
					"name":"Test Policy",
					"serviceIdentifier":"%s"
				}
				""".formatted(SERVICE_ID)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			;

		// THEN
		and.then(config.get())
			.as("Policy saved for the acting user")
			.returns(DEFAULT_USER_ID, from(ExpireUserDataConfiguration::getUserId))
			.as("Default expire days used when not provided")
			.returns(ExpireUserDataConfiguration.DEFAULT_EXPIRE_DAYS,
					from(ExpireUserDataConfiguration::getExpireDays))
			.as("Policy not active when not provided")
			.returns(false, from(ExpireUserDataConfiguration::isActive))
			.as("No filter when not provided")
			.returns(null, from(ExpireUserDataConfiguration::getFilter))
			;
		// @formatter:on
	}

	@Test
	public void saveDataConfiguration_update() throws Exception {
		// GIVEN
		final var config = new AtomicReference<ExpireUserDataConfiguration>();
		final var configId = new AtomicReference<Long>();
		givenSaveConfiguration(config, configId);

		// WHEN
		// @formatter:off
		mvc.perform(saveDataConfigRequest("""
				{
					"id":"%d",
					"name":"Test Policy",
					"serviceIdentifier":"%s",
					"expireDays":"365",
					"active":"false"
				}
				""".formatted(SAVED_ID, SERVICE_ID)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.id").value(SAVED_ID))
			.andExpect(jsonPath("$.data.created").value("2026-12-24 02:30:00Z"))
			;

		// THEN
		and.then(configId.get())
			.as("A policy with an ID is saved with that ID, to update it")
			.isEqualTo(SAVED_ID)
			;

		and.then(config.get())
			.as("Policy saved for the acting user")
			.returns(DEFAULT_USER_ID, from(ExpireUserDataConfiguration::getUserId))
			.as("Expire days from input")
			.returns(365, from(ExpireUserDataConfiguration::getExpireDays))
			.as("Active from input")
			.returns(false, from(ExpireUserDataConfiguration::isActive))
			;
		// @formatter:on
	}

	@Test
	public void saveDataConfiguration_userIdIgnored() throws Exception {
		// GIVEN
		final var config = new AtomicReference<ExpireUserDataConfiguration>();
		final var configId = new AtomicReference<Long>();
		givenSaveConfiguration(config, configId);

		// WHEN
		// @formatter:off
		mvc.perform(saveDataConfigRequest("""
				{
					"userId":"%d",
					"name":"Test Policy",
					"serviceIdentifier":"%s"
				}
				""".formatted(DEFAULT_USER_ID + 1, SERVICE_ID)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.userId").value(DEFAULT_USER_ID))
			;

		// THEN
		and.then(config.get())
			.as("Policy saved for the acting user, not the user given in the input")
			.returns(DEFAULT_USER_ID, from(ExpireUserDataConfiguration::getUserId))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(ints = { 1, 36_500 })
	public void saveDataConfiguration_expireDays(int expireDays) throws Exception {
		// GIVEN
		final var config = new AtomicReference<ExpireUserDataConfiguration>();
		final var configId = new AtomicReference<Long>();
		givenSaveConfiguration(config, configId);

		// WHEN
		// @formatter:off
		mvc.perform(saveDataConfigRequest("""
				{
					"name":"Test Policy",
					"serviceIdentifier":"%s",
					"expireDays":%d
				}
				""".formatted(SERVICE_ID, expireDays)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.expireDays").value(expireDays))
			;

		// THEN
		and.then(config.get())
			.as("Expire days from input")
			.returns(expireDays, from(ExpireUserDataConfiguration::getExpireDays))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-5", "36501", "2147483647", "2147483648", "null", "\"\"" })
	public void saveDataConfiguration_expireDays_invalid(String expireDays) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(saveDataConfigRequest("""
				{
					"name":"Test Policy",
					"serviceIdentifier":"%s",
					"expireDays":%s
				}
				""".formatted(SERVICE_ID, expireDays)))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success").value(false))
			;
		// @formatter:on

		// THEN
		then(userExpireBiz).shouldHaveNoInteractions();
	}

	@Test
	public void saveDataConfiguration_nameRequired() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(saveDataConfigRequest("""
				{
					"serviceIdentifier":"%s",
					"expireDays":"730"
				}
				""".formatted(SERVICE_ID)))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success").value(false))
			;
		// @formatter:on

		// THEN
		then(userExpireBiz).shouldHaveNoInteractions();
	}

	@Test
	public void saveDataConfiguration_update_unknown() throws Exception {
		// GIVEN
		given(userExpireBiz.saveConfiguration(any()))
				.willThrow(new AuthorizationException(Reason.UNKNOWN_OBJECT, SAVED_ID));

		// WHEN
		// @formatter:off
		mvc.perform(saveDataConfigRequest("""
				{
					"id":%d,
					"name":"Test Policy",
					"serviceIdentifier":"%s"
				}
				""".formatted(SAVED_ID, SERVICE_ID)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value(Reason.UNKNOWN_OBJECT.name()))
			;
		// @formatter:on
	}

	@Test
	public void previewDataConfiguration() throws Exception {
		// GIVEN
		final var policy = new ExpireUserDataConfiguration(SAVED_ID, DEFAULT_USER_ID, SAVED_DATE,
				"Test Policy", SERVICE_ID);
		given(userExpireBiz.configurationForUser(DEFAULT_USER_ID, ExpireUserDataConfiguration.class,
				SAVED_ID)).willReturn(policy);
		given(userExpireBiz.countExpiredDataForConfiguration(policy))
				.willReturn(new DatumRecordCounts(1L, 2L, 3, 4, 5L));

		// WHEN
		// @formatter:off
		mvc.perform(getRequest(DATA_CONFIGS_URL + "/" + SAVED_ID + "/preview"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.datumTotalCount").value(15))
			;
		// @formatter:on
	}

	@Test
	public void previewDataConfiguration_unknown() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(getRequest(DATA_CONFIGS_URL + "/" + SAVED_ID + "/preview"))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value(Reason.UNKNOWN_OBJECT.name()))
			;
		// @formatter:on
	}

	@Test
	public void jobStatus() throws Exception {
		// GIVEN
		final var job = new DatumDeleteJobInfo(DEFAULT_USER_ID, UUID.randomUUID());
		job.setJobState(DatumDeleteJobState.Queued);
		given(userDatumDeleteBiz.datumDeleteJobForUser(DEFAULT_USER_ID, job.getJobId())).willReturn(job);

		// WHEN
		// @formatter:off
		mvc.perform(getRequest(DELETE_JOBS_URL + "/" + job.getJobId()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.id").value(job.getJobId()))
			.andExpect(jsonPath("$.data.jobState").value("Queued"))
			;
		// @formatter:on
	}

	@Test
	public void jobStatus_unknown() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(getRequest(DELETE_JOBS_URL + "/" + UUID.randomUUID()))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value(Reason.UNKNOWN_OBJECT.name()))
			;
		// @formatter:on
	}

	private static MockHttpServletRequestBuilder deleteIdsRequest(String json) {
		// @formatter:off
		return post(DELETE_IDS_URL)
				.content(json)
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(user()))
				.with(csrf())
				;
		// @formatter:on
	}

	@Test
	public void deleteDatumIds() throws Exception {
		// GIVEN
		final UUID streamId = UUID.randomUUID();
		final Instant ts = Instant.parse("2026-12-24T02:30:00Z");
		final ObjectDatumId deleted = ObjectDatumId.nodeId(streamId, 1L, "a", ts, Aggregation.None);
		given(userDatumDeleteBiz.deleteDatum(eq(DEFAULT_USER_ID), any())).willReturn(Set.of(deleted));

		// WHEN
		// @formatter:off
		mvc.perform(deleteIdsRequest("""
				[
					{"objectId":1, "sourceId":"a", "timestamp":"2026-12-24 02:30:00Z"},
					{"objectId":1, "sourceId":"a", "timestamp":"2026-12-24 02:30:00Z"},
					{"streamId":"%s", "timestamp":1798079400000}
				]
				""".formatted(streamId)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.length()").value(1))
			.andExpect(jsonPath("$.data[0].kind").value("n"))
			.andExpect(jsonPath("$.data[0].streamId").value(streamId.toString()))
			.andExpect(jsonPath("$.data[0].objectId").value(1))
			.andExpect(jsonPath("$.data[0].sourceId").value("a"))
			.andExpect(jsonPath("$.data[0].timestamp").value("2026-12-24 02:30:00Z"))
			;
		// @formatter:on

		// THEN
		final ArgumentCaptor<Set<ObjectDatumId>> idsCaptor = ArgumentCaptor.captor();
		then(userDatumDeleteBiz).should().deleteDatum(eq(DEFAULT_USER_ID), idsCaptor.capture());
		// @formatter:off
		and.then(idsCaptor.getValue())
			.as("Identifiers passed to service, without duplicates")
			.containsExactly(
				ObjectDatumId.nodeId(null, 1L, "a", ts, null),
				ObjectDatumId.nodeId(streamId, null, null, ts, null)
			)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "\"n\"", "\"N\"", "\"Node\"", "\"node\"", "null" })
	public void deleteDatumIds_nodeKind(String kind) throws Exception {
		// GIVEN
		given(userDatumDeleteBiz.deleteDatum(any(), any())).willReturn(Set.of());

		// WHEN
		// properties of a response, and those not known, are accepted
		// @formatter:off
		mvc.perform(deleteIdsRequest("""
				[{
					"kind":%s,
					"objectId":1,
					"sourceId":"a",
					"timestamp":"2026-12-24 02:30:00Z",
					"aggregation":"None",
					"foo":"bar"
				}]
				""".formatted(kind)))
			.andExpect(status().isOk())
			;
		// @formatter:on

		// THEN
		final ArgumentCaptor<Set<ObjectDatumId>> idsCaptor = ArgumentCaptor.captor();
		then(userDatumDeleteBiz).should().deleteDatum(eq(DEFAULT_USER_ID), idsCaptor.capture());
		// @formatter:off
		and.then(idsCaptor.getValue())
			.as("Node datum identifier passed to service")
			.containsExactly(ObjectDatumId.nodeId(null, 1L, "a",
					Instant.parse("2026-12-24T02:30:00Z"), Aggregation.None))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "\"l\"", "\"L\"", "\"Location\"", "\"location\"", "\"x\"", "\"\"", "5" })
	public void deleteDatumIds_otherKind(String kind) throws Exception {
		// WHEN
		// one that is not a node is enough to refuse them all
		// @formatter:off
		mvc.perform(deleteIdsRequest("""
				[
					{"objectId":1, "sourceId":"a", "timestamp":"2026-12-24 02:30:00Z"},
					{"kind":%s, "objectId":1, "sourceId":"b", "timestamp":"2026-12-24 02:30:00Z"}
				]
				""".formatted(kind)))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value("Only node datum can be deleted."))
			;
		// @formatter:on

		// THEN
		then(userDatumDeleteBiz).shouldHaveNoInteractions();
	}

	@Test
	public void deleteDatumIds_invalidAggregation() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(deleteIdsRequest("""
				[{
					"objectId":1,
					"sourceId":"a",
					"timestamp":"2026-12-24 02:30:00Z",
					"aggregation":"x"
				}]
				"""))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success").value(false))
			;
		// @formatter:on

		// THEN
		then(userDatumDeleteBiz).shouldHaveNoInteractions();
	}

	@ParameterizedTest
	@ValueSource(strings = { "[null]",
			"[{\"objectId\":1,\"sourceId\":\"a\",\"timestamp\":\"2026-12-24 02:30:00Z\"},null]" })
	public void deleteDatumIds_null(String json) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(deleteIdsRequest(json))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value("Datum identifiers must not be empty."))
			;
		// @formatter:on

		// THEN
		then(userDatumDeleteBiz).shouldHaveNoInteractions();
	}

}
