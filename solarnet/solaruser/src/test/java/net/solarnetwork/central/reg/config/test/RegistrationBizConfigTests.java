/* ==================================================================
 * RegistrationBizConfigTests.java - 19/12/2026 9:40:00 AM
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

package net.solarnetwork.central.reg.config.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.time.Period;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import net.solarnetwork.central.user.biz.RegistrationBiz;
import net.solarnetwork.central.user.config.RegistrationBizConfig;

/**
 * Test cases for the registration service of {@link RegistrationBizConfig}, as
 * SolarUser wires it.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest(properties = "app.user.reg.biz.node-certificate-renewal-period-months=5")
public class RegistrationBizConfigTests {

	@Autowired
	private RegistrationBiz registrationBiz;

	@Test
	public void nodeCertificateRenewalPeriod() {
		// WHEN
		Period result = registrationBiz.getNodeCertificateRenewalPeriod();

		// THEN
		// @formatter:off
		then(AopUtils.isAopProxy(registrationBiz))
			.as("Service proxied for its transactions and security")
			.isTrue()
			;
		then(result)
			.as("Configured renewal period from the service, through its proxy")
			.isEqualTo(Period.ofMonths(5))
			;
		// @formatter:on
	}

}
