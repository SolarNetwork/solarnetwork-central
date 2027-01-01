/* ==================================================================
 * Dnp3FilterInputTests.java - 2/01/2027 11:45:00 am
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

package net.solarnetwork.central.reg.web.domain.dnp3.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.dnp3.dao.BasicFilter;
import net.solarnetwork.central.reg.web.domain.dnp3.BaseDnp3FilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerAuthorizationFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerControlFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerMeasurementFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3TrustedIssuerCertificateFilterInput;
import net.solarnetwork.codec.jackson.JsonUtils;

/**
 * Test cases for the {@link BaseDnp3FilterInput} classes.
 *
 * @author matt
 * @version 1.0
 */
public class Dnp3FilterInputTests {

	private static BasicFilter filter(Class<? extends BaseDnp3FilterInput> type, String json) {
		return JsonUtils.JSON_OBJECT_MAPPER.readValue(json, type).toFilter();
	}

	private static Stream<Arguments> criteria() {
		// each class with its criteria, and the filter they make
		final var certificates = new BasicFilter();
		certificates.setSubjectDns(new String[] { "CN=a", "CN=b", "CN=c" });
		certificates.setEnabled(true);

		final var servers = new BasicFilter();
		servers.setServerIds(new Long[] { 1L, 2L, 3L });
		servers.setEnabled(false);

		final var auths = new BasicFilter();
		auths.setServerIds(new Long[] { 1L });
		auths.setIdentifiers(new String[] { "CN=a", "CN=b", "CN=c" });

		final var measurements = new BasicFilter();
		measurements.setServerIds(new Long[] { 1L, 2L });
		measurements.setIndexes(new Integer[] { 3, 4, 5 });
		measurements.setNodeIds(new Long[] { 6L, 7L, 8L });
		measurements.setSourceIds(new String[] { "a", "b", "c" });
		measurements.setEnabled(true);

		final var controls = new BasicFilter();
		controls.setServerIds(new Long[] { 1L });
		controls.setIndexes(new Integer[] { 3 });
		controls.setNodeIds(new Long[] { 6L });
		controls.setSourceIds(new String[] { "a", "b", "c", "d", "e", "f" });

		// @formatter:off
		return Stream.of(
				arguments(Dnp3TrustedIssuerCertificateFilterInput.class, """
						{"subjectDn":"CN=a", "subjectDns":["CN=b","CN=c"], "enabled":true}
						""", certificates),
				arguments(Dnp3ServerFilterInput.class, """
						{"serverId":1, "serverIds":[2,3], "enabled":false}
						""", servers),
				arguments(Dnp3ServerAuthorizationFilterInput.class, """
						{"serverId":1, "identifier":"CN=a", "identifiers":["CN=b","CN=c"]}
						""", auths),
				arguments(Dnp3ServerMeasurementFilterInput.class, """
						{"serverIds":[1,2], "index":3, "indexes":[4,5], "nodeId":6, "nodeIds":[7,8],
						"sourceId":"a", "sourceIds":["b","c"], "enabled":true}
						""", measurements),
				arguments(Dnp3ServerControlFilterInput.class, """
						{"serverId":1, "index":3, "nodeId":6, "sourceIds":["e","f"], "sourceId":"d",
						"controlIds":["b","c"], "controlId":"a"}
						""", controls)
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("criteria")
	public void toFilter(Class<? extends BaseDnp3FilterInput> type, String json, BasicFilter expected) {
		// WHEN
		final BasicFilter result = filter(type, json);

		// THEN
		// @formatter:off
		then(result)
			.as("All criteria are in the filter")
			.returns(expected.getSubjectDns(), from(BasicFilter::getSubjectDns))
			.returns(expected.getServerIds(), from(BasicFilter::getServerIds))
			.returns(expected.getIdentifiers(), from(BasicFilter::getIdentifiers))
			.returns(expected.getIndexes(), from(BasicFilter::getIndexes))
			.returns(expected.getNodeIds(), from(BasicFilter::getNodeIds))
			.returns(expected.getSourceIds(), from(BasicFilter::getSourceIds))
			.returns(expected.getEnabled(), from(BasicFilter::getEnabled))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(classes = { Dnp3TrustedIssuerCertificateFilterInput.class, Dnp3ServerFilterInput.class,
			Dnp3ServerAuthorizationFilterInput.class, Dnp3ServerMeasurementFilterInput.class,
			Dnp3ServerControlFilterInput.class })
	public void toFilter_empty(Class<? extends BaseDnp3FilterInput> type) {
		// WHEN
		final BasicFilter result = filter(type, "{}");

		// THEN
		then(result.hasAnyCriteria()).as("No criteria").isFalse();
		then(result.hasEnabledCriteria()).as("No enabled criterion").isFalse();
	}

	@ParameterizedTest
	@ValueSource(classes = { Dnp3TrustedIssuerCertificateFilterInput.class, Dnp3ServerFilterInput.class,
			Dnp3ServerAuthorizationFilterInput.class, Dnp3ServerMeasurementFilterInput.class,
			Dnp3ServerControlFilterInput.class })
	public void toFilter_unknown(Class<? extends BaseDnp3FilterInput> type) {
		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.as("Criteria that are not known are refused, all at once")
			.isThrownBy(() -> filter(type, "{\"enabled\":true, \"foo\":1, \"bar\":[{\"a\":null}]}"))
			.withMessage("These criteria are not supported: foo, bar.")
			;
		// @formatter:on
	}

}
