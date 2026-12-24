/* ==================================================================
 * InstructionApiExamples.java - 25/12/2026 10:58:21 am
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
 * Node instruction API documentation examples.
 *
 * <p>
 * The examples are based on real responses from a development server, with
 * their node and instruction IDs changed.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class InstructionApiExamples {

	private InstructionApiExamples() {
		// not available
	}

	/** An instruction to queue. */
	public static final String INPUT = """
			{
			  "nodeId": 123,
			  "topic": "SetControlParameter",
			  "expirationDate": "2026-12-26 09:00:00Z",
			  "params": {
			    "/switch/1": "1"
			  }
			}""";

	/** An instruction to queue, without its topic. */
	public static final String TOPIC_INPUT = """
			{
			  "nodeId": 123,
			  "expirationDate": "2026-12-26 09:00:00Z",
			  "params": {
			    "/switch/1": "1"
			  }
			}""";

	/** The form fields of an instruction to queue. */
	public static final String FORM_INPUT = """
			{
			  "nodeId": 123,
			  "topic": "SetControlParameter",
			  "parameters[0].name": "/switch/1",
			  "parameters[0].value": "1"
			}""";

	/** The form fields of an instruction to queue, without its topic. */
	public static final String TOPIC_FORM_INPUT = """
			{
			  "nodeId": 123,
			  "parameters[0].name": "/switch/1",
			  "parameters[0].value": "1"
			}""";

	/** The form fields to cancel an instruction. */
	public static final String STATE_UPDATE_INPUT = """
			{
			  "state": "Declined",
			  "id": 4316548
			}""";

	/**
	 * The form fields to cancel all the instructions a node has not received.
	 */
	public static final String STATE_UPDATE_CRITERIA_INPUT = """
			{
			  "state": "Declined",
			  "nodeId": 123,
			  "states": "Queued"
			}""";

	/** An instruction to queue, with parameters that have the same name. */
	public static final String INPUT_PARAMETERS = """
			{
			  "nodeId": 123,
			  "topic": "UpdateSetting",
			  "parameters": [
			    {
			      "name": "key",
			      "value": "placeholder"
			    },
			    {
			      "name": "type",
			      "value": "me"
			    },
			    {
			      "name": "value",
			      "value": "RockinIt"
			    },
			    {
			      "name": "key",
			      "value": "placeholder"
			    },
			    {
			      "name": "type",
			      "value": "you"
			    },
			    {
			      "name": "value",
			      "value": "AwesomeSauce"
			    }
			  ]
			}""";

	/** A queued instruction. */
	public static final String QUEUED = """
			{
			  "success": true,
			  "data": {
			    "id": 4316548,
			    "created": "2026-12-24 21:25:34.679928Z",
			    "nodeId": 123,
			    "topic": "SetControlParameter",
			    "instructionDate": "2026-12-24 21:25:34.679908Z",
			    "state": "Queued",
			    "statusDate": "2026-12-24 21:25:34.679151Z",
			    "expirationDate": "2026-12-26 09:00:00Z",
			    "parameters": [
			      {
			        "name": "/switch/1",
			        "value": "1"
			      }
			    ]
			  }
			}""";

	/** An instruction queued for two nodes. */
	public static final String QUEUED_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": 4316548,
			      "created": "2026-12-24 21:25:34.679928Z",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "instructionDate": "2026-12-24 21:25:34.679908Z",
			      "state": "Queued",
			      "statusDate": "2026-12-24 21:25:34.679151Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        }
			      ]
			    },
			    {
			      "id": 4316549,
			      "created": "2026-12-24 21:25:34.679928Z",
			      "nodeId": 234,
			      "topic": "SetControlParameter",
			      "instructionDate": "2026-12-24 21:25:34.679908Z",
			      "state": "Queued",
			      "statusDate": "2026-12-24 21:25:34.679151Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        }
			      ]
			    }
			  ]
			}""";

	/** A completed instruction. */
	public static final String COMPLETED = """
			{
			  "success": true,
			  "data": {
			    "id": 4316548,
			    "created": "2026-12-24 21:25:34.679928Z",
			    "nodeId": 123,
			    "topic": "SetControlParameter",
			    "instructionDate": "2026-12-24 21:25:34.679908Z",
			    "state": "Completed",
			    "statusDate": "2026-12-24 21:25:34.679151Z",
			    "parameters": [
			      {
			        "name": "/switch/1",
			        "value": "1"
			      }
			    ],
			    "resultParameters": {
			      "result": "on"
			    }
			  }
			}""";

	/** A declined instruction. */
	public static final String DECLINED = """
			{
			  "success": true,
			  "data": {
			    "id": 4316548,
			    "created": "2026-12-24 21:25:34.679928Z",
			    "nodeId": 123,
			    "topic": "SetControlParameter",
			    "instructionDate": "2026-12-24 21:25:34.679908Z",
			    "state": "Declined",
			    "statusDate": "2026-12-24 21:25:34.679151Z",
			    "parameters": [
			      {
			        "name": "/switch/1",
			        "value": "1"
			      }
			    ],
			    "resultParameters": {
			      "code": "5000",
			      "message": "Control '/switch/1' not available."
			    }
			  }
			}""";

	/** An instruction that did not finish in time. */
	public static final String TIMEOUT = """
			{
			  "success": true,
			  "data": {
			    "id": 4316548,
			    "created": "2026-12-24 21:25:34.679928Z",
			    "nodeId": 123,
			    "topic": "SetControlParameter",
			    "instructionDate": "2026-12-24 21:25:34.679908Z",
			    "state": "Queued",
			    "statusDate": "2026-12-24 21:25:34.679151Z",
			    "parameters": [
			      {
			        "name": "/switch/1",
			        "value": "1"
			      }
			    ],
			    "resultParameters": {
			      "message": "Timeout waiting for instruction result."
			    }
			  }
			}""";

	/** A list of instructions. */
	public static final String LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": 4316548,
			      "created": "2026-12-24 21:25:34.679928Z",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "instructionDate": "2026-12-24 21:25:34.679908Z",
			      "state": "Completed",
			      "statusDate": "2026-12-24 21:25:34.679151Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        }
			      ],
			      "resultParameters": {
			        "result": "on"
			      }
			    },
			    {
			      "id": 4316602,
			      "created": "2026-12-24 22:10:05.679928Z",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "instructionDate": "2026-12-24 22:10:05.679908Z",
			      "state": "Queued",
			      "statusDate": "2026-12-24 22:10:05.679151Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        }
			      ]
			    }
			  ]
			}""";

	/** A list of pending instructions. */
	public static final String PENDING_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": 4316548,
			      "created": "2026-12-24 21:25:34.679928Z",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "instructionDate": "2026-12-24 21:25:34.679908Z",
			      "state": "Received",
			      "statusDate": "2026-12-24 21:25:34.679151Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        }
			      ]
			    },
			    {
			      "id": 4316602,
			      "created": "2026-12-24 22:10:05.679928Z",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "instructionDate": "2026-12-24 22:10:05.679908Z",
			      "state": "Queued",
			      "statusDate": "2026-12-24 22:10:05.679151Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        }
			      ]
			    }
			  ]
			}""";

	/** A list of active instructions. */
	public static final String ACTIVE_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": 4316548,
			      "created": "2026-12-24 21:25:34.679928Z",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "instructionDate": "2026-12-24 21:25:34.679908Z",
			      "state": "Queued",
			      "statusDate": "2026-12-24 21:25:34.679151Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        }
			      ]
			    },
			    {
			      "id": 4316602,
			      "created": "2026-12-24 22:10:05.679928Z",
			      "nodeId": 123,
			      "topic": "SetControlParameter",
			      "instructionDate": "2026-12-24 22:10:05.679908Z",
			      "state": "Queued",
			      "statusDate": "2026-12-24 22:10:05.679151Z",
			      "parameters": [
			        {
			          "name": "/switch/1",
			          "value": "1"
			        }
			      ]
			    }
			  ]
			}""";

	/** The IDs of instructions with an updated state. */
	public static final String UPDATED_IDS = """
			{
			  "success": true,
			  "data": [
			    4316548,
			    4316549
			  ]
			}""";

}
