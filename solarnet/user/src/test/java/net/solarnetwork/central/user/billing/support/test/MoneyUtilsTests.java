/* ==================================================================
 * MoneyUtilsTests.java - 30/12/2026 1:15:22 PM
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

package net.solarnetwork.central.user.billing.support.test;

import static net.solarnetwork.central.user.billing.support.MoneyUtils.formattedMoneyAmountFormatWithSymbolCurrencyStyle;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.user.billing.support.MoneyUtils;

/**
 * Test cases for the {@link MoneyUtils} class.
 *
 * @author matt
 * @version 1.0
 */
public class MoneyUtilsTests {

	/**
	 * Format an amount, with plain spaces and without the invisible text
	 * direction marks.
	 */
	private static String format(Locale locale, String currencyCode, String amount) {
		return formattedMoneyAmountFormatWithSymbolCurrencyStyle(locale, currencyCode,
				new BigDecimal(amount)).replaceAll("[\\u00a0\\u202f]", " ")
						.replaceAll("[\\u200e\\u200f\\u061c]", "");
	}

	private static String digits(String s) {
		return s.replaceAll("[^0-9]", "");
	}

	@ParameterizedTest
	// @formatter:off
	@CsvSource(delimiter = '|', textBlock = """
			en-NZ      | NZD | $1,234.56
			en-US      | NZD | NZ$1,234.56
			en-US      | USD | $1,234.56
			de-DE      | NZD | 1.234,56 NZ$
			fr-FR      | NZD | 1 234,56 $NZ
			ja         | NZD | NZ$1,234.56
			ja-JP      | NZD | NZ$1,234.56
			ko-KR      | NZD | NZ$1,234.56
			es-CL      | NZD | NZD1.234,56
			vi-VN      | NZD | 1.234,56 NZ$
			fr-NC      | NZD | 1 234,56 $NZ
			fr-TN      | NZD | 1 234,56 $NZ
			ar-EG      | NZD | 1,234.56 NZ$
			ar-KW      | NZD | 1,234.56 NZ$
			fa         | NZD | $NZ 1,234.56
			as         | NZD | NZ$ 1,234.56
			zh-Hant-TW | NZD | NZ$1,234.56
			""")
	// @formatter:on
	public void format_inLanguage(String languageTag, String currencyCode, String expected) {
		// WHEN
		final String result = format(Locale.forLanguageTag(languageTag), currencyCode, "1234.56");

		// THEN
		// @formatter:off
		then(result)
			.as("Amount in the format of the language, with the decimals of the currency")
			.isEqualTo(expected)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "0.05", "12.5", "1234.56", "1234567.89", "-12.50", "2.345", "2.355",
			"2.3451", "0.000009" })
	public void format_allLanguages(String amount) {
		// GIVEN
		final String expected = new BigDecimal(amount).abs().setScale(2, RoundingMode.HALF_EVEN)
				.toPlainString().replace(".", "");
		final List<Locale> locales = Arrays.asList(Locale.getAvailableLocales());

		// WHEN
		// @formatter:off
		SoftAssertions.assertSoftly(softly -> {
			for ( Locale locale : locales ) {
				final String result = format(locale, "NZD", amount);

				// THEN
				softly.assertThat(digits(result))
					.as("Exact amount in %s, with digits that PDF invoices can show: %s",
							locale.toLanguageTag(), result)
					.isEqualTo(expected)
					;
				softly.assertThat(result.codePoints().filter(Character::isDigit).count())
					.as("No other digits in %s: %s", locale.toLanguageTag(), result)
					.isEqualTo(expected.length())
					;
				softly.assertThat(result.contains("-"))
					.as("Only negative amount has a minus sign, which PDF invoices can show, in %s: %s",
							locale.toLanguageTag(), result)
					.isEqualTo(amount.startsWith("-"))
					;
			}
		});
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "en-NZ,-$12.50", "en-US,-NZ$12.50", "sv-SE,-12@50 NZD", "fa,-$NZ 12.50" })
	public void format_negative(String languageTag, String expected) {
		// WHEN
		final String result = format(Locale.forLanguageTag(languageTag), "NZD", "-12.5");

		// THEN
		// @formatter:off
		then(result)
			.as("Negative amount has a plain minus sign where the language has it")
			.isEqualTo(expected.replace('@', ','))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "JPY,1235", "KWD,1234560", "XXX,123456" })
	public void format_decimalsOfCurrency(String currencyCode, String expectedDigits) {
		// WHEN
		final String result = format(Locale.GERMANY, currencyCode, "1234.56");

		// THEN
		// @formatter:off
		then(digits(result))
			.as("Decimals of the currency used, or 2 if it does not define any")
			.isEqualTo(expectedDigits)
			;
		// @formatter:on
	}

	@Test
	public void format_unknownCurrency() {
		// @formatter:off
		thenIllegalArgumentException()
			.as("Currency code that does not exist is refused")
			.isThrownBy(() -> format(Locale.US, "FOO", "1"))
			;
		// @formatter:on
	}

	@Test
	public void format_malformedLocale() {
		// WHEN
		final String result = format(Locale.of("en", "not a country"), "NZD", "12.5");

		// THEN
		// @formatter:off
		then(result)
			.as("Valid part of the locale used")
			.isEqualTo("NZ$12.50")
			;
		// @formatter:on
	}

}
