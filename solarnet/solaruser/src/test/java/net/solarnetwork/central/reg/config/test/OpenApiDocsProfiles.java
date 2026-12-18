/* ==================================================================
 * OpenApiDocsProfiles.java - 18/12/2026 7:50:00 am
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

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.test.context.ActiveProfiles;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.din.config.SolarNetDatumInputConfiguration;
import net.solarnetwork.central.dnp3.config.SolarNetDnp3Configuration;
import net.solarnetwork.central.inin.config.SolarNetInstructionInputConfiguration;
import net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration;
import net.solarnetwork.central.oscp.config.SolarNetOscpConfiguration;
import net.solarnetwork.central.user.billing.snf.config.SolarNetUserBillingConfiguration;
import net.solarnetwork.central.user.config.SolarNetUserConfiguration;

/**
 * Activate the profiles of the features whose API the OpenAPI document
 * describes.
 *
 * <p>
 * These are the profiles production runs that add API controllers, or the
 * services they need. Production's other profiles configure infrastructure,
 * filters or auditing, which change no API mapping.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
// @formatter:off
@ActiveProfiles({
		SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS,
		SolarNetDatumInputConfiguration.DATUM_INPUT,
		SolarNetDnp3Configuration.DNP3,
		SolarNetInstructionInputConfiguration.INSTRUCTION_INPUT,
		SolarNetOcppConfiguration.OCPP_V16,
		SolarNetOscpConfiguration.OSCP_V20,
		SolarNetUserBillingConfiguration.SNF_BILLING,
		SolarNetUserConfiguration.USER_SECRETS,
		SolarNetUserConfiguration.USER_INSTRUCTIONS,
})
// @formatter:on
public @interface OpenApiDocsProfiles {

}
