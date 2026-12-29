/* ==================================================================
 * VersionedMessageDaoMessageSource.java - 25/07/2020 10:06:54 AM
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.text.MessageFormat;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import javax.cache.Cache;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSource;
import org.springframework.context.support.AbstractMessageSource;
import net.solarnetwork.central.dao.VersionedMessageDao;
import net.solarnetwork.central.dao.VersionedMessageDao.VersionedMessages;

/**
 * {@link MessageSource} implementation that uses a {@link VersionedMessageDao}
 * to load messages.
 *
 * <p>
 * The messages of a locale are the ones of its language, its country, and the
 * complete locale, where the more specific ones are used first. If none of them
 * has a message then the {@link #FALLBACK_LOCALE} one is used. The arguments of
 * a message are always formatted for the requested locale.
 * </p>
 *
 * @author matt
 * @version 1.2
 * @since 2.6
 */
public class VersionedMessageDaoMessageSource extends AbstractMessageSource {

	/**
	 * The locale of the messages to use when a requested locale does not have a
	 * message.
	 *
	 * @since 1.2
	 */
	public static final Locale FALLBACK_LOCALE = Locale.ENGLISH;

	private final VersionedMessageDao dao;
	private final String[] bundleNames;
	private final Instant version;
	private final @Nullable Cache<String, VersionedMessages> cache;

	/**
	 * Constructor.
	 *
	 * @param dao
	 *        the DAO to use
	 * @param bundleNames
	 *        the bundle names
	 * @param version
	 *        the desired version; if {@code null} the system date will be used
	 * @param cache
	 *        the optional cache
	 * @throws IllegalArgumentException
	 *         if {@code dao} or {@code bundleNames} are {@code null}
	 */
	public VersionedMessageDaoMessageSource(VersionedMessageDao dao, String[] bundleNames,
			Instant version, @Nullable Cache<String, VersionedMessages> cache) {
		super();
		this.dao = requireNonNullArgument(dao, "dao");
		this.bundleNames = requireNonNullArgument(bundleNames, "bundleNames");

		this.version = (version != null ? version : Instant.now());
		this.cache = cache;
	}

	@Override
	protected @Nullable MessageFormat resolveCode(String code, Locale locale) {
		Properties props = propertiesForLocale(locale);
		if ( props == null ) {
			return null;
		}

		String msg = props.getProperty(code);
		if ( msg == null ) {
			return null;
		}
		return new MessageFormat(msg, locale);
	}

	private String cacheKey(String locale) {
		StringBuilder buf = new StringBuilder();
		for ( String bundleName : bundleNames ) {
			buf.append(bundleName).append('.');
		}
		buf.append(locale).append('.').append(version.toEpochMilli());
		return buf.toString();
	}

	/**
	 * Get a {@link Properties} object of all available messages for a given
	 * locale.
	 *
	 * <p>
	 * The {@link #FALLBACK_LOCALE} messages are included, for all messages that
	 * are not available for the given locale. The
	 * {@link VersionedMessageDao#VERSION_KEY} value is the latest version of
	 * all the included messages.
	 * </p>
	 *
	 * @param locale
	 *        the locale of the messages to get
	 * @return the properties or {@code null} if none available
	 */
	public @Nullable Properties propertiesForLocale(Locale locale) {
		// from least to most specific
		final Set<String> localeCodes = new LinkedHashSet<>(4);
		localeCodes.add(FALLBACK_LOCALE.toString());
		localeCodes.add(locale.getLanguage());
		if ( !locale.getCountry().isEmpty() ) {
			localeCodes.add(locale.getLanguage() + "_" + locale.getCountry());
		}
		localeCodes.add(locale.toString());

		Properties result = null;
		for ( String localeCode : localeCodes ) {
			final Properties props = (!localeCode.isEmpty() ? getPropsForLocale(localeCode) : null);
			if ( props != null ) {
				result = (result != null ? merge(result, props) : props);
			}
		}
		return result;
	}

	/**
	 * Merge messages into a new object.
	 *
	 * <p>
	 * The given objects are not changed, because they can be shared with other
	 * locales through the cache.
	 * </p>
	 *
	 * @param base
	 *        the messages to start with
	 * @param overrides
	 *        the messages to use instead of the ones in {@code base}
	 * @return the merged messages
	 */
	private static Properties merge(Properties base, Properties overrides) {
		final Properties result = new Properties();
		result.putAll(base);
		result.putAll(overrides);

		// versions are ISO 8601 timestamps in UTC, so their text order is their time order
		final String baseVersion = base.getProperty(VersionedMessageDao.VERSION_KEY);
		final String version = overrides.getProperty(VersionedMessageDao.VERSION_KEY);
		if ( baseVersion != null && version != null && baseVersion.compareTo(version) > 0 ) {
			result.setProperty(VersionedMessageDao.VERSION_KEY, baseVersion);
		}
		return result;
	}

	private @Nullable Properties getPropsForLocale(String locale) {
		// check cache first
		VersionedMessages msgs = null;
		String cacheKey = null;
		if ( cache != null ) {
			cacheKey = cacheKey(locale);
			msgs = cache.get(cacheKey);
		}
		if ( msgs == null ) {
			// try DAO
			Properties props = dao.findMessages(version, bundleNames, locale);

			// if not available, still cache the results
			if ( props == null ) {
				props = new Properties();
			}

			msgs = new VersionedMessages(version, bundleNames, locale, props);

			if ( cache != null ) {
				cache.putIfAbsent(cacheKey, msgs);
			}
		}
		return (msgs.getProperties().isEmpty() ? null : msgs.getProperties());
	}

}
