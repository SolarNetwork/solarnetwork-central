/* ==================================================================
 * DatumApiExamples.java - 25/12/2026 7:03:23 am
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

package net.solarnetwork.central.reg.web.domain.datum;

/**
 * Datum auxiliary and maintenance API documentation examples.
 *
 * <p>
 * The examples are based on real responses from a development server, with
 * their node and source IDs changed.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class DatumApiExamples {

	private DatumApiExamples() {
		// not available
	}

	/** A datum auxiliary record to store. */
	public static final String AUXILIARY_INPUT = """
			{
			  "created": "2026-12-24 02:30:00Z",
			  "nodeId": 123,
			  "sourceId": "/meter/1",
			  "type": "Reset",
			  "notes": "Meter replaced.",
			  "final": {
			    "a": {
			      "wattHours": 5632000
			    }
			  },
			  "start": {
			    "a": {
			      "wattHours": 0
			    }
			  },
			  "meta": {
			    "m": {
			      "serial": "ABC-123"
			    }
			  }
			}""";

	/** A datum auxiliary record to move. */
	public static final String AUXILIARY_MOVE_INPUT = """
			{
			  "from": {
			    "created": "2026-12-24 02:30:00Z",
			    "nodeId": 123,
			    "sourceId": "/meter/1",
			    "type": "Reset"
			  },
			  "to": {
			    "created": "2026-12-24 02:45:00Z",
			    "nodeId": 123,
			    "sourceId": "/meter/1",
			    "type": "Reset",
			    "notes": "Meter replaced.",
			    "final": {
			      "a": {
			        "wattHours": 5632000
			      }
			    },
			    "start": {
			      "a": {
			        "wattHours": 0
			      }
			    }
			  }
			}""";

	/** A datum auxiliary list example. */
	public static final String AUXILIARY_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "created": "2026-12-24 02:30:00Z",
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "type": "Reset",
			        "localDate": "2026-12-24",
			        "localTime": "15:30:00",
			        "updated": "2026-12-24 17:59:48.811355Z",
			        "notes": "Meter replaced.",
			        "final": {
			          "a": {
			            "wattHours": 5632000
			          }
			        },
			        "start": {
			          "a": {
			            "wattHours": 0
			          }
			        },
			        "meta": {
			          "m": {
			            "serial": "ABC-123"
			          }
			        }
			      }
			    ]
			  }
			}""";

	/** A datum auxiliary view example. */
	public static final String AUXILIARY = """
			{
			  "success": true,
			  "data": {
			    "created": "2026-12-24 02:30:00Z",
			    "nodeId": 123,
			    "sourceId": "/meter/1",
			    "type": "Reset",
			    "updated": "2026-12-24 17:59:48.811355Z",
			    "notes": "Meter replaced.",
			    "final": {
			      "a": {
			        "wattHours": 5632000
			      }
			    },
			    "start": {
			      "a": {
			        "wattHours": 0
			      }
			    },
			    "meta": {
			      "m": {
			        "serial": "ABC-123"
			      }
			    }
			  }
			}""";

	/** A datum auxiliary moved example. */
	public static final String AUXILIARY_MOVED = """
			{
			  "success": true,
			  "data": true
			}""";

	/** A datum auxiliary not moved example. */
	public static final String AUXILIARY_NOT_MOVED = """
			{
			  "success": true,
			  "data": false
			}""";

	/** The datum aggregates to mark as stale, as form fields. */
	public static final String STALE_AGGREGATE_MARK_INPUT = """
			{
			  "nodeId": 123,
			  "sourceId": "/meter/1",
			  "startDate": "2026-12-01",
			  "endDate": "2026-12-25"
			}""";

	/** A stale datum aggregate list example. */
	public static final String STALE_AGGREGATE_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 3,
			    "startingOffset": 0,
			    "returnedResultCount": 3,
			    "results": [
			      {
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "startDate": "2026-12-23 11:00:00Z",
			        "kind": "d",
			        "created": "2026-12-24 02:30:41.519024Z"
			      },
			      {
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "startDate": "2026-12-24 01:00:00Z",
			        "kind": "h",
			        "created": "2026-12-24 02:31:07.284913Z"
			      },
			      {
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "startDate": "2026-12-24 02:00:00Z",
			        "kind": "h",
			        "created": "2026-12-24 02:31:07.284913Z"
			      }
			    ]
			  }
			}""";

	/** Datum insight statistics. */
	public static final String INSIGHT_STATISTICS = """
			{
			  "success": true,
			  "data": {
			    "counts": [
			      {
			        "ts": "2026-12-28 11:00:00Z",
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "datumTotalCount": 1561,
			        "datumCount": 1440,
			        "datumFifteenMinuteCount": 96,
			        "datumHourlyCount": 24,
			        "datumDailyCount": 1,
			        "datumPropertyPostedCount": 4320,
			        "datumQueryCount": 288
			      }
			    ],
			    "accumulative": [
			      {
			        "ts": "2026-12-28 11:00:00Z",
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "datumTotalCount": 112104,
			        "datumCount": 100000,
			        "datumFifteenMinuteCount": 9600,
			        "datumHourlyCount": 2400,
			        "datumDailyCount": 100,
			        "datumMonthlyCount": 4
			      }
			    ],
			    "accumulativeTotalDatumCount": 100000,
			    "accumulativeTotalDatumDailyCount": 100,
			    "accumulativeTotalDatumFifteenMinuteCount": 9600,
			    "accumulativeTotalDatumHourlyCount": 2400,
			    "accumulativeTotalDatumMonthlyCount": 4,
			    "accumulativeTotalDatumTotalCount": 112104,
			    "activeNodeCount": 1,
			    "activeSourceCount": 1,
			    "nodeCount": 1,
			    "sourceCount": 1
			  }
			}""";

}
