/* ==================================================================
 * InternalAddressesTests.java - 7/12/2026 10:15:00 am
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

package net.solarnetwork.central.support.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.support.NetUtils;

/**
 * Test cases for the {@link NetUtils} class.
 *
 * @author matt
 * @version 1.0
 */
public class NetUtilsTests {

	@ParameterizedTest
	@ValueSource(strings = {
	// @formatter:off
			"0.0.0.0",
			"0.1.2.3",
			"10.0.0.1",
			"10.255.255.255",
			"100.64.0.0",
			"100.127.255.255",
			"127.0.0.1",
			"127.0.1.1",
			"169.254.169.254",
			"172.16.0.1",
			"172.31.255.255",
			"192.0.0.1",
			"192.168.0.1",
			"198.18.0.1",
			"198.19.255.255",
			"224.0.0.1",
			"239.255.255.250",
			"240.0.0.1",
			"255.255.255.255",
			"::",
			"::1",
			"::127.0.0.1",
			"::8.8.8.8",
			"::ffff:127.0.0.1",
			"fc00::1",
			"fd00:ec2::254",
			"fdff:ffff::1",
			"fe80::1",
			"febf::1",
			"fec0::1",
			"feff::1",
			"ff02::1",
			"64:ff9b::a00:1",
			"64:ff9b::7f00:1",
			"2002:a00:1::1",
			"2002:7f00:1::",
			// @formatter:on
	})
	public void internalAddress(String address) throws UnknownHostException {
		// GIVEN
		final InetAddress addr = InetAddress.getByName(address);

		// THEN
		// @formatter:off
		then(NetUtils.isInternalAddress(addr))
			.as("%s is internal", address)
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = {
	// @formatter:off
			"1.1.1.1",
			"8.8.8.8",
			"9.255.255.255",
			"11.0.0.0",
			"100.63.255.255",
			"100.128.0.0",
			"126.255.255.255",
			"128.0.0.0",
			"169.253.255.255",
			"169.255.0.0",
			"172.15.255.255",
			"172.32.0.0",
			"192.0.1.1",
			"192.167.255.255",
			"192.169.0.0",
			"198.17.255.255",
			"198.20.0.0",
			"203.0.113.10",
			"223.255.255.255",
			"::ffff:8.8.8.8",
			"2001:4860:4860::8888",
			"2606:4700:4700::1111",
			"64:ff9b::808:808",
			"2002:808:808::1",
			"fbff::1",
			// @formatter:on
	})
	public void notInternalAddress(String address) throws UnknownHostException {
		// GIVEN
		final InetAddress addr = InetAddress.getByName(address);

		// THEN
		// @formatter:off
		then(NetUtils.isInternalAddress(addr))
			.as("%s is not internal", address)
			.isFalse()
			;
		// @formatter:on
	}

	private static Inet6Address ipv4MappedIpv6Address(int b0, int b1, int b2, int b3)
			throws UnknownHostException {
		final byte[] addr = new byte[16];
		addr[10] = (byte) 0xFF;
		addr[11] = (byte) 0xFF;
		addr[12] = (byte) b0;
		addr[13] = (byte) b1;
		addr[14] = (byte) b2;
		addr[15] = (byte) b3;
		return Inet6Address.getByAddress(null, addr, -1);
	}

	@Test
	public void ipv4MappedIpv6Address_internal() throws UnknownHostException {
		// GIVEN
		// an IPv6 address, as a DNS AAAA record can give, rather than the IPv4 address that a
		// literal ::ffff:127.0.0.1 is turned into
		final Inet6Address addr = ipv4MappedIpv6Address(127, 0, 0, 1);

		// THEN
		// @formatter:off
		then(addr.isLoopbackAddress())
			.as("The JDK does not see an IPv4-mapped loopback address as loopback")
			.isFalse()
			;
		then(NetUtils.isInternalAddress(addr))
			.as("IPv4-mapped loopback address is internal")
			.isTrue()
			;
		// @formatter:on
	}

	@Test
	public void ipv4MappedIpv6Address_public() throws UnknownHostException {
		// GIVEN
		final Inet6Address addr = ipv4MappedIpv6Address(8, 8, 8, 8);

		// THEN
		// @formatter:off
		then(NetUtils.isInternalAddress(addr))
			.as("IPv4-mapped public address is not internal")
			.isFalse()
			;
		// @formatter:on
	}

}
