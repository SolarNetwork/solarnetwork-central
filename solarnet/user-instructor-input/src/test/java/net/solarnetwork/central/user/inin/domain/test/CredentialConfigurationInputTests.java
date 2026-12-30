/* ==================================================================
 * CredentialConfigurationInputTests.java - 30/12/2026 3:10:00 pm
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
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.inin.domain.CredentialConfiguration;
import net.solarnetwork.central.user.inin.domain.CredentialConfigurationInput;

/**
 * Test cases for the {@link CredentialConfigurationInput} class.
 *
 * @author matt
 * @version 1.0
 */
public class CredentialConfigurationInputTests {

	private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

	private static CredentialConfigurationInput inputWithExpires(@Nullable String expires) {
		final CredentialConfigurationInput input = new CredentialConfigurationInput();
		input.setUsername(randomString());
		input.setPassword(randomString());
		input.setExpires(expires);
		return input;
	}

	private static List<String> violations(CredentialConfigurationInput input) {
		return VALIDATOR.validate(input).stream().map(ConstraintViolation::getPropertyPath)
				.map(Object::toString).toList();
	}

	private static CredentialConfiguration toEntity(CredentialConfigurationInput input) {
		return input.toEntity(new UserLongCompositePK(randomLong(), randomLong()), Instant.now());
	}

	@ParameterizedTest
	@CsvSource({
	// @formatter:off
			"2027-12-31 10:30:00Z,          2027-12-31T10:30:00Z",
			"2027-12-31 10:30:00.123456Z,   2027-12-31T10:30:00.123456Z",
			"2027-12-31 10:30:00+13:00,     2027-12-30T21:30:00Z",
			"2027-12-31 10:30,              2027-12-31T10:30:00Z",
			"2027-12-31T10:30:00Z,          2027-12-31T10:30:00Z",
			"2027-12-31T10:30:00.123456Z,   2027-12-31T10:30:00.123456Z",
			"2027-12-31T10:30:00+13:00,     2027-12-30T21:30:00Z",
			"2027-12-31T10:30,              2027-12-31T10:30:00Z",
			"2027-12-31,                    2027-12-31T00:00:00Z",
	// @formatter:on
	})
	public void expires(String expires, Instant expected) {
		// GIVEN
		final CredentialConfigurationInput input = inputWithExpires(expires);

		// THEN
		// @formatter:off
		then(violations(input))
			.as("Date is valid")
			.isEmpty()
			;
		then(toEntity(input))
			.as("Date parsed, in the UTC zone if it does not have one")
			.returns(expected, from(CredentialConfiguration::getExpires))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void expires_none(@Nullable String expires) {
		// GIVEN
		final CredentialConfigurationInput input = inputWithExpires(expires);

		// THEN
		// @formatter:off
		then(violations(input))
			.as("No date is valid")
			.isEmpty()
			;
		then(toEntity(input))
			.as("Does not expire")
			.returns(null, from(CredentialConfiguration::getExpires))
			;
		// @formatter:on
	}

	@Test
	public void expires_notValid() {
		// GIVEN
		final CredentialConfigurationInput input = inputWithExpires("next year");

		// THEN
		// @formatter:off
		then(violations(input))
			.as("Text that is not a date refused")
			.containsExactly("expires")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = "")
	public void password_none(@Nullable String password) {
		// GIVEN
		final CredentialConfigurationInput input = inputWithExpires(null);
		input.setPassword(password);

		// THEN
		// @formatter:off
		then(violations(input))
			.as("No password is valid, as an update keeps the saved one")
			.isEmpty()
			;
		then(toEntity(input))
			.as("No password provided")
			.returns(null, from(CredentialConfiguration::getPassword))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { " ", "   ", "\t", " \n " })
	public void password_onlyWhitespace(String password) {
		// GIVEN
		final CredentialConfigurationInput input = inputWithExpires(null);
		input.setPassword(password);

		// THEN
		// @formatter:off
		then(violations(input))
			.as("Only white space refused")
			.containsExactly("password")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "a", " a ", "a b", "a\nb" })
	public void password(String password) {
		// GIVEN
		final CredentialConfigurationInput input = inputWithExpires(null);
		input.setPassword(password);

		// THEN
		// @formatter:off
		then(violations(input))
			.as("Password is valid")
			.isEmpty()
			;
		then(toEntity(input))
			.as("Password unchanged")
			.returns(password, from(CredentialConfiguration::getPassword))
			;
		// @formatter:on
	}

}
