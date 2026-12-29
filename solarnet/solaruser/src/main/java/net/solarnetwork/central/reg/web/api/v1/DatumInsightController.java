/* ==================================================================
 * DatumInsightController.java - 13/07/2018 11:07:43 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.datum.biz.AuditDatumBiz;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.domain.AuditDatumRollup;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.reg.web.domain.DatumInsightOverallStatistics;
import net.solarnetwork.central.reg.web.domain.datum.DatumApiExamples;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.biz.UserBiz;
import net.solarnetwork.central.user.domain.User;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.SimpleSortDescriptor;
import net.solarnetwork.domain.SortDescriptor;

/**
 * Web service API for datum insight.
 *
 * @author matt
 * @version 2.2
 * @since 1.30
 */
@GlobalExceptionRestController
@RestController("v1DatumInsightController")
@RequestMapping(value = { "/u/sec/data-insight", "/api/v1/sec/user/data-insight" })
// @formatter:off
@Tag(name = "datum-insight", description = """
		Methods to see how much datum an account has, and how much it posts and queries.""")
// @formatter:on
public class DatumInsightController {

	private final AuditDatumBiz auditDatumBiz;
	private final UserBiz userBiz;

	/**
	 * Constructor.
	 *
	 * @param auditDatumBiz
	 *        the audit datum biz to use
	 * @param userBiz
	 *        the user biz to ues
	 */
	@Autowired
	public DatumInsightController(AuditDatumBiz auditDatumBiz, UserBiz userBiz) {
		super();
		this.auditDatumBiz = auditDatumBiz;
		this.userBiz = userBiz;
	}

	/**
	 * Get the overall statistics of the active user's datum.
	 *
	 * @return the statistics
	 */
	// @formatter:off
	@Operation(operationId = "datumInsightOverall",
			summary = "View datum statistics",
			description = """
					View the number of datum stored for each node and source of the account, and their activity
					in the last 30 days: today and the 29 days before it, in the time zone of the account. The
					numbers are approximate, as SolarNetwork counts datum some time after they are stored or
					deleted.

					The nodes and sources are limited to those that the security policy of the token allows.""",
			externalDocs = @ExternalDocumentation(description = "SolarNet aggregation",
					url = ApiDocs.AGGREGATION_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The statistics.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "statistics", summary = "Statistics",
					value = DatumApiExamples.INSIGHT_STATISTICS)))
	// @formatter:on
	@ResponseBody
	@RequestMapping(value = "/overall", method = RequestMethod.GET)
	public Result<DatumInsightOverallStatistics> overallStatistics() {
		Long userId = SecurityUtils.getCurrentActorUserId();
		User user = userBiz.getUser(userId);
		ZoneId userTimeZone = user.timeZone();

		// get last 30 days of audit data
		ZonedDateTime today = ZonedDateTime.now(userTimeZone).truncatedTo(ChronoUnit.DAYS);
		ZonedDateTime tomorrow = today.plusDays(1);
		ZonedDateTime thirtyDaysAgo = tomorrow.minusDays(30);
		BasicDatumCriteria filter = new BasicDatumCriteria();
		filter.setUserId(userId);
		filter.setStartDate(thirtyDaysAgo.toInstant());
		filter.setEndDate(tomorrow.toInstant());

		List<SortDescriptor> sorts = Arrays.asList(new SimpleSortDescriptor("created", true),
				new SimpleSortDescriptor("node"), new SimpleSortDescriptor("source"));
		filter.setSorts(sorts);
		FilterResults<AuditDatumRollup, DatumPK> last30days = auditDatumBiz
				.findAuditDatumFiltered(filter);

		// accumulative most recent
		filter.setMostRecent(true);
		filter.setStartDate(null);
		filter.setEndDate(null);
		FilterResults<AuditDatumRollup, DatumPK> accumulative = auditDatumBiz
				.findAccumulativeAuditDatumFiltered(filter);

		DatumInsightOverallStatistics result = new DatumInsightOverallStatistics(last30days,
				accumulative);

		return success(result);
	}
}
