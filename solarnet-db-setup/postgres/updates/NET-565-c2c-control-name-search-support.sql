ALTER TABLE solardin.cin_control
	ALTER COLUMN cname TYPE citext,
	ADD CONSTRAINT cin_control_cname_len CHECK (length(cname) <= 64)
	;
