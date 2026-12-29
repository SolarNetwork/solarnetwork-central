/**
 * Find the payments of an invoice by account as well, so that the index on
 * `solarbill.bill_invoice_payment (acct_id, inv_id)` can be used.
 *
 * With the invoice alone, the payments of all accounts were read for each invoice. So the payment
 * functions and the `solarbill.bill_consol_invoice_info` view got slower with every payment.
 *
 * The columns of the view stay the same, so it keeps its owner and grants, and the view that uses
 * it does not have to be created again.
 *
 * A payment that names an invoice of another account is not included any more, the same as in the
 * apps. Run this BEFORE the migration to see if there are any:
 *
 *     SELECT inv.id AS inv_id, inv.acct_id AS inv_acct_id, pay.acct_id AS pay_acct_id, pay.amount
 *     FROM solarbill.bill_invoice_payment pay
 *     INNER JOIN solarbill.bill_invoice inv ON inv.id = pay.inv_id
 *     WHERE pay.acct_id <> inv.acct_id;
 */

/**
 * View to show invoice details including account information, total amount, and paid amount.
 */
CREATE OR REPLACE VIEW solarbill.bill_invoice_info AS
	SELECT
		  inv.id
		, 'INV-' || solarcommon.to_baseX(inv.id, 36) AS inv_num
		, inv.created
		, inv.acct_id
		, inv.addr_id
		, inv.date_start
		, inv.currency
		, act.user_id
		, adr.email
		, adr.disp_name
		, adr.country
		, adr.time_zone
		, itm.item_count
		, itm.total_amount
		, pay.paid_amount
	FROM solarbill.bill_invoice inv
	INNER JOIN solarbill.bill_account act ON act.id = inv.acct_id
	INNER JOIN solarbill.bill_address adr ON adr.id = inv.addr_id
	LEFT JOIN LATERAL (
		SELECT
			  COUNT(itm.id) AS item_count
			, SUM(itm.amount) AS total_amount
		FROM solarbill.bill_invoice_item itm
		WHERE itm.inv_id = inv.id
		)  itm ON TRUE
	LEFT JOIN LATERAL (
		SELECT SUM(pay.amount) AS paid_amount
		FROM solarbill.bill_invoice_payment pay
		WHERE pay.acct_id = inv.acct_id
			AND pay.inv_id = inv.id
		) pay ON TRUE;
