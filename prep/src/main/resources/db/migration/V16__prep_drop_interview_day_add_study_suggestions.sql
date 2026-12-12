-- A prep no longer keeps the day of its interview: the calendar has the job's interviews, and the prep's page didn't
-- need it. It keeps instead what else the AI assistant suggests learning for it, a few words each, which the Study tab
-- offers beside the topics of its plan.
ALTER TABLE preps DROP COLUMN interview_on;

ALTER TABLE preps ADD COLUMN study_suggestions TEXT[] NOT NULL DEFAULT '{}';
