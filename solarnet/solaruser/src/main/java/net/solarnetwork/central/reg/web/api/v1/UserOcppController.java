/* ==================================================================
 * UserOcppController.java - 1/03/2020 7:36:49 am
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration.OCPP_V16;
import static net.solarnetwork.central.ocpp.config.SolarNetOcppConfiguration.OCPP_V201;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.user.ocpp.config.UserOcppBizConfig.CHARGE_POINT_ACTION_STATUS_FILTER;
import static net.solarnetwork.central.user.ocpp.config.UserOcppBizConfig.CHARGE_POINT_STATUS_FILTER;
import static net.solarnetwork.central.web.WebUtils.filteredResultsProcessorForType;
import static net.solarnetwork.central.web.WebUtils.streamResults;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.ocpp.dao.BasicOcppCriteria;
import net.solarnetwork.central.ocpp.dao.ChargePointActionStatusFilter;
import net.solarnetwork.central.ocpp.dao.ChargePointStatusFilter;
import net.solarnetwork.central.ocpp.domain.BasicOcppFilter;
import net.solarnetwork.central.ocpp.domain.CentralAuthorization;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;
import net.solarnetwork.central.ocpp.domain.CentralSystemUser;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.ocpp.domain.UserSettings;
import net.solarnetwork.central.ocpp.util.ChargePointActionStatusSerializer;
import net.solarnetwork.central.ocpp.util.ChargePointStatusSerializer;
import net.solarnetwork.central.reg.config.JsonConfig;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppApiDocs;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppApiExamples;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppAuthorizationInput;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerActionStatusFindParameters;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerActionStatusListResultResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerFindParameters;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerInput;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerSettingsInput;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerStatusFindParameters;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerStatusListResultResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppConnectorInput;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppCredentialFindParameters;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppCredentialFindResultResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppCredentialInput;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppSessionEndInput;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppSessionFindParameters;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppSettingsInput;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.support.OutputSerializationSupportContext;
import net.solarnetwork.central.user.ocpp.biz.UserOcppBiz;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.codec.PropertySerializerRegistrar;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;
import net.solarnetwork.ocpp.domain.ChargeSession;
import tools.jackson.databind.ObjectMapper;

/**
 * Web service API for OCPP management.
 *
 * @author matt
 * @version 3.3
 */
@Profile({ OCPP_V16, OCPP_V201 })
@GlobalExceptionRestController
@RestController("v1OcppController")
@RequestMapping(value = { "/u/sec/ocpp", "/api/v1/sec/user/ocpp" })
// @formatter:off
@Tag(name = "ocpp", description = """
		Methods to manage EV chargers that connect to SolarNetwork with the Open Charge Point Protocol
		(OCPP). SolarNetwork saves their meter readings as datum.

		- A **charger**, also called a charge point, belongs to a node. It has **connectors**, which
		  SolarNetwork adds when the charger sends their status.
		- A **credential** is a username and password for chargers to connect with.
		- An **authorization** allows someone to use the chargers, with an RFID card for example.
		- A **session** is one charge of a vehicle.
		- The **settings** are how datum are saved, for the account and for single chargers.

		To send OCPP messages to a charger, such as to start a session, queue an instruction with the
		`OCPP_v16` topic: see [OCPP instructions](""" + UserApiDocs.OCPP_INSTRUCTIONS_URL + """
		).

		The account needs the `ROLE_OCPP` authority for these methods, which SolarNetwork grants on
		request. Without it, they get a `403` response.""",
		externalDocs = @ExternalDocumentation(description = "OCPP guide",
				url = UserApiDocs.OCPP_GUIDE_URL))
// @formatter:on
public class UserOcppController {

	private final UserOcppBiz userOcppBiz;
	private final ObjectMapper objectMapper;
	private final ObjectMapper cborObjectMapper;
	private final PropertySerializerRegistrar propertySerializerRegistrar;
	private Validator chargePointStatusFilterValidator;
	private Validator chargePointActionStatusFilterValidator;

	/**
	 * Constructor.
	 *
	 * @param userOcppBiz
	 *        the user OCPP service
	 * @param objectMapper
	 *        the object mapper to use for JSON
	 * @param cborObjectMapper
	 *        the mapper to use for CBOR
	 * @param propertySerializerRegistrar
	 *        the registrar to use (may be {@code null}
	 */
	public UserOcppController(UserOcppBiz userOcppBiz,
			@Qualifier(JsonConfig.JSON_STREAMING_MAPPER) ObjectMapper objectMapper,
			@Qualifier(JsonConfig.CBOR_STREAMING_MAPPER) ObjectMapper cborObjectMapper,
			PropertySerializerRegistrar propertySerializerRegistrar) {
		super();
		this.userOcppBiz = requireNonNullArgument(userOcppBiz, "userOcppBiz");
		this.objectMapper = requireNonNullArgument(objectMapper, "objectMapper");
		this.cborObjectMapper = requireNonNullArgument(cborObjectMapper, "cborObjectMapper");
		this.propertySerializerRegistrar = propertySerializerRegistrar;
	}

	/**
	 * Get the {@link UserOcppBiz}.
	 *
	 * @return the service; never {@code null}
	 * @throws UnsupportedOperationException
	 *         if the service is not available
	 */
	private UserOcppBiz userOcppBiz() {
		if ( userOcppBiz == null ) {
			throw new UnsupportedOperationException("OCPP service not available.");
		}
		return userOcppBiz;
	}

	/**
	 * Create a response entity out of a save operation on an entity.
	 *
	 * @param <T>
	 *        the entity type
	 * @param id
	 *        the entity ID that was provided on the request to be saved
	 * @param out
	 *        the entity that was saved and should be returned in the response
	 * @return a response entity, with {@link HttpStatus#CREATED} if the
	 *         {@code in} has a {@code null} primary key or
	 *         {@link HttpStatus#OK} otherwise
	 */
	private <T extends Entity<?>> ResponseEntity<Result<T>> responseForSave(Object id, T out) {
		HttpStatus status = id == null ? HttpStatus.CREATED : HttpStatus.OK;
		return new ResponseEntity<>(success(out), status);
	}

	/**
	 * Get all available charge points for the current user.
	 *
	 * @return the charge points
	 */
	// @formatter:off
	@Operation(operationId = "ocppAuthorizationList",
			summary = "List authorizations",
			description = """
					List the authorizations of the account, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Authorizations list",
					url = UserApiDocs.OCPP_API_URL + "#authorizations-list"))
	@ApiResponse(responseCode = "200", description = "The authorizations.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One authorization",
					value = OcppApiExamples.AUTHORIZATION_LIST)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/authorizations")
	public Result<Collection<CentralAuthorization>> availableAuthorizations() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<CentralAuthorization> list = userOcppBiz().authorizationsForUser(userId);
		return success(list);
	}

	/**
	 * Save an authorization.
	 *
	 * @param input
	 *        the authorization to save
	 * @return the saved authorization
	 */
	// @formatter:off
	@Operation(operationId = "ocppAuthorizationSave",
			summary = "Create or update an authorization",
			description = """
					Create an authorization, or update the one with the `id` given. An update replaces
					the complete authorization, so give all of its values, not only the changed ones. A
					`token` that the account already has gets a `422` response with the code
					`DAO.00101`.
					""" + OcppApiDocs.UNKNOWN_AUTHORIZATION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Authorizations save",
					url = UserApiDocs.OCPP_API_URL + "#authorizations-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "authorization", summary = "An authorization that expires",
							value = OcppApiExamples.AUTHORIZATION_INPUT)))
	@ApiResponse(responseCode = "200", description = "The updated authorization.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = OcppApiExamples.AUTHORIZATION)))
	@ApiResponse(responseCode = "201", description = "The created authorization, with its ID.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = OcppApiExamples.AUTHORIZATION)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.POST, value = "/authorizations")
	public ResponseEntity<Result<CentralAuthorization>> saveAuthorization(
			@Valid @RequestBody OcppAuthorizationInput input) {
		return responseForSave(input.getId(), userOcppBiz().saveAuthorization(input.toEntity()));
	}

	/**
	 * View an authorization.
	 *
	 * @param id
	 *        the ID of the authorization to view
	 * @return the authorization
	 */
	// @formatter:off
	@Operation(operationId = "ocppAuthorizationView",
			summary = "View an authorization",
			description = """
					View an authorization.
					""" + OcppApiDocs.UNKNOWN_AUTHORIZATION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Authorizations view",
					url = UserApiDocs.OCPP_API_URL + "#authorizations-view"))
	@ApiResponse(responseCode = "200", description = "The authorization.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = OcppApiExamples.AUTHORIZATION)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/authorizations/{id}")
	public Result<CentralAuthorization> viewAuthorization(@Parameter(
			description = "The ID of the authorization to view.", example = "4") @PathVariable Long id) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().authorizationForUser(userId, id));
	}

	/**
	 * Delete an authorization.
	 *
	 * @param id
	 *        the ID of the authorization to delete
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "ocppAuthorizationDelete",
			summary = "Delete an authorization",
			description = """
					Delete an authorization.
					""" + OcppApiDocs.NOT_FOUND_NOTE,
			externalDocs = @ExternalDocumentation(description = "Authorizations delete",
					url = UserApiDocs.OCPP_API_URL + "#authorizations-delete"))
	@ApiResponse(responseCode = "200", description = "The authorization was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE, value = "/authorizations/{id}")
	public Result<Void> deleteAuthorization(
			@Parameter(description = "The ID of the authorization to delete.",
					example = "4") @PathVariable Long id) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOcppBiz().deleteUserAuthorization(userId, id);
		return success();
	}

	/**
	 * Get all available charge points for the current user.
	 *
	 * @return the charge points
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerList",
			summary = "List chargers",
			description = """
					List all chargers of the account, sorted by ID. Use `/user/ocpp/chargers/find` to
					list them in pages, or in another order.""",
			externalDocs = @ExternalDocumentation(description = "Chargers list",
					url = UserApiDocs.OCPP_API_URL + "#chargers-list"))
	@ApiResponse(responseCode = "200", description = "The chargers.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One charger",
					value = OcppApiExamples.CHARGER_LIST)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/chargers")
	public Result<Collection<CentralChargePoint>> availableChargePoints() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<CentralChargePoint> list = userOcppBiz().chargePointsForUser(userId);
		return success(list);
	}

	/**
	 * Find available charge points for the current user and an optional filter
	 *
	 * @return the charge points
	 * @since 3.1
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerFind",
			summary = "List chargers in pages",
			description = """
					List the chargers of the account in pages. The `totalResults` are given only with
					`max`.""",
			externalDocs = @ExternalDocumentation(description = "Chargers find",
					url = UserApiDocs.OCPP_API_URL + "#chargers-find"),
			parameters = @Parameter(name = "filter", description = "The list options.",
					schema = @Schema(implementation = OcppChargerFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The chargers.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "page", summary = "One charger",
					value = OcppApiExamples.CHARGER_PAGE)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/chargers/find")
	public Result<FilterResults<CentralChargePoint, Long>> availableChargePoints(
			BasicOcppFilter filter) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().listChargePointsForUser(userId, filter));
	}

	/**
	 * Save a charge point.
	 *
	 * @param input
	 *        the charge point to save
	 * @return the saved charge point
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerSave",
			summary = "Create or update a charger",
			description = """
					Create a charger, or update the one with the `id` given. An update replaces the
					complete charger, so give all of its values, not only the changed ones. An `info.id`
					that the account already has gets a `422` response with the code `DAO.00101`.

					A node that does not belong to the account, or that the security policy of the token
					does not allow, gets a `403` response.
					""" + OcppApiDocs.UNKNOWN_CHARGER_NOTE + OcppApiDocs.CHARGER_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Chargers save",
					url = UserApiDocs.OCPP_API_URL + "#chargers-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "charger", summary = "A charger with two connectors",
							value = OcppApiExamples.CHARGER_INPUT)))
	@ApiResponse(responseCode = "200", description = "The updated charger.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "charger", summary = "A charger",
					value = OcppApiExamples.CHARGER)))
	@ApiResponse(responseCode = "201", description = "The created charger, with its ID.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "charger", summary = "A charger",
					value = OcppApiExamples.CHARGER)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.POST, value = "/chargers")
	public ResponseEntity<Result<CentralChargePoint>> saveChargePoint(
			@Valid @RequestBody OcppChargerInput input) {
		return responseForSave(input.getId(), userOcppBiz().saveChargePoint(input.toEntity()));
	}

	/**
	 * View a specific charge point.
	 *
	 * @param id
	 *        the ID of the charge point to view
	 * @return the system user
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerView",
			summary = "View a charger",
			description = """
					View a charger.
					""" + OcppApiDocs.UNKNOWN_CHARGER_NOTE,
			externalDocs = @ExternalDocumentation(description = "Chargers view",
					url = UserApiDocs.OCPP_API_URL + "#chargers-view"))
	@ApiResponse(responseCode = "200", description = "The charger.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "charger", summary = "A charger",
					value = OcppApiExamples.CHARGER)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/chargers/{id}")
	public Result<CentralChargePoint> viewChargePoint(@Parameter(
			description = "The ID of the charger to view.", example = "2") @PathVariable Long id) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().chargePointForUser(userId, id));
	}

	/**
	 * Delete a specific charge point.
	 *
	 * @param id
	 *        the ID of the charge point to delete
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerDelete",
			summary = "Delete a charger",
			description = """
					Delete a charger, with its connectors, settings, and statuses, and **all of its
					charge sessions**. Datum are kept.
					""" + OcppApiDocs.NOT_FOUND_NOTE + OcppApiDocs.CHARGER_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Chargers delete",
					url = UserApiDocs.OCPP_API_URL + "#chargers-delete"))
	@ApiResponse(responseCode = "200", description = "The charger was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE, value = "/chargers/{id}")
	public Result<Void> deleteChargePoint(@Parameter(description = "The ID of the charger to delete.",
			example = "2") @PathVariable Long id) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOcppBiz().deleteUserChargePoint(userId, id);
		return success();
	}

	/**
	 * Get all available charge point settings for the current user.
	 *
	 * @return the charge point settings
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerSettingsList",
			summary = "List charger settings",
			description = """
					List the settings of all chargers of the account that have their own, sorted by
					charger ID.""",
			externalDocs = @ExternalDocumentation(description = "Charger settings list",
					url = UserApiDocs.OCPP_API_URL + "#charger-settings-list"))
	@ApiResponse(responseCode = "200", description = "The settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Settings of one charger",
					value = OcppApiExamples.CHARGER_SETTINGS_LIST)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/chargers/settings")
	public Result<Collection<ChargePointSettings>> availableChargePointSettings() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<ChargePointSettings> list = userOcppBiz().chargePointSettingsForUser(userId);
		return success(list);
	}

	/**
	 * Save a charge point settings.
	 *
	 * @param input
	 *        the charge point settings to save
	 * @return the saved charge point settings
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerSettingsSave",
			summary = "Save charger settings",
			description = """
					Create or replace the settings of one charger, which it uses in place of those of
					the account.
					""" + OcppApiDocs.UNKNOWN_CHARGER_NOTE + OcppApiDocs.CHARGER_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Charger settings save",
					url = UserApiDocs.OCPP_API_URL + "#charger-settings-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings", summary = "Settings of a charger",
							value = OcppApiExamples.CHARGER_SETTINGS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings of a charger",
					value = OcppApiExamples.CHARGER_SETTINGS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.POST, value = "/chargers/settings")
	public ResponseEntity<Result<ChargePointSettings>> saveChargePointSettings(
			@Valid @RequestBody OcppChargerSettingsInput input) {
		return responseForSave(input.getChargePointId(),
				userOcppBiz().saveChargePointSettings(input.toEntity()));
	}

	/**
	 * View a specific charge point settings.
	 *
	 * @param id
	 *        the ID of the charge point settings to view
	 * @return the settings
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerSettingsView",
			summary = "View charger settings",
			description = """
					View the settings of one charger.
					""" + OcppApiDocs.UNKNOWN_CHARGER_SETTINGS_NOTE,
			externalDocs = @ExternalDocumentation(description = "Charger settings view",
					url = UserApiDocs.OCPP_API_URL + "#charger-settings-view"))
	@ApiResponse(responseCode = "200", description = "The settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings of a charger",
					value = OcppApiExamples.CHARGER_SETTINGS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/chargers/{id}/settings")
	public Result<ChargePointSettings> viewChargePointSettings(
			@Parameter(description = "The ID of the charger to view the settings of.",
					example = "2") @PathVariable Long id) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().chargePointSettingsForUser(userId, id));
	}

	/**
	 * Delete a specific charge point settings.
	 *
	 * @param id
	 *        the ID of the charge point settings to delete
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerSettingsDelete",
			summary = "Delete charger settings",
			description = """
					Delete the settings of one charger, so that it uses those of the account.
					""" + OcppApiDocs.NOT_FOUND_NOTE + OcppApiDocs.CHARGER_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Charger settings delete",
					url = UserApiDocs.OCPP_API_URL + "#charger-settings-delete"))
	@ApiResponse(responseCode = "200", description = "The settings were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE, value = "/chargers/{id}/settings")
	public Result<Void> deleteChargePointSettings(
			@Parameter(description = "The ID of the charger to delete the settings of.",
					example = "2") @PathVariable Long id) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOcppBiz().deleteUserChargePointSettings(userId, id);
		return success();
	}

	/**
	 * Query for charger status.
	 *
	 * @param filter
	 *        the query filter
	 * @param validationResult
	 *        the binding result
	 * @param accept
	 *        the desired content type, or {@code null} to use JSON
	 * @param request
	 *        the request
	 * @param response
	 *        the HTTP response
	 * @throws IOException
	 *         if an IO error occurs
	 * @since 2.1
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerStatusList",
			summary = "List charger statuses",
			description = """
					List when chargers connected to SolarNetwork, or disconnected from it, for chargers
					that match search criteria. This helps to find problems with connections.""",
			externalDocs = @ExternalDocumentation(description = "Charger status list",
					url = UserApiDocs.OCPP_API_URL + "#charger-status-list"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = OcppChargerStatusFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching statuses.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = OcppChargerStatusListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "A connected charger, and one that is not",
							value = OcppApiExamples.CHARGER_STATUS_LIST)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = OcppChargerStatusListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(method = RequestMethod.GET, value = "/chargers/status")
	public void listChargePointStatus(
	// @formatter:off
			final BasicOcppCriteria filter,
			final BindingResult validationResult,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) final @Nullable String accept,
			final WebRequest request,
			final HttpServletResponse response
			// @formatter:on
	) throws IOException {
		if ( chargePointStatusFilterValidator != null ) {
			chargePointStatusFilterValidator.validate(filter, validationResult);
			if ( validationResult.hasErrors() ) {
				throw new ValidationException(validationResult);
			}
		}
		final Long userId = SecurityUtils.getCurrentActorUserId();
		filter.setUserId(userId);
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		streamResults(
				filteredResultsProcessorForType(acceptTypes, response,
						new OutputSerializationSupportContext<>(objectMapper, cborObjectMapper,
								ChargePointStatusSerializer.INSTANCE, propertySerializerRegistrar)),
				request, response, processor -> userOcppBiz().findFilteredChargePointStatus(filter,
						processor, null, null, null));
	}

	/**
	 * Query for charger action status.
	 *
	 * @param filter
	 *        the query filter
	 * @param validationResult
	 *        the binding result
	 * @param accept
	 *        the desired content type, or {@code null} to use JSON
	 * @param request
	 *        the request
	 * @param response
	 *        the HTTP response
	 * @throws IOException
	 *         if an IO error occurs
	 * @since 2.1
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerActionStatusList",
			summary = "List charger action statuses",
			description = """
					List when chargers sent their last OCPP message of each kind, for chargers that
					match search criteria. This helps to see if a charger is active.""",
			externalDocs = @ExternalDocumentation(description = "Charger action status list",
					url = UserApiDocs.OCPP_API_URL + "#charger-action-status-list"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = OcppChargerActionStatusFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching statuses.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = OcppChargerActionStatusListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "A message with meter values",
							value = OcppApiExamples.CHARGER_ACTION_STATUS_LIST)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = OcppChargerActionStatusListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(method = RequestMethod.GET, value = "/chargers/action-status")
	public void listChargePointActionStatus(
	// @formatter:off
			final BasicOcppCriteria filter,
			final BindingResult validationResult,
			@RequestHeader(value = HttpHeaders.ACCEPT, required = false) final @Nullable String accept,
			final WebRequest request,
			final HttpServletResponse response
			// @formatter:on
	) throws IOException {
		if ( chargePointActionStatusFilterValidator != null ) {
			chargePointActionStatusFilterValidator.validate(filter, validationResult);
			if ( validationResult.hasErrors() ) {
				throw new ValidationException(validationResult);
			}
		}
		final Long userId = SecurityUtils.getCurrentActorUserId();
		filter.setUserId(userId);
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		streamResults(filteredResultsProcessorForType(acceptTypes, response,
				new OutputSerializationSupportContext<>(objectMapper, cborObjectMapper,
						ChargePointActionStatusSerializer.INSTANCE, propertySerializerRegistrar)),
				request, response, processor -> userOcppBiz().findFilteredChargePointActionStatus(filter,
						processor, null, null, null));
	}

	/**
	 * Get all available connectors for the current user.
	 *
	 * @return the connectors
	 */
	// @formatter:off
	@Operation(operationId = "ocppConnectorList",
			summary = "List connectors",
			description = """
					List the connectors of all chargers of the account, sorted by charger, EVSE, and
					connector ID.""",
			externalDocs = @ExternalDocumentation(description = "Connectors list",
					url = UserApiDocs.OCPP_API_URL + "#connectors-list"))
	@ApiResponse(responseCode = "200", description = "The connectors.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One connector",
					value = OcppApiExamples.CONNECTOR_LIST)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/connectors")
	public Result<Collection<CentralChargePointConnector>> availableConnectors() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<CentralChargePointConnector> list = userOcppBiz()
				.chargePointConnectorsForUser(userId);
		return success(list);
	}

	/**
	 * Save a connector.
	 *
	 * @param input
	 *        the connector to save
	 * @return the saved connector
	 */
	// @formatter:off
	@Operation(operationId = "ocppConnectorSave",
			summary = "Create or update a connector",
			description = """
					Create a connector of a charger, or update the one with the same `chargePointId`,
					`evseId`, and `connectorId`.

					There is generally no need for this: SolarNetwork creates and updates the connectors
					with the statuses that a charger sends.

					""" + OcppApiDocs.UNKNOWN_CHARGER_NOTE + OcppApiDocs.CHARGER_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Connectors save",
					url = UserApiDocs.OCPP_API_URL + "#connectors-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "connector", summary = "An available connector",
							value = OcppApiExamples.CONNECTOR_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved connector.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "connector", summary = "A connector",
					value = OcppApiExamples.CONNECTOR)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.POST, value = "/connectors")
	public ResponseEntity<Result<CentralChargePointConnector>> saveConnector(
			@Valid @RequestBody OcppConnectorInput input) {
		final CentralChargePointConnector connector = input.toEntity();
		return responseForSave(connector.getId(), userOcppBiz().saveChargePointConnector(connector));
	}

	/**
	 * View a specific connector.
	 *
	 * @param chargePointId
	 *        the charge point ID
	 * @return the connectors
	 * @since 3.1
	 */
	// @formatter:off
	@Operation(operationId = "ocppChargerConnectorList",
			summary = "List connectors of a charger",
			description = """
					List the connectors of one charger, sorted by EVSE and connector ID. The list is
					empty if the charger does not exist, or belongs to another account.""",
			externalDocs = @ExternalDocumentation(description = "Connectors list for Charge Point",
					url = UserApiDocs.OCPP_API_URL + "#connectors-list-for-charge-point"))
	@ApiResponse(responseCode = "200", description = "The connectors.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One connector",
					value = OcppApiExamples.CONNECTOR_LIST)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/connectors/{chargePointId}")
	public Result<Collection<CentralChargePointConnector>> viewConnectorsForCharger(

			@Parameter(description = "The ID of the charger.",
					example = "2") @PathVariable long chargePointId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().chargePointConnectorsForUser(userId, chargePointId));
	}

	/**
	 * View a specific connector.
	 *
	 * @param chargePointId
	 *        the charge point ID
	 * @param connectorId
	 *        the ID of the connector to view
	 * @return the connector
	 */
	// @formatter:off
	@Operation(operationId = "ocppConnectorView",
			summary = "View a connector",
			description = """
					View the connector of a charger that has `0` as its `evseId`, as with OCPP 1.6.
					""" + OcppApiDocs.UNKNOWN_CONNECTOR_NOTE,
			externalDocs = @ExternalDocumentation(description = "Connectors view",
					url = UserApiDocs.OCPP_API_URL + "#connectors-view"))
	@ApiResponse(responseCode = "200", description = "The connector.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "connector", summary = "A connector",
					value = OcppApiExamples.CONNECTOR)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/connectors/{chargePointId}/{connectorId}")
	public Result<CentralChargePointConnector> viewConnector(
			@Parameter(description = "The ID of the charger.",
					example = "2") @PathVariable long chargePointId,

			@Parameter(description = "The number of the connector.",
					example = "1") @PathVariable int connectorId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().chargePointConnectorForUser(userId,
				new ChargePointConnectorKey(chargePointId, connectorId)));
	}

	/**
	 * Delete a specific connector.
	 *
	 * @param chargePointId
	 *        the ID of the charge point
	 * @param connectorId
	 *        the connector ID to delete
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "ocppConnectorDelete",
			summary = "Delete a connector",
			description = """
					Delete the connector of a charger that has `0` as its `evseId`, as with OCPP 1.6.
					""" + OcppApiDocs.NOT_FOUND_NOTE + OcppApiDocs.CHARGER_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Connectors delete",
					url = UserApiDocs.OCPP_API_URL + "#connectors-delete"))
	@ApiResponse(responseCode = "200", description = "The connector was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE, value = "/connectors/{chargePointId}/{connectorId}")
	public Result<Void> deleteConnector(
			@Parameter(description = "The ID of the charger.",
					example = "2") @PathVariable long chargePointId,

			@Parameter(description = "The number of the connector.",
					example = "1") @PathVariable int connectorId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOcppBiz().deleteUserChargePointConnector(userId,
				new ChargePointConnectorKey(chargePointId, connectorId));
		return success();
	}

	/**
	 * View a specific connector.
	 *
	 * @param chargePointId
	 *        the charge point ID
	 * @param evseId
	 *        the EVSE ID
	 * @param connectorId
	 *        the ID of the connector to view
	 * @return the system user
	 * @since 2.4
	 */
	// @formatter:off
	@Operation(operationId = "ocppEvseConnectorView",
			summary = "View a connector of an EVSE",
			description = """
					View a connector of one EVSE of a charger, for OCPP 2.
					""" + OcppApiDocs.UNKNOWN_CONNECTOR_NOTE,
			externalDocs = @ExternalDocumentation(description = "Connectors view OCPP 2",
					url = UserApiDocs.OCPP_API_URL + "#connectors-view-ocpp-2"))
	@ApiResponse(responseCode = "200", description = "The connector.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "connector", summary = "A connector",
					value = OcppApiExamples.CONNECTOR)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET,
			value = "/connectors/{chargePointId}/{evseId}/{connectorId}")
	public Result<CentralChargePointConnector> viewConnector(
			@Parameter(description = "The ID of the charger.",
					example = "2") @PathVariable long chargePointId,

			@Parameter(description = "The ID of the EVSE.", example = "1") @PathVariable int evseId,
			@Parameter(description = "The number of the connector.",
					example = "1") @PathVariable int connectorId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().chargePointConnectorForUser(userId,
				new ChargePointConnectorKey(chargePointId, evseId, connectorId)));
	}

	/**
	 * Delete a specific connector.
	 *
	 * @param chargePointId
	 *        the ID of the charge point
	 * @param evseId
	 *        the EVSE ID
	 * @param connectorId
	 *        the connector ID to delete
	 * @return the result
	 * @since 2.4
	 */
	// @formatter:off
	@Operation(operationId = "ocppEvseConnectorDelete",
			summary = "Delete a connector of an EVSE",
			description = """
					Delete a connector of one EVSE of a charger, for OCPP 2.
					""" + OcppApiDocs.NOT_FOUND_NOTE + OcppApiDocs.CHARGER_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Connectors delete OCPP 2",
					url = UserApiDocs.OCPP_API_URL + "#connectors-delete-ocpp-2"))
	@ApiResponse(responseCode = "200", description = "The connector was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE,
			value = "/connectors/{chargePointId}/{evseId}/{connectorId}")
	public Result<Void> deleteConnector(
			@Parameter(description = "The ID of the charger.",
					example = "2") @PathVariable long chargePointId,
			@Parameter(description = "The ID of the EVSE.", example = "1") @PathVariable int evseId,

			@Parameter(description = "The number of the connector.",
					example = "1") @PathVariable int connectorId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOcppBiz().deleteUserChargePointConnector(userId,
				new ChargePointConnectorKey(chargePointId, evseId, connectorId));
		return success();
	}

	/**
	 * Get all available OCPP system users for the current user.
	 *
	 * @return the system users
	 */
	// @formatter:off
	@Operation(operationId = "ocppCredentialList",
			summary = "List credentials",
			description = """
					List the credentials of the account, sorted by ID. The passwords are never given.

					With a `username`, view the credentials with that username: the response has those
					credentials alone, not a list.
					""" + OcppApiDocs.UNKNOWN_CREDENTIAL_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credentials list",
					url = UserApiDocs.OCPP_API_URL + "#credentials-list"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = OcppCredentialFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The credentials, or those with the `username`.",
			content = @Content(schema = @Schema(implementation = OcppCredentialFindResultResponse.class),
					examples = {
							@ExampleObject(name = "list", summary = "One set of credentials",
									value = OcppApiExamples.CREDENTIAL_LIST),
							@ExampleObject(name = "credentials", summary = "With a username given",
									value = OcppApiExamples.CREDENTIAL) }))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/credentials", params = "!username")
	public Result<Collection<CentralSystemUser>> availableSystemUsers() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<CentralSystemUser> list = userOcppBiz().systemUsersForUser(userId);
		return success(list);
	}

	/**
	 * View a system user by its username.
	 *
	 * @param username
	 *        the username of the system user to view
	 * @return the system user
	 */
	@Operation(hidden = true)

	@RequestMapping(method = RequestMethod.GET, value = "/credentials", params = "username")
	public Result<CentralSystemUser> viewSystemUser(@RequestParam("username") String username) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().systemUserForUser(userId, username));
	}

	/**
	 * Save a system user.
	 *
	 * @param input
	 *        the system user to save
	 * @return the saved system user
	 */
	// @formatter:off
	@Operation(operationId = "ocppCredentialSave",
			summary = "Create or update credentials",
			description = """
					Create credentials, or update those with the `id` given. An update replaces the
					complete credentials, so give all of its values, not only the changed ones. Only a
					`password` that is left out is kept. A `username` that any account already has gets
					a `422` response with the code `DAO.00101`.

					SolarNetwork saves only a hash of the password, so it can not be given again later.
					""" + OcppApiDocs.UNKNOWN_CREDENTIAL_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credentials save",
					url = UserApiDocs.OCPP_API_URL + "#credentials-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "credentials", summary = "Generate a password",
							value = OcppApiExamples.CREDENTIAL_INPUT)))
	@ApiResponse(responseCode = "200", description = "The updated credentials.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "credentials", summary = "Credentials",
					value = OcppApiExamples.CREDENTIAL)))
	@ApiResponse(responseCode = "201", description = "The created credentials, with their ID, and the password if it was generated.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "created", summary = "With a generated password",
					value = OcppApiExamples.CREDENTIAL_CREATED)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.POST, value = "/credentials")
	public ResponseEntity<Result<CentralSystemUser>> saveSystemUser(
			@Valid @RequestBody OcppCredentialInput input) {
		return responseForSave(input.getId(), userOcppBiz().saveSystemUser(input.toEntity()));
	}

	/**
	 * View a specific credential.
	 *
	 * @param id
	 *        the ID of the system user to view
	 * @return the system user
	 */
	// @formatter:off
	@Operation(operationId = "ocppCredentialView",
			summary = "View credentials",
			description = """
					View credentials. The password is never given.
					""" + OcppApiDocs.UNKNOWN_CREDENTIAL_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credentials view",
					url = UserApiDocs.OCPP_API_URL + "#credentials-view"))
	@ApiResponse(responseCode = "200", description = "The credentials.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "credentials", summary = "Credentials",
					value = OcppApiExamples.CREDENTIAL)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/credentials/{id}")
	public Result<CentralSystemUser> viewSystemUser(@Parameter(
			description = "The ID of the credentials to view.", example = "8") @PathVariable Long id) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().systemUserForUser(userId, id));
	}

	/**
	 * Delete a specific credential.
	 *
	 * @param id
	 *        the ID of the system user to delete
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "ocppCredentialDelete",
			summary = "Delete credentials",
			description = """
					Delete credentials.
					""" + OcppApiDocs.NOT_FOUND_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credentials delete",
					url = UserApiDocs.OCPP_API_URL + "#credentials-delete"))
	@ApiResponse(responseCode = "200", description = "The credentials were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE, value = "/credentials/{id}")
	public Result<Void> deleteSystemUser(@Parameter(description = "The ID of the credentials to delete.",
			example = "8") @PathVariable Long id) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOcppBiz().deleteUserSystemUser(userId, id);
		return success();
	}

	/**
	 * Save user settings.
	 *
	 * @param input
	 *        the settings to save
	 * @return the saved settings
	 */
	// @formatter:off
	@Operation(operationId = "ocppSettingsSave",
			summary = "Save account settings",
			description = """
					Create or replace the OCPP settings of the account, for all chargers without
					settings of their own.""",
			externalDocs = @ExternalDocumentation(description = "Settings save",
					url = UserApiDocs.OCPP_API_URL + "#settings-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings", summary = "Account settings",
							value = OcppApiExamples.SETTINGS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Account settings",
					value = OcppApiExamples.SETTINGS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.POST, value = "/settings")
	public ResponseEntity<Result<UserSettings>> saveSettings(
			@Valid @RequestBody OcppSettingsInput input) {
		return responseForSave(input.getUserId(), userOcppBiz().saveSettings(input.toEntity()));
	}

	/**
	 * View the user settings.
	 *
	 * @return the user settings
	 */
	// @formatter:off
	@Operation(operationId = "ocppSettingsView",
			summary = "View account settings",
			description = """
					View the OCPP settings of the account. The response has no `data` if the account has
					none.""",
			externalDocs = @ExternalDocumentation(description = "Settings view",
					url = UserApiDocs.OCPP_API_URL + "#settings-view"))
	@ApiResponse(responseCode = "200", description = "The settings.", useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "settings", summary = "Account settings",
					value = OcppApiExamples.SETTINGS),
					@ExampleObject(name = "none", summary = "No settings",
							value = OcppApiExamples.SETTINGS_NONE) }))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/settings")
	public Result<UserSettings> viewSettings() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().settingsForUser(userId));
	}

	/**
	 * Delete the user settings.
	 *
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "ocppSettingsDelete",
			summary = "Delete account settings",
			description = """
					Delete the OCPP settings of the account. New ones get another `hid`.
					""" + OcppApiDocs.NOT_FOUND_NOTE,
			externalDocs = @ExternalDocumentation(description = "Settings delete",
					url = UserApiDocs.OCPP_API_URL + "#settings-delete"))
	@ApiResponse(responseCode = "200", description = "The settings were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE, value = "/settings")
	public Result<Void> deleteSettings() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOcppBiz().deleteUserSettings(userId);
		return success();
	}

	/**
	 * Find filtered charge sessions.
	 *
	 * @param filter
	 *        the filter
	 * @return the charge sessions
	 * @since 2.2
	 */
	// @formatter:off
	@Operation(operationId = "ocppSessionList",
			summary = "List charge sessions",
			description = """
					List the charge sessions of the account that match search criteria. All of them are
					given without `max`, so use a date range or `max` for an account with many sessions.
					The number of all matching sessions is not given: a page with fewer than `max`
					sessions is the last one.""",
			externalDocs = @ExternalDocumentation(description = "Sessions list",
					url = UserApiDocs.OCPP_API_URL + "#sessions-list"),
			parameters = @Parameter(name = "filter", description = "The search criteria.",
					schema = @Schema(implementation = OcppSessionFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching sessions.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "page", summary = "One session",
					value = OcppApiExamples.SESSION_PAGE)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/sessions")
	public Result<FilterResults<ChargeSession, UUID>> findFilteredChargeSessions(
			BasicOcppCriteria filter) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		filter.setUserId(userId);
		return success(userOcppBiz().findFilteredChargeSessions(filter));
	}

	/**
	 * End a charge session.
	 *
	 * @param input
	 *        the session to end, with the reason and optional authorization ID
	 * @return {@literal true} if the session is ended, {@literal false} if it
	 *         was already ended or does not exist
	 * @since 2.2
	 */
	// @formatter:off
	@Operation(operationId = "ocppSessionEnd",
			summary = "End a charge session",
			description = """
					Save the end of a charge session, with the current date. This does **not** stop the
					charger: send it an OCPP message for that.""",
			externalDocs = @ExternalDocumentation(description = "Sessions end",
					url = UserApiDocs.OCPP_API_URL + "#sessions-end"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = OcppSessionEndInput.class),
					examples = @ExampleObject(name = "session", summary = "A session that was ended remotely",
							value = OcppApiExamples.SESSION_END_INPUT)))
	@ApiResponse(responseCode = "200", description = "`true` if the session was ended, or `false` if it had already ended, or does not exist.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "ended", summary = "The session was ended",
					value = OcppApiExamples.SESSION_ENDED)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.POST, value = "/sessions/end")
	public Result<Boolean> endChargeSession(@Parameter(hidden = true) @Valid OcppSessionEndInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOcppBiz().endChargeSession(userId, nonnull(input.getId(), "id"),
				nonnull(input.getEndReason(), "endReason"), input.getEndAuthId()));
	}

	/**
	 * View a specific charge session.
	 *
	 * @param sessionId
	 *        the ID of the charge session to view
	 * @return the session
	 */
	// @formatter:off
	@Operation(operationId = "ocppSessionView",
			summary = "View a charge session",
			description = """
					View a charge session.
					""" + OcppApiDocs.UNKNOWN_SESSION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Sessions view",
					url = UserApiDocs.OCPP_API_URL + "#sessions-view"))
	@ApiResponse(responseCode = "200", description = "The session.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "session", summary = "An ended session",
					value = OcppApiExamples.SESSION)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/sessions/{sessionId}")
	public Result<ChargeSession> viewSession(@Parameter(description = "The ID of the session to view.",
			example = "4372ced0-5555-4444-3333-fabe454cf141") @PathVariable UUID sessionId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(
				requireNonNullObject(userOcppBiz().chargeSessionForUser(userId, sessionId), sessionId));
	}

	/**
	 * Get all incomplete charge sessions for the current user and charge point.
	 *
	 * @param chargePointId
	 *        the charge point ID
	 * @return the charge points
	 */
	// @formatter:off
	@Operation(operationId = "ocppIncompleteSessionList",
			summary = "List charge sessions of a charger that have not ended",
			description = """
					List the charge sessions of one charger that have not ended, sorted by EVSE and
					connector ID, then start date. The list is empty if the charger does not exist, or
					belongs to another account.""",
			externalDocs = @ExternalDocumentation(description = "Sessions list incomplete for charger",
					url = UserApiDocs.OCPP_API_URL + "#sessions-list-incomplete-for-charger"))
	@ApiResponse(responseCode = "200", description = "The sessions.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One session",
					value = OcppApiExamples.SESSION_INCOMPLETE_LIST)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/sessions/incomplete/{chargePointId}")
	public Result<Collection<ChargeSession>> incompleteSessionsForChargePoint(

			@Parameter(description = "The ID of the charger.",
					example = "2") @PathVariable long chargePointId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<ChargeSession> list = userOcppBiz().incompleteChargeSessionsForChargePoint(userId,
				chargePointId);
		return success(list);
	}

	/**
	 * Get the charge point status filter validator to use.
	 *
	 * @return the validator
	 */
	public Validator getChargePointStatusFilterValidator() {
		return chargePointStatusFilterValidator;
	}

	/**
	 * Set the charge point status filter validator to use.
	 *
	 * @param validator
	 *        the validator to set
	 * @throws IllegalArgumentException
	 *         if {@code validator} does not support the
	 *         {@link ChargePointStatusFilter} class
	 */
	@Autowired
	@Qualifier(CHARGE_POINT_STATUS_FILTER)
	public void setChargePointStatusFilterValidator(Validator validator) {
		if ( validator != null && !validator.supports(ChargePointStatusFilter.class) ) {
			throw new IllegalArgumentException(
					"The Validator must support the ChargePointStatusFilter class.");
		}
		this.chargePointStatusFilterValidator = validator;
	}

	/**
	 * Get the charge point action status filter validator to use.
	 *
	 * @return the validator
	 */
	public Validator getChargePointActionStatusFilterValidator() {
		return chargePointActionStatusFilterValidator;
	}

	/**
	 * Set the charge point action status filter validator to use.
	 *
	 * @param validator
	 *        the validator to set
	 * @throws IllegalArgumentException
	 *         if {@code validator} does not support the
	 *         {@link ChargePointStatusFilter} class
	 */
	@Autowired
	@Qualifier(CHARGE_POINT_ACTION_STATUS_FILTER)
	public void setChargePointActionStatusFilterValidator(Validator validator) {
		if ( validator != null && !validator.supports(ChargePointActionStatusFilter.class) ) {
			throw new IllegalArgumentException(
					"The Validator must support the ChargePointActionStatusFilter class.");
		}
		this.chargePointActionStatusFilterValidator = validator;
	}

}
