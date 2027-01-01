/* ==================================================================
 * GroupCapacityComplianceErrorController.java - 1/01/2027 11:00:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.fp.v20.web;

import static net.solarnetwork.central.oscp.web.OscpWebUtils.CORRELATION_ID_HEADER;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.FLEXIBILITY_PROVIDER_V20_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.GROUP_CAPACITY_COMPLIANCE_ERROR_URL_PATH;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import java.security.Principal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import net.solarnetwork.central.oscp.domain.AuthRoleInfo;
import net.solarnetwork.central.oscp.domain.TimeBlockAmount;
import net.solarnetwork.central.oscp.fp.biz.FlexibilityProviderBiz;
import net.solarnetwork.central.oscp.security.OscpSecurityUtils;
import oscp.v20.GroupCapacityComplianceError;

/**
 * Group Capacity Compliance Error web API.
 *
 * <p>
 * This is used to forward this message from Capacity Optimizer systems to the
 * associated Capacity Provider system.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@RestController("GroupCapacityComplianceErrorControllerV20")
@RequestMapping(GroupCapacityComplianceErrorController.URL_PATH)
public class GroupCapacityComplianceErrorController {

	/** The base URL path to this controller. */
	public static final String URL_PATH = FLEXIBILITY_PROVIDER_V20_URL_PATH
			+ GROUP_CAPACITY_COMPLIANCE_ERROR_URL_PATH;

	private final FlexibilityProviderBiz flexibilityProviderBiz;

	/**
	 * Constructor.
	 *
	 * @param flexibilityProviderBiz
	 *        the flexibility provider service
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public GroupCapacityComplianceErrorController(FlexibilityProviderBiz flexibilityProviderBiz) {
		super();
		this.flexibilityProviderBiz = requireNonNullArgument(flexibilityProviderBiz,
				"flexibilityProviderBiz");
	}

	/**
	 * Report a group capacity compliance error.
	 *
	 * @param input
	 *        the compliance error
	 * @param principal
	 *        the authenticated actor
	 * @param correlationId
	 *        the OSCP request ID of the forecast that the error is about
	 * @return the response
	 */
	@PostMapping(consumes = APPLICATION_JSON_VALUE)
	public ResponseEntity<Void> groupCapacityComplianceError(
			@Valid @RequestBody GroupCapacityComplianceError input, Principal principal,
			@RequestHeader(CORRELATION_ID_HEADER) String correlationId) {
		final List<TimeBlockAmount> blocks = (input.getForecastedBlocks() != null ? input
				.getForecastedBlocks().stream().map(TimeBlockAmount::forOscp20ForecastValue).toList()
				: null);

		AuthRoleInfo actor = OscpSecurityUtils.authRoleInfoForPrincipal(principal);

		flexibilityProviderBiz.groupCapacityComplianceError(actor, correlationId, input.getMessage(),
				blocks);

		return ResponseEntity.noContent().build();
	}

}
