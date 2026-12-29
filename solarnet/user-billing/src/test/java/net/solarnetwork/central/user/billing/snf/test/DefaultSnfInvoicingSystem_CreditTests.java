/* ==================================================================
 * DefaultSnfInvoicingSystem_CreditTests.java - 30/12/2026 8:40:00 am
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

package net.solarnetwork.central.user.billing.snf.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.user.billing.snf.domain.AccountBalance.ACCOUNT_CREDIT_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem.META_AVAILABLE_CREDIT;
import static net.solarnetwork.central.user.billing.snf.domain.SnfInvoicingOptions.defaultOptions;
import static net.solarnetwork.central.user.billing.snf.domain.SnfInvoicingOptions.dryRunOptions;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.dao.VersionedMessageDao;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.user.billing.snf.DefaultSnfInvoicingSystem;
import net.solarnetwork.central.user.billing.snf.dao.AccountDao;
import net.solarnetwork.central.user.billing.snf.dao.NodeUsageDao;
import net.solarnetwork.central.user.billing.snf.dao.SnfInvoiceDao;
import net.solarnetwork.central.user.billing.snf.dao.SnfInvoiceItemDao;
import net.solarnetwork.central.user.billing.snf.dao.SnfInvoiceNodeUsageDao;
import net.solarnetwork.central.user.billing.snf.dao.TaxCodeDao;
import net.solarnetwork.central.user.billing.snf.domain.Account;
import net.solarnetwork.central.user.billing.snf.domain.AccountBalance;
import net.solarnetwork.central.user.billing.snf.domain.Address;
import net.solarnetwork.central.user.billing.snf.domain.InvoiceItemType;
import net.solarnetwork.central.user.billing.snf.domain.NodeUsage;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoice;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoicingOptions;
import net.solarnetwork.dao.BasicFilterResults;

/**
 * Test cases for the {@link DefaultSnfInvoicingSystem} use of account credit.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DefaultSnfInvoicingSystem_CreditTests {

	private static final YearMonth MONTH = YearMonth.of(2026, 11);
	private static final LocalDate START_DATE = MONTH.atDay(1);
	private static final LocalDate END_DATE = MONTH.plusMonths(1).atDay(1);

	/** A cost with more decimals than an invoice item has. */
	private static final BigDecimal COST = new BigDecimal("74.264501055");

	/** The invoice item amount of {@link #COST}. */
	private static final BigDecimal AMOUNT = new BigDecimal("74.26");

	@Mock
	private AccountDao accountDao;

	@Mock
	private SnfInvoiceDao invoiceDao;

	@Mock
	private SnfInvoiceItemDao invoiceItemDao;

	@Mock
	private SnfInvoiceNodeUsageDao invoiceNodeUsageDao;

	@Mock
	private NodeUsageDao usageDao;

	@Mock
	private TaxCodeDao taxCodeDao;

	@Mock
	private VersionedMessageDao messageDao;

	@Captor
	private ArgumentCaptor<SnfInvoiceItem> itemCaptor;

	private DefaultSnfInvoicingSystem system;

	private Account account;

	@BeforeEach
	public void setup() {
		system = new DefaultSnfInvoicingSystem(accountDao, invoiceDao, invoiceItemDao,
				invoiceNodeUsageDao, usageDao, taxCodeDao, messageDao);

		final Long userId = randomLong();
		account = new Account(randomLong(), userId, Instant.now(), "NZD", "en-NZ");
		account.setAddress(new Address(userId, "Test", "test@localhost", "NZ", "Pacific/Auckland"));
		given(accountDao.getForUser(userId, END_DATE)).willReturn(account);

		final NodeUsage usage = new NodeUsage(randomLong());
		usage.setDatumPropertiesIn(new BigInteger("123"));
		usage.setDatumPropertiesInCost(COST);
		usage.setTotalCost(COST);
		given(usageDao.findUsageForAccount(userId, START_DATE, END_DATE))
				.willReturn(new ArrayList<>(List.of(usage)));
		given(taxCodeDao.findFiltered(any())).willReturn(new BasicFilterResults<>(List.of()));
	}

	private static SnfInvoicingOptions previewOptions() {
		return new SnfInvoicingOptions(true, true);
	}

	private AccountBalance balance(String availableCredit) {
		return new AccountBalance(account.getAccountId(), account.getUserId(), Instant.now(),
				BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal(availableCredit));
	}

	private SnfInvoice generate(SnfInvoicingOptions options) {
		return system.generateInvoice(account.getUserId(), START_DATE, END_DATE, options);
	}

	private void thenCreditNotTaken() {
		then(accountDao).should(never()).claimAccountBalanceCredit(any(), any());
		then(invoiceDao).shouldHaveNoInteractions();
		then(invoiceItemDao).shouldHaveNoInteractions();
	}

	private static void thenCreditItem(SnfInvoiceItem item, BigDecimal credit, String remaining) {
		// @formatter:off
		and.then(item)
			.as("Credit item created")
			.isNotNull()
			.returns(InvoiceItemType.Credit, from(SnfInvoiceItem::getItemType))
			.as("One of it")
			.returns(BigDecimal.ONE, from(SnfInvoiceItem::getQuantity))
			.as("Amount is the credit, as a negative amount")
			.returns(credit.negate(), from(SnfInvoiceItem::getAmount))
			.as("Has the credit that remains")
			.returns(Map.of(META_AVAILABLE_CREDIT, remaining), from(SnfInvoiceItem::getMetadata))
			;
		// @formatter:on
	}

	@Test
	public void preview_fullCredit() {
		// GIVEN
		given(accountDao.getBalanceForUser(account.getUserId())).willReturn(balance("100.00"));

		// WHEN
		SnfInvoice result = generate(previewOptions());

		// THEN
		thenCreditNotTaken();
		thenCreditItem(result.getItemsByKey().get(ACCOUNT_CREDIT_KEY), AMOUNT, "25.74");
		and.then(result.getTotalAmount()).as("Credit pays all of it").isZero();
	}

	@Test
	public void preview_partialCredit() {
		// GIVEN
		given(accountDao.getBalanceForUser(account.getUserId())).willReturn(balance("5.67"));

		// WHEN
		SnfInvoice result = generate(previewOptions());

		// THEN
		thenCreditNotTaken();
		thenCreditItem(result.getItemsByKey().get(ACCOUNT_CREDIT_KEY), new BigDecimal("5.67"), "0.00");
		and.then(result.getTotalAmount()).as("Total is reduced by the credit")
				.isEqualByComparingTo(AMOUNT.subtract(new BigDecimal("5.67")));
	}

	private void thenNoCredit(SnfInvoice result) {
		thenCreditNotTaken();
		and.then(result.getItemsByKey()).as("No credit item without credit")
				.containsOnlyKeys(NodeUsage.DATUM_PROPS_IN_KEY);
		and.then(result.getTotalAmount()).as("Total without credit").isEqualByComparingTo(AMOUNT);
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "0.00", "-1.00" })
	public void preview_noCredit(String availableCredit) {
		// GIVEN
		given(accountDao.getBalanceForUser(account.getUserId())).willReturn(balance(availableCredit));

		// WHEN
		SnfInvoice result = generate(previewOptions());

		// THEN
		thenNoCredit(result);
	}

	@Test
	public void preview_noBalance() {
		// WHEN
		SnfInvoice result = generate(previewOptions());

		// THEN
		thenNoCredit(result);
	}

	@Test
	public void preview_creditNotUsed() {
		// WHEN
		SnfInvoice result = generate(dryRunOptions());

		// THEN
		then(accountDao).should(never()).getBalanceForUser(any());
		thenNoCredit(result);
	}

	@Test
	public void invoice_takesCredit() {
		// GIVEN
		given(invoiceDao.save(any()))
				.willReturn(new UserLongCompositePK(account.getUserId(), randomLong()));
		given(accountDao.claimAccountBalanceCredit(account.getAccountId(), AMOUNT)).willReturn(AMOUNT);

		// the balance after the credit was taken
		given(accountDao.getBalanceForUser(account.getUserId())).willReturn(balance("25.74"));

		// WHEN
		SnfInvoice result = generate(defaultOptions());

		// THEN
		then(invoiceItemDao).should(atLeastOnce()).save(itemCaptor.capture());
		thenCreditItem(itemCaptor.getValue(), AMOUNT, "25.74");
		and.then(result.getItems()).as("Saved credit item is part of the invoice")
				.contains(itemCaptor.getValue());
	}

	@Test
	public void invoice_noCredit() {
		// GIVEN
		given(invoiceDao.save(any()))
				.willReturn(new UserLongCompositePK(account.getUserId(), randomLong()));
		given(accountDao.claimAccountBalanceCredit(account.getAccountId(), AMOUNT))
				.willReturn(BigDecimal.ZERO);

		// WHEN
		SnfInvoice result = generate(defaultOptions());

		// THEN
		and.then(result.getItemsByKey()).as("No credit item without credit")
				.containsOnlyKeys(NodeUsage.DATUM_PROPS_IN_KEY);
	}

}
