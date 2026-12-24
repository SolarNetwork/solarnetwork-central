/* ==================================================================
 * AntPatternUtilsTests.java - 24/12/2026 10:57:05 am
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

package net.solarnetwork.central.support.test;

import static org.assertj.core.api.BDDAssertions.then;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.util.AntPathMatcher;
import net.solarnetwork.central.support.AntPatternUtils;

/**
 * Test cases for the {@link AntPatternUtils} class.
 *
 * @author matt
 * @version 1.0
 */
public class AntPatternUtilsTests {

	@ParameterizedTest
	@CsvSource(textBlock = """
			/a/b,         /a/b
			/a/*,         /a/*
			/a/*,         /a/b
			/a/*,         /a/?
			/a/*,         /a/b*c?
			/a/*,         /a/{b}
			/a/b*,        /a/b
			/a/b*,        /a/bc*
			/a/*b,        /a/*c*b
			/a/?,         /a/b
			/a/?,         /a/\uD83D\uDE00
			/a/?*,        /a/*?
			/a/*?,        /a/?*
			/a/**,        /a/*
			/a/**,        /a/*/*
			/a/**,        /a/**/b/**
			/a/**,        /a/**/**
			/a/**/**,     /a/**
			/a/**/b,      /a/b
			/a/**/b,      /a/*/**/b
			/a/**/b/**,   /a/c/b/*
			/a/*/**,      /a/**/*
			/a/*/**,      /a/**/b
			/a/**/*,      /a/*/**
			/a/**/*,      /a/b/**
			**,           a/**
			*/**,         a/**
			""")
	public void covers(String pattern, String other) {
		// @formatter:off
		then(AntPatternUtils.covers(pattern, other))
			.as("Pattern matches everything the other can match")
			.isTrue()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			/a/b,         /a/c
			/a/b,         /a/*
			/a/b,         /a/B
			/a/*,         /a
			/a/*,         /a/*/b
			/a/*,         /a/**
			/a/***,       /a/**
			/a/b*,        /a/*
			/a/?,         /a/*
			/a/?,         /a/??
			/a/?*,        /a/*
			/a/?*,        /a/b/*
			/a/??,        /a/\uD83D\uDE00
			/a/b?*,       /a/b*?*c*/d
			/a/**,        /**
			/a/**,        /b/**
			/a/**,        /ab/*
			/a/**/b,      /a/**
			/a/**/b,      /a/**/*
			/a/*/b,       /a/**/b
			/a/*/**,      /a/**
			/a/**/*,      /a/**
			/a/*,         /a/*/
			/a/*/,        /a/*
			/a/**,        a/**
			a/**,         /a/**
			**,           /a/**
			/**,          a/**
			""")
	public void covers_not(String pattern, String other) {
		// @formatter:off
		then(AntPatternUtils.covers(pattern, other))
			.as("Pattern does not match everything the other can match")
			.isFalse()
			;
		// @formatter:on
	}

	private static List<String> paths(String root, int depth, String... segments) {
		final List<String> result = new ArrayList<>(List.of(root));
		List<String> parents = List.of(root);
		for ( int i = 0; i < depth; i++ ) {
			final List<String> paths = new ArrayList<>();
			for ( String parent : parents ) {
				for ( String segment : segments ) {
					paths.add(parent + "/" + segment);
				}
			}
			result.addAll(paths);
			parents = paths;
		}
		return result;
	}

	/**
	 * Verify all combinations of short patterns, by comparing the paths they
	 * match.
	 */
	@Test
	public void covers_sameAsMatchingPaths() {
		// GIVEN
		final AntPathMatcher pathMatcher = new AntPathMatcher();
		final List<String> paths = paths("/r", 4, "a", "b", "ab", "ba", "abb");
		final Map<String, BitSet> patterns = new LinkedHashMap<>();
		for ( String pattern : paths("/r", 3, "a", "*", "**", "?", "a*", "*b", "??") ) {
			final BitSet matches = new BitSet(paths.size());
			for ( int i = 0; i < paths.size(); i++ ) {
				matches.set(i, pathMatcher.match(pattern, paths.get(i)));
			}
			patterns.put(pattern, matches);
		}

		// WHEN
		final List<String> wrong = new ArrayList<>();
		patterns.forEach((pattern, matches) -> {
			patterns.forEach((other, otherMatches) -> {
				final BitSet more = (BitSet) otherMatches.clone();
				more.andNot(matches);
				if ( AntPatternUtils.covers(pattern, other) != more.isEmpty() ) {
					wrong.add(pattern + (more.isEmpty() ? " covers " : " does not cover ") + other);
				}
			});
		});

		// THEN
		// @formatter:off
		then(wrong)
			.as("A pattern covers another only when it matches all the same paths")
			.isEmpty()
			;
		// @formatter:on
	}

}
