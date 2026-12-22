/* ==================================================================
 * JCacheContentCachingService_UncompressedLengthTests.java - 23/12/2026 7:21:02 am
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

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import javax.cache.Cache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import net.solarnetwork.central.web.support.CachedContent;
import net.solarnetwork.central.web.support.ContentCachingService.CompressionType;
import net.solarnetwork.central.web.support.JCacheContentCachingService;
import net.solarnetwork.central.web.support.ResponseLengthTracker;
import net.solarnetwork.central.web.support.SimpleCachedContent;

/**
 * Test cases for the uncompressed content length support of the
 * {@link JCacheContentCachingService} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class JCacheContentCachingService_UncompressedLengthTests {

	private static final String TEST_KEY = "test.key";

	@Mock
	private Cache<String, CachedContent> cache;

	@Captor
	private ArgumentCaptor<CachedContent> contentCaptor;

	private byte[] body;
	private byte[] compressedBody;
	private HttpHeaders headers;
	private JCacheContentCachingService service;

	/**
	 * A response that records the lengths tracked on it.
	 */
	private static final class TrackingResponse extends HttpServletResponseWrapper
			implements ResponseLengthTracker {

		private final List<Long> tracked = new ArrayList<>();

		private TrackingResponse(HttpServletResponse response) {
			super(response);
		}

		@Override
		public void trackContentLength(long length) {
			tracked.add(length);
		}

	}

	@BeforeEach
	public void setup() throws IOException {
		body = "Hello, world. ".repeat(100).getBytes(UTF_8);
		final var byos = new ByteArrayOutputStream();
		try (GZIPOutputStream out = new GZIPOutputStream(byos)) {
			out.write(body);
		}
		compressedBody = byos.toByteArray();
		headers = new HttpHeaders();
		headers.setContentType(MediaType.TEXT_PLAIN);
		given(cache.getConfiguration(any()))
				.willThrow(new IllegalArgumentException("Configuration not supported."));
		service = new JCacheContentCachingService(cache);
	}

	private static byte[] decompress(byte[] data) throws IOException {
		try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(data))) {
			return in.readAllBytes();
		}
	}

	@Test
	public void cacheResponse_compressedByCaller() throws IOException {
		// GIVEN
		final var request = new MockHttpServletRequest("GET", "/somepath");

		// WHEN
		service.cacheResponse(TEST_KEY, request, 200, headers, new ByteArrayInputStream(compressedBody),
				CompressionType.GZIP, body.length);

		// THEN
		// @formatter:off
		then(cache).should().put(eq(TEST_KEY), contentCaptor.capture());
		and.then(contentCaptor.getValue())
			.as("Content encoding from compression type")
			.returns("gzip", CachedContent::getContentEncoding)
			.as("Compressed content length")
			.returns(compressedBody.length, CachedContent::getContentLength)
			.as("Uncompressed content length from caller")
			.returns((long) body.length, CachedContent::getUncompressedContentLength)
			;
		// @formatter:on
	}

	@Test
	public void cacheResponse_compressedByCaller_lengthUnknown() throws IOException {
		// GIVEN
		final var request = new MockHttpServletRequest("GET", "/somepath");

		// WHEN
		service.cacheResponse(TEST_KEY, request, 200, headers, new ByteArrayInputStream(compressedBody),
				CompressionType.GZIP);

		// THEN
		// @formatter:off
		then(cache).should().put(eq(TEST_KEY), contentCaptor.capture());
		and.then(contentCaptor.getValue())
			.as("Uncompressed content length not known")
			.returns(-1L, CachedContent::getUncompressedContentLength)
			;
		// @formatter:on
	}

	@Test
	public void cacheResponse_compressedByService() throws IOException {
		// GIVEN
		final var request = new MockHttpServletRequest("GET", "/somepath");
		service.setCompressMinimumLength(8);

		// WHEN
		service.cacheResponse(TEST_KEY, request, 200, headers, new ByteArrayInputStream(body));

		// THEN
		// @formatter:off
		then(cache).should().put(eq(TEST_KEY), contentCaptor.capture());
		and.then(contentCaptor.getValue())
			.as("Content compressed by service")
			.returns("gzip", CachedContent::getContentEncoding)
			.as("Uncompressed content length from content before compression")
			.returns((long) body.length, CachedContent::getUncompressedContentLength)
			;
		// @formatter:on
	}

	@Test
	public void cacheResponse_notCompressed() throws IOException {
		// GIVEN
		final var request = new MockHttpServletRequest("GET", "/somepath");
		service.setCompressMinimumLength(body.length + 1);

		// WHEN
		service.cacheResponse(TEST_KEY, request, 200, headers, new ByteArrayInputStream(body));

		// THEN
		// @formatter:off
		then(cache).should().put(eq(TEST_KEY), contentCaptor.capture());
		and.then(contentCaptor.getValue())
			.as("Content not compressed")
			.returns(null, CachedContent::getContentEncoding)
			.as("Uncompressed content length is content length")
			.returns((long) body.length, CachedContent::getUncompressedContentLength)
			;
		// @formatter:on
	}

	@Test
	public void sendCachedResponse_compressedAccepted() throws IOException {
		// GIVEN
		final var request = new MockHttpServletRequest("GET", "/somepath");
		request.addHeader(HttpHeaders.ACCEPT_ENCODING, "gzip");
		final var response = new MockHttpServletResponse();
		final var trackingResponse = new TrackingResponse(response);

		given(cache.get(TEST_KEY))
				.willReturn(new SimpleCachedContent(headers, compressedBody, "gzip", null, body.length));

		// WHEN
		// the tracker is found through further response wrappers
		service.sendCachedResponse(TEST_KEY, request, new HttpServletResponseWrapper(trackingResponse));

		// THEN
		// @formatter:off
		and.then(trackingResponse.tracked)
			.as("Uncompressed length tracked")
			.containsExactly((long) body.length)
			;
		and.then(response.getContentAsByteArray())
			.as("Compressed content sent without decompressing")
			.isEqualTo(compressedBody)
			;
		// @formatter:on
	}

	@Test
	public void sendCachedResponse_compressedAccepted_lengthUnknown() throws IOException {
		// GIVEN
		final var request = new MockHttpServletRequest("GET", "/somepath");
		request.addHeader(HttpHeaders.ACCEPT_ENCODING, "gzip");
		final var response = new MockHttpServletResponse();
		final var trackingResponse = new TrackingResponse(response);

		given(cache.get(TEST_KEY))
				.willReturn(new SimpleCachedContent(headers, compressedBody, "gzip", null));

		// WHEN
		service.sendCachedResponse(TEST_KEY, request, trackingResponse);

		// THEN
		// @formatter:off
		and.then(trackingResponse.tracked)
			.as("No length tracked when uncompressed length not known")
			.isEmpty()
			;
		and.then(response.getContentAsByteArray())
			.as("Compressed content sent")
			.isEqualTo(compressedBody)
			;
		// @formatter:on
	}

	@Test
	public void sendCachedResponse_compressedNotAccepted() throws IOException {
		// GIVEN
		final var request = new MockHttpServletRequest("GET", "/somepath");
		final var response = new MockHttpServletResponse();
		final var trackingResponse = new TrackingResponse(response);

		given(cache.get(TEST_KEY))
				.willReturn(new SimpleCachedContent(headers, compressedBody, "gzip", null, body.length));

		// WHEN
		service.sendCachedResponse(TEST_KEY, request, trackingResponse);

		// THEN
		// @formatter:off
		and.then(trackingResponse.tracked)
			.as("No length tracked when content sent decompressed")
			.isEmpty()
			;
		and.then(response.getContentAsByteArray())
			.as("Decompressed content sent")
			.isEqualTo(body)
			;
		// @formatter:on
	}

	@Test
	public void sendCachedResponse_compressedAccepted_noTracker() throws IOException {
		// GIVEN
		final var request = new MockHttpServletRequest("GET", "/somepath");
		request.addHeader(HttpHeaders.ACCEPT_ENCODING, "gzip");
		final var response = new MockHttpServletResponse();

		given(cache.get(TEST_KEY))
				.willReturn(new SimpleCachedContent(headers, compressedBody, "gzip", null, body.length));

		// WHEN
		service.sendCachedResponse(TEST_KEY, request, response);

		// THEN
		// @formatter:off
		and.then(decompress(response.getContentAsByteArray()))
			.as("Compressed content sent")
			.isEqualTo(body)
			;
		// @formatter:on
	}

}
