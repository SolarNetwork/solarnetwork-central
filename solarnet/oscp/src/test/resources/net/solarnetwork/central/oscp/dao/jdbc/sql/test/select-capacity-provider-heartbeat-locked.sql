SELECT s.*
FROM solaroscp.oscp_cp_heartbeat h
INNER JOIN LATERAL (
	SELECT c.id, c.created, c.modified, c.user_id, c.enabled
		, c.fp_id, c.reg_status, c.cname, c.url, c.oscp_ver
		, c.heartbeat_secs, c.meas_styles, h.heartbeat_at, c.offline_at
		, c.sprops
	FROM solaroscp.oscp_cp_conf c
	WHERE c.user_id = h.user_id AND c.id = h.id
		AND c.reg_status = ascii('r')
		AND c.enabled = TRUE
		AND c.heartbeat_secs > 0
		AND (h.heartbeat_at IS NULL OR h.heartbeat_at
			+ (c.heartbeat_secs * INTERVAL '1 second') < CURRENT_TIMESTAMP)
	LIMIT 1
) s ON TRUE
WHERE h.next_at <= CURRENT_TIMESTAMP
ORDER BY h.next_at
LIMIT ?
FOR UPDATE OF h SKIP LOCKED