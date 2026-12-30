/* ==================================================================
 * WebServiceGlobalControllerSupport.java - 16/11/2021 10:48:48 AM
 *
 * Copyright 2021 SolarNetwork.net Dev Team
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
import static net.solarnetwork.central.web.WebUtils.isClientAbortException;
import static net.solarnetwork.central.web.WebUtils.requestDescription;
import static net.solarnetwork.central.web.WebUtils.userPrincipalName;
import static net.solarnetwork.domain.Result.error;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import org.apache.catalina.connector.ClientAbortException;
import org.slf4j.event.Level;
import org.springframework.beans.TypeMismatchException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.context.MessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.Order;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionException;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import jakarta.annotation.Nullable;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.BasicSecurityException;
import net.solarnetwork.central.web.IncompleteResponseException;
import net.solarnetwork.central.web.RateLimitExceededException;
import net.solarnetwork.domain.Result;
import net.solarnetwork.service.RemoteServiceException;
import net.solarnetwork.util.NumberUtils;

/**
 * Global REST controller support.
 *
 * <p>
 * Exceptions caused by the client disconnecting are logged at {@code DEBUG}
 * level only, without a response body. Exception handler response bodies are
 * not written once the response has been committed.
 * </p>
 *
 * @author matt
 * @version 1.17
 */
@RestControllerAdvice
@Order(1000)
public class WebServiceGlobalControllerSupport implements ResponseBodyAdvice<Object> {

	@Autowired
	private @Nullable MessageSource messageSource;

	@Value("${spring.servlet.multipart.max-file-size:1MB}")
	private DataSize maxUploadSize = DataSize.ofMegabytes(1);

	/**
	 * Handle a {@link MaxUploadSizeExceededException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the locale
	 * @return the response
	 * @since 1.0
	 */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<?> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e,
			WebRequest request, Locale locale) {
		GLOBAL_WEB_LOG.warn("MaxUploadSizeExceededException for {}; user [{}]",
				requestDescription(request), userPrincipalName(request));
		return maxUploadSizeExceededResult(e, maxUploadSize, messageSource, locale);
	}

	/**
	 * Create an error result for a {@link MaxUploadSizeExceededException}.
	 *
	 * @param e
	 *        the exception
	 * @param defaultMaxSize
	 *        the maximum size to report, if the exception does not have one
	 * @param messageSource
	 *        the message source to use
	 * @param locale
	 *        the locale
	 * @return the result
	 * @since 1.17
	 */
	static Result<?> maxUploadSizeExceededResult(MaxUploadSizeExceededException e,
			DataSize defaultMaxSize, @Nullable MessageSource messageSource, Locale locale) {
		String msg = "Upload size exceeded";
		String maxSize = NumberUtils.humanReadableCount(
				e.getMaxUploadSize() > -1 ? e.getMaxUploadSize() : defaultMaxSize.toBytes());
		if ( messageSource != null ) {
			msg = messageSource.getMessage("error.web.upload-size-exceeded", new Object[] { maxSize },
					msg, locale);
		}
		return error("WEB.00100", msg);
	}

	/**
	 * Handle data access resource failure exceptions.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @return the response
	 * @since 1.1
	 */
	@ExceptionHandler(DataAccessResourceFailureException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.TOO_MANY_REQUESTS)
	public Result<?> handleDataAccessResourceFailureException(DataAccessResourceFailureException e,
			WebRequest request, Locale locale) {
		GLOBAL_WEB_LOG.warn("DataAccessResourceFailureException in request {}; user [{}]: {}",
				requestDescription(request), userPrincipalName(request), e.toString());
		String msg;
		String msgKey;
		String code;
		msg = "Temporary connection failure";
		msgKey = "error.dao.transientDataAccessResource";
		code = "DAO.00206";
		if ( messageSource != null ) {
			msg = messageSource.getMessage(msgKey,
					new Object[] { e.getMostSpecificCause().getMessage() }, msg, locale);
		}
		return error(code, msg);
	}

	/**
	 * Handle transient data access exceptions.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @return the response
	 * @since 1.1
	 */
	@ExceptionHandler(TransientDataAccessException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.TOO_MANY_REQUESTS)
	public Result<?> handleTransientDataAccessException(TransientDataAccessException e,
			WebRequest request, Locale locale) {
		final var exMsg = e.toString();
		final var level = (exMsg.contains("conflict with recovery") ? Level.DEBUG : Level.WARN);
		GLOBAL_WEB_LOG.atLevel(level).log("TransientDataAccessException in request {}; user [{}]: {}",
				requestDescription(request), userPrincipalName(request), exMsg);
		String msg;
		String msgKey;
		String code;
		if ( e instanceof CannotAcquireLockException ) {
			msg = "Deadlock loser";
			msgKey = "error.dao.deadlockLoser";
			code = "DAO.00204";
		} else if ( e instanceof TransientDataAccessResourceException ) {
			msg = "Temporary connection failure";
			msgKey = "error.dao.transientDataAccessResource";
			code = "DAO.00203";
		} else if ( e instanceof QueryTimeoutException ) {
			msg = "Query timeout";
			msgKey = "error.dao.queryTimeout";
			code = "DAO.00202";
		} else if ( e instanceof PessimisticLockingFailureException ) {
			msg = "Lock failure";
			msgKey = "error.dao.pessimisticLockingFailure";
			code = "DAO.00201";
		} else if ( e instanceof ConcurrencyFailureException ) {
			msg = "Concurrency failure";
			msgKey = "error.dao.concurrencyFailure";
			code = "DAO.00205";
		} else {
			msg = "Temporary resource capacity constraint";
			msgKey = "error.dao.transientDataAccess";
			code = "DAO.00200";
		}
		if ( messageSource != null ) {
			msg = messageSource.getMessage(msgKey,
					new Object[] { e.getMostSpecificCause().getMessage() }, msg, locale);
		}
		return error(code, msg);
	}

	/**
	 * Handle transient data access exceptions.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @return the response
	 * @since 1.13
	 */
	@ExceptionHandler(UncategorizedSQLException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.TOO_MANY_REQUESTS)
	public Result<?> handleUncategorizedSQLException(UncategorizedSQLException e, WebRequest request,
			Locale locale) {
		GLOBAL_WEB_LOG.warn("UncategorizedSQLException in request {}; user [{}]: {}",
				requestDescription(request), userPrincipalName(request), e.toString());
		final Throwable cause = e.getMostSpecificCause();
		final String causeMessageLc = (cause.getMessage() != null
				? cause.getMessage().toLowerCase(Locale.ROOT)
				: "");
		String msg;
		String msgKey;
		String code;
		if ( causeMessageLc.contains("connection is closed") ) {
			var tdare = new TransientDataAccessResourceException("Connection closed", cause);
			return handleTransientDataAccessException(tdare, request, locale);
		} else {
			msg = "Unknown SQL error";
			msgKey = "error.dao.unknownSqlException";
			code = "DAO.00207";
		}
		if ( messageSource != null ) {
			msg = messageSource.getMessage(msgKey,
					new Object[] { e.getMostSpecificCause().getMessage() }, msg, locale);
		}
		return error(code, msg);
	}

	/**
	 * Handle a transaction exception.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @return the response
	 * @since 1.1
	 */
	@ExceptionHandler(TransactionException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.TOO_MANY_REQUESTS)
	public Result<?> handleTransactionException(TransactionException e, WebRequest request,
			Locale locale) {
		GLOBAL_WEB_LOG.warn("TransactionException in request {}; user [{}]: {}",
				requestDescription(request), userPrincipalName(request), e.toString());
		String msg;
		String msgKey;
		String code;
		if ( e instanceof CannotCreateTransactionException ) {
			Throwable t = e.getRootCause();
			// look for Tomcat JDBC pool exhaustion without direct dependency on class
			if ( t != null && "org.apache.tomcat.jdbc.pool.PoolExhaustedException"
					.equals(t.getClass().getName()) ) {
				msg = "Connection pool exhausted";
				msgKey = "error.dao.poolExhausted";
				code = "DAO.00302";
			} else {
				msg = "Cannot create transaction";
				msgKey = "error.dao.cannotCreateTransaction";
				code = "DAO.00301";
			}
		} else {
			msg = "Transaction error";
			msgKey = "error.dao.transaction";
			code = "DAO.00300";
		}
		if ( messageSource != null ) {
			msg = messageSource.getMessage(msgKey,
					new Object[] { e.getMostSpecificCause().getMessage() }, msg, locale);
		}
		return error(code, msg);
	}

	/**
	 * Handle an {@link AuthorizationException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.1
	 */
	@ExceptionHandler(AuthorizationException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.FORBIDDEN)
	public Result<?> handleAuthorizationException(AuthorizationException e, WebRequest request) {
		GLOBAL_WEB_LOG.debug("AuthorizationException in request {}: {}", requestDescription(request),
				e.getMessage());
		return error(null, e.getReason().toString());
	}

	/**
	 * Handle a
	 * {@link net.solarnetwork.central.security.BasicSecurityException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.1
	 */
	@ExceptionHandler(BasicSecurityException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.FORBIDDEN)
	public Result<?> handleSecurityException(BasicSecurityException e, WebRequest request) {
		GLOBAL_WEB_LOG.info("SecurityException in request {}; user [{}]: {}",
				requestDescription(request), userPrincipalName(request), e.getMessage());
		return error(null, e.getMessage());
	}

	/**
	 * Handle a {@link BadCredentialsException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.1
	 */
	@ExceptionHandler(BadCredentialsException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.FORBIDDEN)
	public Result<?> handleBadCredentialsException(BadCredentialsException e, WebRequest request) {
		GLOBAL_WEB_LOG.info("BadCredentialsException in request {}: {}", requestDescription(request),
				e.getMessage());
		return error(null, e.getMessage());
	}

	/**
	 * Handle a {@link AuthenticationException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.1
	 */
	@ExceptionHandler(AuthenticationException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNAUTHORIZED)
	public Result<?> handleAuthenticationException(AuthenticationException e, WebRequest request) {
		GLOBAL_WEB_LOG.info("AuthenticationException in request {}: {}", requestDescription(request),
				e.getMessage());
		return error(null, e.getMessage());
	}

	/**
	 * Handle a {@link AccessDeniedException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.1
	 */
	@ExceptionHandler(AccessDeniedException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.FORBIDDEN)
	public Result<?> handleAccessDeniedException(AccessDeniedException e, WebRequest request) {
		GLOBAL_WEB_LOG.info("AccessDeniedException in request {}: {}", requestDescription(request),
				e.getMessage());
		return error(null, e.getMessage());
	}

	/**
	 * Handle a {@link RuntimeException} not handled by other exception
	 * handlers.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.1
	 */
	@ExceptionHandler(RequestRejectedException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.BAD_REQUEST)
	public Result<?> handleRequestRejectedException(RequestRejectedException e, WebRequest request) {
		GLOBAL_WEB_LOG.warn("RequestRejectedException in request {}; user [{}]: {}",
				requestDescription(request), userPrincipalName(request), e.getMessage());
		return error(null, e.getMessage());
	}

	/**
	 * Handle a missing required request parameter or multipart part.
	 *
	 * <p>
	 * Without this, the servlet container's error response is returned, rather
	 * than an error result.
	 * </p>
	 *
	 * @param e
	 *        the exception, either a
	 *        {@link MissingServletRequestParameterException} or a
	 *        {@link MissingServletRequestPartException}
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @return an error response object
	 * @since 1.16
	 */
	@ExceptionHandler({ MissingServletRequestParameterException.class,
			MissingServletRequestPartException.class })
	@ResponseBody
	@ResponseStatus(code = HttpStatus.BAD_REQUEST)
	public Result<?> handleMissingRequestParameterException(ServletException e, WebRequest request,
			Locale locale) {
		GLOBAL_WEB_LOG.debug("{} in request {}: {}", e.getClass().getSimpleName(),
				requestDescription(request), e.getMessage());
		final String name = (e instanceof MissingServletRequestParameterException mp
				? mp.getParameterName()
				: e instanceof MissingServletRequestPartException mp ? mp.getRequestPartName() : "?");
		String msg = "Missing required parameter [%s].".formatted(name);
		if ( messageSource != null ) {
			msg = messageSource.getMessage("error.web.missing-parameter", new Object[] { name }, msg,
					locale);
		}
		return error("VAL.00008", msg);
	}

	/**
	 * Handle a {@link TypeMismatchException}, such as from a path variable or
	 * request parameter that can not be converted to the required type.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @return an error response object
	 * @since 1.17
	 */
	@ExceptionHandler(TypeMismatchException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<?> handleTypeMismatchException(TypeMismatchException e, WebRequest request,
			Locale locale) {
		GLOBAL_WEB_LOG.debug("TypeMismatchException in request {}", requestDescription(request), e);
		return error(null, typeMismatchMessage(e, messageSource, locale));
	}

	/**
	 * Get the message for a type mismatch exception.
	 *
	 * @param e
	 *        the exception
	 * @param messageSource
	 *        the message source, or {@code null} to use the default message
	 * @param locale
	 *        the locale
	 * @return the message
	 */
	static @Nullable String typeMismatchMessage(TypeMismatchException e,
			@Nullable MessageSource messageSource, Locale locale) {
		final Object name = (e.getPropertyName() != null ? e.getPropertyName() : e.getValue());
		return typeMismatchMessage(String.valueOf(name), messageSource, locale);
	}

	/**
	 * Get the message for a value that is not valid for its type.
	 *
	 * <p>
	 * This uses the same {@code typeMismatch} message code that Spring uses for
	 * form and query objects, so an application can define one message for all.
	 * </p>
	 *
	 * @param name
	 *        the name of the value, such as a parameter or property name
	 * @param messageSource
	 *        the message source, or {@code null} to use the default message
	 * @param locale
	 *        the locale
	 * @return the message
	 */
	static @Nullable String typeMismatchMessage(String name, @Nullable MessageSource messageSource,
			Locale locale) {
		return message(messageSource, TypeMismatchException.ERROR_CODE,
				"The ''{0}'' value is not valid.", locale, name);
	}

	/**
	 * Get a message.
	 *
	 * @param messageSource
	 *        the message source, or {@code null} to use the default message
	 * @param code
	 *        the message code
	 * @param defaultMessage
	 *        the message pattern to use if the message source does not have the
	 *        code
	 * @param locale
	 *        the locale
	 * @param args
	 *        the message arguments
	 * @return the message
	 */
	static @Nullable String message(@Nullable MessageSource messageSource, String code,
			String defaultMessage, Locale locale, Object... args) {
		return (messageSource != null ? messageSource.getMessage(code, args, defaultMessage, locale)
				: new MessageFormat(defaultMessage, locale).format(args));
	}

	/**
	 * Handle an {@link ExecutionException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.1
	 */
	@ExceptionHandler(ExecutionException.class)
	@ResponseBody
	@ResponseStatus
	public Result<?> handleExecutionException(ExecutionException e, WebRequest request) {
		GLOBAL_WEB_LOG.debug("ExecutionException in request {}; user [{}]", requestDescription(request),
				userPrincipalName(request), e);
		Throwable cause = e;
		while ( cause.getCause() != null ) {
			cause = cause.getCause();
		}
		if ( cause instanceof IllegalArgumentException ) {
			return handleIllegalArgumentException((IllegalArgumentException) cause, request);
		}
		return error("EE.00500", cause.getMessage());
	}

	/**
	 * Handle an {@link IllegalArgumentException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.1
	 */
	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<?> handleIllegalArgumentException(IllegalArgumentException e, WebRequest request) {
		GLOBAL_WEB_LOG.debug("IllegalArgumentException in request {}", requestDescription(request), e);
		return error(null, "Illegal argument: " + e.getMessage());
	}

	/**
	 * Handle a {@link RuntimeException} not handled by other exception
	 * handlers.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object, or {@code null} if the exception was
	 *         caused by the client disconnecting
	 * @since 1.1
	 */
	@ExceptionHandler(RuntimeException.class)
	@ResponseBody
	@ResponseStatus
	public @Nullable Result<?> handleRuntimeException(RuntimeException e, WebRequest request) {
		if ( isClientAbortException(e) ) {
			logClientAbort(e, request);
			return null;
		}
		// NOTE: in Spring 4.3 the root exception will be unwrapped; support Spring 4.2 here
		Result<?> result = handleCause(e, request);
		if ( result != null ) {
			return result;
		}
		GLOBAL_WEB_LOG.error("RuntimeException in request {}; user [{}]", requestDescription(request),
				userPrincipalName(request), e);
		return error(null, "Internal error");
	}

	private @Nullable Result<?> handleCause(Throwable e, WebRequest request) {
		Throwable cause = e;
		Result<?> result = null;
		do {
			if ( cause instanceof IllegalArgumentException iae ) {
				result = handleIllegalArgumentException(iae, request);
			} else if ( cause instanceof IOException ioe ) {
				result = handleIOException(ioe, request);
			}
			cause = cause.getCause();
		} while ( cause != null && result == null );
		return result;
	}

	/**
	 * Handle an {@link Error}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.2
	 */
	@ExceptionHandler(Error.class)
	@ResponseBody
	@ResponseStatus
	public Result<?> handleError(Error e, WebRequest request) {
		GLOBAL_WEB_LOG.warn("Error in request {}", requestDescription(request), e);
		Throwable cause = e;
		while ( cause.getCause() != null ) {
			cause = cause.getCause();
		}
		return error("E.00500", cause.getMessage());
	}

	/**
	 * Handle a {@link HttpMessageConversionException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param locale
	 *        the request locale
	 * @param response
	 *        the response
	 * @return an error response object, or {@code null} if the exception was
	 *         caused by the client disconnecting
	 * @since 1.5
	 */
	@ExceptionHandler(HttpMessageConversionException.class)
	@ResponseBody
	@ResponseStatus
	public @Nullable Result<?> handleHttpMessageConversionException(HttpMessageConversionException e,
			WebRequest request, Locale locale, HttpServletResponse response) {
		if ( isClientAbortException(e) ) {
			logClientAbort(e, request);
			return null;
		}

		GLOBAL_WEB_LOG.error("HttpMessageConversionException in request {}; user [{}]",
				requestDescription(request), userPrincipalName(request), e);
		return error("WEB.00200", e.getMessage());
	}

	/**
	 * Handle a {@link HttpMessageNotWritableException}.
	 *
	 * <p>
	 * This exception implies a response cannot be written, so just log a
	 * message.
	 * </p>
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param response
	 *        the response
	 * @param servletRequest
	 *        unused, but signals that the request has been completely handled
	 *        by this method
	 * @since 1.12
	 */
	@ExceptionHandler(HttpMessageNotWritableException.class)
	public void handleHttpMessageNotWritableException(HttpMessageNotWritableException e,
			WebRequest request, HttpServletResponse response, @Nullable ServletRequest servletRequest) {
		Throwable cause = e;
		while ( cause.getCause() != null ) {
			cause = cause.getCause();
			if ( cause instanceof ClientAbortException cae ) {
				handleClientAbortException(cae, request, servletRequest);
				return;
			} else if ( cause instanceof IOException ) {
				GLOBAL_WEB_LOG.debug("IOException in request {}", requestDescription(request), e);
				return;
			}
		}

		GLOBAL_WEB_LOG.warn("HttpMessageNotWritableException in request {}; user [{}]",
				requestDescription(request), userPrincipalName(request), e);
	}

	/**
	 * Handle a {@link ClientAbortException}.
	 *
	 * <p>
	 * The client has disconnected, so this is only logged at {@code DEBUG}
	 * level.
	 * </p>
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param servletRequest
	 *        unused, but signals that the request has been completely handled
	 *        by this method
	 * @since 1.8
	 */
	@ExceptionHandler(ClientAbortException.class)
	public void handleClientAbortException(ClientAbortException e, WebRequest request,
			@Nullable ServletRequest servletRequest) {
		logClientAbort(e, request);
	}

	/**
	 * Handle a {@link AsyncRequestNotUsableException}.
	 *
	 * <p>
	 * The response can no longer be written to, typically because the client
	 * has disconnected, so this is only logged at {@code DEBUG} level.
	 * </p>
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @param servletRequest
	 *        unused, but signals that the request has been completely handled
	 *        by this method
	 * @since 1.8
	 */
	@ExceptionHandler(AsyncRequestNotUsableException.class)
	public void handleAsyncRequestNotUsableException(AsyncRequestNotUsableException e,
			WebRequest request, @Nullable ServletRequest servletRequest) {
		logClientAbort(e, request);
	}

	/**
	 * Pass an {@link IncompleteResponseException} on to the servlet container.
	 *
	 * <p>
	 * The container breaks off the connection for this exception, so the client
	 * can tell that the response is not complete. Without this it would be
	 * handled like any other {@link IOException}, and the response would end
	 * normally.
	 * </p>
	 *
	 * @param e
	 *        the exception
	 * @throws IncompleteResponseException
	 *         always
	 * @since 1.17
	 */
	@ExceptionHandler(IncompleteResponseException.class)
	public void handleIncompleteResponseException(IncompleteResponseException e)
			throws IncompleteResponseException {
		throw e;
	}

	/**
	 * Log an exception caused by the client disconnecting, at {@code DEBUG}
	 * level.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 */
	private static void logClientAbort(Throwable e, WebRequest request) {
		if ( GLOBAL_WEB_LOG.isDebugEnabled() ) {
			GLOBAL_WEB_LOG.debug(
					"{} in request {}; user [{}]; response can not be written to client: {}",
					e.getClass().getSimpleName(), requestDescription(request),
					userPrincipalName(request), e.getMessage());
		}
	}

	/**
	 * Handle a {@link IOException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object, or {@code null} if the exception was
	 *         caused by the client disconnecting
	 * @since 1.6
	 */
	@ExceptionHandler(IOException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public @Nullable Result<?> handleIOException(IOException e, WebRequest request) {
		if ( isClientAbortException(e) ) {
			logClientAbort(e, request);
			return null;
		}
		GLOBAL_WEB_LOG.warn("IOException in request {}; user [{}]", requestDescription(request),
				userPrincipalName(request), e);
		return error("WEB.09000", e.getMessage());
	}

	/**
	 * Handle a {@link RemoteServiceException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 * @since 1.7
	 */
	@ExceptionHandler(RemoteServiceException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.UNPROCESSABLE_CONTENT)
	public Result<?> handleRemoteServiceException(RemoteServiceException e, WebRequest request) {
		GLOBAL_WEB_LOG.warn("RemoteServiceException in request {}; user [{}]",
				requestDescription(request), userPrincipalName(request), e);
		return error("RS.00001", e.getMessage());
	}

	/**
	 * Handle a {@link RateLimitExceededException}.
	 *
	 * @param e
	 *        the exception
	 * @param request
	 *        the request
	 * @return an error response object
	 */
	@ExceptionHandler(RateLimitExceededException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.TOO_MANY_REQUESTS)
	public Result<?> handleRateLimitExceededException(RateLimitExceededException e, WebRequest request) {
		GLOBAL_WEB_LOG.warn("RateLimitExceededException in request {}; user [{}]",
				requestDescription(request), userPrincipalName(request));
		return error("WEB.10000", e.getMessage());
	}

	/**
	 * Apply to {@link ExceptionHandler} methods and the {@link ErrorController}
	 * only.
	 *
	 * @since 1.15
	 */
	@Override
	public boolean supports(MethodParameter returnType,
			Class<? extends HttpMessageConverter<?>> converterType) {
		return returnType.hasMethodAnnotation(ExceptionHandler.class)
				|| ErrorController.class.isAssignableFrom(returnType.getContainingClass());
	}

	/**
	 * Skip writing an error response body if the response has already been
	 * committed.
	 *
	 * <p>
	 * The response is committed when an exception is thrown after a handler has
	 * started writing its response, for example when a query fails while
	 * streaming results. The error can not be passed to the client by then, and
	 * writing the body fails if the handler closed the response, which passes
	 * the original exception on to the servlet container. If an exception does
	 * reach the servlet container then it includes the {@link ErrorController}
	 * response, which would end up in the middle of the results.
	 * </p>
	 *
	 * @since 1.15
	 */
	@Override
	public @Nullable Object beforeBodyWrite(@Nullable Object body, MethodParameter returnType,
			MediaType selectedContentType,
			Class<? extends HttpMessageConverter<?>> selectedConverterType, ServerHttpRequest request,
			ServerHttpResponse response) {
		if ( response instanceof ServletServerHttpResponse servletResponse
				&& servletResponse.getServletResponse().isCommitted() ) {
			GLOBAL_WEB_LOG.debug(
					"Response committed so error can not be passed to client in request {}: {}",
					request.getURI(), body);
			return null;
		}
		return body;
	}

}
