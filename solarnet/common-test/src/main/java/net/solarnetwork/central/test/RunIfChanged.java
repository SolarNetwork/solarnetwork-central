/* ==================================================================
 * RunIfChanged.java - 1/01/2027 8:50:00 am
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

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Run a slow test class or method only when the code it tests has changed.
 *
 * <p>
 * The {@link #digest()} records the code the test last passed with. The test is
 * skipped while the digest still matches, and runs as soon as it does not, so
 * nobody has to remember to run it. For example:
 * </p>
 *
 * <pre>
 * <code>&#64;Test
 * &#64;RunIfChanged(value = DelayQueueSet.class, digest = "0123456789abcdef")
 * public void threaded_long() {
 * 	// ...
 * }</code>
 * </pre>
 *
 * <p>
 * When a test runs because of a different digest and passes, the new digest is
 * logged, and shown on the Gradle console. Copy it into the annotation to have
 * the test skipped again. Until then the test runs every time. Leave the digest
 * out of a new test to get the first one.
 * </p>
 *
 * <p>
 * The digest covers:
 * </p>
 *
 * <ul>
 * <li>the source file of the test, except for its {@code @RunIfChanged}
 * annotations</li>
 * <li>the source file of each class in {@link #value()}, or the class file of a
 * class that comes from a library</li>
 * <li>the Java feature version, such as {@code 25}</li>
 * </ul>
 *
 * <p>
 * Comments and white space in source files are ignored. Other classes the test
 * depends on are <b>not</b> covered, including super classes, so list the ones
 * that matter. That makes this annotation a good fit for tests of
 * self-contained classes, and a poor one for tests that depend on things like a
 * database or a Spring application context.
 * </p>
 *
 * <p>
 * The digest of an annotated class is logged only when all of its tests have
 * run and passed. JUnit does not provide the results of
 * {@link org.junit.jupiter.api.TestFactory} tests, so do not use this
 * annotation with those.
 * </p>
 *
 * <p>
 * To run the tests regardless of their digest, set the
 * {@code junit.jupiter.conditions.deactivate} JUnit configuration parameter to
 * {@code *RunIfChangedExtension}.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Documented
@Target({ ElementType.TYPE, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(RunIfChangedExtension.class)
public @interface RunIfChanged {

	/**
	 * The classes under test.
	 *
	 * @return the classes to include in the digest, along with the test itself
	 */
	Class<?>[] value();

	/**
	 * The digest of the code the test last passed with.
	 *
	 * @return the digest, or an empty string to always run the test
	 */
	String digest() default "";

}
