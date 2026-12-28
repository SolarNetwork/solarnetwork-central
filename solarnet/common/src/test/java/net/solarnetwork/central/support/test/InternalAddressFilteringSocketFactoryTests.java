/* ==================================================================
 * InternalAddressFilteringSocketFactoryTests.java - 28/12/2026 5:30:00 pm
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

import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.List;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import net.solarnetwork.central.support.InternalAddressFilteringSocketFactory;

/**
 * Test cases for the {@link InternalAddressFilteringSocketFactory} class.
 *
 * @author matt
 * @version 1.0
 */
public class InternalAddressFilteringSocketFactoryTests {

	private ServerSocket server;
	private InternalAddressFilteringSocketFactory factory;

	@BeforeEach
	public void setup() throws IOException {
		server = new ServerSocket(0);
		server.setSoTimeout(200);
		factory = new InternalAddressFilteringSocketFactory();
	}

	@AfterEach
	public void teardown() throws IOException {
		server.close();
	}

	private void thenServerNotContacted() {
		// @formatter:off
		thenThrownBy(server::accept)
			.as("Server not contacted")
			.isInstanceOf(SocketTimeoutException.class)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			localhost  , localhost
			127.0.0.1  , 127.0.0.1
			0.0.0.0    , 0.0.0.0
			2130706433 , 127.0.0.1
			::1        , 0:0:0:0:0:0:0:1
			""")
	public void connect_internalAddress(String host, String shownHost) throws IOException {
		try (Socket socket = factory.createSocket()) {
			final var endpoint = new InetSocketAddress(host, server.getLocalPort());
			for ( ThrowingCallable connect : List.<ThrowingCallable> of(() -> socket.connect(endpoint),
					() -> socket.connect(endpoint, 1000)) ) {
				// @formatter:off
				thenThrownBy(connect)
					.as("Internal address refused")
					.isInstanceOf(UnknownHostException.class)
					.hasMessage("Host [%s] is not allowed", shownHost)
					;
				// @formatter:on
			}
		}
		thenServerNotContacted();
	}

	@Test
	public void createConnectedSocket_internalAddress() throws IOException {
		final int port = server.getLocalPort();
		final InetAddress local = InetAddress.getLoopbackAddress();
		for ( ThrowingCallable create : List.<ThrowingCallable> of(
				() -> factory.createSocket("localhost", port), () -> factory.createSocket(local, port),
				() -> factory.createSocket("localhost", port, local, 0),
				() -> factory.createSocket(local, port, local, 0)) ) {
			// @formatter:off
			thenThrownBy(create)
				.as("Internal address refused")
				.isInstanceOf(UnknownHostException.class)
				.hasMessageEndingWith("is not allowed")
				;
			// @formatter:on
		}
		thenServerNotContacted();
	}

	@Test
	public void connect_publicAddress() throws IOException {
		try (Socket socket = factory.createSocket()) {
			// this address is reserved for documentation, so nothing answers
			final Throwable t = catchThrowable(
					() -> socket.connect(new InetSocketAddress("203.0.113.1", 21), 50));

			// @formatter:off
			then(t)
				.as("Connection attempted")
				.isInstanceOf(IOException.class)
				.isNotInstanceOf(UnknownHostException.class)
				;
			// @formatter:on
		}
	}

}
