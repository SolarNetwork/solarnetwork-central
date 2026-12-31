/* ==================================================================
 * CloudIntegrationApiDocs.java - 31/12/2026 8:00:00 am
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

import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Cloud integration API documentation text, for use in annotations.
 *
 * @author matt
 * @version 1.0
 */
public final class CloudIntegrationApiDocs {

	private CloudIntegrationApiDocs() {
		// not available
	}

	/** The tag of the cloud integration operations. */
	public static final String INTEGRATION_TAG = "cloud-integration";

	/** The tag of the cloud datum stream operations. */
	public static final String DATUM_STREAM_TAG = "cloud-datum-stream";

	/** The tag of the cloud control operations. */
	public static final String CONTROL_TAG = "cloud-control";

	/** A note about the authority the operations need, in Markdown. */
	public static final String AUTHORITY_NOTE = """
			The account needs the `ROLE_CLOUD_INTEGRATIONS` authority for these methods, which
			SolarNetwork grants on request. Without it, they get a `403` response.""";

	/** A description of the cloud integration operations, in Markdown. */
	public static final String INTEGRATION_TAG_DESCRIPTION = """
			Methods to manage connections to external cloud services.

			- A **service** is a type of cloud service that SolarNetwork supports.
			- An **integration** is a connection to a service, with its credentials.
			- A **data value** is a level of the data that a cloud service has, such as a site, a device,
			  or a measurement.

			Datum streams and controls use an integration.

			""" + AUTHORITY_NOTE;

	/** A description of the cloud datum stream operations, in Markdown. */
	public static final String DATUM_STREAM_TAG_DESCRIPTION = """
			Methods to collect data from cloud services in SolarNetwork datum streams.

			- A **datum stream** is a node or location and source ID to save the data with, and the
			  service to get it from.
			- A **mapping** has the **properties** to save: which cloud data value to save in which datum
			  property. Datum streams can share a mapping.
			- A **poll task** collects new data, at the times of the `schedule` of its datum stream.
			- A **rake task** compares saved data with the cloud service after a while, and saves what has
			  changed.

			"""
			+ AUTHORITY_NOTE;

	/** A description of the cloud control operations, in Markdown. */
	public static final String CONTROL_TAG_DESCRIPTION = """
			Methods to manage controls of cloud devices. A cloud control makes a device of a cloud service
			available as a control of a node, so that instructions for the node can change it.

			"""
			+ AUTHORITY_NOTE;

	/** The start of a link to the page of a service. */
	private static final String GUIDE_LINK = "](" + ApiDocs.WIKI_URL;

	/** Links to the pages of the services, in Markdown. */
	public static final String SERVICE_LINKS = "The wiki has a page about each: [AlsoEnergy" + GUIDE_LINK
			+ "AlsoEnergy-Cloud-Integrations),\n[eGauge" + GUIDE_LINK
			+ "eGauge-Cloud-Integrations),\n[Enphase" + GUIDE_LINK
			+ "Enphase-Cloud-Integrations),\n[Fixed" + GUIDE_LINK
			+ "Fixed-Cloud-Integrations),\n[Fronius" + GUIDE_LINK
			+ "Fronius-Cloud-Integrations),\n[Locus Energy" + GUIDE_LINK
			+ "Locus-Energy-Cloud-Integrations),\n[OpenWeatherMap" + GUIDE_LINK
			+ "OpenWeatherMap-Cloud-Integrations),\n[SMA" + GUIDE_LINK
			+ "SMA-Cloud-Integrations),\n[SolarEdge" + GUIDE_LINK + "SolarEdge-Cloud-Integrations) ([V1"
			+ GUIDE_LINK + "SolarEdge-v1-Cloud-Integrations)),\n[Solcast" + GUIDE_LINK
			+ "Solcast-Cloud-Integrations), and\n[SolrenView" + GUIDE_LINK
			+ "SolrenView-Cloud-Integrations).";

	/** A link to the guide about expressions, in Markdown. */
	public static final String EXPRESSIONS_LINK = "[expressions" + GUIDE_LINK
			+ "Cloud-Integrations-Expressions)";

	/** A note about the language of names, in Markdown. */
	public static final String LOCALE_NOTE = """
			The names and descriptions are in the language of the `Accept-Language` header, if a
			translation is available.""";

	/** A note about services that do not exist, in Markdown. */
	public static final String UNKNOWN_SERVICE_NOTE = """
			The response has no `data` if there is no service with that identifier.""";

	/** A note about integrations that do not exist, in Markdown. */
	public static final String UNKNOWN_INTEGRATION_NOTE = """
			An integration that does not exist, or belongs to another account, gets a `403`
			response.""";

	/** A note about mappings that do not exist, in Markdown. */
	public static final String UNKNOWN_MAPPING_NOTE = """
			A mapping that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about mapping properties that do not exist, in Markdown. */
	public static final String UNKNOWN_PROPERTY_NOTE = """
			A property that does not exist gets a `403` response.""";

	/** A note about datum streams that do not exist, in Markdown. */
	public static final String UNKNOWN_DATUM_STREAM_NOTE = """
			A cloud datum stream that does not exist, or belongs to another account, gets a `403`
			response.""";

	/** A note about tasks that do not exist, in Markdown. */
	public static final String UNKNOWN_TASK_NOTE = """
			A task that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about controls that do not exist, in Markdown. */
	public static final String UNKNOWN_CONTROL_NOTE = """
			A control that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about references to objects that do not exist, in Markdown. */
	public static final String UNKNOWN_REFERENCE_NOTE = """
			gets a `422` response, with the code `DAO.00105`.""";

	/** A note about the tokens that can change an integration, in Markdown. */
	public static final String INTEGRATION_POLICY_NOTE = """
			A token whose security policy is limited to some nodes or sources gets a `403` response.""";

	/** A note about the tokens that can use a datum stream, in Markdown. */
	public static final String DATUM_STREAM_POLICY_NOTE = """
			If the security policy of the token is limited to some nodes or sources, it must allow the
			node and all sources of the datum stream. Any other gets a `403` response.""";

	/** A note about the tokens that can use a mapping, in Markdown. */
	public static final String MAPPING_POLICY_NOTE = """
			If the security policy of the token is limited to some nodes or sources, it must allow all
			datum streams that use the mapping. Any other gets a `403` response.""";

	/**
	 * A note about the tokens that can change a datum stream, in Markdown.
	 */
	public static final String DATUM_STREAM_CHANGE_NOTE = DATUM_STREAM_POLICY_NOTE + "\n\n"
			+ UserApiDocs.SAVED_TOKEN_NOTE;

	/** A note about the tokens that can change a mapping, in Markdown. */
	public static final String MAPPING_CHANGE_NOTE = MAPPING_POLICY_NOTE + "\n\n" + """
			A token whose security policy has any restriction can only change or delete a mapping, or its
			properties, if all datum streams that use the mapping were last saved with the same token.
			Any other gets a `403` response.""";

	/** A note about the token a datum stream is saved with, in Markdown. */
	public static final String DATUM_STREAM_TOKEN_NOTE = """
			The datum stream can only use what the security policy of the token it was last saved with
			allows, at the time it is used. That includes what the expressions of its mapping can read.
			Its tasks stop if the policy does not allow its node or one of its sources any more, or the
			token is disabled or expired. The token cannot be deleted. A datum stream that was last saved
			in the SolarUser web application does not have these limits.""";

	/** A note about what expressions can read, in Markdown. */
	public static final String EXPRESSION_TOKEN_NOTE = """
			An expression can only read what the security policy of the token allows that the datum stream
			it is used for was last saved with. Datum of other sources and other node metadata are not
			available. A mapping that is shared can give a value for one datum stream, and none for
			another.""";

	/**
	 * A note about datum streams that their token does not allow any more, in
	 * Markdown.
	 */
	public static final String DATUM_STREAM_TOKEN_DENIED_NOTE = """
			The response is a `403` as well if the token that the datum stream was last saved with does
			not allow it any more.""";

	/** An example token ID. */
	public static final String TOKEN_ID_EXAMPLE = "5Bt7IkWw42jw_peVVrbR";

	/** A note about the results a token can list, in Markdown. */
	public static final String LIST_POLICY_NOTE = """
			If the security policy of the token is limited to some nodes or sources, the results are
			limited as well.""";

	/** A note about secret settings, in Markdown. */
	public static final String SECRET_NOTE = """
			Secret settings, like passwords, are encrypted when they are saved. Responses only have a
			hash of them.""";

	/** A note about updating settings, in Markdown. */
	public static final String UPDATE_NOTE = """
			The `enabled` status is not changed: that has a method of its own.""";

	/**
	 * A note about secret settings when a configuration is updated, in
	 * Markdown.
	 */
	public static final String SECRET_UPDATE_NOTE = """
			Settings that are left out are removed, except for secret ones, like passwords. A secret
			setting keeps its value if it is left out, or given as the hash that responses have in its
			place. It is removed if it is given as `null` or an empty text, or left out when the
			`serviceIdentifier` is changed.""";

	/** A note about changing a URL of an integration, in Markdown. */
	public static final String URL_CHANGE_NOTE = """
			If the `baseUrl` or `authBaseUrl` is changed, all secret settings that have a value must be
			given again, in the same request, or as `null` to remove them. Otherwise the response is a
			`422`, and nothing is changed. That way secrets are not sent to another server without the
			client knowing them. An `oauthAccessToken` and `oauthRefreshToken` that are not given again
			are removed, as new ones come from the new server.""";

	/**
	 * A note about datum streams with a password when a URL of their
	 * integration is changed, in Markdown.
	 */
	public static final String INTEGRATION_DATUM_STREAM_PASSWORD_NOTE = """
			An eGauge datum stream has a password of its own. That is removed if the `baseUrl` of its
			integration is changed, so that it is not sent to another server. Update the datum stream
			after that to give it again.""";

	/**
	 * A note about datum streams with a password when their mapping gets
	 * another integration, in Markdown.
	 */
	public static final String MAPPING_DATUM_STREAM_PASSWORD_NOTE = """
			An eGauge datum stream has a password of its own. That is removed if its mapping gets a cloud
			integration with another `baseUrl`, so that it is not sent to another server. Update the datum
			stream after that to give it again.""";

	/** A note about changing the server of a datum stream, in Markdown. */
	public static final String DATUM_STREAM_PASSWORD_NOTE = """
			An eGauge datum stream has a password of its own. If the `deviceId` is changed, or the
			`datumStreamMappingId` to a mapping whose integration has another `baseUrl`, the password must
			be given again, in the same request, or as `null` to remove it. Otherwise the response is a
			`422`, and nothing is changed. That way it is not sent to another server without the client
			knowing it.""";

	/** A note about the access tokens saved for an integration, in Markdown. */
	public static final String ACCESS_TOKEN_NOTE = """
			SolarNetwork saves the OAuth access token it gets from a cloud service, and uses it until it
			expires. It is deleted when the username, password, client, or a URL is changed, so the new
			settings are used at once. If the cloud service needs an `oauthRefreshToken`, a new
			`oauthClientId` needs new tokens as well, while a new `oauthClientSecret` does not.""";

	/** A description of merging service properties, in Markdown. */
	public static final String MERGE_DESCRIPTION = """
			What is not in the request is kept, also secret settings. So is a secret setting that is given
			as the hash that responses have in its place. The `mode` says what happens to nested values:
			see [service properties merge
			operation]("""
			+ ApiDocs.WIKI_URL
			+ """
					Service-Properties#merge-operation). The response has all settings after the change.""";

	/** The description of the merge mode, in Markdown. */
	public static final String MERGE_MODE = """
			How to merge the settings: `Simple` replaces whole settings, `RecursiveObjects` merges nested
			objects, and `RecursiveObjectsAndArrays` also adds to nested arrays.""";

	/** A note about disabling an integration or datum stream, in Markdown. */
	public static final String DISABLE_NOTE = """
			are stopped when it is disabled. When it is enabled they are all started again, also
			those that were stopped for another reason.""";

	/** A description of the states of a task, in Markdown. */
	public static final String TASK_STATE_NOTE = """
			A task waits in state `q` (queued) until its `executeAt` date, goes through `p` (claimed) and
			`e` (executing) while it runs, and then back to `q`. If it can not go on, for example because
			the credentials are not valid, it stops in state `c` (completed), with a `message`. See
			[claimable job state type](""" + UserApiDocs.ENUMERATED_TYPES_URL
			+ "#claimable-job-state-type).";

	/** A note about the required states of a task, in Markdown. */
	public static final String REQUIRED_STATES_NOTE = """
			If the task is not in one of the `requiredStates`, nothing is changed. The response is a
			`200` then as well, with the task as it is.""";

	/** A note about services without support for OAuth, in Markdown. */
	public static final String OAUTH_SUPPORT_NOTE = """
			An integration whose service does not use OAuth in this way gets a `404` response.""";

	/** The description of the data value filters, in Markdown. */
	public static final String DATA_VALUES_DESCRIPTION = """
			The data of a cloud service is a tree, such as sites, that have devices, that have
			measurements. A request without any filter lists the first level. Give the identifiers of the
			results as filters to list the next levels, until the results have a `reference` and no
			`children`: these can be used in a configuration.""";

}
