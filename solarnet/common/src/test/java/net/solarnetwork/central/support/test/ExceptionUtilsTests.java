/* ==================================================================
 * ExceptionUtilsTests.java - 30/12/2026 4:52:16 PM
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

package net.solarnetwork.central.support.test;

import static jakarta.validation.ElementKind.METHOD;
import static jakarta.validation.ElementKind.PARAMETER;
import static jakarta.validation.ElementKind.PROPERTY;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.domain.Secret;
import net.solarnetwork.central.support.ExceptionUtils;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.Result.ErrorDetail;

/**
 * Test cases for the {@link ExceptionUtils} class.
 *
 * @author matt
 * @version 1.0
 */
public class ExceptionUtilsTests {

	private static Stream<Arguments> rejectedValues() {
		final UUID uuid = UUID.randomUUID();
		// @formatter:off
		return Stream.of(
				arguments(null, null),
				arguments("a", "a"),
				arguments("", ""),
				arguments(123L, "123"),
				arguments(List.of("a", "b"), "[a, b]"),
				arguments(new String[] { "a", "b" }, "[a, b]"),
				arguments(new String[] { "", null }, "[, null]"),
				arguments(new String[0], "[]"),
				arguments(new Long[] { 1L, 2L }, "[1, 2]"),
				arguments(new UUID[] { uuid }, "[" + uuid + "]"),
				arguments(new long[] { 1, 2 }, "[1, 2]"),
				arguments(new double[] { 1.5, 2 }, "[1.5, 2.0]"),
				arguments(new boolean[] { true }, "[true]"),
				arguments(new String[][] { { "a" }, { "b", "c" } }, "[[a], [b, c]]"),
				// bytes can be a secret
				arguments("secret".getBytes(StandardCharsets.UTF_8), null),
				arguments(new byte[0], null)
			);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("rejectedValues")
	public void rejectedValue(Object value, String expected) {
		// GIVEN
		final var errors = new BeanPropertyBindingResult(new Object(), "input");
		errors.addError(new FieldError("input", "field", value, false, null, null, "Bad value."));

		// WHEN
		final Result<Void> result = ExceptionUtils.generateErrorsResult(errors, "TEST", Locale.ENGLISH,
				new StaticMessageSource());

		// THEN
		// @formatter:off
		then(result.getErrors())
			.as("Error of field provided")
			.singleElement()
			.as("Location is the field, without the name of the object")
			.returns("field", from(ErrorDetail::getLocation))
			.returns("Bad value.", from(ErrorDetail::getMessage))
			.as("Rejected value described with its own values")
			.returns(expected, from(ErrorDetail::getRejectedValue))
			;
		// @formatter:on
	}

	/** An input with secrets. */
	public static class SecretInput {

		@Secret
		private String password = "p4ssw0rd";

		private String key = "p4ssw0rd";

		private String name = "p4ssw0rd";

		private SecretInput child;

		private List<SecretInput> children;

		/**
		 * Get the password, which has a field marked as a secret.
		 *
		 * @return the password
		 */
		public String getPassword() {
			return password;
		}

		/**
		 * Get the key, which is marked as a secret here.
		 *
		 * @return the key
		 */
		@Secret
		public String getKey() {
			return key;
		}

		/**
		 * Get the name, which is not a secret.
		 *
		 * @return the name
		 */
		public String getName() {
			return name;
		}

		/**
		 * Get the child.
		 *
		 * @return the child
		 */
		public SecretInput getChild() {
			return child;
		}

		/**
		 * Get the children.
		 *
		 * @return the children
		 */
		public List<SecretInput> getChildren() {
			return children;
		}

	}

	@ParameterizedTest
	@CsvSource({ "password,", "key,", "name,p4ssw0rd", "child.password,", "child.key,",
			"child.name,p4ssw0rd", "children[0].password,", "children[0].name,p4ssw0rd" })
	public void rejectedValue_secret(String field, String expected) {
		// GIVEN
		final var input = new SecretInput();
		input.child = new SecretInput();
		input.children = List.of(new SecretInput());
		final var errors = new BeanPropertyBindingResult(input, "input");
		errors.rejectValue(field, "bad", "Bad value.");

		// WHEN
		final Result<Void> result = ExceptionUtils.generateErrorsResult(errors, "TEST", Locale.ENGLISH,
				new StaticMessageSource());

		// THEN
		// @formatter:off
		then(result.getErrors())
			.as("Error of field provided")
			.singleElement()
			.as("Location is the path of the field, without the name of the object")
			.returns(field, from(ErrorDetail::getLocation))
			.as("Rejected value provided only if it is not a secret")
			.returns(expected, from(ErrorDetail::getRejectedValue))
			;
		// @formatter:on
	}

	/**
	 * A property path like the ones of a validation provider.
	 *
	 * @param nodes
	 *        the nodes
	 * @param value
	 *        the string value
	 */
	private record TestPath(List<Node> nodes, String value) implements Path {

		@Override
		public Iterator<Node> iterator() {
			return nodes.iterator();
		}

		@Override
		public String toString() {
			return value;
		}

	}

	private static TestPath testPath(String value, Object... kindsAndNames) {
		final List<Path.Node> nodes = new ArrayList<>();
		for ( int i = 0; i < kindsAndNames.length; i += 2 ) {
			final Path.Node node = mock(Path.Node.class);
			given(node.getKind()).willReturn((ElementKind) kindsAndNames[i]);
			given(node.getName()).willReturn((String) kindsAndNames[i + 1]);
			nodes.add(node);
		}
		return new TestPath(nodes, value);
	}

	private static Stream<Arguments> violationLocations() {
		// @formatter:off
		return Stream.of(
				arguments(testPath("name", PROPERTY, "name"), "name"),
				arguments(testPath("list[1].name", PROPERTY, "list", PROPERTY, "name"),
						"list[1].name"),
				// a method parameter
				arguments(testPath("save.input.name", METHOD, "save", PARAMETER, "input", PROPERTY,
						"name"), "name"),
				arguments(testPath("save.input.list[1].name", METHOD, "save", PARAMETER, "input",
						PROPERTY, "list", PROPERTY, "name"), "list[1].name"),
				arguments(testPath("save.input[1].name", METHOD, "save", PARAMETER, "input", PROPERTY,
						"name"), "[1].name"),
				// the parameter itself
				arguments(testPath("save.input", METHOD, "save", PARAMETER, "input"), "input")
			);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("violationLocations")
	public void violationLocation(Path path, String expected) {
		// GIVEN
		final ConstraintViolation<?> violation = mock(RETURNS_DEEP_STUBS);
		given(violation.getPropertyPath()).willReturn(path);
		given(violation.getConstraintDescriptor().getAnnotation()).willAnswer(
				_ -> NotNullExample.class.getDeclaredFields()[0].getAnnotation(NotNull.class));

		final var error = new FieldError("input", "name", null, false, null, null, "Bad value.");
		error.wrap(violation);
		final var errors = new BeanPropertyBindingResult(new Object(), "input");
		errors.addError(error);

		// WHEN
		final Result<Void> result = ExceptionUtils.generateErrorsResult(errors, "TEST", Locale.ENGLISH,
				new StaticMessageSource());

		// THEN
		// @formatter:off
		then(result.getErrors())
			.as("Error provided")
			.singleElement()
			.as("Location is the path in the input, without the names of the method and its parameter")
			.returns(expected, from(ErrorDetail::getLocation))
			.as("Code is the name of the constraint")
			.returns("NotNull", from(ErrorDetail::getCode))
			;
		// @formatter:on
	}

	private static final class NotNullExample {

		@NotNull
		private String name;

	}

	@Test
	public void rejectedValue_unknownProperty() {
		// GIVEN
		final var errors = new BeanPropertyBindingResult(new SecretInput(), "input");
		errors.addError(new FieldError("input", "foo", "bar", false, null, null, "Bad value."));

		// WHEN
		final Result<Void> result = ExceptionUtils.generateErrorsResult(errors, "TEST", Locale.ENGLISH,
				new StaticMessageSource());

		// THEN
		// @formatter:off
		then(result.getErrors())
			.as("Error of a property the input does not have is provided")
			.singleElement()
			.returns("bar", from(ErrorDetail::getRejectedValue))
			;
		// @formatter:on
	}

}
