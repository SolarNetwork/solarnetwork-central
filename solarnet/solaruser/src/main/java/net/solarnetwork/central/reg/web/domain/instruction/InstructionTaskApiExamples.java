/* ==================================================================
 * InstructionTaskApiExamples.java - 25/12/2026 11:43:08 am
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

package net.solarnetwork.central.reg.web.domain.instruction;

/**
 * Instruction task API documentation examples.
 *
 * <p>
 * The examples are based on real responses from a development server, with
 * their user and node IDs changed.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class InstructionTaskApiExamples {

	private InstructionTaskApiExamples() {
		// not available
	}

	/** An instruction task to save. */
	public static final String INPUT = """
			{
			  "name": "Morning lights",
			  "enabled": true,
			  "nodeId": 123,
			  "topic": "SetControlParameter",
			  "schedule": "0 0 8 * * *",
			  "state": "Queued",
			  "executeAt": "2026-12-26 08:00:00Z",
			  "serviceProperties": {
			    "instruction": {
			      "params": {
			        "/switch/1": "1"
			      }
			    },
			    "expressions": [
			      {
			        "key": "/dimmer/1",
			        "value": "nodeMetadata('/pm/lights/level') ?: 50"
			      },
			      {
			        "key": "expirationDate",
			        "value": "nowTz().plusHours(1)"
			      }
			    ]
			  }
			}""";

	/** An instruction task to save, unless the task is being executed. */
	public static final String REQUIRED_STATES_INPUT = """
			{
			  "name": "Morning lights",
			  "enabled": true,
			  "nodeId": 123,
			  "topic": "SetControlParameter",
			  "schedule": "0 30 7 * * *",
			  "state": "Queued",
			  "executeAt": "2026-12-26 07:30:00Z",
			  "serviceProperties": {
			    "instruction": {
			      "params": {
			        "/switch/1": "1"
			      }
			    }
			  },
			  "requiredStates": [
			    "Queued",
			    "Completed"
			  ]
			}""";

	/** An instruction task state to save. */
	public static final String STATE_INPUT = """
			{
			  "state": "Completed"
			}""";

	/** An instruction task state to save, if the task is stopped. */
	public static final String RETRY_INPUT = """
			{
			  "state": "Queued",
			  "requiredStates": [
			    "Completed"
			  ]
			}""";

	/** An instruction task. */
	public static final String TASK = """
			{
			  "success": true,
			  "data": {
			    "userId": 42,
			    "configId": 15,
			    "enabled": true,
			    "name": "Morning lights",
			    "nodeId": 123,
			    "topic": "SetControlParameter",
			    "schedule": "0 0 8 * * *",
			    "state": "q",
			    "executeAt": "2026-12-26 08:00:00Z",
			    "serviceProperties": {
			      "instruction": {
			        "params": {
			          "/switch/1": "1"
			        }
			      },
			      "expressions": [
			        {
			          "key": "/dimmer/1",
			          "value": "nodeMetadata('/pm/lights/level') ?: 50"
			        },
			        {
			          "key": "expirationDate",
			          "value": "nowTz().plusHours(1)"
			        }
			      ]
			    }
			  }
			}""";

	/** A stopped instruction task. */
	public static final String STOPPED_TASK = """
			{
			  "success": true,
			  "data": {
			    "userId": 42,
			    "configId": 15,
			    "enabled": true,
			    "name": "Morning lights",
			    "nodeId": 123,
			    "topic": "SetControlParameter",
			    "schedule": "0 0 8 * * *",
			    "state": "c",
			    "executeAt": "2026-12-26 08:00:00Z",
			    "serviceProperties": {
			      "instruction": {
			        "params": {
			          "/switch/1": "1"
			        }
			      },
			      "expressions": [
			        {
			          "key": "/dimmer/1",
			          "value": "nodeMetadata('/pm/lights/level') ?: 50"
			        },
			        {
			          "key": "expirationDate",
			          "value": "nowTz().plusHours(1)"
			        }
			      ]
			    },
			    "lastExecuteAt": "2026-12-25 08:00:01.570582Z"
			  }
			}""";

	/** An instruction task that failed. */
	public static final String FAILED_TASK = """
			{
			  "success": true,
			  "data": {
			    "userId": 42,
			    "configId": 15,
			    "enabled": true,
			    "name": "Morning lights",
			    "nodeId": 123,
			    "topic": "SetControlParameter",
			    "schedule": "0 0 8 * * *",
			    "state": "c",
			    "executeAt": "2026-12-26 08:00:00Z",
			    "serviceProperties": {
			      "instruction": {
			        "params": {
			          "/switch/1": "1"
			        }
			      },
			      "expressions": [
			        {
			          "key": "/dimmer/1",
			          "value": "nodeMetadata('/pm/lights/level') ?: 50"
			        },
			        {
			          "key": "expirationDate",
			          "value": "nowTz().plusHour(1)"
			        }
			      ]
			    },
			    "lastExecuteAt": "2026-12-25 08:00:01.570582Z",
			    "message": "Error executing task.",
			    "resultProperties": {
			      "message": "EL1004E: Method call: Method plusHour(java.lang.Integer) cannot be found on type java.time.ZonedDateTime",
			      "source": "nowTz().plusHour(1)"
			    }
			  }
			}""";

	/** A page of instruction tasks. */
	public static final String TASK_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 42,
			        "configId": 15,
			        "enabled": true,
			        "name": "Morning lights",
			        "nodeId": 123,
			        "topic": "SetControlParameter",
			        "schedule": "0 0 8 * * *",
			        "state": "q",
			        "executeAt": "2026-12-26 08:00:00Z",
			        "serviceProperties": {
			          "instruction": {
			            "params": {
			              "/switch/1": "1"
			            }
			          },
			          "expressions": [
			            {
			              "key": "/dimmer/1",
			              "value": "nodeMetadata('/pm/lights/level') ?: 50"
			            },
			            {
			              "key": "expirationDate",
			              "value": "nowTz().plusHours(1)"
			            }
			          ]
			        }
			      }
			    ]
			  }
			}""";

	/** The results of an instruction task simulation. */
	public static final String SIMULATION = """
			{
			  "success": true,
			  "data": {
			    "task": {
			      "userId": 42,
			      "configId": -9223372036854775808,
			      "enabled": true,
			      "name": "Morning lights",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "schedule": "0 0 8 * * *",
			      "state": "q",
			      "executeAt": "2026-12-25 08:00:00Z",
			      "serviceProperties": {
			        "instruction": {
			          "params": {
			            "/switch/1": "1"
			          }
			        },
			        "expressions": [
			          {
			            "key": "/dimmer/1",
			            "value": "nodeMetadata('/pm/lights/level') ?: 50"
			          },
			          {
			            "key": "expirationDate",
			            "value": "nowTz().plusHours(1)"
			          }
			        ]
			      },
			      "lastExecuteAt": "2026-12-24 21:33:39.570582143Z"
			    },
			    "instruction": {
			      "expirationDate": "2026-12-24 22:33:39.571854601Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        },
			        {
			          "name": "/dimmer/1",
			          "value": "50"
			        }
			      ],
			      "state": "Queued",
			      "topic": "SetControlParameter"
			    },
			    "events": [
			      {
			        "userId": 42,
			        "created": "2026-12-24 21:33:39.572096Z",
			        "eventId": "01a2a9f9-5574-7181-b758-2b76f571047c",
			        "tags": [
			          "node",
			          "instr"
			        ],
			        "message": "Reset task state",
			        "data": {
			          "instruction": {
			            "nodeId": 123,
			            "topic": "SetControlParameter",
			            "state": "Queued",
			            "expirationDate": "2026-12-24 22:33:39.571854601Z",
			            "parameters": [
			              {
			                "name": "/switch/1",
			                "value": "1"
			              },
			              {
			                "name": "/dimmer/1",
			                "value": "50"
			              }
			            ]
			          },
			          "nodeId": 123,
			          "executeAt": "2026-12-25 08:00:00Z"
			        }
			      }
			    ],
			    "expressionResults": [
			      {
			        "expression": "nodeMetadata('/pm/lights/level') ?: 50",
			        "parameters": {
			          "/switch/1": "1",
			          "/dimmer/1": 50
			        },
			        "instruction": {
			          "parameters": [
			            {
			              "name": "/switch/1",
			              "value": "1"
			            }
			          ],
			          "state": "Unknown",
			          "topic": "SetControlParameter"
			        }
			      },
			      {
			        "expression": "nowTz().plusHours(1)",
			        "parameters": {
			          "/switch/1": "1",
			          "/dimmer/1": 50
			        },
			        "instruction": {
			          "expirationDate": "2026-12-24 22:33:39.571854601Z",
			          "parameters": [
			            {
			              "name": "/switch/1",
			              "value": "1"
			            }
			          ],
			          "state": "Unknown",
			          "topic": "SetControlParameter"
			        }
			      }
			    ]
			  }
			}""";

	/** The results of a simulation of an instruction task that failed. */
	public static final String FAILED_SIMULATION = """
			{
			  "success": true,
			  "data": {
			    "task": {
			      "userId": 42,
			      "configId": -9223372036854775808,
			      "enabled": true,
			      "name": "Morning lights",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "schedule": "0 0 8 * * *",
			      "state": "c",
			      "executeAt": "2026-12-24 21:33:39.570573125Z",
			      "serviceProperties": {
			        "instruction": {
			          "params": {
			            "/switch/1": "1"
			          }
			        },
			        "expressions": [
			          {
			            "key": "/dimmer/1",
			            "value": "nodeMetadata('/pm/lights/level') ?: 50"
			          },
			          {
			            "key": "expirationDate",
			            "value": "nowTz().plusHour(1)"
			          }
			        ]
			      },
			      "lastExecuteAt": "2026-12-24 21:33:39.570582143Z",
			      "message": "Error executing task.",
			      "resultProperties": {
			        "message": "EL1004E: Method call: Method plusHour(java.lang.Integer) cannot be found on type java.time.ZonedDateTime",
			        "source": "nowTz().plusHour(1)"
			      }
			    },
			    "events": [
			      {
			        "userId": 42,
			        "created": "2026-12-24 21:33:39.572096Z",
			        "eventId": "01a2a9f9-5574-7181-b758-2b76f571047c",
			        "tags": [
			          "error",
			          "node",
			          "instr"
			        ],
			        "message": "Error executing task.",
			        "data": {
			          "message": "EL1004E: Method call: Method plusHour(java.lang.Integer) cannot be found on type java.time.ZonedDateTime",
			          "source": "nowTz().plusHour(1)",
			          "nodeId": 123
			        }
			      }
			    ],
			    "expressionResults": [
			      {
			        "expression": "nodeMetadata('/pm/lights/level') ?: 50",
			        "parameters": {
			          "/switch/1": "1",
			          "/dimmer/1": 50
			        },
			        "instruction": {
			          "parameters": [
			            {
			              "name": "/switch/1",
			              "value": "1"
			            }
			          ],
			          "state": "Unknown",
			          "topic": "SetControlParameter"
			        }
			      }
			    ],
			    "message": "EL1004E: Method call: Method plusHour(java.lang.Integer) cannot be found on type java.time.ZonedDateTime"
			  }
			}""";

}
