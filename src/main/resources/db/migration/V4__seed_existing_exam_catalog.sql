-- These exams are already present in the frontend's sample catalog.
-- Their syllabus, previous papers, and practice content remain empty until verified data is added.
INSERT INTO exam (
    slug,
    name,
    conducting_body,
    category,
    description,
    official_url,
    min_age,
    max_age
)
VALUES
    (
        'ibps-po',
        'IBPS PO',
        'Institute of Banking Personnel Selection',
        'Banking',
        'Probationary Officer recruitment for participating public sector banks.',
        'https://www.ibps.in/',
        20,
        30
    ),
    (
        'upsc-cse',
        'UPSC Civil Services',
        'Union Public Service Commission',
        'UPSC',
        'Three-stage exam for IAS, IPS, IFS and other central services.',
        'https://upsc.gov.in/',
        21,
        32
    )
ON CONFLICT (slug) DO NOTHING;
