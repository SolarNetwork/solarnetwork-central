/* ==================================================================
 * ResponseLengthUserServiceFilter.java - 5/05/2025 3:07:33 pm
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

package net.solarnetwork.central.web.support;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import net.solarnetwork.central.biz.UserServiceAuditor;
import net.solarnetwork.central.security.BasicSecurityException;
import net.solarnetwork.central.security.SecurityUtils;

/**
 * Audit the response body length as a user service.
 *
 * <p>
 * The response body length is counted as it is written, and the count is
 * audited for the request's actor whenever the response stream or writer is
 * flushed or closed, whenever the response buffer is flushed, and once more
 * when the request completes. A response is thus fully counted even when the
 * code writing it never flushes or closes the stream, as when Spring's
 * {@code ServletServerHttpResponse} hands message converters a body stream that
 * ignores {@code flush()}. Characters written to the response writer are
 * counted as characters, not encoded bytes.
 * </p>
 *
 * <p>
 * The response passed down the filter chain implements
 * {@link ResponseLengthTracker}, so code that writes encoded content whose
 * decoded length it already knows, such as cached gzip content, can have that
 * length audited in place of the encoded bytes.
 * </p>
 *
 * @author matt
 * @version 1.2
 */
public final class ResponseLengthUserServiceFilter extends OncePerRequestFilter implements Filter {

	private final UserServiceAuditor userServiceAuditor;
	private final String auditServiceName;

	private Pattern @Nullable [] excludes;

	private static final Logger log = LoggerFactory.getLogger(ResponseLengthUserServiceFilter.class);

	/**
	 * Constructor.
	 *
	 * @param userServiceAuditor
	 *        the auditor service to use
	 * @param auditServiceName
	 *        the audit service name to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public ResponseLengthUserServiceFilter(UserServiceAuditor userServiceAuditor,
			String auditServiceName) {
		super();
		this.userServiceAuditor = requireNonNullArgument(userServiceAuditor, "userServiceAuditor");
		this.auditServiceName = requireNonNullArgument(auditServiceName, "auditServiceName");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain chain) throws ServletException, IOException {
		final Long userId = (isExcluded(request) ? null : currentActorUserId());
		if ( userId == null ) {
			chain.doFilter(request, response);
			return;
		}

		final var trackingResponse = new ResponseLengthTrackingHttpServletResponse(request, response,
				userId);
		try {
			chain.doFilter(request, trackingResponse);
		} finally {
			if ( request.isAsyncStarted() ) {
				// the response is written after this filter returns, so audit when it completes
				request.getAsyncContext().addListener(trackingResponse);
			} else {
				trackingResponse.auditPendingCount();
			}
		}
	}

	private boolean isExcluded(HttpServletRequest request) {
		final Pattern @Nullable [] excludes = this.excludes;
		if ( excludes == null || excludes.length < 1 ) {
			return false;
		}
		String path = request.getRequestURI();
		if ( path == null ) {
			return false;
		}
		String ctxPath = request.getContextPath();
		if ( ctxPath != null && !ctxPath.isEmpty() ) {
			path = path.substring(ctxPath.length());
		}
		for ( Pattern p : excludes ) {
			if ( p.matcher(path).find() ) {
				log.trace("Excluding path [{}] because of matching pattern [{}]", path, p);
				return true;
			}
		}
		return false;
	}

	private static @Nullable Long currentActorUserId() {
		try {
			return SecurityUtils.getCurrentActorUserId();
		} catch ( BasicSecurityException e ) {
			log.debug("User ID not available!");
			return null;
		}
	}

	private final class ResponseLengthTrackingHttpServletResponse extends HttpServletResponseWrapper
			implements AsyncListener, ResponseLengthTracker {

		private final String requestUri;
		private final Long userId;
		private final AtomicLong pendingCount = new AtomicLong();
		private volatile boolean countWritten = true;
		private @Nullable ServletOutputStream out;
		private @Nullable PrintWriter writer;

		/**
		 * Constructor.
		 *
		 * @param request
		 *        the request
		 * @param response
		 *        the response to wrap
		 * @param userId
		 *        the ID of the user to audit
		 */
		private ResponseLengthTrackingHttpServletResponse(HttpServletRequest request,
				HttpServletResponse response, Long userId) {
			super(response);
			this.requestUri = request.getRequestURI();
			this.userId = requireNonNullArgument(userId, "userId");
		}

		/**
		 * Count a length written to the response body, unless a known length is
		 * tracked in its place.
		 *
		 * @param length
		 *        the length written
		 */
		private void addWritten(long length) {
			if ( countWritten ) {
				pendingCount.addAndGet(length);
			}
		}

		@Override
		public void trackContentLength(long length) {
			countWritten = false;
			pendingCount.addAndGet(length);
		}

		/**
		 * Audit the length written since the last audit.
		 */
		private void auditPendingCount() {
			long count = pendingCount.getAndSet(0);
			if ( count < 1 ) {
				return;
			}
			log.debug("HTTP response to [{}] adds {} to user {} service {}", requestUri, count, userId,
					auditServiceName);
			while ( count > 0 ) {
				final int n = (int) Math.min(count, Integer.MAX_VALUE);
				userServiceAuditor.auditUserService(userId, auditServiceName, n);
				count -= n;
			}
		}

		@Override
		public ServletOutputStream getOutputStream() throws IOException {
			if ( out != null ) {
				return out;
			}
			ServletOutputStream o = new DelegatingServletOutputStream(super.getOutputStream());
			this.out = o;
			return o;
		}

		@Override
		public PrintWriter getWriter() throws IOException {
			if ( writer != null ) {
				return writer;
			}
			PrintWriter w = new DelegatingPrintWriter(super.getWriter());
			this.writer = w;
			return w;
		}

		@Override
		public void flushBuffer() throws IOException {
			auditPendingCount();
			super.flushBuffer();
		}

		@Override
		public void onComplete(AsyncEvent event) throws IOException {
			auditPendingCount();
		}

		@Override
		public void onTimeout(AsyncEvent event) throws IOException {
			// nothing to do: onComplete follows
		}

		@Override
		public void onError(AsyncEvent event) throws IOException {
			// nothing to do: onComplete follows
		}

		@Override
		public void onStartAsync(AsyncEvent event) throws IOException {
			// stay registered for the new asynchronous cycle
			event.getAsyncContext().addListener(this);
		}

		private final class DelegatingServletOutputStream extends ServletOutputStream {

			private final ServletOutputStream delegate;

			private DelegatingServletOutputStream(ServletOutputStream delegate) {
				super();
				this.delegate = requireNonNullArgument(delegate, "delegate");
			}

			@Override
			public void write(int b) throws IOException {
				addWritten(1);
				delegate.write(b);
			}

			@Override
			public void write(byte[] b, int off, int len) throws IOException {
				addWritten(len);
				delegate.write(b, off, len);
			}

			@Override
			public boolean isReady() {
				return delegate.isReady();
			}

			@Override
			public void setWriteListener(WriteListener writeListener) {
				delegate.setWriteListener(writeListener);
			}

			@Override
			public boolean equals(Object obj) {
				return delegate.equals(obj);
			}

			@Override
			public int hashCode() {
				return delegate.hashCode();
			}

			@Override
			public void flush() throws IOException {
				auditPendingCount();
				delegate.flush();
			}

			@Override
			public void close() throws IOException {
				auditPendingCount();
				delegate.close();
			}

			@Override
			public String toString() {
				return delegate.toString();
			}

		}

		private final class DelegatingPrintWriter extends PrintWriter {

			private DelegatingPrintWriter(PrintWriter delegate) {
				super(delegate);
			}

			@Override
			public void write(int c) {
				addWritten(1);
				super.write(c);
			}

			@Override
			public void write(char[] buf, int off, int len) {
				addWritten(len);
				super.write(buf, off, len);
			}

			@Override
			public void write(String s, int off, int len) {
				addWritten(len);
				super.write(s, off, len);
			}

			@Override
			public void println() {
				addWritten(System.lineSeparator().length());
				super.println();
			}

			@Override
			public void flush() {
				auditPendingCount();
				super.flush();
			}

			@Override
			public void close() {
				auditPendingCount();
				super.close();
			}

		}

	}

	/**
	 * Get the optional URL path exclude patterns.
	 *
	 * @return the exclude patterns
	 */
	public final Pattern @Nullable [] getExcludes() {
		return excludes;
	}

	/**
	 * Set the optional URL path exclude patterns.
	 *
	 * @param excludes
	 *        the exclude patterns to set
	 */
	public final void setExcludes(Pattern @Nullable [] excludes) {
		this.excludes = excludes;
	}

}
