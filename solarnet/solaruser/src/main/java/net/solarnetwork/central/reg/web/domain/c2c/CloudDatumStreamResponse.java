/* ==================================================================
 * CloudDatumStreamResponse.java - 31/12/2026 8:00:00 am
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
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A cloud datum stream.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumStream",
		description = "A datum stream that is collected from a cloud service.")
@JsonPropertyOrder({ "userId", "configId", "created", "modified", "enabled", "name",
		"datumStreamMappingId", "schedule", "kind", "objectId", "sourceId", "serviceIdentifier",
		"serviceProperties", "tokenId" })
public interface CloudDatumStreamResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the datum stream.", example = "123")
	Long getUserId();

	/**
	 * Get the config ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the datum stream.", example = "1")
	Long getConfigId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the datum stream was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the datum stream was last saved, " + UserApiDocs.TIMESTAMP_FORM
			+ ".", example = "2026-12-31 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the datum stream is enabled.")
	Boolean getEnabled();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The display name.", example = "Site 1 meter")
	String getName();

	/**
	 * Get the datum stream mapping id.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the datum stream mapping. Left out if there is none, such as after it was
			deleted.""", example = "1")
	Long getDatumStreamMappingId();

	/**
	 * Get the schedule.
	 *
	 * @return the value
	 */
	@Schema(description = """
			How often data is collected, as a number of seconds or a cron expression.""",
			example = "300")
	String getSchedule();

	/**
	 * Get the kind.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The kind of datum stream the data is saved in: `n` for a node, or `l` for a location.""",
			allowableValues = { "n", "l" }, example = "n")
	String getKind();

	/**
	 * Get the object id.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID, or location ID, the data is saved with.", example = "123")
	Long getObjectId();

	/**
	 * Get the source id.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The source ID the data is saved with. The service can use it in other ways.""",
			example = "/METER/1")
	String getSourceId();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "The identifier of the datum stream service.", example = "s10k.c2c.ds.locus")
	String getServiceIdentifier();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The settings of the service, by their keys. Secret settings are given as in cloud
			integrations.""", example = "{\"granularity\":\"FiveMinute\"}")
	Map<String, Object> getServiceProperties();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the security token the datum stream was last saved with, whose security policy
			limits it. Left out if it was last saved in the SolarUser web application.""",
			example = CloudIntegrationApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
