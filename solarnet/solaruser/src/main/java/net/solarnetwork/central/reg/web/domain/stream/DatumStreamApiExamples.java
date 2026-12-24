/* ==================================================================
 * DatumStreamApiExamples.java - 24/12/2026 11:59:30 am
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

package net.solarnetwork.central.reg.web.domain.stream;

/**
 * Datum stream metadata and alias API documentation examples.
 *
 * <p>
 * The examples are based on real responses from a development server, from
 * streams, aliases, and grants that have since been deleted, with their node,
 * source, and some stream IDs changed.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class DatumStreamApiExamples {

	private DatumStreamApiExamples() {
		// not available
	}

	/** A stream metadata example. */
	public static final String STREAM_META = """
			{
			  "success": true,
			  "data": {
			    "streamId": "7714f762-2361-4ec2-98ab-7e96807b32a6",
			    "zone": "Pacific/Auckland",
			    "kind": "n",
			    "objectId": 123,
			    "sourceId": "/meter/1",
			    "i": ["watts", "voltage"],
			    "a": ["wattHours"],
			    "s": ["phase"]
			  }
			}""";

	/** A stream metadata example, after a property name was added. */
	public static final String STREAM_META_UPDATED = """
			{
			  "success": true,
			  "data": {
			    "streamId": "7714f762-2361-4ec2-98ab-7e96807b32a6",
			    "zone": "Pacific/Auckland",
			    "kind": "n",
			    "objectId": 123,
			    "sourceId": "/meter/1",
			    "i": ["watts", "voltage", "current"],
			    "a": ["wattHours"],
			    "s": ["phase"]
			  }
			}""";

	/** A stream metadata ID example. */
	public static final String STREAM_META_ID = """
			{
			  "success": true,
			  "data": {
			    "streamId": "7714f762-2361-4ec2-98ab-7e96807b32a6",
			    "kind": "n",
			    "objectId": 123,
			    "sourceId": "/meter/1"
			  }
			}""";

	/** An alias save request example. */
	public static final String ALIAS_INPUT = """
			{
			  "objectId": 321,
			  "sourceId": "/mine/meter",
			  "originalObjectId": 123,
			  "originalSourceId": "/meter/1"
			}""";

	/** An alias example. */
	public static final String ALIAS = """
			{
			  "success": true,
			  "data": {
			    "streamId": "949e2fc5-38b9-4e9b-9486-abe369da0eff",
			    "created": "2026-12-23 22:21:28.490397Z",
			    "modified": "2026-12-23 22:21:28.490399Z",
			    "kind": "n",
			    "objectId": 321,
			    "sourceId": "/mine/meter",
			    "originalObjectId": 123,
			    "originalSourceId": "/meter/1"
			  }
			}""";

	/** An alias list example. */
	public static final String ALIAS_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "streamId": "949e2fc5-38b9-4e9b-9486-abe369da0eff",
			        "created": "2026-12-23 22:21:28.490397Z",
			        "modified": "2026-12-23 22:21:28.490399Z",
			        "kind": "n",
			        "objectId": 321,
			        "sourceId": "/mine/meter",
			        "originalObjectId": 123,
			        "originalSourceId": "/meter/1"
			      }
			    ]
			  }
			}""";

	/** An alias list CSV example. */
	public static final String ALIAS_LIST_CSV = """
			created,id,kind,modified,objectId,originalObjectId,originalSourceId,sourceId,streamId
			2026-12-23T22:21:28.490397Z,949e2fc5-38b9-4e9b-9486-abe369da0eff,Node,2026-12-23T22:21:28.490399Z,321,123,/meter/1,/mine/meter,949e2fc5-38b9-4e9b-9486-abe369da0eff
			""";

	/** A bulk alias create request example. */
	public static final String ALIAS_BULK_INPUT = """
			[
			  {
			    "objectId": 321,
			    "sourceId": "/shared/meter/a",
			    "originalObjectId": 456,
			    "originalSourceId": "meter/a"
			  },
			  {
			    "objectId": 321,
			    "sourceId": "/shared/meter/b",
			    "originalObjectId": 456,
			    "originalSourceId": "meter/b"
			  }
			]""";

	/** A bulk alias create response example. */
	public static final String ALIAS_BULK = """
			{
			  "success": true,
			  "data": [
			    {
			      "streamId": "d9c4a6d8-5b3b-4faa-8a5b-6c0fb52fc4c9",
			      "created": "2026-12-23 22:21:28.867795Z",
			      "modified": "2026-12-23 22:21:28.867832Z",
			      "kind": "n",
			      "objectId": 321,
			      "sourceId": "/shared/meter/a",
			      "originalObjectId": 456,
			      "originalSourceId": "meter/a"
			    },
			    {
			      "streamId": "29edb668-3caf-464d-99c2-9dc0bc7b1ffd",
			      "created": "2026-12-23 22:21:28.867795Z",
			      "modified": "2026-12-23 22:21:28.868948Z",
			      "kind": "n",
			      "objectId": 321,
			      "sourceId": "/shared/meter/b",
			      "originalObjectId": 456,
			      "originalSourceId": "meter/b"
			    }
			  ]
			}""";

	/** An alias grant save request example. */
	public static final String GRANT_INPUT = """
			{
			  "enabled": true,
			  "granteeId": 1,
			  "nodeIds": [456],
			  "sourceIds": ["meter/*"]
			}""";

	/** An alias grant example. */
	public static final String GRANT = """
			{
			  "success": true,
			  "data": {
			    "userId": 2,
			    "grantId": 1,
			    "created": "2026-12-23 22:21:28.573149Z",
			    "modified": "2026-12-23 22:21:28.682701Z",
			    "enabled": true,
			    "allowPublic": false,
			    "granteeId": 1,
			    "nodeIds": [456],
			    "sourceIds": ["meter/*"]
			  }
			}""";

	/** An alias grant list example. */
	public static final String GRANT_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 2,
			        "grantId": 1,
			        "created": "2026-12-23 22:21:28.573149Z",
			        "modified": "2026-12-23 22:21:28.682701Z",
			        "enabled": true,
			        "allowPublic": false,
			        "granteeId": 1,
			        "nodeIds": [456],
			        "sourceIds": ["meter/*"]
			      }
			    ]
			  }
			}""";

	/** A list example of the streams an account can create aliases of. */
	public static final String GRANT_STREAM_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "userId": 2,
			        "objectId": 456,
			        "sourceId": "meter/a"
			      },
			      {
			        "userId": 2,
			        "objectId": 456,
			        "sourceId": "meter/b"
			      }
			    ]
			  }
			}""";

}
