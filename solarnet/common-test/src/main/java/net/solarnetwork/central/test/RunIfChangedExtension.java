/* ==================================================================
 * RunIfChangedExtension.java - 1/01/2027 8:50:00 am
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

package net.solarnetwork.central.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.extension.ConditionEvaluationResult.disabled;
import static org.junit.jupiter.api.extension.ConditionEvaluationResult.enabled;
import static org.junit.platform.commons.support.AnnotationSupport.findAnnotatedMethods;
import static org.junit.platform.commons.support.AnnotationSupport.findAnnotation;
import static org.junit.platform.commons.support.AnnotationSupport.isAnnotated;
import static org.junit.platform.commons.support.ReflectionSupport.findNestedClasses;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.TestWatcher;
import org.junit.platform.commons.annotation.Testable;
import org.junit.platform.commons.support.HierarchyTraversalMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JUnit extension that implements the {@link RunIfChanged} annotation.
 *
 * @author matt
 * @version 1.0
 */
public class RunIfChangedExtension implements ExecutionCondition, TestWatcher {

	private static final Logger log = LoggerFactory.getLogger(RunIfChangedExtension.class);

	private static final Namespace NAMESPACE = Namespace.create(RunIfChangedExtension.class);

	/** The source folders to look for classes in, within a project. */
	private static final List<String> SOURCE_FOLDERS = List.of("src/main/java", "src/test/java",
			"src/testFixtures/java");

	/** The digest length, in bytes. */
	private static final int DIGEST_LENGTH = 8;

	/**
	 * Matches literals (as group 1), comments, and white space.
	 *
	 * <p>
	 * Literals must be matched so anything in them that looks like a comment is
	 * kept. The possessive quantifiers keep long literals from overflowing the
	 * stack.
	 * </p>
	 */
	// @formatter:off
	private static final Pattern LITERAL_OR_IGNORED = Pattern.compile(
			"(\"\"\"(?:\\\\.|\"(?!\"\")|[^\"\\\\])*+\"\"\"" // text block
			+ "|\"(?:\\\\.|[^\"\\\\\n])*+\""              // string
			+ "|'(?:\\\\.|[^'\\\\\n])*+')"                // character
			+ "|/\\*.*?\\*/|//[^\n]*+|\\s++", Pattern.DOTALL);
	// @formatter:on

	/** Matches a {@code RunIfChanged} annotation in normalized source. */
	private static final Pattern ANNOTATION = Pattern.compile("@[\\w.]*RunIfChanged\\([^()]*\\)");

	/**
	 * A test class or method that is running because its digest is different.
	 *
	 * <p>
	 * This is closed by JUnit, after the tests have finished.
	 * </p>
	 */
	private static final class ChangedTest implements AutoCloseable {

		private final String name;
		private final String digest;
		private final ExtensionContext context;
		private final Set<Method> remaining = ConcurrentHashMap.newKeySet();
		private volatile boolean failed;

		private ChangedTest(String name, String digest, ExtensionContext context,
				List<Method> testMethods) {
			super();
			this.name = name;
			this.digest = digest;
			this.context = context;
			this.remaining.addAll(testMethods);
		}

		@Override
		public void close() {
			if ( !failed && remaining.isEmpty() && context.getExecutionException().isEmpty() ) {
				log.warn("@RunIfChanged {} passed with changed code, so set digest = \"{}\"", name,
						digest);
			}
		}

	}

	/**
	 * Constructor.
	 */
	public RunIfChangedExtension() {
		super();
	}

	@Override
	public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
		final AnnotatedElement element = context.getElement().orElse(null);
		final RunIfChanged ann = findAnnotation(element, RunIfChanged.class).orElse(null);
		if ( element == null || ann == null ) {
			return enabled("No @RunIfChanged annotation");
		}

		final Class<?> testClass = context.getRequiredTestClass();
		final String digest = digest(testClass, ann.value());
		if ( digest.equals(ann.digest()) ) {
			return disabled("Code not changed since digest %s".formatted(digest));
		}

		// a method can be evaluated many times, if parameterized; the first one is within the class context
		final ExtensionContext owner = element instanceof Method ? context.getParent().orElse(context)
				: context;
		owner.getStore(NAMESPACE).computeIfAbsent(element, _ -> {
			if ( element instanceof Method m ) {
				return new ChangedTest(testClass.getName() + '.' + m.getName(), digest, owner,
						List.of(m));
			}
			return new ChangedTest(testClass.getName(), digest, owner, testMethods(testClass));
		});
		return enabled("Code changed: digest is %s, not [%s]".formatted(digest, ann.digest()));
	}

	@Override
	public void testSuccessful(ExtensionContext context) {
		changedTests(context, t -> t.remaining.remove(context.getRequiredTestMethod()));
	}

	@Override
	public void testDisabled(ExtensionContext context, Optional<String> reason) {
		testSuccessful(context);
	}

	@Override
	public void testAborted(ExtensionContext context, @Nullable Throwable cause) {
		changedTests(context, t -> t.failed = true);
	}

	@Override
	public void testFailed(ExtensionContext context, @Nullable Throwable cause) {
		changedTests(context, t -> t.failed = true);
	}

	private static void changedTests(ExtensionContext context, Consumer<ChangedTest> action) {
		// the store of the test's own context is already closed
		final ExtensionContext parent = context.getParent().orElseThrow();
		AnnotatedElement element = context.getRequiredTestMethod();
		Class<?> next = context.getRequiredTestClass();
		while ( element != null ) {
			final ChangedTest test = parent.getStore(NAMESPACE).get(element, ChangedTest.class);
			if ( test != null ) {
				action.accept(test);
			}
			element = next;
			next = (next != null ? next.getEnclosingClass() : null);
		}
	}

	private static List<Method> testMethods(Class<?> testClass) {
		final List<Method> result = new ArrayList<>(
				findAnnotatedMethods(testClass, Testable.class, HierarchyTraversalMode.TOP_DOWN));
		for ( Class<?> nested : findNestedClasses(testClass, c -> isAnnotated(c, Nested.class)) ) {
			result.addAll(testMethods(nested));
		}
		return result;
	}

	private static String digest(Class<?> testClass, Class<?>[] classes) {
		try {
			final MessageDigest md = MessageDigest.getInstance("SHA-256");
			md.update((byte) Runtime.version().feature());
			md.update(content(testClass));
			for ( Class<?> clazz : classes ) {
				md.update(content(clazz));
			}
			return HexFormat.of().formatHex(md.digest(), 0, DIGEST_LENGTH);
		} catch ( IOException | URISyntaxException | NoSuchAlgorithmException e ) {
			throw new ExtensionConfigurationException(
					"Error calculating @RunIfChanged digest for " + testClass.getName(), e);
		}
	}

	private static byte[] content(Class<?> clazz) throws IOException, URISyntaxException {
		Class<?> top = clazz;
		while ( top.getEnclosingClass() != null ) {
			top = top.getEnclosingClass();
		}
		final Path source = sourceFile(top);
		if ( source != null ) {
			return normalize(Files.readString(source)).getBytes(UTF_8);
		}
		// a library class file is the same everywhere; that is not true of our own class files, as
		// compilers differ and even comments change the line numbers in them
		try (InputStream in = top.getResourceAsStream(top.getSimpleName() + ".class")) {
			if ( in == null ) {
				throw new IOException("No source or class file found for " + top.getName());
			}
			return in.readAllBytes();
		}
	}

	private static @Nullable Path sourceFile(Class<?> clazz) throws URISyntaxException {
		final CodeSource codeSource = clazz.getProtectionDomain().getCodeSource();
		if ( codeSource == null ) {
			return null;
		}
		// works for both class folders and JARs within a project, from both Gradle and Eclipse
		final String name = clazz.getName().replace('.', '/') + ".java";
		Path dir = Path.of(codeSource.getLocation().toURI());
		while ( dir != null ) {
			for ( String folder : SOURCE_FOLDERS ) {
				final Path file = dir.resolve(folder).resolve(name);
				if ( Files.isRegularFile(file) ) {
					return file;
				}
			}
			dir = dir.getParent();
		}
		return null;
	}

	private static String normalize(String source) {
		final String code = LITERAL_OR_IGNORED.matcher(source)
				.replaceAll(m -> m.group(1) != null ? Matcher.quoteReplacement(m.group(1)) : "");
		return ANNOTATION.matcher(code).replaceAll("");
	}

}
