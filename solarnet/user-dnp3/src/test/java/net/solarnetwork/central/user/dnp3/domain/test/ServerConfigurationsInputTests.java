/* ==================================================================
 * ServerConfigurationsInputTests.java - 23/12/2026 7:30:00 am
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

package net.solarnetwork.central.user.dnp3.domain.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomSourceId;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import net.solarnetwork.central.dnp3.domain.ControlType;
import net.solarnetwork.central.dnp3.domain.MeasurementType;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurationsInput;
import net.solarnetwork.central.user.dnp3.domain.ServerControlConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerMeasurementConfigurationInput;

/**
 * Test cases for the {@link ServerConfigurationsInput} class.
 *
 * @author matt
 * @version 1.1
 */
public class ServerConfigurationsInputTests {

	private ValidatorFactory validatorFactory;
	private Validator validator;

	@BeforeEach
	public void setup() {
		validatorFactory = Validation.buildDefaultValidatorFactory();
		validator = validatorFactory.getValidator();
	}

	@AfterEach
	public void teardown() {
		validatorFactory.close();
	}

	private static ServerMeasurementConfigurationInput measurement(String sourceId) {
		var input = new ServerMeasurementConfigurationInput();
		input.setNodeId(randomLong());
		input.setSourceId(sourceId);
		input.setProperty(randomString());
		input.setType(MeasurementType.AnalogInput);
		return input;
	}

	private static ServerControlConfigurationInput control(String sourceId) {
		var input = new ServerControlConfigurationInput();
		input.setNodeId(randomLong());
		input.setSourceId(sourceId);
		input.setType(ControlType.Analog);
		return input;
	}

	@Test
	public void validate_valid() {
		// GIVEN
		var input = new ServerConfigurationsInput(List.of(measurement(randomSourceId())),
				List.of(control(randomSourceId())));

		// WHEN
		var violations = validator.validate(input);

		// THEN
		then(violations).as("Valid configurations have no violations").isEmpty();
	}

	@Test
	public void validate_invalidElements() {
		// GIVEN
		var input = new ServerConfigurationsInput(
				List.of(measurement(randomSourceId()), measurement(" ")),
				List.of(control(" "), control(randomSourceId())));

		// WHEN
		var violations = validator.validate(input);

		// THEN
		// @formatter:off
		then(violations)
			.as("Configuration list elements are validated")
			.extracting(ConstraintViolation::getPropertyPath)
			.map(Object::toString)
			.containsExactlyInAnyOrder(
				"measurementConfigs[1].sourceId",
				"controlConfigs[0].controlId"
			)
			;
		// @formatter:on
	}

}
