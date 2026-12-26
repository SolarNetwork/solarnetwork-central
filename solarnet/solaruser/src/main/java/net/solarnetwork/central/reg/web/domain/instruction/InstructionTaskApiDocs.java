/* ==================================================================
 * InstructionTaskApiDocs.java - 25/12/2026 11:20:15 am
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

package net.solarnetwork.central.reg.web.domain.instruction;

import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * Instruction task API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class InstructionTaskApiDocs {

	private InstructionTaskApiDocs() {
		// not available
	}

	/** A Markdown link to the claimable job state documentation. */
	public static final String STATE_LINK = "[task state](" + UserApiDocs.ENUMERATED_TYPES_URL
			+ "#claimable-job-state-type)";

	/** The task name description, in Markdown. */
	public static final String NAME = "A name for the task.";

	/** The node ID description, in Markdown. */
	public static final String NODE_ID = "The ID of the node to give the instructions to.";

	/** The topic description, in Markdown. */
	public static final String TOPIC = "The topic of the instructions: see "
			+ InstructionApiDocs.TOPICS_LINK + ".";

	/** The schedule description, in Markdown. */
	public static final String SCHEDULE = """
			When to execute the task: either a cron expression, in the UTC time zone, or a number of
			seconds between each time, `1` or more. The fields of a cron expression are second, minute,
			hour, day of month, month, and day of week, so `0 0 8 * * *` is 8 AM every day. It must be
			for dates that occur, so not for 30 February.""";

	/** The new state description, in Markdown. */
	public static final String NEW_STATE = "The " + STATE_LINK + """
			: `Queued` to execute the task when it is due, or `Completed` to stop it. The keys `q` and
			`c` can be used for these as well.""";

	/** The execution date description, in Markdown. */
	public static final String EXECUTE_AT = """
			The date to execute the task next, in `yyyy-MM-dd HH:mm:ss'Z'` form in the UTC time zone, as
			an ISO 8601 date with a time zone, or as a number of milliseconds since the epoch. After that,
			the task is executed on its `schedule`.""";

	/** The enabled description, in Markdown. */
	public static final String ENABLED = "`true` if the task can be executed.";

	/** The service properties description, in Markdown. */
	public static final String SERVICE_PROPERTIES = "What to put in the instructions.";

	/** The task ID description, to follow a verb, in Markdown. */
	public static final String TASK_ID_EXAMPLE = "15";

	/** A note on unknown tasks, in Markdown. */
	public static final String UNKNOWN_NOTE = """
			A task that does not exist, or belongs to another account, gets a `403` response.""";

}
