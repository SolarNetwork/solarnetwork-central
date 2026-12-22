/* ==================================================================
 * CachedContent.java - 1/10/2018 7:30:24 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;

/**
 * API for cached content items.
 *
 * @author matt
 * @version 2.1
 * @since 1.16
 */
public interface CachedContent extends Serializable {

	/**
	 * Get header information about the content.
	 *
	 * @return the headers
	 */
	HttpHeaders getHeaders();

	/**
	 * Get metadata about the content.
	 *
	 * @return the metadata, never {@code null}
	 */
	Map<String, ?> getMetadata();

	/**
	 * Get the content encoding.
	 *
	 * @return the encoding, for example {@literal gzip} or {@code null}
	 */
	@Nullable
	String getContentEncoding();

	/**
	 * Get the content.
	 *
	 * @return access to the content, or {@code null} if none
	 * @throws IOException
	 *         if any IO error occurs
	 */
	@Nullable
	InputStream getContent() throws IOException;

	/**
	 * Get the length of the content.
	 *
	 * @return the length
	 */
	int getContentLength();

	/**
	 * Get the length of the content before any compression.
	 *
	 * <p>
	 * This allows compressed content to be measured without decompressing it.
	 * This default implementation returns {@link #getContentLength()} if
	 * {@link #getContentEncoding()} is {@code null}, and otherwise {@code -1}.
	 * </p>
	 *
	 * @return the uncompressed length, or {@code -1} if not known
	 * @since 2.1
	 */
	default long getUncompressedContentLength() {
		return (getContentEncoding() == null ? getContentLength() : -1L);
	}
}
