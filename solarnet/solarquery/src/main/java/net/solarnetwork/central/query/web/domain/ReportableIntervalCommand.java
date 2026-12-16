
package net.solarnetwork.central.query.web.domain;

import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/**
 * ReportableIntervalCommand object.
 * 
 * @author matt
 * @version 3.1
 */
public final class ReportableIntervalCommand {

	private @Nullable Long nodeId;
	private @Nullable LocalDate start;
	private @Nullable LocalDate end;

	public @Nullable Long getNodeId() {
		return nodeId;
	}

	public void setNodeId(@Nullable Long nodeId) {
		this.nodeId = nodeId;
	}

	public @Nullable LocalDate getStart() {
		return start;
	}

	public void setStart(@Nullable LocalDate start) {
		this.start = start;
	}

	public @Nullable LocalDate getEnd() {
		return end;
	}

	public void setEnd(@Nullable LocalDate end) {
		this.end = end;
	}

}
