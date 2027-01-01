/* ==================================================================
 * OutstationServiceTests.java - 2/01/2027 8:00:00 am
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

package net.solarnetwork.central.dnp3.app.service.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.automatak.dnp3.AnalogOutputDouble64;
import com.automatak.dnp3.AnalogOutputFloat32;
import com.automatak.dnp3.AnalogOutputInt16;
import com.automatak.dnp3.AnalogOutputInt32;
import com.automatak.dnp3.AnalogOutputStatus;
import com.automatak.dnp3.BinaryOutputStatus;
import com.automatak.dnp3.ChangeSet;
import com.automatak.dnp3.Channel;
import com.automatak.dnp3.CommandHandler;
import com.automatak.dnp3.ControlRelayOutputBlock;
import com.automatak.dnp3.DNP3Exception;
import com.automatak.dnp3.DNP3Manager;
import com.automatak.dnp3.Database;
import com.automatak.dnp3.Outstation;
import com.automatak.dnp3.enums.CommandStatus;
import com.automatak.dnp3.enums.OperateType;
import com.automatak.dnp3.enums.OperationType;
import com.automatak.dnp3.enums.TripCloseCode;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.datum.v2.domain.ObjectDatum;
import net.solarnetwork.central.dnp3.app.service.OutstationService;
import net.solarnetwork.central.dnp3.domain.ControlType;
import net.solarnetwork.central.dnp3.domain.Dnp3UserEvents;
import net.solarnetwork.central.dnp3.domain.MeasurementType;
import net.solarnetwork.central.dnp3.domain.ServerAuthConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerControlConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerMeasurementConfiguration;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.instructor.biz.InstructorBiz;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.instructor.domain.InstructionParameter;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.domain.datum.DatumId;
import net.solarnetwork.domain.datum.DatumProperties;
import net.solarnetwork.domain.datum.DatumSamples;

/**
 * Test cases for the {@link OutstationService} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class OutstationServiceTests {

	private static final Long TEST_USER_ID = randomLong();
	private static final Long TEST_SERVER_ID = randomLong();
	private static final Long TEST_NODE_ID = randomLong();

	@Mock
	private DNP3Manager manager;

	@Mock
	private Channel channel;

	@Mock
	private Outstation outstation;

	@Mock
	private Database database;

	@Mock
	private InstructorBiz instructorBiz;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Captor
	private ArgumentCaptor<CommandHandler> commandHandlerCaptor;

	@Captor
	private ArgumentCaptor<Instruction> instructionCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> eventCaptor;

	@Captor
	private ArgumentCaptor<ChangeSet> changesCaptor;

	@Captor
	private ArgumentCaptor<Integer> indexCaptor;

	private final List<ServerMeasurementConfiguration> measurements = new ArrayList<>(4);
	private final List<ServerControlConfiguration> controls = new ArrayList<>(4);

	@BeforeEach
	public void setup() throws DNP3Exception {
		given(manager.addTCPServer(any(), anyInt(), any(), any(), any())).willReturn(channel);
		given(channel.addOutstation(any(), commandHandlerCaptor.capture(), any(), any()))
				.willReturn(outstation);
	}

	private OutstationService startService() {
		final var auth = new ServerAuthConfiguration(TEST_USER_ID, TEST_SERVER_ID, "CN=Test",
				Instant.now(), randomString());
		final var service = new OutstationService(manager, userEventAppenderBiz, instructorBiz, auth,
				"127.0.0.1", 12345, measurements, controls);
		service.serviceDidStartup();
		return service;
	}

	private void givenMeasurement(MeasurementType type) {
		measurements.add(new ServerMeasurementConfiguration(TEST_USER_ID, TEST_SERVER_ID,
				measurements.size(), Instant.now(), TEST_NODE_ID, randomString(), type, "val"));
	}

	private void givenControl(String controlId, ControlType type) {
		controls.add(new ServerControlConfiguration(TEST_USER_ID, TEST_SERVER_ID, controls.size(),
				Instant.now(), TEST_NODE_ID, controlId, type));
	}

	/** Controls of both types, mixed as the rows of a CSV file can be. */
	private void givenMixedControls() {
		givenControl("switch/1", ControlType.Binary);
		givenControl("setpoint/1", ControlType.Analog);
		givenControl("setpoint/2", ControlType.Analog);
		givenControl("switch/2", ControlType.Binary);
	}

	private void givenInstructionsQueued() {
		given(instructorBiz.queueInstruction(any(), any())).willAnswer(
				invocation -> new NodeInstruction(invocation.getArgument(1, Instruction.class)));
	}

	private CommandStatus operate(ControlType type, int index) {
		final CommandHandler handler = commandHandlerCaptor.getValue();
		if ( type == ControlType.Analog ) {
			return handler.operate(new AnalogOutputInt32(42, CommandStatus.SUCCESS), index, database,
					OperateType.DirectOperate);
		}
		return handler
				.operate(
						new ControlRelayOutputBlock(OperationType.LATCH_ON, TripCloseCode.NUL, false,
								(short) 1, 0L, 0L, CommandStatus.SUCCESS),
						index, database, OperateType.DirectOperate);
	}

	private void thenControlOperated(String controlId, String value) {
		then(instructorBiz).should().queueInstruction(any(), instructionCaptor.capture());
		// @formatter:off
		and.then(instructionCaptor.getValue().getParameters())
			.as("Instruction is for the control")
			.extracting(InstructionParameter::getName)
			.containsExactly(controlId)
			;
		and.then(instructionCaptor.getValue().getParameters())
			.as("Instruction has the value of the operation")
			.extracting(InstructionParameter::getValue)
			.containsExactly(value)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "Binary,0,switch/1,true", "Binary,1,switch/2,true", "Analog,0,setpoint/1,42",
			"Analog,1,setpoint/2,42" })
	public void operate_mixedControls(ControlType type, int index, String controlId, String value) {
		// GIVEN
		givenMixedControls();
		givenInstructionsQueued();
		startService();

		// WHEN
		final CommandStatus result = operate(type, index);

		// THEN
		and.then(result).as("Operation accepted").isEqualTo(CommandStatus.SUCCESS);
		thenControlOperated(controlId, value);
	}

	/** Controls are numbered after the output status measurements. */
	@ParameterizedTest
	@CsvSource({ "Binary,2,switch/1,true", "Binary,3,switch/2,true", "Analog,1,setpoint/1,42",
			"Analog,2,setpoint/2,42" })
	public void operate_mixedControls_afterMeasurements(ControlType type, int index, String controlId,
			String value) {
		// GIVEN
		givenMeasurement(MeasurementType.BinaryOutputStatus);
		givenMeasurement(MeasurementType.AnalogInput);
		givenMeasurement(MeasurementType.AnalogOutputStatus);
		givenMeasurement(MeasurementType.BinaryOutputStatus);
		givenMixedControls();
		givenInstructionsQueued();
		startService();

		// WHEN
		final CommandStatus result = operate(type, index);

		// THEN
		and.then(result).as("Operation accepted").isEqualTo(CommandStatus.SUCCESS);
		thenControlOperated(controlId, value);
	}

	/**
	 * There is one binary output status measurement, and two analog ones,
	 * before the controls.
	 */
	@ParameterizedTest
	@CsvSource({ "Binary,0", "Binary,3", "Binary,4", "Binary,65535", "Analog,0", "Analog,1", "Analog,4",
			"Analog,65535" })
	public void operate_notControl(ControlType type, int index) {
		// GIVEN
		givenMeasurement(MeasurementType.BinaryOutputStatus);
		givenMeasurement(MeasurementType.AnalogOutputStatus);
		givenMeasurement(MeasurementType.AnalogOutputStatus);
		givenMixedControls();
		startService();

		// WHEN
		final CommandStatus result = operate(type, index);

		// THEN
		and.then(result).as("Operation refused").isEqualTo(CommandStatus.NOT_AUTHORIZED);
		then(instructorBiz).shouldHaveNoInteractions();
		then(userEventAppenderBiz).should().addEvent(any(), eventCaptor.capture());
		// @formatter:off
		and.then(eventCaptor.getValue())
			.as("User event tells that the control does not exist")
			.satisfies(event -> {
				and.then(event.getMessage()).endsWith("control does not exist.");
				and.then(event.getTags()).contains(Dnp3UserEvents.ERROR_TAG);
			})
			;
		// @formatter:on
	}

	@Test
	public void operate_noControls() {
		// GIVEN
		givenMeasurement(MeasurementType.AnalogInput);
		startService();

		// WHEN
		final CommandStatus result = operate(ControlType.Binary, 0);

		// THEN
		and.then(result).as("Operation refused").isEqualTo(CommandStatus.NOT_AUTHORIZED);
		then(instructorBiz).shouldHaveNoInteractions();
	}

	private static Stream<Function<CommandHandler, CommandStatus>> analogOperations() {
		return Stream.of(
				h -> h.operate(new AnalogOutputInt16((short) 42, CommandStatus.SUCCESS), 0, null,
						OperateType.DirectOperate),
				h -> h.operate(new AnalogOutputInt32(42, CommandStatus.SUCCESS), 0, null,
						OperateType.DirectOperate),
				h -> h.operate(new AnalogOutputFloat32(42f, CommandStatus.SUCCESS), 0, null,
						OperateType.DirectOperate),
				h -> h.operate(new AnalogOutputDouble64(42.0, CommandStatus.SUCCESS), 0, null,
						OperateType.DirectOperate));
	}

	@ParameterizedTest
	@MethodSource("analogOperations")
	public void operate_analogTypes(Function<CommandHandler, CommandStatus> operation) {
		// GIVEN
		givenMixedControls();
		givenInstructionsQueued();
		startService();

		// WHEN
		final CommandStatus result = operation.apply(commandHandlerCaptor.getValue());

		// THEN
		and.then(result).as("Operation accepted").isEqualTo(CommandStatus.SUCCESS);
		then(instructorBiz).should().queueInstruction(any(), instructionCaptor.capture());
		and.then(instructionCaptor.getValue().getParameters()).as("First analog control operated")
				.extracting(InstructionParameter::getName).containsExactly("setpoint/1");
	}

	/**
	 * A client operates a control with the number that it reads its value from.
	 */
	@ParameterizedTest
	@CsvSource({ "switch/1,Binary", "switch/2,Binary", "setpoint/1,Analog", "setpoint/2,Analog" })
	public void operate_numberOfValue(String controlId, ControlType type) {
		// GIVEN
		givenMeasurement(MeasurementType.BinaryOutputStatus);
		givenMeasurement(MeasurementType.AnalogOutputStatus);
		givenMeasurement(MeasurementType.AnalogOutputStatus);
		givenMixedControls();
		givenInstructionsQueued();
		final OutstationService service = startService();

		final var samples = new DatumSamples();
		samples.putStatusSampleValue("val", 1);
		service.accept(new ObjectDatum(DatumId.nodeId(TEST_NODE_ID, controlId, Instant.now()), samples,
				TEST_USER_ID, UUID.randomUUID(), new DatumProperties()));
		then(outstation).should().apply(changesCaptor.capture());
		changesCaptor.getValue().apply(database);
		if ( type == ControlType.Analog ) {
			then(database).should().update(any(AnalogOutputStatus.class), indexCaptor.capture(), any());
		} else {
			then(database).should().update(any(BinaryOutputStatus.class), indexCaptor.capture(), any());
		}

		// WHEN
		operate(type, indexCaptor.getValue());

		// THEN
		then(instructorBiz).should().queueInstruction(any(), instructionCaptor.capture());
		and.then(instructionCaptor.getValue().getParameters()).as("Control of the value operated")
				.extracting(InstructionParameter::getName).containsExactly(controlId);
	}

}
