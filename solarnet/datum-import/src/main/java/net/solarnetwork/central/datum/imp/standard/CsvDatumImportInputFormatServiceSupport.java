/* ==================================================================
 * CsvDatumImportInputFormatServiceSupport.java - 7/11/2018 1:10:45 PM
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

import java.util.Map;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.beans.PropertyAccessException;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.beans.PropertyBatchUpdateException;
import org.springframework.validation.Errors;
import net.solarnetwork.central.datum.imp.domain.InputConfiguration;
import net.solarnetwork.central.datum.imp.support.BaseDatumImportInputFormatService;
import net.solarnetwork.util.ClassUtils;

/**
 * Support class for CSV based import format services.
 * 
 * @author matt
 * @version 1.1
 */
public abstract class CsvDatumImportInputFormatServiceSupport extends BaseDatumImportInputFormatService {

	/**
	 * Constructor.
	 * 
	 * @param id
	 *        the service identifier
	 */
	public CsvDatumImportInputFormatServiceSupport(String id) {
		super(id);
		setInputContentType("text/csv");
		setInputFilenameExtension("csv");
	}

	/**
	 * Configure properties from an input configuration.
	 *
	 * <p>
	 * Settings that are not known, or have a value of the wrong type, are
	 * ignored.
	 * </p>
	 *
	 * @param <T>
	 *        the properties type
	 * @param props
	 *        the properties to configure
	 * @param config
	 *        the configuration
	 * @return the given {@code props}
	 * @since 1.1
	 */
	protected static <T extends CsvDatumImportInputProperties> T configure(T props,
			InputConfiguration config) {
		ClassUtils.setBeanProperties(props, config.getServiceProperties(), true);
		if ( config.getTimeZoneId() != null ) {
			props.setTimeZoneId(config.getTimeZoneId());
		}
		return props;
	}

	/**
	 * Validate the settings of an input configuration.
	 *
	 * @param props
	 *        the properties to validate the settings with
	 * @param config
	 *        the configuration to validate
	 * @param errors
	 *        the errors to add to
	 * @since 1.1
	 */
	protected static void validate(CsvDatumImportInputProperties props, InputConfiguration config,
			Errors errors) {
		// an import ignores values of the wrong type and uses the default, so look for them here
		final Map<String, ?> settings = config.getServiceProperties();
		if ( settings != null ) {
			try {
				PropertyAccessorFactory.forBeanPropertyAccess(props)
						.setPropertyValues(new MutablePropertyValues(settings), true, true);
			} catch ( PropertyBatchUpdateException e ) {
				for ( PropertyAccessException pae : e.getPropertyAccessExceptions() ) {
					final String key = pae.getPropertyName();
					if ( key != null ) {
						CsvDatumImportInputProperties.rejectSetting(errors, key,
								"headerRowCount".equals(key) ? "Skip Rows" : key, pae.getValue());
					}
				}
			}
		}
		configure(props, config).validate(errors);
	}

}
