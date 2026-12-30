/* ==================================================================
 * CloudDatumStreamServiceInfoResponse.java - 31/12/2026 8:00:00 am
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

import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.ConfigurableServiceInfoResponse;

/**
 * A cloud datum stream service.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumStreamServiceInfo", description = """
		A way to collect data from a cloud service, with its settings.""")
@JsonPropertyOrder({ "requiresPolling", "dataValuesRequireDatumStream", "arbitraryDateRangesSupported",
		"supportedPlaceholders", "supportedDataValueWildcardIdentifierLevels",
		"dataValueIdentifierLevelsSourceIdRange", "id", "locale", "localizedDescription",
		"localizedInfoMessages", "localizedName", "settingSpecifiers" })
public interface CloudDatumStreamServiceInfoResponse extends ConfigurableServiceInfoResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = """
			The identifier to use as the `serviceIdentifier` of a cloud datum stream.""",
			example = "s10k.c2c.ds.locus")
	String getId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The name to show.", example = "Locus Energy Datum Stream")
	String getLocalizedName();

	/**
	 * Get the description.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A description to show, if there is one.")
	String getLocalizedDescription();

	/**
	 * Get the requires polling.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` if datum streams need a `schedule` and a poll task to collect data.""",
			example = "true")
	Boolean getRequiresPolling();

	/**
	 * Get the data values require datum stream.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` if the data values can only be listed with a `datumStreamId`, the ID of a cloud
			datum stream.""", example = "false")
	Boolean getDataValuesRequireDatumStream();

	/**
	 * Get the arbitrary date ranges supported.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if datum can be listed for any range of dates.", example = "true")
	Boolean getArbitraryDateRangesSupported();

	/**
	 * Get the supported placeholders.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The placeholders the value references of mapping properties can have, if any.""",
			example = "[\"siteId\",\"componentId\"]")
	List<String> getSupportedPlaceholders();

	/**
	 * Get the supported data value wildcard identifier levels.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The positions, from `0`, of the data value identifiers that can be `*` in the value
			references of mapping properties, if any.""", example = "[2]")
	List<Integer> getSupportedDataValueWildcardIdentifierLevels();

	/**
	 * Get the data value identifier levels source id range.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The data value identifiers to use in the `sourceIdMap` setting of a datum stream, if the
			service supports that.""")
	CloudIdentifierRangeResponse getDataValueIdentifierLevelsSourceIdRange();

}
