INSERT INTO solaroscp.oscp_co_conf (
	created, modified, user_id, id, enabled, fp_id, reg_status, cname, url, oscp_ver, sprops
)
VALUES (?,?,?,?,?,?,?,?,?,?,?::jsonb)