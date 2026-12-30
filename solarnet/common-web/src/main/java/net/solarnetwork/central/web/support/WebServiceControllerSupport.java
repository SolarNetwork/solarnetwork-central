/* ==================================================================
 * WebServiceControllerSupport.java - Dec 18, 2012 7:29:54 AM
 *
 * Copyright 2007-2012 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.web.support;

import static net.solarnetwork.central.web.WebUtils.GLOBAL_WEB_LOG;
import static net.solarnetwork.central.web.WebUtils.requestDescription;
import static net.solarnetwork.central.web.WebUtils.userPrincipalName;
import static net.solarnetwork.central.web.support.WebServiceGlobalControllerSupport.message;
import static net.solarnetwork.central.web.support.WebServiceGlobalControllerSupport.typeMismatchMessage;
import static net.solarnetwork.domain.Result.error;
import java.sql.SQLException;
import java.time.DateTimeException;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.BeanInstantiationException;
import org.springframework.beans.InvalidPropertyException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.Conventions;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.InvalidDataAccessResourceUsageException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.BindException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import jakarta.annotation.Nullable;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.support.ExceptionUtils;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.Result.ErrorDetail;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonPointer;
import tools.jackson.core.exc.InputCoercionException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.ValueInstantiationException;

/**
 * A base class to support web service style controllers.
 *
 * @author matt
 * @version 3.3
 */
@RestControllerAdvice(annotations = GlobalExceptionRestController.class)
@Order(100)
public final class WebServiceControllerSupport {

	/** The default format pattern for a date property. */
	public static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd";

	/** The default format pattern for a date and time property. */
	public static final String DEFAULT_DATE_TIME_FORMAT = "yyyy-MM-dd'T'HH:mm";

	/**
	 * The default format pattern for adate and time property with an explicit
	 * {@literal Z} time zone.
	 *
	 * @since 1.12
	 */
	public static final String DEFAULT_DATE_TIME_FORMAT_Z = "yyyy-MM-dd'T'HH:mm'Z'";

	/**
	 * An alternate format pattern for a date and time property using a space
	 * delimiter between the date and time.
	 *
	 * @since 1.12
	 */
	public static final String ALT_DATE_TIME_FORMAT = "yyyy-MM-dd HH:mm";

	/**
	 * An alternate format pattern for a date and time property with an explicit
	 * {@literal Z} time zone using a space delimiter between the date and time.
	 *
	 * @since 1.12
	 */
	public static final String ALT_DATE_TIME_FORMAT_Z = "yyyy-MM-dd HH:mm'Z'";

	/**
	 * The default format pattern for a millisecond-precise date and time
	 * property.
	 *
	 * @since 1.12
	 */
	public static final String DEFAULT_TIMESTAMP_FORMAT = "yyyy-MM-dd'T'HH:mm:ss.SSS";

	/**
	 * The default format pattern for a millisecond-precise date and time
	 * property with an explicit {@literal Z} time zone.
	 *
	 * @since 1.12
	 */
	public static final String DEFAULT_TIMESTAMP_FORMAT_Z = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";

	/**
	 * An alternate format pattern for a millisecond-precise date and time
	 * property using a space delimiter between the date and time.
	 *
	 * @since 1.12
	 */
	public static final String ALT_TIMESTAMP_FORMAT = "yyyy-MM-dd HH:mm:ss.SSS";

	/**
	 * An alternate format pattern for a millisecond-precise date and time
	 * property with an explicit {@literal Z} time zone using a space delimiter
	 * between the date and time.
	 *
	 * @since 1.12
	 */
	public static final String ALT_TIMESTAMP_FORMAT_Z = "yyyy-MM-dd HH:mm:ss.SSS'Z'";

	@Autowired
	private @Nullable MessageSource messageSource;

	@Value("${spring.servlet.multipart.max-file-size:1MB}")
	private DataSize maxUploadSize = DataSize.ofMegabytes(1);

	@Autowired(required = false)
	private @Nullable Validator validator;

	/**
	 * Handle an {@link BeanInstantiationException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.15
	 */
	@ExceptionHandler(BeanInstantiationException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleBeanInstantiationException(BeanInstantiationException e,
			WebRequest request) {
		GLOBAL_WEB_LOG.debug("BeanInstantiationException in request {}: {}", requestDescription(request),
				e.getMessage(), e);
		return error("422", "Malformed request data.");
	}

	/**
	 * Handle a {@link TypeMismatchException}.
	 *
	 * <p>
	 * This has to be handled here, as well as in
	 * {@link WebServiceGlobalControllerSupport}, or else the exception could be
	 * handled as one of its causes, such as a {@link DateTimeParseException}.
	 * </p>
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 * @since 1.4
	 */
	@ExceptionHandler(TypeMismatchException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleTypeMismatchException(TypeMismatchException e, WebRequest request,
			Locale locale) {
		GLOBAL_WEB_LOG.debug("TypeMismatchException in request {}", requestDescription(request), e);
		return error(null, typeMismatchMessage(e, messageSource, locale));
	}

	/**
	 * Handle an {@link UnsupportedOperationException} as a {@literal 404} error
	 * status.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.15
	 */
	@ExceptionHandler(UnsupportedOperationException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.NOT_FOUND)
	public Result<Void> handleUnsupportedOperationException(UnsupportedOperationException e,
			WebRequest request) {
		GLOBAL_WEB_LOG.debug("UnsupportedOperationException in request {}", requestDescription(request),
				e);
		return error("404", e.getMessage());
	}

	/**
	 * Handle a {@link JacksonException}, presuming from malformed JSON input.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.6
	 */
	@ExceptionHandler(JacksonException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleJsonParseException(JacksonException e, WebRequest request) {
		GLOBAL_WEB_LOG.debug("JacksonException in request {}", requestDescription(request), e);
		return error(null, "Malformed JSON: " + e.getOriginalMessage());
	}

	/**
	 * Handle a {@link DateTimeParseException}, from malformed date input.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.15
	 */
	@ExceptionHandler(DateTimeParseException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleDateTimeParseException(DateTimeParseException e, WebRequest request) {
		GLOBAL_WEB_LOG.debug("DateTimeParseException in request {}", requestDescription(request), e);
		return error(null, "Malformed date string: " + e.getMessage());
	}

	/**
	 * Handle a general {@link DateTimeException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return the error response object
	 * @since 2.0
	 */
	@ExceptionHandler(DateTimeException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleDateTimeException(DateTimeException e, WebRequest request) {
		GLOBAL_WEB_LOG.debug("DateTimeException in request {}", requestDescription(request), e);
		return error(null, "Date exception: " + e.getMessage());
	}

	/**
	 * Handle a {@link HttpMessageNotReadableException}, from missing, malformed
	 * or invalid JSON input.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 * @since 1.6
	 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleHttpMessageNotReadableException(HttpMessageNotReadableException e,
			WebRequest request, Locale locale) {
		final Throwable cause = e.getCause();
		if ( cause == null ) {
			GLOBAL_WEB_LOG.debug("Missing body in request {}", requestDescription(request), e);
			return error(null, message(messageSource, "error.web.missing-body",
					"The request body is required.", locale));
		} else if ( cause instanceof DatabindException || cause instanceof InputCoercionException ) {
			// the JSON syntax is valid, but a value within it is not
			GLOBAL_WEB_LOG.debug("Invalid JSON value in request {}", requestDescription(request), e);
			return error(null, invalidJsonMessage((JacksonException) cause, locale));
		}
		Throwable t = e.getMostSpecificCause();
		if ( t instanceof JacksonException ex ) {
			return handleJsonParseException(ex, request);
		} else if ( t instanceof DateTimeParseException ex ) {
			return handleDateTimeParseException(ex, request);
		}
		GLOBAL_WEB_LOG.warn("HttpMessageNotReadableException in request {}: {}",
				requestDescription(request), e.toString());
		return error(null, "Malformed request: " + e.getMessage());
	}

	/**
	 * Get the message for JSON that has a value that is not valid.
	 *
	 * @param e
	 *        the exception from reading the JSON
	 * @param locale
	 *        the locale
	 * @return the message
	 */
	private @Nullable String invalidJsonMessage(JacksonException e, Locale locale) {
		if ( e instanceof ValueInstantiationException ex && !ex.getType().isEnumType()
				&& ex.getCause() instanceof IllegalArgumentException iae && iae.getMessage() != null ) {
			// a constructor did not accept an argument, and its message says which
			return iae.getMessage();
		}
		final String path = jsonPropertyPath(e);
		if ( path.isEmpty() ) {
			return message(messageSource, "error.web.invalid-body", "The request body is not valid.",
					locale);
		}
		// there is no exception type for a missing value, only these messages
		final String msg = e.getOriginalMessage();
		if ( msg.startsWith("Missing required creator property")
				|| msg.startsWith("Cannot map `null` into type") ) {
			return message(messageSource, "validation.property.required",
					"The ''{0}'' property is required.", locale, path);
		}
		return typeMismatchMessage(path, messageSource, locale);
	}

	/**
	 * Get the path of the JSON property that caused an exception.
	 *
	 * @param e
	 *        the exception
	 * @return the path, like {@code foo.bar[0]}, or an empty string if the
	 *         exception is about the JSON as a whole
	 */
	private static String jsonPropertyPath(JacksonException e) {
		JsonPointer path = JsonPointer.empty();
		for ( JacksonException.Reference ref : e.getPath() ) {
			if ( ref.getPropertyName() != null ) {
				path = path.appendProperty(ref.getPropertyName());
			} else if ( ref.getIndex() >= 0 ) {
				path = path.appendIndex(ref.getIndex());
			}
		}
		if ( e.processor() instanceof JsonParser p ) {
			// custom deserializers do not add the property they were reading to the path,
			// so use the position of the parser if that goes deeper
			final JsonPointer position = p.streamReadContext().pathAsPointer();
			if ( position.length() > path.length() ) {
				path = position;
			}
		}
		final StringBuilder buf = new StringBuilder();
		for ( ; !path.matches(); path = path.tail() ) {
			if ( path.mayMatchElement() ) {
				buf.append('[').append(path.getMatchingIndex()).append(']');
				continue;
			}
			if ( !buf.isEmpty() ) {
				buf.append('.');
			}
			buf.append(path.getMatchingProperty());
		}
		return buf.toString();
	}

	/**
	 * Handle a {@link DataIntegrityViolationException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 * @since 1.8
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleDataIntegrityViolationException(DataIntegrityViolationException e,
			WebRequest request, Locale locale, HttpServletRequest servletRequest) {
		GLOBAL_WEB_LOG.warn("DataIntegrityViolationException in request {}: {}",
				requestDescription(request), e.toString());
		String msg;
		String msgKey;
		String code;
		Object[] params = new Object[] { e.getMostSpecificCause().getMessage() };
		if ( e instanceof DuplicateKeyException ) {
			msg = "Duplicate key";
			msgKey = "error.dao.duplicateKey";
			code = "DAO.00101";
		} else {
			SQLException sqlEx = null;
			Throwable t = e;
			String sqlState = null;
			while ( t.getCause() != null ) {
				t = t.getCause();
				if ( t instanceof SQLException ) {
					sqlEx = (SQLException) t;
					break;
				}
			}
			if ( sqlEx != null ) {
				GLOBAL_WEB_LOG.warn("Root SQLException from {}: {}", e.getMessage(), sqlEx.getMessage(),
						sqlEx);
				sqlState = sqlEx.getSQLState();
				if ( sqlEx.getMessage() != null ) {
					params[0] = sqlEx.getMessage();
				}
			}
			if ( sqlState != null && sqlState.startsWith("22") ) {
				// Class 22 — Data Exception
				msg = "Invalid query parameter";
				msgKey = "error.dao.sqlState.class.22";
				code = "DAO.00103";
			} else if ( sqlState != null && sqlState.startsWith("23") ) {
				msg = "Integrity constraint violation";
				if ( sqlState.equals("23503") ) {
					msgKey = "error.dao.sqlState.class.23503";
					if ( HttpMethod.DELETE.matches(servletRequest.getMethod()) ) {
						msgKey += ".delete";
					}
					code = "DAO.00105";
				} else {
					msgKey = "error.dao.sqlState.class.23";
					code = "DAO.00104";
				}
			} else {
				msg = "Data integrity violation";
				msgKey = "error.dao.dataIntegrityViolation";
				code = "DAO.00100";
			}
		}
		if ( messageSource != null ) {
			msg = messageSource.getMessage(msgKey, params, msg, locale);
		}
		return error(code, msg);
	}

	/**
	 * Handle a {@link DataRetrievalFailureException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 * @since 1.15
	 */
	@ExceptionHandler(DataRetrievalFailureException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.NOT_FOUND)
	public Result<Void> handleDataRetrievalFailureException(DataRetrievalFailureException e,
			WebRequest request, Locale locale) {
		GLOBAL_WEB_LOG.debug("DataRetrievalFailureException in request {}, user [{}]",
				requestDescription(request), userPrincipalName(request), e);
		String msg;
		String msgKey;
		String code;
		msg = "Key not found";
		msgKey = "error.dao.keyNotFound";
		code = "DAO.00102";
		if ( messageSource != null ) {
			msg = messageSource.getMessage(msgKey,
					new Object[] { e.getMostSpecificCause().getMessage() }, msg, locale);
		}
		return error(code, msg);
	}

	/**
	 * Handle a {@link InvalidDataAccessResourceUsageException} .
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the desired locale
	 * @return an error response object
	 * @since 1.18
	 */
	@ExceptionHandler(InvalidDataAccessResourceUsageException.class)
	@ResponseBody
	@ResponseStatus
	public Result<Void> handleInvalidDataAccessResourceUsageException(
			InvalidDataAccessResourceUsageException e, WebRequest request, Locale locale) {
		GLOBAL_WEB_LOG.error("InvalidDataAccessResourceUsageException in request {}",
				requestDescription(request), e.getMostSpecificCause());
		String msg = "Internal error";
		String msgKey = "error.dao.invalidResourceUsage";
		String code = "DAO.00500";
		if ( messageSource != null ) {
			msg = messageSource.getMessage(msgKey,
					new Object[] { e.getMostSpecificCause().getMessage() }, msg, locale);
		}
		return error(code, msg);
	}

	/**
	 * Handle an {@link ConstraintViolationException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 */
	@ExceptionHandler(ConstraintViolationException.class)
	@ResponseBody
	@ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleConstraintViolationException(ConstraintViolationException e,
			WebRequest request, Locale locale) {
		GLOBAL_WEB_LOG.debug("ConstraintViolationException in request {}: {}",
				requestDescription(request), e.toString());
		BindingResult errors = ExceptionUtils.toBindingResult(e, validator);
		return ExceptionUtils.generateErrorsResult(errors, "VAL.00003", locale, messageSource);
	}

	/**
	 * Handle an {@link BindException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 */
	@ExceptionHandler(BindException.class)
	@ResponseBody
	@ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleBindException(BindException e, WebRequest request, Locale locale) {
		GLOBAL_WEB_LOG.debug("BindException in request {}: {}", requestDescription(request),
				e.toString());
		return ExceptionUtils.generateErrorsResult(e, "VAL.00004", locale, messageSource);
	}

	/**
	 * Handle a {@link HandlerMethodValidationException}.
	 *
	 * <p>
	 * This is thrown instead of {@link BindException} when Spring validates a
	 * handler method's parameters, such as a {@code @Valid} list request body.
	 * </p>
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 * @since 3.2
	 */
	@ExceptionHandler(HandlerMethodValidationException.class)
	@ResponseBody
	@ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleHandlerMethodValidationException(HandlerMethodValidationException e,
			WebRequest request, Locale locale) {
		GLOBAL_WEB_LOG.debug("HandlerMethodValidationException in request {}: {}",
				requestDescription(request), e.toString());
		final List<ErrorDetail> details = new ArrayList<>(4);
		final StringBuilder buf = new StringBuilder();
		for ( ParameterValidationResult result : e.getParameterValidationResults() ) {
			if ( result instanceof ParameterErrors errors ) {
				final Result<Void> r = ExceptionUtils.generateErrorsResult(withArgumentCodes(errors),
						null, locale, messageSource);
				appendMessage(buf, r.getMessage());
				if ( r.getErrors() != null ) {
					details.addAll(r.getErrors());
				}
				continue;
			}
			final String name = errorLocation(result);
			for ( MessageSourceResolvable error : result.getResolvableErrors() ) {
				final String msg = (messageSource != null ? messageSource.getMessage(error, locale)
						: error.getDefaultMessage());
				appendMessage(buf, msg);
				details.add(new ErrorDetail(name, null, msg != null ? msg : "Validation error"));
			}
		}
		return error("VAL.00004", !buf.isEmpty() ? buf.toString() : "Validation error", details);
	}

	/**
	 * Get the location of the errors of a handler method parameter.
	 *
	 * @param result
	 *        the validation result
	 * @return the location: the name of the parameter, or for an item of a list
	 *         request body its index, like {@code [1]}
	 */
	private static @Nullable String errorLocation(ParameterValidationResult result) {
		final MethodParameter param = result.getMethodParameter();
		if ( result.getContainerIndex() != null && param.hasParameterAnnotation(RequestBody.class) ) {
			return "[" + result.getContainerIndex() + "]";
		}
		return param.getParameterName();
	}

	/**
	 * Add message codes based on the type of the validated argument.
	 *
	 * <p>
	 * The object name of an error in a method parameter comes from the
	 * parameter, or the collection holding the argument, so does not match the
	 * {@code Code.objectName.field} messages used by {@link BindException}
	 * errors.
	 * </p>
	 *
	 * @param errors
	 *        the errors
	 * @return the errors to use
	 */
	private static Errors withArgumentCodes(ParameterErrors errors) {
		final Object arg = errors.getArgument();
		if ( arg == null ) {
			return errors;
		}
		final String name = Conventions.getVariableName(arg);
		final BindingResult result = new BeanPropertyBindingResult(arg, name);
		errors.getGlobalErrors().forEach(result::addError);
		for ( FieldError error : errors.getFieldErrors() ) {
			final String[] codes = error.getCodes();
			final List<String> allCodes = new ArrayList<>(codes != null ? codes.length + 1 : 1);
			if ( error.getCode() != null ) {
				allCodes.add(error.getCode() + '.' + name + '.' + error.getField());
			}
			if ( codes != null ) {
				allCodes.addAll(List.of(codes));
			}
			final FieldError copy = new FieldError(name, error.getField(), error.getRejectedValue(),
					error.isBindingFailure(), allCodes.toArray(String[]::new), error.getArguments(),
					error.getDefaultMessage());
			if ( error.contains(ConstraintViolation.class) ) {
				copy.wrap(error.unwrap(ConstraintViolation.class));
			}
			result.addError(copy);
		}
		return result;
	}

	private static void appendMessage(StringBuilder buf, @Nullable String msg) {
		if ( msg == null ) {
			return;
		}
		if ( !buf.isEmpty() ) {
			buf.append(' ');
		}
		buf.append(msg);
	}

	/**
	 * Handle an {@link InvalidPropertyException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 */
	@ExceptionHandler(InvalidPropertyException.class)
	@ResponseBody
	@ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleInvalidPropertyException(InvalidPropertyException e, WebRequest request,
			Locale locale) {
		GLOBAL_WEB_LOG.info("InvalidPropertyException in request {}: {}", requestDescription(request),
				e.toString());
		return error("VAL.00005",
				messageSource != null
						? messageSource.getMessage("error.invalidProperty",
								new Object[] { e.getMessage() }, "Invalid request syntax", locale)
						: "Invalid request syntax");
	}

	/**
	 * Handle an {@link ValidationException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 */
	@ExceptionHandler(ValidationException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleValidationException(ValidationException e, WebRequest request,
			Locale locale) {
		GLOBAL_WEB_LOG.debug("ValidationException in request {}: {}", requestDescription(request),
				e.toString());
		String msg = ExceptionUtils.generateErrorsMessage(e.getErrors(), locale,
				e.getMessageSource() != null ? e.getMessageSource() : messageSource);
		return error(null, msg);
	}

	/**
	 * Handle a {@link MaxUploadSizeExceededException}.
	 *
	 * <p>
	 * This is a {@link MultipartException} as well, but any request can have
	 * too much data. The response is the same as that of
	 * {@link WebServiceGlobalControllerSupport}.
	 * </p>
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return an error response object
	 * @since 3.3
	 */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<?> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e,
			WebRequest request, Locale locale) {
		GLOBAL_WEB_LOG.warn("MaxUploadSizeExceededException for {}; user [{}]",
				requestDescription(request), userPrincipalName(request));
		return WebServiceGlobalControllerSupport.maxUploadSizeExceededResult(e, maxUploadSize,
				messageSource, locale);
	}

	/**
	 * Handle a {@link MultipartException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.20
	 */
	@ExceptionHandler(MultipartException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<Void> handleMultipartException(MultipartException e, WebRequest request) {
		GLOBAL_WEB_LOG.info("MultipartException in request {}; user [{}]: {}",
				requestDescription(request), userPrincipalName(request), e.toString());
		StringBuilder buf = new StringBuilder();
		buf.append("Error parsing multipart HTTP request");
		String msg = e.getMostSpecificCause().getMessage();
		if ( msg != null && !msg.isEmpty() ) {
			buf.append(": ").append(msg);
		}
		return error("422", buf.toString());
	}

	/**
	 * Add a {@literal Vary} HTTP response header.
	 *
	 * <p>
	 * This is so the responses work well with caching proxies.
	 * </p>
	 *
	 * @param response
	 *        the response to add the header to
	 * @since 1.11
	 */
	@ModelAttribute
	public void addVaryResponseHeader(HttpServletResponse response) {
		Collection<String> vary = response.getHeaders(HttpHeaders.VARY);
		if ( vary == null || !vary.contains(HttpHeaders.ACCEPT) ) {
			response.addHeader(HttpHeaders.VARY, HttpHeaders.ACCEPT);
		}
	}

	/**
	 * Get the message source.
	 *
	 * @return the message source
	 */
	public @Nullable MessageSource getMessageSource() {
		return messageSource;
	}

	/**
	 * Set a message source to use for resolving exception messages.
	 *
	 * @param messageSource
	 *        the message source
	 */
	@Autowired
	public void setMessageSource(@Nullable MessageSource messageSource) {
		this.messageSource = messageSource;
	}

}
