UPDATE apaches
SET working_hours_model = 'HOURS'
WHERE working_hours_model = 'WORKING_DAYS';

ALTER TABLE apaches
DROP CONSTRAINT IF EXISTS apaches_working_hours_model_check;

ALTER TABLE apaches
ADD CONSTRAINT apaches_working_hours_model_check
CHECK (working_hours_model IN ('ROUND_THE_CLOCK', 'HOURS'));