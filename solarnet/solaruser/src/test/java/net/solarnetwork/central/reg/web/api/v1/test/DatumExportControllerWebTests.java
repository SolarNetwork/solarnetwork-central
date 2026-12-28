/* ==================================================================
 * DatumExportControllerWebTests.java - 30 Sept 2026 9:12:04 am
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
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.apache.hc.client5.http.classic.HttpClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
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
import net.solarnetwork.central.datum.export.dest.http.HttpDatumExportDestinationService;
import net.solarnetwork.central.datum.export.domain.OutputCompressionType;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.reg.web.api.v1.DatumExportController;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.user.datum.export.biz.UserExportBiz;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * Web API level integration tests for the {@link DatumExportController} class.
 *
 * <p>
 * Some of these tests pin down the timestamp format the web layer accepts and
 * renders, using the {@code minimumExportDate} property of a datum export
 * configuration as a representative {@link Instant} property. SolarUser renders
 * timestamps with a space date/time separator, but accepts either a space or a
 * {@literal T} separator on input.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class DatumExportControllerWebTests extends AbstractJUnit5CentralTransactionalTest {

	/** The export configuration save URL. */
	private static final String CONFIGS_URL = "/api/v1/sec/user/export/configs";

	/** The ID the mock service assigns to a saved configuration. */
	private static final Long SAVED_ID = 1L;

	/** The creation date of a stored configuration. */
	private static final Instant STORED_DATE = Instant.parse("2026-01-02T03:04:05Z");

	/** The rendered form of {@link #STORED_DATE}. */
	private static final String STORED_DATE_RENDERED = "2026-01-02 03:04:05Z";

	/** The ID of the token a stored export was created with. */
	private static final String STORED_TOKEN_ID = "stored-token";

	/**
	 * The instant every variation in this test is expected to resolve to:
	 * 2026-03-01T10:30:49.346827Z.
	 */
	private static final Instant EXPECTED_DATE = Instant.parse("2026-03-01T10:30:49.346827Z");

	/** The rendered form of {@link #EXPECTED_DATE}, with a space separator. */
	private static final String EXPECTED_DATE_RENDERED = "2026-03-01 10:30:49.346827Z";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private UserExportBiz userExportBiz;

	/**
	 * Get an authentication for a user with the {@code ROLE_EXPORT} authority
	 * required by the datum export endpoints.
	 *
	 * @return the authentication
	 */
	private static Authentication exportUser() {
		var user = new User(DEFAULT_USERNAME, "password",
				AuthorityUtils.createAuthorityList("ROLE_USER", "ROLE_EXPORT"));
		var principal = new AuthenticatedUser(user, DEFAULT_USER_ID, DEFAULT_NAME, false);
		return new UsernamePasswordAuthenticationToken(principal, "password",
				principal.getAuthorities());
	}

	/**
	 * Get an export configuration request body with a given minimum export
	 * date.
	 *
	 * @param minimumExportDate
	 *        the minimum export date, as a JSON string value
	 * @return the request body
	 */
	private static String configJson(String minimumExportDate) {
		// @formatter:off
		return """
				{
					"name":"Test Export",
					"scheduleKey":"d",
					"minimumExportDate":"%s"
				}
				""".formatted(minimumExportDate);
		// @formatter:on
	}

	private MockHttpServletRequestBuilder saveConfigRequest(String json) {
		return saveRequest(CONFIGS_URL, json);
	}

	private MockHttpServletRequestBuilder saveRequest(String url, String json) {
		// @formatter:off
		return post(url)
				.content(json)
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
				.with(authentication(exportUser()))
				.with(csrf())
				;
		// @formatter:on
	}

	/**
	 * Get an export as it is stored, with configurations that can be told apart
	 * from the ones a request gives.
	 *
	 * @param minimumExportDate
	 *        the minimum export date
	 * @return the export
	 */
	private static UserDatumExportConfiguration storedExport(Instant minimumExportDate) {
		final var result = new UserDatumExportConfiguration(DEFAULT_USER_ID, SAVED_ID, STORED_DATE,
				"Stored Export", ScheduleType.Weekly, 0, minimumExportDate);
		result.setTokenId(STORED_TOKEN_ID);
		result.setUserDataConfiguration(
				new UserDataConfiguration(DEFAULT_USER_ID, 2L, STORED_DATE, "Stored Data", "data"));
		result.setUserOutputConfiguration(new UserOutputConfiguration(DEFAULT_USER_ID, 3L, STORED_DATE,
				"Stored Output", "output", OutputCompressionType.XZ));
		result.setUserDestinationConfiguration(new UserDestinationConfiguration(DEFAULT_USER_ID, 4L,
				STORED_DATE, "Stored Destination", "destination"));
		return result;
	}

	/**
	 * Mock saving an export, which can then be viewed.
	 */
	private void givenSaveExport() {
		given(userExportBiz.saveDatumExportConfiguration(any())).willReturn(SAVED_ID);
		given(userExportBiz.datumExportConfigurationForUser(DEFAULT_USER_ID, SAVED_ID))
				.willReturn(storedExport(EXPECTED_DATE));
	}

	@Test
	public void save_spaceDateTimeSeparator() throws Exception {
		// GIVEN
		givenSaveExport();

		// WHEN
		// @formatter:off
		mvc.perform(saveConfigRequest(configJson("2026-03-01 10:30:49.346827Z")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			;
		// @formatter:on

		// THEN
		// @formatter:off
		var exportConfigCaptor = ArgumentCaptor.forClass(UserDatumExportConfiguration.class);
		then(userExportBiz).should().saveDatumExportConfiguration(exportConfigCaptor.capture());

		and.then(exportConfigCaptor.getValue())
			.as("The space date/time separator is accepted on input")
			.returns(EXPECTED_DATE, from(UserDatumExportConfiguration::getMinimumExportDate))
			;
		// @formatter:on
	}

	/**
	 * The service chooses the date of an export that is saved without one.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "", ",\"minimumExportDate\":null" })
	public void save_noDate(String dateJson) throws Exception {
		// GIVEN
		givenSaveExport();

		// WHEN
		// @formatter:off
		mvc.perform(saveConfigRequest("""
				{"name":"Test Export","scheduleKey":"m"%s}
				""".formatted(dateJson)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			;
		// @formatter:on

		// THEN
		// @formatter:off
		var exportConfigCaptor = ArgumentCaptor.forClass(UserDatumExportConfiguration.class);
		then(userExportBiz).should().saveDatumExportConfiguration(exportConfigCaptor.capture());

		and.then(exportConfigCaptor.getValue())
			.as("No date is made up from the current time")
			.returns(null, from(UserDatumExportConfiguration::getMinimumExportDate))
			;
		// @formatter:on
	}

	@Test
	public void save_tDateTimeSeparator() throws Exception {
		// GIVEN
		givenSaveExport();

		// WHEN
		// the ISO 8601 "T" date/time separator is accepted as well
		// @formatter:off
		mvc.perform(saveConfigRequest(configJson("2026-03-01T10:30:49.346827Z")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			;
		// @formatter:on

		// THEN
		// @formatter:off
		var exportConfigCaptor = ArgumentCaptor.forClass(UserDatumExportConfiguration.class);
		then(userExportBiz).should().saveDatumExportConfiguration(exportConfigCaptor.capture());

		and.then(exportConfigCaptor.getValue())
			.as("The T date/time separator is accepted on input, and parses to the same instant")
			.returns(EXPECTED_DATE, from(UserDatumExportConfiguration::getMinimumExportDate))
			;
		// @formatter:on
	}

	@Test
	public void save_offsetDateTimeAccepted() throws Exception {
		// GIVEN
		givenSaveExport();

		// WHEN
		// a UTC offset other than Z is accepted, and normalized to UTC
		// @formatter:off
		mvc.perform(saveConfigRequest(configJson("2026-03-01T23:30:49.346827+13:00")))
			.andExpect(status().isOk())
			;
		// @formatter:on

		// THEN
		// @formatter:off
		var exportConfigCaptor = ArgumentCaptor.forClass(UserDatumExportConfiguration.class);
		then(userExportBiz).should().saveDatumExportConfiguration(exportConfigCaptor.capture());

		and.then(exportConfigCaptor.getValue())
			.as("An offset date/time is accepted on input, and normalized to UTC")
			.returns(EXPECTED_DATE, from(UserDatumExportConfiguration::getMinimumExportDate))
			;
		// @formatter:on
	}

	@Test
	public void save_responseRendersSpaceDateTimeSeparator() throws Exception {
		// GIVEN
		givenSaveExport();

		// WHEN
		// post using the T separator, to show the response format does not
		// depend on the format used on input
		// @formatter:off
		mvc.perform(saveConfigRequest(configJson("2026-03-01T10:30:49.346827Z")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.minimumExportDate").value(EXPECTED_DATE_RENDERED))
			;
		// @formatter:on
	}

	@Test
	public void save_responseIsStoredExport() throws Exception {
		// GIVEN
		givenSaveExport();

		// WHEN
		// @formatter:off
		mvc.perform(saveConfigRequest(configJson("2026-03-01T10:30:49.346827Z")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.id").value(SAVED_ID))
			.andExpect(jsonPath("$.data.created").value(STORED_DATE_RENDERED))
			.andExpect(jsonPath("$.data.userId").value(DEFAULT_USER_ID))
			.andExpect(jsonPath("$.data.name").value("Stored Export"))
			.andExpect(jsonPath("$.data.scheduleKey").value("w"))
			.andExpect(jsonPath("$.data.tokenId").value(STORED_TOKEN_ID))
			.andExpect(jsonPath("$.data.dataConfigurationId").value(2))
			.andExpect(jsonPath("$.data.outputConfigurationId").value(3))
			.andExpect(jsonPath("$.data.destinationConfigurationId").value(4))
			.andExpect(jsonPath("$.data.dataConfiguration").doesNotExist())
			.andExpect(jsonPath("$.data.outputConfiguration").doesNotExist())
			.andExpect(jsonPath("$.data.destinationConfiguration").doesNotExist())
			;
		// @formatter:on
	}

	@Test
	public void save_updateWithPathId() throws Exception {
		// GIVEN
		givenSaveExport();

		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + "/" + SAVED_ID, """
				{"id":99, "name":"Test Export", "scheduleKey":"d"}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.created").value(STORED_DATE_RENDERED))
			.andExpect(jsonPath("$.data.tokenId").value(STORED_TOKEN_ID))
			;

		// THEN
		var exportConfigCaptor = ArgumentCaptor.forClass(UserDatumExportConfiguration.class);
		then(userExportBiz).should().saveDatumExportConfiguration(exportConfigCaptor.capture());

		and.then(exportConfigCaptor.getValue())
			.as("The ID in the path is updated, whatever the body has")
			.returns(SAVED_ID, from(UserDatumExportConfiguration::getConfigId))
			;
		// @formatter:on
	}

	@Test
	public void list_exportHasTokenId() throws Exception {
		// GIVEN
		given(userExportBiz.datumExportsForUser(DEFAULT_USER_ID))
				.willReturn(List.of(storedExport(EXPECTED_DATE)));

		// WHEN
		// @formatter:off
		mvc.perform(get(CONFIGS_URL).accept(MediaType.APPLICATION_JSON)
				.with(authentication(exportUser())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.datumExportConfigs[0].id").value(SAVED_ID))
			.andExpect(jsonPath("$.data.datumExportConfigs[0].tokenId").value(STORED_TOKEN_ID))
			;
		// @formatter:on
	}

	@Test
	public void saveData_responseIsStoredConfiguration() throws Exception {
		// GIVEN
		final var filter = new DatumFilterCommand();
		filter.setAggregation(Aggregation.Day);
		final var stored = new UserDataConfiguration(DEFAULT_USER_ID, SAVED_ID, STORED_DATE,
				"Stored Data", "data");
		stored.setFilter(filter);
		given(userExportBiz.saveConfiguration(any())).willReturn(SAVED_ID);
		given(userExportBiz.configurationForUser(DEFAULT_USER_ID, UserDataConfiguration.class, SAVED_ID))
				.willReturn(stored);

		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + "/data", """
				{"id":1, "name":"Test", "serviceIdentifier":"data", "datumFilter":{"nodeIds":[1]}}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.created").value(STORED_DATE_RENDERED))
			.andExpect(jsonPath("$.data.name").value("Stored Data"))
			.andExpect(jsonPath("$.data.datumFilter.aggregationKey").value("d"))
			;
		// @formatter:on
	}

	@Test
	public void saveOutput_responseIsStoredConfiguration() throws Exception {
		// GIVEN
		given(userExportBiz.saveConfiguration(any())).willReturn(SAVED_ID);
		given(userExportBiz.configurationForUser(DEFAULT_USER_ID, UserOutputConfiguration.class,
				SAVED_ID))
						.willReturn(new UserOutputConfiguration(DEFAULT_USER_ID, SAVED_ID, STORED_DATE,
								"Stored Output", "output", OutputCompressionType.XZ));

		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + "/output", """
				{"id":1, "name":"Test", "serviceIdentifier":"output", "compressionTypeKey":"n"}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.created").value(STORED_DATE_RENDERED))
			.andExpect(jsonPath("$.data.name").value("Stored Output"))
			.andExpect(jsonPath("$.data.compressionTypeKey").value("x"))
			;
		// @formatter:on
	}

	@Test
	public void saveDestination_responseIsStoredConfiguration_secretsMasked() throws Exception {
		// GIVEN
		final var service = new HttpDatumExportDestinationService(mock(HttpClient.class));
		given(userExportBiz.availableDestinationServices()).willReturn(List.of(service));
		final var stored = new UserDestinationConfiguration(DEFAULT_USER_ID, SAVED_ID, STORED_DATE,
				"Stored Destination", service.getId());
		stored.setServiceProps(Map.of("url", "http://example.com/", "password", "encrypted"));
		given(userExportBiz.saveConfiguration(any())).willReturn(SAVED_ID);
		given(userExportBiz.configurationForUser(DEFAULT_USER_ID, UserDestinationConfiguration.class,
				SAVED_ID)).willReturn(stored);

		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + "/destination", """
				{"id":1, "name":"Test", "serviceIdentifier":"%s", "serviceProperties":{"password":"secret"}}
				""".formatted(service.getId())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.created").value(STORED_DATE_RENDERED))
			.andExpect(jsonPath("$.data.name").value("Stored Destination"))
			.andExpect(jsonPath("$.data.serviceProperties.url").value("http://example.com/"))
			.andExpect(jsonPath("$.data.serviceProperties.password").value(startsWith("{SSHA-256}")))
			;
		// @formatter:on
	}

	/**
	 * The date of an export can be changed whatever its schedule is, with or
	 * without a time.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Hourly  | 2026-03-04 10:00          | 2026-03-04T10:00
			Hourly  | 2026-03-04 10:00:00       | 2026-03-04T10:00
			Hourly  | 2026-03-04                | 2026-03-04T00:00
			Daily   | 2026-03-04                | 2026-03-04T00:00
			Daily   | 2026-03-04 10:00          | 2026-03-04T10:00
			Weekly  | 2026-03-04                | 2026-03-04T00:00
			Monthly | 2026-03-04 00:00:00       | 2026-03-04T00:00
			""")
	public void updateDate(ScheduleType schedule, String date, LocalDateTime expected) throws Exception {
		// GIVEN
		final var stored = new UserDatumExportConfiguration(DEFAULT_USER_ID, SAVED_ID, STORED_DATE,
				"Stored Export", schedule, 0, EXPECTED_DATE);
		stored.setTimeZoneId("Pacific/Auckland");
		final var saved = new UserDatumExportConfiguration(DEFAULT_USER_ID, SAVED_ID, STORED_DATE,
				"Stored Export", schedule, 0, Instant.parse("2026-02-28T11:00:00Z"));
		saved.setTimeZoneId("Pacific/Auckland");
		given(userExportBiz.datumExportConfigurationForUser(DEFAULT_USER_ID, SAVED_ID))
				.willReturn(stored, saved);
		given(userExportBiz.saveDatumExportConfiguration(any())).willReturn(SAVED_ID);

		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + "/" + SAVED_ID + "/date", """
				{"id":"1", "name":"Stored Export", "startingExportDate":"%s"}
				""".formatted(date)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data").value("2026-03-01 00:00:00"))
			;
		// @formatter:on

		// THEN
		// @formatter:off
		var exportConfigCaptor = ArgumentCaptor.forClass(UserDatumExportConfiguration.class);
		then(userExportBiz).should().saveDatumExportConfiguration(exportConfigCaptor.capture());

		and.then(exportConfigCaptor.getValue())
			.as("The date is one in the time zone of the account")
			.returns(expected, from(UserDatumExportConfiguration::getStartingExportDate))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "tomorrow", "2026-13-01", "2026-03-04 25:00", "2026-03-04 10" })
	public void updateDate_notADate(String date) throws Exception {
		// GIVEN
		given(userExportBiz.datumExportConfigurationForUser(DEFAULT_USER_ID, SAVED_ID))
				.willReturn(storedExport(EXPECTED_DATE));

		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + "/" + SAVED_ID + "/date", """
				{"startingExportDate":"%s"}
				""".formatted(date)))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success").value(false))
			;
		// @formatter:on

		// THEN
		then(userExportBiz).should(never()).saveDatumExportConfiguration(any());
	}

	private static final String ADHOC_REFERENCE_URL = "/api/v1/sec/user/export/adhocRef";

	/**
	 * An ad hoc export can only use saved configurations that exist.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "output", "destination" })
	public void submitAdhocReference_unknownConfiguration(String unknown) throws Exception {
		// GIVEN
		final var output = new UserOutputConfiguration(DEFAULT_USER_ID, 2L, STORED_DATE, "Output",
				"test", OutputCompressionType.None);
		given(userExportBiz.configurationForUser(DEFAULT_USER_ID, UserOutputConfiguration.class, 2L))
				.willReturn("output".equals(unknown) ? null : output);
		final var destination = new UserDestinationConfiguration(DEFAULT_USER_ID, 3L, STORED_DATE,
				"Destination", "test");
		given(userExportBiz.configurationForUser(DEFAULT_USER_ID, UserDestinationConfiguration.class,
				3L)).willReturn("destination".equals(unknown) ? null : destination);

		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(ADHOC_REFERENCE_URL, """
				{
					"name":"Test",
					"dataConfiguration":{
						"datumFilter":{"startDate":"2026-01-01 00:00","endDate":"2026-02-01 00:00"}
					},
					"outputConfigurationId":2,
					"destinationConfigurationId":3
				}
				"""))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value("UNKNOWN_OBJECT"))
			;
		// @formatter:on

		// THEN
		then(userExportBiz).should(never()).saveAdhocDatumExportTaskForConfiguration(any());
	}

	private static Stream<Arguments> missingDates() {
		final String required = "The Export Job starting date is required.";
		final String empty = "The Export Job starting date must not be empty.";
		// @formatter:off
		return Stream.of(
				Arguments.of("{}", List.of(required, empty)),
				Arguments.of("""
						{"startingExportDate":null}
						""", List.of(required, empty)),
				Arguments.of("""
						{"minimumExportDate":"2026-03-04 10:00:00Z"}
						""", List.of(required, empty)),
				Arguments.of("""
						{"startingExportDate":""}
						""", List.of(empty)),
				Arguments.of("""
						{"startingExportDate":" "}
						""", List.of(empty))
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("missingDates")
	public void updateDate_noDate(String json, List<String> messages) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + "/" + SAVED_ID + "/date", json))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code").value("VAL.00004"))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(messages.toArray())))
			;
		// @formatter:on

		// THEN
		then(userExportBiz).should(never()).saveDatumExportConfiguration(any());
	}

	@Test
	public void updateDate_unknownExport() throws Exception {
		// GIVEN
		given(userExportBiz.datumExportConfigurationForUser(DEFAULT_USER_ID, SAVED_ID)).willReturn(null);

		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + "/" + SAVED_ID + "/date", """
				{"startingExportDate":"2026-03-01 10:00"}
				"""))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value("UNKNOWN_OBJECT"))
			;
		// @formatter:on
	}

	private static Stream<Arguments> invalidKeys() {
		// @formatter:off
		return Stream.of(
				Arguments.of("/configs", """
						{"name":"Test", "scheduleKey":"z"}
						""", "scheduleKey"),
				Arguments.of("/configs", """
						{"name":"Test", "scheduleKey":"D"}
						""", "scheduleKey"),
				Arguments.of("/configs/1", """
						{"name":"Test", "scheduleKey":" "}
						""", "scheduleKey"),
				Arguments.of("/configs/output", """
						{"name":"Test", "serviceIdentifier":"test", "compressionTypeKey":"z"}
						""", "compressionTypeKey"),
				Arguments.of("/adhoc", """
						{"name":"Test", "outputConfiguration":{"compressionTypeKey":"z"}}
						""", "outputConfiguration.compressionTypeKey")
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("invalidKeys")
	public void save_invalidKey(String path, String json, String property) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(saveRequest("/api/v1/sec/user/export" + path, json))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.message").value("The '%s' value is not valid.".formatted(property)))
			;
		// @formatter:on

		// THEN
		then(userExportBiz).shouldHaveNoInteractions();
	}

	private static Stream<Arguments> invalidConfigurations() {
		final String long65 = "x".repeat(65);
		final String long129 = "x".repeat(129);
		// @formatter:off
		return Stream.of(
				Arguments.of("", "{}", List.of(
						"The Export Job name is required.",
						"The Export Job name must not be empty.",
						"The Export Job schedule is required.")),
				Arguments.of("/1", """
						{"name":"", "scheduleKey":"d"}
						""", List.of(
						"The Export Job name must not be empty.")),
				Arguments.of("", """
						{"name":"%s", "scheduleKey":"d"}
						""".formatted(long65), List.of(
						"The Export Job name must be no more than 64 characters long.")),
				Arguments.of("/data", "{}", List.of(
						"The Export Data Set name is required.",
						"The Export Data Set name must not be empty.",
						"The Export Data Set service ID is required.",
						"The Export Data Set service ID must not be empty.")),
				Arguments.of("/data", """
						{"name":"", "serviceIdentifier":""}
						""", List.of(
						"The Export Data Set name must not be empty.",
						"The Export Data Set service ID must not be empty.")),
				Arguments.of("/data", """
						{"name":"%s", "serviceIdentifier":"%s"}
						""".formatted(long65, long129), List.of(
						"The Export Data Set name must be no more than 64 characters long.",
						"The Export Data Set service ID must be no more than 128 characters long.")),
				Arguments.of("/output", "{}", List.of(
						"The Export Format name is required.",
						"The Export Format name must not be empty.",
						"The Export Format service ID is required.",
						"The Export Format service ID must not be empty.",
						"The Export Format compression type is required.")),
				Arguments.of("/output", """
						{"name":"%s", "serviceIdentifier":"%s", "compressionTypeKey":"n"}
						""".formatted(long65, long129), List.of(
						"The Export Format name must be no more than 64 characters long.",
						"The Export Format service ID must be no more than 128 characters long.")),
				Arguments.of("/destination", "{}", List.of(
						"The Export Destination name is required.",
						"The Export Destination name must not be empty.",
						"The Export Destination service ID is required.",
						"The Export Destination service ID must not be empty.")),
				Arguments.of("/destination", """
						{"name":"%s", "serviceIdentifier":"%s"}
						""".formatted(long65, long129), List.of(
						"The Export Destination name must be no more than 64 characters long.",
						"The Export Destination service ID must be no more than 128 characters long."))
			);
		// @formatter:on
	}

	@ParameterizedTest(name = "[{index}] {0} {2}")
	@MethodSource("invalidConfigurations")
	public void save_invalid(String path, String json, List<String> messages) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(saveRequest(CONFIGS_URL + path, json))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code").value("VAL.00004"))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(messages.toArray())))
			;
		// @formatter:on

		// THEN
		then(userExportBiz).should(never()).saveDatumExportConfiguration(any());
		then(userExportBiz).should(never()).saveConfiguration(any());
	}

}
