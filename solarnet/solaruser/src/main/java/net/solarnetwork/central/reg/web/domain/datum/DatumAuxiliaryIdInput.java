/* ==================================================================
 * DatumAuxiliaryIdInput.java - 24/12/2026 8:32:19 pm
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

package net.solarnetwork.central.reg.web.domain.datum;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryPK;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;

/**
 * The ID of a datum auxiliary record, from JSON or a form.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
public class DatumAuxiliaryIdInput {

	@NotNull
	private @Nullable Instant created;

	@NotNull
	private @Nullable Long nodeId;

	@NotBlank
	@Size(max = 64)
	private @Nullable String sourceId;

	private @Nullable DatumAuxiliaryType type;

	/**
	 * Constructor.
	 */
	public DatumAuxiliaryIdInput() {
		super();
	}

	/**
	 * Create a primary key from this validated input.
	 *
	 * @return the key, of type {@code Reset} if this has no type
	 */
	public final GeneralNodeDatumAuxiliaryPK toId() {
		return new GeneralNodeDatumAuxiliaryPK(nonnull(nodeId, "nodeId"), nonnull(created, "created"),
				nonnull(sourceId, "sourceId"), (type != null ? type : DatumAuxiliaryType.Reset));
	}

	/**
	 * Get the event date.
	 *
	 * @return the date
	 */
	public final @Nullable Instant getCreated() {
		return created;
	}

	/**
	 * Set the event date.
	 *
	 * @param created
	 *        the date to set
	 */
	public final void setCreated(@Nullable Instant created) {
		this.created = created;
	}

	/**
	 * Get the node ID.
	 *
	 * @return the node ID
	 */
	public final @Nullable Long getNodeId() {
		return nodeId;
	}

	/**
	 * Set the node ID.
	 *
	 * @param nodeId
	 *        the node ID to set
	 */
	public final void setNodeId(@Nullable Long nodeId) {
		this.nodeId = nodeId;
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
	 * Get the type.
	 *
	 * @return the type, or {@code null} for {@code Reset}
	 */
	public final @Nullable DatumAuxiliaryType getType() {
		return type;
	}

	/**
	 * Set the type.
	 *
	 * @param type
	 *        the type to set, or {@code null} for {@code Reset}
	 */
	public final void setType(@Nullable DatumAuxiliaryType type) {
		this.type = type;
	}

}
