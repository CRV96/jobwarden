-- The Interview prep page asks the assistant for what waits on one prep (the prep module's preps; its asks, in
-- prep_asks): to write questions, draft answers, review them, compare their versions. The request names its prep, and
-- goes with it.
ALTER TABLE ai_requests ADD COLUMN prep_id BIGINT REFERENCES preps (id) ON DELETE CASCADE;

CREATE INDEX ai_requests_prep_id_idx ON ai_requests (prep_id) WHERE prep_id IS NOT NULL;

ALTER TABLE ai_requests DROP CONSTRAINT ai_requests_kind_check;
ALTER TABLE ai_requests ADD CONSTRAINT ai_requests_kind_check
    CHECK (kind IN ('FIND_JOBS_FOR_CV', 'FIND_JOBS', 'RUN_SAVED_SEARCHES', 'CHECK_POSTINGS', 'FOLLOW_UP', 'TAILOR_CV',
                    'FIND_HIRING_POSTS', 'FIND_RECRUITERS', 'AUTO_APPLY', 'PREPARE_INTERVIEW', 'SCORE_JOB',
                    'SCORE_JOBS', 'SORT_INBOX', 'WRITE_PROJECTS', 'WRITE_COVER_LETTER', 'WRITE_OUTREACH',
                    'NEGOTIATE_OFFER', 'WRITE_STORIES', 'RESEARCH_COMPANY', 'FIND_LOGO', 'PREP'));

ALTER TABLE ai_requests ADD CONSTRAINT ai_requests_prep_id_check CHECK ((kind = 'PREP') = (prep_id IS NOT NULL));
