/* ==================================================================
 * NodeInstructionDeserializer.java - 31/05/2025 8:59:48 am
 * 
 * Copyright 2025 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.instructor.support;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.instructor.domain.InstructionParameter;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.codec.jackson.JsonDateUtils.InstantDeserializer;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.InstructionStatus;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Deserializer for {@link NodeInstruction} objects.
 *
 * <p>
 * The instruction parameters can be given as a {@code params} object of names
 * and values, or as a {@code parameters} array of objects with {@code name} and
 * {@code value} properties. Values that are numbers or booleans are kept as
 * text. A parameter without a name or a value is left out, and any other type
 * of value is an error. Properties that are not known are ignored.
 * </p>
 *
 * @author matt
 * @version 2.1
 */
public class NodeInstructionDeserializer extends StdDeserializer<NodeInstruction> {

	/** A default instance. */
	public static final NodeInstructionDeserializer INSTANCE = new NodeInstructionDeserializer();

	/**
	 * Constructor.
	 */
	public NodeInstructionDeserializer() {
		super(NodeInstruction.class);
	}

	@SuppressWarnings("StatementSwitchToExpressionSwitch")
	@Override
	public @Nullable NodeInstruction deserialize(JsonParser p, DeserializationContext ctxt)
			throws JacksonException {
		JsonToken t = p.currentToken();
		if ( t == JsonToken.VALUE_NULL ) {
			return null;
		} else if ( p.isExpectedStartObjectToken() ) {
			Long id = null;
			Instant created = null;
			Long nodeId = null;
			String topic = null;
			Instant instructionDate = null;
			InstructionStatus.InstructionState state = null;
			Instant statusDate = null;
			Instant expirationDate = null;
			List<InstructionParameter> parameters = null;
			Map<String, Object> resultParameters = null;

			String f;
			while ( (f = p.nextName()) != null ) {
				switch (f) {
					case "id":
						id = JsonUtils.parseLong(p);
						break;

					case "created":
						created = parseDate(p, ctxt);
						break;

					case "nodeId":
						nodeId = JsonUtils.parseLong(p);
						break;

					case "topic":
						topic = p.nextStringValue();
						break;

					case "instructionDate":
						instructionDate = parseDate(p, ctxt);
						break;

					case "state":
						try {
							state = InstructionStatus.InstructionState.valueOf(p.nextStringValue());
						} catch ( Exception e ) {
							state = InstructionStatus.InstructionState.Unknown;
						}
						break;

					case "statusDate":
						statusDate = parseDate(p, ctxt);
						break;

					case "expirationDate":
						expirationDate = parseDate(p, ctxt);
						break;

					case "params":
					case "parameters":
						parameters = parseParameters(p);
						break;

					case "resultParameters":
						p.nextToken();
						resultParameters = p.readValueAs(JsonUtils.STRING_MAP_TYPE);
						break;

					default:
						// not a known property
						p.nextToken();
				}

				// skip an object or array not parsed above, to continue with the next property
				p.skipChildren();
			}

			NodeInstruction result = new NodeInstruction(topic, instructionDate, nodeId);
			result.setId(id);
			result.setCreated(created);

			Instruction instr = result.getInstruction();
			instr.setState(state);
			instr.setStatusDate(statusDate);
			instr.setExpirationDate(expirationDate);
			instr.setParameters(parameters);
			instr.setResultParameters(resultParameters);

			return result;
		}
		throw MismatchedInputException.from(p, "Unable to parse NodeInstruction (not an object)");
	}

	private static @Nullable Instant parseDate(JsonParser p, DeserializationContext ctxt)
			throws JacksonException {
		return p.nextToken() != JsonToken.VALUE_NULL ? InstantDeserializer.INSTANCE.deserialize(p, ctxt)
				: null;
	}

	private static @Nullable List<InstructionParameter> parseParameters(JsonParser p)
			throws JacksonException {
		JsonToken t = p.nextToken();
		if ( t == JsonToken.START_ARRAY ) {
			return parseParameterList(p);
		} else if ( t == JsonToken.START_OBJECT ) {
			return parseParameterMap(p);
		} else if ( t == JsonToken.VALUE_NULL
				|| (t == JsonToken.VALUE_STRING && p.getString().isBlank()) ) {
			return null;
		}
		throw MismatchedInputException.from(p, List.class,
				"Instruction parameters must be an object or an array.");
	}

	@SuppressWarnings("StatementSwitchToExpressionSwitch")
	private static List<InstructionParameter> parseParameterList(JsonParser p) throws JacksonException {
		assert p.currentToken() == JsonToken.START_ARRAY;
		List<InstructionParameter> result = new ArrayList<>(8);
		JsonToken t = null;
		while ( (t = p.nextToken()) != JsonToken.END_ARRAY ) {
			if ( t == JsonToken.VALUE_NULL ) {
				continue;
			} else if ( t != JsonToken.START_OBJECT ) {
				throw MismatchedInputException.from(p, InstructionParameter.class,
						"Each instruction parameter in an array must be an object.");
			}
			String paramName = null;
			String paramValue = null;
			String f;
			while ( (f = p.nextName()) != null ) {
				switch (f) {
					case "name":
						paramName = parseText(p);
						break;

					case "value":
						paramValue = parseText(p);
						break;

					default:
						// not a known property
						p.nextToken();
						p.skipChildren();
				}
			}
			if ( paramName != null && paramValue != null ) {
				result.add(new InstructionParameter(paramName, paramValue));
			}
		}
		return result;
	}

	private static List<InstructionParameter> parseParameterMap(JsonParser p) throws JacksonException {
		assert p.currentToken() == JsonToken.START_OBJECT;
		List<InstructionParameter> result = new ArrayList<>(8);
		String f;
		while ( (f = p.nextName()) != null ) {
			String s = parseText(p);
			if ( s != null ) {
				result.add(new InstructionParameter(f, s));
			}
		}
		return result;
	}

	/**
	 * Parse the next value as text.
	 *
	 * @param p
	 *        the parser
	 * @return the text, which for a number or boolean is how it is written in
	 *         JSON, or {@code null} if the value is {@code null}
	 * @throws MismatchedInputException
	 *         if the value is an object or array
	 */
	private static @Nullable String parseText(JsonParser p) throws JacksonException {
		if ( p.nextToken().isStructStart() ) {
			throw MismatchedInputException.from(p, String.class,
					"An instruction parameter must be a string, number, or boolean.");
		}
		return p.getValueAsString();
	}

}
