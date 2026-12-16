/* ==================================================================
 * QueryApiExamples.java - 16/12/2026 6:10:11 pm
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

package net.solarnetwork.central.query.web.domain;

/**
 * SolarQuery API documentation examples.
 *
 * <p>
 * The examples are real responses from a development server, trimmed to a few
 * results.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class QueryApiExamples {

	private QueryApiExamples() {
		// not available
	}

	/** A datum stream datum list example. */
	public static final String STREAM_DATUM_LIST = """
			{
			  "success": true,
			  "meta": [
			    {
			      "streamId": "46b86818-3b77-4be8-b087-35e705dbcfc2",
			      "zone": "Pacific/Auckland",
			      "kind": "n",
			      "objectId": 901,
			      "sourceId": "/e2e/meter",
			      "i": ["watts", "voltage"],
			      "a": ["wattHours"],
			      "s": ["phase"]
			    }
			  ],
			  "data": [
			    [0, 1797292800000, 1500, 230, 12528000, "PhaseA"],
			    [0, 1797293100000, 1522, 230, 12528125, "PhaseA"],
			    [0, 1797293400000, 1544, 230, 12528250, "PhaseA"]
			  ]
			}""";

	/** A datum stream datum list example, with {@code Day} aggregation. */
	public static final String STREAM_DATUM_LIST_AGGREGATE = """
			{
			  "success": true,
			  "meta": [
			    {
			      "streamId": "46b86818-3b77-4be8-b087-35e705dbcfc2",
			      "zone": "Pacific/Auckland",
			      "kind": "n",
			      "objectId": 901,
			      "sourceId": "/e2e/meter",
			      "i": ["watts", "voltage"],
			      "a": ["wattHours"],
			      "s": ["phase"]
			    }
			  ],
			  "data": [
			    [
			      0,
			      [1797246000000, null],
			      [1500, 288, 500, 2500],
			      [230, 288, 230, 230],
			      [36000, 12508500, 12544500],
			      "PhaseA"
			    ],
			    [
			      0,
			      [1797332400000, null],
			      [1174.9902439024390244, 205, 500, 2366],
			      [230, 205, 230, 230],
			      [25500, 12544500, 12570000],
			      "PhaseA"
			    ]
			  ]
			}""";

	/** A datum stream datum list CSV example. */
	public static final String STREAM_DATUM_LIST_CSV = """
			ts,streamId,objectId,sourceId,watts,voltage,wattHours,phase,tags
			2026-12-15T00:00:00Z,46b86818-3b77-4be8-b087-35e705dbcfc2,901,/e2e/meter,1500,230,12528000,\
			PhaseA,
			2026-12-15T00:05:00Z,46b86818-3b77-4be8-b087-35e705dbcfc2,901,/e2e/meter,1522,230,12528125,\
			PhaseA,
			2026-12-15T00:10:00Z,46b86818-3b77-4be8-b087-35e705dbcfc2,901,/e2e/meter,1544,230,12528250,\
			PhaseA,
			""";

	/**
	 * A datum stream reading list example, with the {@code Difference} reading
	 * type.
	 */
	public static final String STREAM_READING_LIST = """
			{
			  "success": true,
			  "meta": [
			    {
			      "streamId": "46b86818-3b77-4be8-b087-35e705dbcfc2",
			      "zone": "Pacific/Auckland",
			      "kind": "n",
			      "objectId": 901,
			      "sourceId": "/e2e/meter",
			      "i": ["watts", "voltage"],
			      "a": ["wattHours"],
			      "s": ["phase"]
			    }
			  ],
			  "data": [
			    [
			      0,
			      [1797206400000, 1797379200000],
			      null,
			      null,
			      [72000, 12492000, 12564000],
			      null
			    ]
			  ]
			}""";

	/**
	 * A datum stream reading list CSV example, with the {@code Difference}
	 * reading type.
	 */
	public static final String STREAM_READING_LIST_CSV = """
			ts_start,ts_end,streamId,objectId,sourceId,watts,watts_count,watts_min,watts_max,voltage,\
			voltage_count,voltage_min,voltage_max,wattHours,wattHours_start,wattHours_end,phase,tags
			2026-12-14T00:00:00Z,2026-12-16T00:00:00Z,46b86818-3b77-4be8-b087-35e705dbcfc2,901,\
			/e2e/meter,,,,,,,,,72000,12492000,12564000,,
			""";

	/** A node datum stream metadata list example. */
	public static final String STREAM_META_NODE_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "streamId": "46b86818-3b77-4be8-b087-35e705dbcfc2",
			      "zone": "Pacific/Auckland",
			      "kind": "n",
			      "objectId": 901,
			      "sourceId": "/e2e/meter",
			      "i": ["watts", "voltage"],
			      "a": ["wattHours"],
			      "s": ["phase"]
			    },
			    {
			      "streamId": "508fe916-34fc-4ade-b096-697e57681f23",
			      "zone": "Pacific/Auckland",
			      "kind": "n",
			      "objectId": 901,
			      "sourceId": "/e2e/pv",
			      "i": ["watts", "voltage"],
			      "a": ["wattHours"],
			      "s": ["phase"]
			    }
			  ]
			}""";

	/** A node datum stream metadata ID list example. */
	public static final String STREAM_META_NODE_ID_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "streamId": "46b86818-3b77-4be8-b087-35e705dbcfc2",
			      "kind": "n",
			      "objectId": 901,
			      "sourceId": "/e2e/meter"
			    },
			    {
			      "streamId": "508fe916-34fc-4ade-b096-697e57681f23",
			      "kind": "n",
			      "objectId": 901,
			      "sourceId": "/e2e/pv"
			    }
			  ]
			}""";

	/** A node datum stream metadata ID list CSV example. */
	public static final String STREAM_META_NODE_ID_LIST_CSV = """
			kind,objectId,sourceId,streamId
			Node,901,/e2e/meter,46b86818-3b77-4be8-b087-35e705dbcfc2
			Node,901,/e2e/pv,508fe916-34fc-4ade-b096-697e57681f23
			""";

	/** A location datum stream metadata list example. */
	public static final String STREAM_META_LOC_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "streamId": "cd180446-c5ba-4417-9984-b26988aacb92",
			      "zone": "Pacific/Auckland",
			      "kind": "l",
			      "objectId": 1,
			      "sourceId": "/e2e/weather",
			      "i": ["temp", "humidity"],
			      "s": ["sky"]
			    }
			  ]
			}""";

	/** A location datum stream metadata ID list example. */
	public static final String STREAM_META_LOC_ID_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "streamId": "cd180446-c5ba-4417-9984-b26988aacb92",
			      "kind": "l",
			      "objectId": 1,
			      "sourceId": "/e2e/weather"
			    }
			  ]
			}""";

	/** A location datum stream metadata ID list CSV example. */
	public static final String STREAM_META_LOC_ID_LIST_CSV = """
			kind,objectId,sourceId,streamId
			Location,1,/e2e/weather,cd180446-c5ba-4417-9984-b26988aacb92
			""";

	/** A datum list example. */
	public static final String DATUM_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "created": "2026-12-15 00:00:00Z",
			        "localDate": "2026-12-15",
			        "localTime": "13:00",
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "watts": 1500,
			        "voltage": 230,
			        "wattHours": 12528000,
			        "phase": "PhaseA"
			      },
			      {
			        "created": "2026-12-15 00:05:00Z",
			        "localDate": "2026-12-15",
			        "localTime": "13:05",
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "watts": 1522,
			        "voltage": 230,
			        "wattHours": 12528125,
			        "phase": "PhaseA"
			      }
			    ]
			  }
			}""";

	/** A datum list example, with {@code Day} aggregation. */
	public static final String DATUM_LIST_AGGREGATE = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "created": "2026-12-14 11:00:00Z",
			        "localDate": "2026-12-15",
			        "localTime": "00:00",
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "watts_min": 500,
			        "watts_max": 2500,
			        "voltage_min": 230,
			        "voltage_max": 230,
			        "watts": 1500,
			        "voltage": 230,
			        "wattHours": 36000,
			        "phase": "PhaseA"
			      },
			      {
			        "created": "2026-12-15 11:00:00Z",
			        "localDate": "2026-12-16",
			        "localTime": "00:00",
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "watts_min": 500,
			        "watts_max": 2366,
			        "voltage_min": 230,
			        "voltage_max": 230,
			        "watts": 1174.9902439024390244,
			        "voltage": 230,
			        "wattHours": 25500,
			        "phase": "PhaseA"
			      }
			    ]
			  }
			}""";

	/** A most recent datum example. */
	public static final String DATUM_MOST_RECENT = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "created": "2026-12-16 04:00:00Z",
			        "localDate": "2026-12-16",
			        "localTime": "17:00",
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "watts": 2366,
			        "voltage": 230,
			        "wattHours": 12570000,
			        "phase": "PhaseA"
			      },
			      {
			        "created": "2026-12-16 04:00:00Z",
			        "localDate": "2026-12-16",
			        "localTime": "17:00",
			        "nodeId": 901,
			        "sourceId": "/e2e/pv",
			        "watts": 4665,
			        "voltage": 230,
			        "wattHours": 20950000,
			        "phase": "PhaseA"
			      }
			    ]
			  }
			}""";

	/** A datum reading example, with the {@code Difference} reading type. */
	public static final String DATUM_READING = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "created": "2026-12-14 00:00:00Z",
			        "localDate": "2026-12-14",
			        "localTime": "13:00",
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "wattHours_start": 12492000,
			        "wattHours_end": 12564000,
			        "wattHours": 72000,
			        "timeZone": "Pacific/Auckland",
			        "endDate": "2026-12-16 00:00:00Z",
			        "localEndDate": "2026-12-16 13:00:00"
			      }
			    ]
			  }
			}""";

	/**
	 * A datum reading example, with the {@code Difference} reading type and
	 * {@code Day} aggregation.
	 */
	public static final String DATUM_READING_AGGREGATE = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "created": "2026-12-14 11:00:00Z",
			        "localDate": "2026-12-15",
			        "localTime": "00:00",
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "watts_min": 500,
			        "watts_max": 2500,
			        "voltage_min": 230,
			        "voltage_max": 230,
			        "watts": 1500,
			        "voltage": 230,
			        "wattHours_start": 12508500,
			        "wattHours_end": 12544500,
			        "wattHours": 36000,
			        "phase": "PhaseA"
			      },
			      {
			        "created": "2026-12-15 11:00:00Z",
			        "localDate": "2026-12-16",
			        "localTime": "00:00",
			        "nodeId": 901,
			        "sourceId": "/e2e/meter",
			        "watts_min": 500,
			        "watts_max": 2366,
			        "voltage_min": 230,
			        "voltage_max": 230,
			        "watts": 1174.9902439024390244,
			        "voltage": 230,
			        "wattHours_start": 12544500,
			        "wattHours_end": 12570000,
			        "wattHours": 25500,
			        "phase": "PhaseA"
			      }
			    ]
			  }
			}""";

	/** A datum list CSV example. */
	public static final String DATUM_LIST_CSV = """
			created,localDate,localTime,nodeId,sourceId,watts,voltage,wattHours,phase
			2026-12-15T00:00:00Z,2026-12-15,13:00,901,/e2e/meter,1500,230,12528000,PhaseA
			2026-12-15T00:05:00Z,2026-12-15,13:05,901,/e2e/meter,1522,230,12528125,PhaseA
			""";

	/** A most recent datum CSV example. */
	public static final String DATUM_MOST_RECENT_CSV = """
			created,localDate,localTime,nodeId,sourceId,watts,voltage,wattHours,phase
			2026-12-16T04:00:00Z,2026-12-16,17:00,901,/e2e/meter,2366,230,12570000,PhaseA
			2026-12-16T04:00:00Z,2026-12-16,17:00,901,/e2e/pv,4665,230,20950000,PhaseA
			""";

	/**
	 * A datum reading CSV example, with the {@code Difference} reading type.
	 */
	public static final String DATUM_READING_CSV = """
			created,localDate,localTime,nodeId,sourceId,wattHours_start,wattHours_end,wattHours,\
			timeZone,endDate,localEndDate
			2026-12-14T00:00:00Z,2026-12-14,13:00,901,/e2e/meter,12492000,12564000,72000,\
			Pacific/Auckland,2026-12-16 00:00:00Z,2026-12-16 13:00:00
			""";

	/** A node datum metadata example. */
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

	/** A node datum metadata example, for one source. */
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

	/** A reportable interval example. */
	public static final String REPORTABLE_INTERVAL = """
			{
			  "success": true,
			  "data": {
			    "dayCount": 3,
			    "endDate": "2026-12-16 17:00:00",
			    "endDateMillis": 1797393600000,
			    "monthCount": 1,
			    "startDate": "2026-12-14 11:00:00",
			    "startDateMillis": 1797199200000,
			    "timeZone": "Pacific/Auckland",
			    "yearCount": 1
			  }
			}""";

	/** A reportable interval CSV example. */
	public static final String REPORTABLE_INTERVAL_CSV = """
			dayCount,endDate,endDateMillis,monthCount,startDate,startDateMillis,timeZone,yearCount
			3,2026-12-16T17:00,1797393600000,1,2026-12-14T11:00,1797199200000,Pacific/Auckland,1
			""";

	/** A reportable sources example, for one node. */
	public static final String SOURCES = """
			{
			  "success": true,
			  "data": ["/e2e/meter", "/e2e/pv"]
			}""";

	/** A node and source IDs example. */
	public static final String NODE_SOURCES = """
			{
			  "success": true,
			  "data": [
			    {
			      "nodeId": 901,
			      "sourceId": "/e2e/meter"
			    },
			    {
			      "nodeId": 901,
			      "sourceId": "/e2e/pv"
			    },
			    {
			      "nodeId": 902,
			      "sourceId": "/e2e/meter"
			    }
			  ]
			}""";

	/** A node and source IDs CSV example. */
	public static final String NODE_SOURCES_CSV = """
			id,nodeId,objectId,sourceId
			1653c8fbaa4eb59c6acd0b08eb28c4deee9d24a9,901,901,/e2e/meter
			1a363ebf684d67648b594b24ddd8b159ff90f2c9,901,901,/e2e/pv
			11dbd17a03ba09d1a885d7f40c26304ec5994523,902,902,/e2e/meter
			""";

	/** A node IDs example. */
	public static final String NODES = """
			{
			  "success": true,
			  "data": [901, 902]
			}""";

	/** A location lookup example. */
	public static final String LOCATIONS = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "id": 1,
			        "country": "NZ",
			        "zone": "Pacific/Auckland"
			      }
			    ]
			  }
			}""";

	/** A location lookup CSV example. */
	public static final String LOCATIONS_CSV = """
			country,created,id,timeZoneId
			NZ,2026-12-15T21:32:37.485240Z,1,Pacific/Auckland
			""";

	/** A location datum list example. */
	public static final String LOCATION_DATUM_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "created": "2026-12-15 00:00:00Z",
			        "localDate": "2026-12-15",
			        "localTime": "13:00",
			        "locationId": 1,
			        "sourceId": "/e2e/weather",
			        "temp": 15.0,
			        "humidity": 70,
			        "sky": "Clear"
			      },
			      {
			        "created": "2026-12-15 00:05:00Z",
			        "localDate": "2026-12-15",
			        "localTime": "13:05",
			        "locationId": 1,
			        "sourceId": "/e2e/weather",
			        "temp": 15.1,
			        "humidity": 70,
			        "sky": "Clear"
			      }
			    ]
			  }
			}""";

	/** A location datum list example, with the {@code Day} aggregation. */
	public static final String LOCATION_DATUM_LIST_AGGREGATE = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "created": "2026-12-14 11:00:00Z",
			        "localDate": "2026-12-15",
			        "localTime": "00:00",
			        "locationId": 1,
			        "sourceId": "/e2e/weather",
			        "temp_min": 10.0,
			        "temp_max": 20.0,
			        "humidity_min": 70,
			        "humidity_max": 70,
			        "temp": 15,
			        "humidity": 70,
			        "sky": "Clear"
			      },
			      {
			        "created": "2026-12-15 11:00:00Z",
			        "localDate": "2026-12-16",
			        "localTime": "00:00",
			        "locationId": 1,
			        "sourceId": "/e2e/weather",
			        "temp_min": 10.0,
			        "temp_max": 19.3,
			        "humidity_min": 70,
			        "humidity_max": 70,
			        "temp": 13.3741463414634146,
			        "humidity": 70,
			        "sky": "Clear"
			      }
			    ]
			  }
			}""";

	/** A location datum list CSV example. */
	public static final String LOCATION_DATUM_LIST_CSV = """
			created,localDate,localTime,locationId,sourceId,temp,humidity,sky
			2026-12-15T00:00:00Z,2026-12-15,13:00,1,/e2e/weather,15.0,70,Clear
			2026-12-15T00:05:00Z,2026-12-15,13:05,1,/e2e/weather,15.1,70,Clear
			""";

	/** A most recent location datum example. */
	public static final String LOCATION_DATUM_MOST_RECENT = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "created": "2026-12-16 04:00:00Z",
			        "localDate": "2026-12-16",
			        "localTime": "17:00",
			        "locationId": 1,
			        "sourceId": "/e2e/weather",
			        "temp": 19.3,
			        "humidity": 70,
			        "sky": "Clear"
			      }
			    ]
			  }
			}""";

	/** A most recent location datum CSV example. */
	public static final String LOCATION_DATUM_MOST_RECENT_CSV = """
			created,localDate,localTime,locationId,sourceId,temp,humidity,sky
			2026-12-16T04:00:00Z,2026-12-16,17:00,1,/e2e/weather,19.3,70,Clear
			""";

	/** A location reportable interval example. */
	public static final String LOCATION_REPORTABLE_INTERVAL = """
			{
			  "success": true,
			  "data": {
			    "dayCount": 3,
			    "endDate": "2026-12-16 17:00:00",
			    "endDateMillis": 1797393600000,
			    "monthCount": 1,
			    "startDate": "2026-12-14 17:00:00",
			    "startDateMillis": 1797220800000,
			    "timeZone": "Pacific/Auckland",
			    "yearCount": 1
			  }
			}""";

	/** A location reportable interval CSV example. */
	public static final String LOCATION_REPORTABLE_INTERVAL_CSV = """
			dayCount,endDate,endDateMillis,monthCount,startDate,startDateMillis,timeZone,yearCount
			3,2026-12-16T17:00,1797393600000,1,2026-12-14T17:00,1797220800000,Pacific/Auckland,1
			""";

	/** A location reportable sources example. */
	public static final String LOCATION_SOURCES = """
			{
			  "success": true,
			  "data": ["/e2e/weather"]
			}""";

	/** A find location datum metadata example, with a {@code query}. */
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

	/** A location datum metadata example. */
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

	/** A user metadata example. */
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

	/** A refreshed signing key example. */
	public static final String SIGNING_KEY = """
			{
			  "success": true,
			  "data": {
			    "key": "22dd38b0a4c4bfc66968dd2bc153174fc1a58a03dd7d5957a9c8702d2e790ade"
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

}
