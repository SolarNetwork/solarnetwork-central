/* ==================================================================
 * UserAuthTokenDeleteSupport.java - 30/12/2026 8:10:00 pm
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

package net.solarnetwork.central.reg.support;

import static java.util.stream.Collectors.joining;
import static net.solarnetwork.domain.Result.error;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.List;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import net.solarnetwork.central.din.dao.EndpointConfigurationDao;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.user.biz.UserBiz;
import net.solarnetwork.domain.Result;

/**
 * Support for deleting security tokens, that explains why a token can not be
 * deleted.
 *
 * @author matt
 * @version 1.0
 */
@Component
public class UserAuthTokenDeleteSupport {

	/**
	 * The error code when a token is in use, the same as for any other foreign
	 * key violation.
	 */
	public static final String TOKEN_IN_USE_CODE = "DAO.00105";

	/** The maximum number of endpoints to name in an error message. */
	private static final int MAX_ENDPOINT_NAMES = 10;

	private final UserBiz userBiz;
	private final EndpointConfigurationDao endpointDao;
	private final MessageSource messageSource;

	/**
	 * Constructor.
	 *
	 * @param userBiz
	 *        the user service
	 * @param endpointDao
	 *        the datum input endpoint DAO
	 * @param messageSource
	 *        the message source
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserAuthTokenDeleteSupport(UserBiz userBiz, EndpointConfigurationDao endpointDao,
			MessageSource messageSource) {
		super();
		this.userBiz = requireNonNullArgument(userBiz, "userBiz");
		this.endpointDao = requireNonNullArgument(endpointDao, "endpointDao");
		this.messageSource = requireNonNullArgument(messageSource, "messageSource");
	}

	/**
	 * Delete a security token.
	 *
	 * <p>
	 * The token of a datum input endpoint can not be deleted, because the
	 * endpoint would refuse all posts without it. The response names the
	 * endpoints then. They are looked up only after the delete is refused by
	 * the database, so an actor that is not allowed to delete the token gets no
	 * information about it.
	 * </p>
	 *
	 * @param userId
	 *        the ID of the user that owns the token
	 * @param tokenId
	 *        the ID of the token to delete
	 * @param locale
	 *        the locale of an error message
	 * @return the response
	 */
	public ResponseEntity<Result<Object>> deleteToken(Long userId, String tokenId, Locale locale) {
		try {
			userBiz.deleteUserAuthToken(userId, tokenId);
			return ResponseEntity.ok(success());
		} catch ( DataIntegrityViolationException e ) {
			final List<String> names = endpointDao.findAll(userId, null).stream()
					.filter(endpoint -> tokenId.equals(endpoint.getTokenId()))
					.map(EndpointConfiguration::getName).sorted().toList();
			if ( names.isEmpty() ) {
				throw e;
			}
			String list = names.stream().limit(MAX_ENDPOINT_NAMES).collect(joining(", "));
			if ( names.size() > MAX_ENDPOINT_NAMES ) {
				list += ", \u2026";
			}
			return ResponseEntity.unprocessableContent().body(error(TOKEN_IN_USE_CODE, messageSource
					.getMessage("auth-tokens.delete.error.endpoints", new Object[] { list }, locale)));
		}
	}

}
