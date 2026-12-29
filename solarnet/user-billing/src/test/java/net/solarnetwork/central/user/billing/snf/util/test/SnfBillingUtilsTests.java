/* ==================================================================
 * SnfBillingUtilsTests.java - 6/08/2020 9:06:20 AM
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.billing.snf.util.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import net.solarnetwork.central.user.billing.domain.Invoice;
import net.solarnetwork.central.user.billing.domain.InvoiceItem;
import net.solarnetwork.central.user.billing.snf.domain.AccountBalance;
import net.solarnetwork.central.user.billing.snf.domain.Address;
import net.solarnetwork.central.user.billing.snf.domain.InvoiceItemType;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoice;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem;
import net.solarnetwork.central.user.billing.snf.util.SnfBillingUtils;

/**
 * Test cases for the {@link SnfBillingUtils} class.
 *
 * @author matt
 * @version 1.1
 */
public class SnfBillingUtilsTests {

	@Test
	public void formatInvoiceId_null() {
		String res = SnfBillingUtils.invoiceNumForId(null);
		assertThat("Null input results in null output.", res, nullValue());
	}

	@Test
	public void formatInvoiceId_negative() {
		String res = SnfBillingUtils.invoiceNumForId(-1L);
		assertThat("Negative results in unsigned output.", res, equalTo("INV-3W5E11264SGSF"));
	}

	@Test
	public void formatInvoiceId_small() {
		String res = SnfBillingUtils.invoiceNumForId(1L);
		assertThat("Negative results in unsigned output.", res, equalTo("INV-1"));
	}

	@Test
	public void formatInvoiceId_large() {
		String res = SnfBillingUtils.invoiceNumForId(283749283L);
		assertThat("Negative results in unsigned output.", res, equalTo("INV-4OXQCJ"));
	}

	@Test
	public void parseInvoiceNum_null() {
		Long res = SnfBillingUtils.invoiceIdForNum(null);
		assertThat("Null input results in null output.", res, nullValue());
	}

	@Test
	public void parseInvoiceNum_empty() {
		Long res = SnfBillingUtils.invoiceIdForNum("");
		assertThat("Empty input results in null output.", res, nullValue());
	}

	@Test
	public void parseInvoiceNum_garbage() {
		Long res = SnfBillingUtils.invoiceIdForNum("Hello, world.");
		assertThat("Garbage input results in null output.", res, nullValue());
	}

	@Test
	public void parseInvoiceNum_missingId() {
		Long res = SnfBillingUtils.invoiceIdForNum("INV-");
		assertThat("Missing ID input results in null output.", res, nullValue());
	}

	@Test
	public void parseInvoiceNum_garbageId() {
		Long res = SnfBillingUtils.invoiceIdForNum("INV-!D)D(J");
		assertThat("Garbage ID input results in null output.", res, nullValue());
	}

	@Test
	public void parseInvoiceNum_lowerCase() {
		Long res = SnfBillingUtils.invoiceIdForNum("INV-abc123");
		assertThat("Lower case ID input results in null output.", res, equalTo(623698779L));
	}

	@Test
	public void parseInvoiceNum_lupperCase() {
		Long res = SnfBillingUtils.invoiceIdForNum("INV-ABC123");
		assertThat("Upper case ID input results in null output.", res, equalTo(623698779L));
	}

	@Test
	public void invoiceForSnfInvoice_remainingCredit() {
		// GIVEN
		final Long userId = 1L;
		final SnfInvoice invoice = new SnfInvoice(2L, userId, 3L, Instant.now(),
				LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1), "NZD");
		invoice.setAddress(new Address(userId, "Test", "test@localhost", "NZ", "Pacific/Auckland"));

		// metadata that can not be changed, as an invoice preview is shared
		final Map<String, Object> metadata = Map.of(SnfInvoiceItem.META_AVAILABLE_CREDIT, "1234.50");
		invoice.setItems(Set
				.of(SnfInvoiceItem.newItem(2L, InvoiceItemType.Credit, AccountBalance.ACCOUNT_CREDIT_KEY,
						BigDecimal.ONE, new BigDecimal("-5.00"), Instant.now(), metadata)));

		// WHEN
		final StaticMessageSource messages = new StaticMessageSource();
		messages.setUseCodeAsDefaultMessage(true);
		final Invoice english = SnfBillingUtils.invoiceForSnfInvoice(invoice, messages,
				Locale.forLanguageTag("en-NZ"));
		final Invoice german = SnfBillingUtils.invoiceForSnfInvoice(invoice, messages, Locale.GERMANY);

		// THEN
		// @formatter:off
		then(english.getInvoiceItems())
			.singleElement()
			.as("Remaining credit is given with its localized form")
			.returns(Map.of("availableCredit", "1234.50", "localizedAvailableCredit", "$1,234.50"),
					from(InvoiceItem::getMetadata))
			;
		then(german.getInvoiceItems())
			.singleElement()
			.as("Another language has a form of its own")
			.extracting(InvoiceItem::getMetadata, InstanceOfAssertFactories.map(String.class, Object.class))
			.containsEntry("availableCredit", "1234.50")
			.extractingByKey("localizedAvailableCredit", InstanceOfAssertFactories.STRING)
			.startsWith("1.234,50")
			;
		then(english.getInvoiceItems().getFirst().getMetadata())
			.as("First language not changed by the second one")
			.containsEntry("localizedAvailableCredit", "$1,234.50")
			;
		then(english.getRemainingCreditAmount())
			.as("Invoice has the remaining credit")
			.isEqualByComparingTo("1234.50")
			;
		// @formatter:on
	}

}
