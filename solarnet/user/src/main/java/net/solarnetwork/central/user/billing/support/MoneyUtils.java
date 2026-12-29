/* ==================================================================
 * MoneyUtils.java - 28/08/2017 5:27:14 PM
 *
 * Copyright 2017 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.billing.support;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

/**
 * Utilities for helping with monetary amounts.
 *
 * @author matt
 * @version 1.1
 */
public final class MoneyUtils {

	/**
	 * The number of decimals to use for a currency that does not define any.
	 */
	private static final int DEFAULT_FRACTION_DIGITS = 2;

	private MoneyUtils() {
		// don't construct me
	}

	/**
	 * Format a value as a monetary amount, using a currency symbol style.
	 *
	 * <p>
	 * The amount has the decimals of its currency, regardless of the locale. It
	 * has the separators of the locale, but always the digits {@code 0} to
	 * {@code 9} and an ASCII minus sign, because the standard PDF fonts that
	 * invoices are rendered with do not have any others.
	 * </p>
	 *
	 * @param locale
	 *        the desired locale of the format
	 * @param currencyCode
	 *        the currency code
	 * @param value
	 *        the value to format
	 * @return the formatted value
	 * @throws IllegalArgumentException
	 *         if {@code currencyCode} is not a supported ISO 4217 code
	 */
	public static String formattedMoneyAmountFormatWithSymbolCurrencyStyle(Locale locale,
			String currencyCode, BigDecimal value) {
		final Currency currency = Currency.getInstance(currencyCode);
		final int fractionDigits = (currency.getDefaultFractionDigits() < 0 ? DEFAULT_FRACTION_DIGITS
				: currency.getDefaultFractionDigits());

		final NumberFormat format = NumberFormat.getCurrencyInstance(new Locale.Builder()
				.setLanguageTag(locale.toLanguageTag()).setUnicodeLocaleKeyword("nu", "latn").build());

		// the currency of the locale's country is the default, which can have other decimals
		format.setCurrency(currency);
		format.setMinimumFractionDigits(fractionDigits);
		format.setMaximumFractionDigits(fractionDigits);

		if ( format instanceof DecimalFormat f ) {
			final DecimalFormatSymbols symbols = f.getDecimalFormatSymbols();
			symbols.setMinusSign('-');
			f.setDecimalFormatSymbols(symbols);
		}
		return format.format(value);
	}

}
