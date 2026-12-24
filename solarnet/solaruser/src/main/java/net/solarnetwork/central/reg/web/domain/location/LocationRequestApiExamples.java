/* ==================================================================
 * LocationRequestApiExamples.java - 24/12/2026 9:47:33 am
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

package net.solarnetwork.central.reg.web.domain.location;

/**
 * API documentation examples for the location request methods.
 *
 * @author matt
 * @version 1.0
 */
public final class LocationRequestApiExamples {

	private LocationRequestApiExamples() {
		// not available
	}

	/** A location request submission example. */
	public static final String LOCATION_REQUEST_INPUT = """
			{
			  "sourceId": "OpenWeatherMap",
			  "features": ["weather", "day", "forecast"],
			  "location": {
			    "name": "Windy Wellington",
			    "country": "NZ",
			    "stateOrProvince": "Wellington",
			    "locality": "Wellington City",
			    "zone": "Pacific/Auckland"
			  }
			}""";

	/** A location request example. */
	public static final String LOCATION_REQUEST = """
			{
			  "success": true,
			  "data": {
			    "id": 1,
			    "created": "2026-12-24 03:51:42.380936Z",
			    "modified": "2026-12-24 03:51:42.380936Z",
			    "userId": 123,
			    "status": "Submitted",
			    "data": {
			      "sourceId": "OpenWeatherMap",
			      "features": ["weather", "day", "forecast"],
			      "location": {
			        "name": "Windy Wellington",
			        "country": "NZ",
			        "stateOrProvince": "Wellington",
			        "locality": "Wellington City",
			        "zone": "Pacific/Auckland"
			      }
			    }
			  }
			}""";

	/** A location request list example. */
	public static final String LOCATION_REQUEST_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "id": 1,
			        "created": "2026-12-24 03:51:42.380936Z",
			        "modified": "2026-12-24 03:51:42.380936Z",
			        "userId": 123,
			        "status": "Submitted",
			        "data": {
			          "sourceId": "OpenWeatherMap",
			          "features": ["weather", "day", "forecast"],
			          "location": {
			            "name": "Windy Wellington",
			            "country": "NZ",
			            "stateOrProvince": "Wellington",
			            "locality": "Wellington City",
			            "zone": "Pacific/Auckland"
			          }
			        }
			      }
			    ]
			  }
			}""";

}
