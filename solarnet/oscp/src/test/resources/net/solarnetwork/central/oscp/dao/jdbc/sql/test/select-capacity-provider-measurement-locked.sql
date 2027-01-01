SELECT s.*
	, m.meas_at AS cp_meas_at, NULL::timestamptz AS co_meas_at
FROM solaroscp.oscp_cg_cp_meas m
INNER JOIN LATERAL (
	SELECT c.id, c.created, c.modified, c.user_id, c.enabled
		, c.fp_id, c.reg_status, c.cname, c.url, c.oscp_ver
		, c.heartbeat_secs, c.meas_styles, NULL::timestamptz AS heartbeat_at, c.offline_at
		, c.sprops
		, g.id, g.created, g.modified, g.user_id, g.enabled, g.cname
		, g.ident, g.cp_meas_secs, g.co_meas_secs, g.cp_id, g.co_id, g.sprops
	FROM solaroscp.oscp_cg_conf g
	INNER JOIN solaroscp.oscp_cp_conf c ON c.user_id = g.user_id AND c.id = g.cp_id
	WHERE g.user_id = m.user_id AND g.id = m.cg_id
		AND c.reg_status = ascii('r')
		AND c.enabled = TRUE
		AND g.enabled = TRUE
		AND (m.meas_at IS NULL OR m.meas_at + (g.cp_meas_secs * INTERVAL '1 second') < CURRENT_TIMESTAMP)
		AND EXISTS (
			SELECT 1
			FROM solaroscp.oscp_asset_conf a
			WHERE a.user_id = g.user_id AND a.cg_id = g.id AND a.audience = 112
				AND a.enabled = TRUE
		)
	LIMIT 1
) s ON TRUE
WHERE m.next_at <= CURRENT_TIMESTAMP
ORDER BY m.next_at
LIMIT ?
FOR UPDATE OF m SKIP LOCKED