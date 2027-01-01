/* ==================================================================
 * Dnp3ServerControlFilterInput.java - 2/01/2027 11:30:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.dnp3;

import java.util.List;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.dnp3.dao.BasicFilter;

/**
 * Search criteria of the DNP3 server controls to update.
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3ServerControlFilterInput", description = """
		The search criteria of the server controls to update. All that are given must
		match, and without any, everything does. A single value and a list of the same kind are
		combined. A property that is not one of these, a `null`, and an
		empty list get a `422` response.""",
		additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
@JsonPropertyOrder({ "serverId", "serverIds", "index", "indexes", "nodeId", "nodeIds", "controlId",
		"controlIds", "sourceId", "sourceIds", "enabled" })
public class Dnp3ServerControlFilterInput extends BaseDnp3ServerDataPointFilterInput {

	@Schema(description = "A single control ID to match.")
	@JsonSetter(nulls = Nulls.FAIL)
	private @Nullable String controlId;

	@Schema(description = "A list of control IDs to match.")
	@JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
	private @Nullable List<String> controlIds;

	@Schema(description = "Another name of `controlId`.")
	@JsonSetter(nulls = Nulls.FAIL)
	private @Nullable String sourceId;

	@Schema(description = "Another name of `controlIds`.")
	@JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
	private @Nullable List<String> sourceIds;

	@Override
	protected void populateFilter(BasicFilter filter) {
		super.populateFilter(filter);
		final List<String> ids = values("controlIds", controlId, controlIds);
		ids.addAll(values("sourceIds", sourceId, sourceIds));
		filter.setSourceIds(ids.toArray(String[]::new));
	}

	/**
	 * Get the control ID.
	 *
	 * @return the value to match
	 */
	public final @Nullable String getControlId() {
		return controlId;
	}

	/**
	 * Set the control ID.
	 *
	 * @param controlId
	 *        the value to match
	 */
	public final void setControlId(@Nullable String controlId) {
		this.controlId = controlId;
	}

	/**
	 * Get the control IDs.
	 *
	 * @return the value to match
	 */
	public final @Nullable List<String> getControlIds() {
		return controlIds;
	}

	/**
	 * Set the control IDs.
	 *
	 * @param controlIds
	 *        the value to match
	 */
	public final void setControlIds(@Nullable List<String> controlIds) {
		this.controlIds = controlIds;
	}

	/**
	 * Get the source ID, which is another name of the control ID.
	 *
	 * @return the value to match
	 */
	public final @Nullable String getSourceId() {
		return sourceId;
	}

	/**
	 * Set the source ID, which is another name of the control ID.
	 *
	 * @param sourceId
	 *        the value to match
	 */
	public final void setSourceId(@Nullable String sourceId) {
		this.sourceId = sourceId;
	}

	/**
	 * Get the source IDs, which is another name of the control IDs.
	 *
	 * @return the value to match
	 */
	public final @Nullable List<String> getSourceIds() {
		return sourceIds;
	}

	/**
	 * Set the source IDs, which is another name of the control IDs.
	 *
	 * @param sourceIds
	 *        the value to match
	 */
	public final void setSourceIds(@Nullable List<String> sourceIds) {
		this.sourceIds = sourceIds;
	}

}
