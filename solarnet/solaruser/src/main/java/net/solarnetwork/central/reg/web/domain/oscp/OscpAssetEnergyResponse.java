/* ==================================================================
 * OscpAssetEnergyResponse.java - 1/01/2027 11:30:00 am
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

package net.solarnetwork.central.reg.web.domain.oscp;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.oscp.domain.EnergyDirection;
import net.solarnetwork.central.oscp.domain.EnergyType;
import net.solarnetwork.central.oscp.domain.MeasurementUnit;
import net.solarnetwork.central.oscp.domain.StatisticType;

/**
 * How the energy of an asset is measured.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OscpAssetEnergy", description = "How the energy of an asset is measured.")
@JsonPropertyOrder({ "propertyNames", "unit", "multiplier", "statisticType", "type", "direction" })
public interface OscpAssetEnergyResponse {

	/**
	 * Get the property names.
	 *
	 * @return the value
	 */
	@Schema(description = "The names of the datum properties to measure.", example = "[\"wattHours\"]")
	String[] getPropertyNames();

	/**
	 * Get the unit.
	 *
	 * @return the value
	 */
	@Schema(description = "The unit of the measurements.", example = "Wh")
	MeasurementUnit getUnit();

	/**
	 * Get the multiplier.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A number to multiply the property values with, if there is one.""", example = "1")
	BigDecimal getMultiplier();

	/**
	 * Get the statistic type.
	 *
	 * @return the value
	 */
	@Schema(description = "The statistic of the property values in a measurement period.",
			example = "Difference")
	StatisticType getStatisticType();

	/**
	 * Get the type.
	 *
	 * @return the value
	 */
	@Schema(description = "The kind of energy.", example = "Total")
	EnergyType getType();

	/**
	 * Get the direction.
	 *
	 * @return the value
	 */
	@Schema(description = "The direction of the energy.", example = "Import")
	EnergyDirection getDirection();

}
