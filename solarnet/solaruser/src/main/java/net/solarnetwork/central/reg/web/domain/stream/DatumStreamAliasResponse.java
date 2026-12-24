/* ==================================================================
 * DatumStreamAliasResponse.java - 24/12/2026 11:53:40 am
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

package net.solarnetwork.central.reg.web.domain.stream;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * A datum stream alias.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamAlias",
		description = "A " + ApiDocs.STREAM_ALIAS_LINK
				+ ": a node and source ID that refer to the datum stream of another node and source ID.")
@JsonPropertyOrder({ "streamId", "created", "modified", "kind", "objectId", "sourceId",
		"originalObjectId", "originalSourceId" })
public interface DatumStreamAliasResponse {

	/**
	 * Get the alias ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the alias, which is also the stream ID of its datum.",
			format = "uuid", example = "949e2fc5-38b9-4e9b-9486-abe369da0eff")
	String getStreamId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the alias was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-23 22:21:28.490397Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the alias was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-23 22:21:28.490399Z")
	String getModified();

	/**
	 * Get the stream kind.
	 *
	 * @return the value
	 */
	@Schema(description = "Always `n`: only node datum streams can have aliases.",
			allowableValues = { "n" }, example = "n")
	String getKind();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID of the alias.", example = "321")
	Long getObjectId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID of the alias.", example = "/mine/meter")
	String getSourceId();

	/**
	 * Get the original node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID of the datum stream the alias points to.", example = "123")
	Long getOriginalObjectId();

	/**
	 * Get the original source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID of the datum stream the alias points to.", example = "/meter/1")
	String getOriginalSourceId();

}
