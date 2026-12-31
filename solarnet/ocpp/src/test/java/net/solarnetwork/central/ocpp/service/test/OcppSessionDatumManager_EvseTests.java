/* ==================================================================
 * OcppSessionDatumManager_EvseTests.java - 1/01/2027 9:52:40 am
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
import static org.mockito.BDDMockito.willReturn;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.ocpp.dao.CentralChargePointDao;
import net.solarnetwork.central.ocpp.dao.CentralChargeSessionDao;
import net.solarnetwork.central.ocpp.dao.ChargePointSettingsDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.ocpp.service.OcppSessionDatumManager;
import net.solarnetwork.ocpp.domain.AuthorizationInfo;
import net.solarnetwork.ocpp.domain.AuthorizationStatus;
import net.solarnetwork.ocpp.domain.ChargePointInfo;
import net.solarnetwork.ocpp.domain.ChargeSession;
import net.solarnetwork.ocpp.domain.ChargeSessionStartInfo;
import net.solarnetwork.ocpp.service.AuthorizationService;

/**
 * Test cases for the {@link OcppSessionDatumManager} class with OCPP 2 EVSEs.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("static-access")
public class OcppSessionDatumManager_EvseTests {

	@Mock
	private AuthorizationService authService;

	@Mock
	private CentralChargePointDao chargePointDao;

	@Mock
	private CentralChargeSessionDao chargeSessionDao;

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private ChargePointSettingsDao chargePointSettingsDao;

	@Captor
	private ArgumentCaptor<ChargeSession> sessionCaptor;

	@Captor
	private ArgumentCaptor<GeneralNodeDatum> datumCaptor;

	private OcppSessionDatumManager manager;

	@BeforeEach
	public void setup() {
		willReturn(CentralChargePoint.class).given(chargePointDao).getObjectType();
		manager = new OcppSessionDatumManager(authService, chargePointDao, chargeSessionDao, datumDao,
				chargePointSettingsDao);
	}

	@Test
	public void startSession() {
		// GIVEN
		final Long userId = randomLong();
		final CentralChargePoint cp = new CentralChargePoint(randomLong(), userId, randomLong(),
				Instant.now(), new ChargePointInfo(randomString()));
		given(chargePointDao.getForIdentity(cp.chargePointIdentity())).willReturn(cp);

		final var settings = new ChargePointSettings(cp.getId(), userId, Instant.now());
		settings.setPublishToSolarFlux(false);
		settings.setSourceIdTemplate("/cp/{evseId}/{connectorId}");
		given(chargePointSettingsDao.resolveSettings(userId, cp.getId())).willReturn(settings);

		given(authService.authorize(cp.chargePointIdentity(), "foo"))
				.willReturn(new AuthorizationInfo("foo", AuthorizationStatus.Accepted));

		// return the session as saved
		final UUID sessionId = UUID.randomUUID();
		given(chargeSessionDao.save(sessionCaptor.capture())).willReturn(sessionId);
		given(chargeSessionDao.get(sessionId)).willAnswer(_ -> sessionCaptor.getValue());

		final ChargeSessionStartInfo info = ChargeSessionStartInfo.builder()
				.withChargePointId(cp.chargePointIdentity()).withAuthorizationId("foo").withEvseId(2)
				.withConnectorId(1).withTransactionId("123").withTimestampStart(Instant.now())
				.withMeterStart(1234L).build();

		// WHEN
		manager.startChargingSession(info);

		// THEN
		then(datumDao).should().store(datumCaptor.capture());
		// @formatter:off
		and.then(sessionCaptor.getValue())
			.as("Session saved for the EVSE")
			.returns(2, from(ChargeSession::getEvseId))
			.returns(1, from(ChargeSession::getConnectorId))
			;
		and.then(datumCaptor.getValue())
			.as("Source ID has the EVSE of the session")
			.returns("/cp/2/1", from(GeneralNodeDatum::getSourceId))
			;
		// @formatter:on
	}

}
