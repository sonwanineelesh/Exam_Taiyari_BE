-- Only facts visible on the source page. Section-wise pattern and syllabus
-- come from the official notification PDF via the importer, not hand-typed here.
INSERT INTO exam (slug, name, conducting_body, category, official_url, min_age, max_age)
VALUES ('ssc-chsl', 'SSC CHSL (10+2)', 'Staff Selection Commission', 'SSC', 'https://ssc.gov.in/', 18, 27);

INSERT INTO exam_stage (exam_id, name, stage_order)
SELECT id, 'Tier-I', 1 FROM exam WHERE slug = 'ssc-chsl';
INSERT INTO exam_stage (exam_id, name, stage_order)
SELECT id, 'Tier-II', 2 FROM exam WHERE slug = 'ssc-chsl';
