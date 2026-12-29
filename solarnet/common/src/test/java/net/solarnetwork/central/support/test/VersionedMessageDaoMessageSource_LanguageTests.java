/* ==================================================================
 * VersionedMessageDaoMessageSource_LanguageTests.java - 30/12/2026 10:12:41 AM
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

import static net.solarnetwork.central.dao.VersionedMessageDao.VERSION_KEY;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.dao.VersionedMessageDao;
import net.solarnetwork.central.support.SimpleCache;
import net.solarnetwork.central.support.VersionedMessageDaoMessageSource;

/**
 * Test cases for the languages of the {@link VersionedMessageDaoMessageSource}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class VersionedMessageDaoMessageSource_LanguageTests {

	private static final String[] BUNDLES = new String[] { "foo" };
	private static final Instant VERSION = Instant.parse("2026-12-01T00:00:00Z");
	private static final String EN_VERSION = "2023-01-01T00:00:00Z";

	@Mock
	private VersionedMessageDao dao;

	/** The messages of each locale that has any. */
	private Map<String, Map<String, String>> messages;

	private VersionedMessageDaoMessageSource source;

	@BeforeEach
	public void setup() {
		messages = new HashMap<>(4);
		messages.put("en", Map.of(VERSION_KEY, EN_VERSION, "hello", "Hello", "bye", "Bye", "total",
				"Total {0,number}"));
		given(dao.findMessages(eq(VERSION), eq(BUNDLES), any())).willAnswer(invocation -> {
			final Map<String, String> found = messages.get(invocation.<String> getArgument(2));
			if ( found == null ) {
				return null;
			}
			final var result = new Properties();
			result.putAll(found);
			return result;
		});
		source = new VersionedMessageDaoMessageSource(dao, BUNDLES, VERSION, new SimpleCache<>("Test"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "de", "de-DE", "es-419", "zh-Hant-TW", "und" })
	public void noMessagesInLanguage(String languageTag) {
		// GIVEN
		final Locale locale = Locale.forLanguageTag(languageTag);

		// WHEN
		final String result = source.getMessage("hello", null, null, locale);
		final Properties props = source.propertiesForLocale(locale);

		// THEN
		// @formatter:off
		then(result)
			.as("English message used")
			.isEqualTo("Hello")
			;
		then(props)
			.as("All English messages provided")
			.isEqualTo(source.propertiesForLocale(Locale.ENGLISH))
			.as("Version of English messages provided")
			.containsEntry(VERSION_KEY, EN_VERSION)
			;
		// @formatter:on
	}

	@Test
	public void noMessagesInLanguage_argumentsInLanguage() {
		// WHEN
		final String result = source.getMessage("total", new Object[] { new BigDecimal("1234.5") }, null,
				Locale.GERMANY);

		// THEN
		// @formatter:off
		then(result)
			.as("English message used, with the number in the format of the requested language")
			.isEqualTo("Total 1.234,5")
			;
		// @formatter:on
	}

	@Test
	public void someMessagesInLanguage() {
		// GIVEN
		messages.put("de", Map.of("hello", "Hallo", "bye", "Tschüss"));
		messages.put("de_AT", Map.of("bye", "Servus"));

		// WHEN
		final Locale locale = Locale.forLanguageTag("de-AT");
		final Properties props = source.propertiesForLocale(locale);

		// THEN
		// @formatter:off
		then(props)
			.as("Message of the language used before the English one")
			.containsEntry("hello", "Hallo")
			.as("Message of the country used before the one of the language")
			.containsEntry("bye", "Servus")
			.as("English message used where the language has none")
			.containsEntry("total", "Total {0,number}")
			;
		then(source.getMessage("bye", null, null, locale))
			.as("Single message is the same")
			.isEqualTo("Servus")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "2021-01-01T00:00:00Z,2023-01-01T00:00:00Z",
			"2025-01-01T00:00:00Z,2025-01-01T00:00:00Z" })
	public void someMessagesInLanguage_version(String version, String expected) {
		// GIVEN
		messages.put("de", Map.of(VERSION_KEY, version, "hello", "Hallo"));

		// WHEN
		final String result = source.getMessage(VERSION_KEY, null, null, Locale.GERMANY);

		// THEN
		// @formatter:off
		then(result)
			.as("Version is the latest one of all provided messages")
			.isEqualTo(expected)
			;
		// @formatter:on
	}

	@Test
	public void cachedMessagesNotChanged() {
		// GIVEN
		messages.put("en_US", Map.of("hello", "Howdy"));
		messages.put("de", Map.of("hello", "Hallo"));
		messages.put("de_AT", Map.of("hello", "Servus"));

		// WHEN
		final String austrian = source.getMessage("hello", null, null, Locale.forLanguageTag("de-AT"));
		final String american = source.getMessage("hello", null, null, Locale.US);

		// THEN
		// @formatter:off
		then(austrian).as("Austrian message").isEqualTo("Servus");
		then(american).as("American message").isEqualTo("Howdy");
		then(source.getMessage("hello", null, null, Locale.GERMANY))
			.as("German message not changed by the Austrian one")
			.isEqualTo("Hallo")
			;
		then(source.getMessage("hello", null, null, Locale.UK))
			.as("English message not changed by the American or German ones")
			.isEqualTo("Hello")
			;
		// @formatter:on
	}

	@Test
	public void noMessages() {
		// GIVEN
		messages.clear();

		// WHEN
		final Properties props = source.propertiesForLocale(Locale.GERMANY);

		// THEN
		// @formatter:off
		then(props)
			.as("No messages available")
			.isNull()
			;
		then(source.getMessage("hello", null, "Default", Locale.GERMANY))
			.as("Default message used")
			.isEqualTo("Default")
			;
		// @formatter:on
	}

}
