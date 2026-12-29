/**
 * Widen the language of a billing account, so that it can hold all language tags.
 *
 * With 5 characters, only a language with an optional country could be saved, such as `en-NZ`.
 * Tags such as `es-419` and `zh-Hant-TW` could not. RFC 5646 (section 4.4.1) has 35 characters as
 * the length to plan for.
 *
 * The type of a column that a view uses can not be changed, so the view has to be created again.
 * That drops the grants on the view.
 */

DROP VIEW solarbill.bill_account_info;

ALTER TABLE solarbill.bill_account
	ALTER COLUMN locale TYPE CHARACTER VARYING(35);

/**
 * View to show account details including address information and balance..
 */
CREATE OR REPLACE VIEW solarbill.bill_account_info AS
	SELECT
		  act.id
		, act.created
		, act.user_id
		, act.currency
		, act.locale
		, act.addr_id
		, adr.email
		, adr.disp_name
		, adr.country
		, adr.time_zone
		, bal.charge_total
		, bal.payment_total
		, bal.avail_credit
	FROM solarbill.bill_account act
	INNER JOIN solarbill.bill_address adr ON adr.id = act.addr_id
	LEFT OUTER JOIN solarbill.bill_account_balance bal ON bal.acct_id = act.id;
