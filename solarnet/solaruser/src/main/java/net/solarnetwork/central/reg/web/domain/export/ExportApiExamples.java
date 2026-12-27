/* ==================================================================
 * ExportApiExamples.java - 27/12/2026 10:00:00 pm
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

package net.solarnetwork.central.reg.web.domain.export;

/**
 * Datum export API documentation examples.
 *
 * @author matt
 * @version 1.0
 */
public final class ExportApiExamples {

	private ExportApiExamples() {
		// not available
	}

	/** An example of output format services. */
	public static final String OUTPUT_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService",
			      "locale": "en-NZ",
			      "localizedInfoMessages": {
			        "title": "CSV",
			        "desc": "Export data in comma separated values (spreadsheet) format.",
			        "includeHeader.key": "Include Header",
			        "includeHeader.desc": "Toggle the inclusion of a CSV header row."
			      },
			      "settingSpecifiers": [
			        {
			          "key": "includeHeader",
			          "defaultValue": true,
			          "falseValue": false,
			          "transient": false,
			          "trueValue": true,
			          "type": "net.solarnetwork.settings.ToggleSettingSpecifier"
			        }
			      ],
			      "localizedDescription": "Export data in comma separated values (spreadsheet) format.",
			      "localizedName": "CSV"
			    },
			    {
			      "id": "net.solarnetwork.central.datum.export.standard.JsonDatumExportOutputFormatService",
			      "locale": "en-NZ",
			      "localizedInfoMessages": {
			        "title": "JSON",
			        "desc": "Export data in JSON format."
			      },
			      "settingSpecifiers": [],
			      "localizedDescription": "Export data in JSON format.",
			      "localizedName": "JSON"
			    }
			  ]
			}""";

	/** An example of destination services, with only one of them. */
	public static final String DESTINATION_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService",
			      "locale": "en-NZ",
			      "localizedInfoMessages": {
			        "title": "S3",
			        "desc": "Save exported data to AWS S3.",
			        "path.key": "S3 Path",
			        "path.desc": "The full path to the S3 endpoint, bucket, and folder to use.",
			        "filenameTemplate.key": "Filename",
			        "filenameTemplate.desc": "A template filename to use.",
			        "accessKey.key": "Access Key",
			        "accessKey.desc": "The AWS access key to use for uploading the exported data.",
			        "secretKey.key": "Secret Key",
			        "secretKey.desc": "The AWS secret key to use for uploading the exported data."
			      },
			      "settingSpecifiers": [
			        {
			          "key": "path",
			          "defaultValue": "",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        },
			        {
			          "key": "filenameTemplate",
			          "defaultValue": "data-export-{date}.{ext}",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        },
			        {
			          "key": "accessKey",
			          "defaultValue": "",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        },
			        {
			          "key": "secretKey",
			          "defaultValue": "",
			          "markup": false,
			          "secureTextEntry": true,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        }
			      ],
			      "localizedDescription": "Save exported data to AWS S3.",
			      "localizedName": "S3"
			    }
			  ]
			}""";

	/** An example of compression types. */
	public static final String COMPRESSION_TYPES = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "g",
			      "locale": "en-NZ",
			      "localizedDescription": "GZIP compression.",
			      "localizedName": "GZIP"
			    },
			    {
			      "id": "n",
			      "locale": "en-NZ",
			      "localizedDescription": "No compression.",
			      "localizedName": "None"
			    },
			    {
			      "id": "x",
			      "locale": "en-NZ",
			      "localizedDescription": "XZ compression.",
			      "localizedName": "XZ"
			    }
			  ]
			}""";

	/** An example of schedule types. */
	public static final String SCHEDULE_TYPES = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "h",
			      "locale": "en-NZ",
			      "localizedDescription": "Once per hour.",
			      "localizedName": "Hourly"
			    },
			    {
			      "id": "d",
			      "locale": "en-NZ",
			      "localizedDescription": "Once per day.",
			      "localizedName": "Daily"
			    },
			    {
			      "id": "w",
			      "locale": "en-NZ",
			      "localizedDescription": "Once per week.",
			      "localizedName": "Weekly"
			    },
			    {
			      "id": "m",
			      "locale": "en-NZ",
			      "localizedDescription": "Once per month.",
			      "localizedName": "Monthly"
			    }
			  ]
			}""";

	/** An example of aggregation types, with only some of them. */
	public static final String AGGREGATION_TYPES = """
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

	/** An example of all the export configurations. */
	public static final String CONFIGURATIONS = """
			{
			  "success": true,
			  "data": {
			    "datumExportConfigs": [
			      {
			        "id": 14,
			        "created": "2026-12-24 02:35:05.220841Z",
			        "userId": 42,
			        "name": "Meters, daily",
			        "schedule": "Daily",
			        "scheduleKey": "d",
			        "minimumExportDate": "2026-12-26 11:00:00Z",
			        "dataConfigurationId": 11,
			        "outputConfigurationId": 12,
			        "destinationConfigurationId": 13,
			        "timeZoneId": "Pacific/Auckland",
			        "tokenId": "5Bt7IkWw42jw_peVVrbR",
			        "hourDelayOffset": 0
			      }
			    ],
			    "dataConfigs": [
			      {
			        "id": 11,
			        "created": "2026-12-24 02:30:00.692667Z",
			        "userId": 42,
			        "name": "Meters, hourly",
			        "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.DefaultDatumExportDataFilterService",
			        "datumFilter": {
			          "nodeIds": [123],
			          "sourceIds": ["/meter/*"],
			          "aggregation": "Hour",
			          "aggregationKey": "h"
			        },
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ],
			    "destinationConfigs": [
			      {
			        "id": 13,
			        "created": "2026-12-24 02:33:40.551309Z",
			        "userId": 42,
			        "name": "My bucket",
			        "serviceIdentifier": "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService",
			        "serviceProperties": {
			          "path": "s3-us-west-2.amazonaws.com/my-bucket/data-exports",
			          "filenameTemplate": "data-export-{date}.{ext}",
			          "accessKey": "mRWO6qzn57AFfIq0Qo60zyD3",
			          "secretKey": "{SSHA-256}CXZ3Rz5botMSZi4AOyKgxoJr8OoCw=="
			        },
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ],
			    "outputConfigs": [
			      {
			        "id": 12,
			        "created": "2026-12-24 02:31:12.104518Z",
			        "userId": 42,
			        "name": "CSV, compressed",
			        "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService",
			        "compressionTypeKey": "x",
			        "serviceProperties": {
			          "includeHeader": true
			        },
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An example of an export configuration to create. */
	public static final String EXPORT_INPUT = """
			{
			  "name": "Meters, daily",
			  "scheduleKey": "d",
			  "minimumExportDate": "2026-12-26 11:00:00Z",
			  "dataConfigurationId": 11,
			  "outputConfigurationId": 12,
			  "destinationConfigurationId": 13
			}""";

	/** An example of an export configuration to update. */
	public static final String EXPORT_UPDATE_INPUT = """
			{
			  "name": "Meters, weekly",
			  "scheduleKey": "w",
			  "minimumExportDate": "2026-12-20 11:00:00Z",
			  "dataConfigurationId": 11,
			  "outputConfigurationId": 12,
			  "destinationConfigurationId": 13
			}""";

	/** An example of an export configuration. */
	public static final String EXPORT = """
			{
			  "success": true,
			  "data": {
			    "id": 14,
			    "created": "2026-12-24 02:35:05.220841Z",
			    "userId": 42,
			    "name": "Meters, daily",
			    "schedule": "Daily",
			    "scheduleKey": "d",
			    "minimumExportDate": "2026-12-26 11:00:00Z",
			    "dataConfigurationId": 11,
			    "outputConfigurationId": 12,
			    "destinationConfigurationId": 13,
			    "timeZoneId": "Pacific/Auckland",
			    "tokenId": "5Bt7IkWw42jw_peVVrbR",
			    "hourDelayOffset": 0
			  }
			}""";

	/** An example of the date to continue an export from. */
	public static final String DATE_INPUT = """
			{
			  "startingExportDate": "2026-12-01 00:00"
			}""";

	/** An example of the date an export continues from. */
	public static final String DATE = """
			{
			  "success": true,
			  "data": "2026-12-01 00:00:00"
			}""";

	/** An example of a data configuration to create. */
	public static final String DATA_INPUT = """
			{
			  "name": "Meters, hourly",
			  "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.DefaultDatumExportDataFilterService",
			  "datumFilter": {
			    "nodeIds": [123],
			    "sourceIds": ["/meter/*"],
			    "aggregation": "Hour"
			  }
			}""";

	/** An example of a data configuration. */
	public static final String DATA = """
			{
			  "success": true,
			  "data": {
			    "id": 11,
			    "created": "2026-12-24 02:30:00.692667Z",
			    "userId": 42,
			    "name": "Meters, hourly",
			    "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.DefaultDatumExportDataFilterService",
			    "datumFilter": {
			      "nodeIds": [123],
			      "sourceIds": ["/meter/*"],
			      "aggregation": "Hour",
			      "aggregationKey": "h"
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of an output configuration to create. */
	public static final String OUTPUT_INPUT = """
			{
			  "name": "CSV, compressed",
			  "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService",
			  "compressionTypeKey": "x",
			  "serviceProperties": {
			    "includeHeader": true
			  }
			}""";

	/** An example of an output configuration. */
	public static final String OUTPUT = """
			{
			  "success": true,
			  "data": {
			    "id": 12,
			    "created": "2026-12-24 02:31:12.104518Z",
			    "userId": 42,
			    "name": "CSV, compressed",
			    "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService",
			    "compressionTypeKey": "x",
			    "serviceProperties": {
			      "includeHeader": true
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of an S3 destination configuration to create. */
	public static final String DESTINATION_S3_INPUT = """
			{
			  "name": "My bucket",
			  "serviceIdentifier": "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService",
			  "serviceProperties": {
			    "path": "s3-us-west-2.amazonaws.com/my-bucket/data-exports",
			    "filenameTemplate": "data-export-{date}.{ext}",
			    "accessKey": "mRWO6qzn57AFfIq0Qo60zyD3",
			    "secretKey": "alkjdsfoaseifuasldfasdfas"
			  }
			}""";

	/** An example of a HTTP destination configuration to create. */
	public static final String DESTINATION_HTTP_INPUT = """
			{
			  "name": "My server",
			  "serviceIdentifier": "net.solarnetwork.central.datum.export.dest.http.HttpDatumExportDestinationService",
			  "serviceProperties": {
			    "method": "POST",
			    "url": "https://example.com/upload/{date}.{ext}",
			    "username": "export",
			    "password": "alkjdsfoaseifuasldfasdfas"
			  }
			}""";

	/** An example of a destination configuration. */
	public static final String DESTINATION = """
			{
			  "success": true,
			  "data": {
			    "id": 13,
			    "created": "2026-12-24 02:33:40.551309Z",
			    "userId": 42,
			    "name": "My bucket",
			    "serviceIdentifier": "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService",
			    "serviceProperties": {
			      "path": "s3-us-west-2.amazonaws.com/my-bucket/data-exports",
			      "filenameTemplate": "data-export-{date}.{ext}",
			      "accessKey": "mRWO6qzn57AFfIq0Qo60zyD3",
			      "secretKey": "{SSHA-256}CXZ3Rz5botMSZi4AOyKgxoJr8OoCw=="
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of an ad hoc export with its own output and destination. */
	public static final String TASK_INPUT = """
			{
			  "name": "Meter 1, January 2026",
			  "dataConfiguration": {
			    "datumFilter": {
			      "nodeIds": [123],
			      "sourceIds": ["/meter/1"],
			      "startDate": "2026-01-01 00:00",
			      "endDate": "2026-02-01 00:00"
			    }
			  },
			  "outputConfiguration": {
			    "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService",
			    "compressionTypeKey": "x",
			    "serviceProperties": {
			      "includeHeader": true
			    }
			  },
			  "destinationConfiguration": {
			    "serviceIdentifier": "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService",
			    "serviceProperties": {
			      "path": "s3-us-west-2.amazonaws.com/my-bucket/data-exports",
			      "filenameTemplate": "data-export-{date}.{ext}",
			      "accessKey": "mRWO6qzn57AFfIq0Qo60zyD3",
			      "secretKey": "alkjdsfoaseifuasldfasdfas"
			    }
			  }
			}""";

	/** An example of an ad hoc export with a saved output and destination. */
	public static final String TASK_REFERENCE_INPUT = """
			{
			  "name": "Meter 1, January 2026",
			  "dataConfiguration": {
			    "datumFilter": {
			      "nodeIds": [123],
			      "sourceIds": ["/meter/1"],
			      "startDate": "2026-01-01 00:00",
			      "endDate": "2026-02-01 00:00"
			    }
			  },
			  "outputConfigurationId": 12,
			  "destinationConfigurationId": 13
			}""";

	/** An example of an ad hoc export task that was just submitted. */
	public static final String TASK = """
			{
			  "success": true,
			  "data": {
			    "id": "0968234c-0c6e-4a14-8e7b-9148f7e41080",
			    "userId": 42,
			    "scheduleTypeKey": "a",
			    "created": "2026-12-27 21:36:33.750221Z",
			    "config": {
			      "name": "Meter 1, January 2026",
			      "schedule": "Adhoc",
			      "dataConfiguration": {
			        "name": "Meter 1, January 2026",
			        "datumFilter": {
			          "nodeIds": [123],
			          "sourceIds": ["/meter/1"],
			          "aggregationKey": "0",
			          "startDate": "2026-01-01 00:00:00Z",
			          "endDate": "2026-02-01 00:00:00Z"
			        }
			      },
			      "outputConfiguration": {
			        "name": "Meter 1, January 2026",
			        "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService",
			        "compressionTypeKey": "x",
			        "serviceProperties": {
			          "includeHeader": true
			        }
			      },
			      "destinationConfiguration": {
			        "name": "Meter 1, January 2026",
			        "serviceIdentifier": "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService",
			        "serviceProperties": {
			          "path": "s3-us-west-2.amazonaws.com/my-bucket/data-exports",
			          "filenameTemplate": "data-export-{date}.{ext}",
			          "accessKey": "mRWO6qzn57AFfIq0Qo60zyD3",
			          "secretKey": "{SSHA-256}CXZ3Rz5botMSZi4AOyKgxoJr8OoCw=="
			        }
			      }
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of ad hoc export tasks. */
	public static final String TASK_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "0968234c-0c6e-4a14-8e7b-9148f7e41080",
			      "userId": 42,
			      "scheduleTypeKey": "a",
			      "created": "2026-12-27 21:36:33.750221Z",
			      "config": {
			        "name": "Meter 1, January 2026",
			        "schedule": "Adhoc",
			        "dataConfiguration": {
			          "name": "Meter 1, January 2026",
			          "datumFilter": {
			            "nodeIds": [123],
			            "sourceIds": ["/meter/1"],
			            "aggregation": "None",
			            "aggregationKey": "0",
			            "startDate": "2026-01-01 00:00:00Z",
			            "endDate": "2026-02-01 00:00:00Z"
			          }
			        },
			        "outputConfiguration": {
			          "name": "Meter 1, January 2026",
			          "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService",
			          "compressionTypeKey": "x",
			          "serviceProperties": {
			            "includeHeader": true
			          }
			        },
			        "destinationConfiguration": {
			          "name": "Meter 1, January 2026",
			          "serviceIdentifier": "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService",
			          "serviceProperties": {
			            "path": "s3-us-west-2.amazonaws.com/my-bucket/data-exports",
			            "filenameTemplate": "data-export-{date}.{ext}",
			            "accessKey": "mRWO6qzn57AFfIq0Qo60zyD3",
			            "secretKey": "{SSHA-256}CXZ3Rz5botMSZi4AOyKgxoJr8OoCw=="
			          }
			        }
			      },
			      "tokenId": "5Bt7IkWw42jw_peVVrbR",
			      "task": {
			        "id": "0968234c-0c6e-4a14-8e7b-9148f7e41080",
			        "created": "2026-12-27 21:36:33.750221Z",
			        "modified": "2026-12-27 21:41:11.925843Z",
			        "userId": 42,
			        "tokenId": "5Bt7IkWw42jw_peVVrbR",
			        "exportDate": "2026-12-27 21:36:33.750221Z",
			        "statusKey": "c",
			        "success": true,
			        "completionDate": "2026-12-27 21:41:11.923118Z",
			        "config": {
			          "name": "Meter 1, January 2026",
			          "schedule": "Adhoc",
			          "dataConfiguration": {
			            "name": "Meter 1, January 2026",
			            "datumFilter": {
			              "nodeIds": [123],
			              "sourceIds": ["/meter/1"],
			              "aggregation": "None",
			              "aggregationKey": "0",
			              "startDate": "2026-01-01 00:00:00Z",
			              "endDate": "2026-02-01 00:00:00Z"
			            }
			          },
			          "outputConfiguration": {
			            "name": "Meter 1, January 2026",
			            "serviceIdentifier": "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService",
			            "compressionTypeKey": "x",
			            "serviceProperties": {
			              "includeHeader": true
			            }
			          },
			          "destinationConfiguration": {
			            "name": "Meter 1, January 2026",
			            "serviceIdentifier": "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService",
			            "serviceProperties": {
			              "path": "s3-us-west-2.amazonaws.com/my-bucket/data-exports",
			              "filenameTemplate": "data-export-{date}.{ext}",
			              "accessKey": "mRWO6qzn57AFfIq0Qo60zyD3",
			              "secretKey": "{SSHA-256}CXZ3Rz5botMSZi4AOyKgxoJr8OoCw=="
			            }
			          }
			        }
			      }
			    }
			  ]
			}""";

}
