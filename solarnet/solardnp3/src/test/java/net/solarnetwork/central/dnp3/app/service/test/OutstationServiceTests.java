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
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.automatak.dnp3.AnalogInput;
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
import com.automatak.dnp3.Counter;
import com.automatak.dnp3.DNP3Exception;
import com.automatak.dnp3.DNP3Manager;
import com.automatak.dnp3.Database;
import com.automatak.dnp3.Outstation;
import com.automatak.dnp3.OutstationStackConfig;
import com.automatak.dnp3.enums.CommandStatus;
import com.automatak.dnp3.enums.OperateType;
import com.automatak.dnp3.enums.OperationType;
import com.automatak.dnp3.enums.TripCloseCode;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.datum.v2.domain.ObjectDatum;
import net.solarnetwork.central.dnp3.app.service.OutstationService;
import net.solarnetwork.central.dnp3.domain.BaseServerDatumStreamConfiguration;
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
	private ArgumentCaptor<OutstationStackConfig> stackConfigCaptor;

	@Captor
	private ArgumentCaptor<Instruction> instructionCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> eventCaptor;

	@Captor
	private ArgumentCaptor<ChangeSet> changesCaptor;

	@Captor
	private ArgumentCaptor<Integer> indexCaptor;

	@Captor
	private ArgumentCaptor<AnalogInput> analogInputCaptor;

	@Captor
	private ArgumentCaptor<Counter> counterCaptor;

	@Captor
	private ArgumentCaptor<AnalogOutputStatus> analogOutputCaptor;

	@Captor
	private ArgumentCaptor<BinaryOutputStatus> binaryOutputCaptor;

	private final List<ServerMeasurementConfiguration> measurements = new ArrayList<>(4);
	private final List<ServerControlConfiguration> controls = new ArrayList<>(4);

	@BeforeEach
	public void setup() throws DNP3Exception {
		given(manager.addTCPServer(any(), anyInt(), any(), any(), any())).willReturn(channel);
		given(channel.addOutstation(any(), commandHandlerCaptor.capture(), any(),
				stackConfigCaptor.capture())).willReturn(outstation);
	}

	private OutstationService startService() {
		final OutstationService service = createService();
		service.serviceDidStartup();
		return service;
	}

	private OutstationService createService() {
		final var auth = new ServerAuthConfiguration(TEST_USER_ID, TEST_SERVER_ID, "CN=Test",
				Instant.now(), randomString());
		return new OutstationService(manager, userEventAppenderBiz, instructorBiz, auth, "127.0.0.1",
				12345, measurements, controls);
	}

	private void givenMeasurement(MeasurementType type) {
		givenMeasurement(randomString(), type);
	}

	private void givenMeasurements(MeasurementType type, int count) {
		for ( int i = 0; i < count; i++ ) {
			givenMeasurement(type);
		}
	}

	private void givenControls(ControlType type, int count) {
		for ( int i = 0; i < count; i++ ) {
			givenControl(randomString(), type);
		}
	}

	private ServerMeasurementConfiguration givenMeasurement(String sourceId, MeasurementType type) {
		final var conf = new ServerMeasurementConfiguration(TEST_USER_ID, TEST_SERVER_ID,
				measurements.size(), Instant.now(), TEST_NODE_ID, sourceId, type, "val");
		measurements.add(conf);
		return conf;
	}

	private ServerControlConfiguration givenControl(String controlId, ControlType type) {
		final var conf = new ServerControlConfiguration(TEST_USER_ID, TEST_SERVER_ID, controls.size(),
				Instant.now(), TEST_NODE_ID, controlId, type);
		controls.add(conf);
		return conf;
	}

	private static void setNumbers(BaseServerDatumStreamConfiguration<?, ?> conf,
			@Nullable BigDecimal multiplier, @Nullable BigDecimal offset, @Nullable Integer scale) {
		conf.setMultiplier(multiplier);
		conf.setOffset(offset);
		conf.setScale(scale);
	}

	/** Publish a datum, and apply the resulting changes to the database. */
	private void publishDatum(OutstationService service, String sourceId, Object value) {
		final var samples = new DatumSamples();
		samples.putStatusSampleValue("val", value);
		service.accept(new ObjectDatum(DatumId.nodeId(TEST_NODE_ID, sourceId, Instant.now()), samples,
				TEST_USER_ID, UUID.randomUUID(), new DatumProperties()));
		then(outstation).should().apply(changesCaptor.capture());
		changesCaptor.getValue().apply(database);
	}

	private CommandStatus operateAnalog(double value) {
		return commandHandlerCaptor.getValue().operate(
				new AnalogOutputDouble64(value, CommandStatus.SUCCESS), 0, database,
				OperateType.DirectOperate);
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

	/**
	 * A client can freeze counters: the DNP3 library copies the value of a
	 * counter to the frozen counter with the same number.
	 */
	@Test
	public void frozenCounters() {
		// GIVEN
		givenMeasurement(MeasurementType.Counter);
		givenMeasurement(MeasurementType.AnalogInput);
		givenMeasurement(MeasurementType.Counter);

		// WHEN
		startService();

		// THEN
		final OutstationStackConfig config = stackConfigCaptor.getValue();
		// @formatter:off
		and.then(config.databaseConfig.counter)
			.as("Counter for each counter measurement")
			.containsOnlyKeys(0, 1)
			;
		and.then(config.databaseConfig.frozenCounter)
			.as("Frozen counter for each counter")
			.containsOnlyKeys(0, 1)
			;
		and.then(config.eventBufferConfig)
			.as("Events of frozen counters are kept like those of counters")
			.returns(30, from(c -> c.maxCounterEvents))
			.returns(30, from(c -> c.maxFrozenCounterEvents))
			;
		// @formatter:on
	}

	/** All counters are frozen at once, and each can make an event. */
	@Test
	public void frozenCounters_moreThanEventBuffer() {
		// GIVEN
		givenMeasurements(MeasurementType.Counter, 31);

		// WHEN
		startService();

		// THEN
		// @formatter:off
		and.then(stackConfigCaptor.getValue().eventBufferConfig)
			.as("Event buffer has room for an event of every frozen counter")
			.returns(31, from(c -> c.maxFrozenCounterEvents))
			;
		// @formatter:on
	}

	@Test
	public void frozenCounters_noCounters() {
		// GIVEN
		givenMeasurement(MeasurementType.AnalogInput);

		// WHEN
		startService();

		// THEN
		final OutstationStackConfig config = stackConfigCaptor.getValue();
		// @formatter:off
		and.then(config.databaseConfig.frozenCounter)
			.as("No frozen counters without counters")
			.isEmpty()
			;
		and.then(config.eventBufferConfig)
			.as("No buffer for events of frozen counters")
			.returns(0, from(c -> c.maxFrozenCounterEvents))
			;
		// @formatter:on
	}

	/** All data points of a type can change before the client asks. */
	@ParameterizedTest
	@CsvSource({ "1,30", "30,30", "31,31", "100,100" })
	public void eventBuffer_measurements(int count, int expected) {
		// GIVEN
		for ( MeasurementType type : MeasurementType.values() ) {
			givenMeasurements(type, count);
		}

		// WHEN
		startService();

		// THEN
		thenEventBuffer(expected, expected, expected, expected, expected, expected, expected);
	}

	/** Each type has its own number of data points. */
	@Test
	public void eventBuffer_eachType() {
		// GIVEN
		int count = 31;
		for ( MeasurementType type : List.of(MeasurementType.BinaryInput,
				MeasurementType.DoubleBitBinaryInput, MeasurementType.AnalogInput,
				MeasurementType.Counter, MeasurementType.BinaryOutputStatus,
				MeasurementType.AnalogOutputStatus) ) {
			givenMeasurements(type, count++);
		}

		// WHEN
		startService();

		// THEN
		thenEventBuffer(31, 32, 33, 34, 34, 35, 36);
	}

	/** Controls are output status data points, like the measurements. */
	@Test
	public void eventBuffer_controlsAndMeasurements() {
		// GIVEN
		givenMeasurements(MeasurementType.BinaryOutputStatus, 20);
		givenControls(ControlType.Binary, 20);
		givenControls(ControlType.Analog, 32);

		// WHEN
		startService();

		// THEN
		thenEventBuffer(0, 0, 0, 0, 0, 40, 32);
	}

	/** Types without data points do not need a buffer. */
	@Test
	public void eventBuffer_unusedTypes() {
		// GIVEN
		givenMeasurement(MeasurementType.AnalogInput);
		givenControl("switch/1", ControlType.Binary);

		// WHEN
		startService();

		// THEN
		thenEventBuffer(0, 0, 30, 0, 0, 30, 0);
	}

	@Test
	public void eventBuffer_configuredSize() {
		// GIVEN
		givenMeasurements(MeasurementType.AnalogInput, 31);
		givenMeasurements(MeasurementType.BinaryInput, 101);
		final OutstationService service = createService();
		service.setEventBufferSize(100);

		// WHEN
		service.serviceDidStartup();

		// THEN
		thenEventBuffer(101, 0, 100, 0, 0, 0, 0);
	}

	/** A size of zero turns events off. */
	@Test
	public void eventBuffer_off() {
		// GIVEN
		givenMeasurements(MeasurementType.Counter, 31);
		givenControls(ControlType.Analog, 31);
		final OutstationService service = createService();
		service.setEventBufferSize(0);

		// WHEN
		service.serviceDidStartup();

		// THEN
		thenEventBuffer(0, 0, 0, 0, 0, 0, 0);
	}

	private void thenEventBuffer(int binary, int doubleBinary, int analog, int counter,
			int frozenCounter, int binaryOutput, int analogOutput) {
		// @formatter:off
		and.then(stackConfigCaptor.getValue().eventBufferConfig)
			.as("Buffer of binary inputs").returns(binary, from(c -> c.maxBinaryEvents))
			.as("Buffer of double bit binary inputs").returns(doubleBinary, from(c -> c.maxDoubleBinaryEvents))
			.as("Buffer of analog inputs").returns(analog, from(c -> c.maxAnalogEvents))
			.as("Buffer of counters").returns(counter, from(c -> c.maxCounterEvents))
			.as("Buffer of frozen counters").returns(frozenCounter, from(c -> c.maxFrozenCounterEvents))
			.as("Buffer of binary outputs").returns(binaryOutput, from(c -> c.maxBinaryOutputStatusEvents))
			.as("Buffer of analog outputs").returns(analogOutput, from(c -> c.maxAnalogOutputStatusEvents))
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

	/** An operation that is queued is not an error. */
	@ParameterizedTest
	@EnumSource(ControlType.class)
	public void operate_queued_events(ControlType type) {
		// GIVEN
		givenMixedControls();
		givenInstructionsQueued();
		startService();

		// WHEN
		operate(type, 0);

		// THEN
		then(userEventAppenderBiz).should(times(2)).addEvent(any(), eventCaptor.capture());
		// @formatter:off
		and.then(eventCaptor.getAllValues())
			.as("No event is an error")
			.allSatisfy(event -> and.then(event.getTags())
					.containsExactlyElementsOf(Dnp3UserEvents.INSTRUCTION_TAGS))
			;
		and.then(eventCaptor.getValue().getMessage())
			.as("Last event tells that the operation is queued")
			.endsWith("control operation queued.")
			;
		// @formatter:on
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

		publishDatum(service, controlId, 1);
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

	@ParameterizedTest
	@CsvSource({
			// value, multiplier, offset, scale, expected
			"5000,,,,5000", "5000,0.001,,,5", "5000,,100,,5100", "5000,,-100,,4900",
			"5000,0.001,100,,105", "1234,0.001,0.5,2,1.73", "1234,0.001,0.005,2,1.24",
			"1234,0.001,0.5,-1,1.734", "1.25,1,0,1,1.3" })
	public void readMeasurement_numbers(BigDecimal value, @Nullable BigDecimal multiplier,
			@Nullable BigDecimal offset, @Nullable Integer scale, double expected) {
		// GIVEN
		setNumbers(givenMeasurement("/power/1", MeasurementType.AnalogInput), multiplier, offset, scale);
		final OutstationService service = startService();

		// WHEN
		publishDatum(service, "/power/1", value);

		// THEN
		then(database).should().update(analogInputCaptor.capture(), eq(0), any());
		and.then(analogInputCaptor.getValue().value)
				.as("Value multiplied, then offset added, then rounded").isEqualTo(expected);
	}

	@Test
	public void readMeasurement_counterOffset() {
		// GIVEN
		setNumbers(givenMeasurement("/meter/1", MeasurementType.Counter), null, new BigDecimal(100),
				null);
		final OutstationService service = startService();

		// WHEN
		publishDatum(service, "/meter/1", 23);

		// THEN
		then(database).should().update(counterCaptor.capture(), eq(0), any());
		and.then(counterCaptor.getValue().value).as("Offset added").isEqualTo(123L);
	}

	@ParameterizedTest
	@CsvSource({
			// value, multiplier, offset, scale, expected
			"500,,,,500", "500,0.1,,,50", "500,,100,,600", "500,0.1,100,,150", "512,0.1,0.25,1,51.5" })
	public void readAnalogControl_numbers(BigDecimal value, @Nullable BigDecimal multiplier,
			@Nullable BigDecimal offset, @Nullable Integer scale, double expected) {
		// GIVEN
		setNumbers(givenControl("setpoint/1", ControlType.Analog), multiplier, offset, scale);
		final OutstationService service = startService();

		// WHEN
		publishDatum(service, "setpoint/1", value);

		// THEN
		then(database).should().update(analogOutputCaptor.capture(), eq(0), any());
		and.then(analogOutputCaptor.getValue().value)
				.as("Value multiplied, then offset added, then rounded").isEqualTo(expected);
		then(userEventAppenderBiz).should().addEvent(any(), eventCaptor.capture());
		and.then(eventCaptor.getValue().getData()).as("User event has the value the client reads")
				.contains("\"value\":"
						+ BigDecimal.valueOf(expected).stripTrailingZeros().toPlainString());
	}

	/** The value of a control can be text, such as a status property. */
	@Test
	public void readAnalogControl_text() {
		// GIVEN
		setNumbers(givenControl("setpoint/1", ControlType.Analog), new BigDecimal("0.1"),
				new BigDecimal("100"), null);
		final OutstationService service = startService();

		// WHEN
		publishDatum(service, "setpoint/1", "500");

		// THEN
		then(database).should().update(analogOutputCaptor.capture(), eq(0), any());
		and.then(analogOutputCaptor.getValue().value).as("Number of the text converted")
				.isEqualTo(150.0);
	}

	@Test
	public void readAnalogControl_notNumber() {
		// GIVEN
		setNumbers(givenControl("setpoint/1", ControlType.Analog), new BigDecimal("0.1"), null, null);
		final OutstationService service = startService();

		// WHEN
		publishDatum(service, "setpoint/1", "off");

		// THEN
		then(database).shouldHaveNoInteractions();
	}

	@ParameterizedTest
	@CsvSource({ "1,,true", "0,,false", "1,-1,false", "true,-1,true" })
	public void readBinaryControl_numbers(String value, @Nullable BigDecimal offset, boolean expected) {
		// GIVEN
		setNumbers(givenControl("switch/1", ControlType.Binary), null, offset, null);
		final OutstationService service = startService();

		// WHEN
		publishDatum(service, "switch/1", "true".equals(value) ? Boolean.TRUE : Integer.valueOf(value));

		// THEN
		then(database).should().update(binaryOutputCaptor.capture(), eq(0), any());
		and.then(binaryOutputCaptor.getValue().value).as("Only numbers are converted")
				.isEqualTo(expected);
	}

	@ParameterizedTest
	@CsvSource({
			// value, multiplier, offset, scale, expected
			"50,0.1,,,500", "150,0.1,100,,500", "600,,100,,500", "-2.5,0.5,,,-5",
			"51.5,0.1,0.25,1,512.5", "10,3,,,3.333333333333333", "42,1,0,,42", "0,0.001,,,0",
			"50000,0.01,,,5000000" })
	public void operateAnalog_numbers(double value, @Nullable BigDecimal multiplier,
			@Nullable BigDecimal offset, @Nullable Integer scale, String expected) {
		// GIVEN
		setNumbers(givenControl("setpoint/1", ControlType.Analog), multiplier, offset, scale);
		givenInstructionsQueued();
		startService();

		// WHEN
		final CommandStatus result = operateAnalog(value);

		// THEN
		and.then(result).as("Operation accepted").isEqualTo(CommandStatus.SUCCESS);
		thenControlOperated("setpoint/1", expected);
	}

	/** A 32-bit float must not add digits that the client did not send. */
	@Test
	public void operateAnalog_float() {
		// GIVEN
		setNumbers(givenControl("setpoint/1", ControlType.Analog), new BigDecimal("0.1"), null, null);
		givenInstructionsQueued();
		startService();

		// WHEN
		commandHandlerCaptor.getValue().operate(new AnalogOutputFloat32(42.1f, CommandStatus.SUCCESS), 0,
				database, OperateType.DirectOperate);

		// THEN
		thenControlOperated("setpoint/1", "421");
	}

	@ParameterizedTest
	@CsvSource({ "50,0", "NaN,0.1", "Infinity,0.1" })
	public void operateAnalog_notConvertible(double value, BigDecimal multiplier) {
		// GIVEN
		setNumbers(givenControl("setpoint/1", ControlType.Analog), multiplier, null, null);
		startService();

		// WHEN
		final CommandStatus result = operateAnalog(value);

		// THEN
		and.then(result).as("Operation refused").isEqualTo(CommandStatus.OUT_OF_RANGE);
		then(instructorBiz).shouldHaveNoInteractions();
		then(userEventAppenderBiz).should(atLeastOnce()).addEvent(any(), eventCaptor.capture());
		// @formatter:off
		and.then(eventCaptor.getValue())
			.as("User event tells that the value cannot be converted")
			.satisfies(event -> {
				and.then(event.getMessage()).contains("cannot be converted");
				and.then(event.getTags()).contains(Dnp3UserEvents.ERROR_TAG);
			})
			;
		// @formatter:on
	}

	/** An operation on a binary control has no number to convert. */
	@Test
	public void operateBinary_numbers() {
		// GIVEN
		setNumbers(givenControl("switch/1", ControlType.Binary), BigDecimal.ZERO, BigDecimal.ONE, 1);
		givenInstructionsQueued();
		startService();

		// WHEN
		final CommandStatus result = operate(ControlType.Binary, 0);

		// THEN
		and.then(result).as("Operation accepted").isEqualTo(CommandStatus.SUCCESS);
		thenControlOperated("switch/1", "true");
	}

	/** Writing the value that was read does not change the control. */
	@ParameterizedTest
	@CsvSource({ "500,0.1,", "512.5,0.1,100", "-7,0.25,-3", "20,,5", "1234567,0.001,0.5" })
	public void operateAnalog_valueThatWasRead(String value, @Nullable BigDecimal multiplier,
			@Nullable BigDecimal offset) {
		// GIVEN
		setNumbers(givenControl("setpoint/1", ControlType.Analog), multiplier, offset, null);
		givenInstructionsQueued();
		final OutstationService service = startService();
		publishDatum(service, "setpoint/1", new BigDecimal(value));
		then(database).should().update(analogOutputCaptor.capture(), eq(0), any());

		// WHEN
		operateAnalog(analogOutputCaptor.getValue().value);

		// THEN
		thenControlOperated("setpoint/1", value);
	}

}
