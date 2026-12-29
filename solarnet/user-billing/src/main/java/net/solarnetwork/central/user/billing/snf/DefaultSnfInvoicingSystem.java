/* ==================================================================
 * DefaultSnfInvoicingSystem.java - 1/11/2021 11:38:22 AM
 *
 * Copyright 2021 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.billing.snf;

import static java.lang.String.format;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.user.billing.snf.domain.InvoiceItemType.Usage;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.CLOUD_INTEGRATIONS_DATA_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.DATUM_DAYS_STORED_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.DATUM_OUT_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.DATUM_PROPS_IN_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.DNP3_DATA_POINTS_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.FLUX_DATA_IN_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.FLUX_DATA_OUT_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.INSTRUCTIONS_ISSUED_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.OAUTH_CLIENT_CREDENTIALS_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.OCPP_CHARGERS_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.OSCP_CAPACITY_GROUPS_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.NodeUsages.OSCP_CAPACITY_KEY;
import static net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem.META_AVAILABLE_CREDIT;
import static net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem.newItem;
import static net.solarnetwork.central.user.billing.snf.util.SnfBillingUtils.invoiceForSnfInvoice;
import static net.solarnetwork.central.user.billing.snf.util.SnfBillingUtils.usageMetadata;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.cache.Cache;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MimeType;
import net.solarnetwork.central.RepeatableTaskException;
import net.solarnetwork.central.dao.VersionedMessageDao;
import net.solarnetwork.central.dao.VersionedMessageDao.VersionedMessages;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.support.VersionedMessageDaoMessageSource;
import net.solarnetwork.central.user.billing.domain.Invoice;
import net.solarnetwork.central.user.billing.domain.InvoiceConsolidationGroup;
import net.solarnetwork.central.user.billing.snf.dao.AccountDao;
import net.solarnetwork.central.user.billing.snf.dao.NodeUsageDao;
import net.solarnetwork.central.user.billing.snf.dao.SnfConsolidatedInvoiceDao;
import net.solarnetwork.central.user.billing.snf.dao.SnfInvoiceDao;
import net.solarnetwork.central.user.billing.snf.dao.SnfInvoiceItemDao;
import net.solarnetwork.central.user.billing.snf.dao.SnfInvoiceNodeUsageDao;
import net.solarnetwork.central.user.billing.snf.dao.TaxCodeDao;
import net.solarnetwork.central.user.billing.snf.domain.Account;
import net.solarnetwork.central.user.billing.snf.domain.AccountBalance;
import net.solarnetwork.central.user.billing.snf.domain.Address;
import net.solarnetwork.central.user.billing.snf.domain.ConsolidatedInvoiceAccount;
import net.solarnetwork.central.user.billing.snf.domain.ConsolidatedInvoiceImpl;
import net.solarnetwork.central.user.billing.snf.domain.InvoiceImpl;
import net.solarnetwork.central.user.billing.snf.domain.InvoiceItemType;
import net.solarnetwork.central.user.billing.snf.domain.NamedCost;
import net.solarnetwork.central.user.billing.snf.domain.NodeUsage;
import net.solarnetwork.central.user.billing.snf.domain.NodeUsages;
import net.solarnetwork.central.user.billing.snf.domain.SnfConsolidatedInvoice;
import net.solarnetwork.central.user.billing.snf.domain.SnfConsolidatedInvoiceFilter;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoice;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceFilter;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceItem;
import net.solarnetwork.central.user.billing.snf.domain.SnfInvoiceNodeUsage;
import net.solarnetwork.central.user.billing.snf.domain.TaxCode;
import net.solarnetwork.central.user.billing.snf.domain.TaxCodeFilter;
import net.solarnetwork.central.user.billing.snf.domain.UsageInfo;
import net.solarnetwork.central.user.billing.snf.pdf.HtmlToPdfTemplateRenderer;
import net.solarnetwork.central.user.billing.snf.util.SnfBillingUtils;
import net.solarnetwork.central.user.billing.support.LocalizedInvoice;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.service.TemplateRenderer;

/**
 * Default implementation of {@link SnfInvoicingSystem}.
 *
 * @author matt
 * @version 2.4
 */
public class DefaultSnfInvoicingSystem implements SnfInvoicingSystem, SnfTaxCodeResolver {

	/** The message bundle name to use for versioned messages. */
	public static final String MESSAGE_BUNDLE_NAME = "snf.billing";

	/** The message bundle name to use for global versioned messages. */
	public static final String GLOBAL_MESSAGE_BUNDLE_NAME = "snf.global";

	/** The default {@code deliveryTimeoutSecs} property value. */
	public static final int DEFAULT_DELIVERY_TIMEOUT = 60;

	/** The invoice ID used for dry-run (draft) invoice generation. */
	public static final Long DRAFT_INVOICE_ID = Long.valueOf(Invoice.DRAFT_INVOICE_ID);

	/** The invoice number used for dry-run (draft) invoice generation. */
	public static final String DRAFT_INVOICE_NUMBER = nonnull(
			SnfBillingUtils.invoiceNumForId(DRAFT_INVOICE_ID), "Draft invoice number");

	/**
	 * The consolidated invoice template parameter for the account invoices.
	 *
	 * @since 2.2
	 */
	public static final String ACCOUNTS_PARAM = "accounts";

	/**
	 * The consolidated invoice template parameter to render only the summary,
	 * without the account invoices.
	 *
	 * @since 2.2
	 */
	public static final String SUMMARY_ONLY_PARAM = "summaryOnly";

	private static final String[] MESSAGE_BUNDLE_NAMES = new String[] { GLOBAL_MESSAGE_BUNDLE_NAME,
			MESSAGE_BUNDLE_NAME };

	private final Logger log = LoggerFactory.getLogger(getClass());

	private final AccountDao accountDao;
	private final SnfInvoiceDao invoiceDao;
	private final SnfInvoiceItemDao invoiceItemDao;
	private final SnfInvoiceNodeUsageDao invoiceNodeUsageDao;
	private final NodeUsageDao usageDao;
	private final TaxCodeDao taxCodeDao;
	private final VersionedMessageDao messageDao;
	private @Nullable SnfTaxCodeResolver taxCodeResolver;
	private @Nullable SnfConsolidatedInvoiceDao consolidatedInvoiceDao;
	private @Nullable List<SnfInvoiceDeliverer> deliveryServices;
	private @Nullable List<SnfInvoiceRendererResolver> rendererResolvers;
	private @Nullable List<SnfConsolidatedInvoiceRendererResolver> consolidatedRendererResolvers;
	private @Nullable Cache<String, VersionedMessages> messageCache;
	private String datumPropertiesInKey = DATUM_PROPS_IN_KEY;
	private String datumOutKey = DATUM_OUT_KEY;
	private String datumDaysStoredKey = DATUM_DAYS_STORED_KEY;
	private String instructionsIssuedKey = INSTRUCTIONS_ISSUED_KEY;
	private String fluxDataInKey = FLUX_DATA_IN_KEY;
	private String fluxDataOutKey = FLUX_DATA_OUT_KEY;
	private String ocppChargersKey = OCPP_CHARGERS_KEY;
	private String oscpCapacityGroupsKey = OSCP_CAPACITY_GROUPS_KEY;
	private String oscpCapacityKey = OSCP_CAPACITY_KEY;
	private String dnp3DataPointsKey = DNP3_DATA_POINTS_KEY;
	private String oauthClientCredentialsKey = OAUTH_CLIENT_CREDENTIALS_KEY;
	private String cloudIntegrationsDataKey = CLOUD_INTEGRATIONS_DATA_KEY;
	private String accountCreditKey = AccountBalance.ACCOUNT_CREDIT_KEY;
	private int deliveryTimeoutSecs = DEFAULT_DELIVERY_TIMEOUT;

	/**
	 * Constructor.
	 *
	 * @param accountDao
	 *        the account DAO
	 * @param invoiceDao
	 *        the invoice DAO
	 * @param invoiceItemDao
	 *        the invoice item DAO
	 * @param invoiceNodeUsageDao
	 *        the invoice node usage DAO
	 * @param usageDao
	 *        the usage DAO
	 * @param taxCodeDao
	 *        the tax code DAO
	 * @param messageDao
	 *        the message DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DefaultSnfInvoicingSystem(AccountDao accountDao, SnfInvoiceDao invoiceDao,
			SnfInvoiceItemDao invoiceItemDao, SnfInvoiceNodeUsageDao invoiceNodeUsageDao,
			NodeUsageDao usageDao, TaxCodeDao taxCodeDao, VersionedMessageDao messageDao) {
		super();
		this.accountDao = requireNonNullArgument(accountDao, "accountDao");
		this.invoiceDao = requireNonNullArgument(invoiceDao, "invoiceDao");
		this.invoiceItemDao = requireNonNullArgument(invoiceItemDao, "invoiceItemDao");
		this.invoiceNodeUsageDao = requireNonNullArgument(invoiceNodeUsageDao, "invoiceNodeUsageDao");
		this.usageDao = requireNonNullArgument(usageDao, "usageDao");
		this.taxCodeDao = requireNonNullArgument(taxCodeDao, "taxCodeDao");
		this.messageDao = requireNonNullArgument(messageDao, "messageDao");
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable Account accountForUser(Long userId) {
		return accountDao.getForUser(userId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable SnfInvoice findLatestInvoiceForAccount(UserLongCompositePK accountId) {
		SnfInvoiceFilter filter = SnfInvoiceFilter
				.forAccount(requireNonNullArgument(accountId.getEntityId(), "accountId.entityId"));
		filter.setIgnoreCreditOnly(true);
		net.solarnetwork.dao.FilterResults<SnfInvoice, UserLongCompositePK> results = invoiceDao
				.findFiltered(filter, SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);
		Iterator<SnfInvoice> itr = (results != null ? results.iterator() : null);
		return (itr != null && itr.hasNext() ? itr.next() : null);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable SnfInvoice findInvoiceForPeriod(UserLongCompositePK accountId, LocalDate startDate,
			LocalDate endDate) {
		SnfInvoiceFilter filter = SnfInvoiceFilter
				.forAccount(requireNonNullArgument(accountId.getEntityId(), "accountId.entityId"));
		filter.setStartDate(requireNonNullArgument(startDate, "startDate"));
		filter.setEndDate(requireNonNullArgument(endDate, "endDate"));
		filter.setIgnoreCreditOnly(true);
		net.solarnetwork.dao.FilterResults<SnfInvoice, UserLongCompositePK> results = invoiceDao
				.findFiltered(filter, SnfInvoiceDao.SORT_BY_INVOICE_DATE_DESCENDING, 0L, 1);
		Iterator<SnfInvoice> itr = (results != null ? results.iterator() : null);
		return (itr != null && itr.hasNext() ? itr.next() : null);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public @Nullable SnfInvoice generateInvoice(Long userId, LocalDate startDate, LocalDate endDate,
			SnfInvoicingSystem.InvoiceGenerationOptions options) {
		// get account
		final Account account = accountDao.getForUser(userId, endDate);
		if ( account == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, userId);
		}
		final Long accountId = account.getAccountId();

		final boolean dryRun = (options != null && options.isDryRun());
		final boolean useCredit = (options != null ? options.isUseAccountCredit() : !dryRun);

		// query for usage
		final List<NodeUsage> usages = usageDao.findUsageForAccount(userId, startDate, endDate);
		if ( usages == null || usages.isEmpty() ) {
			// no invoice necessary
			return null;
		}

		// check for no-cost usage, and remove
		usages.removeIf(usage -> usage.getTotalCost().compareTo(BigDecimal.ZERO) == 0);
		if ( usages.isEmpty() ) {
			// only zero cost usage, no invoice necessary
			return null;
		}

		// turn usage into invoice items
		var invoice = new SnfInvoice(accountId, userId, Instant.now(), startDate, endDate,
				account.getCurrencyCode());
		invoice.setAddress(account.getAddress());

		// query for node usage counts
		final List<NodeUsage> nodeUsages = usageDao.findNodeUsageForAccount(userId, startDate, endDate);

		// for dryRun support, we generate a negative invoice ID
		final UserLongCompositePK invoicePk = (dryRun ? new UserLongCompositePK(userId, DRAFT_INVOICE_ID)
				: invoiceDao.save(invoice));
		invoice = invoice.copyWithId(invoicePk);
		final Long invoiceId = invoice.getInvoiceId();

		List<SnfInvoiceItem> items = new ArrayList<>(usages.size());

		for ( NodeUsage usage : usages ) {
			if ( usage.getTotalCost().compareTo(BigDecimal.ZERO) < 0 ) {
				// no cost for this node
				log.debug("No usage cost for node {} invoice date {}", usage.getId(), startDate);
				continue;
			}
			final Map<String, List<NamedCost>> tiersBreakdown = usage.getTiersCostBreakdown();
			final Map<String, UsageInfo> usageInfo = usage.getUsageInfo();
			if ( usage.getDatumPropertiesIn().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, datumPropertiesInKey,
						usage.getDatumPropertiesIn(), usage.getDatumPropertiesInCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, DATUM_PROPS_IN_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getDatumOut().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, datumOutKey, usage.getDatumOut(),
						usage.getDatumOutCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, DATUM_OUT_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getDatumDaysStored().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, datumDaysStoredKey,
						usage.getDatumDaysStored(), usage.getDatumDaysStoredCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, DATUM_DAYS_STORED_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getInstructionsIssued().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, instructionsIssuedKey,
						usage.getInstructionsIssued(), usage.getInstructionsIssuedCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, INSTRUCTIONS_ISSUED_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getFluxDataIn().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, fluxDataInKey, usage.getFluxDataIn(),
						usage.getFluxDataInCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, FLUX_DATA_IN_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getFluxDataOut().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, fluxDataOutKey, usage.getFluxDataOut(),
						usage.getFluxDataOutCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, FLUX_DATA_OUT_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getOcppChargers().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, ocppChargersKey, usage.getOcppChargers(),
						usage.getOcppChargersCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, OCPP_CHARGERS_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getOscpCapacityGroups().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, oscpCapacityGroupsKey,
						usage.getOscpCapacityGroups(), usage.getOscpCapacityGroupsCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, OSCP_CAPACITY_GROUPS_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getOscpCapacity().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, oscpCapacityKey, usage.getOscpCapacity(),
						usage.getOscpCapacityCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, OSCP_CAPACITY_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getDnp3DataPoints().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, dnp3DataPointsKey, usage.getDnp3DataPoints(),
						usage.getDnp3DataPointsCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, DNP3_DATA_POINTS_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getOauthClientCredentials().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, oauthClientCredentialsKey,
						usage.getOauthClientCredentials(), usage.getOauthClientCredentialsCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, OAUTH_CLIENT_CREDENTIALS_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
			if ( usage.getCloudIntegrationsData().compareTo(BigInteger.ZERO) > 0 ) {
				SnfInvoiceItem item = usageItem(invoiceId, cloudIntegrationsDataKey,
						usage.getCloudIntegrationsData(), usage.getCloudIntegrationsDataCost());
				item.setMetadata(usageMetadata(usageInfo, tiersBreakdown, CLOUD_INTEGRATIONS_DATA_KEY));
				if ( !dryRun ) {
					invoiceItemDao.save(item);
				}
				items.add(item);
			}
		}

		// add items to invoice now in case total amount needed for tax/credit calculations below
		invoice.setItems(new LinkedHashSet<>(items));

		List<SnfInvoiceItem> taxItems = computeInvoiceTaxItems(invoice);
		for ( SnfInvoiceItem taxItem : taxItems ) {
			if ( !dryRun ) {
				invoiceItemDao.save(taxItem);
			}
			invoice.addItem(taxItem);
		}

		// use credit, if available
		if ( useCredit ) {
			final BigDecimal invoiceTotal = invoice.getTotalAmount();
			if ( invoiceTotal.compareTo(BigDecimal.ZERO) > 0 ) {
				final SnfInvoiceItem creditItem = (dryRun ? previewCreditItem(invoice, invoiceTotal)
						: claimCreditItem(invoice, invoiceTotal));
				if ( creditItem != null ) {
					if ( !dryRun ) {
						invoiceItemDao.save(creditItem);
					}
					invoice.addItem(creditItem);
				}
			}
		}

		// populate node usages
		if ( nodeUsages != null ) {
			Collections.sort(nodeUsages);
			List<SnfInvoiceNodeUsage> invoiceNodeUsages = new ArrayList<>(nodeUsages.size());
			for ( NodeUsage nodeUsage : nodeUsages ) {
				SnfInvoiceNodeUsage u = new SnfInvoiceNodeUsage(invoiceId,
						nonnull(nodeUsage.getId(), "NodeUsage node ID"), invoice.getCreated(),
						nodeUsage.getDescription(), nodeUsage.getDatumPropertiesIn(),
						nodeUsage.getDatumOut(), nodeUsage.getDatumDaysStored(),
						nodeUsage.getInstructionsIssued(), nodeUsage.getFluxDataIn());
				invoiceNodeUsages.add(u);
				if ( !dryRun ) {
					invoiceNodeUsageDao.save(u);
				}
			}
			invoice.setUsages(new LinkedHashSet<>(invoiceNodeUsages));
		} else {
			invoice.setUsages(Collections.emptySet());
		}

		log.info("Generated invoice for user {} for date {}: {}", userId, startDate, invoice);

		return invoice;
	}

	/**
	 * Round an amount to the decimals an invoice item is saved with.
	 *
	 * <p>
	 * The database rounds the amounts of invoice items in the same way. By
	 * rounding them first, the total of an invoice is the same before and after
	 * it is saved, as are the credit it uses and the total of its preview.
	 * </p>
	 *
	 * @param amount
	 *        the amount
	 * @return the rounded amount
	 */
	private static BigDecimal roundedAmount(BigDecimal amount) {
		return amount.setScale(2, RoundingMode.HALF_UP);
	}

	private static SnfInvoiceItem usageItem(Long invoiceId, String key, BigInteger quantity,
			BigDecimal cost) {
		return newItem(invoiceId, Usage, key, new BigDecimal(quantity), roundedAmount(cost));
	}

	/**
	 * Take available credit from the balance of an account, to use for an
	 * invoice.
	 *
	 * @param invoice
	 *        the invoice
	 * @param max
	 *        the most credit to take
	 * @return the credit item, or {@code null} if there is no credit
	 */
	private @Nullable SnfInvoiceItem claimCreditItem(SnfInvoice invoice, BigDecimal max) {
		final BigDecimal credit = accountDao.claimAccountBalanceCredit(invoice.getAccountId(), max);
		if ( credit.compareTo(BigDecimal.ZERO) <= 0 ) {
			return null;
		}
		final AccountBalance balance = accountDao.getBalanceForUser(invoice.getUserId());
		return (balance != null ? creditItem(invoice, credit, balance.getAvailableCredit()) : null);
	}

	/**
	 * Get the item {@link #claimCreditItem(SnfInvoice, BigDecimal)} would
	 * return, but leave the credit in the balance of the account.
	 *
	 * <p>
	 * Dry runs use this, as they must not change anything and can be in a
	 * read-only transaction.
	 * </p>
	 *
	 * @param invoice
	 *        the invoice
	 * @param max
	 *        the most credit to use
	 * @return the credit item, or {@code null} if there is no credit
	 */
	private @Nullable SnfInvoiceItem previewCreditItem(SnfInvoice invoice, BigDecimal max) {
		final AccountBalance balance = accountDao.getBalanceForUser(invoice.getUserId());
		if ( balance == null ) {
			return null;
		}
		final BigDecimal available = balance.getAvailableCredit();
		final BigDecimal credit = available.min(max);
		if ( credit.compareTo(BigDecimal.ZERO) <= 0 ) {
			return null;
		}
		return creditItem(invoice, credit, available.subtract(credit));
	}

	private SnfInvoiceItem creditItem(SnfInvoice invoice, BigDecimal credit,
			BigDecimal remainingCredit) {
		final SnfInvoiceItem item = SnfInvoiceItem.newItem(invoice, InvoiceItemType.Credit,
				accountCreditKey, BigDecimal.ONE, credit.negate());
		item.setMetadata(Map.of(META_AVAILABLE_CREDIT, remainingCredit.toPlainString()));
		return item;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public @Nullable SnfConsolidatedInvoice generateConsolidatedInvoice(InvoiceConsolidationGroup group,
			YearMonth month, SnfInvoicingSystem.InvoiceGenerationOptions options) {
		requireNonNullArgument(group, "group");
		requireNonNullArgument(month, "month");
		final boolean dryRun = (options != null && options.isDryRun());
		final LocalDate startDate = month.atDay(1);
		final LocalDate endDate = month.plusMonths(1).atDay(1);
		final Long primaryUserId = group.primaryUserId();

		final Account primary = accountDao.getForUser(primaryUserId, endDate);
		if ( primary == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, primaryUserId);
		}
		if ( !dryRun ) {
			requireConsolidatedInvoiceDao();

			// generate one group month at a time, so a duplicate task cannot invoice an account twice
			accountDao.lockAccount(primary.getAccountId());
		}

		final List<SnfInvoice> invoices = new ArrayList<>(group.userIds().size());
		for ( Long userId : group.userIds() ) {
			if ( !dryRun ) {
				final Account account = accountDao.getForUser(userId, endDate);
				if ( account == null ) {
					throw new AuthorizationException(Reason.UNKNOWN_OBJECT, userId);
				}
				final SnfInvoice existing = findInvoiceForPeriod(account.id(), startDate, endDate);
				if ( existing != null ) {
					log.info("Not consolidating invoice {} of user {} for month {}: already generated.",
							existing.getInvoiceId(), userId, month);
					continue;
				}
			}
			final SnfInvoice invoice = generateInvoice(userId, startDate, endDate, options);
			if ( invoice != null ) {
				invoices.add(invoice);
			}
		}
		if ( invoices.isEmpty() ) {
			log.info("No invoices generated for the invoice consolidation group of user {} for month {}",
					primaryUserId, month);
			return null;
		}

		final SnfConsolidatedInvoice invoice = newConsolidatedInvoice(primary, startDate, endDate,
				invoices);

		// for dryRun support, we generate a negative invoice ID
		final UserLongCompositePK invoicePk = (dryRun
				? new UserLongCompositePK(primaryUserId, DRAFT_INVOICE_ID)
				: requireConsolidatedInvoiceDao().save(invoice));
		final SnfConsolidatedInvoice result = invoice.copyWithId(invoicePk);

		log.info("Generated consolidated invoice for user {} for month {}: {}", primaryUserId, month,
				result);

		return result;
	}

	private static SnfConsolidatedInvoice newConsolidatedInvoice(Account primary, LocalDate startDate,
			LocalDate endDate, List<SnfInvoice> invoices) {
		final SnfConsolidatedInvoice invoice = new SnfConsolidatedInvoice(primary.getAccountId(),
				primary.getUserId(), Instant.now(), startDate, endDate, primary.getCurrencyCode());
		invoice.setAddress(primary.getAddress());
		invoice.setInvoices(invoices);
		return invoice;
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable SnfConsolidatedInvoice previewConsolidatedInvoice(InvoiceConsolidationGroup group,
			YearMonth month, List<SnfInvoice> invoices) {
		requireNonNullArgument(group, "group");
		requireNonNullArgument(month, "month");
		requireNonNullArgument(invoices, "invoices");
		if ( invoices.isEmpty() ) {
			return null;
		}
		final LocalDate startDate = month.atDay(1);
		final LocalDate endDate = month.plusMonths(1).atDay(1);
		final Long primaryUserId = group.primaryUserId();
		final Account primary = accountDao.getForUser(primaryUserId, endDate);
		if ( primary == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, primaryUserId);
		}
		return newConsolidatedInvoice(primary, startDate, endDate, invoices)
				.copyWithId(new UserLongCompositePK(primaryUserId, DRAFT_INVOICE_ID));
	}

	private SnfConsolidatedInvoiceDao requireConsolidatedInvoiceDao() {
		final SnfConsolidatedInvoiceDao dao = this.consolidatedInvoiceDao;
		if ( dao == null ) {
			throw new UnsupportedOperationException("No consolidated invoice DAO is available.");
		}
		return dao;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public boolean deliverInvoice(final UserLongCompositePK invoiceId) {
		// get account
		final Account account = accountDao.getForUser(invoiceId.getUserId());
		if ( account == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, invoiceId.getUserId());
		}

		final SnfInvoice invoice = invoiceDao.get(invoiceId);
		if ( invoice == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, invoiceId);
		}

		SnfInvoiceDeliverer deliverer = invoiceDeliverer();
		if ( deliverer == null ) {
			String msg = format("No invoice delivery service available to delivery invoice %d",
					invoiceId.getEntityId());
			log.error(msg);
			throw new RepeatableTaskException(msg);
		}

		// TODO: support configuration for account
		return awaitDelivery(deliverer.deliverInvoice(invoice, account, null));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable SnfConsolidatedInvoice getConsolidatedInvoice(UserLongCompositePK invoiceId) {
		final SnfConsolidatedInvoice invoice = requireConsolidatedInvoiceDao().get(invoiceId);
		if ( invoice != null ) {
			invoice.setInvoices(accountInvoices(invoice));
		}
		return invoice;
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<SnfConsolidatedInvoice, UserLongCompositePK> findFilteredConsolidatedInvoices(
			SnfConsolidatedInvoiceFilter filter, @Nullable List<SortDescriptor> sorts,
			@Nullable Long offset, @Nullable Integer max) {
		final SnfConsolidatedInvoiceDao dao = this.consolidatedInvoiceDao;
		if ( dao == null ) {
			return new BasicFilterResults<>(List.of(), 0L, 0L, 0);
		}
		final FilterResults<SnfConsolidatedInvoice, UserLongCompositePK> results = dao
				.findFiltered(requireNonNullArgument(filter, "filter"), sorts, offset, max);
		for ( SnfConsolidatedInvoice invoice : results ) {
			invoice.setInvoices(accountInvoices(invoice));
		}
		return results;
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable SnfConsolidatedInvoice findConsolidatedInvoiceForInvoice(
			UserLongCompositePK invoiceId) {
		final SnfConsolidatedInvoiceDao dao = this.consolidatedInvoiceDao;
		if ( dao == null ) {
			return null;
		}
		final FilterResults<SnfConsolidatedInvoice, UserLongCompositePK> results = dao.findFiltered(
				SnfConsolidatedInvoiceFilter.forInvoice(
						requireNonNullArgument(invoiceId.getEntityId(), "invoiceId.entityId")),
				null, null, null);
		final Iterator<SnfConsolidatedInvoice> itr = (results != null ? results.iterator() : null);
		return (itr != null && itr.hasNext() ? itr.next() : null);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public boolean deliverConsolidatedInvoice(final UserLongCompositePK invoiceId) {
		// get primary account
		final Account account = accountDao.getForUser(invoiceId.getUserId());
		if ( account == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, invoiceId.getUserId());
		}

		final SnfConsolidatedInvoice invoice = getConsolidatedInvoice(invoiceId);
		if ( invoice == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, invoiceId);
		}

		SnfInvoiceDeliverer deliverer = invoiceDeliverer();
		if ( deliverer == null ) {
			String msg = format(
					"No invoice delivery service available to delivery consolidated invoice %d",
					invoiceId.getEntityId());
			log.error(msg);
			throw new RepeatableTaskException(msg);
		}

		return awaitDelivery(deliverer.deliverConsolidatedInvoice(invoice, account, null));
	}

	private boolean awaitDelivery(CompletableFuture<Result<Object>> future) {
		try {
			final int maxSeconds = getDeliveryTimeoutSecs();
			Result<Object> result;
			if ( maxSeconds > 0 ) {
				result = future.get(maxSeconds, TimeUnit.SECONDS);
			} else {
				result = future.get();
			}
			return (result != null && result.getSuccess() != null && result.getSuccess());
		} catch ( TimeoutException e ) {
			throw new RepeatableTaskException("Timeout delivering invoice", e);
		} catch ( Exception e ) {
			Throwable root = e;
			while ( root.getCause() != null ) {
				root = root.getCause();
			}
			if ( root instanceof IOException ) {
				throw new RepeatableTaskException("Communication error delivering invoice.", e);
			}
			if ( e instanceof RuntimeException re ) {
				throw re;
			}
			throw new RuntimeException(e);
		}
	}

	private @Nullable SnfInvoiceDeliverer invoiceDeliverer() {
		Iterable<SnfInvoiceDeliverer> iterable = getDeliveryServices();
		Iterator<SnfInvoiceDeliverer> itr = (iterable != null ? iterable.iterator() : null);
		return (itr != null && itr.hasNext() ? itr.next() : null);
	}

	@Override
	public MessageSource messageSourceForInvoice(SnfInvoice invoice) {
		requireNonNullArgument(invoice, "invoice");
		final Instant version = invoice.getStartDate().atStartOfDay(invoice.getTimeZone()).toInstant();
		return messageSourceForDate(version);
	}

	@Override
	public MessageSource messageSourceForDate(Instant date) {
		return new VersionedMessageDaoMessageSource(messageDao, MESSAGE_BUNDLE_NAMES, date,
				messageCache);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Resource renderInvoice(SnfInvoice invoice, MimeType outputType, Locale locale) {
		TemplateRenderer renderer = renderer(invoice, outputType, locale);
		VersionedMessageDaoMessageSource messageSource = (VersionedMessageDaoMessageSource) messageSourceForInvoice(
				invoice);
		LocalizedInvoice localizedInvoice = localizedInvoice(
				invoiceForSnfInvoice(invoice, messageSource, locale), renderer, locale);
		Properties messages = messageSource.propertiesForLocale(locale);
		Map<String, Object> parameters = new LinkedHashMap<>(4);
		parameters.put("invoice", localizedInvoice);
		parameters.put("address", invoice.getAddress());
		parameters.put("messages", messages);
		try (ByteArrayOutputStream out = new ByteArrayOutputStream(4096)) {
			renderer.render(locale, outputType, parameters, out);
			return invoiceResource(out.toByteArray(), invoice, messageSource, outputType, locale);
		} catch ( IOException e ) {
			throw new RuntimeException(e);
		}
	}

	/**
	 * Localize an invoice for a renderer.
	 *
	 * <p>
	 * The fonts of a PDF do not have the letters of all languages. The dates in
	 * such a language are formatted with numbers only.
	 * </p>
	 */
	private static LocalizedInvoice localizedInvoice(Invoice invoice, TemplateRenderer renderer,
			Locale locale) {
		return new LocalizedInvoice(invoice, locale,
				renderer instanceof HtmlToPdfTemplateRenderer ? HtmlToPdfTemplateRenderer::canDisplay
						: null);
	}

	private Resource invoiceResource(byte[] data, SnfInvoice invoice, MessageSource messageSource,
			MimeType outputType, Locale locale) {
		Object[] filenameArgs = new Object[] {
				invoiceNumber(invoice.getInvoiceId(), messageSource, locale),
				YearMonth.from(invoice.getStartDate()).toString(), fileExtension(outputType) };
		String filename = messageSource.getMessage("invoice.filename", filenameArgs,
				"SolarNetwork Invoice {0} - {1}{2}", locale);
		return namedResource(data, filename);
	}

	private static @Nullable String invoiceNumber(Long invoiceId, MessageSource messageSource,
			Locale locale) {
		return (DRAFT_INVOICE_ID.equals(invoiceId)
				? messageSource.getMessage("draftInvoice", null, "DRAFT", locale)
				: SnfBillingUtils.invoiceNumForId(invoiceId));
	}

	private static String fileExtension(MimeType outputType) {
		if ( outputType.isCompatibleWith(MimeType.valueOf("application/pdf")) ) {
			return ".pdf";
		}
		return "." + outputType.getSubtype();
	}

	private static Resource namedResource(byte[] data, @Nullable String filename) {
		return new ByteArrayResource(data) {

			@Override
			public @Nullable String getFilename() {
				return filename;
			}

		};
	}

	@Override
	public MessageSource messageSourceForConsolidatedInvoice(SnfConsolidatedInvoice invoice) {
		requireNonNullArgument(invoice, "invoice");
		final ZoneId zone = invoice.getTimeZone();
		final Instant version = invoice.getStartDate().atStartOfDay(zone != null ? zone : UTC)
				.toInstant();
		return messageSourceForDate(version);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Resource renderConsolidatedInvoice(SnfConsolidatedInvoice invoice, MimeType outputType,
			Locale locale, boolean summaryOnly) {
		final TemplateRenderer renderer = consolidatedRenderer(invoice, outputType, locale);
		final List<SnfInvoice> accountInvoices = accountInvoices(invoice);
		final List<Invoice> invoices = new ArrayList<>(accountInvoices.size());
		final List<ConsolidatedInvoiceAccount> accounts = new ArrayList<>(accountInvoices.size());
		for ( SnfInvoice accountInvoice : accountInvoices ) {
			// each account invoice is localized with its own messages, as when rendered alone
			final InvoiceImpl accountInvoiceImpl = invoiceForSnfInvoice(accountInvoice,
					messageSourceForInvoice(accountInvoice), locale);
			invoices.add(accountInvoiceImpl);
			accounts.add(new ConsolidatedInvoiceAccount(accountInvoice.getAccountId(),
					localizedInvoice(accountInvoiceImpl, renderer, locale),
					nonnull(accountInvoice.getAddress(), "Account invoice address")));
		}
		final VersionedMessageDaoMessageSource messageSource = (VersionedMessageDaoMessageSource) messageSourceForConsolidatedInvoice(
				invoice);
		final LocalizedInvoice localizedInvoice = localizedInvoice(
				new ConsolidatedInvoiceImpl(invoice, invoices), renderer, locale);
		final Properties messages = messageSource.propertiesForLocale(locale);
		final Map<String, Object> parameters = new LinkedHashMap<>(8);
		parameters.put("invoice", localizedInvoice);
		parameters.put("address", invoice.getAddress());
		parameters.put(ACCOUNTS_PARAM, accounts);
		parameters.put("messages", messages);
		parameters.put(SUMMARY_ONLY_PARAM, summaryOnly);
		try (ByteArrayOutputStream out = new ByteArrayOutputStream(4096)) {
			renderer.render(locale, outputType, parameters, out);
			Object[] filenameArgs = new Object[] {
					invoiceNumber(invoice.getInvoiceId(), messageSource, locale),
					YearMonth.from(invoice.getStartDate()).toString(), fileExtension(outputType) };
			String filename = messageSource.getMessage("consolidatedInvoice.filename", filenameArgs,
					"SolarNetwork Consolidated Invoice {0} - {1}{2}", locale);
			return namedResource(out.toByteArray(), filename);
		} catch ( IOException e ) {
			throw new RuntimeException(e);
		}
	}

	private List<SnfInvoice> accountInvoices(SnfConsolidatedInvoice invoice) {
		final List<SnfInvoice> invoices = invoice.getInvoices();
		if ( invoices != null ) {
			return invoices;
		}
		final List<UserLongCompositePK> invoiceIds = invoice.getInvoiceIds();
		if ( invoiceIds == null ) {
			return List.of();
		}
		final List<SnfInvoice> result = new ArrayList<>(invoiceIds.size());
		for ( UserLongCompositePK invoiceId : invoiceIds ) {
			SnfInvoice accountInvoice = invoiceDao.get(invoiceId);
			if ( accountInvoice == null ) {
				throw new IllegalStateException(
						"Account invoice %s of consolidated invoice %s not found.".formatted(invoiceId,
								invoice.getId()));
			}
			result.add(accountInvoice);
		}
		return result;
	}

	private TemplateRenderer consolidatedRenderer(SnfConsolidatedInvoice invoice, MimeType mimeType,
			Locale locale) {
		final List<SnfConsolidatedInvoiceRendererResolver> resolvers = consolidatedRendererResolvers;
		if ( resolvers != null ) {
			for ( SnfConsolidatedInvoiceRendererResolver resolver : resolvers ) {
				TemplateRenderer r = resolver.rendererForConsolidatedInvoice(invoice, mimeType, locale);
				if ( r != null ) {
					return r;
				}
			}
		}
		String msg = String.format("MIME %s not supported for consolidated invoice rendering.",
				mimeType);
		throw new IllegalArgumentException(msg);
	}

	/**
	 * Resolve tax codes for a given invoice.
	 *
	 * <p>
	 * This implementation creates tax zone names out of the invoice's address,
	 * with the following patterns:
	 * </p>
	 *
	 * <ol>
	 * <li><code>country</code> via {@link Address#getCountry()} (required)</li>
	 * <li><code>country.state</code> via {@link Address#getCountry()} and
	 * {@link Address#getStateOrProvince()} (only if state available)</li>
	 * </ol>
	 *
	 * <p>
	 * The tax date is resolved as the invoice's start date, or the current date
	 * if that is not available.
	 * </p>
	 *
	 * {@inheritDoc}
	 */
	@Override
	public TaxCodeFilter taxCodeFilterForInvoice(final SnfInvoice invoice) {
		final SnfTaxCodeResolver service = this.taxCodeResolver;
		if ( service != null ) {
			return service.taxCodeFilterForInvoice(invoice);
		}
		if ( invoice == null ) {
			throw new IllegalArgumentException("The invoice argument must be provided.");
		}
		final Address addr = invoice.getAddress();
		if ( addr == null ) {
			throw new IllegalArgumentException("The invoice must provide an address.");
		}
		if ( addr.getCountry() == null || addr.getCountry().trim().isEmpty() ) {
			throw new IllegalArgumentException("The address must provide a country.");
		}
		final List<String> zones = new ArrayList<>(2);
		zones.add(addr.getCountry());
		if ( addr.getStateOrProvince() != null && !addr.getStateOrProvince().trim().isEmpty() ) {
			zones.add(String.format("%s.%s", addr.getCountry(), addr.getStateOrProvince()));
		}

		ZoneId tz = invoice.getTimeZone();
		if ( tz == null ) {
			throw new IllegalArgumentException("The invoice must provide a time zone.");
		}

		TaxCodeFilter filter = new TaxCodeFilter();
		filter.setZones(zones.toArray(String[]::new));

		LocalDate date = invoice.getStartDate();
		if ( date == null ) {
			date = LocalDate.now(UTC);
		}
		filter.setDate(date.atStartOfDay(tz).toInstant());
		return filter;
	}

	private TemplateRenderer renderer(SnfInvoice invoice, MimeType mimeType, Locale locale) {
		if ( rendererResolvers != null ) {
			for ( SnfInvoiceRendererResolver resolver : rendererResolvers ) {
				TemplateRenderer r = resolver.rendererForInvoice(invoice, mimeType, locale);
				if ( r != null ) {
					return r;
				}
			}
		}
		String msg = String.format("MIME %s not supported for invoice rendering.", mimeType);
		throw new IllegalArgumentException(msg);
	}

	/**
	 * Compute the set of tax items for a given invoice.
	 *
	 * <p>
	 * Existing tax items are ignored in the given invoice. The invoice is not
	 * mutated in any way.
	 * </p>
	 *
	 * <p>
	 * Tax is computed on each item amount rounded to cents, as items are saved,
	 * with only the total of each tax code rounded.
	 * </p>
	 *
	 * @param invoice
	 *        the invoice to compute tax items for
	 * @return the list of tax items, never {@code null}
	 */
	public List<SnfInvoiceItem> computeInvoiceTaxItems(final SnfInvoice invoice) {
		final SnfTaxCodeResolver taxResolver = (taxCodeResolver != null ? taxCodeResolver : this);
		final TaxCodeFilter taxFilter = taxResolver.taxCodeFilterForInvoice(invoice);
		final List<SnfInvoiceItem> taxItems = new ArrayList<>(8);
		if ( taxFilter != null ) {
			FilterResults<TaxCode, Long> taxes = taxCodeDao.findFiltered(taxFilter);
			if ( taxes != null && taxes.getReturnedResultCount() > 0 ) {
				Map<String, BigDecimal> taxAmounts = new LinkedHashMap<>(taxes.getReturnedResultCount());
				final Set<SnfInvoiceItem> items = invoice.getItems();
				if ( items != null ) {
					for ( SnfInvoiceItem item : items ) {
						final InvoiceItemType itemType = item.getItemType();
						if ( itemType == InvoiceItemType.Tax ) {
							continue;
						}
						final String itemKey = item.getKey();
						final BigDecimal itemAmount = item.getAmount();
						if ( itemKey == null || itemAmount == null ) {
							continue;
						}
						final BigDecimal savedAmount = roundedAmount(itemAmount);
						for ( TaxCode tax : taxes ) {
							final String taxCode = tax.getCode();
							final BigDecimal taxRate = tax.getRate();
							if ( taxCode == null || taxRate == null ) {
								continue;
							}
							if ( itemKey.equalsIgnoreCase(tax.getItemKey()) ) {
								taxAmounts.merge(taxCode, taxRate.multiply(savedAmount),
										BigDecimal::add);
							}
						}
					}
				}
				for ( Map.Entry<String, BigDecimal> me : taxAmounts.entrySet() ) {
					SnfInvoiceItem taxItem = newItem(invoice, InvoiceItemType.Tax, me.getKey(),
							BigDecimal.ONE, roundedAmount(me.getValue()));
					taxItems.add(taxItem);
				}
			}
		}
		return taxItems;
	}

	/**
	 * Get the item key for datum properties input usage.
	 *
	 * @return the key; defaults to {@link NodeUsages#DATUM_PROPS_IN_KEY}
	 */
	public final String getDatumPropertiesInKey() {
		return datumPropertiesInKey;
	}

	/**
	 * Set the item key for datum properties input usage.
	 *
	 * @param datumPropertiesInKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 */
	public final void setDatumPropertiesInKey(String datumPropertiesInKey) {
		this.datumPropertiesInKey = requireNonNullArgument(datumPropertiesInKey, "datumPropertiesInKey");
	}

	/**
	 * Get the item key for datum output usage.
	 *
	 * @return the key; defaults to {@link NodeUsages#DATUM_OUT_KEY}
	 */
	public final String getDatumOutKey() {
		return datumOutKey;
	}

	/**
	 * Set the item key for datum output usage.
	 *
	 * @param datumOutKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 */
	public final void setDatumOutKey(String datumOutKey) {
		this.datumOutKey = requireNonNullArgument(datumOutKey, "datumOutKey");
	}

	/**
	 * Get the item key for datum days stored usage.
	 *
	 * @return the key; defaults to {@link NodeUsages#DATUM_DAYS_STORED_KEY}
	 */
	public final String getDatumDaysStoredKey() {
		return datumDaysStoredKey;
	}

	/**
	 * Set the item key for datum days stored usage.
	 *
	 * @param datumDaysStoredKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 */
	public final void setDatumDaysStoredKey(String datumDaysStoredKey) {
		this.datumDaysStoredKey = requireNonNullArgument(datumDaysStoredKey, "datumDaysStoredKey");
	}

	/**
	 * Get the instructions issued key.
	 *
	 * @return the key
	 * @since 1.3
	 */
	public final String getInstructionsIssuedKey() {
		return instructionsIssuedKey;
	}

	/**
	 * Set the instructions issued key.
	 *
	 * @param instructionsIssuedKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.3
	 */
	public final void setInstructionsIssuedKey(String instructionsIssuedKey) {
		this.instructionsIssuedKey = requireNonNullArgument(instructionsIssuedKey,
				"instructionsIssuedKey");
	}

	/**
	 * Get the item key for SolarFlux data in.
	 *
	 * @return the key, never {@code null}; defaults to
	 *         {@link NodeUsages#FLUX_DATA_IN_KEY}
	 * @since 1.5
	 */
	public final String getFluxDataInKey() {
		return fluxDataInKey;
	}

	/**
	 * Get the item key for SolarFlux data in.
	 *
	 * @param fluxDataInKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.5
	 */
	public final void setFluxDataInKey(String fluxDataInKey) {
		this.fluxDataInKey = requireNonNullArgument(fluxDataInKey, "fluxDataInKey");
	}

	/**
	 * Get the item key for SolarFlux data out.
	 *
	 * @return the key, never {@code null}; defaults to
	 *         {@link NodeUsages#FLUX_DATA_OUT_KEY}
	 * @since 1.5
	 */
	public final String getFluxDataOutKey() {
		return fluxDataOutKey;
	}

	/**
	 * Set the item key for SolarFlux data out.
	 *
	 * @param fluxDataOutKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.5
	 */
	public final void setFluxDataOutKey(String fluxDataOutKey) {
		this.fluxDataOutKey = requireNonNullArgument(fluxDataOutKey, "fluxDataOutKey");
	}

	/**
	 * Get the item key for OCPP chargers.
	 *
	 * @return the key, never {@code null}; defaults to
	 *         {@link NodeUsages#OCPP_CHARGERS_KEY}
	 * @since 1.1
	 */
	public final String getOcppChargersKey() {
		return ocppChargersKey;
	}

	/**
	 * Set the item key for OCPP chargers.
	 *
	 * @param ocppChargersKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.1
	 */
	public final void setOcppChargersKey(String ocppChargersKey) {
		this.ocppChargersKey = requireNonNullArgument(ocppChargersKey, "ocppChargersKey");
	}

	/**
	 * Get the item key for OSCP Capacity Groups.
	 *
	 * @return the key, never {@code null}; defaults to
	 *         {@link NodeUsages#OSCP_CAPACITY_GROUPS_KEY}
	 * @since 1.1
	 */
	public final String getOscpCapacityGroupsKey() {
		return oscpCapacityGroupsKey;
	}

	/**
	 * Set the item key for OSCP Capacity Groups.
	 *
	 * @param oscpCapacityGroupsKey
	 *        the oscpCapacityGroupsKey to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.1
	 */
	public final void setOscpCapacityGroupsKey(String oscpCapacityGroupsKey) {
		this.oscpCapacityGroupsKey = requireNonNullArgument(oscpCapacityGroupsKey,
				"oscpCapacityGroupsKey");
	}

	/**
	 * Get the item key for OSCP Capacity.
	 *
	 * @return the key, never {@code null}; defaults to
	 *         {@link NodeUsages#OSCP_CAPACITY_KEY}
	 * @since 1.4
	 */
	public final String getOscpCapacityKey() {
		return oscpCapacityKey;
	}

	/**
	 * Set the item key for OSCP Capacity.
	 *
	 * @param oscpCapacityKey
	 *        the oscpCapacityKey to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.4
	 */
	public final void setOscpCapacityKey(String oscpCapacityKey) {
		this.oscpCapacityKey = requireNonNullArgument(oscpCapacityKey, "oscpCapacityKey");
	}

	/**
	 * Get the item key for DNP3 Data Points.
	 *
	 * @return the key, never {@code null}; defaults to
	 *         {@link NodeUsages#DNP3_DATA_POINTS_KEY}
	 * @since 1.2
	 */
	public final String getDnp3DataPointsKey() {
		return dnp3DataPointsKey;
	}

	/**
	 * Set the item key for DNP3 Data Points.
	 *
	 * @param dnp3DataPointsKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.2
	 */
	public final void setDnp3DataPointsKey(String dnp3DataPointsKey) {
		this.dnp3DataPointsKey = requireNonNullArgument(dnp3DataPointsKey, "dnp3DataPointsKey");
	}

	/**
	 * Get the item key for OAuth client credentials.
	 *
	 * @return the key, never {@code null}; defaults to
	 *         {@link NodeUsages#OAUTH_CLIENT_CREDENTIALS_KEY}
	 * @since 1.5
	 */
	public final String getOauthClientCredentialsKey() {
		return oauthClientCredentialsKey;
	}

	/**
	 * Set the item key for OAuth client credentials.
	 *
	 * @param oauthClientCredentialsKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.5
	 */
	public final void setOauthClientCredentialsKey(String oauthClientCredentialsKey) {
		this.oauthClientCredentialsKey = requireNonNullArgument(oauthClientCredentialsKey,
				"oauthClientCredentialsKey");
	}

	/**
	 * Get the item key for Cloud Integrations data.
	 *
	 * @return the key, never {@code null}; defaults to
	 *         {@link NodeUsages#CLOUD_INTEGRATIONS_DATA_KEY}
	 * @since 1.6
	 */
	public final String getCloudIntegrationsDataKey() {
		return cloudIntegrationsDataKey;
	}

	/**
	 * Set the item key for Cloud Integrations data.
	 *
	 * @param cloudIntegrationsDataKey
	 *        the key to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 * @since 1.6
	 */
	public final void setCloudIntegrationsDataKey(String cloudIntegrationsDataKey) {
		this.cloudIntegrationsDataKey = requireNonNullArgument(cloudIntegrationsDataKey,
				"cloudIntegrationsDataKey");
	}

	/**
	 * Get the item key for account credit.
	 *
	 * @return the key; defaults to {@link AccountBalance#ACCOUNT_CREDIT_KEY}
	 */
	public final String getAccountCreditKey() {
		return accountCreditKey;
	}

	/**
	 * Set the item key for account credit.
	 *
	 * @param accountCreditKey
	 *        the accountCreditKey to set
	 * @throws IllegalArgumentException
	 *         if the argument is {@code null}
	 */
	public final void setAccountCreditKey(String accountCreditKey) {
		this.accountCreditKey = requireNonNullArgument(accountCreditKey, "accountCreditKey");
	}

	/**
	 * Get the optional tax code resolver service to use.
	 *
	 * <p>
	 * If this property is not configured or the service is not available at
	 * runtime, this class will act as its own resolver.
	 * </p>
	 *
	 * @return the service
	 */
	public final @Nullable SnfTaxCodeResolver getTaxCodeResolver() {
		return taxCodeResolver;
	}

	/**
	 * Set the optional tax code resolver service to use.
	 *
	 * @param taxCodeResolver
	 *        the service to set
	 */
	public final void setTaxCodeResolver(@Nullable SnfTaxCodeResolver taxCodeResolver) {
		this.taxCodeResolver = taxCodeResolver;
	}

	/**
	 * Get the consolidated invoice DAO.
	 *
	 * @return the DAO, or {@code null} if consolidated invoices are not
	 *         supported
	 * @since 2.2
	 */
	public final @Nullable SnfConsolidatedInvoiceDao getConsolidatedInvoiceDao() {
		return consolidatedInvoiceDao;
	}

	/**
	 * Set the consolidated invoice DAO.
	 *
	 * @param consolidatedInvoiceDao
	 *        the DAO to set, or {@code null} if consolidated invoices are not
	 *        supported
	 * @since 2.2
	 */
	public final void setConsolidatedInvoiceDao(
			@Nullable SnfConsolidatedInvoiceDao consolidatedInvoiceDao) {
		this.consolidatedInvoiceDao = consolidatedInvoiceDao;
	}

	/**
	 * Get the optional message cache.
	 *
	 * @return the cache
	 */
	public final @Nullable Cache<String, VersionedMessages> getMessageCache() {
		return messageCache;
	}

	/**
	 * Set the optional message cache.
	 *
	 * @param messageCache
	 *        the cache to set
	 */
	public final void setMessageCache(@Nullable Cache<String, VersionedMessages> messageCache) {
		this.messageCache = messageCache;
	}

	/**
	 * Get the invoice delivery services.
	 *
	 * @return the services
	 */
	public final @Nullable List<SnfInvoiceDeliverer> getDeliveryServices() {
		return deliveryServices;
	}

	/**
	 * Set the invoice delivery services.
	 *
	 * @param deliveryServices
	 *        the services to set
	 */
	public final void setDeliveryServices(@Nullable List<SnfInvoiceDeliverer> deliveryServices) {
		this.deliveryServices = deliveryServices;
	}

	/**
	 * Get the invoice renderer resolver services.
	 *
	 * @return the services
	 */
	public final @Nullable List<SnfInvoiceRendererResolver> getRendererResolvers() {
		return rendererResolvers;
	}

	/**
	 * Set the invoice renderer resolver services.
	 *
	 * @param rendererResolvers
	 *        the services to set
	 */
	public final void setRendererResolvers(
			@Nullable List<SnfInvoiceRendererResolver> rendererResolvers) {
		this.rendererResolvers = rendererResolvers;
	}

	/**
	 * Get the consolidated invoice renderer resolver services.
	 *
	 * @return the services
	 * @since 2.2
	 */
	public final @Nullable List<SnfConsolidatedInvoiceRendererResolver> getConsolidatedRendererResolvers() {
		return consolidatedRendererResolvers;
	}

	/**
	 * Set the consolidated invoice renderer resolver services.
	 *
	 * @param consolidatedRendererResolvers
	 *        the services to set
	 * @since 2.2
	 */
	public final void setConsolidatedRendererResolvers(
			@Nullable List<SnfConsolidatedInvoiceRendererResolver> consolidatedRendererResolvers) {
		this.consolidatedRendererResolvers = consolidatedRendererResolvers;
	}

	/**
	 * Get the maximum amount of time to wait for invoice delivery to complete,
	 * in seconds.
	 *
	 * @return the timeout, in seconds
	 */
	public final int getDeliveryTimeoutSecs() {
		return deliveryTimeoutSecs;
	}

	/**
	 * Set the maximum amount of time to wait for invoice delivery to complete.
	 *
	 * @param deliveryTimeoutSecs
	 *        the timeout to set, in seconds, or {@literal 0} for no timeout
	 */
	public final void setDeliveryTimeoutSecs(int deliveryTimeoutSecs) {
		this.deliveryTimeoutSecs = deliveryTimeoutSecs;
	}

}
