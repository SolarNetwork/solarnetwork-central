/* ==================================================================
 * UserMetadataController.java - 11/11/2016 8:09:50 PM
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

package net.solarnetwork.central.reg.web.api.v1;

import static net.solarnetwork.domain.Result.success;
import java.util.NoSuchElementException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.biz.UserMetadataBiz;
import net.solarnetwork.central.dao.BasicUserMetadataFilter;
import net.solarnetwork.central.domain.UserFilterCommand;
import net.solarnetwork.central.domain.UserMetadataEntity;
import net.solarnetwork.central.domain.UserMetadataFilter;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.meta.MetadataApiExamples;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Controller for user metadata.
 *
 * <p>
 * An actor can only use its own account's metadata, so the API documentation
 * has only the methods for the active user. Those that take a user ID accept
 * only the actor's own, and are hidden from it.
 * </p>
 *
 * @author matt
 * @version 2.2
 * @since 1.18
 */
@GlobalExceptionRestController
@Controller("v1UserMetadataController")
@RequestMapping(value = { "/api/v1/sec/user/meta", "/api/v1/sec/users/meta" })
// @formatter:off
@Tag(name = "user-meta", description = """
		Methods to manage user metadata: metadata associated with a SolarNetwork user account.""",
		externalDocs = @ExternalDocumentation(description = "Metadata",
				url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#metadata"))
// @formatter:on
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
	 * Find all metadata for a list of user IDs.
	 *
	 * @param criteria
	 *        any sort or limit criteria
	 * @return the results
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET, params = "userIds")
	public Result<FilterResults<UserMetadataEntity, Long>> findMetadata(UserFilterCommand criteria) {
		if ( criteria.getUserId() == null ) {
			// default to current actor
			criteria.setUserId(SecurityUtils.getCurrentActorUserId());
		}
		UserMetadataFilter f = criteria.toUserMetadataFilter();
		FilterResults<UserMetadataEntity, Long> results = userMetadataBiz.findUserMetadata(f,
				f.getSorts(), f.getOffset(), f.getMax());
		return success(results);
	}

	/**
	 * Get metadata for the active user.
	 *
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "userMetadataView",
			summary = "View user metadata",
			description = """
					Get the metadata of the token's user account. Without metadata, the response has no
					`data`. If the token has a policy with `userMetadataPaths`, only the metadata at
					those paths is included.""",
			externalDocs = @ExternalDocumentation(description = "User metadata view",
					url = UserApiDocs.USER_API_URL + "#user-metadata-view"))
	@ApiResponse(responseCode = "200", description = "The metadata of the user.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "view", summary = "User metadata",
					value = ApiExamples.USER_METADATA)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET, params = "!userIds")
	public Result<UserMetadataEntity> getMetadata() {
		return getMetadata(SecurityUtils.getCurrentActorUserId());
	}

	/**
	 * Get metadata for a specific user ID.
	 *
	 * @param userId
	 *        any user ID
	 * @return the result
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = { "/{userId}" }, method = RequestMethod.GET)
	public Result<UserMetadataEntity> getMetadata(@PathVariable Long userId) {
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
		return success(result);
	}

	/**
	 * Add metadata to the current user. The metadata is merged: values replace
	 * existing values with the same key, and tags are added.
	 *
	 * @param meta
	 *        the metadata to merge
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "userMetadataAdd",
			summary = "Add user metadata",
			description = """
					Merge metadata into the metadata of the token's user account, creating it if the
					account has none. Each value given replaces the value with the same key, other
					values are kept, and the tags given are added.""",
			externalDocs = @ExternalDocumentation(description = "User metadata add",
					url = UserApiDocs.USER_API_URL + "#user-metadata-add"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "metadata", summary = "Metadata",
							value = MetadataApiExamples.USER_METADATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The metadata was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.POST)
	public Result<Object> addMetadata(@RequestBody GeneralDatumMetadata meta) {
		return addMetadata(SecurityUtils.getCurrentActorUserId(), meta);
	}

	/**
	 * Add metadata to a user. The metadata is merged: values replace existing
	 * values with the same key, and tags are added.
	 *
	 * @param userId
	 *        the user ID
	 * @param meta
	 *        the metadata to merge
	 * @return the results
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = { "/{userId}" }, method = RequestMethod.POST)
	public Result<Object> addMetadata(@PathVariable Long userId,
			@RequestBody GeneralDatumMetadata meta) {
		userMetadataBiz.addUserMetadata(userId, meta);
		return success();
	}

	/**
	 * Completely replace the metadata for the current user ID, or create it if
	 * it doesn't already exist.
	 *
	 * @param meta
	 *        the metadata to store
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "userMetadataStore",
			summary = "Store user metadata",
			description = """
					Replace the metadata of the token's user account with the metadata given, creating
					it if the account has none.""",
			externalDocs = @ExternalDocumentation(description = "User metadata store",
					url = UserApiDocs.USER_API_URL + "#user-metadata-store"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "metadata", summary = "Metadata",
							value = MetadataApiExamples.USER_METADATA_INPUT)))
	@ApiResponse(responseCode = "200", description = "The metadata was saved.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.PUT)
	public Result<Object> replaceMetadata(@RequestBody GeneralDatumMetadata meta) {
		return replaceMetadata(SecurityUtils.getCurrentActorUserId(), meta);
	}

	/**
	 * Completely replace the metadata for a given user ID, or create it if it
	 * doesn't already exist.
	 *
	 * @param userId
	 *        the user ID
	 * @param meta
	 *        the metadata to store
	 * @return the results
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = { "/{userId}" }, method = RequestMethod.PUT)
	public Result<Object> replaceMetadata(@PathVariable Long userId,
			@RequestBody GeneralDatumMetadata meta) {
		userMetadataBiz.storeUserMetadata(userId, meta);
		return success();
	}

	/**
	 * Completely remove the metadata for the current user ID.
	 *
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "userMetadataDelete",
			summary = "Delete user metadata",
			description = """
					Delete all the metadata of the token's user account. An account without metadata
					also succeeds.""",
			externalDocs = @ExternalDocumentation(description = "User metadata delete",
					url = UserApiDocs.USER_API_URL + "#user-metadata-delete"))
	@ApiResponse(responseCode = "200", description = "The metadata was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = { "", "/" }, method = RequestMethod.DELETE)
	public Result<Object> deleteMetadata() {
		return deleteMetadata(SecurityUtils.getCurrentActorUserId());
	}

	/**
	 * Completely remove the metadata for a given user ID.
	 *
	 * @param userId
	 *        the user ID
	 * @return the results
	 */
	@Operation(hidden = true)
	@ResponseBody
	@RequestMapping(value = { "/{userId}" }, method = RequestMethod.DELETE)
	public Result<Object> deleteMetadata(@PathVariable Long userId) {
		userMetadataBiz.removeUserMetadata(userId);
		return success();
	}

}
