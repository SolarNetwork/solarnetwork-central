/* ==================================================================
 * InternalAddressFilteringSocketFactory.java - 28/12/2026 5:30:00 pm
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

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import javax.net.SocketFactory;
import org.jspecify.annotations.Nullable;

/**
 * A {@link SocketFactory} for sockets that do not connect to an internal
 * address.
 *
 * <p>
 * The address is checked when the socket connects, so this also covers a host
 * name whose addresses change, and connections that a client makes to an
 * address given by a server.
 * </p>
 *
 * @author matt
 * @version 1.0
 * @see NetUtils
 */
public class InternalAddressFilteringSocketFactory extends SocketFactory {

	/**
	 * Constructor.
	 */
	public InternalAddressFilteringSocketFactory() {
		super();
	}

	@Override
	public Socket createSocket() {
		return new FilteringSocket();
	}

	@Override
	public Socket createSocket(String host, int port) throws IOException {
		return connected(new InetSocketAddress(host, port), null);
	}

	@Override
	public Socket createSocket(String host, int port, InetAddress localHost, int localPort)
			throws IOException {
		return connected(new InetSocketAddress(host, port), new InetSocketAddress(localHost, localPort));
	}

	@Override
	public Socket createSocket(InetAddress host, int port) throws IOException {
		return connected(new InetSocketAddress(host, port), null);
	}

	@Override
	public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort)
			throws IOException {
		return connected(new InetSocketAddress(address, port),
				new InetSocketAddress(localAddress, localPort));
	}

	private Socket connected(SocketAddress endpoint, @Nullable SocketAddress localEndpoint)
			throws IOException {
		final Socket socket = createSocket();
		try {
			if ( localEndpoint != null ) {
				socket.bind(localEndpoint);
			}
			socket.connect(endpoint);
			return socket;
		} catch ( IOException | RuntimeException e ) {
			socket.close();
			throw e;
		}
	}

	private static final class FilteringSocket extends Socket {

		@Override
		public void connect(SocketAddress endpoint) throws IOException {
			connect(endpoint, 0);
		}

		@Override
		public void connect(SocketAddress endpoint, int timeout) throws IOException {
			if ( endpoint instanceof InetSocketAddress addr && addr.getAddress() != null
					&& NetUtils.isInternalAddress(addr.getAddress()) ) {
				throw new UnknownHostException(
						"Host [%s] is not allowed".formatted(addr.getHostString()));
			}
			super.connect(endpoint, timeout);
		}

	}

}
