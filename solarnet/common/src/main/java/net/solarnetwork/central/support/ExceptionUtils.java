/* ==================================================================
 * ExceptionUtils.java - 11/08/2022 3:14:52 pm
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.support;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.BeansException;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.context.MessageSource;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.util.ObjectUtils;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import jakarta.validation.Validator;
import net.solarnetwork.central.domain.Secret;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.Result.ErrorDetail;

/**
 * Helpers for dealing with exceptions.
 *
 * @author matt
 * @version 1.2
 */
public final class ExceptionUtils {

	private ExceptionUtils() {
		// not available
	}

	/**
	 * Generate an error message from an {@link Errors} instance.
	 *
	 * @param e
	 *        the errors
	 * @param locale
	 *        the locale
	 * @param msgSrc
	 *        the message source
	 * @return the error message
	 */
	public static String generateErrorsMessage(@Nullable Errors e, @Nullable Locale locale,
			@Nullable MessageSource msgSrc) {
		String msg = nonnull(
				(msgSrc == null ? "Validation error"
						: msgSrc.getMessage("error.validation", null, "Validation error", locale)),
				"msg");
		if ( msgSrc != null && e != null && e.hasErrors() ) {
			StringBuilder buf = new StringBuilder();
			for ( ObjectError error : e.getAllErrors() ) {
				if ( !buf.isEmpty() ) {
					buf.append(" ");
				}
				buf.append(msgSrc.getMessage(error, locale));
			}
			msg = buf.toString();
		}
		return msg;
	}

	/**
	 * Generate an error result from an {@link Errors} instance.
	 *
	 * <p>
	 * The {@code message} will be generated via
	 * {@link #generateErrorsMessage(Errors, Locale, MessageSource)}.
	 * </p>
	 *
	 * @param <V>
	 *        the result type
	 * @param e
	 *        the errors
	 * @param code
	 *        the optional error code
	 * @param locale
	 *        the locale
	 * @param msgSrc
	 *        the message source
	 * @return the result
	 */
	public static <V> Result<V> generateErrorsResult(@Nullable Errors e, @Nullable String code,
			@Nullable Locale locale, @Nullable MessageSource msgSrc) {
		return generateErrorsResult(e, code, generateErrorsMessage(e, locale, msgSrc), locale, msgSrc);
	}

	/**
	 * Generate an error result from an {@link Errors} instance.
	 *
	 * <p>
	 * Special handling of {@link ConstraintViolation} is performed to extract
	 * the error path, and rejected value.
	 * </p>
	 *
	 * <p>
	 * The location of a field error is the path of the field. The name of the
	 * object is left out, because for a web request that is the name of a Java
	 * class. An error of the object as a whole has the object name as its
	 * location.
	 * </p>
	 *
	 * <p>
	 * The rejected value of an array has the values of the array, except for an
	 * array of bytes. That has no rejected value, because it can be a secret.
	 * Nor has a property that is marked as a {@link Secret}.
	 * </p>
	 *
	 * @param <V>
	 *        the result type
	 * @param e
	 *        the errors
	 * @param code
	 *        the optional error code
	 * @param message
	 *        the optional error message
	 * @param locale
	 *        the locale
	 * @param msgSrc
	 *        the message source
	 * @return the result
	 */
	public static <V> Result<V> generateErrorsResult(@Nullable Errors e, @Nullable String code,
			@Nullable String message, @Nullable Locale locale, @Nullable MessageSource msgSrc) {
		List<ErrorDetail> details = null;
		if ( msgSrc != null && e != null && e.hasErrors() ) {
			for ( ObjectError error : e.getGlobalErrors() ) {
				if ( details == null ) {
					details = new ArrayList<>(4);
				}
				String msg = msgSrc.getMessage(error, locale);
				details.add(new ErrorDetail(error.getObjectName(), null, msg));
			}
			for ( FieldError error : e.getFieldErrors() ) {
				if ( details == null ) {
					details = new ArrayList<>(4);
				}
				ConstraintViolation<?> violation = null;
				if ( error.contains(ConstraintViolation.class) ) {
					violation = error.unwrap(ConstraintViolation.class);
				}
				String location = (violation != null ? violationLocation(violation.getPropertyPath())
						: error.getField());
				String violationCode = (violation != null
						? violation.getConstraintDescriptor().getAnnotation().annotationType()
								.getSimpleName()
						: null);
				String msg = msgSrc.getMessage(error, locale);
				details.add(new ErrorDetail(location, violationCode, isSecret(e, error, violation) ? null
						: rejectedValueDescription(error.getRejectedValue()), msg));
			}
		}
		return Result.error(code, message, details);
	}

	/**
	 * Get the location of a constraint violation.
	 *
	 * <p>
	 * The path of a violation in a method argument starts with the names of the
	 * method and its parameter, like {@code save.inputs[1].name}. Those names
	 * mean nothing to a client, so they are left out, giving {@code [1].name}.
	 * </p>
	 *
	 * @param path
	 *        the path of the violation
	 * @return the location
	 */
	private static String violationLocation(Path path) {
		final String location = path.toString();
		final Iterator<Path.Node> itr = path.iterator();
		final Path.Node method = (itr.hasNext() ? itr.next() : null);
		if ( method == null || method.getKind() != ElementKind.METHOD || !itr.hasNext() ) {
			return location;
		}
		final String param = itr.next().getName();
		final String prefix = method.getName() + '.' + param;
		if ( !location.startsWith(prefix) ) {
			return location;
		}
		final String result = location.substring(prefix.length());
		if ( result.isEmpty() ) {
			return param;
		}
		return (result.startsWith(".") ? result.substring(1) : result);
	}

	/**
	 * Test if an error is of a property that is marked as a {@link Secret}.
	 *
	 * @param errors
	 *        the errors the error is from
	 * @param error
	 *        the error
	 * @param violation
	 *        the constraint violation of the error, if any
	 * @return {@code true} if the property is a secret
	 */
	private static boolean isSecret(Errors errors, FieldError error,
			@Nullable ConstraintViolation<?> violation) {
		Object bean = null;
		String property = null;
		if ( violation != null && violation.getLeafBean() != null ) {
			// the field can be relative to another object than the target of the errors
			bean = violation.getLeafBean();
			for ( Path.Node node : violation.getPropertyPath() ) {
				if ( node.getKind() == ElementKind.PROPERTY ) {
					property = node.getName();
				}
			}
		} else if ( errors instanceof BindingResult result ) {
			bean = result.getTarget();
			property = error.getField();
		}
		if ( bean == null || property == null ) {
			return false;
		}
		try {
			final TypeDescriptor type = PropertyAccessorFactory.forBeanPropertyAccess(bean)
					.getPropertyTypeDescriptor(property);
			return (type != null && type.hasAnnotation(Secret.class));
		} catch ( BeansException e ) {
			// not a property of the object
			return false;
		}
	}

	/**
	 * Describe a rejected value.
	 *
	 * <p>
	 * An array is described by its values, in the same way as a list, such as
	 * {@code [a, b]}. An array of bytes is not described at all, because it can
	 * be a secret.
	 * </p>
	 *
	 * @param value
	 *        the value to describe
	 * @return the description, or {@code null} if there is none
	 */
	private static @Nullable String rejectedValueDescription(@Nullable Object value) {
		if ( value == null || value instanceof byte[] ) {
			return null;
		}
		if ( value.getClass().isArray() ) {
			// also supports arrays of primitives
			return Arrays.deepToString(ObjectUtils.toObjectArray(value));
		}
		return value.toString();
	}

	/**
	 * Convert a constraint violation exception into a binding result.
	 *
	 * @param e
	 *        the exception
	 * @param validator
	 *        the validator
	 * @return the result
	 */
	public static BindingResult toBindingResult(ConstraintViolationException e,
			@Nullable Validator validator) {
		Object object = null;
		for ( ConstraintViolation<?> violation : e.getConstraintViolations() ) {
			if ( violation.getLeafBean() != null ) {
				object = violation.getLeafBean();
			} else {
				object = violation.getRootBean();
			}
			break;
		}
		try {
			BindingResult bindingResult = new BeanPropertyBindingResult(object, "input");
			if ( validator != null ) {
				new SpringValidatorAdapterSupport(validator, e, bindingResult);
			}
			return bindingResult;
		} catch ( IllegalStateException e2 ) {
			// try with root bean instead of leaf
			for ( ConstraintViolation<?> violation : e.getConstraintViolations() ) {
				object = violation.getRootBean();
				break;
			}
			BindingResult bindingResult = new BeanPropertyBindingResult(object, "input");
			try {
				if ( validator != null ) {
					new SpringValidatorAdapterSupport(validator, e, bindingResult);
				}
				return bindingResult;
			} catch ( IllegalStateException e3 ) {
				// fall back to generic message
				bindingResult.addError(new ObjectError("input", "Input is invalid."));
				return bindingResult;
			}
		}
	}

	private static class SpringValidatorAdapterSupport extends SpringValidatorAdapter {

		@SuppressWarnings({ "rawtypes", "unchecked" })
		private SpringValidatorAdapterSupport(Validator validator,
				ConstraintViolationException exception, BindingResult errors) {
			super(validator);
			processConstraintViolations((Set) exception.getConstraintViolations(), errors);
		}
	}

}
