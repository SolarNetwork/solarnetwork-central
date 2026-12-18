/* ==================================================================
 * FluxApiExamples.java - 18/12/2026 10:29:18 am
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

package net.solarnetwork.central.reg.web.domain.flux;

/**
 * SolarFlux settings API documentation examples.
 *
 * <p>
 * The examples are based on real responses from a development server, from
 * settings that have since been deleted, with their source IDs changed.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class FluxApiExamples {

	private FluxApiExamples() {
		// not available
	}

	/** A default settings save request example. */
	public static final String DEFAULT_SETTINGS_INPUT = """
			{
			  "publish": true,
			  "retain": false
			}""";

	/** A default settings example. */
	public static final String DEFAULT_SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "userId": 1,
			    "created": "2026-12-17 20:33:28.236135Z",
			    "modified": "2026-12-17 20:33:29.314789Z",
			    "publish": true,
			    "retain": false
			  }
			}""";

	/** A default settings example, when none have been saved. */
	public static final String DEFAULT_SETTINGS_NONE = """
			{
			  "success": true,
			  "data": {
			    "userId": 1,
			    "created": "1970-01-01 00:00:00Z",
			    "publish": false,
			    "retain": false
			  }
			}""";

	/** A settings save request example. */
	public static final String SETTINGS_INPUT = """
			{
			  "nodeIds": [1, 2],
			  "sourceIds": ["/meter/1", "/meter/2"],
			  "publish": true,
			  "retain": true
			}""";

	/** A settings example. */
	public static final String SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "userId": 1,
			    "id": 1,
			    "created": "2026-12-17 20:33:36.720797Z",
			    "modified": "2026-12-17 20:33:36.720797Z",
			    "nodeIds": [1, 2],
			    "sourceIds": ["/meter/1", "/meter/2"],
			    "publish": true,
			    "retain": true,
			    "enabled": true
			  }
			}""";

	/** A settings list example. */
	public static final String SETTINGS_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "userId": 1,
			        "id": 1,
			        "created": "2026-12-17 20:33:36.720797Z",
			        "modified": "2026-12-17 20:33:36.720797Z",
			        "nodeIds": [1, 2],
			        "sourceIds": ["/meter/1", "/meter/2"],
			        "publish": true,
			        "retain": true,
			        "enabled": true
			      },
			      {
			        "userId": 1,
			        "id": 3,
			        "created": "2026-12-17 20:33:36.810354Z",
			        "modified": "2026-12-17 20:33:36.810354Z",
			        "nodeIds": [1],
			        "publish": false,
			        "retain": false,
			        "enabled": true
			      }
			    ]
			  }
			}""";

}
