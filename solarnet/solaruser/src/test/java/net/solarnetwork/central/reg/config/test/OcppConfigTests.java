/* ==================================================================
 * OcppConfigTests.java - 1/01/2027 7:14:02 am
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

package net.solarnetwork.central.reg.config.test;

import static org.assertj.core.api.BDDAssertions.then;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration;
import net.solarnetwork.central.ocpp.service.BaseOcppController;
import net.solarnetwork.central.reg.config.OcppConfig;
import net.solarnetwork.central.user.ocpp.aop.UserOcppSecurityAspect;
import net.solarnetwork.central.user.ocpp.biz.UserOcppBiz;

/**
 * Test cases for the {@link OcppConfig} class.
 *
 * <p>
 * Other tests start the application without any OCPP profile, and with the one
 * for OCPP 1.6.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class OcppConfigTests {

	private static void thenOcppActive(ApplicationContext context, Class<?>... controllerTypes) {
		// @formatter:off
		then(context.getBeansOfType(UserOcppBiz.class))
			.as("OCPP service available")
			.hasSize(1)
			;
		then(context.getBeansOfType(UserOcppSecurityAspect.class))
			.as("OCPP service secured")
			.hasSize(1)
			;
		then(context.getBeansOfType(BaseOcppController.class).values())
			.as("Instructions handled for each OCPP version")
			.hasOnlyElementsOfTypes(controllerTypes)
			.hasSameSizeAs(controllerTypes)
			;
		// @formatter:on
	}

	@Nested
	@SpringBootTest
	@ActiveProfiles(SolarNetOcppConfiguration.OCPP_V201)
	public class V201Tests {

		@Autowired
		private ApplicationContext context;

		@Test
		public void applicationStarts() {
			thenOcppActive(context, net.solarnetwork.central.ocpp.v201.service.OcppController.class);
		}

	}

	@Nested
	@SpringBootTest
	@ActiveProfiles({ SolarNetOcppConfiguration.OCPP_V16, SolarNetOcppConfiguration.OCPP_V201 })
	public class AllVersionsTests {

		@Autowired
		private ApplicationContext context;

		@Test
		public void applicationStarts() {
			thenOcppActive(context, net.solarnetwork.central.ocpp.v16.service.OcppController.class,
					net.solarnetwork.central.ocpp.v201.service.OcppController.class);
		}

	}

}
