/* ==================================================================
 * ConnectorStatusDatumPublisher_EvseTests.java - 1/01/2027 9:44:18 am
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

package net.solarnetwork.central.ocpp.service.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointConnectorDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointDao;
import net.solarnetwork.central.ocpp.dao.CentralChargeSessionDao;
import net.solarnetwork.central.ocpp.dao.ChargePointSettingsDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;
import net.solarnetwork.central.ocpp.domain.CentralChargeSession;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.ocpp.service.ConnectorStatusDatumPublisher;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;
import net.solarnetwork.ocpp.domain.ChargePointInfo;
import net.solarnetwork.ocpp.domain.ChargePointStatus;
import net.solarnetwork.ocpp.domain.StatusNotification;

/**
 * Test cases for the {@link ConnectorStatusDatumPublisher} class with OCPP 2
 * EVSEs.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("static-access")
public class ConnectorStatusDatumPublisher_EvseTests {

	@Mock
	private CentralChargePointDao chargePointDao;

	@Mock
	private ChargePointSettingsDao chargePointSettingsDao;

	@Mock
	private CentralChargePointConnectorDao chargePointConnectorDao;

	@Mock
	private CentralChargeSessionDao chargeSessionDao;

	@Mock
	private DatumEntityDao datumDao;

	@InjectMocks
	private ConnectorStatusDatumPublisher publisher;

	@Captor
	private ArgumentCaptor<GeneralNodeDatum> datumCaptor;

	@Test
	public void publishDatum() {
		// GIVEN
		final Long userId = randomLong();
		final CentralChargePoint cp = new CentralChargePoint(randomLong(), userId, randomLong(),
				Instant.now(), new ChargePointInfo(randomString(), "SolarNetwork", "SolarNode"));
		final StatusNotification info = StatusNotification.builder().withEvseId(2).withConnectorId(1)
				.withStatus(ChargePointStatus.Charging).withTimestamp(Instant.now()).build();

		final var settings = new ChargePointSettings(cp.getId(), userId, Instant.now());
		settings.setPublishToSolarFlux(false);
		settings.setSourceIdTemplate("/cp/{evseId}/{connectorId}");
		given(chargePointSettingsDao.resolveSettings(userId, cp.getId())).willReturn(settings);

		final var connector = new CentralChargePointConnector(
				new ChargePointConnectorKey(cp.getId(), 2, 1), userId);
		connector.setInfo(info);
		given(chargePointConnectorDao.get(userId, connector.getId())).willReturn(connector);

		final var session = new CentralChargeSession(UUID.randomUUID(),
				info.getTimestamp().minusSeconds(60), "foo", cp.getId(), 2, 1, "123");
		given(chargeSessionDao.getIncompleteChargeSessionForConnector(cp.getId(), 2, 1))
				.willReturn(session);

		// WHEN
		publisher.processStatusNotification(cp, info);

		// THEN
		then(datumDao).should().store(datumCaptor.capture());
		// @formatter:off
		and.then(datumCaptor.getValue())
			.as("Source ID has the EVSE of the status")
			.returns("/cp/2/1/status", from(GeneralNodeDatum::getSourceId))
			.as("Session of the same EVSE")
			.returns(session.getId().toString(),
					from(d -> d.getSamples().getStatusSampleString("sessionId")))
			;
		// @formatter:on
	}

}
