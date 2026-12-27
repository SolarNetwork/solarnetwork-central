/* ==================================================================
 * DatumFilterSecurityPolicyEnforcerTests.java - 28/12/2026 9:30:00 am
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

package net.solarnetwork.central.datum.support.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.support.DatumFilterSecurityPolicyEnforcer;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Test cases for the {@link DatumFilterSecurityPolicyEnforcer} class.
 *
 * @author matt
 * @version 1.0
 */
public class DatumFilterSecurityPolicyEnforcerTests {

	private static final SecurityPolicy POLICY = BasicSecurityPolicy.builder()
			.withNodeIds(Set.of(1L, 2L)).withSourceIds(Set.of("/a/*")).build();

	private static DatumFilterSecurityPolicyEnforcer enforcer(@Nullable SecurityPolicy policy) {
		return new DatumFilterSecurityPolicyEnforcer(policy, "test");
	}

	private static DatumFilterCommand filter(Long @Nullable [] nodeIds, String @Nullable [] sourceIds) {
		final var filter = new DatumFilterCommand();
		filter.setNodeIds(nodeIds);
		filter.setSourceIds(sourceIds);
		return filter;
	}

	@Test
	public void notRestricted() {
		for ( SecurityPolicy policy : new SecurityPolicy[] { null, BasicSecurityPolicy.builder().build(),
				BasicSecurityPolicy.builder().withRefreshAllowed(false).build() } ) {
			// GIVEN
			final var enforcer = enforcer(policy);
			final var filter = filter(null, null);

			// THEN
			then(enforcer.restrictsDatum()).as("Datum not restricted by %s", policy).isFalse();
			then(enforcer.restrict(filter)).as("Filter unchanged").isSameAs(filter);
			then(enforcer.restrict(null)).as("No filter unchanged").isNull();
			then(enforcer.allows(null)).as("No filter allowed").isTrue();
		}
	}

	@Test
	public void noFilter() {
		// GIVEN
		final var enforcer = enforcer(POLICY);

		// THEN
		// @formatter:off
		then(enforcer.restrict(null))
			.as("Restricted to all the policy allows")
			.isNotNull()
			.returns(new String[] { "/a/*" }, from(DatumFilterCommand::getSourceIds))
			.satisfies(f -> then(f.getNodeIds()).containsExactlyInAnyOrder(1L, 2L))
			;
		then(enforcer.allows(null))
			.as("Not allowed as it is")
			.isFalse()
			;
		// @formatter:on
	}

	@Test
	public void allowed() {
		// GIVEN
		final var enforcer = enforcer(POLICY);
		final var filter = filter(new Long[] { 1L }, new String[] { "/a/b", "/a/?" });

		// THEN
		then(enforcer.restrict(filter)).as("Filter unchanged").isSameAs(filter);
		then(enforcer.allows(filter)).as("Allowed as it is").isTrue();
	}

	@Test
	public void someNotAllowed() {
		// GIVEN
		final var enforcer = enforcer(POLICY);
		final var filter = filter(new Long[] { 1L, 3L }, new String[] { "/a/b", "/b/c" });

		// THEN
		// @formatter:off
		then(enforcer.restrict(filter))
			.as("Restricted copy")
			.isNotSameAs(filter)
			.returns(new Long[] { 1L }, from(DatumFilterCommand::getNodeIds))
			.returns(new String[] { "/a/b" }, from(DatumFilterCommand::getSourceIds))
			;
		// @formatter:on
		then(filter.getNodeIds()).as("Given filter unchanged").containsExactly(1L, 3L);
		then(enforcer.allows(filter)).as("Not allowed as it is").isFalse();
	}

	@Test
	public void noneAllowed() {
		// GIVEN
		final var enforcer = enforcer(POLICY);

		for ( DatumFilterCommand filter : new DatumFilterCommand[] {
				filter(new Long[] { 3L }, new String[] { "/a/b" }),
				filter(new Long[] { 1L }, new String[] { "/b/c" }) } ) {
			// THEN
			// @formatter:off
			thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> enforcer.restrict(filter))
				;
			then(enforcer.allows(filter))
				.as("Not allowed")
				.isFalse()
				;
			// @formatter:on
		}
	}

	@Test
	public void emptyLists_matchNothing() {
		// GIVEN
		final var enforcer = enforcer(POLICY);
		final var filter = filter(new Long[0], new String[0]);

		// THEN
		then(enforcer.restrict(filter)).as("Filter unchanged").isSameAs(filter);
		then(enforcer.allows(filter)).as("Allowed as it is").isTrue();
	}

}
