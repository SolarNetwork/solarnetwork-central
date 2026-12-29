/* ==================================================================
 * DaoBillingBiz.java - 25/08/2017 3:14:38 PM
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

package net.solarnetwork.central.user.billing.biz.dao;

import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.Resource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MimeType;
import net.solarnetwork.central.user.billing.biz.BillingBiz;
import net.solarnetwork.central.user.billing.biz.BillingSystem;
import net.solarnetwork.central.user.billing.domain.BillingDataConstants;
import net.solarnetwork.central.user.billing.domain.ConsolidatedInvoicePreviewStatus;
import net.solarnetwork.central.user.billing.domain.Invoice;
import net.solarnetwork.central.user.billing.domain.InvoiceFilter;
import net.solarnetwork.central.user.billing.domain.InvoiceGenerationOptions;
import net.solarnetwork.central.user.billing.domain.InvoiceMatch;
import net.solarnetwork.central.user.billing.domain.InvoicePreviewStatus;
import net.solarnetwork.central.user.dao.UserDao;
import net.solarnetwork.central.user.domain.User;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.SortDescriptor;

/**
 * DAO based implementation of {@link BillingBiz} that delegates responsibility
 * to the {@link BillingSystem} configured for each user.
 * 
 * @author matt
 * @version 2.6
 */
public class DaoBillingBiz implements BillingBiz {

	private final UserDao userDao;
	private final List<BillingSystem> billingSystems;

	/**
	 * Constructor.
	 * 
	 * @param userDao
	 *        the UserDao to use
	 * @param billingSystems
	 *        the billing systems
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoBillingBiz(UserDao userDao, List<BillingSystem> billingSystems) {
		super();
		this.userDao = requireNonNullArgument(userDao, "userDao");
		this.billingSystems = requireNonNullArgument(billingSystems, "billingSystems");
	}

	@Override
	public Iterable<BillingSystem> availableBillingSystems() {
		return billingSystems;
	}

	/**
	 * {@inheritDoc}
	 * 
	 * <p>
	 * This implementation returns the first available system where
	 * {@link BillingSystem#supportsAccountingSystemKey(String)} returns
	 * {@literal true} for the user's internal data
	 * {@link BillingDataConstants#ACCOUNTING_DATA_PROP} value.
	 * </p>
	 */
	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public @Nullable BillingSystem billingSystemForUser(Long userId) {
		User user = userDao.get(userId);
		if ( user != null ) {
			Object systemKey = user.getInternalDataValue(BillingDataConstants.ACCOUNTING_DATA_PROP);
			if ( systemKey != null ) {
				for ( BillingSystem bs : billingSystems ) {
					if ( bs.supportsAccountingSystemKey(systemKey.toString()) ) {
						return bs;
					}
				}
			}
		}
		return null;
	}

	@Override
	public @Nullable BillingSystem billingSystemForKey(String key) {
		for ( BillingSystem bs : billingSystems ) {
			if ( bs.supportsAccountingSystemKey(key) ) {
				return bs;
			}
		}
		return null;
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public FilterResults<InvoiceMatch, String> findFilteredInvoices(InvoiceFilter filter,
			@Nullable List<SortDescriptor> sortDescriptors, @Nullable Long offset,
			@Nullable Integer max) {
		BillingSystem system = billingSystemForUser(filter.getUserId());
		if ( system == null ) {
			return new BasicFilterResults<>(null, 0L, 0L, 0);
		}
		return system.findFilteredInvoices(filter, sortDescriptors, offset, max);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public Invoice getInvoice(Long userId, String invoiceId, Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		return requireNonNullObject(system != null ? system.getInvoice(userId, invoiceId, locale) : null,
				invoiceId);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public Resource renderInvoice(Long userId, String invoiceId, MimeType outputType, Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		return requireNonNullObject(
				system != null ? system.renderInvoice(userId, invoiceId, outputType, locale) : null,
				invoiceId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable Invoice getPreviewInvoice(Long userId, InvoiceGenerationOptions options,
			Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		if ( system == null ) {
			return null;
		}
		return system.getPreviewInvoice(userId, options, locale);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public @Nullable Resource previewInvoice(Long userId, InvoiceGenerationOptions options,
			MimeType outputType, Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		if ( system == null ) {
			return null;
		}
		return system.previewInvoice(userId, options, outputType, locale);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public FilterResults<InvoiceMatch, String> findFilteredConsolidatedInvoices(InvoiceFilter filter,
			@Nullable List<SortDescriptor> sortDescriptors, @Nullable Long offset,
			@Nullable Integer max) {
		BillingSystem system = billingSystemForUser(filter.getUserId());
		if ( system == null ) {
			return new BasicFilterResults<>(null, 0L, 0L, 0);
		}
		return system.findFilteredConsolidatedInvoices(filter, sortDescriptors, offset, max);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public Invoice getConsolidatedInvoice(Long userId, String invoiceId, Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		return requireNonNullObject(
				system != null ? system.getConsolidatedInvoice(userId, invoiceId, locale) : null,
				invoiceId);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public Resource renderConsolidatedInvoice(Long userId, String invoiceId, MimeType outputType,
			Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		return requireNonNullObject(
				system != null ? system.renderConsolidatedInvoice(userId, invoiceId, outputType, locale)
						: null,
				invoiceId);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public @Nullable Invoice getPreviewConsolidatedInvoice(Long userId, InvoiceGenerationOptions options,
			Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		if ( system == null ) {
			return null;
		}
		return system.getPreviewConsolidatedInvoice(userId, options, locale);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public @Nullable Resource previewConsolidatedInvoice(Long userId, InvoiceGenerationOptions options,
			MimeType outputType, Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		if ( system == null ) {
			return null;
		}
		return system.previewConsolidatedInvoice(userId, options, outputType, locale);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public @Nullable InvoicePreviewStatus getPreviewInvoiceStatus(Long userId,
			InvoiceGenerationOptions options, Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		if ( system == null ) {
			return null;
		}
		return system.getPreviewInvoiceStatus(userId, options, locale);
	}

	@Override
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	public @Nullable ConsolidatedInvoicePreviewStatus getPreviewConsolidatedInvoiceStatus(Long userId,
			InvoiceGenerationOptions options, Locale locale) {
		BillingSystem system = billingSystemForUser(userId);
		if ( system == null ) {
			return null;
		}
		return system.getPreviewConsolidatedInvoiceStatus(userId, options, locale);
	}

}
