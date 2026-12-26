/* ==================================================================
 * FormContentFilterConfigTests.java - 27/12/2026 7:31:52 am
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

package net.solarnetwork.central.security.web.config.test;

import static org.assertj.core.api.BDDAssertions.then;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.servlet.filter.OrderedFormContentFilter;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration;
import org.springframework.web.filter.FormContentFilter;
import net.solarnetwork.central.security.web.UnsignedFormContentFilter;
import net.solarnetwork.central.security.web.config.FormContentFilterConfig;

/**
 * Test cases for the {@link FormContentFilterConfig} class.
 *
 * @author matt
 * @version 1.0
 */
public class FormContentFilterConfigTests {

	/** The default order of the Spring Security filter chain. */
	private static final int SPRING_SECURITY_ORDER = -100;

	/** The lowest order of the application filters. */
	private static final int APP_FILTER_ORDER = -1;

	@Test
	public void filters() {
		// @formatter:off
		new WebApplicationContextRunner()
			.withConfiguration(AutoConfigurations.of(WebMvcAutoConfiguration.class))
			.withUserConfiguration(FormContentFilterConfig.class)
			.run(context -> {
				then(context.getBeansOfType(FormContentFilter.class).values())
					.as("Filter replaces the one from Spring Boot")
					.singleElement()
					.isInstanceOf(UnsignedFormContentFilter.class)
					;
				then(context.getBean(OrderedFormContentFilter.class).getOrder())
					.as("Filter for requests without an HTTP signature runs before Spring Security")
					.isLessThan(SPRING_SECURITY_ORDER)
					;
				then(context.getBean(FilterRegistrationBean.class).getOrder())
					.as("Filter for HTTP signatures runs between Spring Security and the application")
					.isGreaterThan(SPRING_SECURITY_ORDER)
					.isLessThan(APP_FILTER_ORDER)
					;
			})
			;
		// @formatter:on
	}

}
