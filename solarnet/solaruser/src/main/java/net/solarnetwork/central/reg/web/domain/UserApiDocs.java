/* ==================================================================
 * UserApiDocs.java - 18/12/2026 7:30:00 am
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

package net.solarnetwork.central.reg.web.domain;

import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * SolarUser API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * SolarUser API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
public final class UserApiDocs {

	private UserApiDocs() {
		// not available
	}

	/** The SolarUser API wiki page URL. */
	public static final String USER_API_URL = ApiDocs.WIKI_URL + "SolarUser-API";

	/**
	 * The SolarUser API enumerated types wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String ENUMERATED_TYPES_URL = ApiDocs.WIKI_URL
			+ "SolarUser-API-enumerated-types";

	/**
	 * The SolarQuery API wiki page URL, for methods SolarUser shares with
	 * SolarQuery.
	 *
	 * @since 1.1
	 */
	public static final String QUERY_API_URL = ApiDocs.WIKI_URL + "SolarQuery-API";

	/**
	 * The SolarUser Location Request API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String LOCATION_REQUEST_API_URL = ApiDocs.WIKI_URL
			+ "SolarUser-Location-Request-API";

	/**
	 * The SolarUser Datum Stream Alias API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String STREAM_ALIAS_API_URL = ApiDocs.WIKI_URL
			+ "SolarUser-Datum-Stream-Alias-API";

	/**
	 * The SolarUser Account API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String ACCOUNT_API_URL = ApiDocs.WIKI_URL + "SolarUser-Account-API";

	/**
	 * The SolarUser Datum Expire API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String DATUM_EXPIRE_API_URL = ApiDocs.WIKI_URL + "SolarUser-Datum-Expire-API";

	/**
	 * The SolarUser Datum Export API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String DATUM_EXPORT_API_URL = ApiDocs.WIKI_URL + "SolarUser-Datum-Export-API";

	/**
	 * The SolarUser Datum Import API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String DATUM_IMPORT_API_URL = ApiDocs.WIKI_URL + "SolarUser-Datum-Import-API";

	/** The SolarUser Secrets API wiki page URL. */
	public static final String SECRETS_API_URL = ApiDocs.WIKI_URL + "SolarUser-Secrets-API";

	/** The SolarUser SolarFlux API wiki page URL. */
	public static final String FLUX_API_URL = ApiDocs.WIKI_URL + "SolarUser-SolarFlux-API";

	/**
	 * The SolarUser Datum Input Endpoint API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String DATUM_INPUT_API_URL = ApiDocs.WIKI_URL + "SolarUser-DIN-API";

	/**
	 * The Datum Input Endpoint guide wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String DATUM_INPUT_GUIDE_URL = ApiDocs.WIKI_URL + "Datum-Input-Endpoint";

	/**
	 * The SolarUser Instruction Input Endpoint API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String INSTRUCTION_INPUT_API_URL = ApiDocs.WIKI_URL + "SolarUser-ININ-API";

	/**
	 * The Instruction Input Endpoint guide wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String INSTRUCTION_INPUT_GUIDE_URL = ApiDocs.WIKI_URL
			+ "Instruction-Input-Endpoint";

	/**
	 * The SolarUser Cloud Integrations API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String CLOUD_INTEGRATIONS_API_URL = ApiDocs.WIKI_URL
			+ "SolarUser-Cloud-Integrations-API";

	/**
	 * The Cloud Integrations guide wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String CLOUD_INTEGRATIONS_GUIDE_URL = ApiDocs.WIKI_URL + "Cloud-Integrations";

	/**
	 * The SolarUser OCPP API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String OCPP_API_URL = ApiDocs.WIKI_URL + "SolarUser-OCPP-API";

	/**
	 * The SolarUser OCPP API instructions wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String OCPP_INSTRUCTIONS_URL = ApiDocs.WIKI_URL
			+ "SolarUser-OCPP-API-instructions";

	/**
	 * The OCPP guide wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String OCPP_GUIDE_URL = ApiDocs.WIKI_URL + "OCPP";

	/**
	 * The SolarUser OSCP API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String OSCP_API_URL = ApiDocs.WIKI_URL + "SolarUser-OSCP-API";

	/**
	 * The SolarUser OSCP API instructions wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String OSCP_INSTRUCTIONS_URL = ApiDocs.WIKI_URL
			+ "SolarUser-OSCP-API-instructions";

	/**
	 * The OSCP enumerated types wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String OSCP_ENUMERATED_TYPES_URL = ApiDocs.WIKI_URL + "OSCP-enumerated-types";

	/**
	 * The OSCP guide wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String OSCP_GUIDE_URL = ApiDocs.WIKI_URL + "OSCP";

	/**
	 * The SolarUser DNP3 API wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String DNP3_API_URL = ApiDocs.WIKI_URL + "SolarUser-DNP3-API";

	/**
	 * The DNP3 guide wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String DNP3_GUIDE_URL = ApiDocs.WIKI_URL + "DNP3";

	/**
	 * The SolarNet API authentication wiki page URL.
	 *
	 * @since 1.1
	 */
	public static final String AUTHENTICATION_URL = ApiDocs.WIKI_URL
			+ "SolarNet-API-authentication-scheme-V2";

	/** The form of a timestamp in a response, in Markdown, to follow "date". */
	public static final String TIMESTAMP_FORM = "in `yyyy-MM-dd HH:mm:ss.SSSSSS'Z'` form in the UTC time zone";

	/**
	 * A note on the limits an actor's own policy puts on the policies it saves,
	 * in Markdown.
	 */
	public static final String TOKEN_POLICY_LIMITS_NOTE = """
			If the token making the request has a policy with a `notAfter` date, the saved policy's
			`notAfter` is set to that date when it is missing or later. If the token making the
			request has `refreshAllowed` set to `false`, so does the saved policy.""";

	/**
	 * A note on the tokens that can change what was saved with a token, in
	 * Markdown.
	 *
	 * @since 1.1
	 */
	public static final String SAVED_TOKEN_NOTE = """
			A token whose security policy has any restriction can only change or delete what was last
			saved with the same token. Anything else gets a `403` response.""";

	/**
	 * A note on the tokens that can use an operation that a security policy
	 * cannot be applied to, in Markdown.
	 *
	 * @since 1.1
	 */
	public static final String UNRESTRICTED_TOKEN_NOTE = """
			A token whose security policy has more than `notAfter` and `refreshAllowed` gets a `403`
			response.""";

	/**
	 * The API description, in Markdown.
	 *
	 * <p>
	 * This is not a constant expression, so annotations cannot use it.
	 * </p>
	 */
	public static final String API_DESCRIPTION = """
			The SolarUser API provides methods to manage a SolarNetwork account: its nodes, security
			tokens, metadata, and datum, and its integrations with other systems. Use the
			[SolarQuery API](%1$sSolarQuery-API) to query datum. All dates and times are represented
			in the Gregorian calendar system. See the [SolarUser API](%1$sSolarUser-API) wiki page for
			more information.

			## Access paths

			API methods are offered under a `/sec` path, and must be signed with a security token: see
			[SolarNet API authentication](%3$s). A few methods are also offered under a `/pub` path,
			which needs no token: each of those is listed once here, and the `access` server variable
			chooses the path.

			## Security tokens

			The `/sec` path needs a `User` token: a `ReadNodeData` token gets a `403` response. A token
			can have a [security policy](%2$s#security-policy) with limits, such as to some of the
			nodes, source IDs, or API paths. Some methods refuse a token with limits, as their
			descriptions say.

			## Authorities

			Some groups of methods also need an authority of the account, such as `ROLE_EXPORT` for
			datum exports. SolarNetwork grants most of these on request. The description of each group
			names the authority it needs. Without it, the methods get a `403` response.

			## Request formats

			Most methods that take a request body accept JSON (`application/json`). Some accept form
			content (`application/x-www-form-urlencoded`) instead, and a few accept both, or another
			format, such as `multipart/form-data` to upload a file. Each method lists what it accepts.

			## Response formats

			The response format is chosen with the `Accept` HTTP header. Most methods offer JSON
			(`application/json`), CBOR (`application/cbor`), and XML (`text/xml`). Some do not offer
			XML, some also offer CSV (`text/csv`), and those that return a file offer the formats of
			that file. Each method lists what it offers. Most responses are a
			[general response object](%2$s#general-response), with `success`, `message`, and `data`
			properties.

			## Errors

			A request that fails gets a general response object with `success` set to `false`, and
			usually a `message` that describes the problem. If values of the request are not valid,
			then `errors` lists them, each with its `location` in the request. Viewing or updating
			something that the account does not have usually gets a `403` response.

			## Dates

			Dates in requests are parsed as described in [date parsing](%2$s#date-parsing), and
			dates in responses are formatted as described in [date formatting](%2$s#date-formatting).

			## Rate limiting

			Requests are rate limited. A request over the limit gets a `429` response: see
			[API rate limiting](%1$sSolarNet-API-rate-limiting).""".formatted(ApiDocs.WIKI_URL,
			ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL, AUTHENTICATION_URL);

}
