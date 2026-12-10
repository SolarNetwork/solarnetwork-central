/* ==================================================================
 * BasicDatumCriteria.java - 27/10/2020 7:42:38 am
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

package net.solarnetwork.central.datum.v2.dao;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import net.solarnetwork.central.common.dao.BasicCoreCriteria;
import net.solarnetwork.central.datum.domain.CombiningType;
import net.solarnetwork.central.datum.domain.DatumRollupType;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasMatchType;
import net.solarnetwork.dao.OptimizedQueryCriteria;
import net.solarnetwork.dao.PaginationCriteria;
import net.solarnetwork.dao.ReadingTypeCriteria;
import net.solarnetwork.dao.RecentCriteria;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;
import net.solarnetwork.domain.datum.DatumReadingType;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Basic implementation of {@link DatumCriteria}.
 *
 * @author matt
 * @version 1.8
 * @since 2.8
 */
public class BasicDatumCriteria extends BasicCoreCriteria implements DatumCriteria, AuditDatumCriteria,
		DatumAuxiliaryCriteria, ObjectDatumStreamAliasFilter, MaterializedViewCriteria {

	private UUID @Nullable [] streamIds;
	private @Nullable Instant startDate;
	private @Nullable Instant endDate;
	private @Nullable LocalDateTime localStartDate;
	private @Nullable LocalDateTime localEndDate;
	private boolean mostRecent = false;
	private boolean withoutTotalResultsCount = true;
	private boolean recalculateAggregate = false;
	private @Nullable Aggregation aggregation;
	private @Nullable Aggregation partialAggregation;
	private @Nullable DatumReadingType readingType;
	private @Nullable Period timeTolerance;
	private @Nullable ObjectDatumKind objectKind;
	private @Nullable Boolean includeStreamAliases;
	private @Nullable ObjectDatumStreamAliasMatchType streamAliasMatchType;

	private @Nullable DatumAuxiliaryType datumAuxiliaryType;

	private DatumRollupType @Nullable [] datumRollupTypes;

	private @Nullable CombiningType combiningType;
	private @Nullable Map<Long, Set<Long>> objectIdMappings;
	private @Nullable Map<String, Set<String>> sourceIdMappings;

	private String @Nullable [] propertyNames;
	private String @Nullable [] instantaneousPropertyNames;
	private String @Nullable [] accumulatingPropertyNames;
	private String @Nullable [] statusPropertyNames;

	/**
	 * Default constructor.
	 */
	public BasicDatumCriteria() {
		super();
	}

	/**
	 * Copy constructor.
	 *
	 * @param criteria
	 *        the criteria to copy
	 * @since 1.7
	 */
	public BasicDatumCriteria(PaginationCriteria criteria) {
		super();
		copyFrom(criteria);
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + Arrays.hashCode(datumRollupTypes);
		result = prime * result + Arrays.hashCode(streamIds);
		result = prime * result + Objects.hash(aggregation, combiningType, datumAuxiliaryType, endDate,
				localEndDate, localStartDate, mostRecent, objectIdMappings, objectKind,
				partialAggregation, readingType, sourceIdMappings, startDate, timeTolerance,
				withoutTotalResultsCount, includeStreamAliases, streamAliasMatchType,
				recalculateAggregate);
		result = prime * result + Arrays.hashCode(propertyNames);
		result = prime * result + Arrays.hashCode(instantaneousPropertyNames);
		result = prime * result + Arrays.hashCode(accumulatingPropertyNames);
		result = prime * result + Arrays.hashCode(statusPropertyNames);
		return result;
	}

	@Override
	public boolean equals(@Nullable Object obj) {
		if ( this == obj ) {
			return true;
		}
		if ( !super.equals(obj) || !(obj instanceof BasicDatumCriteria other) ) {
			return false;
		}
		// @formatter:off
		return aggregation == other.aggregation
				&& combiningType == other.combiningType
				&& datumAuxiliaryType == other.datumAuxiliaryType
				&& Arrays.equals(datumRollupTypes, other.datumRollupTypes)
				&& Objects.equals(endDate, other.endDate)
				&& Objects.equals(localEndDate, other.localEndDate)
				&& Objects.equals(localStartDate, other.localStartDate)
				&& mostRecent == other.mostRecent
				&& Objects.equals(objectIdMappings, other.objectIdMappings)
				&& objectKind == other.objectKind
				&& partialAggregation == other.partialAggregation
				&& readingType == other.readingType
				&& Objects.equals(sourceIdMappings, other.sourceIdMappings)
				&& Objects.equals(startDate, other.startDate)
				&& Arrays.equals(streamIds, other.streamIds)
				&& Objects.equals(timeTolerance, other.timeTolerance)
				&& withoutTotalResultsCount == other.withoutTotalResultsCount
				&& recalculateAggregate == other.recalculateAggregate
				&& Objects.equals(includeStreamAliases, other.includeStreamAliases)
				&& Objects.equals(streamAliasMatchType, other.streamAliasMatchType)
				&& Arrays.equals(propertyNames, other.propertyNames)
				&& Arrays.equals(instantaneousPropertyNames, other.instantaneousPropertyNames)
				&& Arrays.equals(accumulatingPropertyNames, other.accumulatingPropertyNames)
				&& Arrays.equals(statusPropertyNames, other.statusPropertyNames);
		// @formatter:on
	}

	/**
	 * Copy the properties of another criteria into this instance.
	 *
	 * <p>
	 * This method will test for conformance to all the various criteria
	 * interfaces implemented by this class, and copy those properties as well.
	 * </p>
	 *
	 * @param criteria
	 *        the criteria to copy
	 */
	@Override
	public void copyFrom(@Nullable PaginationCriteria criteria) {
		super.copyFrom(criteria);
		if ( criteria == null ) {
			return;
		}
		if ( criteria instanceof ObjectStreamCriteria c ) {
			setStreamIds(c.getStreamIds());
			setStartDate(c.getStartDate());
			setEndDate(c.getEndDate());
			setLocalStartDate(c.getLocalStartDate());
			setLocalEndDate(c.getLocalEndDate());
			setAggregation(c.getAggregation());
			setPartialAggregation(c.getPartialAggregation());
			setObjectKind(c.getObjectKind());
			setCombiningType(c.getCombiningType());
			setObjectIdMappings(c.getObjectIdMappings());
			setSourceIdMappings(c.getSourceIdMappings());
			setPropertyNames(c.getPropertyNames());
			setInstantaneousPropertyNames(c.getInstantaneousPropertyNames());
			setAccumulatingPropertyNames(c.getAccumulatingPropertyNames());
			setStatusPropertyNames(c.getStatusPropertyNames());
			setIncludeStreamAliases(c.getIncludeStreamAliases());
		}
		if ( criteria instanceof BasicDatumCriteria c ) {
			setMostRecent(c.isMostRecent());
			setWithoutTotalResultsCount(c.isWithoutTotalResultsCount());
			setRecalculateAggregate(c.isRecalculateAggregate());
			setIncludeStreamAliases(c.getIncludeStreamAliases());
			setReadingType(c.getReadingType());
			setTimeTolerance(c.getTimeTolerance());
			setDatumAuxiliaryType(c.getDatumAuxiliaryType());
			setDatumRollupTypes(c.getDatumRollupTypes());
			setStreamAliasMatchType(c.getStreamAliasMatchType());
		} else {
			if ( criteria instanceof RecentCriteria c ) {
				setMostRecent(c.isMostRecent());
			}
			if ( criteria instanceof OptimizedQueryCriteria c ) {
				setWithoutTotalResultsCount(c.isWithoutTotalResultsCount());
			}
			if ( criteria instanceof MaterializedViewCriteria c ) {
				setRecalculateAggregate(c.isRecalculateAggregate());
			}
			if ( criteria instanceof ReadingTypeCriteria c ) {
				setReadingType(c.getReadingType());
			}
			if ( criteria instanceof TimeToleranceCriteria c ) {
				setTimeTolerance(c.getTimeTolerance());
			}
			if ( criteria instanceof DatumAuxiliaryCriteria c ) {
				setDatumAuxiliaryType(c.getDatumAuxiliaryType());
			}
			if ( criteria instanceof DatumRollupCriteria c ) {
				setDatumRollupTypes(c.getDatumRollupTypes());
			}
			if ( criteria instanceof StreamAliasMatchCriteria c ) {
				setStreamAliasMatchType(c.getStreamAliasMatchType());
			}
		}
	}

	/**
	 * Create a copy of a criteria.
	 *
	 * @param criteria
	 *        the criteria to copy
	 * @return the copy
	 */
	public static BasicDatumCriteria copy(@Nullable ObjectStreamCriteria criteria) {
		BasicDatumCriteria c = new BasicDatumCriteria();
		c.copyFrom(criteria);
		return c;
	}

	@Override
	public BasicDatumCriteria clone() {
		return (BasicDatumCriteria) super.clone();
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("BasicDatumCriteria{");
		if ( getNodeIds() != null ) {
			builder.append("nodeIds=");
			builder.append(Arrays.toString(getNodeIds()));
			builder.append(", ");
		}
		if ( getSourceIds() != null ) {
			builder.append("sourceIds=");
			builder.append(Arrays.toString(getSourceIds()));
			builder.append(", ");
		}
		if ( getUserIds() != null ) {
			builder.append("userIds=");
			builder.append(Arrays.toString(getUserIds()));
			builder.append(", ");
		}
		if ( streamIds != null ) {
			builder.append("streamIds=");
			builder.append(Arrays.toString(streamIds));
			builder.append(", ");
		}
		if ( startDate != null ) {
			builder.append("startDate=");
			builder.append(startDate);
			builder.append(", ");
		}
		if ( endDate != null ) {
			builder.append("endDate=");
			builder.append(endDate);
			builder.append(", ");
		}
		if ( localStartDate != null ) {
			builder.append("localStartDate=");
			builder.append(localStartDate);
			builder.append(", ");
		}
		if ( localEndDate != null ) {
			builder.append("localEndDate=");
			builder.append(localEndDate);
			builder.append(", ");
		}
		if ( mostRecent ) {
			builder.append("mostRecent=true, ");
		}
		if ( recalculateAggregate ) {
			builder.append("recalculateAggregate=true, ");
		}
		if ( aggregation != null ) {
			builder.append("aggregation=");
			builder.append(aggregation);
			builder.append(", ");
		}
		if ( partialAggregation != null ) {
			builder.append("partialAggregation=");
			builder.append(partialAggregation);
			builder.append(", ");
		}
		if ( datumRollupTypes != null ) {
			builder.append("datumRollupTypes=");
			builder.append(Arrays.toString(datumRollupTypes));
			builder.append(", ");
		}
		if ( readingType != null ) {
			builder.append("readingType=");
			builder.append(readingType);
			builder.append(", ");
		}
		if ( propertyNames != null ) {
			builder.append("propertyNames=");
			builder.append(Arrays.toString(propertyNames));
			builder.append(", ");
		}
		if ( instantaneousPropertyNames != null ) {
			builder.append("instantaneousPropertyNames=");
			builder.append(Arrays.toString(instantaneousPropertyNames));
			builder.append(", ");
		}
		if ( accumulatingPropertyNames != null ) {
			builder.append("accumulatingPropertyNames=");
			builder.append(Arrays.toString(accumulatingPropertyNames));
			builder.append(", ");
		}
		if ( statusPropertyNames != null ) {
			builder.append("accumulatingPropertyNames=");
			builder.append(Arrays.toString(accumulatingPropertyNames));
			builder.append(", ");
		}
		builder.append("}");
		return builder.toString();
	}

	@Override
	public boolean hasAnyCriteria() {
		// @formatter:off
		return     super.hasAnyCriteria()
				|| (accumulatingPropertyNames != null && accumulatingPropertyNames.length > 0)
				|| aggregation != null
				|| combiningType != null
				|| datumAuxiliaryType != null
				|| (datumRollupTypes != null && datumRollupTypes.length > 0)
				|| endDate != null
				|| (instantaneousPropertyNames != null && instantaneousPropertyNames.length > 0)
				|| localEndDate != null
				|| localStartDate != null
				|| mostRecent
				|| (objectIdMappings != null && !objectIdMappings.isEmpty())
				|| objectKind != null
				|| partialAggregation != null
				|| (propertyNames != null && propertyNames.length > 0)
				|| readingType != null
				|| (sourceIdMappings != null && !sourceIdMappings.isEmpty())
				|| startDate != null
				|| (statusPropertyNames != null && statusPropertyNames.length > 0)
				|| (streamIds != null && streamIds.length > 0)
				|| timeTolerance != null
				// withoutTotalResultsCount, includeStreamAliases, recalculateAggregate ignored
				;
		// @formatter:on
	}

	@Override
	public final @Nullable Instant getStartDate() {
		return startDate;
	}

	/**
	 * Set the start date.
	 *
	 * @param startDate
	 *        the date to set
	 */
	public final void setStartDate(@Nullable Instant startDate) {
		this.startDate = startDate;
	}

	@Override
	public final @Nullable Instant getEndDate() {
		return endDate;
	}

	/**
	 * Set the end date.
	 *
	 * @param endDate
	 *        the date to set
	 */
	public final void setEndDate(@Nullable Instant endDate) {
		this.endDate = endDate;
	}

	@Override
	public final @Nullable LocalDateTime getLocalStartDate() {
		return localStartDate;
	}

	/**
	 * Set the local start date.
	 *
	 * @param localStartDate
	 *        the date to set
	 */
	public final void setLocalStartDate(@Nullable LocalDateTime localStartDate) {
		this.localStartDate = localStartDate;
	}

	@Override
	public final @Nullable LocalDateTime getLocalEndDate() {
		return localEndDate;
	}

	/**
	 * Set the local end date.
	 *
	 * @param localEndDate
	 *        the date to set
	 */
	public final void setLocalEndDate(@Nullable LocalDateTime localEndDate) {
		this.localEndDate = localEndDate;
	}

	@JsonIgnore
	@Override
	public final @Nullable UUID getStreamId() {
		return (streamIds != null && streamIds.length > 0 ? streamIds[0] : null);
	}

	/**
	 * Set a single stream ID.
	 *
	 * <p>
	 * This will completely replace any existing {@code streamIds} value with a
	 * new array with a single value.
	 * </p>
	 *
	 * @param streamId
	 *        the stream ID to set
	 */
	@SuppressWarnings("InvalidParam")
	@JsonSetter
	public final void setStreamId(@Nullable UUID streamId) {
		setStreamIds(streamId == null ? null : new UUID[] { streamId });
	}

	@Override
	public final UUID @Nullable [] getStreamIds() {
		return streamIds;
	}

	/**
	 * Set the stream IDs.
	 *
	 * @param streamIds
	 *        the location IDs to set
	 */
	public final void setStreamIds(UUID @Nullable [] streamIds) {
		this.streamIds = streamIds;
	}

	@Override
	public final boolean isMostRecent() {
		return mostRecent;
	}

	/**
	 * Set the "most recent" flag.
	 *
	 * @param mostRecent
	 *        the "most recent" flag to set
	 */
	public final void setMostRecent(boolean mostRecent) {
		this.mostRecent = mostRecent;
	}

	/**
	 * Toggle the "without total results" mode.
	 *
	 * @param mode
	 *        the mode to set
	 */
	public final void setWithoutTotalResultsCount(boolean mode) {
		this.withoutTotalResultsCount = mode;
	}

	@Override
	public final boolean isWithoutTotalResultsCount() {
		return withoutTotalResultsCount;
	}

	/**
	 * Set the "recalculate aggregate" flag.
	 *
	 * @param recalculateAggregate
	 *        {@code true} to compute aggregates from the datum rather than read
	 *        stored aggregates
	 * @since 1.8
	 * @see MaterializedViewCriteria#isRecalculateAggregate()
	 */
	public final void setRecalculateAggregate(boolean recalculateAggregate) {
		this.recalculateAggregate = recalculateAggregate;
	}

	/**
	 * {@inheritDoc}
	 *
	 * @since 1.8
	 */
	@Override
	public final boolean isRecalculateAggregate() {
		return recalculateAggregate;
	}

	@Override
	public final @Nullable Aggregation getAggregation() {
		return aggregation;
	}

	/**
	 * Set the aggregation level to use.
	 *
	 * @param aggregation
	 *        the aggregation to set
	 */
	public final void setAggregation(@Nullable Aggregation aggregation) {
		this.aggregation = aggregation;
	}

	@Override
	public final @Nullable Aggregation getPartialAggregation() {
		return partialAggregation;
	}

	/**
	 * Set the partial aggregation to include.
	 *
	 * @param partialAggregation
	 *        the partialAggregation to set
	 */
	public final void setPartialAggregation(@Nullable Aggregation partialAggregation) {
		this.partialAggregation = partialAggregation;
	}

	@JsonIgnore
	@Override
	public final @Nullable DatumRollupType getDatumRollupType() {
		DatumRollupType[] types = getDatumRollupTypes();
		return types != null && types.length > 0 ? types[0] : null;
	}

	/**
	 * Set a single datum rollup type.
	 *
	 * <p>
	 * This is a convenience method for requests that use a single rollup type
	 * at a time. The type is still stored on the {@code datumRollupTypes}
	 * array, as the first value. Calling this method replaces any existing
	 * {@code datumRollupTypes} value with a new array containing just the value
	 * passed into this method.
	 * </p>
	 *
	 * @param type
	 *        the type to set
	 * @since 1.3
	 */
	@JsonSetter
	public final void setDatumRollupType(@Nullable DatumRollupType type) {
		setDatumRollupTypes(type == null ? null : new DatumRollupType[] { type });
	}

	@Override
	public final DatumRollupType @Nullable [] getDatumRollupTypes() {
		return datumRollupTypes;
	}

	/**
	 * Set the datum rollup types.
	 *
	 * @param datumRollupTypes
	 *        the types to set
	 */
	public final void setDatumRollupTypes(DatumRollupType @Nullable [] datumRollupTypes) {
		this.datumRollupTypes = datumRollupTypes;
	}

	@Override
	public final @Nullable DatumReadingType getReadingType() {
		return readingType;
	}

	/**
	 * Set the reading type.
	 *
	 * @param readingType
	 *        the type to set
	 */
	public final void setReadingType(@Nullable DatumReadingType readingType) {
		this.readingType = readingType;
	}

	@Override
	public final @Nullable Period getTimeTolerance() {
		return timeTolerance;
	}

	/**
	 * Set the time tolerance.
	 *
	 * @param timeTolerance
	 *        the period to set
	 */
	public final void setTimeTolerance(@Nullable Period timeTolerance) {
		this.timeTolerance = timeTolerance;
	}

	@Override
	public final @Nullable ObjectDatumKind getObjectKind() {
		return objectKind;
	}

	/**
	 * Set the object kind.
	 *
	 * @param objectKind
	 *        the object kind to set
	 */
	public final void setObjectKind(@Nullable ObjectDatumKind objectKind) {
		this.objectKind = objectKind;
	}

	@Override
	public final @Nullable DatumAuxiliaryType getDatumAuxiliaryType() {
		return datumAuxiliaryType;
	}

	/**
	 * Set the datum auxiliary type.
	 *
	 * @param datumAuxiliaryType
	 *        the type to set
	 */
	public final void setDatumAuxiliaryType(@Nullable DatumAuxiliaryType datumAuxiliaryType) {
		this.datumAuxiliaryType = datumAuxiliaryType;
	}

	@Override
	public final @Nullable CombiningType getCombiningType() {
		return combiningType;
	}

	/**
	 * Set the combining type.
	 *
	 * @param combiningType
	 *        the type to set
	 */
	public final void setCombiningType(@Nullable CombiningType combiningType) {
		this.combiningType = combiningType;
	}

	@Override
	public final @Nullable Map<Long, Set<Long>> getObjectIdMappings() {
		return objectIdMappings;
	}

	/**
	 * Set the object ID mappings.
	 *
	 * @param objectIdMappings
	 *        the objectIdMappings to set
	 */
	public final void setObjectIdMappings(@Nullable Map<Long, Set<Long>> objectIdMappings) {
		this.objectIdMappings = objectIdMappings;
	}

	/**
	 * Set the object ID mappings as an encoded string array.
	 *
	 * @param mappings
	 *        the mapping values
	 * @see ObjectMappingCriteria#mappingsFrom(String[])
	 */
	public final void setObjectIdMaps(String @Nullable [] mappings) {
		setObjectIdMappings(ObjectMappingCriteria.mappingsFrom(mappings));
	}

	@Override
	public final @Nullable Map<String, Set<String>> getSourceIdMappings() {
		return sourceIdMappings;
	}

	/**
	 * Set the source ID mappings.
	 *
	 * @param sourceIdMappings
	 *        the sourceIdMappings to set
	 */
	public final void setSourceIdMappings(@Nullable Map<String, Set<String>> sourceIdMappings) {
		this.sourceIdMappings = sourceIdMappings;
	}

	/**
	 * Set the source ID mappings as an encoded string array.
	 *
	 * @param mappings
	 *        the mapping values
	 * @see SourceMappingCriteria#mappingsFrom(String[])
	 */
	public final void setSourceIdMaps(String @Nullable [] mappings) {
		setSourceIdMappings(SourceMappingCriteria.mappingsFrom(mappings));
	}

	@JsonIgnore
	@Override
	public final @Nullable String getPropertyName() {
		return DatumCriteria.super.getPropertyName();
	}

	/**
	 * Set a single property name.
	 *
	 * <p>
	 * This is a convenience method for requests that use a single property name
	 * at a time. The name is still stored on the {@code propertyNames} array,
	 * as the first value. Calling this method replaces any existing
	 * {@code propertyNames} value with a new array containing just the name
	 * passed into this method.
	 * </p>
	 *
	 * @param name
	 *        the name to set
	 * @since 1.2
	 */
	@JsonSetter
	public final void setPropertyName(@Nullable String name) {
		setPropertyNames(name == null ? null : new String[] { name });
	}

	@Override
	public final String @Nullable [] getPropertyNames() {
		return propertyNames;
	}

	/**
	 * Set the property names.
	 *
	 * @param propertyNames
	 *        the names to set
	 * @since 1.2
	 */
	public final void setPropertyNames(String @Nullable [] propertyNames) {
		this.propertyNames = propertyNames;
	}

	@JsonIgnore
	@Override
	public final @Nullable String getInstantaneousPropertyName() {
		return DatumCriteria.super.getInstantaneousPropertyName();
	}

	/**
	 * Set a single instantaneous property name.
	 *
	 * <p>
	 * This is a convenience method for requests that use a single property name
	 * at a time. The name is still stored on the
	 * {@code instantaneousPropertyNames} array, as the first value. Calling
	 * this method replaces any existing {@code instantaneousPropertyNames}
	 * value with a new array containing just the name passed into this method.
	 * </p>
	 *
	 * @param name
	 *        the name to set
	 * @since 1.2
	 */
	@JsonSetter
	public final void setInstantaneousPropertyName(@Nullable String name) {
		setInstantaneousPropertyNames(name == null ? null : new String[] { name });
	}

	@Override
	public final String @Nullable [] getInstantaneousPropertyNames() {
		return instantaneousPropertyNames;
	}

	/**
	 * Set the instantaneous property names.
	 *
	 * @param instantaneousPropertyNames
	 *        the names to set
	 * @since 1.2
	 */
	public final void setInstantaneousPropertyNames(String @Nullable [] instantaneousPropertyNames) {
		this.instantaneousPropertyNames = instantaneousPropertyNames;
	}

	@JsonIgnore
	@Override
	public final @Nullable String getAccumulatingPropertyName() {
		return DatumCriteria.super.getAccumulatingPropertyName();
	}

	/**
	 * Set a single accumulating property name.
	 *
	 * <p>
	 * This is a convenience method for requests that use a single property name
	 * at a time. The name is still stored on the
	 * {@code accumulatingPropertyNames} array, as the first value. Calling this
	 * method replaces any existing {@code accumulatingPropertyNames} value with
	 * a new array containing just the name passed into this method.
	 * </p>
	 *
	 * @param name
	 *        the name to set
	 * @since 1.2
	 */
	@JsonSetter
	public final void setAccumulatingPropertyName(@Nullable String name) {
		setAccumulatingPropertyNames(name == null ? null : new String[] { name });
	}

	@Override
	public final String @Nullable [] getAccumulatingPropertyNames() {
		return accumulatingPropertyNames;
	}

	/**
	 * Set the accumulating property names.
	 *
	 * @param accumulatingPropertyNames
	 *        the names to set
	 * @since 1.2
	 */
	public final void setAccumulatingPropertyNames(String @Nullable [] accumulatingPropertyNames) {
		this.accumulatingPropertyNames = accumulatingPropertyNames;
	}

	@JsonIgnore
	@Override
	public final @Nullable String getStatusPropertyName() {
		return DatumCriteria.super.getStatusPropertyName();
	}

	/**
	 * Set a single status property name.
	 *
	 * <p>
	 * This is a convenience method for requests that use a single property name
	 * at a time. The name is still stored on the {@code statusPropertyNames}
	 * array, as the first value. Calling this method replaces any existing
	 * {@code statusPropertyNames} value with a new array containing just the
	 * name passed into this method.
	 * </p>
	 *
	 * @param name
	 *        the name to set
	 * @since 1.2
	 */
	@JsonSetter
	public final void setStatusPropertyName(@Nullable String name) {
		setStatusPropertyNames(name == null ? null : new String[] { name });
	}

	@Override
	public final String @Nullable [] getStatusPropertyNames() {
		return statusPropertyNames;
	}

	/**
	 * Set the status property names.
	 *
	 * @param statusPropertyNames
	 *        the names to set
	 * @since 1.2
	 */
	public final void setStatusPropertyNames(String @Nullable [] statusPropertyNames) {
		this.statusPropertyNames = statusPropertyNames;
	}

	@Override
	public final @Nullable Boolean getIncludeStreamAliases() {
		return includeStreamAliases;
	}

	/**
	 * Set the include stream aliases mode.
	 *
	 * @param includeStreamAliases
	 *        the mode to set
	 * @since 1.5
	 */
	public final void setIncludeStreamAliases(@Nullable Boolean includeStreamAliases) {
		this.includeStreamAliases = includeStreamAliases;
	}

	@Override
	public final @Nullable ObjectDatumStreamAliasMatchType getStreamAliasMatchType() {
		return streamAliasMatchType;
	}

	/**
	 * Set the stream alias match type.
	 *
	 * @param streamAliasMatchType
	 *        the match type to set
	 * @since 1.6
	 */
	public final void setStreamAliasMatchType(
			@Nullable ObjectDatumStreamAliasMatchType streamAliasMatchType) {
		this.streamAliasMatchType = streamAliasMatchType;
	}

}
