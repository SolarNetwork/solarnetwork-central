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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.din.dao.EndpointConfigurationDao;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.user.biz.UserBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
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

	/** The maximum number of names of each kind to list in an error message. */
	private static final int MAX_NAMES = 10;

	private static final String IN_USE_MESSAGE_KEY = "auth-tokens.delete.error.inUse";

	private final UserBiz userBiz;
	private final EndpointConfigurationDao endpointDao;
	private final net.solarnetwork.central.inin.dao.EndpointConfigurationDao instructionEndpointDao;
	private final UserDatumExportConfigurationDao exportDao;
	private final ExpireUserDataConfigurationDao expireDao;
	private final @Nullable CloudDatumStreamConfigurationDao datumStreamDao;
	private final MessageSource messageSource;

	/**
	 * Constructor.
	 *
	 * @param userBiz
	 *        the user service
	 * @param endpointDao
	 *        the datum input endpoint DAO
	 * @param instructionEndpointDao
	 *        the instruction input endpoint DAO
	 * @param exportDao
	 *        the datum export DAO
	 * @param expireDao
	 *        the datum expire policy DAO
	 * @param datumStreamDao
	 *        the cloud datum stream DAO, or {@code null} if cloud integrations
	 *        are not available
	 * @param messageSource
	 *        the message source
	 * @throws IllegalArgumentException
	 *         if any argument except {@code datumStreamDao} is {@code null}
	 */
	public UserAuthTokenDeleteSupport(UserBiz userBiz, EndpointConfigurationDao endpointDao,
			net.solarnetwork.central.inin.dao.EndpointConfigurationDao instructionEndpointDao,
			UserDatumExportConfigurationDao exportDao, ExpireUserDataConfigurationDao expireDao,
			@Autowired(required = false) @Nullable CloudDatumStreamConfigurationDao datumStreamDao,
			MessageSource messageSource) {
		super();
		this.userBiz = requireNonNullArgument(userBiz, "userBiz");
		this.endpointDao = requireNonNullArgument(endpointDao, "endpointDao");
		this.instructionEndpointDao = requireNonNullArgument(instructionEndpointDao,
				"instructionEndpointDao");
		this.exportDao = requireNonNullArgument(exportDao, "exportDao");
		this.expireDao = requireNonNullArgument(expireDao, "expireDao");
		this.datumStreamDao = datumStreamDao;
		this.messageSource = requireNonNullArgument(messageSource, "messageSource");
	}

	/**
	 * Delete a security token.
	 *
	 * <p>
	 * The token of a datum input endpoint, instruction input endpoint, datum
	 * export, datum expire policy, or cloud datum stream can not be deleted,
	 * because they stop working without it. The response names them then. They
	 * are looked up only after the delete is refused by the database, so an
	 * actor that is not allowed to delete the token gets no information about
	 * it.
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
			final var uses = new ArrayList<String>(4);
			addUse(uses, "endpoints", endpointDao.findAll(userId, null), tokenId,
					EndpointConfiguration::getTokenId, EndpointConfiguration::getName, locale);
			addUse(uses, "instructionEndpoints", instructionEndpointDao.findAll(userId, null), tokenId,
					net.solarnetwork.central.inin.domain.EndpointConfiguration::getTokenId,
					net.solarnetwork.central.inin.domain.EndpointConfiguration::getName, locale);
			addUse(uses, "exports", exportDao.findConfigurationsForUser(userId), tokenId,
					UserDatumExportConfiguration::getTokenId, UserDatumExportConfiguration::getName,
					locale);
			addUse(uses, "expirePolicies", expireDao.findConfigurationsForUser(userId), tokenId,
					ExpireUserDataConfiguration::getTokenId, ExpireUserDataConfiguration::getName,
					locale);
			if ( datumStreamDao != null ) {
				addUse(uses, "cloudDatumStreams", datumStreamDao.findAll(userId, null), tokenId,
						CloudDatumStreamConfiguration::getTokenId,
						CloudDatumStreamConfiguration::getName, locale);
			}
			if ( uses.isEmpty() ) {
				throw e;
			}
			return ResponseEntity.unprocessableContent().body(error(TOKEN_IN_USE_CODE, messageSource
					.getMessage(IN_USE_MESSAGE_KEY, new Object[] { String.join("; ", uses) }, locale)));
		}
	}

	private <T> void addUse(List<String> uses, String kind, Collection<T> configurations, String tokenId,
			Function<T, @Nullable String> tokenIdFn, Function<T, String> nameFn, Locale locale) {
		final List<String> names = configurations.stream()
				.filter(conf -> tokenId.equals(tokenIdFn.apply(conf))).map(nameFn).sorted().toList();
		if ( names.isEmpty() ) {
			return;
		}
		String list = names.stream().limit(MAX_NAMES).collect(joining(", "));
		if ( names.size() > MAX_NAMES ) {
			list += ", \u2026";
		}
		uses.add(messageSource.getMessage(IN_USE_MESSAGE_KEY + "." + kind, new Object[] { list },
				locale));
	}

}
