/* ==================================================================
 * BasicCsvDatumImportInputProperties.java - 7/11/2018 8:07:27 PM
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

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.validation.Errors;
import net.solarnetwork.settings.SettingSpecifier;
import net.solarnetwork.settings.support.BasicTextFieldSettingSpecifier;

/**
 * Service properties for basic CSV based datum import.
 *
 * @author matt
 * @version 1.2
 */
public class BasicCsvDatumImportInputProperties extends CsvDatumImportInputProperties {

	/** The default instantaneous JSON column: {@literal 4}. */
	public static final Integer DEFAULT_INSTANTANEOUS_DATA_COLUMN = 4;

	/** The default accumulating JSON column: {@literal 5}. */
	public static final Integer DEFAULT_ACCUMULATING_DATA_COLUMN = 5;

	/** The default status JSON column: {@literal 6}. */
	public static final Integer DEFAULT_STATUS_DATA_COLUMN = 6;

	/** The default tag JSON column: {@literal 7}. */
	public static final Integer DEFAULT_TAG_DATA_COLUMN = 7;

	private @Nullable String instantaneousDataColumn = DEFAULT_INSTANTANEOUS_DATA_COLUMN.toString();
	private @Nullable String accumulatingDataColumn = DEFAULT_ACCUMULATING_DATA_COLUMN.toString();
	private @Nullable String statusDataColumn = DEFAULT_STATUS_DATA_COLUMN.toString();
	private @Nullable String tagDataColumn = DEFAULT_TAG_DATA_COLUMN.toString();

	public static List<SettingSpecifier> getBasicCsvSettingSpecifiers() {
		List<SettingSpecifier> result = CsvDatumImportInputProperties.getCsvSettingSpecifiers();

		result.add(new BasicTextFieldSettingSpecifier("instantaneousDataColumn",
				DEFAULT_INSTANTANEOUS_DATA_COLUMN.toString()));
		result.add(new BasicTextFieldSettingSpecifier("accumulatingDataColumn",
				DEFAULT_ACCUMULATING_DATA_COLUMN.toString()));
		result.add(new BasicTextFieldSettingSpecifier("statusDataColumn",
				DEFAULT_STATUS_DATA_COLUMN.toString()));
		result.add(
				new BasicTextFieldSettingSpecifier("tagDataColumn", DEFAULT_TAG_DATA_COLUMN.toString()));

		return result;
	}

	@Override
	public boolean isValid() {
		boolean valid = super.isValid();
		if ( valid ) {
			// at least one data column must be present
			valid = (isValidColumnsReference(instantaneousDataColumn)
					|| isValidColumnsReference(accumulatingDataColumn)
					|| isValidColumnsReference(statusDataColumn));
		}
		return valid;
	}

	@Override
	public void validate(Errors errors) {
		super.validate(errors);
		if ( !isColumn(instantaneousDataColumn()) && !isColumn(accumulatingDataColumn())
				&& !isColumn(statusDataColumn()) ) {
			errors.reject("error.import.csv.dataColumns.required", null,
					"At least one Instantaneous, Accumulating, or Status Data Column setting is required.");
		}
	}

	private static boolean isColumn(@Nullable Integer column) {
		return column != null && column > 0;
	}

	@Override
	public Map<String, Object> toServiceProperties() {
		Map<String, Object> result = super.toServiceProperties();
		if ( isValidColumnsReference(instantaneousDataColumn) ) {
			result.put("instantaneousDataColumn", instantaneousDataColumn);
		}
		if ( isValidColumnsReference(accumulatingDataColumn) ) {
			result.put("accumulatingDataColumn", accumulatingDataColumn);
		}
		if ( isValidColumnsReference(statusDataColumn) ) {
			result.put("statusDataColumn", statusDataColumn);
		}
		if ( isValidColumnsReference(tagDataColumn) ) {
			result.put("tagDataColumn", tagDataColumn);
		}
		return result;
	}

	public final @Nullable Integer instantaneousDataColumn() {
		try {
			return CsvUtils.parseColumnReference(instantaneousDataColumn);
		} catch ( IllegalArgumentException | NullPointerException e ) {
			return null;
		}
	}

	public final @Nullable String getInstantaneousDataColumn() {
		return instantaneousDataColumn;
	}

	public final void setInstantaneousDataColumn(@Nullable String instantaneousDataColumn) {
		this.instantaneousDataColumn = instantaneousDataColumn;
	}

	public final @Nullable Integer accumulatingDataColumn() {
		try {
			return CsvUtils.parseColumnReference(accumulatingDataColumn);
		} catch ( IllegalArgumentException | NullPointerException e ) {
			return null;
		}
	}

	public final @Nullable String getAccumulatingDataColumn() {
		return accumulatingDataColumn;
	}

	public final void setAccumulatingDataColumn(@Nullable String accumulatingDataColumn) {
		this.accumulatingDataColumn = accumulatingDataColumn;
	}

	public final @Nullable Integer statusDataColumn() {
		try {
			return CsvUtils.parseColumnReference(statusDataColumn);
		} catch ( IllegalArgumentException | NullPointerException e ) {
			return null;
		}
	}

	public final @Nullable String getStatusDataColumn() {
		return statusDataColumn;
	}

	public final void setStatusDataColumn(@Nullable String statusDataColumn) {
		this.statusDataColumn = statusDataColumn;
	}

	public final @Nullable Integer tagDataColumn() {
		try {
			return CsvUtils.parseColumnReference(tagDataColumn);
		} catch ( IllegalArgumentException | NullPointerException e ) {
			return null;
		}
	}

	public final @Nullable String getTagDataColumn() {
		return tagDataColumn;
	}

	public final void setTagDataColumn(@Nullable String tagDataColumn) {
		this.tagDataColumn = tagDataColumn;
	}

}
