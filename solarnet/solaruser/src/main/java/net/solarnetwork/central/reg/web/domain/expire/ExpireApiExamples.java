/* ==================================================================
 * ExpireApiExamples.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

/**
 * Datum expire and delete API documentation examples.
 *
 * <p>
 * The examples are based on real responses from a development server, with
 * their IDs, dates, and counts changed.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class ExpireApiExamples {

	private ExpireApiExamples() {
		// not available
	}

	/** An aggregation types example. */
	public static final String AGGREGATIONS = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "0",
			      "locale": "en-NZ",
			      "localizedDescription": "None",
			      "localizedName": "None"
			    },
			    {
			      "id": "15m",
			      "locale": "en-NZ",
			      "localizedDescription": "15 Minute",
			      "localizedName": "15 Minute"
			    },
			    {
			      "id": "h",
			      "locale": "en-NZ",
			      "localizedDescription": "Hour",
			      "localizedName": "Hour"
			    },
			    {
			      "id": "d",
			      "locale": "en-NZ",
			      "localizedDescription": "Day",
			      "localizedName": "Day"
			    },
			    {
			      "id": "M",
			      "locale": "en-NZ",
			      "localizedDescription": "Month",
			      "localizedName": "Month"
			    }
			  ]
			}""";

	/** An expire policy to create. */
	public static final String POLICY_INPUT = """
			{
			  "name": "Raw power after 2y",
			  "serviceIdentifier": "net.solarnetwork.central.user.expire.standard.DefaultUserExpireDataFilterService",
			  "active": false,
			  "expireDays": 730,
			  "datumFilter": {
			    "aggregationKey": "0",
			    "nodeIds": [123],
			    "sourceIds": ["/power/*"]
			  }
			}""";

	/** An expire policy to update. */
	public static final String POLICY_UPDATE_INPUT = """
			{
			  "id": 6,
			  "name": "Raw power after 2y",
			  "serviceIdentifier": "net.solarnetwork.central.user.expire.standard.DefaultUserExpireDataFilterService",
			  "active": true,
			  "expireDays": 730,
			  "datumFilter": {
			    "aggregationKey": "0",
			    "nodeIds": [123],
			    "sourceIds": ["/power/*"]
			  }
			}""";

	/** An expire policy example. */
	public static final String POLICY = """
			{
			  "success": true,
			  "data": {
			    "id": 6,
			    "created": "2026-12-24 02:30:00.692667Z",
			    "userId": 42,
			    "name": "Raw power after 2y",
			    "serviceIdentifier": "net.solarnetwork.central.user.expire.standard.DefaultUserExpireDataFilterService",
			    "active": false,
			    "expireDays": 730,
			    "datumFilter": {
			      "nodeIds": [123],
			      "sourceIds": ["/power/*"],
			      "aggregation": "None",
			      "aggregationKey": "0"
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An expire policy list example. */
	public static final String POLICY_LIST = """
			{
			  "success": true,
			  "data": {
			    "dataConfigs": [
			      {
			        "id": 5,
			        "created": "2026-12-24 01:49:11.335174Z",
			        "userId": 42,
			        "name": "Fleeting",
			        "serviceIdentifier": "net.solarnetwork.central.user.expire.standard.DefaultUserExpireDataFilterService",
			        "active": true,
			        "expireDays": 7,
			        "datumFilter": {
			          "sourceIds": ["/power/switch/*"],
			          "aggregation": "Month",
			          "aggregationKey": "M"
			        }
			      },
			      {
			        "id": 6,
			        "created": "2026-12-24 02:30:00.692667Z",
			        "userId": 42,
			        "name": "Raw power after 2y",
			        "serviceIdentifier": "net.solarnetwork.central.user.expire.standard.DefaultUserExpireDataFilterService",
			        "active": false,
			        "expireDays": 730,
			        "datumFilter": {
			          "nodeIds": [123],
			          "sourceIds": ["/power/*"],
			          "aggregation": "None",
			          "aggregationKey": "0"
			        },
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An expire policy preview example. */
	public static final String POLICY_COUNTS = """
			{
			  "success": true,
			  "data": {
			    "date": "2026-12-26 11:00:00Z",
			    "datumTotalCount": 1282,
			    "datumCount": 819,
			    "datumFifteenMinuteCount": 275,
			    "datumHourlyCount": 188
			  }
			}""";

	/** The fields of a datum delete form. */
	public static final String DELETE_INPUT = """
			{
			  "nodeIds": "123",
			  "sourceIds": "/power/1,/power/2",
			  "localStartDate": "2026-01-01T00:00",
			  "localEndDate": "2026-02-01T00:00"
			}""";

	/** A datum delete preview example. */
	public static final String DELETE_COUNTS = """
			{
			  "success": true,
			  "data": {
			    "date": "2026-12-26 18:54:01.803098Z",
			    "datumTotalCount": 25360,
			    "datumCount": 17856,
			    "datumFifteenMinuteCount": 5952,
			    "datumHourlyCount": 1488,
			    "datumDailyCount": 62,
			    "datumMonthlyCount": 2
			  }
			}""";

	/** A queued datum delete job example. */
	public static final String JOB = """
			{
			  "success": true,
			  "data": {
			    "userId": 42,
			    "id": "7d8a3ad7-0c2c-44ab-b708-6555296f4af3",
			    "completionDate": 0,
			    "configuration": {
			      "nodeIds": [123],
			      "sourceIds": ["/power/1", "/power/2"],
			      "localStartDate": "2026-01-01 00:00:00",
			      "localEndDate": "2026-02-01 00:00:00"
			    },
			    "jobDuration": "PT0S",
			    "jobId": "7d8a3ad7-0c2c-44ab-b708-6555296f4af3",
			    "jobState": "Queued",
			    "jobStateKey": "q",
			    "percentComplete": 0.0,
			    "resultCount": 0,
			    "startedDate": 0,
			    "submitDate": 1798311241925,
			    "success": false
			  }
			}""";

	/** A completed datum delete job example. */
	public static final String COMPLETED_JOB = """
			{
			  "success": true,
			  "data": {
			    "userId": 42,
			    "id": "7d8a3ad7-0c2c-44ab-b708-6555296f4af3",
			    "completionDate": 1798311369241,
			    "configuration": {
			      "nodeIds": [123],
			      "sourceIds": ["/power/1", "/power/2"],
			      "localStartDate": "2026-01-01 00:00:00",
			      "localEndDate": "2026-02-01 00:00:00"
			    },
			    "jobDuration": "PT1.169S",
			    "jobId": "7d8a3ad7-0c2c-44ab-b708-6555296f4af3",
			    "jobState": "Completed",
			    "jobStateKey": "c",
			    "message": "Deleted 17856 datum.",
			    "percentComplete": 1.0,
			    "resultCount": 17856,
			    "startedDate": 1798311368072,
			    "submitDate": 1798311241925,
			    "success": true
			  }
			}""";

	/** A datum delete job list example. */
	public static final String JOB_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 42,
			      "id": "7d8a3ad7-0c2c-44ab-b708-6555296f4af3",
			      "completionDate": 1798311369241,
			      "configuration": {
			        "nodeIds": [123],
			        "sourceIds": ["/power/1", "/power/2"],
			        "localStartDate": "2026-01-01 00:00:00",
			        "localEndDate": "2026-02-01 00:00:00"
			      },
			      "jobDuration": "PT1.169S",
			      "jobId": "7d8a3ad7-0c2c-44ab-b708-6555296f4af3",
			      "jobState": "Completed",
			      "jobStateKey": "c",
			      "message": "Deleted 17856 datum.",
			      "percentComplete": 1.0,
			      "resultCount": 17856,
			      "startedDate": 1798311368072,
			      "submitDate": 1798311241925,
			      "success": true
			    }
			  ]
			}""";

	/** Datum identifiers to delete, by node and source. */
	public static final String IDS_INPUT = """
			[
			  {
			    "objectId": 123,
			    "sourceId": "/meter/1",
			    "timestamp": "2026-12-24 02:30:00Z"
			  },
			  {
			    "objectId": 123,
			    "sourceId": "/meter/1",
			    "timestamp": "2026-12-24 02:35:00Z"
			  }
			]""";

	/** Datum identifiers to delete, by stream. */
	public static final String STREAM_IDS_INPUT = """
			[
			  {
			    "streamId": "f59d583e-f5a9-48e4-9b00-f837ca87b5b7",
			    "timestamp": "2026-12-24 02:30:00Z"
			  },
			  {
			    "streamId": "f59d583e-f5a9-48e4-9b00-f837ca87b5b7",
			    "timestamp": "2026-12-24 02:35:00Z"
			  }
			]""";

	/** Identifiers of deleted datum example. */
	public static final String DELETED_IDS = """
			{
			  "success": true,
			  "data": [
			    {
			      "kind": "n",
			      "streamId": "f59d583e-f5a9-48e4-9b00-f837ca87b5b7",
			      "objectId": 123,
			      "sourceId": "/meter/1",
			      "timestamp": "2026-12-24 02:30:00Z",
			      "aggregation": "None"
			    },
			    {
			      "kind": "n",
			      "streamId": "f59d583e-f5a9-48e4-9b00-f837ca87b5b7",
			      "objectId": 123,
			      "sourceId": "/meter/1",
			      "timestamp": "2026-12-24 02:35:00Z",
			      "aggregation": "None"
			    }
			  ]
			}""";

}
