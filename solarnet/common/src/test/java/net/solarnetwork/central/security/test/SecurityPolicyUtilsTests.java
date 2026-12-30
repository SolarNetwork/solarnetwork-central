/* ==================================================================
 * SecurityPolicyUtilsTests.java - 30/12/2026 4:45:00 pm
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

package net.solarnetwork.central.security.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import net.solarnetwork.central.security.SecurityPolicyUtils;

/**
 * Test cases for the {@link SecurityPolicyUtils} class.
 *
 * @author matt
 * @version 1.0
 */
public class SecurityPolicyUtilsTests {

	@Test
	public void metadataPathMayBeAllowed_noPaths() {
		// @formatter:off
		then(SecurityPolicyUtils.metadataPathMayBeAllowed(null, "/pm/a"))
			.as("Allowed without a restriction")
			.isTrue()
			;
		then(SecurityPolicyUtils.metadataPathMayBeAllowed(Set.of(), "/pm/a"))
			.as("Allowed with an empty restriction, as when viewing metadata")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			# policy   , path     , allowed
			/pm/a/b    , /pm/a/b  , true
			/pm/a/b    , pm/a/b   , true
			/pm/a/b    , //pm/a/b , true
			/pm/a/b    , /pm/a    , true
			/pm/a/b    , /pm      , true
			/pm/a/b    , /pm/a/c  , false
			/pm/a/b    , /pm/a/b/c, false
			/pm/a/b    , /pm/b    , false
			/pm/a/b    , /m       , true
			/pm/a/b    , /t       , false
			/pm/a/b    , /PM/a    , false
			/pm/a/b    , /pm//a   , false
			/pm/a/b    , /pm/a/   , false
			/pm/a/b    , /        , false
			/pm/a/**   , /pm/a    , true
			/pm/a/**   , /pm/a/b/c, true
			/pm/a/**   , /pm/b    , false
			/pm/*/b    , /pm/a    , true
			/pm/*/b    , /pm/a/c  , false
			/**/b/**   , /pm/a    , true
			/pm/a/b    , /pm/*    , false
			""")
	public void metadataPathMayBeAllowed(String pattern, String path, boolean expected) {
		// @formatter:off
		then(SecurityPolicyUtils.metadataPathMayBeAllowed(Set.of("/m/x/y", pattern), path))
			.as("Path %s allowed by %s", path, pattern)
			.isEqualTo(expected)
			;
		// @formatter:on
	}

}
