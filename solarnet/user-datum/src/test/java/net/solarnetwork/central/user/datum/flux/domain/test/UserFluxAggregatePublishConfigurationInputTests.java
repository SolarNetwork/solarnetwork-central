/* ==================================================================
 * UserFluxAggregatePublishConfigurationInputTests.java - 26/06/2024 7:21:57 am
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

package net.solarnetwork.central.user.datum.flux.domain.test;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxAggregatePublishConfiguration;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxAggregatePublishConfigurationInput;

/**
 * Test cases for the {@link UserFluxAggregatePublishConfigurationInput} class.
 * 
 * @author matt
 * @version 1.1
 */
public class UserFluxAggregatePublishConfigurationInputTests {

	private Validator validator;

	@BeforeEach
	public void setup() {
		validator = Validation.buildDefaultValidatorFactory().getValidator();
	}

	private static UserFluxAggregatePublishConfigurationInput validInput() {
		UserFluxAggregatePublishConfigurationInput input = new UserFluxAggregatePublishConfigurationInput();
		input.setNodeIds(new Long[] { 1L, 2L });
		input.setSourceIds(new String[] { "a", "b" });
		input.setPublish(true);
		return input;
	}

	private static Set<String> violationPaths(
			Set<ConstraintViolation<UserFluxAggregatePublishConfigurationInput>> violations) {
		// the property and element index, without the container element name
		return violations.stream().map(v -> v.getPropertyPath().toString().replaceAll("\\..*", ""))
				.collect(Collectors.toSet());
	}

	@Test
	public void validate() {
		// WHEN
		var result = validator.validate(validInput());

		// THEN
		// @formatter:off
		then(result)
			.as("Valid input has no violations")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void validate_noLists() {
		// GIVEN
		UserFluxAggregatePublishConfigurationInput input = validInput();
		input.setNodeIds(null);
		input.setSourceIds(null);

		// WHEN
		var result = validator.validate(input);

		// THEN
		// @formatter:off
		then(result)
			.as("Omitted lists are valid, for all nodes and sources")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void validate_sourceIdTooLong() {
		// GIVEN
		UserFluxAggregatePublishConfigurationInput input = validInput();
		input.setSourceIds(new String[] { "a", "x".repeat(65) });

		// WHEN
		var result = validator.validate(input);

		// THEN
		// @formatter:off
		then(violationPaths(result))
			.as("Source ID longer than 64 characters is a violation")
			.containsExactly("sourceIds[1]")
			;
		// @formatter:on
	}

	@Test
	public void validate_sourceIdBlank() {
		// GIVEN
		UserFluxAggregatePublishConfigurationInput input = validInput();
		input.setSourceIds(new String[] { " " });

		// WHEN
		var result = validator.validate(input);

		// THEN
		// @formatter:off
		then(violationPaths(result))
			.as("Blank source ID is a violation")
			.containsExactly("sourceIds[0]")
			;
		// @formatter:on
	}

	@Test
	public void validate_nodeIdNull() {
		// GIVEN
		UserFluxAggregatePublishConfigurationInput input = validInput();
		input.setNodeIds(new Long[] { 1L, null });

		// WHEN
		var result = validator.validate(input);

		// THEN
		// @formatter:off
		then(violationPaths(result))
			.as("Null node ID is a violation")
			.containsExactly("nodeIds[1]")
			;
		// @formatter:on
	}

	@Test
	public void toEntity() {
		// GIVEN
		UserFluxAggregatePublishConfigurationInput input = new UserFluxAggregatePublishConfigurationInput();
		input.setNodeIds(new Long[] { 1L, 2L });
		input.setPublish(true);
		input.setRetain(true);
		input.setSourceIds(new String[] { "a", "b" });

		// WHEN
		var id = unassignedEntityIdKey(randomLong());
		var conf = input.toEntity(id, Instant.now());

		// THEN
		// @formatter:off
		then(conf)
			.as("Configuration created")
			.isNotNull()
			.as("ID copied")
			.returns(id, from(UserFluxAggregatePublishConfiguration::getId))
			.as("Publish flag copied")
			.returns(input.isPublish(), from(UserFluxAggregatePublishConfiguration::isPublish))
			.as("Retain flag copied")
			.returns(input.isRetain(), from(UserFluxAggregatePublishConfiguration::isRetain))
			.satisfies(c -> {
				then(c.getNodeIds())
					.as("Node IDs are sorted")
					.containsExactly(input.getNodeIds())
					;
				then(c.getSourceIds())
					.as("Node IDs are sorted")
					.containsExactly(input.getSourceIds())
					;
			})
			;		
		// @formatter:on
	}

	@Test
	public void toEntity_sortNodeIds() {
		// GIVEN
		UserFluxAggregatePublishConfigurationInput input = new UserFluxAggregatePublishConfigurationInput();
		input.setNodeIds(new Long[] { 3L, 5L, 2L });

		// WHEN
		var id = unassignedEntityIdKey(randomLong());
		var conf = input.toEntity(id, Instant.now());

		// THEN
		// @formatter:off
		then(conf)
			.as("Configuration created")
			.isNotNull()
			.as("ID copied")
			.returns(id, from(UserFluxAggregatePublishConfiguration::getId))
			.satisfies(c -> {
				then(c.getNodeIds())
					.as("Node IDs are sorted")
					.containsExactly(2L, 3L, 5L)
					;
			})
			;		
		// @formatter:on
	}

	@Test
	public void toEntity_sortSourceIds() {
		// GIVEN
		UserFluxAggregatePublishConfigurationInput input = new UserFluxAggregatePublishConfigurationInput();
		input.setSourceIds(new String[] { "c", "e", "b" });

		// WHEN
		var id = unassignedEntityIdKey(randomLong());
		var conf = input.toEntity(id, Instant.now());

		// THEN
		// @formatter:off
		then(conf)
			.as("Configuration created")
			.isNotNull()
			.as("ID copied")
			.returns(id, from(UserFluxAggregatePublishConfiguration::getId))
			.satisfies(c -> {
				then(c.getSourceIds())
					.as("Source IDs are sorted")
					.containsExactly("b", "c", "e")
					;
			})
			;		
		// @formatter:on
	}

}
