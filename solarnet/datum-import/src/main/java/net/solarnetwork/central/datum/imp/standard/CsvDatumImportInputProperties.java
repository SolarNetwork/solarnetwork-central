/* ==================================================================
 * CsvDatumImportInputProperties.java - 7/11/2018 1:43:29 PM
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

package net.solarnetwork.central.datum.imp.standard;

import static java.util.stream.Collectors.toList;
import static net.solarnetwork.central.datum.imp.standard.CsvUtils.parseColumnsReference;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.StringUtils.commaDelimitedStringFromCollection;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.chrono.IsoChronology;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalQuery;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.validation.Errors;
import net.solarnetwork.settings.SettingSpecifier;
import net.solarnetwork.settings.support.BasicTextFieldSettingSpecifier;
import net.solarnetwork.util.StringUtils;

/**
 * Service properties for CSV based datum import.
 *
 * @author matt
 * @version 1.2
 */
public class CsvDatumImportInputProperties {

	/** The default header row count: {@literal 1}. */
	public static final Integer DEFAULT_HEADER_ROW_COUNT = 1;

	/** The default date format. */
	public static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";

	/** The default node ID column: {@literal 1}. */
	public static final Integer DEFAULT_NODE_ID_COLUMN = 1;

	/** The default source ID column: {@literal 2}. */
	public static final Integer DEFAULT_SOURCE_ID_COLUMN = 2;

	/** The default date column number. */
	public static final Integer DEFAULT_DATE_COLUMN = 3;

	/** The default date column; contains just {@literal 3}. */
	public static final List<Integer> DEFAULT_DATE_COLUMNS = Collections
			.singletonList(DEFAULT_DATE_COLUMN);

	/**
	 * Dates to test date formats with. A format only has to support one, as a
	 * format can be ambiguous with some dates only.
	 */
	private static final List<ZonedDateTime> SAMPLE_DATES = List.of(
			ZonedDateTime.of(2026, 1, 2, 3, 4, 5, 600_000_000, ZoneOffset.UTC),
			ZonedDateTime.of(2026, 11, 22, 13, 24, 35, 678_000_000, ZoneId.of("America/New_York")));

	private Integer headerRowCount = DEFAULT_HEADER_ROW_COUNT;
	private String dateColumns = DEFAULT_DATE_COLUMN.toString();
	private String dateFormat = DEFAULT_DATE_FORMAT;
	private String nodeIdColumn = DEFAULT_NODE_ID_COLUMN.toString();
	private String sourceIdColumn = DEFAULT_SOURCE_ID_COLUMN.toString();
	private @Nullable String timeZoneId;

	/**
	 * Get a set of {@link SettingSpecifier} instances suitable for configuring
	 * an instance of this class.
	 *
	 * @return the setting specifiers
	 */
	public static List<SettingSpecifier> getCsvSettingSpecifiers() {
		List<SettingSpecifier> result = new ArrayList<>(8);
		result.add(new BasicTextFieldSettingSpecifier("headerRowCount",
				DEFAULT_HEADER_ROW_COUNT.toString()));
		result.add(new BasicTextFieldSettingSpecifier("dateFormat", DEFAULT_DATE_FORMAT));
		result.add(
				new BasicTextFieldSettingSpecifier("nodeIdColumn", DEFAULT_NODE_ID_COLUMN.toString()));
		result.add(new BasicTextFieldSettingSpecifier("sourceIdColumn",
				DEFAULT_SOURCE_ID_COLUMN.toString()));
		result.add(new BasicTextFieldSettingSpecifier("dateColumnsValue",
				commaDelimitedStringFromCollection(DEFAULT_DATE_COLUMNS)));
		return result;
	}

	/**
	 * Test if the configuration appears valid.
	 *
	 * <p>
	 * This simply tests for non-null property values.
	 * </p>
	 *
	 * @return {@literal true} if the configuration appears valid
	 */
	public boolean isValid() {
		return (isValidColumnsReference(dateColumns) && dateFormat != null
				&& !dateFormat.trim().isEmpty() && isValidColumnsReference(nodeIdColumn)
				&& isValidColumnsReference(sourceIdColumn));
	}

	/**
	 * Validate the settings.
	 *
	 * @param errors
	 *        the errors to add to, for settings that an import can never work
	 *        with
	 * @since 1.2
	 */
	public void validate(Errors errors) {
		final Integer nodeColumn = nodeIdColumn();
		if ( nodeColumn == null || nodeColumn < 1 ) {
			rejectSetting(errors, "nodeIdColumn", "Node Column", nodeIdColumn);
		}
		final Integer sourceColumn = sourceIdColumn();
		if ( sourceColumn == null || sourceColumn < 1 ) {
			rejectSetting(errors, "sourceIdColumn", "Source Column", sourceIdColumn);
		}
		final Set<String> dateReferences = StringUtils.commaDelimitedStringToSet(dateColumns);
		if ( dateReferences == null || dateReferences.isEmpty()
				|| !dateReferences.stream().allMatch(c -> isValidColumnsReference(c)) ) {
			rejectSetting(errors, "dateColumnsValue", "Date Columns", dateColumns);
		}
		validateDateFormat(errors);
	}

	private void validateDateFormat(Errors errors) {
		if ( dateFormat.isBlank() ) {
			rejectSetting(errors, "dateFormat", "Date Format", dateFormat);
			return;
		}
		final DateTimeFormatter formatter;
		try {
			formatter = createDateFormatter();
		} catch ( DateTimeException e ) {
			errors.reject("error.import.timeZone.unsupported", null,
					"The time zone [%s] is not supported.".formatted(timeZoneId));
			return;
		} catch ( IllegalArgumentException e ) {
			rejectSetting(errors, "dateFormat", "Date Format", dateFormat);
			return;
		}
		if ( formatter.getZone() != null ) {
			if ( !canParseDates(formatter, LocalDateTime::from) ) {
				rejectLocalDateFormat(errors);
			}
		} else if ( !canParseDates(formatter, ZonedDateTime::from) ) {
			if ( canParseDates(formatter.withZone(ZoneOffset.UTC), LocalDateTime::from) ) {
				errors.reject("error.import.timeZone.required", null,
						"The time zone is required, as the Date Format setting [%s] has no time zone or offset."
								.formatted(dateFormat));
			} else {
				rejectLocalDateFormat(errors);
			}
		}
	}

	private void rejectLocalDateFormat(Errors errors) {
		errors.reject("error.import.csv.dateFormat.incomplete", null,
				"The Date Format setting [%s] must have a date and a time.".formatted(dateFormat));
	}

	private static boolean canParseDates(DateTimeFormatter formatter, TemporalQuery<?> query) {
		for ( ZonedDateTime date : SAMPLE_DATES ) {
			try {
				formatter.parse(formatter.format(date), query);
				return true;
			} catch ( DateTimeException e ) {
				// try next
			}
		}
		return false;
	}

	/**
	 * Reject a setting that is missing or not valid.
	 *
	 * @param errors
	 *        the errors to add to
	 * @param key
	 *        the key of the setting
	 * @param name
	 *        the display name of the setting
	 * @param value
	 *        the value of the setting
	 * @since 1.2
	 */
	static void rejectSetting(Errors errors, String key, String name, @Nullable Object value) {
		if ( value == null || value.toString().isBlank() ) {
			errors.reject("error.import.csv.%s.required".formatted(key), null,
					"The %s setting is required.".formatted(name));
		} else {
			errors.reject("error.import.csv.%s.invalid".formatted(key), null,
					"The %s setting [%s] is not valid.".formatted(name, value));
		}
	}

	/**
	 * Create a formatter for the configured date format and time zone.
	 *
	 * @return the formatter
	 * @throws IllegalArgumentException
	 *         if the date format is not valid
	 * @throws DateTimeException
	 *         if the time zone is not valid
	 * @since 1.2
	 */
	public final DateTimeFormatter createDateFormatter() {
		// @formatter:off
		final DateTimeFormatter formatter = new DateTimeFormatterBuilder().appendPattern(dateFormat)
				.parseDefaulting(ChronoField.ERA, ChronoField.ERA.range().getMaximum())
				.toFormatter()
				.withResolverStyle(ResolverStyle.STRICT)
				.withChronology(IsoChronology.INSTANCE);
		// @formatter:on
		return (timeZoneId != null && !timeZoneId.isEmpty() ? formatter.withZone(ZoneId.of(timeZoneId))
				: formatter);
	}

	/**
	 * Test if a value is a valid columns reference.
	 *
	 * @param value
	 *        the value to test
	 * @return {@literal true} if {@code value} is a valid columns reference
	 */
	protected static boolean isValidColumnsReference(@Nullable String value) {
		return CsvUtils.parseColumnsReference(value) != null;
	}

	/**
	 * Create a map of service properties from this instance.
	 *
	 * @return a map of service properties, never {@code null}
	 */
	public Map<String, Object> toServiceProperties() {
		Map<String, Object> result = new LinkedHashMap<>(8);
		if ( headerRowCount != null ) {
			result.put("headerRowCount", headerRowCount);
		}
		if ( dateColumns != null && !dateColumns.isEmpty() ) {
			result.put("dateColumnsValue", getDateColumnsValue());
		}
		if ( dateFormat != null ) {
			result.put("dateFormat", dateFormat);
		}
		if ( nodeIdColumn != null ) {
			result.put("nodeIdColumn", nodeIdColumn);
		}
		if ( sourceIdColumn != null ) {
			result.put("sourceIdColumn", sourceIdColumn);
		}
		return result;
	}

	/**
	 * Get the header row count.
	 *
	 * @return the count
	 */
	public final Integer getHeaderRowCount() {
		return headerRowCount;
	}

	/**
	 * Set the header row count.
	 *
	 * @param headerRowCount
	 *        the count to set; if {@code null} then
	 *        {@link #DEFAULT_HEADER_ROW_COUNT} will be used
	 */
	public final void setHeaderRowCount(Integer headerRowCount) {
		this.headerRowCount = (headerRowCount != null ? headerRowCount : DEFAULT_HEADER_ROW_COUNT);
	}

	public final List<Integer> getDateColumns() {
		Set<String> set = StringUtils.commaDelimitedStringToSet(dateColumns);
		List<Integer> cols = DEFAULT_DATE_COLUMNS;
		if ( set != null ) {
			try {
				cols = set.stream()
						.flatMap(s -> nonnull(parseColumnsReference(s), "Column reference").stream())
						.collect(toList());
			} catch ( NumberFormatException | IllegalStateException e ) {
				// ignore
			}
		}
		return cols;
	}

	public final void setDateColumns(List<Integer> dateColumnPositions) {
		setDateColumnsValue(StringUtils.commaDelimitedStringFromCollection(dateColumnPositions));
	}

	/**
	 * Set the date columns value.
	 *
	 * @return the value
	 */
	public final String getDateColumnsValue() {
		return dateColumns;
	}

	/**
	 * Set the date columns value.
	 *
	 * @param dateColumns
	 *        the value to set; if {@code null} then
	 *        {@link #DEFAULT_DATE_COLUMN} will be used
	 */
	public final void setDateColumnsValue(@Nullable String dateColumns) {
		this.dateColumns = (dateColumns != null ? dateColumns : DEFAULT_DATE_COLUMN.toString());
	}

	/**
	 * Get the date format.
	 *
	 * @return the format
	 */
	public final String getDateFormat() {
		return dateFormat;
	}

	/**
	 * Set the date format.
	 *
	 * @param dateFormat
	 *        the format to set; if {@code null} then
	 *        {@link #DEFAULT_DATE_FORMAT} will be used
	 */
	public final void setDateFormat(@Nullable String dateFormat) {
		this.dateFormat = (dateFormat != null ? dateFormat : DEFAULT_DATE_FORMAT);
	}

	public final @Nullable Integer nodeIdColumn() {
		try {
			return CsvUtils.parseColumnReference(nodeIdColumn);
		} catch ( IllegalArgumentException | NullPointerException e ) {
			return null;
		}
	}

	/**
	 * Get the node ID column.
	 *
	 * @return the column
	 */
	public final String getNodeIdColumn() {
		return nodeIdColumn;
	}

	/**
	 * Set the node ID column.
	 *
	 * @param nodeIdColumn
	 *        the column to set; if {@code null} then
	 *        {@link #DEFAULT_NODE_ID_COLUMN} will be used
	 */
	public final void setNodeIdColumn(@Nullable String nodeIdColumn) {
		this.nodeIdColumn = (nodeIdColumn != null ? nodeIdColumn : DEFAULT_NODE_ID_COLUMN.toString());
	}

	public final @Nullable Integer sourceIdColumn() {
		try {
			return CsvUtils.parseColumnReference(sourceIdColumn);
		} catch ( IllegalArgumentException | NullPointerException e ) {
			return null;
		}
	}

	/**
	 * Get the source ID column.
	 *
	 * @return the column
	 */
	public final String getSourceIdColumn() {
		return sourceIdColumn;
	}

	/**
	 * Set the source ID column.
	 *
	 * @param sourceIdColumn
	 *        the column to set; if {@code null} then
	 *        {@link #DEFAULT_SOURCE_ID_COLUMN} will be used
	 */
	public final void setSourceIdColumn(@Nullable String sourceIdColumn) {
		this.sourceIdColumn = (sourceIdColumn != null ? sourceIdColumn
				: DEFAULT_SOURCE_ID_COLUMN.toString());
	}

	public final @Nullable String getTimeZoneId() {
		return timeZoneId;
	}

	public final void setTimeZoneId(@Nullable String timeZoneId) {
		this.timeZoneId = timeZoneId;
	}

}
