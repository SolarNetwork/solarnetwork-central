/* ==================================================================
 * SchedulerUtils.java - Jun 30, 2011 3:30:05 PM
 *
 * Copyright 2011 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.scheduler;

import java.security.SecureRandom;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.Trigger;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.scheduling.support.PeriodicTrigger;
import org.springframework.scheduling.support.SimpleTriggerContext;
import com.cronutils.descriptor.CronDescriptor;
import com.cronutils.model.Cron;
import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.parser.CronParser;

/**
 * Utility methods for working with scheduled jobs.
 *
 * @author matt
 * @version 2.2
 */
public final class SchedulerUtils {

	/** A pattern to match a digit-only second field number value. */
	public static final Pattern CRON_PLAIN_SECOND_FIELD_PATTERN = Pattern.compile("^\\s*\\d+(?=\\s+)");

	/**
	 * A limit for the next execution date of a repeating trigger, well within
	 * the range of a Postgres timestamp.
	 */
	private static final Instant MAX_NEXT_EXECUTION_DATE = Instant.parse("9999-12-31T00:00:00Z");

	private static final Logger log = LoggerFactory.getLogger(SchedulerUtils.class);

	// can't create me
	private SchedulerUtils() {
		super();
	}

	/**
	 * Create a trigger from a schedule expression.
	 *
	 * <p>
	 * The {@code expression} can be either an integer number representing a
	 * {@code timeUnit} frequency or else a cron expression. If
	 * {@code randomized} is {@literal true} then if the cron expression seconds
	 * value is a constant value it
	 * </p>
	 *
	 * @param expression
	 *        the schedule expression
	 * @param timeUnit
	 *        the time unit to use for periodic triggers
	 * @param randomized
	 *        {@literal true} to randomize the second field of cron triggers
	 * @return the trigger, or {@code null} if the expression cannot be parsed
	 *         into one
	 * @since 2.0
	 */
	@SuppressWarnings("JavaDurationGetSecondsToToSeconds")
	public static @Nullable Trigger triggerForExpression(final @Nullable String expression,
			TimeUnit timeUnit, boolean randomized) {
		if ( expression != null ) {
			try {
				try {
					long frequency = Long.parseLong(expression);
					var dur = Duration.of(frequency, timeUnit.toChronoUnit());
					PeriodicTrigger trigger = new PeriodicTrigger(dur);
					if ( dur.getSeconds() >= 60 ) {
						// when schedule is 1min or more, switched to "fixed rate" style
						trigger.setFixedRate(true);
					}
					return trigger;
				} catch ( NumberFormatException e ) {
					// ignore
				}
				String cronExpr = expression;
				if ( randomized ) {
					Matcher m = CRON_PLAIN_SECOND_FIELD_PATTERN.matcher(expression);
					if ( m.find() ) {
						int randSec = new SecureRandom().nextInt(60);
						cronExpr = randSec + expression.substring(m.end());
					}
				}
				return new CronTrigger(cronExpr);
			} catch ( IllegalArgumentException e ) {
				log.warn("Error parsing cron expression [{}]: {}", expression, e.getMessage());
			}
		}
		return null;
	}

	/**
	 * Create a trigger from a schedule expression, for something that repeats.
	 *
	 * <p>
	 * This is like {@link #triggerForExpression(String, TimeUnit, boolean)},
	 * without randomization, but accepts only an expression where there is
	 * always a next execution date, at least one second later than the one
	 * before. This is meant for expressions provided by users: for example with
	 * a period of {@code 0} the next execution date is the same date again, so
	 * looking for the first one after the current date would never end, and a
	 * cron expression for 30 February does not have a next execution date at
	 * all.
	 * </p>
	 *
	 * @param expression
	 *        the schedule expression
	 * @param timeUnit
	 *        the time unit to use for periodic triggers
	 * @return the trigger, or {@code null} if the expression cannot be parsed
	 *         into one, or it does not repeat
	 * @since 2.2
	 */
	public static @Nullable Trigger repeatingTriggerForExpression(final @Nullable String expression,
			TimeUnit timeUnit) {
		try {
			final Trigger trigger = triggerForExpression(expression, timeUnit, false);
			if ( trigger == null ) {
				return null;
			}
			// neither kind of trigger depends on the year, so any date will do to start from
			final Instant start = Instant.EPOCH;
			final Instant next = trigger.nextExecution(new SimpleTriggerContext(start, start, start));
			return (next != null && !next.isBefore(start.plusSeconds(1))
					&& next.isBefore(MAX_NEXT_EXECUTION_DATE) ? trigger : null);
		} catch ( ArithmeticException | DateTimeException e ) {
			log.warn("Schedule expression [{}] out of range: {}", expression, e.getMessage());
			return null;
		}
	}

	/**
	 * Extract an execution schedule description from a trigger.
	 *
	 * @param trigger
	 *        the trigger
	 * @return a description of the given trigger
	 */
	public static String extractExecutionScheduleDescription(Trigger trigger) {
		if ( trigger instanceof CronTrigger cronTrigger ) {
			try {
				Cron cron = new CronParser(CronDefinitionBuilder.instanceDefinitionFor(CronType.SPRING))
						.parse(cronTrigger.getExpression());
				CronDescriptor desc = CronDescriptor.instance();
				return desc.describe(cron);
			} catch ( IllegalArgumentException e ) {
				return ("cron: " + cronTrigger.getExpression());
			}
		} else if ( trigger instanceof PeriodicTrigger calTrigger ) {
			return String.format("every %s (%s)", calTrigger.getPeriodDuration(),
					calTrigger.isFixedRate() ? "fix" : "delay");
		}
		return "Unknown schedule: " + trigger.toString();
	}

}
