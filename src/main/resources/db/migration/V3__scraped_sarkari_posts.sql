CREATE TABLE scraped_post (
    id              BIGSERIAL PRIMARY KEY,
    slug            VARCHAR(250) NOT NULL,
    title           VARCHAR(500) NOT NULL,
    source_url      TEXT NOT NULL UNIQUE,
    published_at    TIMESTAMPTZ,
    modified_at     TIMESTAMPTZ,
    scraped_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_scraped_post_published_at ON scraped_post(published_at DESC);

CREATE TABLE scraped_post_category (
    post_id         BIGINT NOT NULL REFERENCES scraped_post(id) ON DELETE CASCADE,
    category_name   VARCHAR(120) NOT NULL,
    PRIMARY KEY (post_id, category_name)
);

CREATE TABLE scraped_post_fact (
    id              BIGSERIAL PRIMARY KEY,
    post_id         BIGINT NOT NULL REFERENCES scraped_post(id) ON DELETE CASCADE,
    section_title   VARCHAR(500) NOT NULL,
    fact_label      VARCHAR(500) NOT NULL,
    fact_value      TEXT NOT NULL,
    fact_order      INT NOT NULL
);

CREATE INDEX idx_scraped_post_fact_post ON scraped_post_fact(post_id, fact_order);

CREATE TABLE scraped_post_link (
    id              BIGSERIAL PRIMARY KEY,
    post_id         BIGINT NOT NULL REFERENCES scraped_post(id) ON DELETE CASCADE,
    link_label      VARCHAR(500) NOT NULL,
    link_url        TEXT NOT NULL,
    link_type       VARCHAR(30) NOT NULL,
    UNIQUE (post_id, link_url)
);
