/* ==================================================================
 * StreamedResultsFailureWebTests.java - 29/12/2026 5:20:00 pm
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

import static net.solarnetwork.central.reg.config.WebSecurityConfig.OCPP_AUTHORITY;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willAnswer;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.biz.UserEventBiz;
import net.solarnetwork.central.instructor.biz.InstructorBiz;
import net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.user.ocpp.biz.UserOcppBiz;
import net.solarnetwork.central.web.IncompleteResponseException;
import net.solarnetwork.dao.FilteredResultsProcessor;

/**
 * Test cases for the API methods that stream their results, when they fail
 * before or after the response has been started.
 *
 * <p>
 * How the servlet container then ends the response is tested in SolarQuery.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles(SolarNetOcppConfiguration.OCPP_V16)
public class StreamedResultsFailureWebTests {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private UserEventBiz userEventBiz;

	@MockitoBean
	private InstructorBiz instructorBiz;

	@MockitoBean
	private UserOcppBiz userOcppBiz;

	private static Stream<Arguments> cases() {
		// @formatter:off
		return Stream.of(
				"/user/events?startDate=2026-01-01&endDate=2026-01-02",
				"/instr?nodeId=1",
				"/instr/view?ids=1,2",
				"/instr/viewActive?nodeIds=1,2",
				"/instr/viewPending?nodeIds=1,2",
				"/user/ocpp/chargers/status",
				"/user/ocpp/chargers/action-status")
			.flatMap(path -> Stream.of(
					MediaType.APPLICATION_JSON_VALUE,
					MediaType.APPLICATION_CBOR_VALUE,
					"text/csv")
				.map(accept -> Arguments.of(path, accept)));
		// @formatter:on
	}

	private static Answer<Void> fail(boolean send) {
		return invocation -> {
			final FilteredResultsProcessor<?> processor = invocation.getArgument(1);
			processor.start(null, null, null, null);
			if ( send ) {
				processor.flush();
			}
			throw new IllegalStateException("Test connection lost");
		};
	}

	private void givenFailure(boolean send) throws Exception {
		willAnswer(fail(send)).given(userEventBiz).findFilteredUserEvents(any(), any());
		willAnswer(fail(send)).given(instructorBiz).findFilteredNodeInstructions(any(), any());
		willAnswer(fail(send)).given(userOcppBiz).findFilteredChargePointStatus(any(), any(), any(),
				any(), any());
		willAnswer(fail(send)).given(userOcppBiz).findFilteredChargePointActionStatus(any(), any(),
				any(), any(), any());
	}

	private static Authentication ocppUser() {
		var user = new User("test@localhost", "password",
				AuthorityUtils.createAuthorityList("ROLE_USER", OCPP_AUTHORITY));
		var principal = new AuthenticatedUser(user, randomLong(), "Test", false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	private static MockHttpServletRequestBuilder request(String path, String accept) {
		return get("/api/v1/sec" + path).accept(accept).with(authentication(ocppUser()));
	}

	@ParameterizedTest
	@MethodSource("cases")
	public void fails_responseNotStarted(String path, String accept) throws Exception {
		// GIVEN
		givenFailure(false);

		// THEN
		mvc.perform(request(path, accept)).andExpect(status().isInternalServerError());
	}

	@ParameterizedTest
	@MethodSource("cases")
	public void fails_responseStarted(String path, String accept) throws Exception {
		// GIVEN
		givenFailure(true);

		// THEN
		// @formatter:off
		thenExceptionOfType(IncompleteResponseException.class)
			.as("Exception passed on to the servlet container, so it breaks off the connection")
			.isThrownBy(() -> {
				mvc.perform(request(path, accept));
			})
			;
		// @formatter:on
	}

}
