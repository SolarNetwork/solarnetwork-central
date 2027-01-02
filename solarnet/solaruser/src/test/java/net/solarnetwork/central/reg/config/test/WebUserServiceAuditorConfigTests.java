/* ==================================================================
 * WebUserServiceAuditorConfigTests.java - 2/01/2027 10:30:00 am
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

package net.solarnetwork.central.reg.config.test;

import static net.solarnetwork.central.common.config.SolarNetCommonConfiguration.USER_SERVICE_AUDITOR;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.web.config.SolarNetCommonWebConfiguration.AUDIT_API;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.atLeastOnce;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import net.solarnetwork.central.biz.UserServiceAuditor;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.din.config.SolarNetDatumInputConfiguration;
import net.solarnetwork.central.dnp3.config.SolarNetDnp3Configuration;
import net.solarnetwork.central.inin.config.SolarNetInstructionInputConfiguration;
import net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration;
import net.solarnetwork.central.oscp.config.SolarNetOscpConfiguration;
import net.solarnetwork.central.reg.config.WebSecurityConfig;
import net.solarnetwork.central.reg.config.WebUserServiceAuditorConfig;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.user.billing.snf.config.SolarNetUserBillingConfiguration;
import net.solarnetwork.central.user.config.SolarNetUserConfiguration;
import net.solarnetwork.central.web.support.ResponseLengthUserServiceFilter;

/**
 * Test cases for the {@link WebUserServiceAuditorConfig} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@SpringBootTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
// @formatter:off
@ActiveProfiles({
		USER_SERVICE_AUDITOR,
		AUDIT_API,
		// the features with API methods to count
		SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS,
		SolarNetDatumInputConfiguration.DATUM_INPUT,
		SolarNetDnp3Configuration.DNP3,
		SolarNetInstructionInputConfiguration.INSTRUCTION_INPUT,
		SolarNetOcppConfiguration.OCPP_V16,
		SolarNetOscpConfiguration.OSCP_V20,
		SolarNetUserBillingConfiguration.SNF_BILLING,
		SolarNetUserConfiguration.USER_SECRETS,
})
// @formatter:on
public class WebUserServiceAuditorConfigTests extends AbstractJUnit5CentralTransactionalTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private List<FilterRegistrationBean<ResponseLengthUserServiceFilter>> registrations;

	@Autowired
	@Qualifier("requestMappingHandlerMapping")
	private RequestMappingHandlerMapping handlerMapping;

	@MockitoBean
	private UserServiceAuditor auditor;

	@Captor
	private ArgumentCaptor<String> serviceCaptor;

	@Captor
	private ArgumentCaptor<Integer> countCaptor;

	private static Authentication user(Long userId) {
		final var user = new User("test" + userId + "@localhost", "password",
				AuthorityUtils.createAuthorityList("ROLE_USER", WebSecurityConfig.EXPORT_AUTHORITY,
						WebSecurityConfig.IMPORT_AUTHORITY));
		final var principal = new AuthenticatedUser(user, userId, "Test", false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	@ParameterizedTest
	@CsvSource({ "/user/expire/services/aggregation,Uexi", "/user/export/services/output,Uexo",
			"/user/import/services/input,Uimp", "/user/auth-tokens,Uato" })
	public void responseLength_audited(String path, String service) throws Exception {
		// GIVEN
		final Long userId = randomLong();

		// WHEN
		// @formatter:off
		final int length = mvc.perform(get("/api/v1/sec" + path)
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(user(userId))))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsByteArray()
			.length
			;
		// @formatter:on

		// THEN
		then(auditor).should(atLeastOnce()).auditUserService(eq(userId), serviceCaptor.capture(),
				countCaptor.capture());
		// @formatter:off
		and.then(serviceCaptor.getAllValues())
			.as("Counted for the service of the path only")
			.containsOnly(service)
			;
		and.then(countCaptor.getAllValues().stream().mapToInt(Integer::intValue).sum())
			.as("All bytes of the response counted")
			.isPositive()
			.isEqualTo(length)
			;
		// @formatter:on
	}

	@Test
	public void urlPatterns_matchApi() {
		// GIVEN
		final Set<String> paths = handlerMapping.getHandlerMethods().keySet().stream()
				.flatMap(info -> info.getPatternValues().stream()).collect(Collectors.toSet());

		// THEN
		// @formatter:off
		and.then(registrations.stream().flatMap(reg -> reg.getUrlPatterns().stream()).toList())
			.as("Filters have URL patterns")
			.isNotEmpty()
			.allSatisfy(pattern -> {
				final String prefix = pattern.substring(0, pattern.length() - 2);
				and.then(pattern)
					.as("Pattern is for everything below a path")
					.endsWith("/*")
					;
				and.then(paths)
					.as("Pattern %s matches an API method", pattern)
					.anyMatch(path -> path.equals(prefix) || path.startsWith(prefix + "/"))
					;
			})
			;
		// @formatter:on
	}

}
