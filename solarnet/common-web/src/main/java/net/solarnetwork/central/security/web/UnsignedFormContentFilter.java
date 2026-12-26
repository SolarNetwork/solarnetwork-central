/* ==================================================================
 * UnsignedFormContentFilter.java - 27/12/2026 7:24:36 am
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

package net.solarnetwork.central.security.web;

import org.springframework.boot.servlet.filter.OrderedFormContentFilter;
import jakarta.servlet.http.HttpServletRequest;
import net.solarnetwork.web.jakarta.security.AuthenticationDataFactory;

/**
 * Form content filter that leaves requests with an HTTP message signature
 * alone.
 *
 * <p>
 * A form content filter reads the content of {@code PUT}, {@code PATCH}, and
 * {@code DELETE} form requests, as the servlet container does for {@code POST}.
 * It must run before the {@link SecurityTokenAuthenticationFilter} for the
 * SNWS2 scheme, which signs the form parameters. The digest covered by an HTTP
 * message signature is of the content itself, however, and must be verified
 * before anything else reads that content.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class UnsignedFormContentFilter extends OrderedFormContentFilter {

	/**
	 * Constructor.
	 */
	public UnsignedFormContentFilter() {
		super();
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return AuthenticationDataFactory.isHttpSignatureRequest(request)
				&& !SecurityTokenAuthenticationFilter.isAuthorizationHeaderScheme(request);
	}

}
