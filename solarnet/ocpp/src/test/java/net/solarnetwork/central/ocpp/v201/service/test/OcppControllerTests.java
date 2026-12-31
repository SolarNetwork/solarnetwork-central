/* ==================================================================
 * OcppControllerTests.java - 1/01/2027 8:22:14 am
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

package net.solarnetwork.central.ocpp.v201.service.test;

import static net.solarnetwork.central.ocpp.util.OcppInstructionUtils.OCPP_ACTION_PARAM;
import static net.solarnetwork.central.ocpp.util.OcppInstructionUtils.OCPP_CHARGER_IDENTIFIER_PARAM;
import static net.solarnetwork.central.ocpp.util.OcppInstructionUtils.OCPP_MESSAGE_PARAM;
import static net.solarnetwork.central.ocpp.util.OcppInstructionUtils.OCPP_V16_TOPIC;
import static net.solarnetwork.central.ocpp.util.OcppInstructionUtils.OCPP_V201_TOPIC;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.domain.SolarNode;
import net.solarnetwork.central.instructor.dao.NodeInstructionDao;
import net.solarnetwork.central.instructor.domain.NodeInstruction;
import net.solarnetwork.central.ocpp.dao.CentralChargePointConnectorDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.v201.service.OcppController;
import net.solarnetwork.central.test.CallingThreadExecutorService;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.central.user.domain.User;
import net.solarnetwork.central.user.domain.UserNode;
import net.solarnetwork.domain.InstructionStatus.InstructionState;
import net.solarnetwork.ocpp.domain.ActionMessage;
import net.solarnetwork.ocpp.service.ActionMessageProcessor;
import net.solarnetwork.ocpp.service.ChargePointRouter;
import net.solarnetwork.ocpp.v201.domain.Action;
import net.solarnetwork.ocpp.v201.util.ActionPayloadDecoder;
import net.solarnetwork.ocpp.v201.util.OcppUtils;
import tools.jackson.databind.JsonNode;

/**
 * Test cases for the {@link OcppController} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("static-access")
public class OcppControllerTests {

	/**
	 * The message to make a connector inoperative, which differs from OCPP 1.6.
	 */
	private static final String MESSAGE = """
			{"operationalStatus":"Inoperative","evse":{"id":2,"connectorId":1}}""";

	@Mock
	private ChargePointRouter chargePointRouter;

	@Mock
	private UserNodeDao userNodeDao;

	@Mock
	private NodeInstructionDao instructionDao;

	@Mock
	private CentralChargePointDao chargePointDao;

	@Mock
	private CentralChargePointConnectorDao chargePointConnectorDao;

	@Mock
	private ActionMessageProcessor<JsonNode, Void> instructionHandler;

	@Captor
	private ArgumentCaptor<ActionMessage<JsonNode>> messageCaptor;

	private final Long userId = randomLong();
	private final Long nodeId = randomLong();
	private final String chargerIdentifier = randomString();

	private OcppController controller;

	@BeforeEach
	public void setup() {
		controller = new OcppController(new CallingThreadExecutorService(), chargePointRouter,
				userNodeDao, instructionDao, chargePointDao, chargePointConnectorDao,
				OcppUtils.newObjectMapper());
		controller.setChargePointActionPayloadDecoder(
				new ActionPayloadDecoder(OcppUtils.ocppSchemaRegistry_v201()));
		controller.setInstructionHandler(instructionHandler);
	}

	private NodeInstruction instruction(String topic, String message) {
		final var result = new NodeInstruction(topic, Instant.now(), nodeId);
		result.getInstruction().addParameter(OCPP_CHARGER_IDENTIFIER_PARAM, chargerIdentifier);
		result.getInstruction().addParameter(OCPP_ACTION_PARAM, Action.ChangeAvailability.getName());
		result.getInstruction().addParameter(OCPP_MESSAGE_PARAM, message);
		return result;
	}

	private CentralChargePoint givenCharger() {
		final var result = new CentralChargePoint(userId, nodeId, Instant.now(), chargerIdentifier,
				"SolarNetwork", "SolarNode");
		given(userNodeDao.get(nodeId)).willReturn(
				new UserNode(new User(userId, "test@localhost"), new SolarNode(nodeId, randomLong())));
		given(chargePointDao.getForIdentifier(userId, chargerIdentifier)).willReturn(result);
		return result;
	}

	@Test
	public void handleInstruction() {
		// GIVEN
		final CentralChargePoint charger = givenCharger();
		final Long instructionId = randomLong();

		// WHEN
		final NodeInstruction result = controller
				.willQueueNodeInstruction(instruction(OCPP_V201_TOPIC, MESSAGE));
		result.setId(instructionId);
		controller.didQueueNodeInstruction(result, instructionId);

		// THEN
		then(instructionHandler).should().processActionMessage(messageCaptor.capture(), any());
		// @formatter:off
		and.then(result.getInstruction().getState())
			.as("Instruction received")
			.isEqualTo(InstructionState.Received)
			;
		and.then(messageCaptor.getValue())
			.as("OCPP 2 action passed to the handler")
			.returns(Action.ChangeAvailability, from(ActionMessage::getAction))
			.as("Message ID is the instruction ID")
			.returns(instructionId.toString(), from(ActionMessage::getMessageId))
			.as("Message is for the charger")
			.returns(charger.chargePointIdentity(), from(ActionMessage::getClientId))
			.as("Message content kept")
			.returns(OcppUtils.newObjectMapper().readTree(MESSAGE), from(ActionMessage::getMessage))
			;
		// @formatter:on
	}

	@Test
	public void handleInstruction_invalidMessage() {
		// GIVEN
		givenCharger();

		// WHEN
		final NodeInstruction result = controller.willQueueNodeInstruction(
				instruction(OCPP_V201_TOPIC, "{\"connectorId\":1,\"type\":\"Inoperative\"}"));
		controller.didQueueNodeInstruction(result, randomLong());

		// THEN
		// @formatter:off
		and.then(result.getInstruction().getState())
			.as("A message of OCPP 1.6 is declined")
			.isEqualTo(InstructionState.Declined)
			;
		// @formatter:on
		then(instructionHandler).shouldHaveNoInteractions();
	}

	/** The controller of OCPP 1.6 can be active at the same time. */
	@Test
	public void ignoreInstruction_v16() {
		// GIVEN
		final NodeInstruction instruction = instruction(OCPP_V16_TOPIC,
				"{\"connectorId\":1,\"type\":\"Inoperative\"}");

		// WHEN
		final NodeInstruction result = controller.willQueueNodeInstruction(instruction);
		controller.didQueueNodeInstruction(result, randomLong());

		// THEN
		// @formatter:off
		and.then(result)
			.as("Instruction for OCPP 1.6 left alone")
			.isSameAs(instruction)
			.returns(null, from(i -> i.getInstruction().getResultParameters()))
			;
		// @formatter:on
		then(userNodeDao).shouldHaveNoInteractions();
		then(chargePointDao).shouldHaveNoInteractions();
		then(instructionHandler).shouldHaveNoInteractions();
	}

}
