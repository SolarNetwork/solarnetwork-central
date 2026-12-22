/* ==================================================================
 * CachedContent.java - 1/10/2018 7:25:48 AM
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

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;

/**
 * Simple cached content item.
 *
 * @author matt
 * @version 2.1
 * @since 1.16
 */
public class SimpleCachedContent implements CachedContent {

	@Serial
	private static final long serialVersionUID = 7168846971070309662L;

	private final HttpHeaders headers;
	private final @Nullable Map<String, ?> metadata;
	private final byte[] data;
	private final @Nullable String contentEncoding;
	private final long uncompressedContentLength;

	/**
	 * Constructor.
	 *
	 * @param headers
	 *        the headers; must be fully serializable
	 * @param data
	 *        the data
	 */
	public SimpleCachedContent(HttpHeaders headers, byte[] data) {
		this(headers, data, null, null);
	}

	/**
	 * Constructor.
	 *
	 * @param headers
	 *        the headers; must be fully serializable
	 * @param data
	 *        the data
	 * @param contentEncoding
	 *        the content encoding, or {@code null}
	 */
	public SimpleCachedContent(HttpHeaders headers, byte[] data, String contentEncoding) {
		this(headers, data, contentEncoding, null);
	}

	/**
	 * Constructor.
	 *
	 * @param headers
	 *        the headers; must be fully serializable
	 * @param data
	 *        the data
	 * @param contentEncoding
	 *        the content encoding, or {@code null}
	 * @param metadata
	 *        the metadata, or {@code null}; must be fully serializable
	 */
	public SimpleCachedContent(HttpHeaders headers, byte[] data, @Nullable String contentEncoding,
			@Nullable Map<String, ?> metadata) {
		this(headers, data, contentEncoding, metadata, -1L);
	}

	/**
	 * Constructor.
	 *
	 * @param headers
	 *        the headers; must be fully serializable
	 * @param data
	 *        the data
	 * @param contentEncoding
	 *        the content encoding, or {@code null}
	 * @param metadata
	 *        the metadata, or {@code null}; must be fully serializable
	 * @param uncompressedContentLength
	 *        the length of {@code data} before compression, or {@code -1} if
	 *        not known
	 * @since 2.1
	 */
	public SimpleCachedContent(HttpHeaders headers, byte[] data, @Nullable String contentEncoding,
			@Nullable Map<String, ?> metadata, long uncompressedContentLength) {
		super();
		this.headers = requireNonNullArgument(headers, "headers");
		this.data = requireNonNullArgument(data, "data");
		this.contentEncoding = contentEncoding;
		this.metadata = metadata;
		this.uncompressedContentLength = uncompressedContentLength;
	}

	@Override
	public HttpHeaders getHeaders() {
		return headers;
	}

	@Override
	public Map<String, ?> getMetadata() {
		return (metadata != null ? metadata : Map.of());
	}

	@Override
	public @Nullable String getContentEncoding() {
		return contentEncoding;
	}

	@Override
	public @Nullable InputStream getContent() throws IOException {
		return (data != null ? new ByteArrayInputStream(data) : null);
	}

	@Override
	public int getContentLength() {
		return (data != null ? data.length : 0);
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>
	 * A length given to the constructor is returned if it is more than
	 * {@code 0}. Otherwise, including for content serialized before this
	 * property existed, the default implementation's result is returned.
	 * </p>
	 */
	@Override
	public long getUncompressedContentLength() {
		if ( uncompressedContentLength > 0 ) {
			return uncompressedContentLength;
		}
		return CachedContent.super.getUncompressedContentLength();
	}

}
