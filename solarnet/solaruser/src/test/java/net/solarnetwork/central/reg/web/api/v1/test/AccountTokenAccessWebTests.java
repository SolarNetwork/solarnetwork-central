/* ==================================================================
 * AccountTokenAccessWebTests.java - 30 Dec 2026 5:12:08 pm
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

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.reg.web.api.v1.AccountController;
import net.solarnetwork.central.reg.web.api.v1.AccountRegistrationController;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.user.billing.snf.config.SolarNetUserBillingConfiguration;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.service.PasswordEncoder;

/**
 * Web API level tests for what security tokens can do with an account, in the
 * {@link AccountController} and {@link AccountRegistrationController} classes.
 *
 * <p>
 * Only a token without policy restrictions can register or change an account.
 * Every user token can view it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetUserBillingConfiguration.SNF_BILLING)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class AccountTokenAccessWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String ACCOUNT_URL = "/api/v1/sec/user/account";
	private static final String REGISTER_URL = ACCOUNT_URL + "/register";
	private static final String VIEW_URL = ACCOUNT_URL + "/view";
	private static final String LINK_URL = ACCOUNT_URL + "/link";
	private static final String UNLINK_URL = ACCOUNT_URL + "/unlink";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private Long userId;
	private Authentication user;

	private Long childUserId;
	private String childUsername;
	private String childPassword;
	private Authentication childUser;

	@BeforeEach
	public void setup() {
		setupTestLocation();
		userId = randomLong();
		user = webUser(userId, setupTestUser(userId, TEST_LOC_ID));

		childUserId = randomLong();
		childPassword = randomString();
		childUsername = setupTestUser(childUserId, randomString() + "@localhost",
				passwordEncoder.encode(childPassword), TEST_LOC_ID);
		childUser = webUser(childUserId, childUsername);
	}

	private static Authentication webUser(Long userId, String username) {
		final var principal = new AuthenticatedUser(
				new User(username, "", AuthorityUtils.createAuthorityList("ROLE_USER")), userId, null,
				false);
		return new TestingAuthenticationToken(principal, "", "ROLE_USER");
	}

	private Authentication token(@Nullable SecurityPolicy policy) {
		final var principal = new AuthenticatedToken(
				new User(randomString(), "", AuthorityUtils.NO_AUTHORITIES), SecurityTokenType.User,
				userId, policy);
		return new TestingAuthenticationToken(principal, "", "ROLE_USER");
	}

	/**
	 * Get policies that restrict what a token can do.
	 *
	 * @return the policies
	 */
	private static Stream<Named<SecurityPolicy>> restrictedPolicies() {
		// @formatter:off
		return Stream.of(
				Named.of("nodes", BasicSecurityPolicy.builder()
						.withNodeIds(Set.of(randomLong())).build()),
				Named.of("aggregation", BasicSecurityPolicy.builder()
						.withMinAggregation(Aggregation.Day).build()),
				Named.of("API paths, including the account ones", BasicSecurityPolicy.builder()
						.withApiPaths(Set.of("/user/account", "/user/account/**")).build())
				);
		// @formatter:on
	}

	/**
	 * Get policies that do not restrict what a token can do.
	 *
	 * @return the policies
	 */
	private static Stream<Named<@Nullable SecurityPolicy>> unrestrictedPolicies() {
		// @formatter:off
		return Stream.of(
				Named.of("no policy", null),
				Named.of("expires", BasicSecurityPolicy.builder()
						.withNotAfter(Instant.now().plus(1, ChronoUnit.DAYS))
						.withRefreshAllowed(false).build())
				);
		// @formatter:on
	}

	private static String accountJson(String postalCode) {
		return """
				{
					"address":{
						"name":"Tester Dude",
						"email":"billing@localhost",
						"street":["123 Main Street"],
						"locality":"Wellington",
						"postalCode":"%s",
						"country":"NZ",
						"timeZoneId":"Pacific/Auckland"
					},
					"account":{
						"currency":"NZD",
						"locale":"en-NZ"
					},
					"requestedEntitlements":["OCPP"]
				}
				""".formatted(postalCode);
	}

	private ResultActions perform(Authentication actor, MockHttpServletRequestBuilder request)
			throws Exception {
		return mvc.perform(
				request.accept(MediaType.APPLICATION_JSON).with(authentication(actor)).with(csrf()));
	}

	private ResultActions postAccount(Authentication actor, String url, String postalCode)
			throws Exception {
		return perform(actor,
				post(url).contentType(MediaType.APPLICATION_JSON).content(accountJson(postalCode)));
	}

	private ResultActions register(Authentication actor) throws Exception {
		return postAccount(actor, REGISTER_URL, "6011");
	}

	private ResultActions update(Authentication actor) throws Exception {
		return postAccount(actor, ACCOUNT_URL, "6012");
	}

	private ResultActions link(Authentication actor) throws Exception {
		return perform(actor,
				post(LINK_URL).param("username", childUsername).param("password", childPassword));
	}

	private ResultActions unlink(Authentication actor) throws Exception {
		return perform(actor, post(UNLINK_URL).param("userId", childUserId.toString()));
	}

	private ResultActions view(Authentication actor) throws Exception {
		return perform(actor, get(VIEW_URL));
	}

	private void givenAccount() throws Exception {
		register(user).andExpect(status().isOk());
	}

	private void givenChildAccount() throws Exception {
		register(childUser).andExpect(status().isOk());
	}

	private String accountView() throws Exception {
		return view(user).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
	}

	private static void thenDenied(ResultActions result) throws Exception {
		// @formatter:off
		result
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value("ACCESS_DENIED"))
			.andExpect(jsonPath("$.data").doesNotExist())
			;
		// @formatter:on
	}

	private void thenAccountUnchanged(String before) throws Exception {
		// @formatter:off
		view(user)
			.andExpect(status().isOk())
			.andExpect(content().json(before, JsonCompareMode.STRICT))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("restrictedPolicies")
	public void register_restricted(SecurityPolicy policy) throws Exception {
		// WHEN
		final ResultActions result = register(token(policy));

		// THEN
		thenDenied(result);

		// no account was created
		// @formatter:off
		view(user)
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.message").value("REGISTRATION_NOT_CONFIRMED"))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("restrictedPolicies")
	public void update_restricted(SecurityPolicy policy) throws Exception {
		// GIVEN
		givenAccount();
		final String before = accountView();

		// WHEN
		final ResultActions result = update(token(policy));

		// THEN
		thenDenied(result);
		thenAccountUnchanged(before);
	}

	@ParameterizedTest
	@MethodSource("restrictedPolicies")
	public void link_restricted(SecurityPolicy policy) throws Exception {
		// GIVEN
		givenAccount();
		givenChildAccount();
		final String before = accountView();

		// WHEN
		final ResultActions result = link(token(policy));

		// THEN
		thenDenied(result);
		thenAccountUnchanged(before);
	}

	@ParameterizedTest
	@MethodSource("restrictedPolicies")
	public void unlink_restricted(SecurityPolicy policy) throws Exception {
		// GIVEN
		givenAccount();
		givenChildAccount();
		link(user).andExpect(status().isOk());
		final String before = accountView();

		// WHEN
		final ResultActions result = unlink(token(policy));

		// THEN
		thenDenied(result);
		thenAccountUnchanged(before);

		// @formatter:off
		view(user)
			.andExpect(jsonPath("$.data.childAccounts[*].userId").value(childUserId))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("restrictedPolicies")
	public void view_restricted(SecurityPolicy policy) throws Exception {
		// GIVEN
		givenAccount();
		final String expected = accountView();

		// WHEN
		final ResultActions result = view(token(policy));

		// THEN
		// @formatter:off
		result
			.andExpect(status().isOk())
			.andExpect(content().json(expected, JsonCompareMode.STRICT))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("unrestrictedPolicies")
	public void change_unrestricted(@Nullable SecurityPolicy policy) throws Exception {
		// GIVEN
		givenChildAccount();
		final Authentication token = token(policy);

		// WHEN
		// @formatter:off
		register(token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.account.address.postalCode").value("6011"))
			;
		update(token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.account.address.postalCode").value("6012"))
			;
		link(token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.userId").value(childUserId))
			;
		unlink(token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data").isEmpty())
			;
		// @formatter:on

		// THEN
		// @formatter:off
		view(token)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.account.address.postalCode").value("6012"))
			;
		// @formatter:on
	}

}
