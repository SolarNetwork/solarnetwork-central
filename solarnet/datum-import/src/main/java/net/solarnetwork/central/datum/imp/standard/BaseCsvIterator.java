/* ==================================================================
 * BaseCsvIterator.java - 8/11/2018 7:22:12 AM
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

import static java.util.stream.Collectors.toMap;
import static net.solarnetwork.central.domain.EntityConstants.SOURCE_ID_MAX_LENGTH;
import static net.solarnetwork.util.StringUtils.commaDelimitedStringFromCollection;
import java.io.Closeable;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalQueries;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import de.siegmar.fastcsv.reader.CsvParseException;
import de.siegmar.fastcsv.reader.CsvReader;
import de.siegmar.fastcsv.reader.CsvRecord;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.util.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.UnexpectedEndOfInputException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.ObjectMapper;

/**
 * Base class to support parsing CSV data into objects.
 *
 * @param <E>
 *        the element type
 * @param <T>
 *        the properties type
 * @author matt
 * @version 3.1
 */
public abstract class BaseCsvIterator<E, T extends CsvDatumImportInputProperties>
		implements Iterator<E>, Closeable {

	/** A type reference for a List with string keys. */
	public static final TypeReference<ArrayList<String>> STRING_LIST_TYPE = new StringListTypeReference();

	private static final class StringListTypeReference extends TypeReference<ArrayList<String>> {

		private StringListTypeReference() {
			super();
		}

	}

	/**
	 * An iterator of records that throws {@link DatumImportValidationException}
	 * for a row that is not valid CSV.
	 */
	private static final class RecordIterator implements Iterator<CsvRecord> {

		private static final Pattern LINE_NUMBER = Pattern.compile("line (\\d+)");

		private final Iterator<CsvRecord> delegate;

		private RecordIterator(Iterator<CsvRecord> delegate) {
			super();
			this.delegate = delegate;
		}

		@Override
		public boolean hasNext() {
			// reads the next row
			try {
				return delegate.hasNext();
			} catch ( CsvParseException e ) {
				throw notCsvException(e);
			}
		}

		@Override
		public CsvRecord next() {
			try {
				return delegate.next();
			} catch ( CsvParseException e ) {
				throw notCsvException(e);
			}
		}

		private static DatumImportValidationException notCsvException(CsvParseException e) {
			// the line number is only in the message, unless it is the first row
			final String message = String.valueOf(e.getMessage());
			final Matcher m = LINE_NUMBER.matcher(message);
			final Long lineNumber = (m.find() ? Long.valueOf(m.group(1))
					: message.contains("first record") ? Long.valueOf(1) : null);
			final Throwable cause = e.getCause();
			return new DatumImportValidationException(
					"The row is not valid CSV: %s.".formatted(
							cause != null && cause.getMessage() != null ? cause.getMessage() : message),
					null, lineNumber, null);
		}

	}

	private final CsvReader<CsvRecord> reader;
	private final Iterator<CsvRecord> delegate;
	protected final @Nullable List<String> headerRow;
	protected final T props;

	/** A formatter for dates, with the configured time zone if there is one. */
	protected final DateTimeFormatter dateFormatter;

	/** The date formatter without the configured time zone. */
	private final DateTimeFormatter dataDateFormatter;

	protected final ObjectMapper objectMapper;

	private @Nullable E next;

	private static @Nullable List<String> parseHeaderRows(Iterator<CsvRecord> delegate,
			CsvDatumImportInputProperties props) throws IOException {
		List<String> result = null;
		if ( props != null && props.getHeaderRowCount() != null ) {
			for ( int i = props.getHeaderRowCount(); i > 0 && delegate.hasNext(); i-- ) {
				CsvRecord row = delegate.next();
				if ( result == null ) {
					result = row.getFields();
				}
			}
		}
		return result;
	}

	public BaseCsvIterator(CsvReader<CsvRecord> reader, T props) throws IOException {
		super();
		this.reader = reader;
		this.delegate = new RecordIterator(reader.iterator());
		this.props = props;
		this.headerRow = parseHeaderRows(delegate, props);
		this.dateFormatter = props.createDateFormatter();
		this.dataDateFormatter = this.dateFormatter.withZone(null);
		this.objectMapper = JsonUtils.JSON_OBJECT_MAPPER;
	}

	/**
	 * Parse a single row of CSV data.
	 *
	 * @param row
	 *        the row data
	 * @return the parsed object, or {@code null} to skip row and continue
	 * @throws IOException
	 *         if any IO error occurs
	 */
	protected abstract @Nullable E parseRow(CsvRecord row) throws IOException;

	/**
	 * Get a column value.
	 *
	 * @param row
	 *        the row of column values
	 * @param col
	 *        the 1-based column number to get
	 * @return the column value, or {@code null} if the column isn't available
	 */
	protected @Nullable String getColumnValue(@Nullable CsvRecord row, @Nullable Integer col) {
		if ( row == null || col == null || col > row.getFieldCount() || col < 1 ) {
			return null;
		}
		return row.getField(col - 1);
	}

	/**
	 * Get a combined column value.
	 *
	 * @param row
	 *        the row of column values
	 * @param cols
	 *        the 1-based column numbers to get
	 * @param delimiter
	 *        a delimiter to join the columns with
	 * @return the columns combined value, or {@code null} if the columns aren't
	 *         available
	 */
	protected @Nullable String getColumnsValue(@Nullable CsvRecord row, @Nullable List<Integer> cols,
			String delimiter) {
		int numCols = (cols != null ? cols.size() : 0);
		if ( cols == null || row == null || numCols < 1 ) {
			return null;
		}

		if ( numCols == 1 ) {
			return getColumnValue(row, cols.getFirst());
		}

		StringBuilder buf = new StringBuilder();
		for ( Integer col : cols ) {
			String v = getColumnValue(row, col);
			if ( v == null ) {
				continue;
			}
			if ( !buf.isEmpty() ) {
				buf.append(delimiter);
			}
			buf.append(v);
		}

		return buf.toString();
	}

	/**
	 * Parse a JSON column.
	 *
	 * @param <V>
	 *        the value type
	 * @param row
	 *        the data row
	 * @param col
	 *        the column to parse
	 * @param type
	 *        the type to parse
	 * @param typeName
	 *        a name for the type, for the error message
	 * @param typeDescription
	 *        a description of the type, for the error message
	 * @return the value, or {@code null} if the column is not available or is
	 *         empty
	 * @throws DatumImportValidationException
	 *         if the column is not valid JSON of the given type
	 */
	private <V> @Nullable V parseJson(@Nullable CsvRecord row, @Nullable Integer col,
			TypeReference<V> type, String typeName, String typeDescription) {
		final String v = getColumnValue(row, col);
		if ( row == null || v == null || v.isBlank() ) {
			return null;
		}
		String problem;
		try {
			return objectMapper.readValue(v, type);
		} catch ( DatabindException e ) {
			// the JSON is fine, but not of the required type
			problem = "the value is not " + typeDescription;
		} catch ( UnexpectedEndOfInputException e ) {
			problem = "the value is not complete";
		} catch ( JacksonException e ) {
			problem = e.getOriginalMessage();
		}
		throw new DatumImportValidationException(
				"Unable to parse JSON %s from column %d: %s.".formatted(typeName, col, problem), null,
				row.getStartingLineNumber(), commaDelimitedStringFromCollection(row.getFields()));
	}

	/**
	 * Parse a JSON object string into a map arbitrary values.
	 *
	 * @param row
	 *        the data row
	 * @param col
	 *        the column to parse as a JSON map
	 * @return the map, or {@code null} if the column is not available or the
	 *         resulting map would be empty
	 * @throws DatumImportValidationException
	 *         if the column is not a JSON object
	 */
	protected @Nullable Map<String, Object> parseMap(@Nullable CsvRecord row, @Nullable Integer col) {
		final Map<String, Object> result = parseJson(row, col, JsonUtils.STRING_MAP_TYPE, "object",
				"a JSON object");
		return (result == null || result.isEmpty() ? null : result);
	}

	/**
	 * Parse a JSON object string into a map of number values.
	 *
	 * @param row
	 *        the data row
	 * @param col
	 *        the column to parse as a JSON number map
	 * @return the map, or {@code null} if the column is not available or the
	 *         resulting map would be empty
	 * @throws DatumImportValidationException
	 *         if the column is not a JSON object
	 */
	protected @Nullable Map<String, Number> parseNumberMap(@Nullable CsvRecord row,
			@Nullable Integer col) {
		final Map<String, Object> m = parseMap(row, col);
		if ( m == null ) {
			return null;
		}
		final Map<String, Number> result = m.entrySet().stream()
				.filter(e -> e.getValue() instanceof Number)
				.collect(toMap(Map.Entry::getKey, e -> (Number) e.getValue()));
		return (result.isEmpty() ? null : result);
	}

	/**
	 * Parse a list of string values.
	 *
	 * <p>
	 * The list can be a JSON array or a comma-delimited list. Empty values are
	 * left out.
	 * </p>
	 *
	 * @param row
	 *        the data row
	 * @param col
	 *        the column to parse as a list
	 * @return the list, or {@code null} if the column is not available or the
	 *         resulting list would be empty
	 * @throws DatumImportValidationException
	 *         if the column looks like JSON, but is not a JSON array of strings
	 */
	protected @Nullable List<String> parseList(@Nullable CsvRecord row, @Nullable Integer col) {
		final String v = getColumnValue(row, col);
		if ( v == null ) {
			return null;
		}
		final String trimmed = v.trim();
		final @Nullable List<? extends @Nullable String> values;
		if ( trimmed.startsWith("[") || trimmed.startsWith("{") || "null".equals(trimmed) ) {
			values = parseJson(row, col, STRING_LIST_TYPE, "array", "a JSON array of strings");
		} else {
			values = List.of(trimmed.split("\\s*,\\s*"));
		}
		if ( values == null ) {
			return null;
		}
		final List<String> result = new ArrayList<>(values.size());
		for ( String value : values ) {
			if ( value != null && !value.isBlank() ) {
				result.add(value);
			}
		}
		return (result.isEmpty() ? null : result);
	}

	/**
	 * Parse a set of string values.
	 *
	 * @param row
	 *        the data row
	 * @param col
	 *        the column to parse as a list
	 * @return the list, or {@code null} if the column is not available or the
	 *         resulting list would be empty
	 */
	protected @Nullable Set<String> parseSet(@Nullable CsvRecord row, @Nullable Integer col) {
		List<String> l = parseList(row, col);
		Set<String> result = null;
		if ( l != null && !l.isEmpty() ) {
			result = new LinkedHashSet<>(l);
			if ( result.isEmpty() ) {
				result = null;
			}
		}
		return result;
	}

	private static DatumImportValidationException rowException(String message, @Nullable CsvRecord row) {
		return new DatumImportValidationException(message, null,
				(row != null ? row.getStartingLineNumber() : null),
				(row != null ? commaDelimitedStringFromCollection(row.getFields()) : null));
	}

	/**
	 * Parse the basic properties of a datum from a row of data.
	 *
	 * <p>
	 * The following properties are parsed and set on the returned datum, using
	 * the columns configured on the provided
	 * {@link CsvDatumImportInputProperties} object:
	 * </p>
	 *
	 * <ul>
	 * <li>node ID</li>
	 * <li>source ID</li>
	 * <li>date</li>
	 * </ul>
	 *
	 * <p>
	 * A time zone or offset in the date is used if there is one. The configured
	 * time zone is used for a date without.
	 * </p>
	 *
	 * @param row
	 *        the row of data
	 * @return the datum
	 * @throws DatumImportValidationException
	 *         if any of the properties is missing or not valid
	 */
	protected GeneralNodeDatum parseDatum(@Nullable CsvRecord row) {
		final String nodeIdValue = getColumnValue(row, props.nodeIdColumn());
		if ( nodeIdValue == null || nodeIdValue.isBlank() ) {
			throw rowException("The node ID in column " + props.getNodeIdColumn() + " is missing.", row);
		}
		Long nodeId;
		try {
			nodeId = Long.valueOf(nodeIdValue);
		} catch ( NumberFormatException e ) {
			throw new DatumImportValidationException(
					"Error parsing node ID from column " + props.getNodeIdColumn() + ".", e,
					(row != null ? row.getStartingLineNumber() : null),
					(row != null ? commaDelimitedStringFromCollection(row.getFields()) : null));
		}

		String sourceId = getColumnValue(row, props.sourceIdColumn());
		if ( sourceId == null || sourceId.isBlank() ) {
			throw rowException("The source ID in column " + props.getSourceIdColumn() + " is missing.",
					row);
		} else if ( sourceId.codePointCount(0, sourceId.length()) > SOURCE_ID_MAX_LENGTH ) {
			throw rowException("The source ID in column %s is longer than %d characters."
					.formatted(props.getSourceIdColumn(), SOURCE_ID_MAX_LENGTH), row);
		}

		final String dateValue = getColumnsValue(row, props.getDateColumns(), " ");
		if ( dateValue == null || dateValue.isBlank() ) {
			final List<Integer> dateCols = props.getDateColumns();
			throw rowException("The date in column%s %s is missing.".formatted(
					dateCols.size() > 1 ? "s" : "", commaDelimitedStringFromCollection(dateCols)), row);
		}

		Instant date;
		try {
			final ZoneId zone = dateFormatter.getZone();
			// use the time zone or offset of the date itself if it has one; without a configured
			// time zone the date must have one
			final Temporal parsedDate = dataDateFormatter.parse(dateValue,
					t -> zone == null || t.query(TemporalQueries.zone()) != null ? ZonedDateTime.from(t)
							: LocalDateTime.from(t));
			if ( parsedDate instanceof LocalDateTime dt && zone != null ) {
				// guard against invalid DST date inputs here, to avoid ambiguity associated with
				// importing strictly invalid timestamps in a DST gap
				if ( !zone.getRules().isFixedOffset() ) {
					List<ZoneOffset> offsets = zone.getRules().getValidOffsets(dt);
					if ( offsets.isEmpty() ) {
						List<Integer> dateCols = props.getDateColumns();
						StringBuilder buf = new StringBuilder(
								"Date that cannot exist because of a daylight saving time transition in zone ");
						buf.append(zone.getId());
						buf.append(" on column");
						if ( dateCols.size() > 1 ) {
							buf.append("s");
						}
						buf.append(" ");
						buf.append(StringUtils.commaDelimitedStringFromCollection(dateCols));
						buf.append(".");
						throw new DatumImportValidationException(buf.toString(), null,
								(row != null ? row.getStartingLineNumber() : null),
								(row != null ? commaDelimitedStringFromCollection(row.getFields())
										: null));
					}
				}
				date = dt.atZone(zone).toInstant();
			} else {
				date = Instant.from(parsedDate);
			}
		} catch ( DateTimeParseException e ) {
			List<Integer> dateCols = props.getDateColumns();
			StringBuilder buf = new StringBuilder("Error parsing date from column");
			if ( dateCols.size() > 1 ) {
				buf.append("s");
			}
			buf.append(" ");
			buf.append(StringUtils.commaDelimitedStringFromCollection(dateCols));
			buf.append(".");
			throw new DatumImportValidationException(buf.toString(), e,
					(row != null ? row.getStartingLineNumber() : null),
					(row != null ? commaDelimitedStringFromCollection(row.getFields()) : null));
		}

		return new GeneralNodeDatum(nodeId, date, sourceId);
	}

	@Override
	public void close() throws IOException {
		if ( reader != null ) {
			reader.close();
		}
	}

	private E getNext() {
		if ( next == null && delegate.hasNext() ) {
			try {
				// read in rows of data until we parse a non-null value
				CsvRecord row;
				do {
					row = delegate.next();
					if ( row != null ) {
						next = parseRow(row);
					}
				} while ( next == null && delegate.hasNext() );
			} catch ( IOException e ) {
				throw new RuntimeException(e);
			}
		}
		if ( next == null ) {
			throw new NoSuchElementException();
		}
		return next;
	}

	@Override
	public boolean hasNext() {
		try {
			return (getNext() != null);
		} catch ( NoSuchElementException e ) {
			return false;
		}
	}

	@Override
	public E next() {
		E result = getNext();
		if ( result != null ) {
			next = null;
		}
		return result;
	}
}
