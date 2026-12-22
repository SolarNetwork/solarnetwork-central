/* ==================================================================
 * ResponseLengthUserServiceFilter.java - 5/05/2025 3:55:45 pm
 *
 * Copyright 2025 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.springframework.http.HttpMethod.GET;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.servlet.AsyncContext;
import jakarta.servlet.Filter;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import net.solarnetwork.central.biz.UserServiceAuditor;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.support.ResponseLengthUserServiceFilter;

/**
 * Test cases for the {@link ResponseLengthUserServiceFilter} class.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class ResponseLengthUserServiceFilterTests {

	@Mock
	private UserServiceAuditor auditor;

	@Mock
	private Filter nextFilter;

	@Mock
	private Servlet servlet;

	@Captor
	private ArgumentCaptor<ServletResponse> responseCaptor;

	@Captor
	private ArgumentCaptor<Integer> countCaptor;

	private Long userId;
	private String username;
	private String serviceName;
	private ResponseLengthUserServiceFilter filter;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		username = randomString();
		serviceName = randomString().substring(0, 4);
		filter = new ResponseLengthUserServiceFilter(auditor, serviceName);
	}

	@AfterEach
	public void teardown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	public void writeBytes() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet, nextFilter);

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// THEN
		then(nextFilter).should().doFilter(same(req), responseCaptor.capture(), same(chain));

		// some response is generated, then stream closed
		final String[] data = new String[] { randomString(), randomString(), randomString() };
		int writtenCount = 0;
		try (ServletOutputStream out = responseCaptor.getValue().getOutputStream()) {
			for ( String s : data ) {
				byte[] b = s.getBytes(StandardCharsets.UTF_8);
				out.write(b);
				writtenCount += b.length;
			}
		}

		then(auditor).should(atLeastOnce()).auditUserService(eq(userId), eq(serviceName),
				countCaptor.capture());

		int countTotal = countCaptor.getAllValues().stream().mapToInt(Integer::intValue).sum();
		and.then(countTotal).as("Audit total for total bytes written").isEqualTo(writtenCount);
	}

	@Test
	public void writeChars() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet, nextFilter);

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// THEN
		then(nextFilter).should().doFilter(same(req), responseCaptor.capture(), same(chain));

		// some response is generated, then stream closed
		final String[] data = new String[] { randomString(), randomString(), randomString() };
		int writtenCount = 0;
		try (PrintWriter out = responseCaptor.getValue().getWriter()) {
			for ( String s : data ) {
				out.write(s);
				writtenCount += s.length();
			}
		}

		then(auditor).should(atLeastOnce()).auditUserService(eq(userId), eq(serviceName),
				countCaptor.capture());

		int countTotal = countCaptor.getAllValues().stream().mapToInt(Integer::intValue).sum();
		and.then(countTotal).as("Audit total for total chars written").isEqualTo(writtenCount);
	}

	@Test
	public void println() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet, nextFilter);

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// THEN
		then(nextFilter).should().doFilter(same(req), responseCaptor.capture(), same(chain));

		// some response is generated, then stream closed
		final String[] data = new String[] { randomString(), randomString(), randomString() };
		int writtenCount = 0;
		try (PrintWriter out = responseCaptor.getValue().getWriter()) {
			for ( String s : data ) {
				out.println(s);
				writtenCount += s.length();
			}
		}

		then(auditor).should(atLeastOnce()).auditUserService(eq(userId), eq(serviceName),
				countCaptor.capture());

		int countTotal = countCaptor.getAllValues().stream().mapToInt(Integer::intValue).sum();
		and.then(countTotal).as("Audit total for total chars written + newlines")
				.isEqualTo(writtenCount + (data.length * System.lineSeparator().length()));
	}

	@Test
	public void messageConverter() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet);

		// the response is written by a message converter, as for a @ResponseBody return value;
		// since Spring Framework 7.0.6 the converter's flush of the body stream does nothing
		final String body = randomString();
		willAnswer(inv -> {
			var out = new ServletServerHttpResponse(inv.getArgument(1, HttpServletResponse.class));
			new StringHttpMessageConverter(StandardCharsets.UTF_8).write(body, MediaType.TEXT_PLAIN,
					out);
			return null;
		}).given(servlet).service(any(), any());

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// THEN
		// @formatter:off
		then(auditor).should()
			.auditUserService(userId, serviceName, body.getBytes(StandardCharsets.UTF_8).length)
			;
		then(auditor).shouldHaveNoMoreInteractions();
		and.then(res.getContentAsString())
			.as("Response body written")
			.isEqualTo(body)
			;
		// @formatter:on
	}

	@Test
	public void flushBuffer() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet);

		// the response is written in two parts, with the response buffer flushed between them,
		// as Spring's ServletServerHttpResponse.flush() does
		final byte[] part1 = randomString().getBytes(StandardCharsets.UTF_8);
		final byte[] part2 = (randomString() + randomString()).getBytes(StandardCharsets.UTF_8);
		willAnswer(inv -> {
			final ServletResponse r = inv.getArgument(1);
			r.getOutputStream().write(part1);
			r.flushBuffer();
			r.getOutputStream().write(part2);
			return null;
		}).given(servlet).service(any(), any());

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// THEN
		final InOrder inOrder = inOrder(auditor);
		// @formatter:off
		then(auditor).should(inOrder)
			.auditUserService(userId, serviceName, part1.length)
			;
		then(auditor).should(inOrder)
			.auditUserService(userId, serviceName, part2.length)
			;
		then(auditor).shouldHaveNoMoreInteractions();
		// @formatter:on
	}

	@Test
	public void writeBytes_notClosed() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet);

		// the response is written without the stream being flushed or closed
		final byte[] body = randomString().getBytes(StandardCharsets.UTF_8);
		willAnswer(inv -> {
			inv.getArgument(1, ServletResponse.class).getOutputStream().write(body);
			return null;
		}).given(servlet).service(any(), any());

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// THEN
		// @formatter:off
		then(auditor).should()
			.auditUserService(userId, serviceName, body.length)
			;
		then(auditor).shouldHaveNoMoreInteractions();
		// @formatter:on
	}

	@Test
	public void writeChars_notClosed() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet);

		// the response is written without the writer being flushed or closed
		final String body = randomString();
		willAnswer(inv -> {
			inv.getArgument(1, ServletResponse.class).getWriter().write(body);
			return null;
		}).given(servlet).service(any(), any());

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// THEN
		// @formatter:off
		then(auditor).should()
			.auditUserService(userId, serviceName, body.length())
			;
		then(auditor).shouldHaveNoMoreInteractions();
		// @formatter:on
	}

	@Test
	public void async() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		req.setAsyncSupported(true);
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet);

		// the handler starts async processing, so the response is written after the filter returns
		willAnswer(inv -> {
			final ServletRequest r = inv.getArgument(0);
			r.startAsync(r, inv.getArgument(1, ServletResponse.class));
			return null;
		}).given(servlet).service(any(), any());

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// the response is written on another thread, without the security context, then completed
		SecurityContextHolder.clearContext();
		final AsyncContext asyncContext = req.getAsyncContext();
		final byte[] body = randomString().getBytes(StandardCharsets.UTF_8);
		asyncContext.getResponse().getOutputStream().write(body);
		asyncContext.complete();

		// THEN
		// @formatter:off
		then(auditor).should()
			.auditUserService(userId, serviceName, body.length)
			;
		then(auditor).shouldHaveNoMoreInteractions();
		// @formatter:on
	}

	@Test
	public void excludedPath() throws ServletException, IOException {
		// GIVEN
		filter.setExcludes(new Pattern[] { Pattern.compile("/instr/add") });
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/instr/add");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet);

		willAnswer(inv -> {
			try (ServletOutputStream out = inv.getArgument(1, ServletResponse.class).getOutputStream()) {
				out.write(randomString().getBytes(StandardCharsets.UTF_8));
			}
			return null;
		}).given(servlet).service(any(), any());

		// WHEN
		SecurityUtils.becomeUser(username, "Test User", userId);
		filter.doFilter(req, res, chain);

		// THEN
		// @formatter:off
		then(servlet).should().service(same(req), same(res));
		then(auditor).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void noActor() throws ServletException, IOException {
		// GIVEN
		final MockHttpServletRequest req = new MockHttpServletRequest(GET.toString(), "/foo");
		final MockHttpServletResponse res = new MockHttpServletResponse();
		final MockFilterChain chain = new MockFilterChain(servlet);

		willAnswer(inv -> {
			try (ServletOutputStream out = inv.getArgument(1, ServletResponse.class).getOutputStream()) {
				out.write(randomString().getBytes(StandardCharsets.UTF_8));
			}
			return null;
		}).given(servlet).service(any(), any());

		// WHEN
		filter.doFilter(req, res, chain);

		// THEN
		// @formatter:off
		then(servlet).should().service(same(req), same(res));
		then(auditor).shouldHaveNoInteractions();
		// @formatter:on
	}

}
