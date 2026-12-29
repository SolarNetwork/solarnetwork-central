/* ==================================================================
 * IncompleteResponseException.java - 29/12/2026 4:40:00 pm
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

package net.solarnetwork.central.web;

import java.io.IOException;
import java.io.Serial;
import org.apache.coyote.CloseNowException;

/**
 * Exception thrown when a response that has already been committed can not be
 * completed.
 *
 * <p>
 * The response status can not be changed any more, so the only way to tell the
 * client is to break off the connection. The servlet container does that when
 * this exception reaches it, so it must not be handled before then.
 * </p>
 *
 * <p>
 * <b>Tomcat specific:</b> this class extends the Tomcat
 * {@link CloseNowException}, and is the only place that refers to that. Tomcat
 * breaks off the connection for any exception thrown after the response has
 * been committed, but logs the others as errors, which have been logged by then
 * already. For another servlet container, extend {@link IOException} or the
 * equivalent of that container instead, and check that the connection is broken
 * off: the {@code DatumStreamController_FailureWebTests} in SolarQuery do that,
 * without anything specific to Tomcat.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class IncompleteResponseException extends CloseNowException {

	@Serial
	private static final long serialVersionUID = 6143859203845729106L;

	/**
	 * Constructor.
	 *
	 * @param message
	 *        the message
	 * @param cause
	 *        the reason the response can not be completed
	 */
	public IncompleteResponseException(String message, Throwable cause) {
		super(message, cause);
	}

}
