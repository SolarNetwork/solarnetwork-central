/* ==================================================================
 * UserEventController.java - 6/08/2022 9:12:41 am
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.web.WebUtils.throwUnlessCommitted;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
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
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.biz.UserEventBiz;
import net.solarnetwork.central.common.config.SolarNetCommonConfiguration;
import net.solarnetwork.central.common.dao.BasicUserEventFilter;
import net.solarnetwork.central.common.dao.UserEventFilter;
import net.solarnetwork.central.domain.UserEvent;
import net.solarnetwork.central.reg.config.JsonConfig;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.event.UserEventApiExamples;
import net.solarnetwork.central.reg.web.domain.event.UserEventFindParameters;
import net.solarnetwork.central.reg.web.domain.event.UserEventListResultResponse;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.support.OutputSerializationSupportContext;
import net.solarnetwork.central.support.UserEventSerializer;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.codec.PropertySerializerRegistrar;
import net.solarnetwork.dao.FilteredResultsProcessor;
import tools.jackson.databind.ObjectMapper;

/**
 * Web service API for user event management.
 *
 * @author matt
 * @version 2.2
 */
@GlobalExceptionRestController
@RestController("v1UserEventsController")
@RequestMapping(value = { "/api/v1/sec/user/events" })
// @formatter:off
@Tag(name = "user-event", description = """
		Methods to list the events that SolarNetwork records for an account, such as messages from EV
		chargers, datum imports, and the work of cloud integrations.""",
		externalDocs = @ExternalDocumentation(description = "User application events",
				url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#user-application-event"))
// @formatter:on
public class UserEventController {

	private final ObjectMapper objectMapper;
	private final ObjectMapper cborObjectMapper;
	private final PropertySerializerRegistrar propertySerializerRegistrar;
	private final UserEventBiz userEventBiz;
	private Validator filterValidator;

	/**
	 * Constructor.
	 *
	 * @param userEventBiz
	 *        the UserEventBiz to use
	 * @param objectMapper
	 *        the object mapper to use for JSON
	 * @param cborObjectMapper
	 *        the mapper to use for CBOR
	 * @param propertySerializerRegistrar
	 *        the registrar to use (may be {@code null}
	 */
	@Autowired
	public UserEventController(UserEventBiz userEventBiz,
			@Qualifier(JsonConfig.JSON_STREAMING_MAPPER) ObjectMapper objectMapper,
			@Qualifier(JsonConfig.CBOR_STREAMING_MAPPER) ObjectMapper cborObjectMapper,
			PropertySerializerRegistrar propertySerializerRegistrar) {
		super();
		this.userEventBiz = requireNonNullArgument(userEventBiz, "userEventBiz");
		this.objectMapper = requireNonNullArgument(objectMapper, "objectMapper");
		this.cborObjectMapper = requireNonNullArgument(cborObjectMapper, "cborObjectMapper");
		this.propertySerializerRegistrar = propertySerializerRegistrar;
	}

	/**
	 * Query for a listing of user events.
	 *
	 * @param cmd
	 *        the query criteria
	 * @param accept
	 *        the HTTP accept header value, or {@code null} to use JSON
	 * @param request
	 *        the request
	 * @param response
	 *        the HTTP response
	 */
	// @formatter:off
	@Operation(operationId = "userEventList",
			summary = "List events",
			description = """
					List the events of the account that match search criteria, in order of their creation. The
					start and end dates are required, or the response is a `422`. An event must match all the
					criteria given.

					Use `max` and `offset` to get the events in pages. The response does not have the total
					number of events: a page with fewer than `max` events is the last one.

					A token whose security policy has any restriction gets a `403` response, as a policy cannot
					be applied to the data of events. Events are kept for at least one year.""",
			externalDocs = @ExternalDocumentation(description = "User app event list",
					url = UserApiDocs.USER_API_URL + "#user-app-event-list"),
			parameters = @Parameter(name = "cmd", description = "The search criteria.",
					schema = @Schema(implementation = UserEventFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching events.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = UserEventListResultResponse.class),
					examples = {
							@ExampleObject(name = "list", summary = "Events",
									value = UserEventApiExamples.LIST),
							@ExampleObject(name = "none", summary = "No matching events",
									value = UserEventApiExamples.EMPTY_LIST) }),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = UserEventListResultResponse.class)) })
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "", method = RequestMethod.GET)
	public void listUserEvents(
	// @formatter:off
			final BasicUserEventFilter cmd,
			final @RequestHeader(value = HttpHeaders.ACCEPT, required = false) @Nullable String accept,
			final WebRequest request,
			final HttpServletResponse response,
			final BindingResult validationResult
			// @formatter:on
	) throws IOException {
		if ( filterValidator != null ) {
			filterValidator.validate(cmd, validationResult);
			if ( validationResult.hasErrors() ) {
				throw new ValidationException(validationResult);
			}
		}
		cmd.setUserId(SecurityUtils.getCurrentActorUserId()); // force to actor
		final List<MediaType> acceptTypes = MediaType.parseMediaTypes(accept);
		try (FilteredResultsProcessor<UserEvent> processor = WebUtils.filteredResultsProcessorForType(
				acceptTypes, response, new OutputSerializationSupportContext<>(objectMapper,
						cborObjectMapper, UserEventSerializer.INSTANCE, propertySerializerRegistrar))) {
			userEventBiz.findFilteredUserEvents(cmd, processor);
		} catch ( RuntimeException e ) {
			throwUnlessCommitted(e, request, response);
		}
	}

	/**
	 * Get the filter validator to use.
	 *
	 * @return the validator
	 */
	public Validator getFilterValidator() {
		return filterValidator;
	}

	/**
	 * Set the filter validator to use.
	 *
	 * @param filterValidator
	 *        the validator to set
	 * @throws IllegalArgumentException
	 *         if {@code validator} does not support the {@link UserEventFilter}
	 *         class
	 */
	@Autowired
	@Qualifier(SolarNetCommonConfiguration.USER_EVENTS)
	public void setFilterValidator(Validator filterValidator) {
		if ( filterValidator != null && !filterValidator.supports(UserEventFilter.class) ) {
			throw new IllegalArgumentException("The Validator must support the UserEventFilter class.");
		}
		this.filterValidator = filterValidator;
	}

}
