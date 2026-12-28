/* ==================================================================
 * DatumImportControllerWebTests.java - 29/12/2026 7:45:00 am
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

import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.test.security.WithMockSecurityUser.DEFAULT_NAME;
import static net.solarnetwork.central.test.security.WithMockSecurityUser.DEFAULT_USERNAME;
import static net.solarnetwork.central.test.security.WithMockSecurityUser.DEFAULT_USER_ID;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.validation.BeanPropertyBindingResult;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.datum.imp.biz.DatumImportBiz;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportReceipt;
import net.solarnetwork.central.datum.imp.domain.Configuration;
import net.solarnetwork.central.datum.imp.domain.DatumImportRequest;
import net.solarnetwork.central.datum.imp.domain.DatumImportResource;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.domain.InputConfiguration;
import net.solarnetwork.central.reg.web.api.v1.DatumImportController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.domain.BasicLocalizedServiceInfo;

/**
 * Web API level integration tests for the {@link DatumImportController} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class DatumImportControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String JOBS_URL = "/api/v1/sec/user/import/jobs";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private DatumImportBiz importBiz;

	/**
	 * Get an authentication for a user with the {@code ROLE_IMPORT} authority
	 * required by the datum import endpoints.
	 *
	 * @return the authentication
	 */
	private static Authentication importUser() {
		var user = new User(DEFAULT_USERNAME, "password",
				AuthorityUtils.createAuthorityList("ROLE_USER", "ROLE_IMPORT"));
		var principal = new AuthenticatedUser(user, DEFAULT_USER_ID, DEFAULT_NAME, false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	private ResultActions perform(HttpMethod method, String uri, @Nullable String json)
			throws Exception {
		// @formatter:off
		var req = request(method, uri)
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(importUser()))
				.with(csrf())
				;
		// @formatter:on
		if ( json != null ) {
			req.contentType(MediaType.APPLICATION_JSON).content(json);
		}
		return mvc.perform(req);
	}

	private ResultActions performSubmit(String json, byte[] data) throws Exception {
		// @formatter:off
		return mvc.perform(multipart(JOBS_URL)
				.file(new MockMultipartFile("config", "", MediaType.APPLICATION_JSON_VALUE, json.getBytes()))
				.file(new MockMultipartFile("data", "data.csv", "text/csv", data))
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(importUser()))
				.with(csrf()));
		// @formatter:on
	}

	private static DatumImportInputFormatService inputService(String name) {
		final var result = mock(DatumImportInputFormatService.class);
		given(result.getLocalizedServiceInfo(any(Locale.class))).willReturn(
				new BasicLocalizedServiceInfo(randomString(), Locale.ENGLISH, name, null, null));
		return result;
	}

	@Test
	public void inputServices_sortedByName() throws Exception {
		// GIVEN
		final var services = List.of(inputService("C"), inputService("A"), inputService("B"));
		given(importBiz.availableInputFormatServices()).willReturn(services);

		// WHEN
		// @formatter:off
		perform(HttpMethod.GET, "/api/v1/sec/user/import/services/input", null)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[*].localizedName", contains("A", "B", "C")))
			;
		// @formatter:on
	}

	@Test
	public void submit() throws Exception {
		// GIVEN
		final String jobId = UUID.randomUUID().toString();
		given(importBiz.submitDatumImportRequest(any(), any()))
				.willReturn(new BasicDatumImportReceipt(jobId, DatumImportState.Staged, "g"));
		final byte[] data = randomString().getBytes();

		// WHEN
		// @formatter:off
		performSubmit("""
				{"name":"n", "stage":true, "batchSize":5, "groupKey":"g", "inputConfiguration":{
					"name":"i", "serviceIdentifier":"s", "timeZoneId":"Pacific/Auckland",
					"serviceProperties":{"headerRowCount":2, "dateFormat":"yyyy"}
				}}
				""", data)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data.jobId", is(jobId)))
			.andExpect(jsonPath("$.data.jobState", is("Staged")))
			.andExpect(jsonPath("$.data.groupKey", is("g")))
			;

		// THEN
		var requestCaptor = ArgumentCaptor.forClass(DatumImportRequest.class);
		var resourceCaptor = ArgumentCaptor.forClass(DatumImportResource.class);
		then(importBiz).should().submitDatumImportRequest(requestCaptor.capture(), resourceCaptor.capture());
		and.then(requestCaptor.getValue())
			.as("Request is for the active user")
			.returns(DEFAULT_USER_ID, from(DatumImportRequest::getUserId))
			.extracting(DatumImportRequest::getConfiguration)
			.as("Configuration from JSON")
			.returns("n", from(Configuration::getName))
			.returns(true, from(Configuration::isStage))
			.returns(5, from(Configuration::getBatchSize))
			.returns("g", from(Configuration::getGroupKey))
			.extracting(Configuration::getInputConfiguration)
			.as("Input configuration from JSON, for the active user")
			.returns(DEFAULT_USER_ID, from(InputConfiguration::getUserId))
			.returns("i", from(InputConfiguration::getName))
			.returns("s", from(InputConfiguration::getServiceIdentifier))
			.returns("Pacific/Auckland", from(InputConfiguration::getTimeZoneId))
			.returns(Map.of("headerRowCount", 2, "dateFormat", "yyyy"),
					from(InputConfiguration::getServiceProperties))
			;
		and.then(resourceCaptor.getValue().getInputStream())
			.as("Data provided")
			.hasBinaryContent(data)
			;
		// @formatter:on
	}

	@Test
	public void submit_onlyRequired() throws Exception {
		// GIVEN
		given(importBiz.submitDatumImportRequest(any(), any())).willReturn(new BasicDatumImportReceipt(
				UUID.randomUUID().toString(), DatumImportState.Queued, randomString()));

		// WHEN
		performSubmit("""
				{"name":"n", "stage":false, "inputConfiguration":{"serviceIdentifier":"s"}}
				""", new byte[0]).andExpect(status().isOk());

		// THEN
		// @formatter:off
		var requestCaptor = ArgumentCaptor.forClass(DatumImportRequest.class);
		then(importBiz).should().submitDatumImportRequest(requestCaptor.capture(), any());
		and.then(requestCaptor.getValue().getConfiguration())
			.returns("n", from(Configuration::getName))
			.returns(false, from(Configuration::isStage))
			.returns(null, from(Configuration::getBatchSize))
			.returns(null, from(Configuration::getGroupKey))
			.extracting(Configuration::getInputConfiguration)
			.returns("s", from(InputConfiguration::getServiceIdentifier))
			.returns(null, from(InputConfiguration::getName))
			.returns(null, from(InputConfiguration::getTimeZoneId))
			.returns(null, from(InputConfiguration::getServiceProperties))
			;
		// @formatter:on
	}

	@Test
	public void submit_invalid() throws Exception {
		// WHEN
		// @formatter:off
		performSubmit("{}", new byte[0])
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(
					"The Import Job name is required.",
					"The Import Job stage setting is required.",
					"The Input Format is required.")))
			;

		// THEN
		then(importBiz).should(never()).submitDatumImportRequest(any(), any());
		// @formatter:on
	}

	@Test
	public void update_invalid() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, JOBS_URL + '/' + UUID.randomUUID(), "{\"name\":null, \"stage\":null}")
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(
					"The Import Job name is required.",
					"The Import Job stage setting is required.",
					"The Input Format is required.")))
			;

		// THEN
		then(importBiz).should(never()).updateDatumImportJobConfigurationForUser(any(), any(), any());
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"serviceIdentifier\":null}", "{\"serviceIdentifier\":\" \"}" })
	public void noInputFormatService(String inputConfiguration) throws Exception {
		// GIVEN
		final String json = "{\"name\":\"n\", \"stage\":true, \"inputConfiguration\":%s}"
				.formatted(inputConfiguration);

		// WHEN
		for ( ResultActions result : new ResultActions[] { performSubmit(json, new byte[0]),
				perform(HttpMethod.POST, JOBS_URL + '/' + UUID.randomUUID(), json) } ) {
			// @formatter:off
			result
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.errors[*].message", contains(
						"The Input Format service ID is required.")))
				;
			// @formatter:on
		}

		// THEN
		then(importBiz).shouldHaveNoInteractions();
	}

	@Test
	public void submit_refusedByService() throws Exception {
		// GIVEN
		final var errors = new BeanPropertyBindingResult(null, "import");
		errors.reject("test.one", null, "The first problem.");
		errors.reject("test.two", null, "The second problem.");
		given(importBiz.submitDatumImportRequest(any(), any()))
				.willThrow(new ValidationException(errors));

		// WHEN
		// @formatter:off
		performSubmit("""
				{"name":"n", "stage":false, "inputConfiguration":{"serviceIdentifier":"s"}}
				""", new byte[0])
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", stringContainsInOrder(
					"The first problem.", "The second problem.")))
			;
		// @formatter:on
	}

	@Test
	public void update_unknown() throws Exception {
		// GIVEN
		final String jobId = UUID.randomUUID().toString();

		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, JOBS_URL + '/' + jobId, """
				{"name":"n", "stage":true, "inputConfiguration":{"serviceIdentifier":"s"}}
				""")
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;

		// THEN
		var configurationCaptor = ArgumentCaptor.forClass(Configuration.class);
		then(importBiz).should().updateDatumImportJobConfigurationForUser(eq(DEFAULT_USER_ID),
				eq(jobId), configurationCaptor.capture());
		and.then(configurationCaptor.getValue())
			.as("Configuration from JSON")
			.returns("n", from(Configuration::getName))
			.extracting(Configuration::getInputConfiguration)
			.returns("s", from(InputConfiguration::getServiceIdentifier))
			;
		// @formatter:on
	}

	@Test
	public void confirm_unknown() throws Exception {
		// GIVEN
		final String jobId = UUID.randomUUID().toString();

		// WHEN
		// @formatter:off
		perform(HttpMethod.POST, JOBS_URL + '/' + jobId + "/confirm", null)
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("UNKNOWN_OBJECT")))
			;

		// THEN
		then(importBiz).should().updateDatumImportJobStateForUser(DEFAULT_USER_ID, jobId,
				DatumImportState.Queued, Set.of(DatumImportState.Staged));
		// @formatter:on
	}

	@Test
	public void updateAndConfirm_notStaged() throws Exception {
		// GIVEN
		final String url = JOBS_URL + '/' + UUID.randomUUID();
		given(importBiz.updateDatumImportJobConfigurationForUser(any(), any(), any()))
				.willThrow(new DatumImportValidationException("Cannot update."));
		given(importBiz.updateDatumImportJobStateForUser(any(), any(), any(), any()))
				.willThrow(new DatumImportValidationException("Cannot confirm."));

		// THEN
		// @formatter:off
		perform(HttpMethod.POST, url, """
				{"name":"n", "stage":true, "inputConfiguration":{"serviceIdentifier":"s"}}
				""")
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("Cannot update.")))
			;
		perform(HttpMethod.POST, url + "/confirm", null)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is("Cannot confirm.")))
			;
		// @formatter:on
	}

	@Test
	public void delete_unknown() throws Exception {
		// WHEN
		// @formatter:off
		perform(HttpMethod.DELETE, JOBS_URL + '/' + UUID.randomUUID(), null)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success", is(true)))
			.andExpect(jsonPath("$.data").doesNotExist())
			;

		// THEN
		then(importBiz).should(never()).deleteDatumImportJobsForUser(any(), anySet(), anyBoolean());
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			GET,    x
			GET,    x/preview
			POST,   x/confirm
			POST,   x
			DELETE, x
			""")
	public void jobId_invalid(HttpMethod method, String path) throws Exception {
		// WHEN
		// @formatter:off
		perform(method, JOBS_URL + '/' + path, "{\"name\":\"n\", \"stage\":true}")
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.message", is("The 'jobId' value is not valid.")))
			;
		// @formatter:on
	}

}
