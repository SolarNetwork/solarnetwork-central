/* ==================================================================
 * DatumIdInput.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumId;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * The identifier of a datum to delete.
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumIdInput", description = """
		The identifier of a node datum to delete: a `timestamp` and either a `streamId`, or an `objectId`
		and a `sourceId`.""")
@JsonPropertyOrder({ "objectId", "sourceId", "streamId", "timestamp" })
@SuppressWarnings("MultipleNullnessAnnotations")
public final class DatumIdInput {

	@Schema(hidden = true)
	@Pattern(regexp = "n|node", flags = Pattern.Flag.CASE_INSENSITIVE)
	private @Nullable String kind;

	@Schema(description = "The node ID. Ignored if there is a `streamId`.", example = "123")
	private @Nullable Long objectId;

	@Schema(description = """
			The source ID. A wildcard pattern cannot be used. Ignored if there is a `streamId`.""",
			example = "/meter/1")
	private @Nullable String sourceId;

	@Schema(description = """
			The ID of the datum stream, which can be used in place of the node and source IDs.""",
			example = ExpireApiDocs.STREAM_ID_EXAMPLE)
	private @Nullable UUID streamId;

	@Schema(type = "string", format = "", description = """
			The exact date of the datum, in `yyyy-MM-dd HH:mm:ss.SSS'Z'` form in the UTC time zone. The
			fraction of a second is optional, and a `T` can be used in place of the space. It can also be
			a number of milliseconds since the epoch.""", requiredMode = Schema.RequiredMode.REQUIRED,
			example = "2026-12-24 02:30:00Z")
	@NotNull
	private @Nullable Instant timestamp;

	@Schema(hidden = true)
	private @Nullable Aggregation aggregation;

	/**
	 * Constructor.
	 */
	public DatumIdInput() {
		super();
	}

	/**
	 * Create a node datum ID from this validated input.
	 *
	 * @return the new ID
	 */
	@SuppressWarnings("NullAway")
	public final ObjectDatumId toDatumId() {
		return ObjectDatumId.nodeId(streamId, objectId, sourceId, timestamp, aggregation);
	}

	/**
	 * Get the datum kind.
	 *
	 * <p>
	 * Only node datum can be deleted, so any other kind is not valid. The kind
	 * is included in datum identifiers returned by SolarNetwork, so it can be
	 * given here too.
	 * </p>
	 *
	 * @return the kind, or {@code null} for a node
	 */
	public final @Nullable String getKind() {
		return kind;
	}

	/**
	 * Set the datum kind.
	 *
	 * @param kind
	 *        the kind to set
	 */
	public final void setKind(@Nullable String kind) {
		this.kind = kind;
	}

	/**
	 * Get the node ID.
	 *
	 * @return the node ID
	 */
	public final @Nullable Long getObjectId() {
		return objectId;
	}

	/**
	 * Set the node ID.
	 *
	 * @param objectId
	 *        the node ID to set
	 */
	public final void setObjectId(@Nullable Long objectId) {
		this.objectId = objectId;
	}

	/**
	 * Get the source ID.
	 *
	 * @return the source ID
	 */
	public final @Nullable String getSourceId() {
		return sourceId;
	}

	/**
	 * Set the source ID.
	 *
	 * @param sourceId
	 *        the source ID to set
	 */
	public final void setSourceId(@Nullable String sourceId) {
		this.sourceId = sourceId;
	}

	/**
	 * Get the stream ID.
	 *
	 * @return the stream ID
	 */
	public final @Nullable UUID getStreamId() {
		return streamId;
	}

	/**
	 * Set the stream ID.
	 *
	 * @param streamId
	 *        the stream ID to set
	 */
	public final void setStreamId(@Nullable UUID streamId) {
		this.streamId = streamId;
	}

	/**
	 * Get the datum date.
	 *
	 * @return the date
	 */
	public final @Nullable Instant getTimestamp() {
		return timestamp;
	}

	/**
	 * Set the datum date.
	 *
	 * @param timestamp
	 *        the date to set
	 */
	public final void setTimestamp(@Nullable Instant timestamp) {
		this.timestamp = timestamp;
	}

	/**
	 * Get the aggregation.
	 *
	 * <p>
	 * This is included in datum identifiers returned by SolarNetwork, so it can
	 * be given here too, but it has no effect.
	 * </p>
	 *
	 * @return the aggregation
	 */
	public final @Nullable Aggregation getAggregation() {
		return aggregation;
	}

	/**
	 * Set the aggregation.
	 *
	 * @param aggregation
	 *        the aggregation to set
	 */
	public final void setAggregation(@Nullable Aggregation aggregation) {
		this.aggregation = aggregation;
	}

}
