/* ==================================================================
 * RunIfChangedTests.java - 1/01/2027 8:50:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.test.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;
import java.io.ByteArrayOutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;
import org.slf4j.LoggerFactory;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import net.solarnetwork.central.test.RunIfChanged;
import net.solarnetwork.central.test.RunIfChangedExtension;

/**
 * Test cases for the {@link RunIfChanged} annotation.
 *
 * <p>
 * These compile and run the tests of a small project in a temporary directory,
 * so its source code can be changed between runs.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class RunIfChangedTests {

	private static final String THING = """
			package demo;

			/** A thing. */
			public class Thing {
				public static String url() {
					return "http://localhost/a b"; // the URL
				}
			}
			""";

	private static final String METHOD_TESTS = """
			package demo;

			import static org.junit.jupiter.api.Assertions.assertTrue;
			import org.junit.jupiter.api.Test;
			import net.solarnetwork.central.test.RunIfChanged;

			public class ThingTests {
				@Test
				@RunIfChanged(Thing.class)
				public void slow() {
					assertTrue(Thing.url().startsWith("http://localhost/"));
				}

				@Test
				public void fast() {
				}
			}
			""";

	private static final String CLASS_TESTS = """
			package demo;

			import static org.junit.jupiter.api.Assertions.assertTrue;
			import org.junit.jupiter.api.Disabled;
			import org.junit.jupiter.api.Nested;
			import org.junit.jupiter.api.Test;
			import net.solarnetwork.central.test.RunIfChanged;

			@RunIfChanged(Thing.class)
			public class ThingTests {
				@Test
				public void one() {
					assertTrue(Thing.url().startsWith("http://localhost/"));
				}

				@Test
				@Disabled
				public void two() {
				}

				@Nested
				public class Inner {
					@Test
					public void three() {
					}
				}
			}
			""";

	private static final String PARAMETERIZED_TESTS = """
			package demo;

			import static org.junit.jupiter.api.Assertions.assertTrue;
			import org.junit.jupiter.params.ParameterizedTest;
			import org.junit.jupiter.params.provider.ValueSource;
			import net.solarnetwork.central.test.RunIfChanged;

			public class ThingTests {
				@ParameterizedTest
				@ValueSource(ints = { 1, 2, 3 })
				@RunIfChanged(Thing.class)
				public void slow(int i) {
					assertTrue(i != 2);
				}
			}
			""";

	private static final Pattern NEW_DIGEST = Pattern
			.compile("(\\S+) passed with changed code, so set digest = \"([0-9a-f]{16})\"");

	@TempDir
	private Path project;

	private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

	private Logger log;

	@BeforeEach
	public void setup() {
		// keep the messages of the demo tests off the console
		log = (Logger) LoggerFactory.getLogger(RunIfChangedExtension.class);
		log.setAdditive(false);
		log.addAppender(appender);
		appender.start();
	}

	@AfterEach
	public void teardown() {
		log.detachAppender(appender);
		log.setAdditive(true);
	}

	/** The outcome of running the demo tests. */
	private record Result(long passed, long failed, long skipped, String name, String digest) {
	}

	/**
	 * Compile and run the demo tests.
	 *
	 * @param thing
	 *        the source of the class under test
	 * @param tests
	 *        the source of the test class
	 * @param methodName
	 *        the test method to run, or {@code null} for all
	 * @return the result, with the new digest if one was logged
	 */
	private Result run(String thing, String tests, String methodName) throws Exception {
		final Path thingFile = write("src/main/java/demo/Thing.java", thing);
		final Path testFile = write("src/test/java/demo/ThingTests.java", tests);
		final Path classes = Files.createDirectories(project.resolve("build/classes"));

		final var out = new ByteArrayOutputStream();
		final int status = ToolProvider.getSystemJavaCompiler().run(null, out, out, "-proc:none",
				"-nowarn", "-cp", System.getProperty("java.class.path"), "-d", classes.toString(),
				thingFile.toString(), testFile.toString());
		then(status).as("Compiled: %s", out.toString(UTF_8)).isZero();

		appender.list.clear();
		final var listener = new SummaryGeneratingListener();
		try (var loader = new URLClassLoader(new URL[] { classes.toUri().toURL() },
				getClass().getClassLoader())) {
			final Class<?> testClass = loader.loadClass("demo.ThingTests");
			LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request().selectors(
					methodName != null ? selectMethod(testClass, methodName) : selectClass(testClass))
					.build(), listener);
		}
		final TestExecutionSummary summary = listener.getSummary();

		final List<Matcher> digests = appender.list.stream()
				.map(e -> NEW_DIGEST.matcher(e.getFormattedMessage())).filter(Matcher::find).toList();
		then(digests).as("At most one digest logged").hasSizeLessThan(2);
		return new Result(summary.getTestsSucceededCount(), summary.getTotalFailureCount(),
				summary.getTestsSkippedCount(), digests.isEmpty() ? null : digests.getFirst().group(1),
				digests.isEmpty() ? null : digests.getFirst().group(2));
	}

	private Path write(String name, String source) throws Exception {
		final Path file = project.resolve(name);
		Files.createDirectories(file.getParent());
		return Files.writeString(file, source);
	}

	private static String withDigest(String tests, String digest) {
		return tests.replace("@RunIfChanged(Thing.class)",
				"@RunIfChanged(value = Thing.class, digest = \"" + digest + "\")");
	}

	@Test
	public void method_skippedUntilCodeChanges() throws Exception {
		// GIVEN
		final Result first = run(THING, METHOD_TESTS, null);
		final String recorded = withDigest(METHOD_TESTS, first.digest);

		// WHEN
		final Result same = run(THING, recorded, null);
		final Result reformatted = run(
				THING.replace("A thing.", "Some thing.").replace("// the URL", "").replace("\t", "  "),
				recorded.replace("\t", "    "), null);
		final Result changedString = run(THING.replace("a b", "a  b"), recorded, null);
		final Result changedTest = run(THING, recorded.replace("fast()", "faster()"), null);

		// THEN
		// @formatter:off
		then(first)
			.as("Test without digest is run")
			.returns(2L, from(Result::passed))
			.returns(0L, from(Result::skipped))
			.as("Digest provided for the method")
			.returns("demo.ThingTests.slow", from(Result::name))
			;
		then(same)
			.as("Only the annotated test is skipped after recording its digest")
			.isEqualTo(new Result(1, 0, 1, null, null))
			;
		then(reformatted)
			.as("Changes to comments and white space do not matter")
			.isEqualTo(same)
			;
		then(changedString)
			.as("Change within string that contains // of class under test runs test")
			.returns(2L, from(Result::passed))
			.as("New digest provided")
			.extracting(Result::digest)
			.isNotNull()
			.isNotEqualTo(first.digest)
			;
		then(changedTest)
			.as("Change to test class runs test")
			.returns(2L, from(Result::passed))
			.as("New digest provided")
			.extracting(Result::digest)
			.isNotNull()
			.isNotIn(first.digest, changedString.digest)
			;
		// @formatter:on
	}

	@Test
	public void method_libraryClass() throws Exception {
		// GIVEN
		final String tests = METHOD_TESTS.replace("@RunIfChanged(Thing.class)",
				"@RunIfChanged({ Thing.class, org.slf4j.Logger.class })");

		// WHEN
		final Result without = run(THING, METHOD_TESTS, null);
		final Result with = run(THING, tests, null);

		// THEN
		// @formatter:off
		then(with)
			.as("Class without source included in digest")
			.extracting(Result::digest)
			.isNotNull()
			.isNotEqualTo(without.digest)
			;
		// @formatter:on
	}

	@Test
	public void method_longLiteral() throws Exception {
		// GIVEN
		final String thing = THING.replace("\"http://localhost/a b\"",
				"\"\"\"\nhttp://localhost/" + "\"a\" \\\\ // b\n".repeat(5_000) + "\"\"\"");

		// WHEN
		final Result first = run(thing, METHOD_TESTS, null);
		final Result changed = run(thing.replace("b\n\"\"\"", "c\n\"\"\""), METHOD_TESTS, null);

		// THEN
		// @formatter:off
		then(first)
			.as("Digest provided")
			.extracting(Result::digest)
			.isNotNull()
			;
		then(changed)
			.as("Change at end of literal, after what looks like a comment, is noticed")
			.extracting(Result::digest)
			.isNotNull()
			.isNotEqualTo(first.digest)
			;
		// @formatter:on
	}

	@Test
	public void method_failed() throws Exception {
		// WHEN
		final Result result = run(THING.replace("http:", "ftp:"), METHOD_TESTS, null);

		// THEN
		// @formatter:off
		then(result)
			.as("No digest provided for test that failed")
			.isEqualTo(new Result(1, 1, 0, null, null))
			;
		// @formatter:on
	}

	@Test
	public void parameterizedMethod() throws Exception {
		// WHEN
		final Result oneFailed = run(THING, PARAMETERIZED_TESTS, null);
		final Result allPassed = run(THING, PARAMETERIZED_TESTS.replace("i != 2", "i != 4"), null);

		// THEN
		// @formatter:off
		then(oneFailed)
			.as("No digest provided when just one invocation failed")
			.isEqualTo(new Result(2, 1, 0, null, null))
			;
		then(allPassed)
			.as("All invocations run")
			.returns(3L, from(Result::passed))
			.as("Digest provided once for the method")
			.returns("demo.ThingTests.slow", from(Result::name))
			;
		// @formatter:on
	}

	@Test
	public void testClass_skippedUntilCodeChanges() throws Exception {
		// GIVEN
		final Result first = run(THING, CLASS_TESTS, null);
		final String recorded = withDigest(CLASS_TESTS, first.digest);

		// WHEN
		final Result same = run(THING, recorded, null);
		final Result changed = run(THING.replace("a b", "c"), recorded, null);
		final Result failed = run(THING.replace("http:", "ftp:"), recorded, null);

		// THEN
		// @formatter:off
		then(first)
			.as("Tests without digest are run")
			.returns(2L, from(Result::passed))
			.as("Digest provided for the class, despite its disabled test")
			.returns("demo.ThingTests", from(Result::name))
			;
		then(same)
			.as("All tests in class skipped after recording its digest")
			.isEqualTo(new Result(0, 0, 3, null, null))
			;
		then(changed)
			.as("Change to class under test runs tests")
			.returns(2L, from(Result::passed))
			.as("New digest provided for the class")
			.returns("demo.ThingTests", from(Result::name))
			;
		then(failed)
			.as("No digest provided for class with test that failed")
			.isEqualTo(new Result(1, 1, 1, null, null))
			;
		// @formatter:on
	}

	@Test
	public void testClass_oneMethodRun() throws Exception {
		// WHEN
		final Result result = run(THING, CLASS_TESTS, "one");

		// THEN
		// @formatter:off
		then(result)
			.as("No digest provided for class when only some of its tests were run")
			.isEqualTo(new Result(1, 0, 0, null, null))
			;
		// @formatter:on
	}

}
