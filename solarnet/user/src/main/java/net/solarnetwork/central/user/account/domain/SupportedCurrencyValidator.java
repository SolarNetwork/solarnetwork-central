/* ==================================================================
 * SupportedCurrencyValidator.java - 29/12/2026 10:27:41 PM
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

package net.solarnetwork.central.user.account.domain;

import javax.money.CurrencyUnit;
import org.jspecify.annotations.Nullable;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validate a currency is one of the {@link SupportedCurrency} currencies.
 *
 * @author matt
 * @version 1.0
 */
public class SupportedCurrencyValidator implements ConstraintValidator<ValidCurrency, CurrencyUnit> {

	@Override
	public boolean isValid(final @Nullable CurrencyUnit value,
			final ConstraintValidatorContext context) {
		if ( value == null ) {
			return true;
		}
		for ( SupportedCurrency currency : SupportedCurrency.values() ) {
			if ( currency.getCurrencyCode().equals(value.getCurrencyCode()) ) {
				return true;
			}
		}
		return false;
	}

}
