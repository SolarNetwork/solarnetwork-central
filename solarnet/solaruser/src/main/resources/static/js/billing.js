$(document).ready(function() {
	'use strict';
	
	var invoicePagination = {
		page: 0,
		total: 0,
		pageSize: 10,
	};

	function resetInvoiceDetails(modal) {
		$(modal).find('table.invoice-items').addClass('hidden').find('tbody').empty();
		$(modal).find('table.consolidated-accounts').addClass('hidden').find('tbody').empty();
		$(modal).find('.invoice-items-loading').removeClass('hidden');
	}

	/**
	 * Show the consolidated invoice marks of an invoice row or details.
	 *
	 * @param {jQuery} el the element with the marks
	 * @param {Object} invoice the invoice
	 */
	function showConsolidatedMarks(el, invoice) {
		el.find('.consolidated-mark').toggleClass('hidden', !invoice.consolidated);
		el.find('.consolidated-in').toggleClass('hidden', !invoice.consolidatedInvoiceNumber)
			.find("[data-tprop='consolidatedInvoiceNumber']").text(invoice.consolidatedInvoiceNumber || '');
	}

	function populateConsolidatedAccounts(table, invoice) {
		var accounts = (invoice ? invoice.localizedAccountInvoices : null),
			haveAccounts = (Array.isArray(accounts) && accounts.length > 0),
			tbody = table.find('tbody'),
			templateRow = table.find('tr.template'),
			i, len, tr;
		tbody.empty();
		if ( haveAccounts ) {
			for ( i = 0, len = accounts.length; i < len; i += 1 ) {
				tr = templateRow.clone(true);
				tr.removeClass('template');
				replaceTemplateProperties(tr, accounts[i]);
				tbody.append(tr);
			}
		}
		table.toggleClass('hidden', !haveAccounts);
	}

	function showConsolidatedInvoiceDetails(event) {
		event.preventDefault();

		var invoice = $(this).closest('tr').data('invoice');
		console.log('Showing consolidated invoice %o', invoice);

		var modal = $('#consolidated-invoice-details-modal');
		replaceTemplateProperties(modal.find('.invoice-details'), invoice);
		modal.find(".invoice-details [data-tprop='localizedAmount']")
			.toggleClass('text-bg-danger', invoice.balance > 0)
			.toggleClass('text-bg-success', !(invoice.balance > 0));

		modal.find('a.invoice-render').attr('href', SolarReg.solarUserURL('/sec/billing/consolidated-invoices/' +invoice.id +'/render/pdf'));

		$.getJSON(SolarReg.solarUserURL('/sec/billing/consolidated-invoices/' +invoice.id), function(json) {
			console.log('Got consolidated invoice detail: %o', json);
			populateConsolidatedAccounts(modal.find('table.consolidated-accounts'), (json ? json.data : null));
			modal.find('.invoice-items-loading').addClass('hidden');
		});

		modal.modal('show');
	}
	
	function replaceTemplateProperties(el, obj, prefix) {
		var prop, sel;
		for ( prop in obj ) {
			if ( obj.hasOwnProperty(prop) ) {
				sel = "[data-tprop='" +(prefix || '') +prop +"']";
				el.find(sel).addBack(sel).text(obj[prop]);
			}
		}
	}
	
	function populateInvoiceItemDetails(table, invoice) {
		var i, len, j, len2,
			items = (invoice ? invoice.localizedInvoiceItems : null),
			haveItems = (Array.isArray(items) && items.length > 0),
			taxItems = (invoice ? invoice.localizedTaxInvoiceItemsGroupedByDescription : null),
			haveTaxItems = (Array.isArray(taxItems) && taxItems.length > 0),
			tbody = table.find('tbody'),
			tfoot = table.find('tfoot'),
			templateRow = table.find('.invoice-item.template'),
			taxTemplateRow = table.find('.invoice-item-tax.template'),
			tr, 
			item,
			usageList,
			usageTemplateRow,
			usageRecords,
			haveUsageRecords,
			usageRecord,
			li;
		tbody.empty();
		tfoot.empty();
		if ( haveItems ) {
			for ( i = 0, len = items.length; i < len; i += 1 ) {
				item = items[i];
				if ( item.itemType === 'TAX' ) {
					// display overall tax later
					continue;
				}
				tr = templateRow.clone(true);
				tr.removeClass('template');
				tr.data('invoiceItem', item);
				replaceTemplateProperties(tr, item);
				
				// look for metadata
				if ( item.metadata ) {
					replaceTemplateProperties(tr, item.metadata, 'metadata.');
				}
				
				usageRecords = item.localizedInvoiceItemUsageRecords;
				haveUsageRecords = (Array.isArray(usageRecords) && usageRecords.length > 0);
				if ( haveUsageRecords ) {
					usageList = tr.find('.usage-records');
					usageTemplateRow = usageList.find('.usage-record.template');
					for ( j = 0, len2 = usageRecords.length; j < len2; j += 1 ) {
						usageRecord = usageRecords[j];
						li = usageTemplateRow.clone(true);
						li.removeClass('template');
						replaceTemplateProperties(li, usageRecord);
						usageList.append(li);
					}
					usageTemplateRow.remove();
					usageList.removeClass('hidden');
				}
				
				tbody.append(tr);
			}
		}
		if ( haveTaxItems ) {
			for ( i = 0, len = taxItems.length; i < len; i += 1 ) {
				item = taxItems[i];
				tr = taxTemplateRow.clone(true);
				tr.removeClass('template');
				tr.data('invoiceItem', item);
				replaceTemplateProperties(tr, item);
				tfoot.append(tr);
			}
		}
		table.toggleClass('hidden', !haveItems);
	}
	
	function showInvoiceDetails(event) {
		event.preventDefault();
		
		var invoice = $(this).closest('tr').data('invoice');
		console.log('Showing invoice %o', invoice);
		
		var modal = $('#invoice-details-modal');
		var container = modal.find('.invoice-details');
		var prop, cell;
		for ( prop in invoice ) {
			if ( invoice.hasOwnProperty(prop) ) {
				cell = container.find("[data-tprop='" +prop +"']").text(invoice[prop]);
				if ( prop === 'localizedAmount' ) {
					// the balance of a consolidated invoice's account invoice is paid on the consolidated invoice
					cell.toggleClass('text-bg-secondary', !!invoice.consolidatedInvoiceNumber);
					cell.toggleClass('text-bg-danger', !invoice.consolidatedInvoiceNumber && invoice.balance > 0);
					cell.toggleClass('text-bg-success', !invoice.consolidatedInvoiceNumber && !(invoice.balance > 0));
				}
			}
		}
		
		showConsolidatedMarks(modal, invoice);
		modal.find('a.invoice-render').attr('href', SolarReg.solarUserURL('/sec/billing/invoices/' +invoice.id +'/render/pdf'));

		$.getJSON(SolarReg.solarUserURL('/sec/billing/invoices/' +invoice.id), function(json) {
			console.log('Got invoice detail: %o', json);
			populateInvoiceItemDetails(modal.find('table.invoice-items'), (json ? json.data : null));
			modal.find('.invoice-items-loading').addClass('hidden');
		});
		
		modal.modal('show');
	}
	
	function renderInvoiceTableRows(tbody, templateRow, results) {
		var i, len, tr, invoice, prop, cell;
		tbody.empty();
		if ( results.length > 0 ) {
			for ( i = 0, len = results.length; i < len; i += 1 ) {
				tr = templateRow.clone(true);
				tr.removeClass('template');
				invoice = results[i];
				tr.data('invoice', invoice);
				for ( prop in invoice ) {
					if ( invoice.hasOwnProperty(prop) ) {
						cell = tr.find("[data-tprop='" +prop +"']");
						if ( cell.is('a') ) {
							cell.on('click', invoice.consolidated ? showConsolidatedInvoiceDetails : showInvoiceDetails);
						}
						cell.text(invoice[prop]);
					}
				}
				showConsolidatedMarks(tr, invoice);
				tbody.append(tr);
			}
		}
	}
	
	function renderInvoiceTable(tableEl, pagination, displayCount, json) {
		const haveRows = !!(json && json.data && json.data.results && json.data.results.length > 0);
		const total = (json.data ? json.data.totalResults : returned);
		const table = $(tableEl);
		var container, prop;
		if ( haveRows ) {
			var templateRow = table.find('tr.template');
			var tbody = table.find('tbody');
			renderInvoiceTableRows(tbody, templateRow, json.data.results);
		}
		if ( json.data ) {
			container = table.find('tfoot');
			if ( container.length ) {
				for ( prop in json.data ) {
					container.find("[data-tprop='" +prop +"']").text(json.data[prop]);
				}
			}
		}
		if ( pagination ) {
			var offset = (json.data ? json.data.startingOffset : 0);
			var returned = (haveRows ? json.data.results.length : 0);
			var pageCount = Math.ceil(total / invoicePagination.pageSize);
			var page = (offset / invoicePagination.pageSize);
			var haveMore = (offset + returned < total);
			
			var pageNav = $(pagination);
			var paginationListItems = pageNav.find('li');
			paginationListItems.not(':first').not(':last').not('.template').remove();
			
			var prevItem = paginationListItems.first();
			prevItem.toggleClass('disabled', !(offset > 0));
			
			var nextItem = paginationListItems.last();
			nextItem.toggleClass('disabled', !haveMore);

			var templateItem = paginationListItems.filter('.template');
			
			var i, len, pageItem;
			for ( i = 0, len = pageCount; i < len; i += 1 ) {
				pageItem = templateItem.clone(true).removeClass('template');
				if ( i === page ) {
					pageItem.addClass('active');
				}
				pageItem.find("[data-tprop='pageNumber']").text(i+1);
				pageItem.find('a').attr('href', '#'+i);
				pageItem.insertBefore(nextItem);
			}
			
			invoicePagination.total = total;
			invoicePagination.page = page;
			
			pageNav.toggleClass('hidden', pageCount < 2);
		}
		$(displayCount).text(total);
		return haveRows;
	}

	function renderPreviewInvoiceUsageTableRows(tbody, totalRow, templateRow, item) {
		var i, len, tr, prop, cell, itemUsage, usage;
		tbody.empty();
		if ( !Array.isArray(item.localizedInvoiceItemUsageRecords) && item.localizedInvoiceItemUsageRecords.length > 0 ) {
			return;
		}
		itemUsage = item.localizedInvoiceItemUsageRecords[0]; // only take first usage
		if ( !Array.isArray(itemUsage.localizedUsageTiers) ) {
			return;
		}
		for ( i = 0, len = itemUsage.localizedUsageTiers.length; i < len; i += 1 ) {
			tr = templateRow.clone(true);
			tr.removeClass('template');
			usage = itemUsage.localizedUsageTiers[i];
			tr.data('usage', usage);
			for ( prop in usage ) {
				if ( usage.hasOwnProperty(prop) ) {
					cell = tr.children("[data-tprop='" +prop +"']");
					cell.text(usage[prop]);
				}
			}
			tbody.append(tr);
		}

		for ( prop in itemUsage ) {
			if ( itemUsage.hasOwnProperty(prop) ) {
				cell = totalRow.children("[data-tprop='" +prop +"']");
				cell.text(itemUsage[prop]);
			}
		}
	}

	function renderPreviewInvoiceTableRows(tbody, templateRow, invoice) {
		var i, len, tr, prop, cell, item;

		tbody.empty();
		if ( !invoice.id ) {
			return;
		}
		for ( i = 0, len = invoice.localizedNonTaxInvoiceItems.length; i < len; i += 1 ) {
			tr = templateRow.clone(true);
			tr.removeClass('template');
			item = invoice.localizedNonTaxInvoiceItems[i];
			tr.data('item', item);
			for ( prop in item ) {
				if ( item.hasOwnProperty(prop) ) {
					cell = tr.children("[data-tprop='" +prop +"']");
					cell.text(item[prop]);
				}
			}
			renderPreviewInvoiceUsageTableRows(tr.find('tbody'), tr.find('tfoot tr'), tr.find('tr.template'), item);		
			tbody.append(tr);
		}
	}

	function renderPreviewInvoiceTaxItems(tbody, templateRow, taxItems) {
		var i, len, tr, taxItem;
		if ( !Array.isArray(taxItems) ) {
			return;
		}
		for ( i = 0, len = taxItems.length; i < len; i += 1 ) {
			tr = templateRow.clone(true);
			tr.removeClass('template');
			taxItem = taxItems[i];
			tr.data('item', taxItem);
			replaceTemplateProperties(tr, taxItem);
			tbody.append(tr);
		}
	}

	/**
	 * Show the credit rows of a preview, if the invoice will use credit.
	 *
	 * @param {jQuery} rows the total rows of the preview table
	 * @param {Object} invoice the preview invoice
	 */
	function showPreviewCredit(rows, invoice) {
		rows.filter('.preview-credit').toggleClass('hidden', !(invoice && invoice.localizedCreditAmount));
		rows.filter('.preview-remaining-credit').toggleClass('hidden',
			!(invoice && invoice.localizedRemainingCreditAmount));
	}

	function renderPreviewInvoiceTotals(table, invoice) {
		var taxItems = (invoice ? invoice.localizedTaxInvoiceItemsGroupedByDescription : null),
			haveTaxItems = (Array.isArray(taxItems) && taxItems.length > 0),
			totalRows = table.children('thead,tfoot').children('tr').not('.template');
		if ( haveTaxItems ) {
			renderPreviewInvoiceTaxItems(table.children('tbody'), table.find('tr.template'), taxItems);
		}
		replaceTemplateProperties(totalRows, invoice);
		showPreviewCredit(totalRows, invoice);
	}

	function renderPreviewInvoiceTable(table, json) {
		var haveRows = !!(json && json.data && json.data.id);
		table = $(table);
		if ( haveRows ) {
			var templateRow = table.children('thead').children('tr.template');
			var tbody = table.children('tbody');
			var tallyTable = table.children('tfoot').find('table');
			renderPreviewInvoiceTableRows(tbody, templateRow, json.data);
			renderPreviewInvoiceTotals(tallyTable, json.data);
		}
		return haveRows;
	}
	
	/**
	 * Test if a preview state is final, so the preview will not change.
	 */
	function isPreviewFinal(state) {
		return (state === 'Done' || state === 'Failed');
	}

	/**
	 * Poll a preview status URL until the preview is done or failed.
	 *
	 * The previews are generated in the background, so each status request
	 * returns right away; requests are repeated with a growing delay.
	 */
	function pollPreviewStatus(url, onStatus) {
		var delay = 1000,
			errorCount = 0;
		function next() {
			setTimeout(poll, delay);
			delay = Math.min(delay + 1000, 5000);
		}
		function poll() {
			$.getJSON(url, function(json) {
				var status = (json && json.data ? json.data : null);
				errorCount = 0;
				onStatus(status);
				if ( status && !isPreviewFinal(status.state) ) {
					next();
				}
			}).fail(function() {
				// give up after several failed requests in a row
				errorCount += 1;
				if ( errorCount < 5 ) {
					next();
				}
			});
		}
		poll();
	}

	/**
	 * Show the preview state placeholders of an element.
	 */
	function showPreviewState(el, state, haveAmount) {
		var done = (state === 'Done'),
			failed = (state === 'Failed');
		el.find('.preview-amount').toggleClass('hidden', !(done && haveAmount));
		el.find('.preview-loading').toggleClass('hidden', isPreviewFinal(state));
		el.find('.preview-none').toggleClass('hidden', !(done && !haveAmount));
		el.find('.preview-failed').toggleClass('hidden', !failed);
	}

	function enablePreviewPrint(section, enabled) {
		section.find('a.preview-print').toggleClass('disabled', !enabled)
			.attr('aria-disabled', enabled ? null : 'true');
	}

	function renderPreviewInvoiceStatus(section, status) {
		var state = status.state,
			haveInvoice = !!(status.invoice && status.invoice.id);
		section.children('.preview-loading').toggleClass('hidden', isPreviewFinal(state));
		section.children('.preview-failed').toggleClass('hidden', state !== 'Failed');
		enablePreviewPrint(section, state === 'Done');
		if ( state === 'Done' && haveInvoice ) {
			renderPreviewInvoiceTable(section.find('#upcoming-invoice-table').removeClass('hidden'),
				{data: status.invoice});
		}
		// show while waiting, but hide like before when done without charges
		return (state !== 'Done' || haveInvoice);
	}

	function renderPreviewConsolidatedInvoiceStatus(section, status) {
		var accounts = status.accounts,
			state = status.state,
			table = section.find('#upcoming-consolidated-invoice-table'),
			tbody = table.children('tbody'),
			rows = tbody.children('tr'),
			templateRow, tfoot, i, len, account, tr, finished = 0, percent;
		if ( rows.length !== accounts.length ) {
			templateRow = table.children('thead').children('tr.template');
			tbody.empty();
			for ( i = 0, len = accounts.length; i < len; i += 1 ) {
				tbody.append(templateRow.clone(true).removeClass('template'));
			}
			rows = tbody.children('tr');
		}
		for ( i = 0, len = accounts.length; i < len; i += 1 ) {
			account = accounts[i];
			tr = rows.eq(i);
			replaceTemplateProperties(tr, account);
			showPreviewState(tr, account.state, !!account.localizedAmount);
			if ( isPreviewFinal(account.state) ) {
				finished += 1;
			}
		}

		tfoot = table.children('tfoot');
		if ( status.invoice ) {
			replaceTemplateProperties(tfoot, status.invoice);
		}
		showPreviewCredit(tfoot.children('tr'), status.invoice);
		showPreviewState(tfoot, state, !!status.invoice);

		percent = Math.round(finished * 100 / accounts.length);
		section.find('.preview-progress').toggleClass('hidden', isPreviewFinal(state))
			.attr('aria-valuenow', percent)
			.children('.progress-bar').css('width', percent + '%');
		section.children('.preview-failed').toggleClass('hidden', state !== 'Failed');
		enablePreviewPrint(section, state === 'Done');

		// show while waiting, but hide like before when done without charges
		return (state !== 'Done' || !!status.invoice);
	}

	function loadInvoicePage(pageNum) {
		console.log('Want page %d', pageNum);
		$.getJSON(SolarReg.solarUserURL('/sec/billing/invoices/list?unpaid=false&offset=' 
				+(pageNum * invoicePagination.pageSize)
				+'&max=' +invoicePagination.pageSize), function(json) {
			console.log('Got invoices: %o', json);
			var havePaid = renderInvoiceTable('#invoice-list-table', '#invoice-list-pagination', 
					'.invoiceListCount', json);
			$('#invoices').toggleClass('hidden', !havePaid);
		});
	}
	
	$('#outstanding-invoices').each(function() {
		
		// setup pagination links
		var paginationListItems = $('#invoice-list-pagination li');
		paginationListItems.first().find('a').on('click', function(event) {
			event.preventDefault();
			loadInvoicePage(invoicePagination.page - 1);
		});
		paginationListItems.filter('.template').find('a').on('click', function(event) {
			event.preventDefault();
			var page = +this.hash.substring(1);
			loadInvoicePage(page);
		});
		paginationListItems.last().find('a').on('click', function(event) {
			event.preventDefault();
			loadInvoicePage(invoicePagination.page + 1);
		});
		
		// reset invoice details modals on close
		$('#invoice-details-modal, #consolidated-invoice-details-modal').on('hidden.bs.modal', function(_event) {
			resetInvoiceDetails(this);
		});

		// get current consolidated usage, for the primary account of linked accounts
		pollPreviewStatus(SolarReg.solarUserURL('/sec/billing/consolidated-invoices/preview/status?useCredit=true'), function(status) {
			console.log('Got preview consolidated invoice status: %o', status);
			var section = $('#upcoming-consolidated-invoice'),
				show = !!(status && Array.isArray(status.accounts) && status.accounts.length > 0
					&& renderPreviewConsolidatedInvoiceStatus(section, status));
			section.toggleClass('hidden', !show);
		});

		// get current usage
		pollPreviewStatus(SolarReg.solarUserURL('/sec/billing/invoices/preview/status?useCredit=true'), function(status) {
			console.log('Got preview invoice status: %o', status);
			var section = $('#upcoming-invoice'),
				show = !!(status && renderPreviewInvoiceStatus(section, status));
			section.toggleClass('hidden', !show);
		});
		
		// get unpaid invoices
		$.getJSON(SolarReg.solarUserURL('/sec/billing/invoices/list?unpaid=true&includeConsolidated=true'), function(json) {
			console.log('Got unpaid invoices: %o', json);
			var haveUnpaid = renderInvoiceTable('#outstanding-invoice-list-table', null, 
					'.outstandingInvoiceListCount', json);
			$('#outstanding-invoices').toggleClass('hidden', !haveUnpaid);
		});
		
		// get paid invoices
		loadInvoicePage(0);

		// get consolidated invoices
		$.getJSON(SolarReg.solarUserURL('/sec/billing/consolidated-invoices/list'), function(json) {
			console.log('Got consolidated invoices: %o', json);
			var haveConsolidated = renderInvoiceTable('#consolidated-invoice-list-table', null,
					'.consolidatedInvoiceListCount', json);
			$('#consolidated-invoices').toggleClass('hidden', !haveConsolidated);
		});

		return false; // break on each()
	});
	
});