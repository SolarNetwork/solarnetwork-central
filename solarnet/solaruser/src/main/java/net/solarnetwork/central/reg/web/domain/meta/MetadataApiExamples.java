/* ==================================================================
 * MetadataApiExamples.java - 24/12/2026 9:40:15 am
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

package net.solarnetwork.central.reg.web.domain.meta;

/**
 * API documentation examples for the metadata methods.
 *
 * @author matt
 * @version 1.0
 */
public final class MetadataApiExamples {

	private MetadataApiExamples() {
		// not available
	}

	/** A node datum metadata request example. */
	public static final String DATUM_METADATA_INPUT = """
			{
			  "m": {
			    "location": "Garage"
			  },
			  "pm": {
			    "deviceInfo": {
			      "model": "M-100",
			      "manufacturer": "Example"
			    }
			  },
			  "t": [
			    "meter"
			  ]
			}""";

	/** A user metadata request example. */
	public static final String USER_METADATA_INPUT = """
			{
			  "m": {
			    "theme": "dark"
			  },
			  "pm": {
			    "ui": {
			      "chart": "line"
			    }
			  }
			}""";

}
