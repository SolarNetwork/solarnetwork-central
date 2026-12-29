/* ==================================================================
 * InvoiceItemImpl.java - 24/07/2020 2:08:15 PM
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

package net.solarnetwork.central.user.billing.snf.domain;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.Serial;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.dao.BaseStringEntity;
import net.solarnetwork.central.user.billing.domain.InvoiceItem;
import net.solarnetwork.central.user.billing.domain.InvoiceItemUsageRecord;

/**
 * Wrap a {@link SnfInvoiceItem} as an
 * {@link net.solarnetwork.central.user.billing.domain.InvoiceItem}.
 *
 * @author matt
 * @version 2.1
 */
public class InvoiceItemImpl extends BaseStringEntity implements InvoiceItem {

	@Serial
	private static final long serialVersionUID = -2524350095967767376L;

	private final SnfInvoice invoice;
	private final SnfInvoiceItem item;
	private final @Nullable List<InvoiceItemUsageRecord> itemUsageRecords;
	private final @Nullable Map<String, Object> metadata;
	private final LocalDate startDate;
	private final LocalDate endDate;

	/**
	 * Constructor.
	 *
	 * @param invoice
	 *        the invoice to wrap
	 * @param item
	 *        the item to wrap
	 * @throws IllegalArgumentException
	 *         if {@code invoice} or {@code item} are {@code null}
	 */
	public InvoiceItemImpl(SnfInvoice invoice, SnfInvoiceItem item) {
		this(invoice, item, null);
	}

	/**
	 * Constructor.
	 *
	 * @param invoice
	 *        the invoice to wrap
	 * @param item
	 *        the item to wrap
	 * @param itemUsageRecords
	 *        the explicit usage records to use
	 * @throws IllegalArgumentException
	 *         if {@code invoice} or {@code item} are {@code null}
	 */
	public InvoiceItemImpl(SnfInvoice invoice, SnfInvoiceItem item,
			@Nullable List<InvoiceItemUsageRecord> itemUsageRecords) {
		this(invoice, item, itemUsageRecords, null);
	}

	/**
	 * Constructor.
	 *
	 * @param invoice
	 *        the invoice to wrap
	 * @param item
	 *        the item to wrap
	 * @param itemUsageRecords
	 *        the explicit usage records to use
	 * @param metadata
	 *        the explicit metadata to use, or {@code null} for the metadata of
	 *        {@code item}
	 * @throws IllegalArgumentException
	 *         if {@code invoice} or {@code item} are {@code null}
	 * @since 2.1
	 */
	public InvoiceItemImpl(SnfInvoice invoice, SnfInvoiceItem item,
			@Nullable List<InvoiceItemUsageRecord> itemUsageRecords,
			@Nullable Map<String, Object> metadata) {
		super();
		this.invoice = requireNonNullArgument(invoice, "invoice");
		this.item = requireNonNullArgument(item, "item");
		this.itemUsageRecords = itemUsageRecords;
		this.metadata = metadata;
		this.startDate = invoice.getStartDate();
		this.endDate = invoice.getEndDate();
		if ( item.getId() != null ) {
			setId(item.getId().toString());
		}
		if ( item.getCreated() != null ) {
			setCreated(item.getCreated());
		}

	}

	@Override
	public @Nullable Map<String, Object> getMetadata() {
		return (metadata != null ? metadata : item.getMetadata());
	}

	@Override
	public String getTimeZoneId() {
		return nonnull(invoice.getAddress(), "Address").getTimeZoneId();
	}

	@Override
	public String getPlanName() {
		return item.getKey();
	}

	@Override
	public String getItemType() {
		return nonnull(item.getItemType(), "itemType").toString().toUpperCase(Locale.ENGLISH);
	}

	@Override
	public String getDescription() {
		return getPlanName();
	}

	@Override
	public LocalDate getStartDate() {
		return startDate;
	}

	@Override
	public LocalDate getEndDate() {
		return endDate;
	}

	@Override
	public BigDecimal getAmount() {
		return item.getAmount();
	}

	@Override
	public String getCurrencyCode() {
		return invoice.getCurrencyCode();
	}

	@Override
	public Instant getEnded() {
		return endDate.atStartOfDay(ZoneId.of(getTimeZoneId())).toInstant();
	}

	@SuppressWarnings("unchecked")
	@Override
	public List<InvoiceItemUsageRecord> getItemUsageRecords() {
		if ( itemUsageRecords != null ) {
			return itemUsageRecords;
		}
		final Map<String, Object> metadata = getMetadata();
		if ( metadata != null && (metadata.get(SnfInvoiceItem.META_USAGE) instanceof Map) ) {
			UsageInfo usage = UsageInfo.of((Map<String, ?>) metadata.get(SnfInvoiceItem.META_USAGE),
					(List<Map<String, ?>>) metadata.get(SnfInvoiceItem.META_TIER_BREAKDOWN));
			if ( usage != null ) {
				return List.of(usage);
			}
		}
		return List.of();
	}

	@Override
	public BigDecimal getTotalUsageAmount() {
		BigDecimal result = BigDecimal.ZERO;
		List<InvoiceItemUsageRecord> items = getItemUsageRecords();
		if ( items != null ) {
			result = items.stream().map(InvoiceItemUsageRecord::getAmount).reduce(result,
					BigDecimal::add);
		}
		return result;
	}

}
