/* ==================================================================
 * UserAuthTokenDeleteWebTests.java - 30/12/2026 8:10:00 pm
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

import static net.solarnetwork.central.test.CommonDbTestUtils.insertSecurityToken;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.common.config.SolarNetCommonConfiguration;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.CommonDbTestUtils;

/**
 * Web tests for deleting security tokens that datum input endpoints,
 * instruction input endpoints, datum exports, datum expire policies, and cloud
 * datum streams were saved with.
 *
 * <p>
 * These tests are not transactional, because the database refuses the delete,
 * and that ends a transaction. The account is deleted after each test, along
 * with everything in it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({ SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS,
		SolarNetCommonConfiguration.DEVMODE })
public class UserAuthTokenDeleteWebTests {

	/** The ways to delete a token. */
	private enum Kind {
		/** The API. */
		Api,

		/** The web page. */
		Page;
	}

	/** The things that need the token they were saved with. */
	private enum Use {

		/** A datum input endpoint. */
		Endpoint("datum input endpoints", """
				INSERT INTO solardin.din_endpoint (user_id,cname,auth_token,id)
				VALUES (?,?,?,gen_random_uuid())
				"""),

		/** An instruction input endpoint. */
		InstructionEndpoint("instruction input endpoints", """
				INSERT INTO solardin.inin_endpoint (user_id,cname,auth_token,id,max_exec_secs)
				VALUES (?,?,?,gen_random_uuid(),10)
				"""),

		/** A datum export. */
		Export(
				"datum exports",
				"""
						INSERT INTO solaruser.user_export_datum_conf (user_id,cname,auth_token,delay_mins,schedule)
						VALUES (?,?,?,0,'d')
						"""),

		/** A datum expire policy. */
		ExpirePolicy("datum expire policies", """
				INSERT INTO solaruser.user_expire_data_conf (user_id,cname,auth_token,sident,expire_days)
				VALUES (?,?,?,'test',1)
				"""),

		/** A cloud datum stream. */
		CloudDatumStream("cloud datum streams", """
				INSERT INTO solardin.cin_datum_stream (user_id,cname,auth_token,sident,kind)
				VALUES (?,?,?,'test','n')
				""");

		private final String title;
		private final String insertSql;

		private Use(String title, String insertSql) {
			this.title = title;
			this.insertSql = insertSql;
		}
	}

	@Autowired
	private JdbcOperations jdbcOps;

	@Autowired
	private MockMvc mvc;

	private Long userId;
	private String email;
	private String tokenId;

	@BeforeEach
	public void setup() {
		email = randomString() + "@localhost";
		userId = CommonDbTestUtils.insertUser(jdbcOps, email);
		tokenId = randomString(20);
		insertSecurityToken(jdbcOps, tokenId, randomString(), userId, SecurityTokenStatus.Active,
				SecurityTokenType.User, null);
	}

	@AfterEach
	public void teardown() {
		jdbcOps.update("DELETE FROM solaruser.user_user WHERE id = ?", userId);
	}

	private void insert(Use use, String name, @Nullable String tokenId) {
		jdbcOps.update(use.insertSql, userId, name, tokenId);
	}

	private Stream<String> tokenIds() {
		return jdbcOps.queryForList("SELECT auth_token FROM solaruser.user_auth_token WHERE user_id = ?",
				String.class, userId).stream();
	}

	private Authentication user() {
		final var principal = new AuthenticatedUser(
				new User(email, "", AuthorityUtils.createAuthorityList("ROLE_USER")), userId, "Test",
				false);
		return new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities());
	}

	private MockHttpServletRequestBuilder deleteRequest(Kind kind) {
		// @formatter:off
		return (switch (kind) {
				case Api -> delete("/api/v1/sec/user/auth-tokens").param("tokenId", tokenId);
				case Page -> post("/u/sec/auth-tokens/delete").param("id", tokenId);
			})
			.accept(MediaType.APPLICATION_JSON)
			.with(authentication(user()))
			.with(csrf())
			;
		// @formatter:on
	}

	private static Stream<Arguments> kindsAndUses() {
		return Stream.of(Kind.values())
				.flatMap(kind -> Stream.of(Use.values()).map(use -> arguments(kind, use)));
	}

	private void thenDeleteRefused(Kind kind, String uses) throws Exception {
		// @formatter:off
		mvc.perform(deleteRequest(kind))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.code").value("DAO.00105"))
			.andExpect(jsonPath("$.message").value(containsString(": " + uses + ".")))
			;
		// @formatter:on
		then(tokenIds()).as("Token not deleted").containsExactly(tokenId);
	}

	@ParameterizedTest
	@MethodSource("kindsAndUses")
	public void inUse(Kind kind, Use use) throws Exception {
		// GIVEN
		insert(use, "Test", tokenId);
		insert(use, "Saved by hand", null);

		// THEN
		thenDeleteRefused(kind, use.title + " (Test)");
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void inUse_byAll(Kind kind) throws Exception {
		// GIVEN
		for ( Use use : Use.values() ) {
			insert(use, use.name() + " 2", tokenId);
			insert(use, use.name() + " 1", tokenId);
		}

		// THEN
		thenDeleteRefused(kind,
				"datum input endpoints (Endpoint 1, Endpoint 2); "
						+ "instruction input endpoints (InstructionEndpoint 1, InstructionEndpoint 2); "
						+ "datum exports (Export 1, Export 2); "
						+ "datum expire policies (ExpirePolicy 1, ExpirePolicy 2); "
						+ "cloud datum streams (CloudDatumStream 1, CloudDatumStream 2)");
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void notInUse(Kind kind) throws Exception {
		// GIVEN
		for ( Use use : Use.values() ) {
			insert(use, "Saved by hand", null);
		}

		// WHEN
		// @formatter:off
		mvc.perform(deleteRequest(kind))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			;
		// @formatter:on

		// THEN
		then(tokenIds()).as("Token deleted").isEmpty();
	}

}
