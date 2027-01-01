/* ==================================================================
 * ServerConfigurationsCsvParser.java - 12/08/2023 8:54:26 am
 *
 * Copyright 2023 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.dnp3.support;

import static net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvColumn.DECIMAL_SCALE;
import static net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvColumn.ENABLED;
import static net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvColumn.MULTIPLIER;
import static net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvColumn.NODE_ID;
import static net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvColumn.OFFSET;
import static net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvColumn.PROPERTY;
import static net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvColumn.SOURCE_ID;
import static net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvColumn.TYPE;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static net.solarnetwork.util.StringUtils.parseBoolean;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSource;
import de.siegmar.fastcsv.reader.CsvParseException;
import de.siegmar.fastcsv.reader.CsvReader;
import de.siegmar.fastcsv.reader.CsvRecord;
import net.solarnetwork.central.dnp3.domain.ControlType;
import net.solarnetwork.central.dnp3.domain.MeasurementType;
import net.solarnetwork.central.user.dnp3.domain.BaseServerDatumStreamConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurationsInput;
import net.solarnetwork.central.user.dnp3.domain.ServerControlConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerMeasurementConfigurationInput;
import net.solarnetwork.domain.CodedValue;

/**
 * Parse a CSV resource of server measurement and control configurations.
 *
 * <p>
 * The expected structure of the CSV is:
 * </p>
 *
 * <ol>
 * <li><b>Node ID</b> - a datum stream node ID</li>
 * <li><b>Source ID</b> - a datum stream source ID, or control ID for control
 * types</li>
 * <li><b>Property</b> - the datum stream property name; optional for control
 * types</li>
 * <li><b>Type</b> - a {@link MeasurementType} or {@link ControlType}</li>
 * <li><b>Enabled</b> - a boolean on/off state</li>
 * <li><b>Multiplier</b> - an optional number to multiple property values
 * by</li>
 * <li><b>Offset</b> - an optional number to add to property values</li>
 * <li><b>Decimal Scale</b> - an optional integer decimal scale to round
 * decimals to; empty or -1 for no rounding</li>
 * </ol>
 *
 * <p>
 * The first row is a header. Empty rows, and rows that start with {@code #},
 * are ignored. All other rows must have at least the first four columns.
 * </p>
 *
 * @author matt
 * @version 2.1
 */
public class ServerConfigurationsCsvParser {

	/** The number of columns up to the last one that is not optional. */
	private static final int MIN_COLUMN_COUNT = TYPE.getCode() + 1;

	private final MessageSource messageSource;
	private final Locale locale;

	private final List<ServerMeasurementConfigurationInput> measurements = new ArrayList<>(16);
	private final List<ServerControlConfigurationInput> controls = new ArrayList<>(16);

	/**
	 * Constructor.
	 *
	 * @param messageSource
	 *        the message source
	 * @param locale
	 *        the locale for messages
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public ServerConfigurationsCsvParser(MessageSource messageSource, Locale locale) {
		super();
		this.messageSource = requireNonNullArgument(messageSource, "messageSource");
		this.locale = requireNonNullArgument(locale, "locale");
	}

	/**
	 * Parse CSV.
	 *
	 * @param csv
	 *        the CSV to parse
	 * @throws IOException
	 *         if any IO error occurs
	 * @throws IllegalArgumentException
	 *         if invalid data is parsed
	 */
	public @Nullable ServerConfigurationsInput parse(CsvReader<CsvRecord> csv) throws IOException {
		if ( csv == null ) {
			return null;
		}
		int rowNum = 0;
		try {
			for ( CsvRecord row : csv ) {
				rowNum++;
				if ( rowNum > 1 && isIgnored(row) ) {
					continue;
				}
				requireColumns(row, rowNum);
				if ( rowNum > 1 ) {
					// not the header
					parseRow(row, rowNum);
				}
			}
		} catch ( CsvParseException e ) {
			// the exception has the line number, and its cause the reason
			final Throwable cause = e.getCause();
			final String reason = (cause != null ? e.getMessage() + ": " + cause.getMessage()
					: e.getMessage());
			throw new IllegalArgumentException(
					messageSource.getMessage("dnp3.config.import.csv.error.invalidCsv",
							new Object[] { reason }, "The CSV is not valid: {0}", locale),
					e);
		}
		if ( rowNum < 1 ) {
			throw new IllegalArgumentException(
					messageSource.getMessage("dnp3.config.import.csv.error.empty", null,
							"The CSV is empty: it must have a header row.", locale));
		}
		return new ServerConfigurationsInput(measurements, controls);
	}

	/**
	 * Test if a row has no data point: a comment, or a row without any values.
	 *
	 * <p>
	 * The CSV reader finds only comments whose line starts with {@code #}.
	 * Spreadsheets quote a cell that has a comma or a quote, so the first cell
	 * must be checked as well.
	 * </p>
	 */
	private static boolean isIgnored(CsvRecord row) {
		return row.isComment() || row.getField(0).startsWith("#")
				|| row.getFields().stream().allMatch(String::isBlank);
	}

	/**
	 * Require a row to have all columns that are not optional.
	 *
	 * <p>
	 * An import replaces all data points of a server, so a row that cannot be
	 * read must not be ignored: otherwise a file that uses another separator
	 * would delete them all.
	 * </p>
	 */
	private void requireColumns(CsvRecord row, int rowNum) {
		if ( row.getFieldCount() < MIN_COLUMN_COUNT ) {
			throw new IllegalArgumentException(messageSource.getMessage(
					"dnp3.config.import.csv.error.missingColumns",
					new Object[] { rowNum, row.getFieldCount(), MIN_COLUMN_COUNT },
					"Row {0} has too few columns: {1}, but at least {2} are needed. Separate the columns with commas.",
					locale));
		}
	}

	private void parseRow(CsvRecord row, int rowNum) {
		final int rowLen = row.getFieldCount();

		final Long nodeId = parseLongValue(row, rowLen, rowNum, NODE_ID, true);
		final String sourceId = parseStringValue(row, rowLen, rowNum, SOURCE_ID, true);
		final CodedValue type = parseTypeValue(row, rowLen, rowNum);
		final String property = parseStringValue(row, rowLen, rowNum, PROPERTY,
				type instanceof MeasurementType);
		final boolean enabled = parseBoolean(parseStringValue(row, rowLen, rowNum, ENABLED, false));
		final BigDecimal mult = parseBigDecimalValue(row, rowLen, rowNum, MULTIPLIER, false);
		final BigDecimal offset = parseBigDecimalValue(row, rowLen, rowNum, OFFSET, false);
		final Integer scale = parseIntegerValue(row, rowLen, rowNum, DECIMAL_SCALE, false);

		BaseServerDatumStreamConfigurationInput<?, ?> config;
		if ( type instanceof MeasurementType t ) {
			ServerMeasurementConfigurationInput c = new ServerMeasurementConfigurationInput();
			c.setType(t);
			config = c;
			measurements.add(c);
		} else if ( type instanceof ControlType t ) {
			ServerControlConfigurationInput c = new ServerControlConfigurationInput();
			c.setType(t);
			config = c;
			controls.add(c);
		} else {
			// shouldn't be here
			throw new IllegalArgumentException("Unsupported type [" + type + "]");
		}
		config.setEnabled(enabled);
		config.setNodeId(nodeId);
		config.setSourceId(sourceId);
		config.setProperty(property);
		config.setMultiplier(mult);
		config.setOffset(offset);
		config.setScale(scale);
	}

	private String colName(ServerConfigurationsCsvColumn col) {
		return nonnull(messageSource.getMessage("dnp3.config.import.csv.col.%s".formatted(col.name()),
				null, col.getName(), locale), "Column name");
	}

	private @Nullable String parseStringValue(CsvRecord row, int rowLen, int rowNum,
			ServerConfigurationsCsvColumn col, boolean required) {
		final int colNum = col.getCode();
		String s = null;
		if ( colNum < rowLen ) {
			s = row.getField(colNum);
			if ( s != null ) {
				s = s.trim();
			}
			if ( s != null && s.isEmpty() ) {
				s = null;
			}
		}
		if ( s == null && required ) {
			throw new IllegalArgumentException(
					messageSource.getMessage("dnp3.config.import.csv.error.missingValue",
							new Object[] { colName(col), rowNum, colNum + 1 },
							"Missing {0} value on row {1} column {2}.", locale));
		}
		return s;
	}

	private @Nullable Integer parseIntegerValue(CsvRecord row, int rowLen, int rowNum,
			ServerConfigurationsCsvColumn col, boolean required) {
		final String s = parseStringValue(row, rowLen, rowNum, col, required);
		Integer result = null;
		if ( s != null ) {
			try {
				result = Integer.valueOf(s);
			} catch ( NumberFormatException e ) {
				throw new IllegalArgumentException(messageSource.getMessage(
						"dnp3.config.import.csv.error.invalidFormat",
						new Object[] { colName(col), s, rowNum, col.getCode() + 1, e.getMessage() },
						"Invalid {0} value [{1}] on row {2} column {3}: {4}", locale));
			}
		}
		return result;
	}

	private @Nullable Long parseLongValue(CsvRecord row, int rowLen, int rowNum,
			ServerConfigurationsCsvColumn col, boolean required) {
		final String s = parseStringValue(row, rowLen, rowNum, col, required);
		Long result = null;
		if ( s != null ) {
			try {
				result = Long.valueOf(s);
			} catch ( NumberFormatException e ) {
				throw new IllegalArgumentException(messageSource.getMessage(
						"dnp3.config.import.csv.error.invalidFormat",
						new Object[] { colName(col), s, rowNum, col.getCode() + 1, e.getMessage() },
						"Invalid {0} value [{1}] on row {2} column {3}: {4}", locale));
			}
		}
		return result;
	}

	private @Nullable BigDecimal parseBigDecimalValue(CsvRecord row, int rowLen, int rowNum,
			ServerConfigurationsCsvColumn col, boolean required) {
		String s = parseStringValue(row, rowLen, rowNum, col, required);
		if ( s != null ) {
			try {
				return new BigDecimal(s);
			} catch ( NumberFormatException e ) {
				throw new IllegalArgumentException(messageSource.getMessage(
						"dnp3.config.import.csv.error.invalidFormat",
						new Object[] { colName(col), s, rowNum, col.getCode() + 1, e.getMessage() },
						"Invalid {0} value [{1}] on row {2} column {3}: {4}", locale));
			}
		}
		return null;
	}

	private static final String CONTROL_PREFIX = "control";

	private CodedValue parseTypeValue(CsvRecord row, int rowLen, int rowNum) {
		String s = nonnull(parseStringValue(row, rowLen, rowNum, TYPE, true), "Type");
		try {
			return MeasurementType.valueOf(s);
		} catch ( IllegalArgumentException e ) {
			// keep trying
		}
		try {
			return ControlType.valueOf(s);
		} catch ( IllegalArgumentException e ) {
			// keep trying
		}
		// try without "Control" prefix
		if ( s.toLowerCase(Locale.ENGLISH).startsWith(CONTROL_PREFIX) ) {
			try {
				return ControlType.valueOf(s.substring(CONTROL_PREFIX.length()));
			} catch ( IllegalArgumentException e ) {
				// keep trying
			}
		}
		CodedValue result;
		if ( s.length() < 2 ) {
			result = CodedValue.forCodeValue(s.charAt(0), MeasurementType.class, null);
		} else {
			result = CodedValue.forCodeValue(s.charAt(1), ControlType.class, null);
		}
		if ( result == null ) {
			throw new IllegalArgumentException(
					messageSource.getMessage("dnp3.config.import.csv.error.invalidType",
							new Object[] { colName(TYPE), s, rowNum, TYPE.getCode() + 1 },
							"Invalid {0} value [{1}] on row {2} column {3}.", locale));
		}
		return result;
	}

}
