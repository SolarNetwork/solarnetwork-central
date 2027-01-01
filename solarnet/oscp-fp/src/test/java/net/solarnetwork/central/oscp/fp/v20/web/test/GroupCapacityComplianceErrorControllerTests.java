/* ==================================================================
 * GroupCapacityComplianceErrorControllerTests.java - 1/01/2027 11:00:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.fp.v20.web.test;

import static net.solarnetwork.central.oscp.web.OscpWebUtils.CORRELATION_ID_HEADER;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.GROUP_CAPACITY_COMPLIANCE_ERROR_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.fpUrlPath;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import net.solarnetwork.central.oscp.domain.AuthRoleInfo;
import net.solarnetwork.central.oscp.domain.MeasurementUnit;
import net.solarnetwork.central.oscp.domain.Phase;
import net.solarnetwork.central.oscp.domain.TimeBlockAmount;
import net.solarnetwork.central.oscp.fp.biz.FlexibilityProviderBiz;
import net.solarnetwork.central.oscp.fp.test.WithMockAuthenticatedToken;
import net.solarnetwork.central.oscp.fp.v20.web.GroupCapacityComplianceErrorController;
import net.solarnetwork.central.oscp.security.OscpSecurityUtils;

/**
 * Test cases for the {@link GroupCapacityComplianceErrorController} class.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("logging-user-event-appender")
public class GroupCapacityComplianceErrorControllerTests {

	private static final String FORECAST_ID = "forecast-1";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private FlexibilityProviderBiz flexibilityProviderBiz;

	private static MockHttpServletRequestBuilder request(String json) {
		return post(fpUrlPath(GROUP_CAPACITY_COMPLIANCE_ERROR_URL_PATH))
				.accept(MediaType.APPLICATION_JSON).contentType(MediaType.APPLICATION_JSON)
				.content(json);
	}

	@Test
	@WithMockAuthenticatedToken(role = "co")
	public void error() throws Exception {
		// GIVEN
		final AuthRoleInfo actor = OscpSecurityUtils.authRoleInfo();

		// WHEN
		mvc.perform(request("""
				{"message":"Whoops!", "forecasted_blocks":[{"capacity":1.5, "phase":"ALL", "unit":"KW",
				"start_time":"2027-01-01T00:00:00Z", "end_time":"2027-01-01T01:00:00Z"}]}
				""").header(CORRELATION_ID_HEADER, FORECAST_ID)).andExpect(status().isNoContent());

		// THEN
		final Instant start = Instant.parse("2027-01-01T00:00:00Z");
		then(flexibilityProviderBiz).should().groupCapacityComplianceError(actor, FORECAST_ID, "Whoops!",
				List.of(new TimeBlockAmount(start, start.plusSeconds(3600), Phase.All,
						new BigDecimal("1.5"), MeasurementUnit.kW)));
	}

	/** The time blocks are optional. */
	@Test
	@WithMockAuthenticatedToken(role = "co")
	public void error_messageOnly() throws Exception {
		// GIVEN
		final AuthRoleInfo actor = OscpSecurityUtils.authRoleInfo();

		// WHEN
		mvc.perform(request("{\"message\":\"Whoops!\"}").header(CORRELATION_ID_HEADER, FORECAST_ID))
				.andExpect(status().isNoContent());

		// THEN
		then(flexibilityProviderBiz).should().groupCapacityComplianceError(actor, FORECAST_ID, "Whoops!",
				null);
	}

	@Test
	@WithMockAuthenticatedToken(role = "co")
	public void error_severalProviders() throws Exception {
		// GIVEN
		willThrow(new IllegalArgumentException("Several providers.")).given(flexibilityProviderBiz)
				.groupCapacityComplianceError(any(), any(), any(), any());

		// THEN
		// @formatter:off
		mvc.perform(request("{\"message\":\"Whoops!\"}").header(CORRELATION_ID_HEADER, FORECAST_ID))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.message", containsString("Several providers.")))
			;
		// @formatter:on
	}

	@Test
	@WithMockAuthenticatedToken(role = "co")
	public void error_invalid() throws Exception {
		// THEN
		mvc.perform(request("{}").header(CORRELATION_ID_HEADER, FORECAST_ID))
				.andExpect(status().isUnprocessableContent());
		mvc.perform(request("{\"message\":\"Whoops!\"}")).andExpect(status().isBadRequest());
		then(flexibilityProviderBiz).shouldHaveNoInteractions();
	}

	/** Only an optimizer can send this message. */
	@Test
	@WithMockAuthenticatedToken(role = "cp")
	public void error_provider() throws Exception {
		// THEN
		mvc.perform(request("{\"message\":\"Whoops!\"}").header(CORRELATION_ID_HEADER, FORECAST_ID))
				.andExpect(status().isForbidden());
		then(flexibilityProviderBiz).shouldHaveNoInteractions();
	}

}
