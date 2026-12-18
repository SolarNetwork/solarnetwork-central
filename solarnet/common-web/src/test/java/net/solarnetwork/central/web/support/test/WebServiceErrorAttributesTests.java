/* ==================================================================
 * WebServiceErrorAttributesTests.java - 19/12/2026 9:15:00 AM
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

package net.solarnetwork.central.web.support.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.web.support.WebServiceErrorAttributes;
import net.solarnetwork.web.jakarta.support.SimpleXmlHttpMessageConverter;

/**
 * Test cases for the {@link WebServiceErrorAttributes} class.
 *
 * @author matt
 * @version 1.0
 */
public class WebServiceErrorAttributesTests {

	private static final String CERTIFICATE_TYPE = "application/x-pkcs12";

	private WebServiceErrorAttributes errorAttributes;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;

	@BeforeEach
	public void setup() {
		errorAttributes = new WebServiceErrorAttributes();
		request = new MockHttpServletRequest("GET", "/api/v1/sec/nodes/cert/1");
		response = new MockHttpServletResponse();
		givenConverters(new JacksonJsonHttpMessageConverter(), new SimpleXmlHttpMessageConverter());
	}

	private void givenConverters(HttpMessageConverter<?>... converters) {
		var adapter = new RequestMappingHandlerAdapter();
		adapter.setMessageConverters(List.of(converters));
		var beanFactory = new StaticListableBeanFactory(Map.of("handlerAdapter", adapter));
		errorAttributes
				.setHandlerAdapters(beanFactory.getBeanProvider(RequestMappingHandlerAdapter.class));
	}

	private void resolve(Exception e) {
		then(errorAttributes.resolveException(request, response, null, e))
				.as("Exception left to the other resolvers").isNull();
	}

	@Test
	public void unwritableAccept() {
		// GIVEN
		request.addHeader(HttpHeaders.ACCEPT, CERTIFICATE_TYPE);
		AuthorizationException e = new AuthorizationException(
				AuthorizationException.Reason.ACCESS_DENIED, 1L);

		// WHEN
		resolve(e);

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("JSON preset as no converter can write an error as the accepted type")
			.isEqualTo(MediaType.APPLICATION_JSON_VALUE)
			;
		then(errorAttributes.getError(new ServletWebRequest(request)))
			.as("Error still stored for the error attributes")
			.isSameAs(e)
			;
		// @formatter:on
	}

	@Test
	public void unwritableAccept_severalTypes() {
		// GIVEN
		request.addHeader(HttpHeaders.ACCEPT, CERTIFICATE_TYPE + ", application/octet-stream");

		// WHEN
		resolve(new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, 1L));

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("JSON preset as no converter can write an error as any accepted type")
			.isEqualTo(MediaType.APPLICATION_JSON_VALUE)
			;
		// @formatter:on
	}

	@Test
	public void jsonAccept() {
		// GIVEN
		request.addHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);

		// WHEN
		resolve(new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, 1L));

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("Content type left to content negotiation")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void otherWritableAccept() {
		// GIVEN
		request.addHeader(HttpHeaders.ACCEPT, CERTIFICATE_TYPE + ", text/xml;q=0.5");

		// WHEN
		resolve(new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, 1L));

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("Content type left to content negotiation, as XML can be written")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void wildcardAccept() {
		// GIVEN
		request.addHeader(HttpHeaders.ACCEPT, CERTIFICATE_TYPE + ", */*;q=0.1");

		// WHEN
		resolve(new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, 1L));

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("Content type left to content negotiation")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void noAccept() {
		// WHEN
		resolve(new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, 1L));

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("Content type left to content negotiation")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void invalidAccept() {
		// GIVEN
		request.addHeader(HttpHeaders.ACCEPT, "not a media type");

		// WHEN
		resolve(new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, 1L));

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("Content type left to content negotiation")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void contentTypeAlreadySet() {
		// GIVEN
		request.addHeader(HttpHeaders.ACCEPT, CERTIFICATE_TYPE);
		response.setContentType("text/csv");

		// WHEN
		resolve(new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, 1L));

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("Content type set by the handler is kept")
			.isEqualTo("text/csv")
			;
		// @formatter:on
	}

	@Test
	public void committed() throws Exception {
		// GIVEN
		request.addHeader(HttpHeaders.ACCEPT, CERTIFICATE_TYPE);
		response.flushBuffer();

		// WHEN
		resolve(new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, 1L));

		// THEN
		// @formatter:off
		then(response.getContentType())
			.as("Committed response left alone")
			.isNull()
			;
		// @formatter:on
	}

}
