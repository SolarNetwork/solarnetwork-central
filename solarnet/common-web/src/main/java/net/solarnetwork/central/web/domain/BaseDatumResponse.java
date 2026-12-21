/* ==================================================================
 * BaseDatumResponse.java - 16/12/2026 6:10:29 pm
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

package net.solarnetwork.central.web.domain;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The properties shared by node and location datum.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface BaseDatumResponse {

	/**
	 * Get the creation date.
	 *
	 * @return the date
	 */
	@Schema(description = """
			The datum date, in `yyyy-MM-dd HH:mm:ss.SSS'Z'` form in the UTC time zone, without the
			fraction of a second when it is zero. For an aggregate, the start of the aggregate
			period.""", example = "2026-12-15 00:00:00Z")
	String getCreated();

	/**
	 * Get the local date.
	 *
	 * @return the local date
	 */
	@Schema(description = "The date of the datum, in `yyyy-MM-dd` form in the stream's local time zone.",
			example = "2026-12-15")
	String getLocalDate();

	/**
	 * Get the local time.
	 *
	 * @return the local time
	 */
	@Schema(description = "The time of the datum, in `HH:mm` form in the stream's local time zone.",
			example = "13:00")
	String getLocalTime();

	/**
	 * Get the source ID.
	 *
	 * @return the source ID
	 */
	@Schema(description = "The source ID.", example = "/meter/1")
	String getSourceId();

	/**
	 * Get the tags.
	 *
	 * @return the tags
	 */
	@Schema(description = "The datum tags, if any.")
	String[] getTags();

}
