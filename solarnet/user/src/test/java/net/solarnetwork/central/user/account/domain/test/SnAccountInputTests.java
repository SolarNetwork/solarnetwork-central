/* ==================================================================
 * SnAccountInputTests.java - 29/12/2026 10:26:50 PM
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

package net.solarnetwork.central.user.account.domain.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.util.Set;
import javax.money.Monetary;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import net.solarnetwork.central.user.account.domain.SnAccountInput;
import net.solarnetwork.central.user.account.domain.SupportedCurrency;

/**
 * Test cases for the {@link SnAccountInput} class.
 *
 * @author matt
 * @version 1.0
 */
public class SnAccountInputTests {

	private static ValidatorFactory validatorFactory;

	@BeforeAll
	public static void setupValidation() {
		validatorFactory = Validation.buildDefaultValidatorFactory();
	}

	@AfterAll
	public static void teardownValidation() {
		validatorFactory.close();
	}

	private static Set<ConstraintViolation<SnAccountInput>> validateCurrency(String currencyCode) {
		final var input = new SnAccountInput();
		if ( currencyCode != null ) {
			input.setCurrency(Monetary.getCurrency(currencyCode));
		}
		return validatorFactory.getValidator().validateProperty(input, "currency");
	}

	@ParameterizedTest
	@EnumSource
	public void currency_supported(SupportedCurrency currency) {
		// WHEN
		final var result = validateCurrency(currency.getCurrencyCode());

		// THEN
		// @formatter:off
		then(result)
			.as("Supported currency is valid")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "JPY", "AUD", "XXX" })
	public void currency_unsupported(String currencyCode) {
		// WHEN
		final var result = validateCurrency(currencyCode);

		// THEN
		// @formatter:off
		then(result)
			.as("ISO currency that is not supported is refused")
			.hasSize(1)
			;
		// @formatter:on
	}

	@Test
	public void currency_missing() {
		// WHEN
		final var result = validateCurrency(null);

		// THEN
		// @formatter:off
		then(result)
			.as("Missing currency has only the error that it is required")
			.extracting(v -> v.getConstraintDescriptor().getAnnotation().annotationType()
					.getSimpleName())
			.containsExactly("NotNull")
			;
		// @formatter:on
	}

}
