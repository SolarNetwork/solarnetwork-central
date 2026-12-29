/* ==================================================================
 * SearchFilterUtils.java - 23/09/2022 5:19:20 pm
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

package net.solarnetwork.central.support;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.util.SearchFilter;
import net.solarnetwork.util.SearchFilter.CompareOperator;
import net.solarnetwork.util.SearchFilter.LogicOperator;
import net.solarnetwork.util.StringUtils;

/**
 * Utilities for working with {@link SearchFilter} objects.
 * 
 * @author matt
 * @version 1.3
 */
public final class SearchFilterUtils {

	/**
	 * The segments of a metadata filter path: a name in double quotes, which
	 * can contain any delimiter, or anything between delimiters.
	 */
	private static final Pattern PATH_SEGMENT = Pattern.compile("\"([^\"]+)\"(?=[/.]|$)|[^/.]+");

	/**
	 * The path segments that can be used in a SQL JSON path as they are: a
	 * wildcard, or a simple name that can have array subscripts.
	 */
	private static final Pattern SIMPLE_PATH_SEGMENT = Pattern
			.compile("\\*\\*?|[A-Za-z_][A-Za-z0-9_]*(?:\\[(?:[0-9]{1,9}|\\*)\\])*");

	private SearchFilterUtils() {
		// not available
	}

	/**
	 * Convert a search filter into a SQL JSON Path expression.
	 * 
	 * @param filter
	 *        the filter
	 * @return the JSON Path expression, or {@code null} if {@code filter} is
	 *         {@code null} or does not have any conditions
	 */
	public static @Nullable String toSqlJsonPath(@Nullable SearchFilter filter) {
		final String predicate = (filter != null ? sqlJsonPathPredicate(filter, false) : null);
		return (predicate != null ? "$ ? (" + predicate + ")" : null);
	}

	/**
	 * Convert a search filter into a SQL JSON Path predicate.
	 * 
	 * @param filter
	 *        the filter
	 * @param nested
	 *        {@code true} if the predicate is combined with others, so must be
	 *        in parentheses if it has more than one condition
	 * @return the predicate, or {@code null} if {@code filter} does not have
	 *         any conditions
	 */
	private static @Nullable String sqlJsonPathPredicate(SearchFilter filter, boolean nested) {
		final Map<String, ?> conditions = filter.getFilter();
		if ( conditions == null ) {
			return null;
		}
		final LogicOperator op = filter.getLogicOperator();
		final int size = conditions.size();
		// a NOT adds parentheses itself, so its only condition does not need any
		final boolean childNested = (op == LogicOperator.NOT ? size > 1 : nested || size > 1);
		final List<String> predicates = new ArrayList<>(size);
		for ( Entry<String, ?> e : conditions.entrySet() ) {
			final String predicate = (e.getValue() instanceof SearchFilter child
					? sqlJsonPathPredicate(child, childNested)
					: sqlJsonPathComparison(e.getKey(), filter.getCompareOperator(), e.getValue()));
			if ( predicate != null ) {
				predicates.add(predicate);
			}
		}
		if ( predicates.isEmpty() ) {
			return null;
		}
		final String result = String.join(op == LogicOperator.OR ? " || " : " && ", predicates);
		if ( op == LogicOperator.NOT ) {
			return "!(" + result + ")";
		}
		return (nested && predicates.size() > 1 ? "(" + result + ")" : result);
	}

	/**
	 * Convert a single comparison into a SQL JSON Path predicate.
	 * 
	 * @param key
	 *        the metadata filter path of the property to compare
	 * @param op
	 *        the comparison operator
	 * @param value
	 *        the value to compare with
	 * @return the predicate, or {@code null} if {@code op} needs a value and
	 *         {@code value} is {@code null}
	 */
	private static @Nullable String sqlJsonPathComparison(String key, CompareOperator op,
			@Nullable Object value) {
		final String path = metadataFilterPathToSqlJsonPath(key);
		final String property = (path.isEmpty() ? "@" : "@." + path);
		if ( op == CompareOperator.PRESENT ) {
			return "exists (" + property + ")";
		} else if ( value == null ) {
			return null;
		}
		final String text = value.toString();
		return property + switch (op) {
			case APPROX, OVERLAP -> " like_regex " + jsonString(unquoted(text));
			// the q flag matches the text as it is, not as a regular expression
			case SUBSTRING -> " like_regex " + jsonString(unquoted(text)) + " flag \"q\"";
			case SUBSTRING_AT_START -> " starts with " + jsonString(unquoted(text));
			case EQUAL -> " == " + jsonValue(text);
			case NOT_EQUAL -> " != " + jsonValue(text);
			case GREATER_THAN -> " > " + jsonValue(text);
			case GREATER_THAN_EQUAL -> " >= " + jsonValue(text);
			case LESS_THAN -> " < " + jsonValue(text);
			case LESS_THAN_EQUAL -> " <= " + jsonValue(text);
			case PRESENT -> throw new IllegalStateException("Handled above.");
		};
	}

	/**
	 * Convert text into a JSON number if it looks like one, or a JSON string
	 * otherwise.
	 */
	private static String jsonValue(String text) {
		final Number n = StringUtils.numberValue(text);
		return (n != null ? n.toString() : jsonString(unquoted(text)));
	}

	/**
	 * Remove the double quotes around text, if there are any.
	 */
	private static String unquoted(String text) {
		final int end = text.length() - 1;
		return (end > 0 && text.charAt(0) == '"' && text.charAt(end) == '"' ? text.substring(1, end)
				: text);
	}

	/**
	 * Convert text into a JSON string, in double quotes.
	 */
	private static String jsonString(String text) {
		final StringBuilder buf = new StringBuilder(text.length() + 8);
		buf.append('"');
		for ( int i = 0, len = text.length(); i < len; i++ ) {
			final char c = text.charAt(i);
			if ( c == '"' || c == '\\' ) {
				buf.append('\\').append(c);
			} else if ( c < ' ' ) {
				buf.append(String.format("\\u%04x", (int) c));
			} else {
				buf.append(c);
			}
		}
		return buf.append('"').toString();
	}

	/**
	 * Convert a metadata filter path to a SQL JSON path.
	 * 
	 * <p>
	 * The path segments can be delimited by {@code /} or {@code .} characters.
	 * A segment that has such a character in its name must be enclosed in
	 * double quotes, for example {@code m/"a.b"}.
	 * </p>
	 * 
	 * @param filterPath
	 *        the metadata filter path, for example {@code m/room}
	 * @return the SQL JSON path
	 * @since 1.2
	 */
	public static String metadataFilterPathToSqlJsonPath(String filterPath) {
		final StringBuilder buf = new StringBuilder(filterPath.length() + 8);
		final Matcher m = PATH_SEGMENT.matcher(filterPath);
		while ( m.find() ) {
			final String quotedName = m.group(1);
			final String name = (quotedName != null ? quotedName : m.group().strip());
			if ( name.isEmpty() ) {
				continue;
			}
			if ( !buf.isEmpty() ) {
				buf.append('.');
			}
			if ( quotedName == null && SIMPLE_PATH_SEGMENT.matcher(name).matches() ) {
				buf.append(name);
			} else {
				buf.append(jsonString(name));
			}
		}
		return buf.toString();
	}

}
