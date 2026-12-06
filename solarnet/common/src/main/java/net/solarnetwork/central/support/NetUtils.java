/* ==================================================================
 * NetUtils.java - 7/12/2026 10:15:00 am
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

package net.solarnetwork.central.support;

import java.net.InetAddress;

/**
 * Network utilities.
 * 
 * @author matt
 * @version 1.0
 */
public final class NetUtils {

	private NetUtils() {
		// not available
	}

	/**
	 * Test if an address is internal. Tell internal network addresses from
	 * public ones, for HTTP requests to user-provided URLs.
	 *
	 * <p>
	 * An address is internal when a connection to it could reach this host or a
	 * private network. These IPv4 ranges are internal:
	 * </p>
	 *
	 * <ul>
	 * <li>{@literal 0.0.0.0/8} "this network", including the unspecified
	 * address {@literal 0.0.0.0}, which connects to the local host</li>
	 * <li>{@literal 10.0.0.0/8}, {@literal 172.16.0.0/12} and
	 * {@literal 192.168.0.0/16} private networks</li>
	 * <li>{@literal 100.64.0.0/10} shared address space</li>
	 * <li>{@literal 127.0.0.0/8} loopback</li>
	 * <li>{@literal 169.254.0.0/16} link-local</li>
	 * <li>{@literal 192.0.0.0/24} protocol assignments</li>
	 * <li>{@literal 198.18.0.0/15} benchmarking</li>
	 * <li>{@literal 224.0.0.0/3} multicast, reserved and broadcast</li>
	 * </ul>
	 *
	 * <p>
	 * These IPv6 ranges are internal:
	 * </p>
	 *
	 * <ul>
	 * <li>{@literal ::/96} unspecified, loopback and IPv4-compatible</li>
	 * <li>{@literal fc00::/7} unique local</li>
	 * <li>{@literal fe80::/10} link-local and {@literal fec0::/10}
	 * site-local</li>
	 * <li>{@literal ff00::/8} multicast</li>
	 * </ul>
	 *
	 * <p>
	 * IPv6 addresses that carry an IPv4 address are judged by that IPv4
	 * address: IPv4-mapped ({@literal ::ffff:0:0/96}), NAT64
	 * ({@literal 64:ff9b::/96}) and 6to4 ({@literal 2002::/16}).
	 * </p>
	 *
	 * @param address
	 *        the address to test
	 * @return {@code true} if {@code address} is an internal address
	 */
	public static boolean isInternalAddress(InetAddress address) {
		final byte[] a = address.getAddress();
		return (a.length == 4 ? isInternalIpv4(a, 0) : isInternalIpv6(a));
	}

	private static boolean isInternalIpv4(byte[] a, int offset) {
		final int b0 = a[offset] & 0xFF;
		final int b1 = a[offset + 1] & 0xFF;
		final int b2 = a[offset + 2] & 0xFF;
		// @formatter:off
		return b0 == 0                                  // 0.0.0.0/8
				|| b0 == 10                             // 10.0.0.0/8
				|| (b0 == 100 && (b1 & 0xC0) == 64)     // 100.64.0.0/10
				|| b0 == 127                            // 127.0.0.0/8
				|| (b0 == 169 && b1 == 254)             // 169.254.0.0/16
				|| (b0 == 172 && (b1 & 0xF0) == 16)     // 172.16.0.0/12
				|| (b0 == 192 && b1 == 0 && b2 == 0)    // 192.0.0.0/24
				|| (b0 == 192 && b1 == 168)             // 192.168.0.0/16
				|| (b0 == 198 && (b1 & 0xFE) == 18)     // 198.18.0.0/15
				|| b0 >= 224;                           // 224.0.0.0/3
		// @formatter:on
	}

	private static boolean isInternalIpv6(byte[] a) {
		final int b0 = a[0] & 0xFF;
		final int b1 = a[1] & 0xFF;
		if ( isZero(a, 0, 10) ) {
			if ( (a[10] & 0xFF) == 0xFF && (a[11] & 0xFF) == 0xFF ) {
				// ::ffff:0:0/96 IPv4-mapped
				return isInternalIpv4(a, 12);
			}
			if ( a[10] == 0 && a[11] == 0 ) {
				// ::/96 unspecified, loopback and IPv4-compatible
				return true;
			}
		}
		if ( b0 == 0x00 && b1 == 0x64 && (a[2] & 0xFF) == 0xFF && (a[3] & 0xFF) == 0x9B
				&& isZero(a, 4, 12) ) {
			// 64:ff9b::/96 NAT64
			return isInternalIpv4(a, 12);
		}
		if ( b0 == 0x20 && b1 == 0x02 ) {
			// 2002::/16 6to4
			return isInternalIpv4(a, 2);
		}
		// @formatter:off
		return (b0 & 0xFE) == 0xFC                      // fc00::/7
				|| (b0 == 0xFE && (b1 & 0x80) == 0x80)  // fe80::/10 and fec0::/10
				|| b0 == 0xFF;                          // ff00::/8
		// @formatter:on
	}

	private static boolean isZero(byte[] a, int from, int to) {
		for ( int i = from; i < to; i++ ) {
			if ( a[i] != 0 ) {
				return false;
			}
		}
		return true;
	}

}
