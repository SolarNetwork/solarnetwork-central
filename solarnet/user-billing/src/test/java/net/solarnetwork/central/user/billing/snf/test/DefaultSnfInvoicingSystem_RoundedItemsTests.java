/* ==================================================================
 * DefaultSnfInvoicingSystem_RoundedItemsTests.java - 30/12/2026 9:20:00 am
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

import static java.util.stream.Collectors.toMap;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.user.billing.snf.domain.AccountBalance.ACCOUNT_CREDIT_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.SnfInvoicingOptions.defaultOptions;
import static net.solarnetwork.central.user.billing.snf.domain.SnfInvoicingOptions.dryRunOptions;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.InstanceOfAssertFactories.MAP;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import net.solarnetwork.central.user.billing.snf.domain.NodeUsage;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoice;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoicingOptions;
import net.solarnetwork.central.user.billing.snf.domain.TaxCode;
import net.solarnetwork.dao.BasicFilterResults;

/**
 * Test cases for the rounding of invoice items by
 * {@link DefaultSnfInvoicingSystem}.
 *
 * <p>
 * The amounts of items are saved with two decimals, so an invoice must be made
 * of such amounts from the start for its total to stay the same.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DefaultSnfInvoicingSystem_RoundedItemsTests {

	private static final YearMonth MONTH = YearMonth.of(2026, 11);
	private static final LocalDate START_DATE = MONTH.atDay(1);
	private static final LocalDate END_DATE = MONTH.plusMonths(1).atDay(1);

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
	private NodeUsage usage;

	/** The expected amounts, by item key. */
	private Map<String, BigDecimal> amounts;

	@BeforeEach
	public void setup() {
		system = new DefaultSnfInvoicingSystem(accountDao, invoiceDao, invoiceItemDao,
				invoiceNodeUsageDao, usageDao, taxCodeDao, messageDao);

		final Long userId = randomLong();
		account = new Account(randomLong(), userId, Instant.now(), "NZD", "en-NZ");
		account.setAddress(new Address(userId, "Test", "test@localhost", "NZ", "Pacific/Auckland"));
		given(accountDao.getForUser(userId, END_DATE)).willReturn(account);

		// a cost of each kind, in half and other parts of cents
		usage = new NodeUsage(randomLong());
		usage.setDatumPropertiesIn(BigInteger.ONE);
		usage.setDatumPropertiesInCost(new BigDecimal("1.005"));
		usage.setDatumOut(BigInteger.ONE);
		usage.setDatumOutCost(new BigDecimal("2.005"));
		usage.setDatumDaysStored(BigInteger.ONE);
		usage.setDatumDaysStoredCost(new BigDecimal("3.005"));
		usage.setInstructionsIssued(BigInteger.ONE);
		usage.setInstructionsIssuedCost(new BigDecimal("4.005"));
		usage.setFluxDataIn(BigInteger.ONE);
		usage.setFluxDataInCost(new BigDecimal("5.005"));
		usage.setFluxDataOut(BigInteger.ONE);
		usage.setFluxDataOutCost(new BigDecimal("6.005"));
		usage.setOcppChargers(BigInteger.ONE);
		usage.setOcppChargersCost(new BigDecimal("7.005"));
		usage.setOscpCapacityGroups(BigInteger.ONE);
		usage.setOscpCapacityGroupsCost(new BigDecimal("8.005"));
		usage.setOscpCapacity(BigInteger.ONE);
		usage.setOscpCapacityCost(new BigDecimal("9.005"));
		usage.setDnp3DataPoints(BigInteger.ONE);
		usage.setDnp3DataPointsCost(new BigDecimal("10.005"));
		usage.setOauthClientCredentials(BigInteger.ONE);
		usage.setOauthClientCredentialsCost(new BigDecimal("11.00499"));
		usage.setCloudIntegrationsData(BigInteger.ONE);
		usage.setCloudIntegrationsDataCost(new BigDecimal("12"));
		usage.setTotalCost(new BigDecimal("78.05499"));
		given(usageDao.findUsageForAccount(userId, START_DATE, END_DATE))
				.willReturn(new ArrayList<>(List.of(usage)));

		// 15% of 1.01
		given(taxCodeDao.findFiltered(any())).willReturn(
				new BasicFilterResults<>(List.of(new TaxCode("NZ", NodeUsage.DATUM_PROPS_IN_KEY, "GST",
						new BigDecimal("0.15"), Instant.EPOCH, null))));

		amounts = new LinkedHashMap<>(13);
		amounts.put(NodeUsage.DATUM_PROPS_IN_KEY, new BigDecimal("1.01"));
		amounts.put(NodeUsage.DATUM_OUT_KEY, new BigDecimal("2.01"));
		amounts.put(NodeUsage.DATUM_DAYS_STORED_KEY, new BigDecimal("3.01"));
		amounts.put(NodeUsage.INSTRUCTIONS_ISSUED_KEY, new BigDecimal("4.01"));
		amounts.put(NodeUsage.FLUX_DATA_IN_KEY, new BigDecimal("5.01"));
		amounts.put(NodeUsage.FLUX_DATA_OUT_KEY, new BigDecimal("6.01"));
		amounts.put(NodeUsage.OCPP_CHARGERS_KEY, new BigDecimal("7.01"));
		amounts.put(NodeUsage.OSCP_CAPACITY_GROUPS_KEY, new BigDecimal("8.01"));
		amounts.put(NodeUsage.OSCP_CAPACITY_KEY, new BigDecimal("9.01"));
		amounts.put(NodeUsage.DNP3_DATA_POINTS_KEY, new BigDecimal("10.01"));
		amounts.put(NodeUsage.OAUTH_CLIENT_CREDENTIALS_KEY, new BigDecimal("11.00"));
		amounts.put(NodeUsage.CLOUD_INTEGRATIONS_DATA_KEY, new BigDecimal("12.00"));
		amounts.put("GST", new BigDecimal("0.15"));
	}

	private BigDecimal total() {
		return amounts.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private static Map<String, BigDecimal> amounts(Iterable<SnfInvoiceItem> items) {
		final List<SnfInvoiceItem> list = new ArrayList<>();
		items.forEach(list::add);
		return list.stream().collect(toMap(SnfInvoiceItem::getKey, SnfInvoiceItem::getAmount));
	}

	private SnfInvoice generate(SnfInvoicingOptions options) {
		return system.generateInvoice(account.getUserId(), START_DATE, END_DATE, options);
	}

	@Test
	public void preview() {
		// WHEN
		SnfInvoice result = generate(dryRunOptions());

		// THEN
		// @formatter:off
		and.then(amounts(result.getItems()))
			.as("Amount of each item is rounded, half up")
			.isEqualTo(amounts)
			;
		and.then(result.getTotalAmount())
			.as("Total is the sum of the rounded items, not the rounded sum of the costs")
			.isEqualTo(total())
			.isNotEqualByComparingTo("78.20")
			;
		and.then(result.getItemsByKey().get(NodeUsage.DATUM_PROPS_IN_KEY).getMetadata())
			.as("Usage of an item keeps the cost as it was calculated")
			.extractingByKey(SnfInvoiceItem.META_USAGE, MAP)
			.containsEntry("cost", "1.005")
			;
		// @formatter:on
	}

	@Test
	public void invoice_paidWithCredit() {
		// GIVEN
		given(invoiceDao.save(any()))
				.willReturn(new UserLongCompositePK(account.getUserId(), randomLong()));
		given(accountDao.claimAccountBalanceCredit(account.getAccountId(), total())).willReturn(total());
		given(accountDao.getBalanceForUser(account.getUserId()))
				.willReturn(new AccountBalance(account.getAccountId(), account.getUserId(),
						Instant.now(), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("1.23")));

		// WHEN
		SnfInvoice result = generate(defaultOptions());

		// THEN
		final Map<String, BigDecimal> expected = new LinkedHashMap<>(amounts);
		expected.put(ACCOUNT_CREDIT_KEY, total().negate());

		then(invoiceItemDao).should(times(expected.size())).save(itemCaptor.capture());
		// @formatter:off
		and.then(amounts(itemCaptor.getAllValues()))
			.as("Items are saved with the amounts they are stored with, and credit for all of them")
			.isEqualTo(expected)
			;
		and.then(result.getTotalAmount())
			.as("Nothing is left to pay, nor too much credit")
			.isZero()
			;
		// @formatter:on
	}

}
