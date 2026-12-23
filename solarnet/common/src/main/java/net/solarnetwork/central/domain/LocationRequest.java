/* ==================================================================
 * LocationRequest.java - 19/05/2022 1:37:42 pm
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.domain;

import java.io.Serial;
import java.time.Instant;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.BasicLongEntity;
import net.solarnetwork.domain.SerializeIgnore;

/**
 * Entity for location requests.
 *
 * @author matt
 * @version 1.1
 * @since 1.3
 */
@JsonPropertyOrder({ "id", "created", "modified", "userId", "status", "locationId", "message", "data" })
public class LocationRequest extends BasicLongEntity {

	@Serial
	private static final long serialVersionUID = 7700770585486402946L;

	private @Nullable Instant modified;
	private @Nullable Long userId;
	private @Nullable LocationRequestStatus status;
	private @Nullable Long locationId;
	private @Nullable String message;
	private @Nullable String jsonData;

	/**
	 * Default constructor.
	 */
	public LocationRequest() {
		super();
	}

	/**
	 * Construct with an ID.
	 *
	 * @param id
	 *        the ID
	 * @param created
	 *        the creation date
	 */
	public LocationRequest(@Nullable Long id, @Nullable Instant created) {
		super(id, created);
	}

	@Override
	public LocationRequest clone() {
		return (LocationRequest) super.clone();
	}

	/**
	 * Create a copy with a given ID.
	 *
	 * @param id
	 *        the ID to use
	 * @return the new copy
	 */
	public LocationRequest withId(Long id) {
		LocationRequest req = new LocationRequest(id, getCreated());
		req.setModified(getModified());
		req.setUserId(getUserId());
		req.setStatus(getStatus());
		req.setLocationId(req.getLocationId());
		req.setMessage(getMessage());
		req.setJsonData(getJsonData());
		return req;
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("LocationRequest{");
		if ( getId() != null ) {
			builder.append("id=");
			builder.append(getId());
			builder.append(", ");
		}
		if ( userId != null ) {
			builder.append("userId=");
			builder.append(userId);
			builder.append(", ");
		}
		if ( status != null ) {
			builder.append("status=");
			builder.append(status);
			builder.append(", ");
		}
		if ( locationId != null ) {
			builder.append("locationId=");
			builder.append(locationId);
			builder.append(", ");
		}
		if ( message != null ) {
			builder.append("message=");
			builder.append(message);
			builder.append(", ");
		}
		if ( jsonData != null ) {
			builder.append("jsonData=");
			builder.append(jsonData);
		}
		builder.append("}");
		return builder.toString();
	}

	/**
	 * Get the modification date.
	 *
	 * @return the modified
	 */
	public final @Nullable Instant getModified() {
		return modified;
	}

	/**
	 * Set the modification date.
	 *
	 * @param modified
	 *        the modified to set
	 */
	public final void setModified(@Nullable Instant modified) {
		this.modified = modified;
	}

	/**
	 * Get the user ID.
	 *
	 * @return the userId
	 */
	public final @Nullable Long getUserId() {
		return userId;
	}

	/**
	 * Set the user ID.
	 *
	 * @param userId
	 *        the userId to set
	 */
	public final void setUserId(@Nullable Long userId) {
		this.userId = userId;
	}

	/**
	 * Get the status.
	 *
	 * @return the status
	 */
	public final @Nullable LocationRequestStatus getStatus() {
		return status;
	}

	/**
	 * Set the status.
	 *
	 * @param status
	 *        the status to set
	 */
	public final void setStatus(@Nullable LocationRequestStatus status) {
		this.status = status;
	}

	/**
	 * Get the location ID.
	 *
	 * @return the locationId
	 */
	public final @Nullable Long getLocationId() {
		return locationId;
	}

	/**
	 * Set the location ID.
	 *
	 * @param locationId
	 *        the locationId to set
	 */
	public final void setLocationId(@Nullable Long locationId) {
		this.locationId = locationId;
	}

	/**
	 * Get the message.
	 *
	 * @return the message
	 */
	public final @Nullable String getMessage() {
		return message;
	}

	/**
	 * Set the message.
	 *
	 * @param message
	 *        the message to set
	 */
	public final void setMessage(@Nullable String message) {
		this.message = message;
	}

	/**
	 * Get the JSON data.
	 *
	 * <p>
	 * This is not included when the request is serialized: {@link #getData()}
	 * is, which works in every output format.
	 * </p>
	 *
	 * @return the JSON data
	 */
	@JsonIgnore
	@SerializeIgnore
	public final @Nullable String getJsonData() {
		return jsonData;
	}

	/**
	 * Set the JSON data.
	 *
	 * @param jsonData
	 *        the jsonData to set
	 */
	public final void setJsonData(@Nullable String jsonData) {
		this.jsonData = jsonData;
	}

	/**
	 * Get the JSON data, as a map.
	 *
	 * @return the JSON data parsed into a map, or {@code null} if there is none
	 * @since 1.1
	 */
	public final @Nullable Map<String, Object> getData() {
		return JsonUtils.getStringMap(jsonData);
	}

}
