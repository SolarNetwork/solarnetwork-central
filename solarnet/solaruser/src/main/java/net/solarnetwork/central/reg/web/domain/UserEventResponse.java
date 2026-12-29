/* ==================================================================
 * UserEventResponse.java - 25/12/2026 11:40:22 am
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

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A user event.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserEvent", description = "An event that SolarNetwork recorded for an account.")
@JsonPropertyOrder({ "userId", "created", "eventId", "tags", "message", "data" })
public interface UserEventResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account the event is for.", example = "42")
	Long getUserId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date of the event, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-24 21:33:39.572096Z")
	String getCreated();

	/**
	 * Get the event ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The event ID.", format = "uuid",
			example = "01a2a9f9-5574-7181-b758-2b76f571047c")
	String getEventId();

	/**
	 * Get the tags.
	 *
	 * @return the value
	 */
	@Schema(description = "The tags that classify the event.", example = "[\"node\",\"instr\"]")
	List<String> getTags();

	/**
	 * Get the message.
	 *
	 * @return the value
	 */
	@Schema(description = "The event message. Left out if there is none.", example = "Reset task state")
	String getMessage();

	/**
	 * Get the data.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The event data, as an object whose properties depend on the event. Left out if there is
			none.""")
	Map<String, Object> getData();

}
