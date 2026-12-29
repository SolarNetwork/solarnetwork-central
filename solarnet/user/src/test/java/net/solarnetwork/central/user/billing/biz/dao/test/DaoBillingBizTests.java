/* ==================================================================
 * DaoBillingBizTests.java - 25/08/2017 3:28:09 PM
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

package net.solarnetwork.central.user.billing.biz.dao.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.util.MimeTypeUtils;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.test.CommonTestUtils;
import net.solarnetwork.central.user.billing.biz.BillingBiz;
import net.solarnetwork.central.user.billing.biz.BillingSystem;
import net.solarnetwork.central.user.billing.biz.dao.DaoBillingBiz;
import net.solarnetwork.central.user.billing.domain.BasicInvoiceGenerationOptions;
import net.solarnetwork.central.user.billing.domain.BillingDataConstants;
import net.solarnetwork.central.user.billing.domain.Invoice;
import net.solarnetwork.central.user.billing.domain.InvoiceFilterCommand;
import net.solarnetwork.central.user.billing.domain.InvoiceMatch;
import net.solarnetwork.central.user.dao.UserDao;
import net.solarnetwork.central.user.domain.User;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;

/**
 * Test cases for the {@link DaoBillingBiz} class.
 * 
 * @author matt
 * @version 1.2
 */
@ExtendWith(MockitoExtension.class)
public class DaoBillingBizTests {

	@Mock
	private UserDao userDao;

	@Mock
	private BillingSystem system1;

	private DaoBillingBiz service;

	@BeforeEach
	public void setup() {
		List<BillingSystem> systems = new ArrayList<>(1);
		systems.add(system1);

		service = new DaoBillingBiz(userDao, systems);
	}

	@Test
	public void systemForKey_found() {
		// GIVEN
		final String key = CommonTestUtils.randomString();
		given(system1.supportsAccountingSystemKey(key)).willReturn(true);

		// WHEN
		BillingSystem result = service.billingSystemForKey(key);

		// THEN
		then(result).as("Accounting system for matching key returned").isSameAs(system1);
	}

	@Test
	public void systemForKey_notFound() {
		// GIVEN
		final String key = CommonTestUtils.randomString();
		given(system1.supportsAccountingSystemKey(key)).willReturn(false);

		// WHEN
		BillingSystem result = service.billingSystemForKey(key);

		// THEN
		then(result).as("Null returned when no matching key found").isNull();
	}

	private void givenUser(Long userId, String systemKey) {
		final User user = new User(userId, "test@localhost");
		if ( systemKey != null ) {
			user.putInternalDataValue(BillingDataConstants.ACCOUNTING_DATA_PROP, systemKey);
		}
		given(userDao.get(userId)).willReturn(user);
	}

	@Test
	public void consolidatedInvoices_delegated() {
		// GIVEN
		final Long userId = randomLong();
		final String key = randomString();
		givenUser(userId, key);
		given(system1.supportsAccountingSystemKey(key)).willReturn(true);

		final var filter = new InvoiceFilterCommand();
		filter.setUserId(userId);
		final FilterResults<InvoiceMatch, String> matches = new BasicFilterResults<>(List.of());
		given(system1.findFilteredConsolidatedInvoices(filter, null, null, null)).willReturn(matches);
		final Invoice invoice = mock(Invoice.class);
		given(system1.getConsolidatedInvoice(userId, "4", Locale.ENGLISH)).willReturn(invoice);

		// WHEN
		FilterResults<InvoiceMatch, String> findResult = service.findFilteredConsolidatedInvoices(filter,
				null, null, null);
		Invoice getResult = service.getConsolidatedInvoice(userId, "4", Locale.ENGLISH);

		// THEN
		then(findResult).as("Results from the user's billing system returned").isSameAs(matches);
		then(getResult).as("Invoice from the user's billing system returned").isSameAs(invoice);
	}

	@Test
	public void consolidatedInvoices_noBillingSystem() {
		// GIVEN
		final Long userId = randomLong();
		givenUser(userId, null);

		final var filter = new InvoiceFilterCommand();
		filter.setUserId(userId);

		// WHEN
		FilterResults<InvoiceMatch, String> findResult = service.findFilteredConsolidatedInvoices(filter,
				null, null, null);

		// THEN
		then(findResult.getReturnedResultCount()).as("No results without a billing system").isZero();
	}

	/**
	 * A way to ask for one invoice by its ID.
	 */
	@FunctionalInterface
	private interface InvoiceById {

		@Nullable
		Object get(BillingBiz biz, Long userId, String invoiceId);

	}

	private static Map<String, InvoiceById> invoicesById() {
		final Map<String, InvoiceById> result = new LinkedHashMap<>(4);
		result.put("getInvoice", (biz, userId, id) -> biz.getInvoice(userId, id, Locale.ENGLISH));
		result.put("renderInvoice", (biz, userId, id) -> biz.renderInvoice(userId, id,
				MimeTypeUtils.TEXT_HTML, Locale.ENGLISH));
		result.put("getConsolidatedInvoice",
				(biz, userId, id) -> biz.getConsolidatedInvoice(userId, id, Locale.ENGLISH));
		result.put("renderConsolidatedInvoice", (biz, userId, id) -> biz
				.renderConsolidatedInvoice(userId, id, MimeTypeUtils.TEXT_HTML, Locale.ENGLISH));
		return result;
	}

	private void thenUnknownInvoice(InvoiceById method, Long userId) {
		final String invoiceId = randomString();
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Invoice is not known")
			.isThrownBy(() -> method.get(service, userId, invoiceId))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.returns(invoiceId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@TestFactory
	public Stream<DynamicTest> invoiceById_unknown() {
		// GIVEN
		final Long userId = randomLong();
		final String key = randomString();
		givenUser(userId, key);
		given(system1.supportsAccountingSystemKey(key)).willReturn(true);

		// THEN
		return invoicesById().entrySet().stream().map(e -> DynamicTest.dynamicTest(e.getKey(),
				() -> thenUnknownInvoice(e.getValue(), userId)));
	}

	@TestFactory
	public Stream<DynamicTest> invoiceById_noBillingSystem() {
		// GIVEN
		final Long userId = randomLong();
		givenUser(userId, null);

		// THEN
		return invoicesById().entrySet().stream().map(e -> DynamicTest.dynamicTest(e.getKey(),
				() -> thenUnknownInvoice(e.getValue(), userId)));
	}

	@Test
	public void invoiceById_delegated() {
		// GIVEN
		final Long userId = randomLong();
		final String key = randomString();
		givenUser(userId, key);
		given(system1.supportsAccountingSystemKey(key)).willReturn(true);

		final Invoice invoice = mock(Invoice.class);
		given(system1.getInvoice(userId, "4", Locale.ENGLISH)).willReturn(invoice);
		final Resource rendered = new ByteArrayResource(new byte[0]);
		given(system1.renderInvoice(userId, "4", MimeTypeUtils.TEXT_HTML, Locale.ENGLISH))
				.willReturn(rendered);
		final Resource renderedConsolidated = new ByteArrayResource(new byte[0]);
		given(system1.renderConsolidatedInvoice(userId, "4", MimeTypeUtils.TEXT_HTML, Locale.ENGLISH))
				.willReturn(renderedConsolidated);

		// WHEN
		Invoice getResult = service.getInvoice(userId, "4", Locale.ENGLISH);
		Resource renderResult = service.renderInvoice(userId, "4", MimeTypeUtils.TEXT_HTML,
				Locale.ENGLISH);
		Resource renderConsolidatedResult = service.renderConsolidatedInvoice(userId, "4",
				MimeTypeUtils.TEXT_HTML, Locale.ENGLISH);

		// THEN
		then(getResult).as("Invoice from the user's billing system returned").isSameAs(invoice);
		then(renderResult).as("Rendered invoice from the user's billing system returned")
				.isSameAs(rendered);
		then(renderConsolidatedResult)
				.as("Rendered consolidated invoice from the user's billing system returned")
				.isSameAs(renderedConsolidated);
	}

	@Test
	public void preview_noBillingSystem() {
		// GIVEN
		final Long userId = randomLong();
		givenUser(userId, null);
		final var options = new BasicInvoiceGenerationOptions(false);

		// WHEN
		Invoice previewResult = service.getPreviewInvoice(userId, options, Locale.ENGLISH);
		Resource renderResult = service.previewInvoice(userId, options, MimeTypeUtils.TEXT_HTML,
				Locale.ENGLISH);

		// THEN
		then(previewResult).as("Nothing to preview without a billing system").isNull();
		then(renderResult).as("Nothing to render without a billing system").isNull();
	}

}
