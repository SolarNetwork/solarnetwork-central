/* ==================================================================
 * OcppController_EvseTests.java - 1/01/2027 10:11:55 am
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

package net.solarnetwork.central.ocpp.v16.service.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.ocpp.v16.jakarta.json.BaseActionPayloadDecoder.defaultObjectMapper;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.instructor.dao.NodeInstructionDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointConnectorDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.v16.service.OcppController;
import net.solarnetwork.central.test.CallingThreadExecutorService;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.ocpp.domain.ActionMessage;
import net.solarnetwork.ocpp.domain.ChargePointConnector;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;
import net.solarnetwork.ocpp.domain.ChargePointInfo;
import net.solarnetwork.ocpp.service.ActionMessageResultHandler;
import net.solarnetwork.ocpp.service.ChargePointBroker;
import net.solarnetwork.ocpp.service.ChargePointRouter;
import net.solarnetwork.ocpp.v16.jakarta.ConfigurationKey;
import ocpp.v16.jakarta.cp.GetConfigurationResponse;
import ocpp.v16.jakarta.cp.KeyValue;

/**
 * Test cases for the {@link OcppController} class with a charger that has
 * connectors of OCPP 2 EVSEs, for example because it used OCPP 2 before.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("static-access")
public class OcppController_EvseTests {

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
	private ChargePointBroker chargePointBroker;

	@Captor
	private ArgumentCaptor<ChargePointConnector> connectorCaptor;

	@Test
	public void registerChargePoint() {
		// GIVEN
		final CentralChargePoint cp = new CentralChargePoint(randomLong(), randomLong(), randomLong(),
				Instant.now(), new ChargePointInfo(randomString()));
		given(chargePointDao.getForIdentity(cp.chargePointIdentity())).willReturn(cp);
		given(chargePointDao.get(cp.getId())).willReturn(cp);

		// the charger has 2 connectors
		final var configuration = new GetConfigurationResponse();
		final var connectorCount = new KeyValue();
		connectorCount.setKey(ConfigurationKey.NumberOfConnectors.getName());
		connectorCount.setValue("2");
		configuration.getConfigurationKey().add(connectorCount);
		given(chargePointRouter.brokerForChargePoint(cp.chargePointIdentity()))
				.willReturn(chargePointBroker);
		given(chargePointBroker.sendMessageToChargePoint(any(), any())).willAnswer(invocation -> {
			final ActionMessage<Object> message = invocation.getArgument(0);
			final ActionMessageResultHandler<Object, Object> handler = invocation.getArgument(1);
			return handler.handleActionMessageResult(message, configuration, null);
		});

		// connector 1 is saved already, along with connectors of 2 EVSEs, one with a high ID
		given(chargePointConnectorDao.findByChargePointId(cp.getId())).willReturn(List.of(
				new ChargePointConnector(new ChargePointConnectorKey(cp.getId(), 0, 1), Instant.now()),
				new ChargePointConnector(new ChargePointConnectorKey(cp.getId(), 1, 1), Instant.now()),
				new ChargePointConnector(new ChargePointConnectorKey(cp.getId(), 2, 1), Instant.now()),
				new ChargePointConnector(new ChargePointConnectorKey(cp.getId(), 2, 3), Instant.now())));

		final var controller = new OcppController(new CallingThreadExecutorService(), chargePointRouter,
				userNodeDao, instructionDao, chargePointDao, chargePointConnectorDao,
				defaultObjectMapper());

		// WHEN
		controller.registerChargePoint(cp.chargePointIdentity(), cp.getInfo());

		// THEN
		then(chargePointConnectorDao).should().save(connectorCaptor.capture());
		// @formatter:off
		and.then(connectorCaptor.getValue().getId())
			.as("Missing connector 2 created, without an EVSE")
			.isEqualTo(new ChargePointConnectorKey(cp.getId(), 0, 2))
			;
		// @formatter:on
		then(chargePointConnectorDao).should(never()).delete(any(ChargePointConnector.class));
	}

}
