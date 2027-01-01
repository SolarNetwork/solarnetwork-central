/* ==================================================================
 * Dnp3ServerMeasurementFilterInput.java - 2/01/2027 11:30:00 am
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
 * Search criteria of the DNP3 server measurements to update.
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3ServerMeasurementFilterInput", description = """
		The search criteria of the server measurements to update. All that are given must
		match, and without any, everything does. A single value and a list of the same kind are
		combined. A property that is not one of these, a `null`, and an
		empty list get a `422` response.""",
		additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
@JsonPropertyOrder({ "serverId", "serverIds", "index", "indexes", "nodeId", "nodeIds", "sourceId",
		"sourceIds", "enabled" })
public class Dnp3ServerMeasurementFilterInput extends BaseDnp3ServerDataPointFilterInput {

	@Schema(description = "A single source ID to match.")
	@JsonSetter(nulls = Nulls.FAIL)
	private @Nullable String sourceId;

	@Schema(description = "A list of source IDs to match.")
	@JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
	private @Nullable List<String> sourceIds;

	@Override
	protected void populateFilter(BasicFilter filter) {
		super.populateFilter(filter);
		filter.setSourceIds(values("sourceIds", sourceId, sourceIds).toArray(String[]::new));
	}

	/**
	 * Get the source ID.
	 *
	 * @return the value to match
	 */
	public final @Nullable String getSourceId() {
		return sourceId;
	}

	/**
	 * Set the source ID.
	 *
	 * @param sourceId
	 *        the value to match
	 */
	public final void setSourceId(@Nullable String sourceId) {
		this.sourceId = sourceId;
	}

	/**
	 * Get the source IDs.
	 *
	 * @return the value to match
	 */
	public final @Nullable List<String> getSourceIds() {
		return sourceIds;
	}

	/**
	 * Set the source IDs.
	 *
	 * @param sourceIds
	 *        the value to match
	 */
	public final void setSourceIds(@Nullable List<String> sourceIds) {
		this.sourceIds = sourceIds;
	}

}
