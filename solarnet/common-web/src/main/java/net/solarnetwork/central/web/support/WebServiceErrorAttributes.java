/* ==================================================================
 * WebServiceErrorAttributes.java - 10/10/2021 12:07:55 PM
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

import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.webmvc.error.DefaultErrorAttributes;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.solarnetwork.domain.Result;

/**
 * Web service error attributes, and the content type of error responses.
 *
 * <p>
 * As the first exception resolver, this also presets a JSON content type on the
 * response when the request's {@code Accept} header allows none of the types
 * the application's message converters can write a {@link Result} as, such as
 * {@code application/x-pkcs12} for a certificate download. The exception
 * handlers that answer with a {@code Result}, such as those of
 * {@link WebServiceGlobalControllerSupport}, then give the client a JSON error
 * instead of failing to write one, which left the client an empty {@code 500}
 * response.
 * </p>
 *
 * @author matt
 * @version 2.1
 */
@Component
public class WebServiceErrorAttributes extends DefaultErrorAttributes {

	private @Nullable ObjectProvider<RequestMappingHandlerAdapter> handlerAdapters;

	/**
	 * Preset a JSON content type on the response if an error can not be written
	 * as any type the request accepts, then resolve as usual.
	 *
	 * @since 2.1
	 */
	@Override
	public @Nullable ModelAndView resolveException(HttpServletRequest request,
			HttpServletResponse response, @Nullable Object handler, Exception ex) {
		if ( !canWriteErrorAsAcceptedType(request, response) ) {
			response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		}
		return super.resolveException(request, response, handler, ex);
	}

	/**
	 * Test if an error {@link Result} can be written as a type the request
	 * accepts, or the content type is otherwise settled.
	 *
	 * @param request
	 *        the request
	 * @param response
	 *        the response
	 * @return {@code false} only if the request has an {@code Accept} header,
	 *         none of whose types a message converter can write a
	 *         {@link Result} as, and the response has no content type and is
	 *         not committed
	 */
	private boolean canWriteErrorAsAcceptedType(HttpServletRequest request,
			HttpServletResponse response) {
		if ( response.isCommitted() || response.getContentType() != null ) {
			return true;
		}
		final List<MediaType> accepted;
		try {
			accepted = MediaType
					.parseMediaTypes(Collections.list(request.getHeaders(HttpHeaders.ACCEPT)));
		} catch ( InvalidMediaTypeException e ) {
			// leave it to content negotiation
			return true;
		}
		if ( accepted.isEmpty() ) {
			return true;
		}
		final List<HttpMessageConverter<?>> converters = messageConverters();
		if ( converters.isEmpty() ) {
			return true;
		}
		for ( MediaType type : accepted ) {
			for ( HttpMessageConverter<?> converter : converters ) {
				if ( converter.canWrite(Result.class, type) ) {
					return true;
				}
			}
		}
		return false;
	}

	private List<HttpMessageConverter<?>> messageConverters() {
		final ObjectProvider<RequestMappingHandlerAdapter> adapters = this.handlerAdapters;
		if ( adapters == null ) {
			return List.of();
		}
		return adapters.orderedStream().flatMap(a -> a.getMessageConverters().stream()).toList();
	}

	/**
	 * Set the handler adapters, whose message converters write error responses.
	 *
	 * @param handlerAdapters
	 *        the handler adapters
	 * @since 2.1
	 */
	@Autowired
	public void setHandlerAdapters(ObjectProvider<RequestMappingHandlerAdapter> handlerAdapters) {
		this.handlerAdapters = handlerAdapters;
	}

	@Override
	public Map<String, @Nullable Object> getErrorAttributes(WebRequest webRequest,
			ErrorAttributeOptions options) {
		Map<String, @Nullable Object> errorAttributes = super.getErrorAttributes(webRequest, options);
		errorAttributes.put("success", false);
		return errorAttributes;
	}

}
