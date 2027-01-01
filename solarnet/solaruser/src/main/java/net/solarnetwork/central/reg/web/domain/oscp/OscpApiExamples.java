/* ==================================================================
 * OscpApiExamples.java - 1/01/2027 11:30:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.oscp;

/**
 * OSCP API documentation examples.
 *
 * @author matt
 * @version 1.0
 */
public final class OscpApiExamples {

	private OscpApiExamples() {
		// not available
	}

	/** An example of a capacity provider to save. */
	public static final String PROVIDER_INPUT = """
			{
			  "name": "Lines Co.",
			  "baseUrl": "https://oscp.example.com/oscp/cp/2.0",
			  "oscpVersion": "2.0",
			  "enabled": true,
			  "serviceProps": {
			    "oauth-token-url": "https://auth.example.com/oauth2/token",
			    "oauth-client-id": "client-123",
			    "oauth-client-secret": "Secret.123"
			  }
			}""";

	/** An example of a new capacity provider. */
	public static final String PROVIDER_CREATED = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "modified": "2026-12-31 02:30:00.123456Z",
			    "enabled": true,
			    "name": "Lines Co.",
			    "token": "EL+47CQHeIXjoNiGmUOnDa1gpEf9+WD50R9ax4hOkBbc2S2rmPNyYoSvcwWM1oAO",
			    "baseUrl": "https://oscp.example.com/oscp/cp/2.0",
			    "oscpVersion": "2.0",
			    "flexibilityProviderId": 1,
			    "registrationStatus": "Pending",
			    "settings": {},
			    "serviceProps": {
			      "oauth-client-id": "client-123",
			      "oauth-token-url": "https://auth.example.com/oauth2/token"
			    }
			  }
			}""";

	/** An example of a capacity provider. */
	public static final String PROVIDER = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "modified": "2026-12-31 02:30:00.123456Z",
			    "enabled": true,
			    "name": "Lines Co.",
			    "baseUrl": "https://oscp.example.com/oscp/cp/2.0",
			    "oscpVersion": "2.0",
			    "flexibilityProviderId": 1,
			    "registrationStatus": "Registered",
			    "settings": {
			      "heartbeatSeconds": 60,
			      "measurementStyles": ["Continuous"]
			    },
			    "serviceProps": {
			      "oauth-client-id": "client-123",
			      "oauth-token-url": "https://auth.example.com/oauth2/token"
			    }
			  }
			}""";

	/** An example of a list of capacity providers. */
	public static final String PROVIDER_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 123,
			      "configId": 1,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "modified": "2026-12-31 02:30:00.123456Z",
			      "enabled": true,
			      "name": "Lines Co.",
			      "baseUrl": "https://oscp.example.com/oscp/cp/2.0",
			      "oscpVersion": "2.0",
			      "flexibilityProviderId": 1,
			      "registrationStatus": "Registered",
			      "settings": {
			        "heartbeatSeconds": 60,
			        "measurementStyles": ["Continuous"]
			      },
			      "serviceProps": {
			        "oauth-client-id": "client-123",
			        "oauth-token-url": "https://auth.example.com/oauth2/token"
			      }
			    }
			  ]
			}""";

	/** An example of a capacity optimizer to save. */
	public static final String OPTIMIZER_INPUT = """
			{
			  "name": "Optimizer Co.",
			  "baseUrl": "https://oscp.example.com/oscp/co/2.0",
			  "oscpVersion": "2.0",
			  "enabled": true,
			  "serviceProps": {
			    "oauth-token-url": "https://auth.example.com/oauth2/token",
			    "oauth-client-id": "client-123",
			    "oauth-client-secret": "Secret.123"
			  }
			}""";

	/** An example of a new capacity optimizer. */
	public static final String OPTIMIZER_CREATED = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 2,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "modified": "2026-12-31 02:30:00.123456Z",
			    "enabled": true,
			    "name": "Optimizer Co.",
			    "token": "EL+47CQHeIXjoNiGmUOnDa1gpEf9+WD50R9ax4hOkBbc2S2rmPNyYoSvcwWM1oAO",
			    "baseUrl": "https://oscp.example.com/oscp/co/2.0",
			    "oscpVersion": "2.0",
			    "flexibilityProviderId": 2,
			    "registrationStatus": "Pending",
			    "settings": {},
			    "serviceProps": {
			      "oauth-client-id": "client-123",
			      "oauth-token-url": "https://auth.example.com/oauth2/token"
			    }
			  }
			}""";

	/** An example of a capacity optimizer. */
	public static final String OPTIMIZER = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 2,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "modified": "2026-12-31 02:30:00.123456Z",
			    "enabled": true,
			    "name": "Optimizer Co.",
			    "baseUrl": "https://oscp.example.com/oscp/co/2.0",
			    "oscpVersion": "2.0",
			    "flexibilityProviderId": 2,
			    "registrationStatus": "Registered",
			    "settings": {
			      "heartbeatSeconds": 60,
			      "measurementStyles": ["Continuous"]
			    },
			    "serviceProps": {
			      "oauth-client-id": "client-123",
			      "oauth-token-url": "https://auth.example.com/oauth2/token"
			    }
			  }
			}""";

	/** An example of a list of capacity optimizers. */
	public static final String OPTIMIZER_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 123,
			      "configId": 2,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "modified": "2026-12-31 02:30:00.123456Z",
			      "enabled": true,
			      "name": "Optimizer Co.",
			      "baseUrl": "https://oscp.example.com/oscp/co/2.0",
			      "oscpVersion": "2.0",
			      "flexibilityProviderId": 2,
			      "registrationStatus": "Registered",
			      "settings": {
			        "heartbeatSeconds": 60,
			        "measurementStyles": ["Continuous"]
			      },
			      "serviceProps": {
			        "oauth-client-id": "client-123",
			        "oauth-token-url": "https://auth.example.com/oauth2/token"
			      }
			    }
			  ]
			}""";

	/** An example of a capacity group to save. */
	public static final String GROUP_INPUT = """
			{
			  "name": "My Group",
			  "identifier": "my-group",
			  "capacityProviderId": 1,
			  "capacityProviderMeasurementPeriod": "FifteenMinute",
			  "capacityOptimizerId": 2,
			  "capacityOptimizerMeasurementPeriod": "FiveMinute",
			  "enabled": true
			}""";

	/** An example of a capacity group. */
	public static final String GROUP = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "modified": "2026-12-31 02:30:00.123456Z",
			    "name": "My Group",
			    "enabled": true,
			    "capacityOptimizerId": 2,
			    "capacityOptimizerMeasurementPeriod": "FiveMinute",
			    "capacityProviderId": 1,
			    "capacityProviderMeasurementPeriod": "FifteenMinute",
			    "identifier": "my-group"
			  }
			}""";

	/** An example of a list of capacity groups. */
	public static final String GROUP_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 123,
			      "configId": 1,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "modified": "2026-12-31 02:30:00.123456Z",
			      "name": "My Group",
			      "enabled": true,
			      "capacityOptimizerId": 2,
			      "capacityOptimizerMeasurementPeriod": "FiveMinute",
			      "capacityProviderId": 1,
			      "capacityProviderMeasurementPeriod": "FifteenMinute",
			      "identifier": "my-group"
			    }
			  ]
			}""";

	/** An example of settings to save, of the account or a capacity group. */
	public static final String SETTINGS_INPUT = """
			{
			  "nodeId": 101,
			  "publishToSolarIn": true,
			  "publishToSolarFlux": true,
			  "sourceIdTemplate": "/oscp/{role}/{action}/{cp}/{co}/{cgIdentifier}"
			}""";

	/** An example of the settings of the account. */
	public static final String SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "publishToSolarIn": true,
			    "publishToSolarFlux": true,
			    "nodeId": 101,
			    "sourceIdTemplate": "/oscp/{role}/{action}/{cp}/{co}/{cgIdentifier}",
			    "modified": "2026-12-31 02:30:00.123456Z"
			  }
			}""";

	/** An example of the settings of a capacity group. */
	public static final String GROUP_SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "groupId": 1,
			    "userId": 123,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "publishToSolarIn": true,
			    "publishToSolarFlux": true,
			    "nodeId": 101,
			    "sourceIdTemplate": "/oscp/{role}/{action}/{cp}/{co}/{cgIdentifier}",
			    "modified": "2026-12-31 02:30:00.123456Z"
			  }
			}""";

	/** An example of a list of capacity group settings. */
	public static final String GROUP_SETTINGS_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "groupId": 1,
			      "userId": 123,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "publishToSolarIn": true,
			      "publishToSolarFlux": true,
			      "nodeId": 101,
			      "sourceIdTemplate": "/oscp/{role}/{action}/{cp}/{co}/{cgIdentifier}",
			      "modified": "2026-12-31 02:30:00.123456Z"
			    }
			  ]
			}""";

	/** An example of an asset to save. */
	public static final String ASSET_INPUT = """
			{
			  "name": "Charger 1",
			  "capacityGroupId": 1,
			  "identifier": "XYZ.ABC.123",
			  "audience": "CapacityProvider",
			  "enabled": true,
			  "nodeId": 101,
			  "sourceId": "charger/1",
			  "category": "Charging",
			  "phase": "All",
			  "instantaneous": {
			    "propertyNames": ["watts"],
			    "unit": "W",
			    "statisticType": "Maximum"
			  },
			  "energy": {
			    "propertyNames": ["wattHours"],
			    "unit": "Wh",
			    "statisticType": "Difference",
			    "type": "Total",
			    "direction": "Import"
			  }
			}""";

	/** An example of an asset. */
	public static final String ASSET = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "configId": 1,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "modified": "2026-12-31 02:30:00.123456Z",
			    "name": "Charger 1",
			    "enabled": true,
			    "audience": "CapacityProvider",
			    "capacityGroupId": 1,
			    "category": "Charging",
			    "energy": {
			      "propertyNames": ["wattHours"],
			      "unit": "Wh",
			      "statisticType": "Difference",
			      "type": "Total",
			      "direction": "Import"
			    },
			    "identifier": "XYZ.ABC.123",
			    "instantaneous": {
			      "propertyNames": ["watts"],
			      "unit": "W",
			      "statisticType": "Maximum"
			    },
			    "nodeId": 101,
			    "phase": "All",
			    "sourceId": "charger/1"
			  }
			}""";

	/** An example of a list of assets. */
	public static final String ASSET_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 123,
			      "configId": 1,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "modified": "2026-12-31 02:30:00.123456Z",
			      "name": "Charger 1",
			      "enabled": true,
			      "audience": "CapacityProvider",
			      "capacityGroupId": 1,
			      "category": "Charging",
			      "energy": {
			        "propertyNames": ["wattHours"],
			        "unit": "Wh",
			        "statisticType": "Difference",
			        "type": "Total",
			        "direction": "Import"
			      },
			      "identifier": "XYZ.ABC.123",
			      "instantaneous": {
			        "propertyNames": ["watts"],
			        "unit": "W",
			        "statisticType": "Maximum"
			      },
			      "nodeId": 101,
			      "phase": "All",
			      "sourceId": "charger/1"
			    }
			  ]
			}""";

}
