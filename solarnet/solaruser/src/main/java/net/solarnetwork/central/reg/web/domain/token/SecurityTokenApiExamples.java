/* ==================================================================
 * SecurityTokenApiExamples.java - 18/12/2026 11:02:47 am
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

package net.solarnetwork.central.reg.web.domain.token;

/**
 * Security token API documentation examples.
 *
 * <p>
 * The examples are real responses from a development server, from tokens that
 * have since been deleted.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class SecurityTokenApiExamples {

	private SecurityTokenApiExamples() {
		// not available
	}

	/** A security token list example. */
	public static final String TOKEN_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "created": "2026-12-17 19:22:04.790981Z",
			      "description": "Read-only access for the office dashboard.",
			      "expired": false,
			      "id": "5Bt7IkWw42jw_peVVrbR",
			      "name": "Dashboard",
			      "policy": {
			        "nodeIds": [901, 902],
			        "apiPaths": ["/datum/**"]
			      },
			      "status": "Active",
			      "type": "ReadNodeData",
			      "userId": 1
			    },
			    {
			      "created": "2026-12-17 19:22:04.831854Z",
			      "expired": false,
			      "id": "Yc7tMPCyM2Kb5z.f-Nsj",
			      "policy": {
			        "nodeIds": [901],
			        "sourceIds": ["/e2e/**"],
			        "minAggregation": "Hour",
			        "notAfter": 1798761600000,
			        "refreshAllowed": false
			      },
			      "status": "Active",
			      "type": "ReadNodeData",
			      "userId": 1
			    }
			  ]
			}""";

	/** A security token find example. */
	public static final String TOKEN_FIND = """
			{
			  "success": true,
			  "data": {
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "created": "2026-12-17 19:22:04.790981Z",
			        "description": "Read-only access for the office dashboard.",
			        "expired": false,
			        "id": "5Bt7IkWw42jw_peVVrbR",
			        "name": "Dashboard",
			        "policy": {
			          "nodeIds": [901, 902],
			          "apiPaths": ["/datum/**"]
			        },
			        "status": "Disabled",
			        "type": "ReadNodeData",
			        "userId": 1
			      }
			    ]
			  }
			}""";

	/** A security policy request example. */
	public static final String POLICY = """
			{
			  "nodeIds": [901],
			  "sourceIds": ["/e2e/**"],
			  "minAggregation": "Hour",
			  "notAfter": 1798761600000,
			  "refreshAllowed": false
			}""";

	/** A generated security token example. */
	public static final String TOKEN_GENERATED = """
			{
			  "success": true,
			  "data": {
			    "created": "2026-12-17 19:22:04.831853989Z",
			    "expired": false,
			    "id": "Yc7tMPCyM2Kb5z.f-Nsj",
			    "policy": {
			      "nodeIds": [901],
			      "sourceIds": ["/e2e/**"],
			      "minAggregation": "Hour",
			      "notAfter": 1798761600000,
			      "refreshAllowed": false
			    },
			    "status": "Active",
			    "type": "ReadNodeData",
			    "userId": 1,
			    "authSecret": "dA8PH2yjmE3QpTVaxbw9VS6Z"
			  }
			}""";

	/** A security policy merge request example. */
	public static final String POLICY_MERGE = """
			{
			  "nodeIds": [902],
			  "sourceIds": ["/e2e/meter"],
			  "minAggregation": "Hour"
			}""";

	/** A security policy merge result example. */
	public static final String POLICY_MERGE_RESULT = """
			{
			  "success": true,
			  "data": {
			    "created": "2026-12-17 19:22:04.790981Z",
			    "expired": false,
			    "id": "5Bt7IkWw42jw_peVVrbR",
			    "policy": {
			      "nodeIds": [901, 902],
			      "sourceIds": ["/e2e/meter"],
			      "minAggregation": "Hour"
			    },
			    "status": "Active",
			    "type": "ReadNodeData",
			    "userId": 1
			  }
			}""";

	/** A security policy replace request example. */
	public static final String POLICY_REPLACE = """
			{
			  "nodeIds": [901, 902],
			  "apiPaths": ["/datum/**"]
			}""";

	/** A security policy replace result example. */
	public static final String POLICY_REPLACE_RESULT = """
			{
			  "success": true,
			  "data": {
			    "created": "2026-12-17 19:22:04.790981Z",
			    "expired": false,
			    "id": "5Bt7IkWw42jw_peVVrbR",
			    "policy": {
			      "nodeIds": [901, 902],
			      "apiPaths": ["/datum/**"]
			    },
			    "status": "Active",
			    "type": "ReadNodeData",
			    "userId": 1
			  }
			}""";

}
