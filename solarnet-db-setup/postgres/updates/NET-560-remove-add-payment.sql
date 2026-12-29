/**
 * Remove `solarbill.add_payment()`. Nothing calls it: `solarbill.add_invoice_payments()` replaced
 * it, for any number of invoices or none.
 *
 * It applied too little of a second payment to an invoice, as it limited the payment to the amount
 * already paid instead of the amount still due. It also never saved the payment reference.
 */
DROP FUNCTION IF EXISTS solarbill.add_payment(
	BIGINT,
	NUMERIC,
	CHARACTER VARYING,
	CHARACTER VARYING,
	SMALLINT,
	TIMESTAMP WITH TIME ZONE
);
