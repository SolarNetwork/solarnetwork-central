/* ==================================================================
 * ResponseLengthTracker.java - 23/12/2026 7:21:02 am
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

package net.solarnetwork.central.web.support;

/**
 * API for an HTTP response that tracks the length of its body.
 *
 * <p>
 * A response wrapper can implement this API, so code further down a filter
 * chain can find it with
 * {@link org.springframework.web.util.WebUtils#getNativeResponse(jakarta.servlet.ServletResponse, Class)}.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface ResponseLengthTracker {

	/**
	 * Track a known length for the rest of the response body, in place of the
	 * bytes written to it.
	 *
	 * <p>
	 * This suits content written in an encoded form whose decoded length is
	 * already known, such as cached content sent gzip compressed that should be
	 * tracked by its uncompressed length without decompressing it.
	 * </p>
	 *
	 * @param length
	 *        the length to track
	 */
	void trackContentLength(long length);

}
