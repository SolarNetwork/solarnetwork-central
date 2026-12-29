/* ==================================================================
 * SecretInputErrorTests.java - 30/12/2026 6:12:44 PM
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

package net.solarnetwork.central.user.domain.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import net.solarnetwork.central.support.ExceptionUtils;
import net.solarnetwork.central.user.account.domain.SnAccountLinkInput;
import net.solarnetwork.central.user.domain.UserKeyPairInput;
import net.solarnetwork.central.user.domain.UserSecretInput;
import net.solarnetwork.domain.Result;

/**
 * Test cases for the errors of inputs that have secrets.
 *
 * @author matt
 * @version 1.0
 */
public class SecretInputErrorTests {

	private static ValidatorFactory validatorFactory;

	@BeforeAll
	public static void setupValidation() {
		validatorFactory = Validation.buildDefaultValidatorFactory();
	}

	@AfterAll
	public static void teardownValidation() {
		validatorFactory.close();
	}

	/**
	 * Validate an input like a web request.
	 */
	private static Errors validateRequest(Object input) {
		final var errors = new BeanPropertyBindingResult(input, "input");
		new SpringValidatorAdapter(validatorFactory.getValidator()).validate(input, errors);
		return errors;
	}

	/**
	 * Validate an input like a service.
	 */
	private static Errors validateService(Object input) {
		final var validator = validatorFactory.getValidator();
		return ExceptionUtils
				.toBindingResult(new ConstraintViolationException(validator.validate(input)), validator);
	}

	private static List<List<String>> errorDetails(Errors errors) {
		final Result<Void> result = ExceptionUtils.generateErrorsResult(errors, "TEST", Locale.ENGLISH,
				new StaticMessageSource() {

					{
						setUseCodeAsDefaultMessage(true);
					}
				});
		return result.getErrors().stream()
				.map(e -> Arrays.asList(e.getLocation(), e.getCode(), e.getRejectedValue())).toList();
	}

	@Test
	public void keyPair() {
		// GIVEN
		final String longKey = "k".repeat(65);
		final var input = new UserKeyPairInput();
		input.setKey(longKey);
		input.setKeyPem("p".repeat(16385));
		input.setPassword("s".repeat(65));

		for ( Errors errors : List.of(validateRequest(input), validateService(input)) ) {
			// WHEN
			final var result = errorDetails(errors);

			// THEN
			// @formatter:off
			then(result)
				.as("Name shown, but not the private key or the password")
				.containsExactlyInAnyOrder(
						Arrays.asList("key", "Size", longKey),
						Arrays.asList("keyPem", "Size", null),
						Arrays.asList("password", "Size", null))
				;
			// @formatter:on
		}
	}

	@Test
	public void secret() {
		// GIVEN
		final var input = new UserSecretInput();
		input.setTopic(" ");
		input.setKey("k");
		input.setSecretValue("s".repeat(4097));

		// WHEN
		final var result = errorDetails(validateRequest(input));

		// THEN
		// @formatter:off
		then(result)
			.as("Topic shown, but not the secret")
			.containsExactlyInAnyOrder(
					Arrays.asList("topic", "NotBlank", " "),
					Arrays.asList("secret", "Size", null))
			;
		// @formatter:on
	}

	@Test
	public void accountLink() {
		// GIVEN
		final var input = new SnAccountLinkInput();
		input.setUsername(" ");
		input.setPassword("");

		for ( Errors errors : List.of(validateRequest(input), validateService(input)) ) {
			// WHEN
			final var result = errorDetails(errors);

			// THEN
			// @formatter:off
			then(result)
				.as("Username shown, but not the password")
				.containsExactlyInAnyOrder(
						Arrays.asList("username", "NotBlank", " "),
						Arrays.asList("password", "NotEmpty", null))
				;
			// @formatter:on
		}
	}

}
