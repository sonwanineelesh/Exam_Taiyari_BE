-- Exam catalog
CREATE TABLE exam (
    id           BIGSERIAL PRIMARY KEY,
    slug         VARCHAR(120) NOT NULL UNIQUE,
    name         VARCHAR(200) NOT NULL,
    conducting_body VARCHAR(200),
    category     VARCHAR(60),            -- SSC, BANKING, RAILWAY, UPSC, STATE_PSC, DEFENCE, TEACHING ...
    description  TEXT,
    official_url VARCHAR(500),
    min_age      SMALLINT,
    max_age      SMALLINT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE exam_stage (
    id               BIGSERIAL PRIMARY KEY,
    exam_id          BIGINT NOT NULL REFERENCES exam(id) ON DELETE CASCADE,
    name             VARCHAR(100) NOT NULL,   -- Prelims / Mains / Tier-I
    stage_order      SMALLINT NOT NULL DEFAULT 1,
    duration_min     INT,
    total_marks      NUMERIC(7,2),
    negative_marking NUMERIC(4,2) NOT NULL DEFAULT 0,  -- marks deducted per wrong answer
    UNIQUE (exam_id, name)
);

CREATE TABLE exam_section (
    id             BIGSERIAL PRIMARY KEY,
    stage_id       BIGINT NOT NULL REFERENCES exam_stage(id) ON DELETE CASCADE,
    name           VARCHAR(100) NOT NULL,
    section_order  SMALLINT NOT NULL DEFAULT 1,
    num_questions  INT NOT NULL,
    marks_per_q    NUMERIC(5,2) NOT NULL
);

-- Syllabus tree: Subject > Topic > Subtopic
CREATE TABLE syllabus_node (
    id         BIGSERIAL PRIMARY KEY,
    exam_id    BIGINT NOT NULL REFERENCES exam(id) ON DELETE CASCADE,
    parent_id  BIGINT REFERENCES syllabus_node(id) ON DELETE CASCADE,
    title      VARCHAR(250) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_syllabus_exam ON syllabus_node(exam_id);
CREATE INDEX idx_syllabus_parent ON syllabus_node(parent_id);

CREATE TABLE study_material (
    id               BIGSERIAL PRIMARY KEY,
    syllabus_node_id BIGINT NOT NULL REFERENCES syllabus_node(id) ON DELETE CASCADE,
    type             VARCHAR(20) NOT NULL,    -- NOTE | PDF | VIDEO | LINK
    title            VARCHAR(250) NOT NULL,
    content          TEXT,
    url              VARCHAR(500)
);

-- Question bank
CREATE TABLE question (
    id               BIGSERIAL PRIMARY KEY,
    syllabus_node_id BIGINT NOT NULL REFERENCES syllabus_node(id),
    text             TEXT NOT NULL,
    type             VARCHAR(20) NOT NULL DEFAULT 'MCQ',
    difficulty       VARCHAR(10) NOT NULL,                 -- EASY | MEDIUM | HARD
    difficulty_score NUMERIC(4,3),                         -- recalibrated from real attempts
    explanation      TEXT,
    source           VARCHAR(10) NOT NULL,                 -- AI | PYP | MANUAL
    status           VARCHAR(12) NOT NULL DEFAULT 'DRAFT', -- DRAFT | REVIEWED | PUBLISHED | REJECTED
    language         VARCHAR(5)  NOT NULL DEFAULT 'en',
    content_hash     VARCHAR(64),                          -- cheap exact-dupe check
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_question_node_status ON question(syllabus_node_id, status, difficulty);
CREATE UNIQUE INDEX uq_question_hash ON question(content_hash) WHERE content_hash IS NOT NULL;

CREATE TABLE question_option (
    id          BIGSERIAL PRIMARY KEY,
    question_id BIGINT NOT NULL REFERENCES question(id) ON DELETE CASCADE,
    option_order SMALLINT NOT NULL,
    text        TEXT NOT NULL,
    is_correct  BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX idx_option_question ON question_option(question_id);

-- Previous year papers
CREATE TABLE previous_paper (
    id        BIGSERIAL PRIMARY KEY,
    exam_id   BIGINT NOT NULL REFERENCES exam(id) ON DELETE CASCADE,
    stage_id  BIGINT REFERENCES exam_stage(id),
    year      SMALLINT NOT NULL,
    shift     VARCHAR(40),
    source_url VARCHAR(500)
);

-- Tests (quiz, mock, sectional, PYP)
CREATE TABLE test (
    id          BIGSERIAL PRIMARY KEY,
    exam_id     BIGINT NOT NULL REFERENCES exam(id),
    stage_id    BIGINT REFERENCES exam_stage(id),
    paper_id    BIGINT REFERENCES previous_paper(id),
    title       VARCHAR(250) NOT NULL,
    type        VARCHAR(12) NOT NULL,       -- QUIZ | MOCK | SECTIONAL | PYP
    duration_min INT,
    config_json JSONB,                      -- blueprint used to assemble it
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE test_question (
    test_id     BIGINT NOT NULL REFERENCES test(id) ON DELETE CASCADE,
    question_id BIGINT NOT NULL REFERENCES question(id),
    section_id  BIGINT REFERENCES exam_section(id),
    q_order     INT NOT NULL,
    PRIMARY KEY (test_id, question_id)
);

-- Users and attempts
CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    display_name  VARCHAR(120),
    role          VARCHAR(10) NOT NULL DEFAULT 'USER',   -- USER | ADMIN | REVIEWER
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE attempt (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    test_id      BIGINT NOT NULL REFERENCES test(id),
    started_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    deadline_at  TIMESTAMPTZ,               -- server-side timer
    submitted_at TIMESTAMPTZ,
    score        NUMERIC(7,2)
);
CREATE INDEX idx_attempt_user ON attempt(user_id, started_at DESC);

CREATE TABLE attempt_answer (
    attempt_id         BIGINT NOT NULL REFERENCES attempt(id) ON DELETE CASCADE,
    question_id        BIGINT NOT NULL REFERENCES question(id),
    selected_option_id BIGINT REFERENCES question_option(id),
    time_spent_sec     INT NOT NULL DEFAULT 0,
    flagged            BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (attempt_id, question_id)
);

-- AI generation jobs (async, offline generation)
CREATE TABLE generation_job (
    id               BIGSERIAL PRIMARY KEY,
    syllabus_node_id BIGINT NOT NULL REFERENCES syllabus_node(id),
    difficulty       VARCHAR(10) NOT NULL,
    requested_count  INT NOT NULL,
    generated_count  INT NOT NULL DEFAULT 0,
    status           VARCHAR(12) NOT NULL DEFAULT 'PENDING', -- PENDING | RUNNING | DONE | FAILED
    error            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
