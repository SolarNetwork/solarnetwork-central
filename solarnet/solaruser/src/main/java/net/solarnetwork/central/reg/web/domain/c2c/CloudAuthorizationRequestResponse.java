/* ==================================================================
 * CloudAuthorizationRequestResponse.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * An OAuth authorization request.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudAuthorizationRequest", description = """
		A request to make in a web browser, to allow SolarNetwork to use a cloud service.""")
@JsonPropertyOrder({ "method", "uri", "headers" })
public interface CloudAuthorizationRequestResponse {

	/**
	 * Get the method.
	 *
	 * @return the value
	 */
	@Schema(description = "The HTTP method.", example = "GET")
	String getMethod();

	/**
	 * Get the URL.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The URL to open. Its `state` query parameter is needed to get the access token.""",
			example = "https://api.example.com/oauth/authorize?response_type=code&client_id=abc&redirect_uri=https://example.com/callback&state=1,w74ATBWaLtbCKZW")
	String getUri();

	/**
	 * Get the headers.
	 *
	 * @return the value
	 */
	@Schema(description = "Any HTTP headers the request needs.")
	Map<String, String> getHeaders();

}
