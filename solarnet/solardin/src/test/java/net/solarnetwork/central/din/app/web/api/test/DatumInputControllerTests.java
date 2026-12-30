/* ==================================================================
 * DatumInputControllerTests.java - 30/12/2026 4:40:00 pm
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

package net.solarnetwork.central.din.app.web.api.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.commons.io.input.BoundedInputStream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.MimeType;
import net.solarnetwork.central.din.app.web.api.DatumInputController;
import net.solarnetwork.central.din.biz.DatumInputEndpointBiz;
import net.solarnetwork.central.din.security.AuthenticatedEndpointCredentials;
import net.solarnetwork.central.din.security.SecurityUtils;

/**
 * Test cases for the {@link DatumInputController} class.
 *
 * <p>
 * See {@link DatumInputControllerServerTests} for form data, which a mock
 * request handles in another way than a server does.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DatumInputControllerTests {

	private static final long MAX_INPUT_LENGTH = 8196L;

	private static final String CONTENT = "Hello, world.";

	@Mock
	private DatumInputEndpointBiz inputBiz;

	@Captor
	private ArgumentCaptor<InputStream> inputCaptor;

	private Long userId;
	private UUID endpointId;
	private MockMvc mvc;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		endpointId = UUID.randomUUID();
		mvc = MockMvcBuilders.standaloneSetup(new DatumInputController(inputBiz, MAX_INPUT_LENGTH))
				.build();

		final var user = new AuthenticatedEndpointCredentials(userId, endpointId, randomString(),
				randomString(), true, false);
		SecurityContextHolder.getContext().setAuthentication(
				new TestingAuthenticationToken(user, user.getUsername(), SecurityUtils.ROLE_DIN));
	}

	@AfterEach
	public void teardown() {
		SecurityContextHolder.clearContext();
	}

	private ResultActions postContent(@Nullable String contentType) throws Exception {
		final MockHttpServletRequestBuilder req = post(
				"/api/v1/datum/endpoint/{endpointId}?nodeId=1&sourceId=a", endpointId)
						.content(CONTENT.getBytes(UTF_8));
		if ( contentType != null ) {
			req.header(HttpHeaders.CONTENT_TYPE, contentType);
		}
		return mvc.perform(req);
	}

	private void thenContentImportedAs(String contentType) throws Exception {
		// @formatter:off
		then(inputBiz).should().importDatum(eq(userId), eq(endpointId),
				eq(MimeType.valueOf(contentType)), inputCaptor.capture(),
				eq(Map.of("nodeId", "1", "sourceId", "a")));

		and.then(inputCaptor.getValue())
			.as("Is size-limited input stream")
			.asInstanceOf(type(BoundedInputStream.class))
			.returns(MAX_INPUT_LENGTH, from(BoundedInputStream::getMaxCount))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "application/json", "application/foo+json", "text/xml", "application/xml",
			"text/plain", "application/octet-stream", "foo/bar" })
	public void contentType(String contentType) throws Exception {
		// GIVEN
		given(inputBiz.importDatum(any(), any(), any(), any(), any())).willReturn(List.of());

		// WHEN
		postContent(contentType).andExpect(status().isOk());

		// THEN
		thenContentImportedAs(contentType);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void contentType_none(@Nullable String contentType) throws Exception {
		// GIVEN
		given(inputBiz.importDatum(any(), any(), any(), any(), any())).willReturn(List.of());

		// WHEN
		postContent(contentType).andExpect(status().isOk());

		// THEN
		thenContentImportedAs("application/octet-stream");
	}

}
