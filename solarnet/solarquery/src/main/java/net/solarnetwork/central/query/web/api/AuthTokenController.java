/* ==================================================================
 * AuthTokenController.java - 30/05/2018 6:28:57 AM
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

package net.solarnetwork.central.query.web.api;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.query.web.domain.SigningKeyResultResponse;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.security.web.AuthenticationTokenService;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.domain.Result;
import net.solarnetwork.web.jakarta.security.AuthenticationScheme;

/**
 * REST controller for authorization token API.
 * 
 * @author matt
 * @version 1.4
 */
@RestController("v1AuthTokenController")
@RequestMapping(value = "/api/v1/sec/auth-tokens")
@Tag(name = "auth-tokens",
		description = "Methods to work with security tokens, such as refreshing a signing key.")
@GlobalExceptionRestController
public class AuthTokenController {

	private final AuthenticationTokenService tokenService;

	/**
	 * Constructor.
	 * 
	 * @param tokenService
	 *        the token service to use
	 */
	@Autowired
	public AuthTokenController(AuthenticationTokenService tokenService) {
		super();
		assert tokenService != null;
		this.tokenService = tokenService;
	}

	/**
	 * Refresh the signing key of a valid security token.
	 * 
	 * @param signDate
	 *        the sign date
	 * @return a map with a {@literal key} property that is a hex-encoded
	 *         refreshed signing key
	 */
	// @formatter:off
	@Operation(operationId = "refreshV2",
			summary = "Refresh a token signing key",
			description = """
					Refresh the signing key of an authentication token, for when you have been given a
					token ID and a signing key, but not the original token secret key. A signing key is
					only valid for a limited time. Calling this method with a properly authenticated
					token returns a new signing key for that token, good for another window of time.
					Only tokens that allow refreshing work: other tokens get a `403` response.

					See the\s""" + ApiDocs.SIGNING_KEY_LINK + " documentation for more on tokens.",
			externalDocs = @ExternalDocumentation(description = "Refresh token",
					url = QueryApiDocs.QUERY_API_URL + "#refresh-token"),
			parameters = {
					@Parameter(name = "date", example = "2026-12-16",
							description = """
									The signing date to use, in `yyyy-MM-dd` form. The UTC time
									zone is assumed. Typically the current date is used, which
									gives the maximum time before the signing key expires. Use a
									date in the past for a shorter time span. A date in the
									future is rejected.""") })
	@ApiResponse(responseCode = "200", description = "The new signing key.",
			content = @Content(schema = @Schema(implementation = SigningKeyResultResponse.class),
					examples = @ExampleObject(name = "key", summary = "Signing key",
							value = QueryApiExamples.SIGNING_KEY)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/refresh/v2", method = RequestMethod.GET)
	public Result<Map<String, ?>> refreshV2(@RequestParam("date") LocalDate signDate) {
		final SecurityToken actor = SecurityUtils.getCurrentToken();
		if ( actor.getPolicy() != null && actor.getPolicy().getRefreshAllowed() != null
				&& !actor.getPolicy().getRefreshAllowed() ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, actor.getToken());
		}

		Instant date = signDate.atStartOfDay(ZoneOffset.UTC).toInstant();
		if ( date.isAfter(Instant.now()) ) {
			throw new IllegalArgumentException("date parameter cannot be in the future");
		}
		byte[] key = tokenService.computeAuthenticationTokenSigningKey(AuthenticationScheme.V2, actor,
				Map.of(AuthenticationTokenService.SIGN_DATE_PROP, date));
		Map<String, Object> data = new LinkedHashMap<>(3);
		data.put("key", HexFormat.of().formatHex(key));
		return Result.success(data);
	}

}
