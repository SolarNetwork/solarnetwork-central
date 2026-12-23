UPDATE solardatm.da_datm_meta SET
	jdata = NULL,
	updated = CURRENT_TIMESTAMP
WHERE node_id = ?
	AND source_id = ?