/* ==================================================================
 * CloudIntegrationApiExamples.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

/**
 * Cloud integration API examples, for use in annotations.
 *
 * @author matt
 * @version 1.0
 */
public final class CloudIntegrationApiExamples {

	private CloudIntegrationApiExamples() {
		// not available
	}

	/** An example of the cloud integration services. */
	public static final String INTEGRATION_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "wellKnownUrls": {
			        "baseUrl": "https://api.locusenergy.com",
			        "tokenUrl": "https://api.locusenergy.com/oauth/token"
			      },
			      "id": "s10k.c2c.i9n.locus",
			      "locale": "en-US",
			      "localizedInfoMessages": {
			        "title": "Locus Energy",
			        "username.key": "Username",
			        "username.desc": "The user login name.",
			        "password.key": "Password",
			        "password.desc": "The user login password."
			      },
			      "localizedName": "Locus Energy",
			      "settingSpecifiers": [
			        {
			          "key": "username",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        },
			        {
			          "key": "password",
			          "markup": false,
			          "secureTextEntry": true,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        }
			      ]
			    }
			  ]
			}""";

	/** An example of the datum stream services. */
	public static final String DATUM_STREAM_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "requiresPolling": true,
			      "dataValuesRequireDatumStream": false,
			      "arbitraryDateRangesSupported": true,
			      "supportedPlaceholders": ["siteId", "deviceType", "componentId"],
			      "supportedDataValueWildcardIdentifierLevels": [2],
			      "dataValueIdentifierLevelsSourceIdRange": {
			        "min": 0,
			        "max": 2,
			        "singleton": false
			      },
			      "id": "s10k.c2c.ds.solaredge.v1",
			      "locale": "en-US",
			      "localizedInfoMessages": {
			        "title": "SolarEdge Datum Stream",
			        "sourceIdMap.key": "Source ID Mapping",
			        "sourceIdMap.desc": "A mapping of cloud device identifiers to SolarNetwork source IDs."
			      },
			      "localizedName": "SolarEdge Datum Stream",
			      "settingSpecifiers": [
			        {
			          "key": "sourceIdMap",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        }
			      ]
			    }
			  ]
			}""";

	/** An example of the control services. */
	public static final String CONTROL_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "dataValuesRequireDatumStream": false,
			      "id": "s10k.c2c.ctrl.example",
			      "locale": "en-US",
			      "localizedInfoMessages": {
			        "title": "Example Controls"
			      },
			      "localizedName": "Example Controls",
			      "settingSpecifiers": []
			    }
			  ]
			}""";

	/** An example of the data value filters of a datum stream service. */
	public static final String DATUM_STREAM_FILTERS = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "siteId",
			      "locale": "en-US",
			      "localizedDescription": "The site identifier to restrict the results to.",
			      "localizedName": "Site ID"
			    },
			    {
			      "id": "componentId",
			      "locale": "en-US",
			      "localizedDescription": "The component identifier to restrict the results to.",
			      "localizedName": "Component ID"
			    }
			  ]
			}""";

	/** An example of the data value filters of a control service. */
	public static final String CONTROL_FILTERS = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "systemId",
			      "locale": "en-US",
			      "localizedDescription": "The system identifier to restrict the results to.",
			      "localizedName": "System ID"
			    },
			    {
			      "id": "deviceId",
			      "locale": "en-US",
			      "localizedDescription": "The device identifier to restrict the results to.",
			      "localizedName": "Device ID"
			    }
			  ]
			}""";

	/** An example of the validations of a datum stream service. */
	public static final String DATUM_STREAM_VALIDATIONS = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "energy-spike",
			      "locale": "en-US",
			      "localizedDescription": "Identify abnormally large energy readings based on device characteristics, and reduce the reported value appropriately.",
			      "localizedName": "Energy Spike"
			    }
			  ]
			}""";

	/** An example of settings to save. */
	public static final String SETTINGS_INPUT = """
			{
			  "publishToSolarIn": true,
			  "publishToSolarFlux": true
			}""";

	/** An example of the settings of an account. */
	public static final String SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "created": "2026-12-31 01:30:00.123456Z",
			    "modified": "2026-12-31 01:30:00.123456Z",
			    "publishToSolarIn": true,
			    "publishToSolarFlux": true
			  }
			}""";

	/** An example of an integration to save. */
	public static final String INTEGRATION_INPUT = """
			{
			  "name": "Site 1",
			  "enabled": true,
			  "serviceIdentifier": "s10k.c2c.i9n.locus",
			  "serviceProperties": {
			    "username": "user@example.com",
			    "password": "Secret.123",
			    "oauthClientId": "abc",
			    "oauthClientSecret": "Secret.456",
			    "partnerId": "12345"
			  }
			}""";

	/** An example of an integration. */
	public static final String INTEGRATION = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "created": "2026-12-31 01:30:00.123456Z",
			    "modified": "2026-12-31 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Site 1",
			    "serviceIdentifier": "s10k.c2c.i9n.locus",
			    "serviceProperties": {
			      "username": "user@example.com",
			      "password": "{SSHA-256}f8L3O2njHmnyLFIh3+q8cylTiGzmFsAmub//OA10QPX5nHx7QEj7kA==",
			      "oauthClientId": "abc",
			      "oauthClientSecret": "{SSHA-256}PoBQ2EBBy2s8GZYjzdAbjX1aQ6MP1m/Xt00hhCxfKAdouOpL3l2cOg==",
			      "partnerId": "12345"
			    }
			  }
			}""";

	/** An example of a list of integrations. */
	public static final String INTEGRATION_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "configId": 1,
			        "created": "2026-12-31 01:30:00.123456Z",
			        "modified": "2026-12-31 01:30:00.123456Z",
			        "enabled": true,
			        "name": "Site 1",
			        "serviceIdentifier": "s10k.c2c.i9n.locus",
			        "serviceProperties": {
			          "username": "user@example.com",
			          "password": "{SSHA-256}f8L3O2njHmnyLFIh3+q8cylTiGzmFsAmub//OA10QPX5nHx7QEj7kA==",
			          "oauthClientId": "abc",
			          "oauthClientSecret": "{SSHA-256}PoBQ2EBBy2s8GZYjzdAbjX1aQ6MP1m/Xt00hhCxfKAdouOpL3l2cOg==",
			          "partnerId": "12345"
			        }
			      }
			    ]
			  }
			}""";

	/** An example of integration settings to merge. */
	public static final String INTEGRATION_PROPERTIES_INPUT = """
			{
			  "password": "Secret.789"
			}""";

	/** An example of the settings of an integration. */
	public static final String INTEGRATION_PROPERTIES = """
			{
			  "success": true,
			  "data": {
			    "username": "user@example.com",
			    "password": "{SSHA-256}f8L3O2njHmnyLFIh3+q8cylTiGzmFsAmub//OA10QPX5nHx7QEj7kA==",
			    "oauthClientId": "abc",
			    "oauthClientSecret": "{SSHA-256}PoBQ2EBBy2s8GZYjzdAbjX1aQ6MP1m/Xt00hhCxfKAdouOpL3l2cOg==",
			    "partnerId": "12345"
			  }
			}""";

	/** An example of the result of a validation that failed. */
	public static final String INTEGRATION_INVALID = """
			{
			  "success": false,
			  "code": "LECI.0001",
			  "message": "One or more required settings are missing.",
			  "errors": [
			    {
			      "location": "partnerId",
			      "message": "Partner ID is required."
			    }
			  ]
			}""";

	/** An example of a list of data values that are sites. */
	public static final String DATA_VALUES_SITES = """
			{
			  "success": true,
			  "data": [
			    {
			      "name": "Example Solar Plant",
			      "identifiers": ["1122334"],
			      "metadata": {
			        "l": "Anytown",
			        "st": "California",
			        "c": "US",
			        "tz": "America/Los_Angeles"
			      }
			    }
			  ]
			}""";

	/** An example of a list of data values that are measurements. */
	public static final String DATA_VALUES_MEASUREMENTS = """
			{
			  "success": true,
			  "data": [
			    {
			      "name": "AC Power",
			      "reference": "/1122334/5555566/W",
			      "identifiers": ["1122334", "5555566", "W"],
			      "metadata": {
			        "unit": "W"
			      },
			      "children": [
			        {
			          "name": "AC Power avg",
			          "reference": "/1122334/5555566/W/W_avg",
			          "identifiers": ["1122334", "5555566", "W", "W_avg"],
			          "metadata": {
			            "aggregation": "avg"
			          }
			        }
			      ]
			    }
			  ]
			}""";

	/** An example of a mapping to save. */
	public static final String MAPPING_INPUT = """
			{
			  "name": "Site 1 meter",
			  "integrationId": 1
			}""";

	/** An example of a mapping. */
	public static final String MAPPING = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "created": "2026-12-31 01:30:00.123456Z",
			    "modified": "2026-12-31 01:30:00.123456Z",
			    "name": "Site 1 meter",
			    "integrationId": 1
			  }
			}""";

	/** An example of a list of mappings. */
	public static final String MAPPING_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "configId": 1,
			        "created": "2026-12-31 01:30:00.123456Z",
			        "modified": "2026-12-31 01:30:00.123456Z",
			        "name": "Site 1 meter",
			        "integrationId": 1
			      }
			    ]
			  }
			}""";

	/** An example of mapping details to merge. */
	public static final String MAPPING_PROPERTIES_INPUT = """
			{
			  "note": "For site 1"
			}""";

	/** An example of the details of a mapping. */
	public static final String MAPPING_PROPERTIES = """
			{
			  "success": true,
			  "data": {
			    "note": "For site 1"
			  }
			}""";

	/** An example of properties to save. */
	public static final String PROPERTIES_INPUT = """
			[
			  {
			    "enabled": true,
			    "propertyType": "i",
			    "propertyName": "watts",
			    "valueReference": "/{siteId}/{componentId}/W/W_avg"
			  },
			  {
			    "enabled": true,
			    "propertyType": "i",
			    "propertyName": "voltage",
			    "valueType": "s",
			    "valueReference": "round(rms({voltage_a, voltage_b, voltage_c}), 1)"
			  }
			]""";

	/** An example of a list of saved properties. */
	public static final String PROPERTIES = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 123,
			      "datumStreamMappingId": 1,
			      "index": 0,
			      "created": "2026-12-31 01:30:00.123456Z",
			      "modified": "2026-12-31 01:30:00.123456Z",
			      "enabled": true,
			      "propertyType": "i",
			      "propertyName": "watts",
			      "valueType": "r",
			      "valueReference": "/{siteId}/{componentId}/W/W_avg"
			    },
			    {
			      "userId": 123,
			      "datumStreamMappingId": 1,
			      "index": 1,
			      "created": "2026-12-31 01:30:00.123456Z",
			      "modified": "2026-12-31 01:30:00.123456Z",
			      "enabled": true,
			      "propertyType": "i",
			      "propertyName": "voltage",
			      "valueType": "s",
			      "valueReference": "round(rms({voltage_a, voltage_b, voltage_c}), 1)"
			    }
			  ]
			}""";

	/** An example of a list of properties. */
	public static final String PROPERTY_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "userId": 123,
			        "datumStreamMappingId": 1,
			        "index": 0,
			        "created": "2026-12-31 01:30:00.123456Z",
			        "modified": "2026-12-31 01:30:00.123456Z",
			        "enabled": true,
			        "propertyType": "i",
			        "propertyName": "watts",
			        "valueType": "r",
			        "valueReference": "/{siteId}/{componentId}/W/W_avg"
			      },
			      {
			        "userId": 123,
			        "datumStreamMappingId": 1,
			        "index": 1,
			        "created": "2026-12-31 01:30:00.123456Z",
			        "modified": "2026-12-31 01:30:00.123456Z",
			        "enabled": true,
			        "propertyType": "i",
			        "propertyName": "voltage",
			        "valueType": "s",
			        "valueReference": "round(rms({voltage_a, voltage_b, voltage_c}), 1)"
			      }
			    ]
			  }
			}""";

	/** An example of a property to save. */
	public static final String PROPERTY_INPUT = """
			{
			  "enabled": true,
			  "propertyType": "i",
			  "propertyName": "watts",
			  "valueReference": "/{siteId}/{componentId}/mW/mW_avg",
			  "multiplier": 0.001,
			  "scale": 3
			}""";

	/** An example of a property. */
	public static final String PROPERTY = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "datumStreamMappingId": 1,
			    "index": 0,
			    "created": "2026-12-31 01:30:00.123456Z",
			    "modified": "2026-12-31 01:30:00.123456Z",
			    "enabled": true,
			    "propertyType": "i",
			    "propertyName": "watts",
			    "valueType": "r",
			    "valueReference": "/{siteId}/{componentId}/mW/mW_avg",
			    "multiplier": 0.001,
			    "scale": 3
			  }
			}""";

	/** An example of a datum stream to save. */
	public static final String DATUM_STREAM_INPUT = """
			{
			  "name": "Site 1 meter",
			  "enabled": true,
			  "serviceIdentifier": "s10k.c2c.ds.locus",
			  "datumStreamMappingId": 1,
			  "schedule": "300",
			  "kind": "n",
			  "objectId": 123,
			  "sourceId": "/METER/1",
			  "serviceProperties": {
			    "granularity": "FiveMinute",
			    "placeholders": {
			      "siteId": "1122334",
			      "componentId": "5555566"
			    }
			  }
			}""";

	/** An example of a datum stream. */
	public static final String DATUM_STREAM = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "created": "2026-12-31 01:30:00.123456Z",
			    "modified": "2026-12-31 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Site 1 meter",
			    "datumStreamMappingId": 1,
			    "schedule": "300",
			    "kind": "n",
			    "objectId": 123,
			    "sourceId": "/METER/1",
			    "serviceIdentifier": "s10k.c2c.ds.locus",
			    "serviceProperties": {
			      "granularity": "FiveMinute",
			      "placeholders": {
			        "siteId": "1122334",
			        "componentId": "5555566"
			      }
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of a list of datum streams. */
	public static final String DATUM_STREAM_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "configId": 1,
			        "created": "2026-12-31 01:30:00.123456Z",
			        "modified": "2026-12-31 01:30:00.123456Z",
			        "enabled": true,
			        "name": "Site 1 meter",
			        "datumStreamMappingId": 1,
			        "schedule": "300",
			        "kind": "n",
			        "objectId": 123,
			        "sourceId": "/METER/1",
			        "serviceIdentifier": "s10k.c2c.ds.locus",
			        "serviceProperties": {
			          "granularity": "FiveMinute",
			          "placeholders": {
			            "siteId": "1122334",
			            "componentId": "5555566"
			          }
			        },
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An example of datum stream settings to merge. */
	public static final String DATUM_STREAM_PROPERTIES_INPUT = """
			{
			  "placeholders": {
			    "componentId": "7777788"
			  }
			}""";

	/** An example of the settings of a datum stream. */
	public static final String DATUM_STREAM_PROPERTIES = """
			{
			  "success": true,
			  "data": {
			    "granularity": "FiveMinute",
			    "placeholders": {
			      "siteId": "1122334",
			      "componentId": "7777788"
			    }
			  }
			}""";

	/** An example of the default settings of datum streams. */
	public static final String DATUM_STREAM_DEFAULT_SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "publishToSolarIn": true,
			    "publishToSolarFlux": false
			  }
			}""";

	/** An example of the settings of a datum stream. */
	public static final String DATUM_STREAM_SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "datumStreamId": 1,
			    "created": "2026-12-31 01:30:00.123456Z",
			    "modified": "2026-12-31 01:30:00.123456Z",
			    "publishToSolarIn": true,
			    "publishToSolarFlux": true
			  }
			}""";

	/** An example of a list of datum stream settings. */
	public static final String DATUM_STREAM_SETTINGS_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "datumStreamId": 1,
			        "created": "2026-12-31 01:30:00.123456Z",
			        "modified": "2026-12-31 01:30:00.123456Z",
			        "publishToSolarIn": true,
			        "publishToSolarFlux": true
			      }
			    ]
			  }
			}""";

	/** An example of the latest datum of a node. */
	public static final String LATEST_NODE_DATUM = """
			{
			  "success": true,
			  "data": [
			    {
			      "created": "2026-12-31 00:05:00Z",
			      "nodeId": 123,
			      "sourceId": "/METER/1",
			      "i": {
			        "watts": 1620
			      },
			      "a": {
			        "wattHours": 10330
			      }
			    }
			  ]
			}""";

	/** An example of the latest datum of a location. */
	public static final String LATEST_LOCATION_DATUM = """
			{
			  "success": true,
			  "data": [
			    {
			      "created": "2026-12-31 01:30:00Z",
			      "locationId": 11536945,
			      "sourceId": "OpenWeatherMap",
			      "i": {
			        "temp": 18.2,
			        "humidity": 72
			      },
			      "s": {
			        "sky": "Clouds"
			      }
			    }
			  ]
			}""";

	/** An example of the datum of a range of dates. */
	public static final String DATUM = """
			{
			  "success": true,
			  "data": {
			    "returnedResultCount": 2,
			    "usedQueryFilter": {
			      "startDate": "2026-12-31 00:00:00Z",
			      "endDate": "2026-12-31 12:00:00Z"
			    },
			    "nextQueryFilter": {
			      "startDate": "2026-12-31 12:00:00Z",
			      "endDate": "2027-01-01 00:00:00Z"
			    },
			    "results": [
			      {
			        "created": "2026-12-31 00:00:00Z",
			        "nodeId": 123,
			        "sourceId": "/METER/1",
			        "i": {
			          "watts": 1500
			        },
			        "a": {
			          "wattHours": 10200
			        }
			      },
			      {
			        "created": "2026-12-31 00:05:00Z",
			        "nodeId": 123,
			        "sourceId": "/METER/1",
			        "i": {
			          "watts": 1620
			        },
			        "a": {
			          "wattHours": 10330
			        }
			      }
			    ]
			  }
			}""";

	/** An example of a list of poll tasks. */
	public static final String POLL_TASK_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "userId": 123,
			        "datumStreamId": 1,
			        "state": "q",
			        "executeAt": "2026-12-31 05:00:00Z",
			        "startAt": "2026-12-31 04:50:00Z"
			      },
			      {
			        "userId": 123,
			        "datumStreamId": 2,
			        "state": "c",
			        "executeAt": "2026-12-31 05:00:00Z",
			        "startAt": "2026-12-31 04:45:00Z",
			        "message": "Authentication failed.",
			        "serviceProperties": {
			          "siteId": 1111
			        }
			      }
			    ]
			  }
			}""";

	/** An example of a poll task to save. */
	public static final String POLL_TASK_INPUT = """
			{
			  "state": "q",
			  "executeAt": "2026-12-31 05:00:00Z",
			  "startAt": "2026-12-31 04:50:00Z"
			}""";

	/** An example of a poll task to stop. */
	public static final String POLL_TASK_STOP_INPUT = """
			{
			  "state": "c",
			  "executeAt": "2026-12-31 05:00:00Z",
			  "startAt": "2026-12-31 04:50:00Z",
			  "message": "Stopped for maintenance.",
			  "serviceProperties": {
			    "because": "of maintenance"
			  },
			  "requiredStates": ["q"]
			}""";

	/** An example of a poll task. */
	public static final String POLL_TASK = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "datumStreamId": 1,
			    "state": "q",
			    "executeAt": "2026-12-31 05:00:00Z",
			    "startAt": "2026-12-31 04:50:00Z"
			  }
			}""";

	/** An example of a task state to set. */
	public static final String TASK_STATE_INPUT = """
			{
			  "state": "q"
			}""";

	/** An example of a task state to set, if the task is waiting. */
	public static final String TASK_STATE_STOP_INPUT = """
			{
			  "state": "c",
			  "requiredStates": ["q"]
			}""";

	/** An example of a list of rake tasks. */
	public static final String RAKE_TASK_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "configId": 1,
			        "datumStreamId": 1,
			        "state": "q",
			        "executeAt": "2026-12-31 05:00:00Z",
			        "offset": "P1D"
			      }
			    ]
			  }
			}""";

	/** An example of a rake task to save. */
	public static final String RAKE_TASK_INPUT = """
			{
			  "datumStreamId": 1,
			  "state": "q",
			  "executeAt": "2026-12-31 05:00:00Z",
			  "offset": "P1D"
			}""";

	/** An example of a rake task to stop. */
	public static final String RAKE_TASK_STOP_INPUT = """
			{
			  "datumStreamId": 1,
			  "state": "c",
			  "executeAt": "2026-12-31 05:00:00Z",
			  "offset": "P1D",
			  "message": "Stopped for maintenance.",
			  "requiredStates": ["q"]
			}""";

	/** An example of a rake task. */
	public static final String RAKE_TASK = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "datumStreamId": 1,
			    "state": "q",
			    "executeAt": "2026-12-31 05:00:00Z",
			    "offset": "P1D"
			  }
			}""";

	/** An example of rake tasks to save. */
	public static final String RAKE_TASKS_INPUT = """
			[
			  {
			    "state": "q",
			    "executeAt": "2026-12-31 05:00:00Z",
			    "offset": "P1D"
			  },
			  {
			    "state": "q",
			    "executeAt": "2026-12-31 05:00:00Z",
			    "offset": "P7D"
			  }
			]""";

	/** An example of a list of saved rake tasks. */
	public static final String RAKE_TASKS = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 123,
			      "configId": 1,
			      "datumStreamId": 1,
			      "state": "q",
			      "executeAt": "2026-12-31 05:00:00Z",
			      "offset": "P1D"
			    },
			    {
			      "userId": 123,
			      "configId": 2,
			      "datumStreamId": 1,
			      "state": "q",
			      "executeAt": "2026-12-31 05:00:00Z",
			      "offset": "P7D"
			    }
			  ]
			}""";

	/** An example of a list of control data values. */
	public static final String CONTROL_DATA_VALUES = """
			{
			  "success": true,
			  "data": [
			    {
			      "name": "Power limit",
			      "reference": "/S1/D1/SetControlParameter",
			      "identifiers": ["S1", "D1", "SetControlParameter"]
			    }
			  ]
			}""";

	/** An example of a control to save. */
	public static final String CONTROL_INPUT = """
			{
			  "name": "Power limit",
			  "enabled": true,
			  "serviceIdentifier": "s10k.c2c.ctrl.example",
			  "integrationId": 1,
			  "nodeId": 123,
			  "controlId": "/power/limit/1",
			  "controlReference": "/S1/D1/SetControlParameter"
			}""";

	/** An example of a control. */
	public static final String CONTROL = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "created": "2026-12-31 01:30:00.123456Z",
			    "modified": "2026-12-31 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Power limit",
			    "integrationId": 1,
			    "nodeId": 123,
			    "controlId": "/power/limit/1",
			    "controlReference": "/S1/D1/SetControlParameter",
			    "serviceIdentifier": "s10k.c2c.ctrl.example"
			  }
			}""";

	/** An example of a list of controls. */
	public static final String CONTROL_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "configId": 1,
			        "created": "2026-12-31 01:30:00.123456Z",
			        "modified": "2026-12-31 01:30:00.123456Z",
			        "enabled": true,
			        "name": "Power limit",
			        "integrationId": 1,
			        "nodeId": 123,
			        "controlId": "/power/limit/1",
			        "controlReference": "/S1/D1/SetControlParameter",
			        "serviceIdentifier": "s10k.c2c.ctrl.example"
			      }
			    ]
			  }
			}""";

	/** An example of an OAuth authorization request. */
	public static final String AUTHORIZATION_REQUEST = """
			{
			  "success": true,
			  "data": {
			    "method": "GET",
			    "uri": "https://api.example.com/oauth/authorize?response_type=code&client_id=abc&redirect_uri=https://example.com/callback&state=1,w74ATBWaLtbCKZW"
			  }
			}""";

	/** An example of the saved OAuth tokens of an integration. */
	public static final String AUTHORIZATION_TOKEN = """
			{
			  "success": true,
			  "data": {
			    "oauthAccessToken": "{SSHA-256}ImOjS/0E6bVQhuPzX3dFln3boHpKBauNccSqFCvXWMd3nRMuMCtFug==",
			    "oauthRefreshToken": "{SSHA-256}YhbHd2y6j8EBQkr2lHtb6zgYdDroTYc24j31nrmoBzMwOrbQde9ddA=="
			  }
			}""";

}
