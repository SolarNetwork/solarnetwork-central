/* ==================================================================
 * BillingSystemController.java - 16/08/2024 4:29:21 pm
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.api.v1;

import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.web.SwaggerUtils.ACCESS_EXTENSION;
import static net.solarnetwork.central.web.SwaggerUtils.PUBLIC_PATH_SEGMENT;
import static net.solarnetwork.domain.Result.success;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.extensions.Extension;
import io.swagger.v3.oas.annotations.extensions.ExtensionProperty;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.billing.BillingApiDocs;
import net.solarnetwork.central.reg.web.domain.billing.BillingApiExamples;
import net.solarnetwork.central.user.billing.biz.BillingBiz;
import net.solarnetwork.central.user.billing.biz.BillingSystem;
import net.solarnetwork.central.user.billing.domain.BillingSystemInfo;
import net.solarnetwork.central.user.billing.domain.NamedCostTiers;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.domain.Result;

/**
 * Web service API for public billing system information.
 *
 * @author matt
 * @version 2.2
 */
@RestController("v1BillingSystemController")
@RequestMapping(value = { "/u/sec/billing", "/api/v1/pub/user/billing", "/api/v1/sec/user/billing" })
@GlobalExceptionRestController
// @formatter:off
@Tag(name = BillingApiDocs.BILLING_TAG, description = """
		Methods to view the invoices of a billing account, to preview the invoice of a month, and to
		view the prices of SolarNetwork. Accounts can be linked, so that one of them receives a
		**consolidated** invoice in place of the invoices of each account: see the `account` methods.

		The account needs the `ROLE_BILLING` authority for the `/sec` path of these methods, which it
		gets when its billing account is registered. Without it, they get a `403` response.""",
		externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
				url = UserApiDocs.USER_API_URL))
// @formatter:on
public class BillingSystemController {

	private final BillingBiz billingBiz;

	/**
	 * Constructor.
	 *
	 * @param billingBiz
	 *        the billing biz to use
	 */
	public BillingSystemController(@Autowired(required = false) BillingBiz billingBiz) {
		super();
		this.billingBiz = billingBiz;
	}

	private BillingBiz billingBiz() {
		if ( billingBiz == null ) {
			throw new UnsupportedOperationException("Billing service not available.");
		}
		return billingBiz;
	}

	/**
	 * Get billing system info for a given system key.
	 *
	 * <p>
	 * There is no {@code params} condition here, so that a request without a
	 * {@code key} is told that it is missing. On the {@code /sec} path,
	 * {@link BillingController#billingSystemInfoForUser(Locale)} handles such a
	 * request.
	 * </p>
	 *
	 * @param key
	 *        the billing system key to look up
	 * @param locale
	 *        the desired locale
	 * @return the billing system info
	 */
	// @formatter:off
	@Operation(operationId = "billingSystemView",
			extensions = @Extension(properties = @ExtensionProperty(
					name = ACCESS_EXTENSION, value = PUBLIC_PATH_SEGMENT)),
			summary = "View a billing system",
			description = """
					View the billing system with a `key`. An unknown `key` gets a `403` response with an
					`UNKNOWN_OBJECT` message.

					On the `/sec` path the `key` can be left out, for the billing system of the user. The
					response has no `data` then, if the user has none.""",
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The billing system.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "system", summary = "Billing system",
					value = BillingApiExamples.BILLING_SYSTEM)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/systemInfo")
	public Result<BillingSystemInfo> billingSystemInfoForKey(@Parameter(
			description = "The key of the billing system. It can be left out on the `/sec` path.",
			example = "snf") @RequestParam("key") String key, Locale locale) {
		return success(billingSystemForKey(key).getInfo(locale));
	}

	private BillingSystem billingSystemForKey(String key) {
		return requireNonNullObject(billingBiz().billingSystemForKey(key), key);
	}

	/**
	 * Get billing system tiers for a given system key.
	 *
	 * @param key
	 *        the billing system key to look up
	 * @param locale
	 *        the Locale of the request
	 * @return the billing cost tiers
	 */
	// @formatter:off
	@Operation(operationId = "billingCostTierList",
			extensions = @Extension(properties = @ExtensionProperty(
					name = ACCESS_EXTENSION, value = PUBLIC_PATH_SEGMENT)),
			summary = "List prices",
			description = """
					List the prices of a billing system, now and in the past: a set of prices for each date
					on which they changed, the most recent date first. The price of the usage in a month can
					depend on its quantity. Then there is a price for each tier of quantities.

					The descriptions are in the language of the `Accept-Language` header, if a translation is
					available. An unknown `key` gets a `403` response with an `UNKNOWN_OBJECT` message.""",
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The prices.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "costs",
					summary = "Prices of posted properties, on two dates",
					value = BillingApiExamples.COST_TIERS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/costs")
	public Result<List<? extends NamedCostTiers>> billingSystemTiers(
			@Parameter(description = "The key of the billing system.",
					example = "snf") @RequestParam("key") String key,
			Locale locale) {
		return success(billingSystemForKey(key).namedCostTiers(locale));
	}

}
