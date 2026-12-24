/* ==================================================================
 * AntPatternUtils.java - 24/12/2026 10:57:05 am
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

package net.solarnetwork.central.support;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Utilities for Ant-style path patterns, like the source ID patterns of a
 * security policy.
 *
 * @author matt
 * @version 1.0
 */
public final class AntPatternUtils {

	private AntPatternUtils() {
		// not available
	}

	/**
	 * Test if a pattern matches every path that another pattern can match.
	 *
	 * <p>
	 * For example {@code /a/**} covers {@code /a/*}, which covers
	 * {@code /a/b?}. This is different from matching {@code other} as if it was
	 * a path: the pattern {@code *} matches the text {@code **}, but does not
	 * match everything the pattern {@code **} does.
	 * </p>
	 *
	 * <p>
	 * A {@code true} result can be relied on. Some unusual patterns might not
	 * be recognized as covered even though they are.
	 * </p>
	 *
	 * @param pattern
	 *        the pattern to test
	 * @param other
	 *        the pattern, or path, that {@code pattern} must cover
	 * @return {@code true} if {@code pattern} matches everything {@code other}
	 *         can match
	 */
	public static boolean covers(String pattern, String other) {
		// like when matching paths, both must agree on the leading separator
		return pattern.startsWith("/") == other.startsWith("/")
				&& covers(List.of(pattern.split("/", -1)), List.of(other.split("/", -1)), "**", "*",
						AntPatternUtils::segmentCovers);
	}

	private static boolean segmentCovers(String pattern, String other) {
		return covers(pattern.codePoints().boxed().toList(), other.codePoints().boxed().toList(),
				(int) '*', (int) '?', Integer::equals);
	}

	/**
	 * Test if the tokens of a pattern cover the tokens of another pattern.
	 *
	 * <p>
	 * This works the same for the segments of a path as for the characters of a
	 * segment. A token of the other pattern stands for everything it can match,
	 * so {@code many} is only covered if both nothing and any number of tokens
	 * are covered.
	 * </p>
	 *
	 * @param <T>
	 *        the token type
	 * @param pattern
	 *        the tokens of the pattern to test
	 * @param other
	 *        the tokens that must be covered
	 * @param many
	 *        the token that matches zero or more tokens
	 * @param one
	 *        the token that matches any one token
	 * @param covers
	 *        tests if any other pattern token covers a token that matches just
	 *        one token
	 * @return {@code true} if {@code pattern} covers {@code other}
	 */
	private static <T> boolean covers(List<T> pattern, List<T> other, T many, T one,
			BiPredicate<T, T> covers) {
		// "many, one" matches the same as "one, many", but only the latter shows
		// straight away that at least one token is needed, so use that
		final List<T> tokens = new ArrayList<>(pattern.size());
		for ( T token : pattern ) {
			final boolean afterMany = !tokens.isEmpty() && tokens.getLast().equals(many);
			if ( afterMany && token.equals(one) ) {
				tokens.add(tokens.size() - 1, one);
			} else if ( !afterMany || !token.equals(many) ) {
				tokens.add(token);
			}
		}

		// starting with nothing and adding other tokens from last to first, track if
		// they are covered by the pattern tokens from each position to the end
		final int size = tokens.size();
		boolean[] covered = new boolean[size + 1];
		covered[size] = true;
		if ( size > 0 && tokens.getLast().equals(many) ) {
			covered[size - 1] = true;
		}
		for ( T token : other.reversed() ) {
			final boolean repeats = token.equals(many);
			final T single = (repeats ? one : token);
			final boolean[] result = new boolean[size + 1];
			boolean singleCovered = false;
			for ( int i = size - 1; i >= 0; i-- ) {
				if ( tokens.get(i).equals(many) ) {
					// matches the token, or nothing and so leaves it to what follows
					singleCovered = singleCovered || covered[i];
				} else {
					singleCovered = (tokens.get(i).equals(one) || covers.test(tokens.get(i), single))
							&& (repeats ? result[i + 1] : covered[i + 1]);
				}
				// a token that repeats can also match nothing
				result[i] = singleCovered && (!repeats || covered[i]);
			}
			covered = result;
		}
		return covered[0];
	}

}
