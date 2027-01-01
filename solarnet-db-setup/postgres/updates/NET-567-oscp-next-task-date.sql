/**
 * Add a next_at column to the OSCP heartbeat and measurement status tables, to hold the date from
 * which the next heartbeat or measurement can be tried.
 *
 * The heartbeat and measurement jobs of the OSCP Flexibility Provider process one row at a time, the
 * one with the oldest next_at first. With an index on that column they find it without reading or
 * sorting all others. After each success next_at is set to the date the next one is due. After a
 * failure it is set to a later date, so a system that fails does not keep other systems waiting, but
 * heartbeat_at and meas_at do not change, so that missed measurements can be sent later.
 *
 * The date is only the earliest one to try: the jobs also check that a heartbeat or measurement is
 * due. So all existing rows can start with the date of this update.
 *
 * The indexes on heartbeat_at and meas_at are replaced, because no query can use them.
 */

ALTER TABLE solaroscp.oscp_cp_heartbeat
	ADD COLUMN next_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX oscp_cp_heartbeat_next_idx ON solaroscp.oscp_cp_heartbeat (next_at);

DROP INDEX solaroscp.oscp_cp_heartbeat_idx;

ALTER TABLE solaroscp.oscp_co_heartbeat
	ADD COLUMN next_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX oscp_co_heartbeat_next_idx ON solaroscp.oscp_co_heartbeat (next_at);

DROP INDEX solaroscp.oscp_co_heartbeat_idx;

ALTER TABLE solaroscp.oscp_cg_cp_meas
	ADD COLUMN next_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX oscp_cg_cp_meas_next_idx ON solaroscp.oscp_cg_cp_meas (next_at);

DROP INDEX solaroscp.oscp_cg_cp_meas_meas_idx;

ALTER TABLE solaroscp.oscp_cg_co_meas
	ADD COLUMN next_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX oscp_cg_co_meas_next_idx ON solaroscp.oscp_cg_co_meas (next_at);

DROP INDEX solaroscp.oscp_cg_co_meas_meas_idx;
