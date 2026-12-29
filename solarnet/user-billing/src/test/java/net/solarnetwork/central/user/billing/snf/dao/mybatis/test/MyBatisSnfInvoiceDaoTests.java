/* ==================================================================
 * MyBatisSnfInvoiceDaoTests.java - 21/07/2020 3:28:34 PM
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

package net.solarnetwork.central.user.billing.snf.dao.mybatis.test;

import static java.lang.String.format;
import static java.util.Arrays.asList;
import static java.util.Collections.reverseOrder;
import static java.util.Collections.singleton;
import static java.util.Collections.singletonList;
import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toList;
import static java.util.stream.StreamSupport.stream;
import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.user.billing.snf.domain.InvoiceItemType.Credit;
import static net.solarnetwork.central.user.billing.snf.domain.InvoiceItemType.Fixed;
import static net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem.newItem;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.user.billing.snf.dao.SnfInvoiceDao;
import net.solarnetwork.central.user.billing.snf.dao.mybatis.MyBatisAccountDao;
import net.solarnetwork.central.user.billing.snf.dao.mybatis.MyBatisAddressDao;
import net.solarnetwork.central.user.billing.snf.dao.mybatis.MyBatisSnfInvoiceDao;
import net.solarnetwork.central.user.billing.snf.dao.mybatis.MyBatisSnfInvoiceItemDao;
import net.solarnetwork.central.user.billing.snf.domain.Account;
import net.solarnetwork.central.user.billing.snf.domain.AccountBalance;
import net.solarnetwork.central.user.billing.snf.domain.Address;
import net.solarnetwork.central.user.billing.snf.domain.PaymentType;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoice;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceFilter;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem;
import net.solarnetwork.dao.FilterResults;

/**
 * Test cases for the {@link MyBatisSnfInvoiceDao} class.
 *
 * @author matt
 * @version 1.5
 */
public class MyBatisSnfInvoiceDaoTests extends AbstractMyBatisDaoTestSupport {

	private static final String TEST_PROD_KEY = UUID.randomUUID().toString();

	private MyBatisAddressDao addressDao;
	private MyBatisAccountDao accountDao;
	private MyBatisSnfInvoiceItemDao itemDao;
	private MyBatisSnfInvoiceDao dao;

	private SnfInvoice last;

	@BeforeEach
	public void setUp() throws Exception {
		addressDao = new MyBatisAddressDao();
		addressDao.setSqlSessionTemplate(getSqlSessionTemplate());

		accountDao = new MyBatisAccountDao();
		accountDao.setSqlSessionTemplate(getSqlSessionTemplate());

		itemDao = new MyBatisSnfInvoiceItemDao();
		itemDao.setSqlSessionTemplate(getSqlSessionTemplate());

		dao = new MyBatisSnfInvoiceDao();
		dao.setSqlSessionTemplate(getSqlSessionTemplate());
		last = null;
	}

	@Test
	public void insert() {
		Address address = addressDao.get(addressDao.save(createTestAddress()));
		Account account = accountDao.get(accountDao.save(createTestAccount(address)));
		SnfInvoice entity = new SnfInvoice(account.getAccountId(), account.getUserId(),
				Instant.ofEpochMilli(System.currentTimeMillis()), LocalDate.of(2019, 12, 1),
				LocalDate.of(2020, 1, 1), "NZD");
		entity.setAddress(address);
		UserLongCompositePK pk = dao.save(entity);
		assertThat("PK created", pk.getId(), notNullValue());
		getSqlSessionTemplate().flushStatements();
		last = entity.copyWithId(pk);
	}

	@Test
	public void getByPK() {
		insert();
		SnfInvoice entity = dao.get(last.getId());

		assertThat("ID", entity.getId(), equalTo(last.getId()));
		assertThat("Created", entity.getCreated(), equalTo(last.getCreated()));
		assertThat("InvoiceImpl sameness", entity.isSameAs(last), equalTo(true));
	}

	@Test
	public void getByPK_withItems() {
		// GIVEN
		insert();
		final SnfInvoice invoice = dao.get(last.getId());

		SnfInvoiceItem item1 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
				new BigDecimal("1.23"));
		item1.setMetadata(Map.of("just", "testing"));
		SnfInvoiceItem item2 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
				new BigDecimal("2.34"));
		SnfInvoiceItem item3 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
				new BigDecimal("3.45"));
		final List<SnfInvoiceItem> items = Arrays.asList(item1, item2, item3);
		for ( SnfInvoiceItem item : items ) {
			itemDao.save(item);
		}

		// WHEN
		final SnfInvoice entity = dao.get(invoice.getId());

		// THEN
		assertThat("Items returned", entity.getItems(), hasSize(3));
		assertThat("Items count matches returned size", entity.getItemCount(), equalTo(3));
		Map<UUID, SnfInvoiceItem> itemMap = entity.itemMap();
		for ( SnfInvoiceItem item : items ) {
			SnfInvoiceItem other = itemMap.remove(item.getId());
			assertThat("Returned item same as saved", other.isSameAs(item), equalTo(true));
		}
		assertThat("Expected items returned", itemMap.keySet(), hasSize(0));
		assertAccountBalance(invoice.getAccountId(),
				item1.getAmount().add(item2.getAmount()).add(item3.getAmount()), BigDecimal.ZERO);
	}

	private List<SnfInvoice> createMonthlyInvoices(Account account, Address address, String currencyCode,
			LocalDate start, int count) {
		List<SnfInvoice> result = new ArrayList<>(count);
		for ( int i = 0; i < count; i++ ) {
			SnfInvoice invoice = new SnfInvoice(account.getAccountId(), account.getUserId(),
					Instant.ofEpochMilli(System.currentTimeMillis()), start.plusMonths(i),
					start.plusMonths(i + 1), currencyCode);
			invoice.setAddress(address);
			UserLongCompositePK invoiceId = dao.save(invoice);

			SnfInvoiceItem item1 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
					new BigDecimal("1.23"));
			item1.setMetadata(Map.of("just", "testing"));
			SnfInvoiceItem item2 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
					new BigDecimal("2.34"));
			SnfInvoiceItem item3 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
					new BigDecimal("3.45"));
			for ( SnfInvoiceItem item : asList(item1, item2, item3) ) {
				itemDao.save(item);
			}

			result.add(dao.get(invoiceId));
		}
		return result;
	}

	private SnfInvoice createInvoiceWithCreditUse(Account account, Address address, String currencyCode,
			LocalDate date, BigDecimal fixed, BigDecimal credit) {
		SnfInvoice invoice = new SnfInvoice(account.getAccountId(), account.getUserId(),
				Instant.ofEpochMilli(System.currentTimeMillis()), date, date.plusMonths(1),
				currencyCode);
		invoice.setAddress(address);
		UserLongCompositePK invoiceId = dao.save(invoice);

		SnfInvoiceItem item1 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE, fixed);
		SnfInvoiceItem item2 = newItem(invoice, Credit, AccountBalance.ACCOUNT_CREDIT_KEY,
				BigDecimal.ONE, credit);
		for ( SnfInvoiceItem item : asList(item1, item2) ) {
			itemDao.save(item);
		}

		return dao.get(invoiceId);
	}

	private SnfInvoice createInvoiceWithCreditGrant(Account account, Address address,
			String currencyCode, LocalDate date, BigDecimal credit) {
		SnfInvoice invoice = new SnfInvoice(account.getAccountId(), account.getUserId(),
				Instant.ofEpochMilli(System.currentTimeMillis()), date, date.plusMonths(1),
				currencyCode);
		invoice.setAddress(address);
		UserLongCompositePK invoiceId = dao.save(invoice);

		SnfInvoiceItem item1 = newItem(invoice, Credit, "account-credit-add", BigDecimal.ONE, credit);
		itemDao.save(item1);

		return dao.get(invoiceId);
	}

	@Test
	public void filterForUser_sortDefault() {
		// GIVEN
		insert();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forUser(last.getUserId());
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter, null,
				null, null);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result count", result.getReturnedResultCount(), equalTo(4));
		assertThat("Total results provided", result.getTotalResults(), equalTo(4L));

		List<SnfInvoice> expectedInvoices = Stream.concat(Set.of(last).stream(), others.stream())
				.sorted(Collections.reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(Collectors.toList());

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		assertThat("Returned results", invoices, hasSize(4));
		for ( int i = 0; i < 4; i++ ) {
			SnfInvoice invoice = invoices.get(i);
			SnfInvoice expected = expectedInvoices.get(i);
			assertThat(format("Invoice %d returned in order", i), invoice, equalTo(expected));
			assertThat(format("Invoice %d data preserved", i), invoice.isSameAs(expected),
					equalTo(true));
		}
	}

	@Test
	public void filterForUser_sortDefault_paged() {
		// GIVEN
		insert();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		final List<SnfInvoice> expectedInvoices = Stream.concat(Set.of(last).stream(), others.stream())
				.sorted(Collections.reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(Collectors.toList());

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forUser(last.getUserId());

		for ( int offset = 0; offset < 6; offset += 2 ) {
			final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter, null,
					(long) offset, 2);

			// THEN
			final int expectedCount = (offset < 4 ? 2 : 0);
			assertThat("Result returned", result, notNullValue());
			assertThat("Returned result page count", result.getReturnedResultCount(),
					equalTo(expectedCount));
			assertThat("Total results provided", result.getTotalResults(), equalTo(4L));

			List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
			assertThat("Returned page results", invoices, hasSize(expectedCount));
			for ( int i = 0; i < expectedCount; i++ ) {
				SnfInvoice invoice = invoices.get(i);
				SnfInvoice expected = expectedInvoices.get(offset + i);
				assertThat(format("Invoice %d returned in order", i), invoice, equalTo(expected));
				assertThat(format("Invoice %d data preserved", i), invoice.isSameAs(expected),
						equalTo(true));
			}
		}
	}

	@Test
	public void filterForAccount_sortDefault() {
		// GIVEN
		insert();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter, null,
				null, null);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result count", result.getReturnedResultCount(), equalTo(4));
		assertThat("Total results provided", result.getTotalResults(), equalTo(4L));

		List<SnfInvoice> expectedInvoices = Stream.concat(Set.of(last).stream(), others.stream())
				.sorted(Collections.reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(Collectors.toList());

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		assertThat("Returned results", invoices, hasSize(4));
		for ( int i = 0; i < 4; i++ ) {
			SnfInvoice invoice = invoices.get(i);
			SnfInvoice expected = expectedInvoices.get(i);
			assertThat(format("Invoice %d returned in order", i), invoice, equalTo(expected));
			assertThat(format("Invoice %d data preserved", i), invoice.isSameAs(expected),
					equalTo(true));
		}
	}

	@Test
	public void filterForAccount_sortDefault_paged() {
		// GIVEN
		insert();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		final List<SnfInvoice> expectedInvoices = Stream.concat(Set.of(last).stream(), others.stream())
				.sorted(Collections.reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(Collectors.toList());

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());

		for ( int offset = 0; offset < 6; offset += 2 ) {
			final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter, null,
					(long) offset, 2);

			// THEN
			final int expectedCount = (offset < 4 ? 2 : 0);
			assertThat("Result returned", result, notNullValue());
			assertThat("Returned result page count", result.getReturnedResultCount(),
					equalTo(expectedCount));
			assertThat("Total results provided", result.getTotalResults(), equalTo(4L));

			List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
			assertThat("Returned page results", invoices, hasSize(expectedCount));
			for ( int i = 0; i < expectedCount; i++ ) {
				SnfInvoice invoice = invoices.get(i);
				SnfInvoice expected = expectedInvoices.get(offset + i);
				assertThat(format("Invoice %d returned in order", i), invoice, equalTo(expected));
				assertThat(format("Invoice %d data preserved", i), invoice.isSameAs(expected),
						equalTo(true));
			}
		}
	}

	@Test
	public void findLatestAccount() {
		// GIVEN
		insert();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		final List<SnfInvoice> expectedInvoices = Stream
				.concat(singleton(last).stream(), others.stream())
				.sorted(reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(toList());

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result page count", result.getReturnedResultCount(), equalTo(1));
		assertThat("Total results provided", result.getTotalResults(), equalTo(4L));

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		assertThat("Returned page results", invoices, hasSize(1));
		SnfInvoice invoice = invoices.get(0);
		SnfInvoice expected = expectedInvoices.get(0);
		assertThat("InvoiceImpl returned in order", invoice, equalTo(expected));
		assertThat("InvoiceImpl data preserved", invoice.isSameAs(expected), equalTo(true));
	}

	@Test
	public void findLatestAccount_latestInZero() {
		// GIVEN
		insert();
		Account account = accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId()));
		List<SnfInvoice> others = createMonthlyInvoices(account, last.getAddress(), "NZD",
				last.getStartDate().plusMonths(1), 3);
		BigDecimal lastFixed = new BigDecimal("4.56");
		SnfInvoice zero = createInvoiceWithCreditUse(account, last.getAddress(), "NZD",
				last.getStartDate().plusMonths(4), lastFixed, lastFixed.negate());

		final List<SnfInvoice> expectedInvoices = Stream
				.concat(Stream.concat(singleton(last).stream(), others.stream()),
						singleton(zero).stream())
				.sorted(reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(toList());
		log.debug("All invoices: [\n\t{}\n]",
				expectedInvoices.stream().map(SnfInvoice::toString).collect(joining("\n\t")));

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result page count", result.getReturnedResultCount(), equalTo(1));
		assertThat("Total results provided", result.getTotalResults(), equalTo(5L));

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		assertThat("Returned page results", invoices, hasSize(1));
		SnfInvoice invoice = invoices.get(0);
		assertThat("InvoiceImpl returned in order", invoice, equalTo(zero));
		assertThat("InvoiceImpl data preserved", invoice.isSameAs(zero), equalTo(true));
	}

	@Test
	public void findLatestAccount_ignoreLatestCreditOnly() {
		// GIVEN
		insert();
		Account account = accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId()));
		List<SnfInvoice> others = createMonthlyInvoices(account, last.getAddress(), "NZD",
				last.getStartDate().plusMonths(1), 3);
		BigDecimal creditAdd = new BigDecimal("-4.56");
		SnfInvoice credit = createInvoiceWithCreditGrant(account, last.getAddress(), "NZD",
				last.getStartDate().plusMonths(4), creditAdd);
		log.debug("Credit invoice added: {}", credit);

		final List<SnfInvoice> expectedInvoices = Stream
				.concat(singleton(last).stream(), others.stream())
				.sorted(reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(toList());
		log.debug("All invoices: [\n\t{}\n]",
				expectedInvoices.stream().map(SnfInvoice::toString).collect(joining("\n\t")));

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setIgnoreCreditOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result page count", result.getReturnedResultCount(), equalTo(1));
		assertThat("Total results provided", result.getTotalResults(), equalTo(3L));

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		assertThat("Returned page results", invoices, hasSize(1));
		SnfInvoice invoice = invoices.get(0);
		assertThat("InvoiceImpl returned in order ignoring credit add", invoice,
				equalTo(expectedInvoices.get(0)));
		assertThat("InvoiceImpl data preserved", invoice.isSameAs(expectedInvoices.get(0)),
				equalTo(true));
	}

	@Test
	public void findForPeriod_ignoreCreditOnly() {
		// GIVEN
		insert();
		final Account account = accountDao
				.get(new UserLongCompositePK(last.getUserId(), last.getAccountId()));
		final List<SnfInvoice> monthly = createMonthlyInvoices(account, last.getAddress(), "NZD",
				last.getStartDate().plusMonths(1), 3);
		final SnfInvoice month = monthly.get(1);

		// a credit grant starting in the same month
		createInvoiceWithCreditGrant(account, last.getAddress(), "NZD", month.getStartDate(),
				new BigDecimal("-4.56"));

		// WHEN
		final SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setStartDate(month.getStartDate());
		filter.setEndDate(month.getEndDate());
		filter.setIgnoreCreditOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);

		// THEN
		// @formatter:off
		then(result)
			.as("Only the invoice for the month is found, not the credit grant")
			.extracting(SnfInvoice::getId)
			.containsExactly(month.getId())
			;
		// @formatter:on
	}

	@Test
	public void findForPeriod_onlyCreditGrant() {
		// GIVEN
		insert();
		final Account account = accountDao
				.get(new UserLongCompositePK(last.getUserId(), last.getAccountId()));
		final LocalDate month = last.getStartDate().plusMonths(1);
		createInvoiceWithCreditGrant(account, last.getAddress(), "NZD", month, new BigDecimal("-4.56"));

		// WHEN
		final SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setStartDate(month);
		filter.setEndDate(month.plusMonths(1));
		filter.setIgnoreCreditOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);

		// THEN
		// @formatter:off
		then(result)
			.as("A credit grant alone is not an invoice for the month")
			.isEmpty()
			;
		// @formatter:on
	}

	private UUID insertPayment(Long accountId, PaymentType type, BigDecimal amount,
			String currencyCode) {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update(
				"insert into solarbill.bill_payment (id,acct_id,pay_type,amount,currency) VALUES (?::uuid,?,?,?,?)",
				id.toString(), accountId, type.getCode(), amount, currencyCode);
		return id;
	}

	private void insertInvoicePayment(Long accountId, UUID paymentId, Long invoiceId,
			BigDecimal amount) {
		jdbcTemplate.update(
				"insert into solarbill.bill_invoice_payment (acct_id,pay_id,inv_id,amount) VALUES (?,?::uuid,?,?)",
				accountId, paymentId.toString(), invoiceId, amount);
	}

	private SnfInvoice insertWithItems() {
		insert();
		final SnfInvoice invoice = dao.get(last.getId());

		SnfInvoiceItem item1 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
				new BigDecimal("1.23"));
		item1.setMetadata(Map.of("just", "testing"));
		SnfInvoiceItem item2 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
				new BigDecimal("2.34"));
		SnfInvoiceItem item3 = newItem(invoice, Fixed, TEST_PROD_KEY, BigDecimal.ONE,
				new BigDecimal("3.45"));
		final List<SnfInvoiceItem> items = Arrays.asList(item1, item2, item3);
		for ( SnfInvoiceItem item : items ) {
			itemDao.save(item);
		}
		last = dao.get(invoice.getId());
		return last;
	}

	@Test
	public void findUnpaid_none() {
		// GIVEN
		final SnfInvoice invoice = insertWithItems();

		final BigDecimal paymentAmount = invoice.getItems().stream().map(SnfInvoiceItem::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		// make payment for invoice amount
		final UUID paymentId = insertPayment(last.getAccountId(), PaymentType.Payment, paymentAmount,
				invoice.getCurrencyCode());

		// associate payment with invoice
		insertInvoicePayment(last.getAccountId(), paymentId, invoice.getInvoiceId(), paymentAmount);

		debugRows("solarbill.bill_invoice_item", "inv_id,id");
		debugRows("solarbill.bill_invoice_payment", "inv_id");

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setUnpaidOnly(Boolean.TRUE);
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result page count", result.getReturnedResultCount(), equalTo(0));
		assertThat("Total results provided", result.getTotalResults(), equalTo(0L));

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		assertThat("Returned results", invoices, hasSize(0));
	}

	@Test
	public void findUnpaid_onlyLatest() {
		// GIVEN
		insert();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		final List<SnfInvoice> expectedInvoices = Stream
				.concat(singleton(dao.get(last.getId())).stream(), others.stream())
				.sorted(reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(toList());

		final List<UUID> paymentIds = new ArrayList<>(expectedInvoices.size());
		// make full payments on all invoices except latest
		for ( int i = 1; i < expectedInvoices.size(); i++ ) {
			SnfInvoice invoice = expectedInvoices.get(i);
			final BigDecimal paymentAmount = invoice.getItems().stream().map(SnfInvoiceItem::getAmount)
					.reduce(BigDecimal.ZERO, BigDecimal::add);

			// make payment for invoice amount
			final UUID paymentId = insertPayment(last.getAccountId(), PaymentType.Payment, paymentAmount,
					invoice.getCurrencyCode());

			// associate payment with invoice
			insertInvoicePayment(last.getAccountId(), paymentId, invoice.getInvoiceId(), paymentAmount);
			paymentIds.add(paymentId);
		}

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setUnpaidOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result page count", result.getReturnedResultCount(), equalTo(1));
		assertThat("Total results provided", result.getTotalResults(), equalTo(1L));

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		assertThat("Returned page results", invoices, hasSize(1));
		SnfInvoice invoice = invoices.get(0);
		SnfInvoice expected = expectedInvoices.get(0);
		assertThat("InvoiceImpl returned in order", invoice, equalTo(expected));
		assertThat("InvoiceImpl data preserved", invoice.isSameAs(expected), equalTo(true));
	}

	@Test
	public void findUnpaid_mixedSome() {
		// GIVEN
		final SnfInvoice oldest = insertWithItems();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		// make full payments on all just oldest and next-to-oldest
		final int expectedCount = 2;
		final List<SnfInvoice> expectedInvoices = Stream
				.concat(singleton(oldest).stream(), singleton(others.get(1)).stream())
				.sorted(reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(toList());

		final List<UUID> paymentIds = new ArrayList<>(expectedInvoices.size());
		final List<SnfInvoice> paidInvoices = others.stream().filter(e -> !expectedInvoices.contains(e))
				.sorted(reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(toList());
		for ( SnfInvoice invoice : paidInvoices ) {
			final BigDecimal paymentAmount = invoice.getItems().stream().map(SnfInvoiceItem::getAmount)
					.reduce(BigDecimal.ZERO, BigDecimal::add);

			// make payment for invoice amount
			final UUID paymentId = insertPayment(last.getAccountId(), PaymentType.Payment, paymentAmount,
					invoice.getCurrencyCode());

			// associate payment with invoice
			insertInvoicePayment(last.getAccountId(), paymentId, invoice.getInvoiceId(), paymentAmount);
			paymentIds.add(paymentId);
		}

		debugRows("solarbill.bill_invoice_item", "inv_id,id");
		debugRows("solarbill.bill_invoice_payment", "inv_id");

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setUnpaidOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, null, null);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result page count", result.getReturnedResultCount(),
				equalTo(expectedCount));
		assertThat("Total results provided", result.getTotalResults(), equalTo((long) expectedCount));

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		for ( int i = 0; i < expectedCount; i++ ) {
			SnfInvoice invoice = invoices.get(i);
			SnfInvoice expected = expectedInvoices.get(i);
			assertThat(format("Invoice %d returned in order", i), invoice, equalTo(expected));
			assertThat(format("Invoice %d data preserved", i), invoice.isSameAs(expected),
					equalTo(true));
		}
	}

	@Test
	public void findUnpaid_partialPayment() {
		// GIVEN
		final SnfInvoice oldest = insertWithItems();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		// make full payment on oldest, partial payment on 2nd to oldest
		final int expectedCount = 3;
		final List<SnfInvoice> paidInvoices = singletonList(oldest);

		final List<UUID> paymentIds = new ArrayList<>(paidInvoices.size());
		final List<SnfInvoice> expectedInvoices = others.stream().filter(e -> !paidInvoices.contains(e))
				.sorted(reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(toList());

		for ( SnfInvoice invoice : Arrays.asList(oldest, others.get(0)) ) {
			final BigDecimal paymentAmount = invoice.getItems().stream().map(SnfInvoiceItem::getAmount)
					.reduce(BigDecimal.ZERO, BigDecimal::add)
					.subtract(paymentIds.isEmpty() ? BigDecimal.ZERO : BigDecimal.ONE);

			// make payment for invoice amount
			final UUID paymentId = insertPayment(last.getAccountId(), PaymentType.Payment, paymentAmount,
					invoice.getCurrencyCode());

			// associate payment with invoice
			insertInvoicePayment(last.getAccountId(), paymentId, invoice.getInvoiceId(), paymentAmount);
			paymentIds.add(paymentId);
		}

		debugRows("solarbill.bill_invoice_item", "inv_id,id");
		debugRows("solarbill.bill_invoice_payment", "inv_id");

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setUnpaidOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, null, null);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result page count", result.getReturnedResultCount(),
				equalTo(expectedCount));
		assertThat("Total results provided", result.getTotalResults(), equalTo((long) expectedCount));

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		for ( int i = 0; i < expectedCount; i++ ) {
			SnfInvoice invoice = invoices.get(i);
			SnfInvoice expected = expectedInvoices.get(i);
			assertThat(format("Invoice %d returned in order", i), invoice, equalTo(expected));
			assertThat(format("Invoice %d data preserved", i), invoice.isSameAs(expected),
					equalTo(true));
		}
	}

	@Test
	public void findUnpaid_singlePayment_partialCover() {
		// GIVEN
		final SnfInvoice oldest = insertWithItems();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		// make full payments on oldest and partial payment on 2nd to oldest, so 3 unpaid
		final int expectedCount = 3;
		final List<SnfInvoice> paidInvoices = singletonList(oldest);

		final List<SnfInvoice> expectedInvoices = others.stream().filter(e -> !paidInvoices.contains(e))
				.sorted(reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(toList());

		// make payment for invoice amount
		final BigDecimal paymentAmount = new BigDecimal("14.02"); // 2 cents sort of 2 invoices
		final UUID paymentId = insertPayment(last.getAccountId(), PaymentType.Payment, paymentAmount,
				"NZD");

		// associate full payment with first invoice
		insertInvoicePayment(oldest.getAccountId(), paymentId, oldest.getInvoiceId(),
				new BigDecimal("7.02"));

		// associate partial payment with 2nd invoice
		insertInvoicePayment(oldest.getAccountId(), paymentId, others.get(0).getInvoiceId(),
				new BigDecimal("7.00"));

		debugRows("solarbill.bill_invoice_item", "inv_id,id");
		debugRows("solarbill.bill_invoice_payment", "inv_id");

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setUnpaidOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, null, null);

		// THEN
		assertThat("Result returned", result, notNullValue());
		assertThat("Returned result page count", result.getReturnedResultCount(),
				equalTo(expectedCount));
		assertThat("Total results provided", result.getTotalResults(), equalTo((long) expectedCount));

		List<SnfInvoice> invoices = stream(result.spliterator(), false).collect(toList());
		for ( int i = 0; i < expectedCount; i++ ) {
			SnfInvoice invoice = invoices.get(i);
			SnfInvoice expected = expectedInvoices.get(i);
			assertThat(format("Invoice %d returned in order", i), invoice, equalTo(expected));
			assertThat(format("Invoice %d data preserved", i), invoice.isSameAs(expected),
					equalTo(true));
		}
	}

	private Long insertConsolidatedInvoice(Account primary, LocalDate startDate,
			SnfInvoice... invoices) {
		getSqlSessionTemplate().flushStatements();
		final Long id = jdbcTemplate.queryForObject(
				"""
						INSERT INTO solarbill.bill_consol_invoice (acct_id, addr_id, date_start, date_end, currency)
						VALUES (?, ?, ?, ?, ?)
						RETURNING id
						""",
				Long.class, primary.getAccountId(), primary.getAddress().getAddressId(), startDate,
				startDate.plusMonths(1), primary.getCurrencyCode());
		for ( SnfInvoice invoice : invoices ) {
			jdbcTemplate.update(
					"INSERT INTO solarbill.bill_consol_invoice_member (consol_id, inv_id) VALUES (?, ?)",
					id, invoice.getInvoiceId());
		}
		return id;
	}

	@Test
	public void getByPK_consolidated() {
		// GIVEN
		insert();
		final Account account = accountDao
				.get(new UserLongCompositePK(last.getUserId(), last.getAccountId()));
		final List<SnfInvoice> others = createMonthlyInvoices(account, last.getAddress(), "NZD",
				last.getStartDate().plusMonths(1), 1);
		final Long consolidatedId = insertConsolidatedInvoice(account, last.getStartDate(), last);

		// WHEN
		final SnfInvoice result = dao.get(last.getId());
		final SnfInvoice other = dao.get(others.getFirst().getId());

		// THEN
		// @formatter:off
		then(result)
			.as("Consolidated invoice of an account invoice provided")
			.returns(consolidatedId, from(SnfInvoice::getConsolidatedInvoiceId))
			;
		then(other)
			.as("No consolidated invoice for an invoice that is not part of one")
			.returns(null, from(SnfInvoice::getConsolidatedInvoiceId))
			;
		// @formatter:on
	}

	@Test
	public void filterForAccount_excludeConsolidated() {
		// GIVEN
		insert();
		final Account account = accountDao
				.get(new UserLongCompositePK(last.getUserId(), last.getAccountId()));
		final List<SnfInvoice> others = createMonthlyInvoices(account, last.getAddress(), "NZD",
				last.getStartDate().plusMonths(1), 3);
		final SnfInvoice consolidated = others.get(1);
		insertConsolidatedInvoice(account, consolidated.getStartDate(), consolidated);

		final SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setExcludeConsolidated(true);

		// WHEN
		final FilterResults<SnfInvoice, UserLongCompositePK> all = dao.findFiltered(filter, null, null,
				null);
		final FilterResults<SnfInvoice, UserLongCompositePK> page = dao.findFiltered(filter, null, 0L,
				10);

		// THEN
		final List<Long> expected = List.of(others.get(2).getInvoiceId(), others.get(0).getInvoiceId(),
				last.getInvoiceId());
		// @formatter:off
		then(all.getResults())
			.as("Invoice that is part of a consolidated invoice left out, newest first")
			.extracting(SnfInvoice::getInvoiceId)
			.containsExactlyElementsOf(expected)
			;
		then(page.getResults())
			.as("Invoice that is part of a consolidated invoice left out of a page")
			.extracting(SnfInvoice::getInvoiceId)
			.containsExactlyElementsOf(expected)
			;
		then(page.getTotalResults())
			.as("Total leaves out the consolidated invoice too")
			.isEqualTo(3L)
			;
		// @formatter:on
	}

	private Account createAccount(Long userId) {
		Address address = new Address(null, Instant.ofEpochMilli(System.currentTimeMillis()), userId,
				"Other Dude", "other@localhost", "NZ", "Pacific/Auckland");
		address.setLocality("Wellington");
		address = addressDao.get(addressDao.save(address));
		Account account = new Account(unassignedEntityIdKey(userId),
				Instant.ofEpochMilli(System.currentTimeMillis()), "NZD", "en_NZ");
		account.setAddress(address);
		return accountDao.get(accountDao.save(account));
	}

	private void payInFull(SnfInvoice invoice) {
		final BigDecimal amount = invoice.getTotalAmount();
		final UUID paymentId = insertPayment(invoice.getAccountId(), PaymentType.Payment, amount,
				invoice.getCurrencyCode());
		insertInvoicePayment(invoice.getAccountId(), paymentId, invoice.getInvoiceId(), amount);
	}

	@Test
	public void filterForUser_sortDefault_paged_otherUser() {
		// GIVEN
		insert();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		final List<SnfInvoice> expectedInvoices = Stream.concat(Set.of(last).stream(), others.stream())
				.sorted(Collections.reverseOrder(SnfInvoice.SORT_BY_DATE)).collect(Collectors.toList());

		// another user with invoices in the same months
		final Account otherAccount = createAccount(TEST_USER_ID - 1);
		createMonthlyInvoices(otherAccount, otherAccount.getAddress(), "NZD", last.getStartDate(), 4);

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forUser(last.getUserId());

		for ( int offset = 0; offset < 6; offset += 2 ) {
			final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter, null,
					(long) offset, 2);

			// THEN
			// @formatter:off
			then(result)
				.as("Page %d has only the user's invoices, in order", offset / 2)
				.containsExactlyElementsOf(expectedInvoices.subList(Math.min(offset, 4),
						Math.min(offset + 2, 4)))
				;
			then(result.getTotalResults())
				.as("Total results counts only the user's invoices")
				.isEqualTo(4L)
				;
			// @formatter:on
		}
	}

	@Test
	public void findUnpaid_paged() {
		// GIVEN
		final SnfInvoice oldest = insertWithItems();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		// pay the two latest invoices, so the unpaid invoices are not on the first page of all invoices
		payInFull(others.get(1));
		payInFull(others.get(2));

		final List<SnfInvoice> expectedInvoices = List.of(others.get(0), oldest);

		// WHEN
		SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setUnpaidOnly(true);

		for ( int offset = 0; offset < 3; offset++ ) {
			final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
					SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, (long) offset, 1);

			// THEN
			// @formatter:off
			then(result)
				.as("Page %d has the unpaid invoice at that offset", offset)
				.containsExactlyElementsOf(expectedInvoices.subList(Math.min(offset, 2),
						Math.min(offset + 1, 2)))
				;
			then(result.getTotalResults())
				.as("Total results counts the unpaid invoices")
				.isEqualTo(2L)
				;
			// @formatter:on
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	public void findPaid(boolean paged) {
		// GIVEN
		final SnfInvoice paid = insertWithItems();
		final Account account = accountDao
				.get(new UserLongCompositePK(last.getUserId(), last.getAccountId()));
		final LocalDate start = last.getStartDate();
		final List<SnfInvoice> others = createMonthlyInvoices(account, last.getAddress(), "NZD",
				start.plusMonths(1), 3);
		payInFull(paid);

		// only the last cent is not paid
		pay(others.get(0), others.get(0).getTotalAmount().subtract(new BigDecimal("0.01")));

		payInFull(others.get(2));

		// credit pays all of an invoice, or a part of it
		final SnfInvoice paidWithCredit = createInvoiceWithCreditUse(account, last.getAddress(), "NZD",
				start.plusMonths(4), new BigDecimal("5.00"), new BigDecimal("-5.00"));
		final SnfInvoice partlyPaidWithCredit = createInvoiceWithCreditUse(account, last.getAddress(),
				"NZD", start.plusMonths(5), new BigDecimal("5.00"), new BigDecimal("-4.99"));

		final Long offset = (paged ? 0L : null);
		final Integer max = (paged ? 10 : null);

		// WHEN
		final SnfInvoiceFilter paidFilter = SnfInvoiceFilter.forAccount(last.getAccountId());
		paidFilter.setPaidOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> paidResult = dao.findFiltered(paidFilter,
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, offset, max);

		final SnfInvoiceFilter unpaidFilter = SnfInvoiceFilter.forAccount(last.getAccountId());
		unpaidFilter.setUnpaidOnly(true);
		final FilterResults<SnfInvoice, UserLongCompositePK> unpaidResult = dao
				.findFiltered(unpaidFilter, SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, offset, max);

		// THEN
		// @formatter:off
		then(paidResult)
			.as("Only fully paid invoices returned, newest first")
			.containsExactly(paidWithCredit, others.get(2), paid)
			;
		then(paidResult.getTotalResults())
			.as("Total counts only fully paid invoices")
			.isEqualTo(3L)
			;
		then(unpaidResult)
			.as("All other invoices are unpaid")
			.containsExactly(partlyPaidWithCredit, others.get(1), others.get(0))
			;
		// @formatter:on
	}

	@Test
	public void findPaid_paged() {
		// GIVEN
		final SnfInvoice oldest = insertWithItems();
		final List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);

		// the paid invoices are not on the first page of all invoices
		payInFull(oldest);
		payInFull(others.get(0));

		final List<SnfInvoice> expectedInvoices = List.of(others.get(0), oldest);

		// WHEN
		final SnfInvoiceFilter filter = SnfInvoiceFilter.forUser(last.getUserId());
		filter.setPaidOnly(true);

		for ( int offset = 0; offset < 3; offset++ ) {
			final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
					SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, (long) offset, 1);

			// THEN
			// @formatter:off
			then(result)
				.as("Page %d has the paid invoice at that offset", offset)
				.containsExactlyElementsOf(expectedInvoices.subList(Math.min(offset, 2),
						Math.min(offset + 1, 2)))
				;
			then(result.getTotalResults())
				.as("Total results counts the paid invoices")
				.isEqualTo(2L)
				;
			// @formatter:on
		}
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(booleans = { false, true })
	public void filterForAccount_offsetOnly(@Nullable Boolean paid) {
		// GIVEN
		final SnfInvoice oldest = insertWithItems();
		final List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 3);
		payInFull(oldest);
		payInFull(others.get(1));

		final List<SnfInvoice> expectedInvoices;
		if ( paid == null ) {
			expectedInvoices = List.of(others.get(2), others.get(1), others.get(0), oldest);
		} else if ( paid ) {
			expectedInvoices = List.of(others.get(1), oldest);
		} else {
			expectedInvoices = List.of(others.get(2), others.get(0));
		}
		final int count = expectedInvoices.size();

		// WHEN
		final SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());
		filter.setPaidOnly(Boolean.TRUE.equals(paid));
		filter.setUnpaidOnly(Boolean.FALSE.equals(paid));

		for ( int offset = 0; offset < count + 2; offset++ ) {
			final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
					SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, (long) offset, null);

			// THEN
			// @formatter:off
			then(result)
				.as("All invoices from offset %d returned, newest first", offset)
				.containsExactlyElementsOf(expectedInvoices.subList(Math.min(offset, count), count))
				;
			then(result.getTotalResults())
				.as("Total results counts all matching invoices")
				.isEqualTo(count)
				;
			then(result.getStartingOffset())
				.as("Offset returned")
				.isEqualTo(offset)
				;
			// @formatter:on
		}
	}

	@Test
	public void filterForAccount_largeOffset() {
		// GIVEN
		insertWithItems();
		final long offset = Integer.MAX_VALUE + 1L;

		// WHEN
		final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(
				SnfInvoiceFilter.forAccount(last.getAccountId()),
				SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, offset, 10);

		// THEN
		// @formatter:off
		then(result)
			.as("No invoice at that offset")
			.isEmpty()
			;
		then(result.getTotalResults())
			.as("Total results counts all invoices")
			.isEqualTo(1L)
			;
		then(result.getStartingOffset())
			.as("Offset returned as requested")
			.isEqualTo(offset)
			;
		// @formatter:on
	}

	private void pay(SnfInvoice invoice, BigDecimal amount) {
		final UUID paymentId = insertPayment(invoice.getAccountId(), PaymentType.Payment, amount,
				invoice.getCurrencyCode());
		insertInvoicePayment(invoice.getAccountId(), paymentId, invoice.getInvoiceId(), amount);
	}

	@Test
	public void getByPK_paidAmount() {
		// GIVEN
		final SnfInvoice invoice = insertWithItems();
		pay(invoice, new BigDecimal("2.00"));
		pay(invoice, new BigDecimal("3.00"));

		// clear the MyBatis cache of the invoice, loaded before the payments were added
		getSqlSessionTemplate().clearCache();

		// WHEN
		final SnfInvoice result = dao.get(invoice.getId());

		// THEN
		// @formatter:off
		then(result.getPaidAmount())
			.as("Paid amount is the total of the invoice payments")
			.isEqualByComparingTo("5.00")
			;
		// @formatter:on
	}

	@Test
	public void getByPK_paidAmount_none() {
		// GIVEN
		final SnfInvoice invoice = insertWithItems();

		// WHEN
		final SnfInvoice result = dao.get(invoice.getId());

		// THEN
		// @formatter:off
		then(result.getPaidAmount())
			.as("No paid amount without invoice payments")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void filterForAccount_paidAmount() {
		// GIVEN
		final SnfInvoice oldest = insertWithItems();
		List<SnfInvoice> others = createMonthlyInvoices(
				accountDao.get(new UserLongCompositePK(last.getUserId(), last.getAccountId())),
				last.getAddress(), "NZD", last.getStartDate().plusMonths(1), 2);
		payInFull(oldest);
		pay(others.get(0), new BigDecimal("1.50"));

		final SnfInvoiceFilter filter = SnfInvoiceFilter.forAccount(last.getAccountId());

		for ( Integer max : Arrays.asList(null, 10) ) {
			// WHEN
			final FilterResults<SnfInvoice, UserLongCompositePK> result = dao.findFiltered(filter,
					SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, (max != null ? 0L : null), max);

			// THEN
			// @formatter:off
			then(result)
				.as("All invoices returned, newest first (max %s)", max)
				.containsExactly(others.get(1), others.get(0), oldest)
				.extracting(SnfInvoice::getPaidAmount)
				.as("Paid amount is the total of each invoice's payments (max %s)", max)
				.usingElementComparator(Comparator.nullsFirst(BigDecimal::compareTo))
				.containsExactly(null, new BigDecimal("1.50"), oldest.getTotalAmount())
				;
			// @formatter:on
		}
	}

}
