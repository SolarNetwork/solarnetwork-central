/* ==================================================================
 * InternalAddressFilteringDnsResolverTests.java - 7/12/2026 10:15:00 am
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

package net.solarnetwork.central.common.http.test;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.mockito.BDDMockito.given;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import org.apache.hc.client5.http.DnsResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.common.http.InternalAddressFilteringDnsResolver;

/**
 * Test cases for the {@link InternalAddressFilteringDnsResolver} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class InternalAddressFilteringDnsResolverTests {

	private static final String HOST = "example.com";

	@Mock
	private DnsResolver delegate;

	private InternalAddressFilteringDnsResolver resolver;

	@BeforeEach
	public void setup() {
		resolver = new InternalAddressFilteringDnsResolver(delegate);
	}

	private static InetAddress[] addresses(String... addrs) throws UnknownHostException {
		final InetAddress[] result = new InetAddress[addrs.length];
		for ( int i = 0; i < addrs.length; i++ ) {
			result[i] = InetAddress.getByName(addrs[i]);
		}
		return result;
	}

	@Test
	public void publicAddresses() throws Exception {
		// GIVEN
		final InetAddress[] addrs = addresses("203.0.113.1", "2606:4700:4700::1111");
		given(delegate.resolve(HOST)).willReturn(addrs);

		// WHEN
		InetAddress[] result = resolver.resolve(HOST);

		// THEN
		// @formatter:off
		then(result)
			.as("Public addresses returned")
			.containsExactly(addrs)
			;
		// @formatter:on
	}

	@Test
	public void internalAddress() throws Exception {
		// GIVEN
		given(delegate.resolve(HOST)).willReturn(addresses("127.0.0.1"));

		// THEN
		// @formatter:off
		thenThrownBy(() -> resolver.resolve(HOST))
			.as("Internal address rejected")
			.isInstanceOf(UnknownHostException.class)
			.hasMessage("Host [%s] is not allowed", HOST)
			;
		// @formatter:on
	}

	@Test
	public void internalAddress_afterPublic() throws Exception {
		// GIVEN
		given(delegate.resolve(HOST)).willReturn(addresses("203.0.113.1", "::1"));

		// THEN
		// @formatter:off
		thenThrownBy(() -> resolver.resolve(HOST))
			.as("Host rejected when any address is internal")
			.isInstanceOf(UnknownHostException.class)
			.hasMessage("Host [%s] is not allowed", HOST)
			;
		// @formatter:on
	}

	@Test
	public void internalAddress_withPort() throws Exception {
		// GIVEN
		given(delegate.resolve(HOST)).willReturn(addresses("0.0.0.0"));

		// THEN
		// @formatter:off
		thenThrownBy(() -> resolver.resolve(HOST, 80))
			.as("Internal address rejected when resolving with a port, as the HTTP client does")
			.isInstanceOf(UnknownHostException.class)
			.hasMessage("Host [%s] is not allowed", HOST)
			;
		// @formatter:on
	}

	@Test
	public void publicAddress_withPort() throws Exception {
		// GIVEN
		given(delegate.resolve(HOST)).willReturn(addresses("203.0.113.1"));

		// WHEN
		var result = resolver.resolve(HOST, 80);

		// THEN
		// @formatter:off
		then(result)
			.as("Public address returned with port")
			.containsExactly(new InetSocketAddress(InetAddress.getByName("203.0.113.1"), 80))
			;
		// @formatter:on
	}

	@Test
	public void noAddresses() throws Exception {
		// GIVEN
		given(delegate.resolve(HOST)).willReturn(new InetAddress[0]);

		// THEN
		// @formatter:off
		thenThrownBy(() -> resolver.resolve(HOST))
			.as("Host without addresses is unknown")
			.isInstanceOf(UnknownHostException.class)
			.hasMessage(HOST)
			;
		// @formatter:on
	}

	@Test
	public void unknownHost() throws Exception {
		// GIVEN
		final UnknownHostException ex = new UnknownHostException(HOST);
		given(delegate.resolve(HOST)).willThrow(ex);

		// THEN
		// @formatter:off
		thenThrownBy(() -> resolver.resolve(HOST))
			.as("Delegate exception thrown")
			.isSameAs(ex)
			;
		// @formatter:on
	}

	@Test
	public void canonicalHostname() throws Exception {
		// GIVEN
		given(delegate.resolveCanonicalHostname(HOST)).willReturn("www.example.com");

		// WHEN
		String result = resolver.resolveCanonicalHostname(HOST);

		// THEN
		// @formatter:off
		then(result)
			.as("Delegate result returned")
			.isEqualTo("www.example.com")
			;
		// @formatter:on
	}

}
