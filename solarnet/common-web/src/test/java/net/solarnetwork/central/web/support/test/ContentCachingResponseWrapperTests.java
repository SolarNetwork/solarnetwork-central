/* ==================================================================
 * ContentCachingResponseWrapperTests.java - 23/12/2026 7:21:02 am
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
import static org.assertj.core.api.BDDAssertions.then;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import net.solarnetwork.central.web.support.ContentCachingResponseWrapper;

/**
 * Test cases for the {@link ContentCachingResponseWrapper} class.
 *
 * @author matt
 * @version 1.0
 */
public class ContentCachingResponseWrapperTests {

	@Test
	public void uncompressedContentLength_gzip() throws IOException {
		// GIVEN
		final var response = new MockHttpServletResponse();
		response.setCharacterEncoding("UTF-8");
		final var wrapper = new ContentCachingResponseWrapper(response, true);

		// WHEN
		final byte[] bytes = "Hello, world. ".repeat(50).getBytes(UTF_8);
		wrapper.getOutputStream().write(bytes);
		wrapper.getOutputStream().write('!');
		wrapper.getOutputStream().close();

		// THEN
		// @formatter:off
		then(wrapper.getUncompressedContentLength())
			.as("Length of content written, before compression")
			.isEqualTo(bytes.length + 1L)
			;
		then(wrapper.getContentSize())
			.as("Cached content is compressed")
			.isLessThan(bytes.length)
			;
		then(response.getContentAsByteArray())
			.as("Uncompressed content passed on")
			.hasSize(bytes.length + 1)
			;
		// @formatter:on
	}

	@Test
	public void uncompressedContentLength_writer() throws IOException {
		// GIVEN
		final var response = new MockHttpServletResponse();
		response.setCharacterEncoding("UTF-8");
		final var wrapper = new ContentCachingResponseWrapper(response, true);

		// WHEN
		final String text = "Kia ora, ā ē ī ō ū.";
		wrapper.getWriter().print(text);

		// THEN
		// @formatter:off
		then(wrapper.getUncompressedContentLength())
			.as("Length of the encoded characters written")
			.isEqualTo(text.getBytes(UTF_8).length)
			;
		// @formatter:on
	}

	@Test
	public void uncompressedContentLength_reset() throws IOException {
		// GIVEN
		final var response = new MockHttpServletResponse();
		final var wrapper = new ContentCachingResponseWrapper(response, true);
		wrapper.getOutputStream().write("Hello".getBytes(UTF_8));

		// WHEN
		wrapper.resetBuffer();

		// THEN
		// @formatter:off
		then(wrapper.getUncompressedContentLength())
			.as("Length reset with the cached content")
			.isEqualTo(0L)
			;
		// @formatter:on
	}

}
