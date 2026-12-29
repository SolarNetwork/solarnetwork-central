/* ==================================================================
 * BillingApiExamples.java - 30/12/2026 8:30:00 am
 *
 * Copyright 2026 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.billing;

/**
 * Billing API documentation examples.
 *
 * @author matt
 * @version 1.0
 */
public final class BillingApiExamples {

	private BillingApiExamples() {
		// not available
	}

	/** A response without data. */
	public static final String NO_DATA = """
			{
			  "success": true
			}""";

	/** A billing system. */
	public static final String BILLING_SYSTEM = """
			{
			  "success": true,
			  "data": {
			    "accountingSystemKey": "snf"
			  }
			}""";

	/** The prices of posted properties, on two dates. */
	public static final String COST_TIERS = """
			{
			  "success": true,
			  "data": [{
			    "date": "2025-02-01",
			    "tiers": [{
			      "cost": 0.00000575,
			      "localizedDescription": "Posted Properties",
			      "name": "datum-props-in",
			      "quantity": 0
			    }, {
			      "cost": 0.00000345,
			      "localizedDescription": "Posted Properties",
			      "name": "datum-props-in",
			      "quantity": 500000
			    }, {
			      "cost": 0.00000092,
			      "localizedDescription": "Posted Properties",
			      "name": "datum-props-in",
			      "quantity": 10000000
			    }, {
			      "cost": 0.00000023,
			      "localizedDescription": "Posted Properties",
			      "name": "datum-props-in",
			      "quantity": 500000000
			    }]
			  }, {
			    "date": "2008-01-01",
			    "tiers": [{
			      "cost": 0.000009,
			      "localizedDescription": "Posted Datum Metrics",
			      "name": "datum-props-in",
			      "quantity": 0
			    }]
			  }]
			}""";

	/** A list of invoices. */
	public static final String INVOICE_LIST = """
			{
			  "success": true,
			  "data": {
			    "currencyCode": "NZD",
			    "localizedTotalAmount": "$6.22",
			    "localizedTotalBalance": "$6.22",
			    "localizedTotalTaxAmount": "$0.81",
			    "results": [{
			      "amount": 6.22,
			      "balance": 6.22,
			      "consolidated": false,
			      "consolidatedInvoiceNumber": "INV-1JN",
			      "created": "2026-11-30 14:00:00Z",
			      "currencyCode": "NZD",
			      "id": "2001",
			      "invoiceNumber": "INV-1JL",
			      "localizedAmount": "$6.22",
			      "localizedBalance": "$6.22",
			      "localizedDate": "Tuesday, 1 December 2026",
			      "taxAmount": 0.81,
			      "timeZoneId": "Pacific/Auckland"
			    }],
			    "returnedResultCount": 1,
			    "startingOffset": 0,
			    "totalAmount": 6.22,
			    "totalBalance": 6.22,
			    "totalResults": 1,
			    "totalTaxAmount": 0.81
			  }
			}""";

	/** A list without invoices. */
	public static final String EMPTY_INVOICE_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 0,
			    "startingOffset": 0,
			    "returnedResultCount": 0,
			    "results": []
			  }
			}""";

	/** A list of consolidated invoices. */
	public static final String CONSOLIDATED_INVOICE_LIST = """
			{
			  "success": true,
			  "data": {
			    "currencyCode": "NZD",
			    "localizedTotalAmount": "$8.51",
			    "localizedTotalBalance": "$8.51",
			    "localizedTotalTaxAmount": "$1.11",
			    "results": [{
			      "amount": 8.51,
			      "balance": 8.51,
			      "consolidated": true,
			      "created": "2026-11-30 14:10:00Z",
			      "currencyCode": "NZD",
			      "id": "2003",
			      "invoiceNumber": "INV-1JN",
			      "localizedAmount": "$8.51",
			      "localizedBalance": "$8.51",
			      "localizedDate": "Tuesday, 1 December 2026",
			      "taxAmount": 1.11,
			      "timeZoneId": "Pacific/Auckland"
			    }],
			    "returnedResultCount": 1,
			    "startingOffset": 0,
			    "totalAmount": 8.51,
			    "totalBalance": 8.51,
			    "totalResults": 1,
			    "totalTaxAmount": 1.11
			  }
			}""";

	/** An invoice. */
	public static final String INVOICE = """
			{
			  "success": true,
			  "data": {
			    "amount": 6.22,
			    "balance": 6.22,
			    "consolidated": false,
			    "consolidatedInvoiceNumber": "INV-1JN",
			    "created": "2026-11-30 14:00:00Z",
			    "currencyCode": "NZD",
			    "draft": false,
			    "id": "2001",
			    "invoiceItems": [{
			      "amount": 5.41,
			      "created": "2026-11-30 14:00:00Z",
			      "currencyCode": "NZD",
			      "description": "datum-props-in",
			      "endDate": "2026-12-01",
			      "ended": "2026-11-30 11:00:00Z",
			      "id": "ff89e873-005f-45bc-9cb6-4bd540e1beaf",
			      "itemType": "USAGE",
			      "itemUsageRecords": [{
			        "amount": 1234567,
			        "cost": 5.40925615,
			        "localizedAmount": "1,234,567",
			        "localizedCost": "$5.41",
			        "localizedUnitType": "Properties",
			        "localizedUsageTiers": [{
			          "localizedDescription": "Tier 1",
			          "cost": 2.875,
			          "effectiveRate": 0.00000575,
			          "localizedCost": "$2.88",
			          "localizedEffectiveRate": "$0.00",
			          "localizedQuantity": "500,000",
			          "name": "Tier 1",
			          "quantity": 500000
			        }, {
			          "localizedDescription": "Tier 2",
			          "cost": 2.53425615,
			          "effectiveRate": 0.00000345,
			          "localizedCost": "$2.53",
			          "localizedEffectiveRate": "$0.00",
			          "localizedQuantity": "734,567",
			          "name": "Tier 2",
			          "quantity": 734567
			        }],
			        "unitType": "datum-props-in"
			      }],
			      "localizedAmount": "$5.41",
			      "localizedDescription": "Posted Properties",
			      "localizedEndDate": "1 Dec 2026",
			      "localizedStartDate": "1 Nov 2026",
			      "localizedTotalUsageAmount": "1,234,567",
			      "metadata": {
			        "tiers": [{
			          "cost": "2.87500000",
			          "name": "Tier 1",
			          "quantity": "500000"
			        }, {
			          "cost": "2.53425615",
			          "name": "Tier 2",
			          "quantity": "734567"
			        }],
			        "usage": {
			          "cost": "5.40925615",
			          "amount": "1234567",
			          "unitType": "datum-props-in"
			        }
			      },
			      "planName": "datum-props-in",
			      "startDate": "2026-11-01",
			      "timeZoneId": "Pacific/Auckland",
			      "totalUsageAmount": 1234567
			    }, {
			      "amount": 0.81,
			      "created": "2026-11-30 14:00:00Z",
			      "currencyCode": "NZD",
			      "description": "GST",
			      "endDate": "2026-12-01",
			      "ended": "2026-11-30 11:00:00Z",
			      "id": "c13d13e9-080b-475c-a929-040bb1c88a7b",
			      "itemType": "TAX",
			      "itemUsageRecords": [],
			      "localizedAmount": "$0.81",
			      "localizedDescription": "GST",
			      "localizedEndDate": "1 Dec 2026",
			      "localizedStartDate": "1 Nov 2026",
			      "localizedTotalUsageAmount": "0",
			      "planName": "GST",
			      "startDate": "2026-11-01",
			      "timeZoneId": "Pacific/Auckland",
			      "totalUsageAmount": 0
			    }],
			    "invoiceMonth": "2026-11",
			    "invoiceNumber": "INV-1JL",
			    "localizedAmount": "$6.22",
			    "localizedBalance": "$6.22",
			    "localizedDate": "1 December 2026",
			    "localizedInvoiceDateRange": "Nov 2026",
			    "localizedNonTaxAmount": "$5.41",
			    "localizedTaxAmount": "$0.81",
			    "localizedTaxInvoiceItemsGroupedByDescription": [{
			      "amount": 0.81,
			      "id": "c13d13e9-080b-475c-a929-040bb1c88a7b",
			      "localizedAmount": "$0.81",
			      "localizedDescription": "GST",
			      "localizedEndDate": "1 Dec 2026",
			      "localizedStartDate": "1 Nov 2026"
			    }],
			    "nodeUsageRecords": [{
			      "created": "2026-11-30 14:00:00Z",
			      "datumDaysStored": 0,
			      "datumOut": 0,
			      "datumPropertiesIn": 1234567,
			      "description": "Workshop",
			      "fluxDataIn": 0,
			      "instructionsIssued": 0,
			      "invoiceId": 2001,
			      "nodeId": 123
			    }],
			    "taxAmount": 0.81,
			    "timeZoneId": "Pacific/Auckland"
			  }
			}""";

	/** A consolidated invoice. */
	public static final String CONSOLIDATED_INVOICE = """
			{
			  "success": true,
			  "data": {
			    "amount": 8.51,
			    "balance": 8.51,
			    "consolidated": true,
			    "created": "2026-11-30 14:10:00Z",
			    "currencyCode": "NZD",
			    "draft": false,
			    "id": "2003",
			    "invoiceItems": [{
			      "amount": 5.41,
			      "created": "2026-11-30 14:00:00Z",
			      "currencyCode": "NZD",
			      "description": "datum-props-in",
			      "endDate": "2026-12-01",
			      "ended": "2026-11-30 11:00:00Z",
			      "id": "ff89e873-005f-45bc-9cb6-4bd540e1beaf",
			      "itemType": "USAGE",
			      "itemUsageRecords": [{
			        "amount": 1234567,
			        "cost": 5.40925615,
			        "localizedAmount": "1,234,567",
			        "localizedCost": "$5.41",
			        "localizedUnitType": "Properties",
			        "localizedUsageTiers": [{
			          "localizedDescription": "Tier 1",
			          "cost": 2.875,
			          "effectiveRate": 0.00000575,
			          "localizedCost": "$2.88",
			          "localizedEffectiveRate": "$0.00",
			          "localizedQuantity": "500,000",
			          "name": "Tier 1",
			          "quantity": 500000
			        }, {
			          "localizedDescription": "Tier 2",
			          "cost": 2.53425615,
			          "effectiveRate": 0.00000345,
			          "localizedCost": "$2.53",
			          "localizedEffectiveRate": "$0.00",
			          "localizedQuantity": "734,567",
			          "name": "Tier 2",
			          "quantity": 734567
			        }],
			        "unitType": "datum-props-in"
			      }],
			      "localizedAmount": "$5.41",
			      "localizedDescription": "Posted Properties",
			      "localizedEndDate": "1 Dec 2026",
			      "localizedStartDate": "1 Nov 2026",
			      "localizedTotalUsageAmount": "1,234,567",
			      "metadata": {
			        "tiers": [{
			          "cost": "2.87500000",
			          "name": "Tier 1",
			          "quantity": "500000"
			        }, {
			          "cost": "2.53425615",
			          "name": "Tier 2",
			          "quantity": "734567"
			        }],
			        "usage": {
			          "cost": "5.40925615",
			          "amount": "1234567",
			          "unitType": "datum-props-in"
			        }
			      },
			      "planName": "datum-props-in",
			      "startDate": "2026-11-01",
			      "timeZoneId": "Pacific/Auckland",
			      "totalUsageAmount": 1234567
			    }, {
			      "amount": 0.81,
			      "created": "2026-11-30 14:00:00Z",
			      "currencyCode": "NZD",
			      "description": "GST",
			      "endDate": "2026-12-01",
			      "ended": "2026-11-30 11:00:00Z",
			      "id": "c13d13e9-080b-475c-a929-040bb1c88a7b",
			      "itemType": "TAX",
			      "itemUsageRecords": [],
			      "localizedAmount": "$0.81",
			      "localizedDescription": "GST",
			      "localizedEndDate": "1 Dec 2026",
			      "localizedStartDate": "1 Nov 2026",
			      "localizedTotalUsageAmount": "0",
			      "planName": "GST",
			      "startDate": "2026-11-01",
			      "timeZoneId": "Pacific/Auckland",
			      "totalUsageAmount": 0
			    }, {
			      "amount": 1.99,
			      "created": "2026-11-30 14:00:00Z",
			      "currencyCode": "NZD",
			      "description": "datum-props-in",
			      "endDate": "2026-12-01",
			      "ended": "2026-11-30 11:00:00Z",
			      "id": "9a7ae7be-67df-4fa4-b841-b9b4302a8bc6",
			      "itemType": "USAGE",
			      "itemUsageRecords": [{
			        "amount": 345678,
			        "cost": 1.9876485,
			        "localizedAmount": "345,678",
			        "localizedCost": "$1.99",
			        "localizedUnitType": "Properties",
			        "localizedUsageTiers": [{
			          "localizedDescription": "Tier 1",
			          "cost": 1.9876485,
			          "effectiveRate": 0.00000575,
			          "localizedCost": "$1.99",
			          "localizedEffectiveRate": "$0.00",
			          "localizedQuantity": "345,678",
			          "name": "Tier 1",
			          "quantity": 345678
			        }],
			        "unitType": "datum-props-in"
			      }],
			      "localizedAmount": "$1.99",
			      "localizedDescription": "Posted Properties",
			      "localizedEndDate": "1 Dec 2026",
			      "localizedStartDate": "1 Nov 2026",
			      "localizedTotalUsageAmount": "345,678",
			      "metadata": {
			        "tiers": [{
			          "cost": "1.98764850",
			          "name": "Tier 1",
			          "quantity": "345678"
			        }],
			        "usage": {
			          "cost": "1.98764850",
			          "amount": "345678",
			          "unitType": "datum-props-in"
			        }
			      },
			      "planName": "datum-props-in",
			      "startDate": "2026-11-01",
			      "timeZoneId": "Pacific/Auckland",
			      "totalUsageAmount": 345678
			    }, {
			      "amount": 0.3,
			      "created": "2026-11-30 14:00:00Z",
			      "currencyCode": "NZD",
			      "description": "GST",
			      "endDate": "2026-12-01",
			      "ended": "2026-11-30 11:00:00Z",
			      "id": "b498cc1b-b7c7-4d9a-b6da-07673f319783",
			      "itemType": "TAX",
			      "itemUsageRecords": [],
			      "localizedAmount": "$0.30",
			      "localizedDescription": "GST",
			      "localizedEndDate": "1 Dec 2026",
			      "localizedStartDate": "1 Nov 2026",
			      "localizedTotalUsageAmount": "0",
			      "planName": "GST",
			      "startDate": "2026-11-01",
			      "timeZoneId": "Pacific/Auckland",
			      "totalUsageAmount": 0
			    }],
			    "invoiceMonth": "2026-11",
			    "invoiceNumber": "INV-1JN",
			    "localizedAccountInvoices": [{
			      "userId": 123,
			      "name": "Tester Dude",
			      "invoiceNumber": "INV-1JL",
			      "localizedAmount": "$6.22"
			    }, {
			      "userId": 124,
			      "name": "Branch Office",
			      "invoiceNumber": "INV-1JM",
			      "localizedAmount": "$2.29"
			    }],
			    "localizedAmount": "$8.51",
			    "localizedBalance": "$8.51",
			    "localizedDate": "1 December 2026",
			    "localizedInvoiceDateRange": "Nov 2026",
			    "localizedNonTaxAmount": "$7.40",
			    "localizedTaxAmount": "$1.11",
			    "localizedTaxInvoiceItemsGroupedByDescription": [{
			      "amount": 1.11,
			      "id": "c13d13e9-080b-475c-a929-040bb1c88a7b",
			      "localizedAmount": "$1.11",
			      "localizedDescription": "GST",
			      "localizedEndDate": "1 Dec 2026",
			      "localizedStartDate": "1 Nov 2026"
			    }],
			    "nodeUsageRecords": [],
			    "taxAmount": 1.11,
			    "timeZoneId": "Pacific/Auckland"
			  }
			}""";

	/** A preview of an invoice. */
	private static final String INVOICE_PREVIEW_DATA = """
			{
			  "amount": 1.54876025,
			  "balance": 1.54876025,
			  "consolidated": false,
			  "created": "2026-12-29 18:58:15.985002509Z",
			  "currencyCode": "NZD",
			  "draft": true,
			  "id": "-23108249",
			  "invoiceItems": [{
			    "amount": 1.34876025,
			    "created": "2026-12-29 18:58:15.986239667Z",
			    "currencyCode": "NZD",
			    "description": "datum-props-in",
			    "endDate": "2027-01-01",
			    "ended": "2026-12-31 11:00:00Z",
			    "id": "8814a4f0-9649-4149-acb0-73f3984d56d9",
			    "itemType": "USAGE",
			    "itemUsageRecords": [{
			      "amount": 234567,
			      "cost": 1.34876025,
			      "localizedAmount": "234,567",
			      "localizedCost": "$1.35",
			      "localizedUnitType": "Properties",
			      "localizedUsageTiers": [{
			        "localizedDescription": "Tier 1",
			        "cost": 1.34876025,
			        "effectiveRate": 0.00000575,
			        "localizedCost": "$1.35",
			        "localizedEffectiveRate": "$0.00",
			        "localizedQuantity": "234,567",
			        "name": "Tier 1",
			        "quantity": 234567
			      }],
			      "unitType": "datum-props-in"
			    }],
			    "localizedAmount": "$1.35",
			    "localizedDescription": "Posted Properties",
			    "localizedEndDate": "1 Jan 2027",
			    "localizedStartDate": "1 Dec 2026",
			    "localizedTotalUsageAmount": "234,567",
			    "metadata": {
			      "usage": {
			        "unitType": "datum-props-in",
			        "amount": "234567",
			        "cost": "1.34876025"
			      },
			      "tiers": [{
			        "name": "Tier 1",
			        "quantity": "234567",
			        "cost": "1.34876025"
			      }]
			    },
			    "planName": "datum-props-in",
			    "startDate": "2026-12-01",
			    "timeZoneId": "Pacific/Auckland",
			    "totalUsageAmount": 234567
			  }, {
			    "amount": 0.2,
			    "created": "2026-12-29 18:58:15.987359158Z",
			    "currencyCode": "NZD",
			    "description": "GST",
			    "endDate": "2027-01-01",
			    "ended": "2026-12-31 11:00:00Z",
			    "id": "f11cd3ff-4dd2-4245-8e7d-6ae668b86896",
			    "itemType": "TAX",
			    "itemUsageRecords": [],
			    "localizedAmount": "$0.20",
			    "localizedDescription": "GST",
			    "localizedEndDate": "1 Jan 2027",
			    "localizedStartDate": "1 Dec 2026",
			    "localizedTotalUsageAmount": "0",
			    "planName": "GST",
			    "startDate": "2026-12-01",
			    "timeZoneId": "Pacific/Auckland",
			    "totalUsageAmount": 0
			  }],
			  "invoiceMonth": "2026-12",
			  "invoiceNumber": "INV-3W5E1125R16CN",
			  "localizedAmount": "$1.55",
			  "localizedBalance": "$1.55",
			  "localizedDate": "30 December 2026",
			  "localizedInvoiceDateRange": "Dec 2026",
			  "localizedNonTaxAmount": "$1.35",
			  "localizedTaxAmount": "$0.20",
			  "localizedTaxInvoiceItemsGroupedByDescription": [{
			    "amount": 0.2,
			    "id": "f11cd3ff-4dd2-4245-8e7d-6ae668b86896",
			    "localizedAmount": "$0.20",
			    "localizedDescription": "GST",
			    "localizedEndDate": "1 Jan 2027",
			    "localizedStartDate": "1 Dec 2026"
			  }],
			  "nodeUsageRecords": [{
			    "created": "2026-12-29 18:58:15.985002509Z",
			    "datumDaysStored": 0,
			    "datumOut": 0,
			    "datumPropertiesIn": 234567,
			    "description": "Workshop",
			    "fluxDataIn": 0,
			    "instructionsIssued": 0,
			    "invoiceId": -23108249,
			    "nodeId": 123
			  }],
			  "taxAmount": 0.2,
			  "timeZoneId": "Pacific/Auckland"
			}""";

	/** A response with a preview of an invoice. */
	public static final String INVOICE_PREVIEW = """
			{
			  "success": true,
			  "data":""" + INVOICE_PREVIEW_DATA + "}";

	/** The status of a preview that is being made. */
	public static final String PREVIEW_STATUS_RUNNING = """
			{
			  "success": true,
			  "data": {
			    "state": "Running"
			  }
			}""";

	/** The status of a finished preview. */
	public static final String PREVIEW_STATUS_DONE = """
			{
			  "success": true,
			  "data": {
			    "state": "Done",
			    "invoice":""" + INVOICE_PREVIEW_DATA + "}}";

	/** A preview of a consolidated invoice. */
	private static final String CONSOLIDATED_INVOICE_PREVIEW_DATA = """
			{
			  "amount": 2.36863225,
			  "balance": 2.36863225,
			  "consolidated": true,
			  "created": "2026-12-29 18:58:17.424486767Z",
			  "currencyCode": "NZD",
			  "draft": true,
			  "id": "-23108249",
			  "invoiceItems": [{
			    "amount": 1.34876025,
			    "created": "2026-12-29 18:58:15.986239667Z",
			    "currencyCode": "NZD",
			    "description": "datum-props-in",
			    "endDate": "2027-01-01",
			    "ended": "2026-12-31 11:00:00Z",
			    "id": "8814a4f0-9649-4149-acb0-73f3984d56d9",
			    "itemType": "USAGE",
			    "itemUsageRecords": [{
			      "amount": 234567,
			      "cost": 1.34876025,
			      "localizedAmount": "234,567",
			      "localizedCost": "$1.35",
			      "localizedUnitType": "Properties",
			      "localizedUsageTiers": [{
			        "localizedDescription": "Tier 1",
			        "cost": 1.34876025,
			        "effectiveRate": 0.00000575,
			        "localizedCost": "$1.35",
			        "localizedEffectiveRate": "$0.00",
			        "localizedQuantity": "234,567",
			        "name": "Tier 1",
			        "quantity": 234567
			      }],
			      "unitType": "datum-props-in"
			    }],
			    "localizedAmount": "$1.35",
			    "localizedDescription": "Posted Properties",
			    "localizedEndDate": "1 Jan 2027",
			    "localizedStartDate": "1 Dec 2026",
			    "localizedTotalUsageAmount": "234,567",
			    "metadata": {
			      "usage": {
			        "unitType": "datum-props-in",
			        "amount": "234567",
			        "cost": "1.34876025"
			      },
			      "tiers": [{
			        "name": "Tier 1",
			        "quantity": "234567",
			        "cost": "1.34876025"
			      }]
			    },
			    "planName": "datum-props-in",
			    "startDate": "2026-12-01",
			    "timeZoneId": "Pacific/Auckland",
			    "totalUsageAmount": 234567
			  }, {
			    "amount": 0.2,
			    "created": "2026-12-29 18:58:15.987359158Z",
			    "currencyCode": "NZD",
			    "description": "GST",
			    "endDate": "2027-01-01",
			    "ended": "2026-12-31 11:00:00Z",
			    "id": "f11cd3ff-4dd2-4245-8e7d-6ae668b86896",
			    "itemType": "TAX",
			    "itemUsageRecords": [],
			    "localizedAmount": "$0.20",
			    "localizedDescription": "GST",
			    "localizedEndDate": "1 Jan 2027",
			    "localizedStartDate": "1 Dec 2026",
			    "localizedTotalUsageAmount": "0",
			    "planName": "GST",
			    "startDate": "2026-12-01",
			    "timeZoneId": "Pacific/Auckland",
			    "totalUsageAmount": 0
			  }, {
			    "amount": 0.709872,
			    "created": "2026-12-29 18:58:16.609507677Z",
			    "currencyCode": "NZD",
			    "description": "datum-props-in",
			    "endDate": "2027-01-01",
			    "ended": "2026-12-31 11:00:00Z",
			    "id": "698aa29d-8fa8-4bdc-a2e7-65f4617277fb",
			    "itemType": "USAGE",
			    "itemUsageRecords": [{
			      "amount": 123456,
			      "cost": 0.709872,
			      "localizedAmount": "123,456",
			      "localizedCost": "$0.71",
			      "localizedUnitType": "Properties",
			      "localizedUsageTiers": [{
			        "localizedDescription": "Tier 1",
			        "cost": 0.709872,
			        "effectiveRate": 0.00000575,
			        "localizedCost": "$0.71",
			        "localizedEffectiveRate": "$0.00",
			        "localizedQuantity": "123,456",
			        "name": "Tier 1",
			        "quantity": 123456
			      }],
			      "unitType": "datum-props-in"
			    }],
			    "localizedAmount": "$0.71",
			    "localizedDescription": "Posted Properties",
			    "localizedEndDate": "1 Jan 2027",
			    "localizedStartDate": "1 Dec 2026",
			    "localizedTotalUsageAmount": "123,456",
			    "metadata": {
			      "usage": {
			        "unitType": "datum-props-in",
			        "amount": "123456",
			        "cost": "0.70987200"
			      },
			      "tiers": [{
			        "name": "Tier 1",
			        "quantity": "123456",
			        "cost": "0.70987200"
			      }]
			    },
			    "planName": "datum-props-in",
			    "startDate": "2026-12-01",
			    "timeZoneId": "Pacific/Auckland",
			    "totalUsageAmount": 123456
			  }, {
			    "amount": 0.11,
			    "created": "2026-12-29 18:58:16.613226857Z",
			    "currencyCode": "NZD",
			    "description": "GST",
			    "endDate": "2027-01-01",
			    "ended": "2026-12-31 11:00:00Z",
			    "id": "61f60895-796f-40e3-bf9b-0f3380c3cc7d",
			    "itemType": "TAX",
			    "itemUsageRecords": [],
			    "localizedAmount": "$0.11",
			    "localizedDescription": "GST",
			    "localizedEndDate": "1 Jan 2027",
			    "localizedStartDate": "1 Dec 2026",
			    "localizedTotalUsageAmount": "0",
			    "planName": "GST",
			    "startDate": "2026-12-01",
			    "timeZoneId": "Pacific/Auckland",
			    "totalUsageAmount": 0
			  }],
			  "invoiceMonth": "2026-12",
			  "invoiceNumber": "INV-3W5E1125R16CN",
			  "localizedAccountInvoices": [{
			    "userId": 123,
			    "name": "Tester Dude",
			    "invoiceNumber": "INV-3W5E1125R16CN",
			    "localizedAmount": "$1.55"
			  }, {
			    "userId": 124,
			    "name": "Branch Office",
			    "invoiceNumber": "INV-3W5E1125R16CN",
			    "localizedAmount": "$0.82"
			  }],
			  "localizedAmount": "$2.37",
			  "localizedBalance": "$2.37",
			  "localizedDate": "30 December 2026",
			  "localizedInvoiceDateRange": "Dec 2026",
			  "localizedNonTaxAmount": "$2.06",
			  "localizedTaxAmount": "$0.31",
			  "localizedTaxInvoiceItemsGroupedByDescription": [{
			    "amount": 0.31,
			    "id": "f11cd3ff-4dd2-4245-8e7d-6ae668b86896",
			    "localizedAmount": "$0.31",
			    "localizedDescription": "GST",
			    "localizedEndDate": "1 Jan 2027",
			    "localizedStartDate": "1 Dec 2026"
			  }],
			  "nodeUsageRecords": [],
			  "taxAmount": 0.31,
			  "timeZoneId": "Pacific/Auckland"
			}""";

	/** A response with a preview of a consolidated invoice. */
	public static final String CONSOLIDATED_INVOICE_PREVIEW = """
			{
			  "success": true,
			  "data":""" + CONSOLIDATED_INVOICE_PREVIEW_DATA + "}";

	/** The status of a consolidated preview that is being made. */
	public static final String CONSOLIDATED_PREVIEW_STATUS_RUNNING = """
			{
			  "success": true,
			  "data": {
			    "state": "Running",
			    "accounts": [{
			      "userId": 123,
			      "name": "Tester Dude",
			      "state": "Done",
			      "invoiceNumber": "INV-3W5E1125R16CN",
			      "localizedAmount": "$1.55"
			    }, {
			      "userId": 124,
			      "name": "Branch Office",
			      "state": "Running"
			    }]
			  }
			}""";

	/** The status of a finished consolidated preview. */
	public static final String CONSOLIDATED_PREVIEW_STATUS_DONE = """
			{
			  "success": true,
			  "data": {
			    "state": "Done",
			    "accounts": [{
			      "userId": 123,
			      "name": "Tester Dude",
			      "state": "Done",
			      "invoiceNumber": "INV-3W5E1125R16CN",
			      "localizedAmount": "$1.55"
			    }, {
			      "userId": 124,
			      "name": "Branch Office",
			      "state": "Done",
			      "invoiceNumber": "INV-3W5E1125R16CN",
			      "localizedAmount": "$0.82"
			    }],
			    "invoice":""" + CONSOLIDATED_INVOICE_PREVIEW_DATA + "}}";

}
