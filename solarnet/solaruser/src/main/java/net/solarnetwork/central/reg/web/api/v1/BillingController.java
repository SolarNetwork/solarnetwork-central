/* ==================================================================
 * BillingController.java - 25/08/2017 7:32:16 AM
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

package net.solarnetwork.central.reg.web.api.v1;

import static java.lang.String.format;
import static java.time.temporal.ChronoField.MONTH_OF_YEAR;
import static java.time.temporal.ChronoField.YEAR;
import static net.solarnetwork.domain.Result.success;
import java.time.YearMonth;
import java.time.chrono.IsoChronology;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.SignStyle;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.billing.BillingApiDocs;
import net.solarnetwork.central.reg.web.domain.billing.BillingApiExamples;
import net.solarnetwork.central.reg.web.domain.billing.ConsolidatedInvoiceFindParameters;
import net.solarnetwork.central.reg.web.domain.billing.InvoiceFindParameters;
import net.solarnetwork.central.reg.web.domain.billing.InvoicePagedListResultResponse;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.billing.biz.BillingBiz;
import net.solarnetwork.central.user.billing.biz.BillingSystem;
import net.solarnetwork.central.user.billing.domain.BasicInvoiceGenerationOptions;
import net.solarnetwork.central.user.billing.domain.BillingSystemInfo;
import net.solarnetwork.central.user.billing.domain.ConsolidatedInvoicePreviewStatus;
import net.solarnetwork.central.user.billing.domain.Invoice;
import net.solarnetwork.central.user.billing.domain.InvoiceFilterCommand;
import net.solarnetwork.central.user.billing.domain.InvoiceMatch;
import net.solarnetwork.central.user.billing.domain.InvoicePreviewStatus;
import net.solarnetwork.central.user.billing.domain.LocalizedInvoiceInfo;
import net.solarnetwork.central.user.billing.support.LocalizedInvoice;
import net.solarnetwork.central.user.billing.support.LocalizedInvoiceMatchFilterResults;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Web service API for billing management.
 *
 * @author matt
 * @version 2.5
 */
@RestController("v1BillingController")
@RequestMapping(value = { "/u/sec/billing", "/api/v1/sec/user/billing" })
@GlobalExceptionRestController
@Tag(name = BillingApiDocs.BILLING_TAG)
public class BillingController {

	private final BillingBiz billingBiz;

	/**
	 * Constructor.
	 *
	 * @param billingBiz
	 *        the billing biz to use
	 */
	public BillingController(@Autowired(required = false) BillingBiz billingBiz) {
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
	 * Get billing system info for the current user.
	 *
	 * @param locale
	 *        the Locale of the request
	 * @return the billing system info
	 */
	// documented with the key form, in BillingSystemController
	@Operation(hidden = true)
	@RequestMapping(method = RequestMethod.GET, value = "/systemInfo", params = "!key")
	public Result<BillingSystemInfo> billingSystemInfoForUser(Locale locale) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		BillingBiz biz = billingBiz();
		BillingSystem system = biz.billingSystemForUser(userId);
		BillingSystemInfo info = (system != null ? system.getInfo(locale) : null);
		return success(info);
	}

	private static Invoice localized(Invoice result, @Nullable Locale locale) {
		if ( result instanceof LocalizedInvoiceInfo ) {
			return result;
		}
		return new LocalizedInvoice(result, (locale != null ? locale : Locale.getDefault()));
	}

	private static FilterResults<InvoiceMatch, String> localized(
			FilterResults<InvoiceMatch, String> results, @Nullable Locale locale) {
		if ( results.getReturnedResultCount() < 1 ) {
			return results;
		}
		return new LocalizedInvoiceMatchFilterResults(results,
				(locale != null ? locale : Locale.getDefault()));
	}

	private static MediaType outputType(String accept) {
		List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		return (acceptTypes.isEmpty() ? MediaType.TEXT_HTML
				: acceptTypes.getFirst().removeQualityValue());
	}

	private static @Nullable YearMonth month(@Nullable String month) {
		if ( month == null || month.isEmpty() ) {
			return null;
		}
		return MONTH_FORMAT.parse(month, YearMonth::from);
	}

	private static ResponseEntity<Resource> resourceResponse(@Nullable Resource result,
			MediaType outputType) {
		if ( result == null ) {
			return new ResponseEntity<>(HttpStatus.NOT_FOUND);
		}
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(outputType);
		if ( !outputType.isCompatibleWith(MediaType.TEXT_HTML) ) {
			// add "attachment" header with suggested file name based on invoice
			headers.set(HttpHeaders.CONTENT_DISPOSITION,
					format("attachment; filename=\"%s\"", result.getFilename()));
		}
		return new ResponseEntity<>(result, headers, HttpStatus.OK);
	}

	/**
	 * Get a single invoice with full details.
	 *
	 * @param invoiceId
	 *        the ID of the invoice to get
	 * @param userId
	 *        the optional user ID to get the invoice for; if not provided the
	 *        current actor's ID is used
	 * @param locale
	 *        the request locale
	 * @return the invoice
	 */
	// @formatter:off
	@Operation(operationId = "invoiceView",
			summary = "View an invoice",
			description = """
					View an invoice of the account, with its items and the usage of each node.

					""" + BillingApiDocs.UNKNOWN_INVOICE_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The invoice.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "invoice", summary = "Invoice",
					value = BillingApiExamples.INVOICE)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/invoices/{invoiceId}", method = RequestMethod.GET)
	public Result<Invoice> getInvoice(
			@Parameter(description = BillingApiDocs.INVOICE_ID,
					example = BillingApiDocs.INVOICE_ID_EXAMPLE) @PathVariable String invoiceId,
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		Invoice result = biz.getInvoice(userId, invoiceId, locale);
		return success(localized(result, locale));
	}

	/**
	 * Render an invoice.
	 *
	 * @param invoiceId
	 *        the invoice ID to render
	 * @param accept
	 *        an optional output type, defaults to {@literal text/html}
	 * @param userId
	 *        the optional user ID to get the invoice for; if not provided the
	 *        current actor's ID is used
	 * @param locale
	 *        the request locale
	 * @return the rendered invoice entity
	 */
	// @formatter:off
	@Operation(operationId = "invoiceRender",
			summary = "Render an invoice",
			description = """
					Get an invoice of the account as a document.

					""" + BillingApiDocs.RENDER_FORMAT_NOTE + "\n\n"
					+ BillingApiDocs.UNKNOWN_INVOICE_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The document.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name, only for a PDF.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarNetwork invoice INV-1JL - 2026-11.pdf\"")),
			content = {
					@Content(mediaType = MediaType.TEXT_HTML_VALUE,
							schema = @Schema(type = "string", format = "binary")),
					@Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
							schema = @Schema(type = "string", format = "binary")) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/invoices/{invoiceId}/render", method = RequestMethod.GET)
	public ResponseEntity<Resource> renderInvoice(
			@Parameter(description = BillingApiDocs.INVOICE_ID,
					example = BillingApiDocs.INVOICE_ID_EXAMPLE) @PathVariable String invoiceId,
			@Parameter(hidden = true) @RequestHeader(value = HttpHeaders.ACCEPT,
					defaultValue = "text/html") String accept,
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		MediaType outputType = outputType(accept);
		return resourceResponse(biz.renderInvoice(userId, invoiceId, outputType, locale), outputType);
	}

	/**
	 * Render an invoice as PDF.
	 *
	 * @param invoiceId
	 *        the invoice ID to render
	 * @param userId
	 *        the optional user ID to get the invoice for; if not provided the
	 *        current actor's ID is used
	 * @param locale
	 *        the request locale
	 * @return the rendered invoice entity
	 * @since 1.3
	 */
	// @formatter:off
	@Operation(operationId = "invoiceRenderPdf",
			summary = "Render an invoice as PDF",
			description = """
					Get an invoice of the account as a PDF, whatever the `Accept` header is.

					""" + BillingApiDocs.UNKNOWN_INVOICE_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The PDF.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarNetwork invoice INV-1JL - 2026-11.pdf\"")),
			content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
					schema = @Schema(type = "string", format = "binary")))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/invoices/{invoiceId}/render/pdf", method = RequestMethod.GET)
	public ResponseEntity<Resource> renderPdfInvoice(
			@Parameter(description = BillingApiDocs.INVOICE_ID,
					example = BillingApiDocs.INVOICE_ID_EXAMPLE) @PathVariable String invoiceId,
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			Locale locale) {
		return renderInvoice(invoiceId, "application/pdf", userId, locale);
	}

	/**
	 * Find matching invoices.
	 *
	 * <p>
	 * With the {@code includeConsolidated} criteria, the results include the
	 * consolidated invoices billed to the user, in place of the invoices they
	 * are made of.
	 * </p>
	 *
	 * @param filter
	 *        the search criteria
	 * @param locale
	 *        the locale
	 * @return the search results
	 */
	// @formatter:off
	@Operation(operationId = "invoiceList",
			summary = "List invoices",
			description = """
					List the invoices of the account, the most recent one first.

					""" + BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = InvoiceFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The invoices.",
			content = @Content(schema = @Schema(implementation = InvoicePagedListResultResponse.class),
					examples = {
							@ExampleObject(name = "list", summary = "Invoices",
									value = BillingApiExamples.INVOICE_LIST),
							@ExampleObject(name = "none", summary = "No invoices",
									value = BillingApiExamples.EMPTY_INVOICE_LIST) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/invoices/list", method = RequestMethod.GET)
	public Result<FilterResults<InvoiceMatch, String>> findFilteredInvoices(
			@Parameter(hidden = true) @Valid InvoiceFilterCommand filter, Locale locale) {
		BillingBiz biz = billingBiz();
		if ( filter.getUserId() == null ) {
			filter.setUserId(SecurityUtils.getCurrentActorUserId());
		}
		FilterResults<InvoiceMatch, String> results = biz.findFilteredInvoices(filter,
				filter.getSortDescriptors(), filter.getOffset(), filter.getMax());
		return success(localized(results, locale));
	}

	/** A YYYY-MM date format to use for parsing a billing month. */
	public static final DateTimeFormatter MONTH_FORMAT;

	static {
		// @formatter:off
		MONTH_FORMAT = new DateTimeFormatterBuilder()
				.parseStrict()
                .appendValue(YEAR, 4, 10, SignStyle.EXCEEDS_PAD)
                .appendLiteral('-')
                .appendValue(MONTH_OF_YEAR, 2)
                .toFormatter()
                .withChronology(IsoChronology.INSTANCE);
		// @formatter:on
	}

	/**
	 * Preview the current billing cycle's invoice.
	 *
	 * @param userId
	 *        the optional user ID to get the invoice for; if not provided the
	 *        current actor's ID is used
	 * @param month
	 *        the optional month, in {@literal YYYY-MM} format; if not provided
	 *        the current month will be used
	 * @param useCredit
	 *        {@literal true} to allow using credit
	 * @param locale
	 *        the request locale
	 * @return the rendered invoice entity
	 * @since 1.4
	 */
	// @formatter:off
	@Operation(operationId = "invoicePreview",
			summary = "Preview an invoice",
			description = """
					Preview the invoice of a month, for the usage so far. The response has no `data` if there is
					nothing to charge.

					""" + BillingApiDocs.PREVIEW_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The preview.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "preview", summary = "Preview",
							value = BillingApiExamples.INVOICE_PREVIEW),
					@ExampleObject(name = "none", summary = "Nothing to charge",
							value = BillingApiExamples.NO_DATA) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/invoices/preview", method = RequestMethod.GET)
	public Result<Invoice> previewInvoice(
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			@Parameter(description = BillingApiDocs.MONTH,
					example = BillingApiDocs.MONTH_EXAMPLE) @RequestParam(value = "month",
							required = false) String month,
			@Parameter(description = BillingApiDocs.USE_CREDIT) @RequestParam(value = "useCredit",
					required = false) boolean useCredit,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		Invoice result = biz.getPreviewInvoice(userId,
				new BasicInvoiceGenerationOptions(month(month), useCredit), locale);
		return success(result != null ? localized(result, locale) : null);
	}

	/**
	 * Get the status of the current billing cycle's preview invoice, without
	 * waiting for it to be generated.
	 *
	 * <p>
	 * The preview is started if needed. Request again until the state is
	 * {@code Done} or {@code Failed}.
	 * </p>
	 *
	 * @param userId
	 *        the optional user ID to get the invoice for; if not provided the
	 *        current actor's ID is used
	 * @param month
	 *        the optional month, in {@literal YYYY-MM} format; if not provided
	 *        the current month will be used
	 * @param useCredit
	 *        {@literal true} to allow using credit
	 * @param locale
	 *        the request locale
	 * @return the preview status, with the invoice when done
	 * @since 2.4
	 */
	// @formatter:off
	@Operation(operationId = "invoicePreviewStatus",
			summary = "Preview an invoice in the background",
			description = """
					Get the state of the preview of the invoice of a month, without waiting for it. If there is no
					preview yet, it is started. Repeat the request every few seconds until the `state` is `Done`
					or `Failed`. The response has the preview when it is `Done`.

					""" + BillingApiDocs.PREVIEW_KEPT_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The state, with the preview when it is done.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "running", summary = "Preview is being made",
							value = BillingApiExamples.PREVIEW_STATUS_RUNNING),
					@ExampleObject(name = "done", summary = "Preview is done",
							value = BillingApiExamples.PREVIEW_STATUS_DONE) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/invoices/preview/status", method = RequestMethod.GET)
	public Result<InvoicePreviewStatus> previewInvoiceStatus(
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			@Parameter(description = BillingApiDocs.MONTH,
					example = BillingApiDocs.MONTH_EXAMPLE) @RequestParam(value = "month",
							required = false) String month,
			@Parameter(description = BillingApiDocs.USE_CREDIT) @RequestParam(value = "useCredit",
					required = false) boolean useCredit,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		InvoicePreviewStatus result = biz.getPreviewInvoiceStatus(userId,
				new BasicInvoiceGenerationOptions(month(month), useCredit), locale);
		final Invoice invoice = (result != null ? result.invoice() : null);
		return success(result != null && invoice != null
				? new InvoicePreviewStatus(result.state(), localized(invoice, locale))
				: result);
	}

	/**
	 * Render a preview of the current billing cycle's invoice.
	 *
	 * @param accept
	 *        an optional output type, defaults to {@literal text/html}
	 * @param userId
	 *        the optional user ID to get the invoice for; if not provided the
	 *        current actor's ID is used
	 * @param month
	 *        the optional month, in {@literal YYYY-MM} format; if not provided
	 *        the current month will be used
	 * @param useCredit
	 *        {@literal true} to allow using credit
	 * @param locale
	 *        the request locale
	 * @return the rendered invoice entity
	 * @since 1.4
	 */
	// @formatter:off
	@Operation(operationId = "invoicePreviewRender",
			summary = "Render a preview of an invoice",
			description = """
					Get a preview of the invoice of a month as a document. The response is a `404` without a body if
					there is nothing to charge.

					""" + BillingApiDocs.RENDER_FORMAT_NOTE + "\n\n"
					+ BillingApiDocs.PREVIEW_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The document.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name, only for a PDF.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarNetwork invoice DRAFT - 2026-11.pdf\"")),
			content = {
					@Content(mediaType = MediaType.TEXT_HTML_VALUE,
							schema = @Schema(type = "string", format = "binary")),
					@Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
							schema = @Schema(type = "string", format = "binary")) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/invoices/preview/render", method = RequestMethod.GET)
	public ResponseEntity<Resource> renderPreviewInvoice(
			@Parameter(hidden = true) @RequestHeader(value = HttpHeaders.ACCEPT,
					defaultValue = "text/html") String accept,
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			@Parameter(description = BillingApiDocs.MONTH,
					example = BillingApiDocs.MONTH_EXAMPLE) @RequestParam(value = "month",
							required = false) String month,
			@Parameter(description = BillingApiDocs.USE_CREDIT) @RequestParam(value = "useCredit",
					required = false) boolean useCredit,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		MediaType outputType = outputType(accept);
		return resourceResponse(biz.previewInvoice(userId,
				new BasicInvoiceGenerationOptions(month(month), useCredit), outputType, locale),
				outputType);
	}

	/**
	 * Render a preview of the current billing cycle's invoice as a PDF.
	 *
	 * @param userId
	 *        the optional user ID to get the invoice for; if not provided the
	 *        current actor's ID is used
	 * @param month
	 *        the optional month, in {@literal YYYY-MM} format; if not provided
	 *        the current month will be used
	 * @param useCredit
	 *        {@literal true} to allow using credit
	 * @param locale
	 *        the request locale
	 * @return the rendered invoice entity
	 * @since 1.4
	 */
	// @formatter:off
	@Operation(operationId = "invoicePreviewRenderPdf",
			summary = "Render a preview of an invoice as PDF",
			description = """
					Get a preview of the invoice of a month as a PDF, whatever the `Accept` header is. The response
					is a `404` without a body if there is nothing to charge.

					""" + BillingApiDocs.PREVIEW_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The PDF.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarNetwork invoice DRAFT - 2026-11.pdf\"")),
			content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
					schema = @Schema(type = "string", format = "binary")))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/invoices/preview/render/pdf", method = RequestMethod.GET)
	public ResponseEntity<Resource> renderPreviewInvoicePdf(
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			@Parameter(description = BillingApiDocs.MONTH,
					example = BillingApiDocs.MONTH_EXAMPLE) @RequestParam(value = "month",
							required = false) String month,
			@Parameter(description = BillingApiDocs.USE_CREDIT) @RequestParam(value = "useCredit",
					required = false) boolean useCredit,
			Locale locale) {
		return renderPreviewInvoice("application/pdf", userId, month, useCredit, locale);
	}

	/**
	 * Find the consolidated invoices billed to a user.
	 *
	 * @param filter
	 *        the search criteria; the user is the primary account user
	 * @param locale
	 *        the locale
	 * @return the search results
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "consolidatedInvoiceList",
			summary = "List consolidated invoices",
			description = """
					List the consolidated invoices that the account receives, the most recent one first. An account
					that is linked to a parent account does not receive any.

					""" + BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = ConsolidatedInvoiceFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The consolidated invoices.",
			content = @Content(schema = @Schema(implementation = InvoicePagedListResultResponse.class),
					examples = {
							@ExampleObject(name = "list", summary = "Consolidated invoices",
									value = BillingApiExamples.CONSOLIDATED_INVOICE_LIST),
							@ExampleObject(name = "none", summary = "No invoices",
									value = BillingApiExamples.EMPTY_INVOICE_LIST) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/consolidated-invoices/list", method = RequestMethod.GET)
	public Result<FilterResults<InvoiceMatch, String>> findFilteredConsolidatedInvoices(
			@Parameter(hidden = true) @Valid InvoiceFilterCommand filter, Locale locale) {
		BillingBiz biz = billingBiz();
		if ( filter.getUserId() == null ) {
			filter.setUserId(SecurityUtils.getCurrentActorUserId());
		}
		FilterResults<InvoiceMatch, String> results = biz.findFilteredConsolidatedInvoices(filter,
				filter.getSortDescriptors(), filter.getOffset(), filter.getMax());
		return success(localized(results, locale));
	}

	/**
	 * Get a consolidated invoice, with a summary of the account invoices it is
	 * made of.
	 *
	 * @param invoiceId
	 *        the ID of the consolidated invoice to get
	 * @param userId
	 *        the optional user ID of the primary account; if not provided the
	 *        current actor's ID is used
	 * @param locale
	 *        the request locale
	 * @return the consolidated invoice
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "consolidatedInvoiceView",
			summary = "View a consolidated invoice",
			description = """
					View a consolidated invoice that the account receives, with the items of all its accounts, and the
					amount of each account.

					""" + BillingApiDocs.UNKNOWN_INVOICE_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The consolidated invoice.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "invoice", summary = "Consolidated invoice",
					value = BillingApiExamples.CONSOLIDATED_INVOICE)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/consolidated-invoices/{invoiceId}", method = RequestMethod.GET)
	public Result<Invoice> getConsolidatedInvoice(@Parameter(description = BillingApiDocs.INVOICE_ID,
			example = BillingApiDocs.CONSOLIDATED_INVOICE_ID_EXAMPLE) @PathVariable String invoiceId,
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		Invoice result = biz.getConsolidatedInvoice(userId, invoiceId, locale);
		return success(localized(result, locale));
	}

	/**
	 * Render a consolidated invoice.
	 *
	 * @param invoiceId
	 *        the ID of the consolidated invoice to render
	 * @param accept
	 *        an optional output type, defaults to {@literal text/html}
	 * @param userId
	 *        the optional user ID of the primary account; if not provided the
	 *        current actor's ID is used
	 * @param locale
	 *        the request locale
	 * @return the rendered consolidated invoice entity
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "consolidatedInvoiceRender",
			summary = "Render a consolidated invoice",
			description = """
					Get a consolidated invoice that the account receives as a document.

					""" + BillingApiDocs.RENDER_FORMAT_NOTE + "\n\n"
					+ BillingApiDocs.UNKNOWN_INVOICE_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The document.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name, only for a PDF.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarNetwork consolidated invoice INV-1JN - 2026-11.pdf\"")),
			content = {
					@Content(mediaType = MediaType.TEXT_HTML_VALUE,
							schema = @Schema(type = "string", format = "binary")),
					@Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
							schema = @Schema(type = "string", format = "binary")) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/consolidated-invoices/{invoiceId}/render", method = RequestMethod.GET)
	public ResponseEntity<Resource> renderConsolidatedInvoice(@Parameter(
			description = BillingApiDocs.INVOICE_ID,
			example = BillingApiDocs.CONSOLIDATED_INVOICE_ID_EXAMPLE) @PathVariable String invoiceId,
			@Parameter(hidden = true) @RequestHeader(value = HttpHeaders.ACCEPT,
					defaultValue = "text/html") String accept,
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		MediaType outputType = outputType(accept);
		return resourceResponse(biz.renderConsolidatedInvoice(userId, invoiceId, outputType, locale),
				outputType);
	}

	/**
	 * Render a consolidated invoice as PDF.
	 *
	 * @param invoiceId
	 *        the ID of the consolidated invoice to render
	 * @param userId
	 *        the optional user ID of the primary account; if not provided the
	 *        current actor's ID is used
	 * @param locale
	 *        the request locale
	 * @return the rendered consolidated invoice entity
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "consolidatedInvoiceRenderPdf",
			summary = "Render a consolidated invoice as PDF",
			description = """
					Get a consolidated invoice that the account receives as a PDF, whatever the `Accept` header is.

					""" + BillingApiDocs.UNKNOWN_INVOICE_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The PDF.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarNetwork consolidated invoice INV-1JN - 2026-11.pdf\"")),
			content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
					schema = @Schema(type = "string", format = "binary")))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/consolidated-invoices/{invoiceId}/render/pdf", method = RequestMethod.GET)
	public ResponseEntity<Resource> renderPdfConsolidatedInvoice(@Parameter(
			description = BillingApiDocs.INVOICE_ID,
			example = BillingApiDocs.CONSOLIDATED_INVOICE_ID_EXAMPLE) @PathVariable String invoiceId,
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			Locale locale) {
		return renderConsolidatedInvoice(invoiceId, "application/pdf", userId, locale);
	}

	/**
	 * Preview the current billing cycle's consolidated invoice, for the invoice
	 * consolidation group of a primary account.
	 *
	 * @param userId
	 *        the optional user ID of the primary account; if not provided the
	 *        current actor's ID is used
	 * @param month
	 *        the optional month, in {@literal YYYY-MM} format; if not provided
	 *        the current month will be used
	 * @param useCredit
	 *        {@literal true} to allow using credit
	 * @param locale
	 *        the request locale
	 * @return the preview consolidated invoice, or {@code null} data if the
	 *         user is not the primary account of a valid group
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "consolidatedInvoicePreview",
			summary = "Preview a consolidated invoice",
			description = """
					Preview the consolidated invoice of a month, for the usage of the linked accounts so far.
					The response has no `data` if there is nothing to charge, or if the account is not the
					parent of linked accounts.

					""" + BillingApiDocs.PREVIEW_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The preview.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "preview", summary = "Preview",
							value = BillingApiExamples.CONSOLIDATED_INVOICE_PREVIEW),
					@ExampleObject(name = "none", summary = "Nothing to charge, or no linked accounts",
							value = BillingApiExamples.NO_DATA) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/consolidated-invoices/preview", method = RequestMethod.GET)
	public Result<Invoice> previewConsolidatedInvoice(
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			@Parameter(description = BillingApiDocs.MONTH,
					example = BillingApiDocs.MONTH_EXAMPLE) @RequestParam(value = "month",
							required = false) String month,
			@Parameter(description = BillingApiDocs.USE_CREDIT) @RequestParam(value = "useCredit",
					required = false) boolean useCredit,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		Invoice result = biz.getPreviewConsolidatedInvoice(userId,
				new BasicInvoiceGenerationOptions(month(month), useCredit), locale);
		return success(result != null ? localized(result, locale) : null);
	}

	/**
	 * Get the status of the current billing cycle's preview consolidated
	 * invoice, for the invoice consolidation group of a primary account,
	 * without waiting for it to be generated.
	 *
	 * <p>
	 * The preview of the next account of the group is started if needed.
	 * Request again until the state is {@code Done} or {@code Failed}.
	 * </p>
	 *
	 * @param userId
	 *        the optional user ID of the primary account; if not provided the
	 *        current actor's ID is used
	 * @param month
	 *        the optional month, in {@literal YYYY-MM} format; if not provided
	 *        the current month will be used
	 * @param useCredit
	 *        {@literal true} to allow using credit
	 * @param locale
	 *        the request locale
	 * @return the preview status, with each account of the group and the
	 *         consolidated invoice when done, or {@code null} data if the user
	 *         is not the primary account of a valid group
	 * @since 2.4
	 */
	// @formatter:off
	@Operation(operationId = "consolidatedInvoicePreviewStatus",
			summary = "Preview a consolidated invoice in the background",
			description = """
					Get the state of the preview of the consolidated invoice of a month, without waiting for it. The
					previews of the accounts are made one after the other. Repeat the request every few seconds
					until the `state` is `Done` or `Failed`: without requests, the next one is not started. The
					response has the preview when it is `Done`. It has no `data` if the account is not the parent
					of linked accounts.

					""" + BillingApiDocs.PREVIEW_KEPT_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The state, with the preview when it is done.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "running", summary = "Preview of the second account is being made",
							value = BillingApiExamples.CONSOLIDATED_PREVIEW_STATUS_RUNNING),
					@ExampleObject(name = "done", summary = "Preview is done",
							value = BillingApiExamples.CONSOLIDATED_PREVIEW_STATUS_DONE) }))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/consolidated-invoices/preview/status", method = RequestMethod.GET)
	public Result<ConsolidatedInvoicePreviewStatus> previewConsolidatedInvoiceStatus(
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			@Parameter(description = BillingApiDocs.MONTH,
					example = BillingApiDocs.MONTH_EXAMPLE) @RequestParam(value = "month",
							required = false) String month,
			@Parameter(description = BillingApiDocs.USE_CREDIT) @RequestParam(value = "useCredit",
					required = false) boolean useCredit,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		ConsolidatedInvoicePreviewStatus result = biz.getPreviewConsolidatedInvoiceStatus(userId,
				new BasicInvoiceGenerationOptions(month(month), useCredit), locale);
		final Invoice invoice = (result != null ? result.invoice() : null);
		return success(
				result != null && invoice != null
						? new ConsolidatedInvoicePreviewStatus(result.state(), result.accounts(),
								localized(invoice, locale))
						: result);
	}

	/**
	 * Render a preview of the current billing cycle's consolidated invoice.
	 *
	 * @param accept
	 *        an optional output type, defaults to {@literal text/html}
	 * @param userId
	 *        the optional user ID of the primary account; if not provided the
	 *        current actor's ID is used
	 * @param month
	 *        the optional month, in {@literal YYYY-MM} format; if not provided
	 *        the current month will be used
	 * @param useCredit
	 *        {@literal true} to allow using credit
	 * @param locale
	 *        the request locale
	 * @return the rendered consolidated invoice entity
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "consolidatedInvoicePreviewRender",
			summary = "Render a preview of a consolidated invoice",
			description = """
					Get a preview of the consolidated invoice of a month as a document. The response is a `404`
					without a body if there is nothing to charge, or if the account is not the parent of linked
					accounts.

					""" + BillingApiDocs.RENDER_FORMAT_NOTE + "\n\n"
					+ BillingApiDocs.PREVIEW_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The document.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name, only for a PDF.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarNetwork consolidated invoice DRAFT - 2026-11.pdf\"")),
			content = {
					@Content(mediaType = MediaType.TEXT_HTML_VALUE,
							schema = @Schema(type = "string", format = "binary")),
					@Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
							schema = @Schema(type = "string", format = "binary")) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/consolidated-invoices/preview/render", method = RequestMethod.GET)
	public ResponseEntity<Resource> renderPreviewConsolidatedInvoice(
			@Parameter(hidden = true) @RequestHeader(value = HttpHeaders.ACCEPT,
					defaultValue = "text/html") String accept,
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			@Parameter(description = BillingApiDocs.MONTH,
					example = BillingApiDocs.MONTH_EXAMPLE) @RequestParam(value = "month",
							required = false) String month,
			@Parameter(description = BillingApiDocs.USE_CREDIT) @RequestParam(value = "useCredit",
					required = false) boolean useCredit,
			Locale locale) {
		BillingBiz biz = billingBiz();
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		MediaType outputType = outputType(accept);
		return resourceResponse(
				biz.previewConsolidatedInvoice(userId,
						new BasicInvoiceGenerationOptions(month(month), useCredit), outputType, locale),
				outputType);
	}

	/**
	 * Render a preview of the current billing cycle's consolidated invoice as a
	 * PDF.
	 *
	 * @param userId
	 *        the optional user ID of the primary account; if not provided the
	 *        current actor's ID is used
	 * @param month
	 *        the optional month, in {@literal YYYY-MM} format; if not provided
	 *        the current month will be used
	 * @param useCredit
	 *        {@literal true} to allow using credit
	 * @param locale
	 *        the request locale
	 * @return the rendered consolidated invoice entity
	 * @since 2.3
	 */
	// @formatter:off
	@Operation(operationId = "consolidatedInvoicePreviewRenderPdf",
			summary = "Render a preview of a consolidated invoice as PDF",
			description = """
					Get a preview of the consolidated invoice of a month as a PDF, whatever the `Accept` header is. The
					response is a `404` without a body if there is nothing to charge, or if the account is not the
					parent of linked accounts.

					""" + BillingApiDocs.PREVIEW_NOTE + "\n\n"
					+ BillingApiDocs.LANGUAGE_NOTE,
			externalDocs = @ExternalDocumentation(description = BillingApiDocs.EXTERNAL_DOCS,
					url = UserApiDocs.USER_API_URL))
	@ApiResponse(responseCode = "200", description = "The PDF.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarNetwork consolidated invoice DRAFT - 2026-11.pdf\"")),
			content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
					schema = @Schema(type = "string", format = "binary")))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/consolidated-invoices/preview/render/pdf", method = RequestMethod.GET)
	public ResponseEntity<Resource> renderPreviewConsolidatedInvoicePdf(
			@Parameter(hidden = true) @RequestParam(value = "userId", required = false) Long userId,
			@Parameter(description = BillingApiDocs.MONTH,
					example = BillingApiDocs.MONTH_EXAMPLE) @RequestParam(value = "month",
							required = false) String month,
			@Parameter(description = BillingApiDocs.USE_CREDIT) @RequestParam(value = "useCredit",
					required = false) boolean useCredit,
			Locale locale) {
		return renderPreviewConsolidatedInvoice("application/pdf", userId, month, useCredit, locale);
	}

}
