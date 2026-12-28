/* ==================================================================
 * DatumImportInputFormatService.java - 6/11/2018 4:48:31 PM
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

package net.solarnetwork.central.datum.imp.biz;

import java.io.Closeable;
import java.io.IOException;
import org.jspecify.annotations.Nullable;
import org.springframework.validation.Errors;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.imp.domain.DatumImportResource;
import net.solarnetwork.central.datum.imp.domain.InputConfiguration;
import net.solarnetwork.service.ProgressListener;
import net.solarnetwork.settings.SettingSpecifierProvider;

/**
 * API for datum import format services.
 *
 * <p>
 * This API defines a service provider API that supports reading and parsing a
 * stream of datum objects from some other form, such as JSON, XML, or CSV.
 * </p>
 *
 * <p>
 * It is expected that by implementing {@link SettingSpecifierProvider} any
 * {@link net.solarnetwork.settings.KeyedSettingSpecifier} returned by
 * {@link SettingSpecifierProvider#getSettingSpecifiers()} defines a
 * configurable runtime property that can be used to pass required configuration
 * to the service in the form of property maps in the various methods defined in
 * this interface.
 * </p>
 *
 * @author matt
 * @version 2.1
 */
public interface DatumImportInputFormatService extends DatumImportService {

	/**
	 * Get an appropriate filename extension to use for this input format.
	 *
	 * @return the input extension, or {@code null} if not appropriate
	 */
	@Nullable
	String getInputFilenameExtension();

	/**
	 * Get an appropriate content type to use for this input format.
	 *
	 * @return the input content type, or {@code null} if not appropriate
	 */
	@Nullable
	String getInputContentType();

	/**
	 * Validate the settings of an input format, before they are saved or used.
	 *
	 * <p>
	 * This does not read any data. Only settings that an import can never work
	 * with should be rejected. This implementation does not reject anything.
	 * </p>
	 *
	 * @param config
	 *        the configuration to validate
	 * @param errors
	 *        the errors to add to, for settings this service can not support
	 * @since 2.1
	 */
	default void validate(InputConfiguration config, Errors errors) {
		// nothing to validate
	}

	/**
	 * A runtime context object for decoding datum from the input format
	 * supported by this service.
	 */
	interface ImportContext extends Closeable, Iterable<GeneralNodeDatum> {

	}

	/**
	 * Create an import context for decoding the data with.
	 *
	 * @param config
	 *        the configuration to create the context for
	 * @param resource
	 *        the resource to decode
	 * @param progressListener
	 *        the progress listener
	 * @return the context
	 * @throws IOException
	 *         if an IO error occurs
	 * @throws IllegalArgumentException
	 *         if {@code config} is not valid for any reason
	 */
	ImportContext createImportContext(InputConfiguration config, DatumImportResource resource,
			@Nullable ProgressListener<DatumImportService> progressListener) throws IOException;

	/**
	 * Create an import context for previewing the data with.
	 *
	 * <p>
	 * The context provides the same datum as an import would, but must not
	 * change anything, such as by storing or deleting data. This implementation
	 * calls
	 * {@link #createImportContext(InputConfiguration, DatumImportResource, ProgressListener)}.
	 * A service must override this method if its import context changes
	 * anything itself.
	 * </p>
	 *
	 * @param config
	 *        the configuration to create the context for
	 * @param resource
	 *        the resource to decode
	 * @param progressListener
	 *        the progress listener
	 * @return the context
	 * @throws IOException
	 *         if an IO error occurs
	 * @throws IllegalArgumentException
	 *         if {@code config} is not valid for any reason
	 * @since 2.1
	 */
	default ImportContext createPreviewContext(InputConfiguration config, DatumImportResource resource,
			@Nullable ProgressListener<DatumImportService> progressListener) throws IOException {
		return createImportContext(config, resource, progressListener);
	}

}
