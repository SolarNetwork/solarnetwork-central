/* ==================================================================
 * NodeInstructionDeserializerTests.java - 31/05/2025 9:36:21 am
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

package net.solarnetwork.central.instructor.support.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.instructor.domain.InstructionParameter;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.central.instructor.support.NodeInstructionDeserializer;
import net.solarnetwork.domain.InstructionStatus.InstructionState;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/**
 * Test cases for the {@link NodeInstructionDeserializer} class.
 * 
 * @author matt
 * @version 1.1
 */
public class NodeInstructionDeserializerTests {

	private static final Instant TEST_DATE = LocalDateTime
			.of(2021, 8, 11, 16, 45, 1, (int) TimeUnit.MICROSECONDS.toNanos(234567))
			.toInstant(ZoneOffset.UTC);
	private static final String TEST_DATE_STRING = "2021-08-11 16:45:01.234567Z";

	private ObjectMapper mapper;

	private ObjectMapper createObjectMapper() {
		SimpleModule mod = new SimpleModule("Test");
		mod.addDeserializer(NodeInstruction.class, NodeInstructionDeserializer.INSTANCE);
		return JsonMapper.builder().addModule(mod).build();
	}

	@BeforeEach
	public void setup() {
		mapper = createObjectMapper();
	}

	@Test
	public void deserialize_typical() throws IOException {
		// GIVEN
		final Long id = UUID.randomUUID().getMostSignificantBits();
		final Long nodeId = UUID.randomUUID().getMostSignificantBits();
		final String topic = UUID.randomUUID().toString();

		NodeInstruction instr = new NodeInstruction(topic, TEST_DATE, nodeId);
		instr.setId(id);
		instr.setCreated(TEST_DATE);
		instr.getInstruction().setState(InstructionState.Completed);
		instr.getInstruction()
				.setParameters(Arrays.asList(new InstructionParameter[] {
						new InstructionParameter("a", UUID.randomUUID().toString()),
						new InstructionParameter("b", UUID.randomUUID().toString()) }));

		// WHEN
		// @formatter:off
		final String json = "{\"id\":" + id						
				+ ",\"created\":\"" + TEST_DATE_STRING + "\""
				+ ",\"nodeId\":" + nodeId
				+ ",\"topic\":\"" + topic + "\""
				+ ",\"instructionDate\":\"" + TEST_DATE_STRING + "\""
				+ ",\"state\":\"" + InstructionState.Completed.name() + "\""
				+ ",\"parameters\":["
					 +"{\"name\":\"a\",\"value\":\"" + instr.getInstruction().getParameters().get(0).getValue() +"\"}"
					+",{\"name\":\"b\",\"value\":\"" + instr.getInstruction().getParameters().get(1).getValue() +"\"}"
				+ "]}";
		// @formatter:on

		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(result)
			.as("JSON parsed into instance")
			.isNotNull()
			.usingRecursiveComparison()
			.isEqualTo(instr)
			;
		// @formatter:on
	}

	@Test
	public void deserialize_stringIds() throws IOException {
		// GIVEN
		final Long id = UUID.randomUUID().getMostSignificantBits();
		final Long nodeId = UUID.randomUUID().getMostSignificantBits();
		final String topic = UUID.randomUUID().toString();

		NodeInstruction instr = new NodeInstruction(topic, TEST_DATE, nodeId);
		instr.setId(id);
		instr.setCreated(TEST_DATE);
		instr.getInstruction().setState(InstructionState.Completed);

		// WHEN
		// @formatter:off
		final String json = "{\"id\":\"" + id + "\""
				+ ",\"created\":\"" + TEST_DATE_STRING + "\""
				+ ",\"nodeId\":\"" + nodeId +"\""
				+ ",\"topic\":\"" + topic + "\""
				+ ",\"instructionDate\":\"" + TEST_DATE_STRING + "\""
				+ ",\"state\":\"" + InstructionState.Completed.name() + "\""
				+ "}";
		// @formatter:on

		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(result)
			.as("JSON parsed into instance")
			.isNotNull()
			.usingRecursiveComparison()
			.isEqualTo(instr)
			;
		// @formatter:on
	}

	@Test
	public void deserialize_paramsMap() throws IOException {
		// GIVEN
		final Long id = UUID.randomUUID().getMostSignificantBits();
		final Long nodeId = UUID.randomUUID().getMostSignificantBits();
		final String topic = UUID.randomUUID().toString();

		NodeInstruction instr = new NodeInstruction(topic, TEST_DATE, nodeId);
		instr.setId(id);
		instr.setCreated(TEST_DATE);
		instr.getInstruction().setState(InstructionState.Completed);
		instr.getInstruction()
				.setParameters(Arrays.asList(new InstructionParameter[] {
						new InstructionParameter("a", UUID.randomUUID().toString()),
						new InstructionParameter("b", UUID.randomUUID().toString()) }));

		// WHEN
		// @formatter:off
		final String json = "{\"id\":" + id						
				+ ",\"created\":\"" + TEST_DATE_STRING + "\""
				+ ",\"nodeId\":" + nodeId
				+ ",\"topic\":\"" + topic + "\""
				+ ",\"instructionDate\":\"" + TEST_DATE_STRING + "\""
				+ ",\"state\":\"" + InstructionState.Completed.name() + "\""
				+ ",\"params\":{"
					 +"\"a\":\"" + instr.getInstruction().getParameters().get(0).getValue() +"\","
					 +"\"b\":\"" + instr.getInstruction().getParameters().get(1).getValue() +"\""
				+ "}}";
		// @formatter:on

		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(result)
			.as("JSON parsed into instance")
			.isNotNull()
			.usingRecursiveComparison()
			.isEqualTo(instr)
			;
		// @formatter:on
	}

	@Test
	public void deserialize_withResultParameters() throws IOException {
		// GIVEN
		final Long id = UUID.randomUUID().getMostSignificantBits();
		final Long nodeId = UUID.randomUUID().getMostSignificantBits();
		final String topic = UUID.randomUUID().toString();

		NodeInstruction instr = new NodeInstruction(topic, TEST_DATE, nodeId);
		instr.setId(id);
		instr.setCreated(TEST_DATE);
		instr.getInstruction().setState(InstructionState.Completed);
		instr.getInstruction().setResultParametersJson("{\"message\":\"Hello\"}");

		// WHEN
		// @formatter:off
		final String json = "{\"id\":" + id						
				+ ",\"created\":\"" + TEST_DATE_STRING + "\""
				+ ",\"nodeId\":" + nodeId
				+ ",\"topic\":\"" + topic + "\""
				+ ",\"instructionDate\":\"" + TEST_DATE_STRING + "\""
				+ ",\"state\":\"" + InstructionState.Completed.name() + "\""
				+ ",\"resultParameters\":" +instr.getInstruction().getResultParametersJson()
				+ "}";
		// @formatter:on

		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(result)
			.as("JSON parsed into instance")
			.isNotNull()
			.usingRecursiveComparison()
			.isEqualTo(instr)
			;
		// @formatter:on
	}

	@Test
	public void deserialize_withStatusDate() throws IOException {
		// GIVEN
		final Long id = UUID.randomUUID().getMostSignificantBits();
		final Long nodeId = UUID.randomUUID().getMostSignificantBits();
		final String topic = UUID.randomUUID().toString();

		NodeInstruction instr = new NodeInstruction(topic, TEST_DATE, nodeId);
		instr.setId(id);
		instr.setCreated(TEST_DATE);
		instr.getInstruction().setState(InstructionState.Completed);
		instr.getInstruction().setStatusDate(TEST_DATE);
		instr.getInstruction()
				.setParameters(Arrays.asList(new InstructionParameter[] {
						new InstructionParameter("a", UUID.randomUUID().toString()),
						new InstructionParameter("b", UUID.randomUUID().toString()) }));

		// WHEN
		// @formatter:off
		final String json = "{\"id\":" + id						
				+ ",\"created\":\"" + TEST_DATE_STRING + "\""
				+ ",\"nodeId\":" + nodeId
				+ ",\"topic\":\"" + topic + "\""
				+ ",\"instructionDate\":\"" + TEST_DATE_STRING + "\""
				+ ",\"state\":\"" + InstructionState.Completed.name() + "\""
				+ ",\"statusDate\":\"" + TEST_DATE_STRING + "\""
				+ ",\"parameters\":["
					 +"{\"name\":\"a\",\"value\":\"" + instr.getInstruction().getParameters().get(0).getValue() +"\"}"
					+",{\"name\":\"b\",\"value\":\"" + instr.getInstruction().getParameters().get(1).getValue() +"\"}"
				+ "]}";
		// @formatter:on

		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// THEN
		// @formatter:off
		then(result)
			.as("JSON parsed into instance")
			.isNotNull()
			.usingRecursiveComparison()
			.isEqualTo(instr)
			;
		// @formatter:on
	}

	@Test
	public void deserialize_withExpirationDate() throws IOException {
		// GIVEN
		final Long id = UUID.randomUUID().getMostSignificantBits();
		final Long nodeId = UUID.randomUUID().getMostSignificantBits();
		final String topic = UUID.randomUUID().toString();

		NodeInstruction instr = new NodeInstruction(topic, TEST_DATE, nodeId);
		instr.setId(id);
		instr.setCreated(TEST_DATE);
		instr.getInstruction().setState(InstructionState.Completed);
		instr.getInstruction().setExpirationDate(TEST_DATE);
		instr.getInstruction()
				.setParameters(Arrays.asList(new InstructionParameter[] {
						new InstructionParameter("a", UUID.randomUUID().toString()),
						new InstructionParameter("b", UUID.randomUUID().toString()) }));

		// WHEN
		// @formatter:off
		final String json = "{\"id\":" + id						
				+ ",\"created\":\"" + TEST_DATE_STRING + "\""
				+ ",\"nodeId\":" + nodeId
				+ ",\"topic\":\"" + topic + "\""
				+ ",\"instructionDate\":\"" + TEST_DATE_STRING + "\""
				+ ",\"state\":\"" + InstructionState.Completed.name() + "\""
				+ ",\"expirationDate\":\"" + TEST_DATE_STRING + "\""
				+ ",\"parameters\":["
					 +"{\"name\":\"a\",\"value\":\"" + instr.getInstruction().getParameters().get(0).getValue() +"\"}"
					+",{\"name\":\"b\",\"value\":\"" + instr.getInstruction().getParameters().get(1).getValue() +"\"}"
				+ "]}";
		// @formatter:on

		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(result)
			.as("JSON parsed into instance")
			.isNotNull()
			.usingRecursiveComparison()
			.isEqualTo(instr)
			;
		// @formatter:on
	}

	private static List<String> params(NodeInstruction instr) {
		return instr.getInstruction().getParameters().stream().map(p -> p.getName() + "=" + p.getValue())
				.toList();
	}

	@Test
	public void deserialize_paramsMap_notStrings() {
		// GIVEN
		final String json = """
				{"nodeId":1,"topic":"t","params":{
					"int":50, "dec":2.50, "neg":-0.001, "yes":true, "no":false, "none":null, "str":"s", "empty":""
				}}""";

		// WHEN
		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(params(result))
			.as("Numbers and booleans kept as text, and null left out")
			.containsExactly("int=50", "dec=2.50", "neg=-0.001", "yes=true", "no=false", "str=s", "empty=")
			;
		// @formatter:on
	}

	@Test
	public void deserialize_parametersList_notStrings() {
		// GIVEN
		final String json = """
				{"nodeId":1,"topic":"t","parameters":[
					{"name":"int", "value":50},
					{"name":"dec", "value":2.50},
					{"name":"yes", "value":true},
					{"name":"no", "value":false},
					{"name":7, "value":"s"}
				]}""";

		// WHEN
		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(params(result))
			.as("Numbers and booleans kept as text")
			.containsExactly("int=50", "dec=2.50", "yes=true", "no=false", "7=s")
			;
		// @formatter:on
	}

	@Test
	public void deserialize_parametersList_incomplete() {
		// GIVEN
		final String json = """
				{"nodeId":1,"topic":"t","parameters":[
					{"name":"a", "value":"1"},
					{"name":"no value"},
					{"value":"no name"},
					{"name":"null value", "value":null},
					{"name":null, "value":"null name"},
					{},
					null,
					{"value":"2", "name":"b"}
				]}""";

		// WHEN
		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(params(result))
			.as("Parameters without both a name and value left out, not completed from the one before")
			.containsExactly("a=1", "b=2")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "\"x\"", "5", "true", "null", "[]", "{}", "[1, [2], {\"topic\":\"x\"}]",
			"{\"nodeId\":9, \"topic\":\"x\", \"params\":{\"x\":[{}]}}" })
	public void deserialize_unknownProperties(String value) {
		// GIVEN
		final String json = """
				{"u1":%1$s, "nodeId":1, "u2":%1$s, "topic":"t", "u3":%1$s, "parameters":[
					{"u4":%1$s, "name":"a", "u5":%1$s, "value":"1", "u6":%1$s},
					{"name":"b", "value":"2"}
				], "u7":%1$s, "expirationDate":"%2$s", "u8":%1$s}""".formatted(value, TEST_DATE_STRING);

		// WHEN
		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(result)
			.as("Node ID after unknown property parsed")
			.returns(1L, from(NodeInstruction::getNodeId))
			.extracting(NodeInstruction::getInstruction)
			.as("Topic after unknown property parsed")
			.returns("t", from(Instruction::getTopic))
			.as("Expiration date after unknown property parsed")
			.returns(TEST_DATE, from(Instruction::getExpirationDate))
			;
		then(params(result))
			.as("Parameters with unknown properties parsed")
			.containsExactly("a=1", "b=2")
			;
		// @formatter:on
	}

	@Test
	public void deserialize_unknownProperties_multiple() {
		// GIVEN
		final String json = """
				[
					{"u1":{"nodeId":9}, "nodeId":1, "topic":"t1", "params":{"a":1}, "u2":[{}]},
					{"u1":{"nodeId":9}, "nodeId":2, "topic":"t2", "params":{"b":2}, "u2":[{}]}
				]""";

		// WHEN
		List<NodeInstruction> result = mapper.readValue(json, new TypeReference<>() {
		});

		// THEN
		// @formatter:off
		then(result)
			.as("Each instruction parsed")
			.extracting(i -> i.getNodeId() + " " + i.getInstruction().getTopic() + " " + params(i))
			.containsExactly("1 t1 [a=1]", "2 t2 [b=2]")
			;
		// @formatter:on
	}

	@Test
	public void deserialize_tree() {
		// GIVEN
		final var tree = mapper.readTree("""
				{"u1":{"nodeId":9}, "nodeId":1, "topic":"t", "params":{
					"int":50, "dec":2.5, "yes":true, "none":null, "str":"s"
				}, "u2":[{}], "expirationDate":"%s"}""".formatted(TEST_DATE_STRING));

		// WHEN
		NodeInstruction result = mapper.treeToValue(tree, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(result)
			.as("Node ID after unknown property parsed")
			.returns(1L, from(NodeInstruction::getNodeId))
			.extracting(NodeInstruction::getInstruction)
			.as("Expiration date after unknown property parsed")
			.returns(TEST_DATE, from(Instruction::getExpirationDate))
			;
		then(params(result))
			.as("Numbers and booleans kept as text, and null left out")
			.containsExactly("int=50", "dec=2.5", "yes=true", "str=s")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = {
	// @formatter:off
			"\"params\":{\"a\":{\"b\":\"1\"}}",
			"\"params\":{\"a\":[\"1\"]}",
			"\"parameters\":[{\"name\":\"a\", \"value\":{\"value\":\"1\"}}]",
			"\"parameters\":[{\"name\":\"a\", \"value\":[\"1\"]}]",
			"\"parameters\":[{\"name\":{\"name\":\"a\"}, \"value\":\"1\"}]",
			"\"parameters\":[\"a\", {\"name\":\"b\", \"value\":\"1\"}]",
			"\"parameters\":[[{\"name\":\"a\", \"value\":\"1\"}]]",
			"\"params\":\"a=1\"",
			"\"params\":1",
			"\"parameters\":true",
	// @formatter:on
	})
	public void deserialize_invalidParameters(String prop) {
		// GIVEN
		final String json = "{\"nodeId\":1, \"topic\":\"t\", " + prop + "}";

		// @formatter:off
		thenExceptionOfType(MismatchedInputException.class)
			.as("Parameters that cannot be parsed are not dropped without an error")
			.isThrownBy(() -> mapper.readValue(json, NodeInstruction.class))
			.withMessageContaining("nstruction parameter")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "null", "\"\"" })
	public void deserialize_noValue(String value) {
		// GIVEN
		final String json = """
				{"nodeId":1, "topic":"t", "created":%1$s, "instructionDate":%1$s, "statusDate":%1$s,
				"expirationDate":%1$s, "params":%1$s}""".formatted(value);

		// WHEN
		NodeInstruction result = mapper.readValue(json, NodeInstruction.class);

		// THEN
		// @formatter:off
		then(result)
			.as("No creation date")
			.returns(null, from(NodeInstruction::getCreated))
			.extracting(NodeInstruction::getInstruction)
			.as("No instruction date")
			.returns(null, from(Instruction::getInstructionDate))
			.as("No status date")
			.returns(null, from(Instruction::getStatusDate))
			.as("No expiration date")
			.returns(null, from(Instruction::getExpirationDate))
			.as("No parameters")
			.returns(null, from(Instruction::getParameters))
			;
		// @formatter:on
	}

}
