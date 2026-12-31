/* ==================================================================
 * ConnectorKeyExtractorTests.java - 1/01/2027 9:58:03 am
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

import static org.assertj.core.api.BDDAssertions.then;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import net.solarnetwork.central.ocpp.v201.service.ConnectorKeyExtractor;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;
import ocpp.v201.EVSE;
import ocpp.v201.HeartbeatRequest;
import ocpp.v201.MeterValuesRequest;
import ocpp.v201.StatusNotificationRequest;
import ocpp.v201.TransactionEventRequest;

/**
 * Test cases for the {@link ConnectorKeyExtractor} class.
 *
 * @author matt
 * @version 1.0
 */
public class ConnectorKeyExtractorTests {

	private static Stream<Arguments> messages() {
		final var meterValues = new MeterValuesRequest();
		meterValues.setEvseId(2);

		final var status = new StatusNotificationRequest();
		status.setEvseId(2);
		status.setConnectorId(1);

		final var transaction = new TransactionEventRequest();
		final var evse = new EVSE();
		evse.setId(2);
		evse.setConnectorId(1);
		transaction.setEvse(evse);

		final var evseOnly = new TransactionEventRequest();
		evseOnly.setEvse(new EVSE());
		evseOnly.getEvse().setId(2);

		// @formatter:off
		return Stream.of(
				Arguments.of(meterValues, new ChargePointConnectorKey(0, 2, 0)),
				Arguments.of(status, new ChargePointConnectorKey(0, 2, 1)),
				Arguments.of(transaction, new ChargePointConnectorKey(0, 2, 1)),
				Arguments.of(evseOnly, new ChargePointConnectorKey(0, 2, 0)),
				Arguments.of(new TransactionEventRequest(), null),
				Arguments.of(new HeartbeatRequest(), null),
				Arguments.of(null, null));
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("messages")
	public void extract(@Nullable Object message, @Nullable ChargePointConnectorKey expected) {
		// @formatter:off
		then(new ConnectorKeyExtractor().apply(message))
			.as("EVSE and connector of the message")
			.isEqualTo(expected)
			;
		// @formatter:on
	}

}
