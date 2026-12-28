/* ==================================================================
 * ImportApiExamples.java - 29/12/2026 7:30:00 am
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

package net.solarnetwork.central.reg.web.domain.imp;

/**
 * Datum import API documentation examples.
 *
 * @author matt
 * @version 1.0
 */
public final class ImportApiExamples {

	private ImportApiExamples() {
		// not available
	}

	/**
	 * An example of input format services, with only one of them, and some of
	 * its settings.
	 */
	public static final String INPUT_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			      "locale": "en-US",
			      "localizedDescription": "Import data in a basic CSV format, with JSON encoded columns for instantaneous, accumulating, status, and tag sample data.",
			      "localizedInfoMessages": {
			        "headerRowCount.key": "Skip Rows",
			        "headerRowCount.desc": "The number of rows to skip. Can be used to skip header rows, or to skip previously loaded rows from  a partially completed import job.",
			        "nodeIdColumn.key": "Node Column",
			        "nodeIdColumn.desc": "The node ID column number or name (starting from 1 or A)."
			      },
			      "localizedName": "CSV - Basic",
			      "settingSpecifiers": [
			        {
			          "defaultValue": "1",
			          "key": "headerRowCount",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        },
			        {
			          "defaultValue": "1",
			          "key": "nodeIdColumn",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        }
			      ]
			    }
			  ]
			}""";

	/** An example of a job configuration. */
	public static final String CONFIGURATION_INPUT = """
			{
			  "name": "Meter history",
			  "stage": true,
			  "batchSize": 1000,
			  "inputConfiguration": {
			    "name": "Meter CSV",
			    "timeZoneId": "America/New_York",
			    "serviceIdentifier": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			    "serviceProperties": {
			      "headerRowCount": "1",
			      "dateFormat": "yyyy-MM-dd HH:mm:ss"
			    }
			  }
			}""";

	/** An example of the parts of a request that submits a job. */
	public static final String SUBMIT_INPUT = """
			{
			  "config": {
			    "name": "Meter history",
			    "stage": true,
			    "batchSize": 1000,
			    "inputConfiguration": {
			      "name": "Meter CSV",
			      "timeZoneId": "America/New_York",
			      "serviceIdentifier": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			      "serviceProperties": {
			        "headerRowCount": "1",
			        "dateFormat": "yyyy-MM-dd HH:mm:ss"
			      }
			    }
			  },
			  "data": "@meter.csv"
			}""";

	/**
	 * An example of the parts of a request that submits a job without a file.
	 */
	public static final String CLOUD_SUBMIT_INPUT = """
			{
			  "config": {
			    "name": "Inverter backfill",
			    "stage": true,
			    "batchSize": 1,
			    "inputConfiguration": {
			      "name": "Cloud datum stream",
			      "serviceIdentifier": "s10k.c2c.ds-import",
			      "serviceProperties": {
			        "datumStreamId": "321",
			        "startDate": "2026-01-01T00:00:00Z",
			        "endDate": "2026-02-01T00:00:00Z"
			      }
			    }
			  },
			  "data": "@empty.csv"
			}""";

	/** An example of a submitted job. */
	public static final String RECEIPT = """
			{
			  "success": true,
			  "data": {
			    "groupKey": "4dff899d-0fee-47e1-8f74-a0e74941ac1f",
			    "jobId": "7e426ffb-5928-420d-90c6-c7c0404c6da1",
			    "jobState": "Staged"
			  }
			}""";

	/** An example of a completed job. */
	public static final String JOB = """
			{
			  "success": true,
			  "data": {
			    "cancelled": false,
			    "completionDate": 1798479603126,
			    "configuration": {
			      "name": "Meter history",
			      "stage": true,
			      "batchSize": 1000,
			      "inputConfiguration": {
			        "name": "Meter CSV",
			        "serviceIdentifier": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			        "timeZoneId": "America/New_York",
			        "serviceProperties": {
			          "headerRowCount": "1",
			          "dateFormat": "yyyy-MM-dd HH:mm:ss"
			        }
			      }
			    },
			    "done": false,
			    "groupKey": "4dff899d-0fee-47e1-8f74-a0e74941ac1f",
			    "importDate": 1798479583456,
			    "jobId": "7e426ffb-5928-420d-90c6-c7c0404c6da1",
			    "jobState": "Completed",
			    "loadedCount": 5,
			    "message": "Loaded 5 datum.",
			    "percentComplete": 1.0,
			    "startedDate": 1798479603037,
			    "submitDate": 1798479583457,
			    "success": true,
			    "userId": 42
			  }
			}""";

	/** An example of a list of jobs. */
	public static final String JOBS = """
			{
			  "success": true,
			  "data": [
			    {
			      "cancelled": false,
			      "completionDate": 0,
			      "configuration": {
			        "name": "Meter history",
			        "stage": true,
			        "batchSize": 1000,
			        "inputConfiguration": {
			          "name": "Meter CSV",
			          "serviceIdentifier": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			          "timeZoneId": "America/New_York",
			          "serviceProperties": {
			            "headerRowCount": "1",
			            "dateFormat": "yyyy-MM-dd HH:mm:ss"
			          }
			        }
			      },
			      "done": false,
			      "groupKey": "meter-1",
			      "importDate": 1798479583456,
			      "jobId": "2bb84d1e-6ab0-4d36-a1a5-c9f3d5a1c0aa",
			      "jobState": "Staged",
			      "loadedCount": 0,
			      "percentComplete": 0.0,
			      "startedDate": 0,
			      "submitDate": 1798479583457,
			      "success": false,
			      "userId": 42
			    },
			    {
			      "cancelled": false,
			      "completionDate": 1798479603126,
			      "configuration": {
			        "name": "Meter history",
			        "stage": true,
			        "batchSize": 1000,
			        "inputConfiguration": {
			          "name": "Meter CSV",
			          "serviceIdentifier": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			          "timeZoneId": "America/New_York",
			          "serviceProperties": {
			            "headerRowCount": "1",
			            "dateFormat": "yyyy-MM-dd HH:mm:ss"
			          }
			        }
			      },
			      "done": false,
			      "groupKey": "66b8fb0b-5d0c-4c96-8c3d-2f0f4b3c2f6f",
			      "importDate": 1798479583456,
			      "jobId": "0a7c4cc9-d27a-4bd0-9b19-0a1ecb0a6f04",
			      "jobState": "Completed",
			      "loadedCount": 0,
			      "message": "Error parsing date from column 3. Text 'notadate' could not be parsed at index 0; line 7; <span class=\\"input-line\\">123,/meter/1,notadate,{\\"watts\\":1500},</span>",
			      "percentComplete": 1.0,
			      "startedDate": 1798479603037,
			      "submitDate": 1798479583457,
			      "success": false,
			      "userId": 42
			    }
			  ]
			}""";

	/** An example of a staged job. */
	public static final String STAGED_JOB = """
			{
			  "success": true,
			  "data": {
			    "cancelled": false,
			    "completionDate": 0,
			    "configuration": {
			      "name": "Meter history",
			      "stage": true,
			      "batchSize": 1000,
			      "inputConfiguration": {
			        "name": "Meter CSV",
			        "serviceIdentifier": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			        "timeZoneId": "America/New_York",
			        "serviceProperties": {
			          "headerRowCount": "1",
			          "dateFormat": "yyyy-MM-dd HH:mm:ss"
			        }
			      }
			    },
			    "done": false,
			    "groupKey": "4dff899d-0fee-47e1-8f74-a0e74941ac1f",
			    "importDate": 1798479583456,
			    "jobId": "7e426ffb-5928-420d-90c6-c7c0404c6da1",
			    "jobState": "Staged",
			    "loadedCount": 0,
			    "percentComplete": 0.0,
			    "startedDate": 0,
			    "submitDate": 1798479583457,
			    "success": false,
			    "userId": 42
			  }
			}""";

	/** An example of a job that was confirmed. */
	public static final String CONFIRMED_JOB = """
			{
			  "success": true,
			  "data": {
			    "cancelled": false,
			    "completionDate": 0,
			    "configuration": {
			      "name": "Meter history",
			      "stage": true,
			      "batchSize": 1000,
			      "inputConfiguration": {
			        "name": "Meter CSV",
			        "serviceIdentifier": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			        "timeZoneId": "America/New_York",
			        "serviceProperties": {
			          "headerRowCount": "1",
			          "dateFormat": "yyyy-MM-dd HH:mm:ss"
			        }
			      }
			    },
			    "done": false,
			    "groupKey": "4dff899d-0fee-47e1-8f74-a0e74941ac1f",
			    "importDate": 1798479583456,
			    "jobId": "7e426ffb-5928-420d-90c6-c7c0404c6da1",
			    "jobState": "Queued",
			    "loadedCount": 0,
			    "percentComplete": 0.0,
			    "startedDate": 0,
			    "submitDate": 1798479583457,
			    "success": false,
			    "userId": 42
			  }
			}""";

	/** An example of a job that was deleted. */
	public static final String DELETED_JOB = """
			{
			  "success": true,
			  "data": {
			    "cancelled": true,
			    "completionDate": 0,
			    "configuration": {
			      "name": "Meter history",
			      "stage": true,
			      "batchSize": 1000,
			      "inputConfiguration": {
			        "name": "Meter CSV",
			        "serviceIdentifier": "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService",
			        "timeZoneId": "America/New_York",
			        "serviceProperties": {
			          "headerRowCount": "1",
			          "dateFormat": "yyyy-MM-dd HH:mm:ss"
			        }
			      }
			    },
			    "done": true,
			    "groupKey": "4dff899d-0fee-47e1-8f74-a0e74941ac1f",
			    "importDate": 1798479583456,
			    "jobId": "7e426ffb-5928-420d-90c6-c7c0404c6da1",
			    "jobState": "Retracted",
			    "loadedCount": 0,
			    "percentComplete": 0.0,
			    "startedDate": 0,
			    "submitDate": 1798479583457,
			    "success": false,
			    "userId": 42
			  }
			}""";

	/** An example of a preview. */
	public static final String PREVIEW = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "created": "2026-01-01 05:00:00Z",
			        "localDate": "2026-01-01",
			        "localTime": "00:00",
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "i": {
			          "watts": 1500
			        },
			        "a": {
			          "wattHours": 10200
			        }
			      },
			      {
			        "created": "2026-01-01 06:00:00Z",
			        "localDate": "2026-01-01",
			        "localTime": "01:00",
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "i": {
			          "watts": 1480
			        },
			        "a": {
			          "wattHours": 11690
			        }
			      }
			    ]
			  }
			}""";

}
