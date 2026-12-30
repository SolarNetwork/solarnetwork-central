/* ==================================================================
 * BasicFilterTests.java - 31/12/2026 11:45:00 am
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

package net.solarnetwork.central.c2c.dao.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.c2c.dao.BasicFilter;

/**
 * Test cases for the {@link BasicFilter} class.
 *
 * @author matt
 * @version 1.0
 */
public class BasicFilterTests {

	@Test
	public void setServiceIdentifier() {
		// GIVEN
		final String ident = randomString();
		final BasicFilter filter = new BasicFilter();

		// WHEN
		filter.setServiceIdentifier(ident);

		// THEN
		// @formatter:off
		then(filter)
			.as("Service identifier set")
			.returns(new String[] { ident }, from(BasicFilter::getServiceIdentifiers))
			.returns(ident, from(BasicFilter::getServiceIdentifier))
			.returns(true, from(BasicFilter::hasServiceIdentifierCriteria))
			;
		// @formatter:on
	}

	@Test
	public void setServiceIdentifier_replace() {
		// GIVEN
		final String ident = randomString();
		final BasicFilter filter = new BasicFilter();
		filter.setServiceIdentifiers(new String[] { randomString(), randomString() });

		// WHEN
		filter.setServiceIdentifier(ident);

		// THEN
		then(filter.getServiceIdentifiers()).as("Service identifiers replaced").containsExactly(ident);
	}

	@Test
	public void setServiceIdentifier_null() {
		// GIVEN
		final BasicFilter filter = new BasicFilter();
		filter.setServiceIdentifiers(new String[] { randomString() });

		// WHEN
		filter.setServiceIdentifier(null);

		// THEN
		// @formatter:off
		then(filter)
			.as("Service identifiers removed")
			.returns(null, from(BasicFilter::getServiceIdentifiers))
			.returns(false, from(BasicFilter::hasServiceIdentifierCriteria))
			;
		// @formatter:on
	}

}
