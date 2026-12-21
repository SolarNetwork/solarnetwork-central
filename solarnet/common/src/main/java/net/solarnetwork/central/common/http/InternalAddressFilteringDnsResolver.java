/* ==================================================================
 * InternalAddressFilteringDnsResolver.java - 7/12/2026 10:15:00 am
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

package net.solarnetwork.central.common.http;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.net.InetAddress;
import java.net.UnknownHostException;
import org.apache.hc.client5.http.DnsResolver;
import net.solarnetwork.central.support.NetUtils;

/**
 * A {@link DnsResolver} that rejects a host when any of its addresses is an
 * internal address.
 *
 * <p>
 * The Apache HTTP client resolves the host of every connection it opens,
 * redirect targets included, and tries each resolved address in turn. Checking
 * every address here, when the client connects, keeps it from reaching an
 * internal address however the request was made.
 * </p>
 *
 * @author matt
 * @version 1.0
 * @see NetUtils
 */
public class InternalAddressFilteringDnsResolver implements DnsResolver {

	private final DnsResolver delegate;

	/**
	 * Constructor.
	 *
	 * @param delegate
	 *        the resolver to resolve host names with
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public InternalAddressFilteringDnsResolver(DnsResolver delegate) {
		super();
		this.delegate = requireNonNullArgument(delegate, "delegate");
	}

	/**
	 * {@inheritDoc}
	 *
	 * @throws UnknownHostException
	 *         if the host does not resolve, or any of its addresses is an
	 *         internal address
	 */
	@Override
	public InetAddress[] resolve(String host) throws UnknownHostException {
		final InetAddress[] addresses = delegate.resolve(host);
		if ( addresses == null || addresses.length < 1 ) {
			throw new UnknownHostException(host);
		}
		for ( InetAddress address : addresses ) {
			if ( NetUtils.isInternalAddress(address) ) {
				throw new UnknownHostException("Host [%s] is not allowed".formatted(host));
			}
		}
		return addresses;
	}

	@Override
	public String resolveCanonicalHostname(String host) throws UnknownHostException {
		return delegate.resolveCanonicalHostname(host);
	}

}
