/* ==================================================================
 * EndpointConfigurationInputTests.java - 30/12/2026 6:20:00 pm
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

package net.solarnetwork.central.user.inin.domain.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.inin.domain.EndpointConfiguration;
import net.solarnetwork.central.user.inin.domain.EndpointConfigurationInput;
import net.solarnetwork.codec.jackson.JsonUtils;

/**
 * Test cases for the {@link EndpointConfigurationInput} class.
 *
 * @author matt
 * @version 1.0
 */
public class EndpointConfigurationInputTests {

	private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

	private static EndpointConfigurationInput inputWithTypes(@Nullable String type) {
		final EndpointConfigurationInput input = new EndpointConfigurationInput();
		input.setName(randomString());
		input.setRequestTransformId(randomLong());
		input.setResponseTransformId(randomLong());
		input.setRequestContentType(type);
		input.setResponseContentType(type);
		return input;
	}

	@Test
	public void nodeIds_order() {
		// GIVEN
		final String json = """
				{"nodeIds":[102,3,101,20,3]}""";

		// WHEN
		final EndpointConfigurationInput input = JsonUtils.getObjectFromJSON(json,
				EndpointConfigurationInput.class);

		// THEN
		// @formatter:off
		then(input.getNodeIds())
			.as("Order of JSON kept, as preview results rely on that")
			.containsExactly(102L, 3L, 101L, 20L)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void contentTypes_none(@Nullable String type) {
		// GIVEN
		final EndpointConfigurationInput input = inputWithTypes(type);

		// WHEN
		final EndpointConfiguration result = input
				.toEntity(new UserUuidPK(randomLong(), UUID.randomUUID()), Instant.now());

		// THEN
		// @formatter:off
		then(VALIDATOR.validate(input))
			.as("Valid")
			.isEmpty()
			;
		then(result)
			.as("No request content type")
			.returns(null, from(EndpointConfiguration::getRequestContentType))
			.as("No response content type")
			.returns(null, from(EndpointConfiguration::getResponseContentType))
			;
		// @formatter:on
	}

	@Test
	public void contentTypes() {
		// GIVEN
		final EndpointConfigurationInput input = inputWithTypes("text/plain;charset=UTF-8");

		// WHEN
		final EndpointConfiguration result = input
				.toEntity(new UserUuidPK(randomLong(), UUID.randomUUID()), Instant.now());

		// THEN
		// @formatter:off
		then(VALIDATOR.validate(input))
			.as("Valid")
			.isEmpty()
			;
		then(result)
			.as("Request content type from input")
			.returns("text/plain;charset=UTF-8", from(EndpointConfiguration::getRequestContentType))
			.as("Response content type from input")
			.returns("text/plain;charset=UTF-8", from(EndpointConfiguration::getResponseContentType))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "json", "*/*" })
	public void contentTypes_notValid(String type) {
		// @formatter:off
		then(VALIDATOR.validate(inputWithTypes(type)))
			.as("Both content types refused")
			.extracting(ConstraintViolation::getPropertyPath)
			.extracting(Object::toString)
			.containsExactlyInAnyOrder("requestContentType", "responseContentType")
			;
		// @formatter:on
	}

}
