/* ==================================================================
 * DogtagPKIBizHttpTests.java - 7/12/2026 7:15:00 pm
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

package net.solarnetwork.central.user.pki.dogtag.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.security.AuthenticatedUser;
import net.solarnetwork.central.user.pki.dogtag.DogtagPKIBiz;
import net.solarnetwork.service.CertificateService;
import net.solarnetwork.service.PingTest;

/**
 * Test cases for the HTTP requests the {@link DogtagPKIBiz} class makes.
 *
 * <p>
 * The {@code Accept} and {@code Content-Type} values are those
 * {@code RestTemplate} sent, apart from the form content type (see
 * {@link #submitCSR()}).
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class DogtagPKIBizHttpTests {

	private static final String BASE_URL = "https://ca.example.com:8443";

	private static final String XML_ACCEPT = "application/xml, text/xml, application/json, application/cbor, application/yaml, application/*+xml, application/*+json";

	private static final String JSON_ACCEPT = "application/json, application/cbor, application/yaml, application/*+json";

	@Mock
	private CertificateService certificateService;

	@Mock
	private X509Certificate certificate;

	@Mock
	private PrivateKey privateKey;

	private MockRestServiceServer server;
	private DogtagPKIBiz biz;

	@BeforeEach
	public void setup() {
		RestClient.Builder restClient = RestClient.builder();
		server = MockRestServiceServer.bindTo(restClient).build();
		biz = new DogtagPKIBiz(certificateService, restClient.build(), BASE_URL);
	}

	@AfterEach
	public void teardown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	public void pingTest_certRequestProfile() throws Exception {
		// GIVEN
		biz.setDogtagVersionValue("10.6.0");

		// @formatter:off
		server.expect(once(), requestTo(BASE_URL + "/ca/rest/certrequests/profiles/SolarNode"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.ACCEPT, XML_ACCEPT))
				.andRespond(withSuccess("""
						<CertEnrollmentRequest><ProfileID>SolarNode</ProfileID></CertEnrollmentRequest>
						""", MediaType.APPLICATION_XML));
		// @formatter:on

		// WHEN
		PingTest.Result result = biz.performPingTest();

		// THEN
		server.verify();

		// @formatter:off
		then(result)
			.as("Ping test succeeds from XML profile in response")
			.returns(true, from(PingTest.Result::isSuccess))
			.as("Message names the profile")
			.returns("Profile SolarNode available.", from(PingTest.Result::getMessage))
			;
		// @formatter:on
	}

	@Test
	public void pingTest_agentProfile() throws Exception {
		// GIVEN
		biz.setDogtagVersionValue("10.0.0");

		// @formatter:off
		server.expect(once(), requestTo(BASE_URL + "/ca/rest/certrequests/profiles/SolarNode"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withResourceNotFound());
		server.expect(once(), requestTo(BASE_URL + "/ca/rest/agent/profiles/SolarNode"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.ACCEPT, XML_ACCEPT))
				.andRespond(withSuccess("""
						<ProfileData><id>SolarNode</id><isEnabled>true</isEnabled></ProfileData>
						""", MediaType.APPLICATION_XML));
		// @formatter:on

		// WHEN
		PingTest.Result result = biz.performPingTest();

		// THEN
		server.verify();

		// @formatter:off
		then(result)
			.as("Ping test succeeds from agent profile after 404 for certificate request profile")
			.returns(true, from(PingTest.Result::isSuccess))
			.as("Message names the profile")
			.returns("Profile SolarNode available.", from(PingTest.Result::getMessage))
			;
		// @formatter:on
	}

	/**
	 * Submit a CSR as a URL-encoded form.
	 *
	 * <p>
	 * {@code RestTemplate} with Spring 7.1 would send
	 * {@code multipart/form-data} here; Spring 7.0 sent a URL-encoded form,
	 * which this keeps.
	 * </p>
	 */
	@Test
	public void submitCSR() {
		// GIVEN
		User userDetails = new User("test@localhost", "foobar", AuthorityUtils.NO_AUTHORITIES);
		AuthenticatedUser user = new AuthenticatedUser(userDetails, -1L, "Test User", false);
		SecurityContextHolder.getContext()
				.setAuthentication(new TestingAuthenticationToken(user, "foobar", "ROLE_USER"));

		final String csr = "MIIC+/test=";
		given(certificateService.generatePKCS10CertificateRequestString(certificate, privateKey))
				.willReturn(csr);

		MultiValueMap<String, String> expectedForm = new LinkedMultiValueMap<>(6);
		expectedForm.add("xmlOutput", "true");
		expectedForm.add("profileId", "SolarNode");
		expectedForm.add("requestor_name", "Test User");
		expectedForm.add("requestor_email", "test@localhost");
		expectedForm.add("cert_request_type", "pkcs10");
		expectedForm.add("cert_request", csr);

		// @formatter:off
		server.expect(once(), requestTo(BASE_URL + "/ca/ee/ca/profileSubmit"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(HttpHeaders.ACCEPT, XML_ACCEPT))
				.andExpect(content().contentType(MediaType.APPLICATION_FORM_URLENCODED))
				.andExpect(content().formData(expectedForm))
				.andRespond(withSuccess("""
						<XMLResponse><Status>0</Status><RequestId> 123 </RequestId></XMLResponse>
						""", MediaType.APPLICATION_XML));
		// @formatter:on

		// WHEN
		String result = biz.submitCSR(certificate, privateKey);

		// THEN
		server.verify();

		// @formatter:off
		then(result)
			.as("Request ID from XML response, trimmed")
			.isEqualTo("123")
			;
		// @formatter:on
	}

	@Test
	public void approveCSR_json() {
		// GIVEN
		biz.setDogtagVersionValue("11.0.0");

		final String reqId = "123";
		final String agentReqJson = """
				{"requestID":"0x7b","requestStatus":"pending","requestType":"enrollment"}
				""";
		final String certUrl = BASE_URL + "/ca/rest/certs/0x1a";

		// @formatter:off
		server.expect(once(), requestTo(BASE_URL + "/ca/rest/agent/certrequests/" + reqId))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.ACCEPT, JSON_ACCEPT))
				.andRespond(withSuccess(agentReqJson, MediaType.APPLICATION_JSON));
		server.expect(once(), requestTo(BASE_URL + "/ca/rest/agent/certrequests/" + reqId + "/approve"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(HttpHeaders.ACCEPT, JSON_ACCEPT))
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(content().json(agentReqJson, JsonCompareMode.STRICT))
				.andRespond(withNoContent());
		server.expect(once(), requestTo(BASE_URL + "/ca/rest/certrequests/" + reqId))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.ACCEPT, JSON_ACCEPT))
				.andRespond(withSuccess("""
						{"requestStatus":"complete","certURL":"%s","requestURL":"%s"}
						""".formatted(certUrl, BASE_URL + "/ca/rest/certrequests/" + reqId),
						MediaType.APPLICATION_JSON));
		server.expect(once(), requestTo(certUrl))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.ACCEPT, JSON_ACCEPT))
				.andRespond(withSuccess("""
						{"id":"0x1a","PKCS7CertChain":"PKCS7"}
						""", MediaType.APPLICATION_JSON));
		// @formatter:on

		final X509Certificate[] chain = new X509Certificate[] { certificate };
		given(certificateService.parsePKCS7CertificateChainString("PKCS7")).willReturn(chain);

		// WHEN
		X509Certificate[] result = biz.approveCSR(reqId);

		// THEN
		server.verify();

		// @formatter:off
		then(result)
			.as("Certificate chain parsed from PKCS7 value in certificate response")
			.isSameAs(chain)
			;
		// @formatter:on
	}

}
