/* ==================================================================
 * TaskContextTests.java - 1/01/2027 7:00:00 pm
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

package net.solarnetwork.central.oscp.util.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.oscp.dao.CapacityProviderConfigurationDao;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.oscp.domain.ExternalSystemConfigurationException;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;
import net.solarnetwork.central.oscp.util.SystemTaskContext;
import net.solarnetwork.central.oscp.util.TaskContext;

/**
 * Test cases for the {@link TaskContext} interface.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class TaskContextTests {

	@Mock
	private CapacityProviderConfigurationDao dao;

	private TaskContext<CapacityProviderConfiguration> context(String baseUrl) {
		final var conf = new CapacityProviderConfiguration(randomLong(), randomLong(), Instant.now(),
				"Test", randomLong(), RegistrationStatus.Registered);
		conf.setBaseUrl(baseUrl);
		return new SystemTaskContext<>("Test", OscpRole.CapacityProvider, conf, List.of("error"), null,
				dao, null);
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			https://oscp.example.com,          /heartbeat
			https://oscp.example.com/,         heartbeat
			https://oscp.example.com/oscp/2.0, /heartbeat?a=b
			https://oscp.example.com/oscp,     -other/heartbeat
			http://127.0.0.1:8080/oscp,        /heartbeat
			""")
	public void systemUri(String baseUrl, String path) {
		// WHEN
		final URI result = context(baseUrl).systemUri(path);

		// THEN
		// @formatter:off
		then(result)
			.as("Path added to the base URL")
			.hasToString(baseUrl + path)
			;
		// @formatter:on
	}

	/**
	 * A custom path must not send messages, with credentials, to another
	 * server.
	 */
	@ParameterizedTest
	@CsvSource(textBlock = """
			https://oscp.example.com,      .other.example.net/heartbeat
			https://oscp.example.com,      @other.example.net/heartbeat
			https://oscp.example.com,      :8443/heartbeat
			https://oscp.example.com:80,   80/heartbeat
			https:/,                       /other.example.net/heartbeat
			""")
	public void systemUri_otherServer(String baseUrl, String path) {
		// GIVEN
		final var context = context(baseUrl);

		// WHEN, THEN
		// @formatter:off
		thenExceptionOfType(ExternalSystemConfigurationException.class)
			.as("Path that leads to another server refused")
			.isThrownBy(() -> context.systemUri(path))
			;
		// @formatter:on
	}

}
