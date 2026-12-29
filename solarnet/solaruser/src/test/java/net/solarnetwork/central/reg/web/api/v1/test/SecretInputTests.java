/* ==================================================================
 * SecretInputTests.java - 30/12/2026 6:25:09 PM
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

package net.solarnetwork.central.reg.web.api.v1.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.util.ClassUtils;
import jakarta.validation.Constraint;
import net.solarnetwork.central.domain.Secret;

/**
 * Verify the secrets of all inputs are marked, so they are not shown in error
 * responses.
 *
 * @author matt
 * @version 1.0
 */
public class SecretInputTests {

	/** Names of properties that are likely to be a secret. */
	private static final Pattern SECRET_NAME = Pattern.compile("password|passphrase|secret|pem$",
			Pattern.CASE_INSENSITIVE);

	private static boolean hasConstraint(Field field) {
		for ( Annotation annotation : field.getAnnotations() ) {
			if ( annotation.annotationType().isAnnotationPresent(Constraint.class) ) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Find all properties with a constraint and a name like a secret.
	 *
	 * @return the fields of the properties
	 */
	private static Set<Field> constrainedSecrets() {
		final var scanner = new ClassPathScanningCandidateComponentProvider(false) {

			@Override
			protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
				// include abstract classes
				return true;
			}
		};
		scanner.addIncludeFilter(
				(reader, _) -> reader.getClassMetadata().getClassName().endsWith("Input"));
		final Set<Field> result = new TreeSet<>(
				(l, r) -> l.toGenericString().compareTo(r.toGenericString()));
		for ( BeanDefinition def : scanner.findCandidateComponents("net.solarnetwork.central") ) {
			final Class<?> clazz = ClassUtils.resolveClassName(def.getBeanClassName(), null);
			Arrays.stream(clazz.getDeclaredFields())
					.filter(f -> SECRET_NAME.matcher(f.getName()).find() && hasConstraint(f))
					.forEach(result::add);
		}
		return result;
	}

	@Test
	public void secretsMarked() {
		// WHEN
		final Set<Field> result = constrainedSecrets();

		// THEN
		// @formatter:off
		then(result)
			.as("Secrets found, also in modules that a profile enables")
			.extracting(f -> f.getDeclaringClass().getSimpleName() + '.' + f.getName())
			.contains("CredentialConfigurationInput.password", "NodeCreateInput.keystorePassword",
					"UserKeyPairInput.keyPem", "UserKeyPairInput.password", "UserSecretInput.secret")
			;
		then(result)
			.as("All marked as a secret, so an error response does not show their value")
			.allMatch(f -> f.isAnnotationPresent(Secret.class))
			;
		// @formatter:on
	}

}
