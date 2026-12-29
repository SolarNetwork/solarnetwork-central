/* ==================================================================
 * LocalizedInvoice_LanguageTests.java - 30/12/2026 3:05:47 PM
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

import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.BDDMockito.given;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.user.billing.domain.Invoice;
import net.solarnetwork.central.user.billing.domain.InvoiceItem;
import net.solarnetwork.central.user.billing.domain.InvoiceItemUsageRecord;
import net.solarnetwork.central.user.billing.domain.NamedCost;
import net.solarnetwork.central.user.billing.support.LocalizedInvoice;
import net.solarnetwork.central.user.billing.support.LocalizedInvoiceItem;
import net.solarnetwork.central.user.billing.support.LocalizedInvoiceItemUsageRecord;
import net.solarnetwork.central.user.billing.support.LocalizedNamedCost;

/**
 * Test cases for the dates and quantities of localized invoices.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class LocalizedInvoice_LanguageTests {

	@Mock
	private Invoice invoice;

	@Mock
	private InvoiceItem item;

	@Mock
	private InvoiceItemUsageRecord usage;

	@Mock
	private NamedCost cost;

	private void givenInvoiceDates() {
		given(invoice.getTimeZoneId()).willReturn("Pacific/Auckland");
		given(invoice.getCreated()).willReturn(Instant.parse("2026-10-31T12:00:00Z"));
		given(invoice.getInvoiceMonth()).willReturn(YearMonth.of(2026, 9));
	}

	@Test
	public void dates() {
		// GIVEN
		givenInvoiceDates();

		// WHEN
		final var result = new LocalizedInvoice(invoice, Locale.JAPAN);

		// THEN
		// @formatter:off
		then(result.getLocalizedDate())
			.as("Date in the language, in the time zone of the invoice")
			.isEqualTo("2026年11月1日")
			;
		then(result.getLocalizedInvoiceDateRange())
			.as("Month in the language")
			.isEqualTo("9月 2026")
			;
		// @formatter:on
	}

	@Test
	public void dates_filterPassed() {
		// GIVEN
		givenInvoiceDates();

		// WHEN
		final var result = new LocalizedInvoice(invoice, Locale.JAPAN, _ -> true);

		// THEN
		// @formatter:off
		then(result.getLocalizedDate())
			.as("Date in the language")
			.isEqualTo("2026年11月1日")
			;
		then(result.getLocalizedInvoiceDateRange())
			.as("Month in the language")
			.isEqualTo("9月 2026")
			;
		// @formatter:on
	}

	@Test
	public void dates_filterNotPassed() {
		// GIVEN
		givenInvoiceDates();

		// WHEN
		final var result = new LocalizedInvoice(invoice, Locale.JAPAN, s -> !s.contains("月"));

		// THEN
		// @formatter:off
		then(result.getLocalizedDate())
			.as("Date with numbers only, in the time zone of the invoice")
			.isEqualTo("2026-11-01")
			;
		then(result.getLocalizedInvoiceDateRange())
			.as("Month with numbers only")
			.isEqualTo("2026-09")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { "en-NZ|1,234,567", "de-DE|1.234.567", "ja-JP|1,234,567",
			"ar-EG|1,234,567", "fa-IR|1,234,567", "mr-IN|1,234,567" })
	public void quantities(String languageTag, String expected) {
		// GIVEN
		final Locale locale = Locale.forLanguageTag(languageTag);
		given(usage.getAmount()).willReturn(new BigDecimal("1234567"));
		given(item.getTotalUsageAmount()).willReturn(new BigDecimal("1234567"));
		given(cost.getQuantity()).willReturn(new BigInteger("1234567"));

		// WHEN
		final List<String> result = List.of(
				new LocalizedInvoiceItemUsageRecord(usage, locale, null, "NZD").getLocalizedAmount(),
				new LocalizedInvoiceItem(item, locale).getLocalizedTotalUsageAmount(),
				new LocalizedNamedCost(cost, locale, "Tier", "NZD").getLocalizedQuantity());

		// THEN
		// @formatter:off
		then(result)
			.as("Quantities in the format of the language, with the same digits as the amounts")
			.containsOnly(expected)
			;
		// @formatter:on
	}

}
