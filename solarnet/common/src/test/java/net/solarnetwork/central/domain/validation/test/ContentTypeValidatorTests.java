/* ==================================================================
 * ContentTypeValidatorTests.java - 30/12/2026 6:10:00 pm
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

package net.solarnetwork.central.domain.validation.test;

import static org.assertj.core.api.BDDAssertions.then;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.domain.validation.ContentTypeValidator;

/**
 * Test cases for the {@link ContentTypeValidator} class.
 *
 * @author matt
 * @version 1.0
 */
public class ContentTypeValidatorTests {

	private final ContentTypeValidator validator = new ContentTypeValidator();

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void none(@Nullable String value) {
		// @formatter:off
		then(validator.isValid(value, null))
			.as("Null and blank are valid, to leave required values to other constraints")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "application/json", "text/xml", "application/vnd.foo+json",
			"text/plain;charset=UTF-8", "text/plain; charset=\"UTF-8\"" })
	public void valid(String value) {
		// @formatter:off
		then(validator.isValid(value, null))
			.as("Content type is valid")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "json", "application/", "/json", "application/json, text/xml",
			"text/plain;charset=nope", "a b/c" })
	public void notValid(String value) {
		// @formatter:off
		then(validator.isValid(value, null))
			.as("Other text is not valid")
			.isFalse()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "*/*", "text/*", "application/*+json" })
	public void wildcard(String value) {
		// @formatter:off
		then(validator.isValid(value, null))
			.as("Content can not have a wildcard type")
			.isFalse()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "text/plain;a=\"b\r\nFoo: bar\"", "text/plain;a=\"b\u0000\"" })
	public void controlCharacter(String value) {
		// @formatter:off
		then(validator.isValid(value, null))
			.as("Control characters are not valid in a header value")
			.isFalse()
			;
		// @formatter:on
	}

}
