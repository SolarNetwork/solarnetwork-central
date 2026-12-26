/* ==================================================================
 * FormContentFilterConfig.java - 27/12/2026 7:25:10 am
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

package net.solarnetwork.central.security.web.config;

import org.springframework.boot.servlet.filter.OrderedFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.FormContentFilter;
import net.solarnetwork.central.security.web.UnsignedFormContentFilter;

/**
 * Configuration for {@code PUT}, {@code PATCH}, and {@code DELETE} form request
 * content.
 *
 * @author matt
 * @version 1.0
 */
@Configuration(proxyBeanMethods = false)
public class FormContentFilterConfig {

	/**
	 * The order of the filter for requests with an HTTP message signature: just
	 * after the Spring Security filter chain, and before the application
	 * filters.
	 */
	public static final int HTTP_SIGNATURE_FORM_CONTENT_FILTER_ORDER = OrderedFilter.REQUEST_WRAPPER_FILTER_MAX_ORDER
			- 99;

	/**
	 * A form content filter to run before Spring Security, for all requests
	 * except those with an HTTP message signature.
	 *
	 * <p>
	 * This replaces the filter Spring Boot provides by default.
	 * </p>
	 *
	 * @return the filter
	 */
	@Bean
	public UnsignedFormContentFilter formContentFilter() {
		return new UnsignedFormContentFilter();
	}

	/**
	 * A form content filter to run after Spring Security, for requests with an
	 * HTTP message signature.
	 *
	 * <p>
	 * The content of other form requests has been read by then, so this has no
	 * effect on them.
	 * </p>
	 *
	 * @return the filter registration
	 */
	@Bean
	public FilterRegistrationBean<FormContentFilter> httpSignatureFormContentFilterRegistration() {
		final var reg = new FilterRegistrationBean<>(new FormContentFilter());
		reg.setName("httpSignatureFormContentFilter");
		reg.setOrder(HTTP_SIGNATURE_FORM_CONTENT_FILTER_ORDER);
		return reg;
	}

}
