/**
 * Add the export configuration to the primary key of solaruser.user_export_task, so that each
 * export configuration has its own tasks.
 *
 * Without it, only one of the configurations of a user with the same schedule had a task for an
 * export date. The others had none for that date until the task was purged, some hours after it
 * completed.
 */

ALTER TABLE solaruser.user_export_task
	DROP CONSTRAINT user_export_task_pkey;

ALTER TABLE solaruser.user_export_task
	ADD CONSTRAINT user_export_task_pkey PRIMARY KEY (user_id, schedule, export_date, conf_id);

/**
 * Store a datum export task for a user.
 *
 * This function will submit an export task via `solarnet.add_datum_export_task()`
 * and return the new primary key for that task. Once submitted it will insert a
 * row into the `solaruser.user_export_task` table. If a task with the same user,
 * schedule, export date, and configuration already exists in `solaruser.user_export_task`,
 * however, the existing task ID (from the `task_id` column) will be returned. Thus this
 * function can be called any number of times for the same task properties without
 * creating duplicate export task records. That fact can be used to allow a job that
 * calls this function to run more frequently than absolutely required for redundancy.
 */
CREATE OR REPLACE FUNCTION solaruser.store_export_task(
	usr BIGINT,
	sched CHARACTER(1),
	ex_date TIMESTAMP WITH TIME ZONE,
	cfg_id BIGINT,
	cfg text,
	token text DEFAULT NULL
  ) RETURNS uuid LANGUAGE plpgsql VOLATILE AS
$BODY$
DECLARE
	t_id uuid;
BEGIN
	SELECT task_id INTO t_id
	FROM solaruser.user_export_task
	WHERE user_id = usr
		AND schedule = sched
		AND export_date = ex_date
		AND conf_id = cfg_id
	LIMIT 1
	FOR UPDATE;

	IF NOT FOUND THEN
		t_id := gen_random_uuid();
		PERFORM solarnet.add_datum_export_task(t_id, usr, ex_date, cfg, token);
		INSERT INTO solaruser.user_export_task
			(user_id, schedule, export_date, task_id, conf_id)
		VALUES
			(usr, sched, ex_date, t_id, cfg_id);
	END IF;

	RETURN t_id;
END;
$BODY$;
