UPDATE solardatm.da_loc_datm_meta SET
	jdata = NULL,
	updated = CURRENT_TIMESTAMP
WHERE loc_id = ?
	AND source_id = ?