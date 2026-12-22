/* ==================================================================
 * SimpleCachedContentTests.java - 23/12/2026 7:21:02 am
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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import net.solarnetwork.central.web.support.CachedContent;
import net.solarnetwork.central.web.support.SimpleCachedContent;

/**
 * Test cases for the {@link SimpleCachedContent} class.
 *
 * @author matt
 * @version 1.0
 */
public class SimpleCachedContentTests {

	@Test
	public void uncompressedContentLength_given() {
		// WHEN
		final var content = new SimpleCachedContent(new HttpHeaders(), new byte[10], "gzip", null, 100L);

		// THEN
		then(content.getUncompressedContentLength()).as("Given length").isEqualTo(100L);
	}

	@Test
	public void uncompressedContentLength_compressedNotGiven() {
		// WHEN
		final var content = new SimpleCachedContent(new HttpHeaders(), new byte[10], "gzip", null);

		// THEN
		then(content.getUncompressedContentLength()).as("Length not known").isEqualTo(-1L);
	}

	@Test
	public void uncompressedContentLength_notCompressed() {
		// WHEN
		final var content = new SimpleCachedContent(new HttpHeaders(), new byte[10]);

		// THEN
		then(content.getUncompressedContentLength()).as("Content length").isEqualTo(10L);
	}

	@Test
	public void serialize() throws IOException, ClassNotFoundException {
		// GIVEN
		final var content = new SimpleCachedContent(new HttpHeaders(), new byte[10], "gzip", null, 100L);

		// WHEN
		final var byos = new ByteArrayOutputStream();
		try (ObjectOutputStream out = new ObjectOutputStream(byos)) {
			out.writeObject(content);
		}
		final Object result;
		try (ObjectInputStream in = new ObjectInputStream(
				new ByteArrayInputStream(byos.toByteArray()))) {
			result = in.readObject();
		}

		// THEN
		// @formatter:off
		then(result)
			.as("Uncompressed length serialized")
			.isInstanceOf(CachedContent.class)
			.extracting(c -> ((CachedContent) c).getUncompressedContentLength())
			.isEqualTo(100L)
			;
		// @formatter:on
	}

}
