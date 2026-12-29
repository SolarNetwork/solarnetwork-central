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
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import net.solarnetwork.central.ValidationException;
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

	/**
	 * A comparison: a name, an operator, and a value. The operators are those
	 * of {@link SearchFilter}, and are matched as a whole so {@code a>=} is not
	 * taken for {@code >} with the value {@code =}.
	 */
	private static final Pattern COMPARISON = Pattern.compile(".+?(?>=|<>|!=|~=?|<=?|>=?|\\?|&&).+");

	private SearchFilterUtils() {
		// not available
	}

	/**
	 * Parse a search filter, refusing one that is not valid.
	 * 
	 * <p>
	 * The {@link SearchFilter#forLDAPSearchFilterString(String)} method ignores
	 * whatever it can not read, up to the complete filter, and ends a value at
	 * the first parenthesis in it. The results are then more than was asked
	 * for, so use this method for any filter that is not a constant.
	 * </p>
	 * 
	 * @param filter
	 *        the filter to parse
	 * @return the filter, or {@code null} if {@code filter} is {@code null} or
	 *         blank
	 * @throws ValidationException
	 *         if {@code filter} is not valid
	 * @since 1.3
	 */
	public static @Nullable SearchFilter parseSearchFilter(@Nullable String filter) {
		if ( filter == null || filter.isBlank() ) {
			return null;
		}
		validateSearchFilter(filter);
		return SearchFilter.forLDAPSearchFilterString(filter);
	}

	private static void validateSearchFilter(String filter) {
		final int len = filter.length();
		int depth = 0;
		boolean groupEmpty = false;
		boolean complete = false;
		int i = skipWhitespace(filter, 0);
		while ( i < len ) {
			final char c = filter.charAt(i);
			if ( complete ) {
				throw invalidSearchFilter(filter, i, "trailing", """
						The filter is not valid at character {0}: there is more after its end. \
						Combine conditions in a group, such as (&(a=1)(b=2)).""");
			} else if ( c == ')' && depth > 0 ) {
				if ( groupEmpty ) {
					throw invalidSearchFilter(filter, i, "emptyGroup", """
							The filter is not valid at character {0}: a group must have at least \
							one condition, such as (&(name=value)).""");
				}
				depth--;
				i++;
			} else if ( c == '(' && i + 1 < len && LogicOperator.forKey(filter.charAt(i + 1)) != null ) {
				depth++;
				groupEmpty = true;
				i = skipWhitespace(filter, i + 2);
				continue;
			} else if ( c == '(' ) {
				i = validateCondition(filter, i + 1);
			} else {
				throw invalidCondition(filter, i);
			}
			groupEmpty = false;
			complete = (depth == 0);
			i = skipWhitespace(filter, i);
		}
		if ( !complete ) {
			throw notClosed(filter);
		}
	}

	/**
	 * Validate a single condition.
	 * 
	 * @param filter
	 *        the filter
	 * @param start
	 *        the index after the opening parenthesis of the condition
	 * @return the index after the closing parenthesis
	 */
	private static int validateCondition(String filter, int start) {
		final int len = filter.length();
		int end = start;
		while ( end < len && filter.charAt(end) != '(' && filter.charAt(end) != ')' ) {
			end++;
		}
		if ( end == len ) {
			throw notClosed(filter);
		}
		final String condition = filter.substring(start, end).strip();
		if ( filter.charAt(end) == '(' && !condition.isEmpty() ) {
			throw invalidSearchFilter(filter, end, "parentheses", """
					The filter is not valid at character {0}: a name or value can not contain \
					parentheses.""");
		} else if ( !COMPARISON.matcher(condition).matches() ) {
			throw invalidCondition(filter, skipWhitespace(filter, start));
		}
		return end + 1;
	}

	private static int skipWhitespace(String s, int start) {
		int i = start;
		while ( i < s.length() && Character.isWhitespace(s.charAt(i)) ) {
			i++;
		}
		return i;
	}

	private static ValidationException invalidCondition(String filter, int index) {
		return invalidSearchFilter(filter, index, "condition", """
				The filter is not valid at character {0}: a condition must be in parentheses, with a \
				name, an operator, and a value, such as (name=value).""");
	}

	private static ValidationException notClosed(String filter) {
		return invalidSearchFilter(filter, filter.length(), "notClosed", """
				The filter is not valid: a closing parenthesis is missing at the end. An & in the \
				filter must be encoded as %26 in a URL.""");
	}

	private static ValidationException invalidSearchFilter(String filter, int index, String error,
			String message) {
		final Errors errors = new BindException(filter, "filter");
		errors.reject("error.searchFilter." + error, new Object[] { index + 1 }, message);
		return new ValidationException(errors);
	}

	/**
	 * Convert a search filter into a SQL JSON Path expression.
	 * 
	 * <p>
	 * An equal or not equal comparison with {@literal true} or {@literal false}
	 * applies to both a JSON boolean and the same text. A value in double
	 * quotes applies to text only, also if it looks like a boolean or number.
	 * </p>
	 * 
	 * <p>
	 * A property whose value has another type than the one it is compared with
	 * does not match, so it does match a not equal comparison, and when the
	 * comparison is negated. A property that does not exist matches only when
	 * the comparison is negated.
	 * </p>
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
	 * <p>
	 * Comparing values of different types is neither true nor false in SQL JSON
	 * Path, and negating that does not change it. An {@code exists} is always
	 * true or false, so anything that is negated is put in one.
	 * </p>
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
			return "!exists (@ ? (" + result + "))";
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
		if ( op == CompareOperator.NOT_EQUAL ) {
			return "exists (" + property + " ? (!exists (@ ? (" + sqlJsonPathItemEqual(text) + "))))";
		} else if ( op == CompareOperator.EQUAL && isBoolean(text) ) {
			return "exists (" + property + " ? (" + sqlJsonPathItemEqual(text) + "))";
		}
		return property + switch (op) {
			case APPROX, OVERLAP -> " like_regex " + jsonString(unquoted(text));
			// the q flag matches the text as it is, not as a regular expression
			case SUBSTRING -> " like_regex " + jsonString(unquoted(text)) + " flag \"q\"";
			case SUBSTRING_AT_START -> " starts with " + jsonString(unquoted(text));
			case EQUAL -> " == " + jsonValue(text);
			case GREATER_THAN -> " > " + jsonValue(text);
			case GREATER_THAN_EQUAL -> " >= " + jsonValue(text);
			case LESS_THAN -> " < " + jsonValue(text);
			case LESS_THAN_EQUAL -> " <= " + jsonValue(text);
			case NOT_EQUAL, PRESENT -> throw new IllegalStateException("Handled above.");
		};
	}

	/**
	 * Create a SQL JSON Path predicate for the current item being equal to a
	 * value, where a boolean is equal to both a JSON boolean and the same text.
	 */
	private static String sqlJsonPathItemEqual(String text) {
		final String predicate = "@ == " + jsonValue(text);
		return (isBoolean(text) ? "@ == " + text + " || " + predicate : predicate);
	}

	private static boolean isBoolean(String text) {
		return text.equals("true") || text.equals("false");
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
