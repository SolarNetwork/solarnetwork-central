/* ==================================================================
 * ApiExamples.java - 18/12/2026 10:42:15 am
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

/**
 * API documentation examples shared by the SolarNet applications.
 *
 * <p>
 * The examples are real responses from a development server.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
public final class ApiExamples {

	private ApiExamples() {
		// not available
	}

	/** A success result with no data. */
	public static final String SUCCESS = """
			{
			  "success": true
			}""";

	/** An authentication check example. */
	public static final String AUTHENTICATION = """
			{
			  "success": true,
			  "data": {
			    "userId": 1,
			    "token": "abcdefghijklmnopqrst",
			    "tokenType": "User"
			  }
			}""";

	/** An application configuration example. */
	public static final String APP_CONFIGURATION = """
			{
			  "success": true,
			  "data": {
			    "serviceUrls": {
			      "solaruser": "https://data.solarnetwork.net/solaruser",
			      "solarquery": "https://data.solarnetwork.net/solarquery",
			      "solarin-mqtt": "mqtts://queue.solarnetwork.net:8883",
			      "node-dataview": "https://go.solarnetwork.net/sview/index.html?nodeId={nodeId}"
			    }
			  }
			}""";

	/** A node metadata list example. */
	public static final String NODE_METADATA_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "nodeId": 901,
			        "created": "2026-12-16 09:00:00.123Z",
			        "updated": "2026-12-16 09:05:00.456Z",
			        "m": {
			          "name": "E2E node"
			        },
			        "pm": {
			          "site": {
			            "area": "north"
			          }
			        },
			        "t": ["e2e"]
			      }
			    ]
			  }
			}""";

	/** A node metadata example. */
	public static final String NODE_METADATA = """
			{
			  "success": true,
			  "data": {
			    "nodeId": 901,
			    "created": "2026-12-16 09:00:00.123Z",
			    "updated": "2026-12-16 09:05:00.456Z",
			    "m": {
			      "name": "E2E node"
			    },
			    "pm": {
			      "site": {
			        "area": "north"
			      }
			    },
			    "t": ["e2e"]
			  }
			}""";

	/**
	 * A node datum metadata example.
	 *
	 * @since 1.1
	 */
	public static final String NODE_SOURCE_METADATA = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "m": {
			          "location": "Garage"
			        },
			        "pm": {
			          "deviceInfo": {
			            "model": "M-100",
			            "manufacturer": "Example"
			          }
			        },
			        "t": ["meter"]
			      },
			      {
			        "nodeId": 901,
			        "sourceId": "/e2e/pv"
			      }
			    ]
			  }
			}""";

	/**
	 * A node datum metadata example, for one source.
	 *
	 * @since 1.1
	 */
	public static final String NODE_SOURCE_METADATA_SOURCE = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "m": {
			          "location": "Garage"
			        },
			        "pm": {
			          "deviceInfo": {
			            "model": "M-100",
			            "manufacturer": "Example"
			          }
			        },
			        "t": ["meter"]
			      }
			    ]
			  }
			}""";

	/**
	 * A user metadata example.
	 *
	 * @since 1.1
	 */
	public static final String USER_METADATA = """
			{
			  "success": true,
			  "data": {
			    "userId": 1,
			    "created": "2026-12-16 09:00:00.123Z",
			    "updated": "2026-12-16 09:05:00.456Z",
			    "m": {
			      "theme": "dark"
			    },
			    "pm": {
			      "ui": {
			        "chart": "line"
			      }
			    }
			  }
			}""";

	/**
	 * A find location datum metadata example, with a {@code query}.
	 *
	 * @since 1.1
	 */
	public static final String LOCATION_METADATA_QUERY = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "locationId": 1,
			        "sourceId": "/e2e/weather",
			        "location": {
			          "country": "NZ",
			          "zone": "Pacific/Auckland"
			        },
			        "m": {
			          "name": "E2E weather"
			        },
			        "pm": {
			          "temp": {
			            "unit": "degC"
			          }
			        },
			        "t": ["weather"]
			      }
			    ]
			  }
			}""";

	/**
	 * A location datum metadata example.
	 *
	 * @since 1.1
	 */
	public static final String LOCATION_METADATA = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "locationId": 1,
			        "sourceId": "/e2e/weather",
			        "m": {
			          "name": "E2E weather"
			        },
			        "pm": {
			          "temp": {
			            "unit": "degC"
			          }
			        },
			        "t": ["weather"]
			      }
			    ]
			  }
			}""";

}
