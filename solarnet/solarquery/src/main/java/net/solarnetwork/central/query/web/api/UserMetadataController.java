/* ==================================================================
 * UserMetadataController.java - 14/11/2016 11:57:46 AM
 *
 * Copyright 2007-2016 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.query.web.api;

import java.util.NoSuchElementException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.biz.UserMetadataBiz;
import net.solarnetwork.central.dao.BasicUserMetadataFilter;
import net.solarnetwork.central.domain.UserMetadataEntity;
import net.solarnetwork.central.query.web.domain.QueryApiDocs;
import net.solarnetwork.central.query.web.domain.QueryApiExamples;
import net.solarnetwork.central.query.web.domain.UserMetadataResultResponse;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Controller for read-only user metadata access.
 *
 * @author matt
 * @version 2.2
 */
@Controller("v1UserMetadataController")
@RequestMapping("/api/v1/sec/users/meta")
@Tag(name = "user-meta", description = """
		Methods to query user metadata: metadata associated with a SolarNetwork user account.""")
@GlobalExceptionRestController
public class UserMetadataController {

	private final UserMetadataBiz userMetadataBiz;

	/**
	 * Constructor.
	 *
	 * @param userMetadataBiz
	 *        the UserMetadataBiz to use
	 */
	@Autowired
	public UserMetadataController(UserMetadataBiz userMetadataBiz) {
		super();
		this.userMetadataBiz = userMetadataBiz;
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setIgnoreInvalidFields(true);
	}

	/**
	 * Get metadata for a specific user ID.
	 *
	 * @param userId
	 *        the user ID; if not provided the user ID of the current actor will
	 *        be used
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "userMetadataList",
			summary = "View user metadata",
			description = """
					Get the metadata of a user account. Without metadata, the response has no `data`.

					By default user metadata is not accessible. It can only be accessed with a user
					security token, or with a data security token
					whose\s""" + ApiDocs.SECURITY_POLICY_LINK + " has a `userMetadataPaths` value.",
			externalDocs = @ExternalDocumentation(description = "User metadata view",
					url = QueryApiDocs.QUERY_API_URL + "#user-metadata-view"),
			parameters = {
					@Parameter(name = "userId", in = ParameterIn.PATH, required = false,
							description = """
									The user ID to get metadata for. If not provided, the ID of
									the owner of the authenticated token is used.""") })
	@ApiResponse(responseCode = "200", description = "The metadata of the user.",
			content = @Content(schema = @Schema(implementation = UserMetadataResultResponse.class),
					examples = @ExampleObject(name = "view", summary = "User metadata",
							value = QueryApiExamples.USER_METADATA)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/", "/{userId}" }, method = RequestMethod.GET)
	public Result<UserMetadataEntity> getMetadata(@PathVariable(required = false) Long userId) {
		if ( userId == null ) {
			userId = SecurityUtils.getCurrentActorUserId();
		}
		BasicUserMetadataFilter criteria = new BasicUserMetadataFilter();
		criteria.setUserId(userId);
		FilterResults<UserMetadataEntity, Long> results = userMetadataBiz.findUserMetadata(criteria,
				null, null, null);
		UserMetadataEntity result = null;
		if ( results != null ) {
			try {
				result = results.iterator().next();
			} catch ( NoSuchElementException e ) {
				// ignore
			}
		}
		return Result.success(result);
	}

}
