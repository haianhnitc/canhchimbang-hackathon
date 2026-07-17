ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS username VARCHAR(255);
ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255);

ALTER TABLE IF EXISTS prompt_templates ADD COLUMN IF NOT EXISTS scope VARCHAR(32) DEFAULT 'ALL';
ALTER TABLE IF EXISTS prompt_templates ADD COLUMN IF NOT EXISTS owner_id UUID;

ALTER TABLE IF EXISTS exam_blueprints ADD COLUMN IF NOT EXISTS logo_url VARCHAR(255);
ALTER TABLE IF EXISTS exam_blueprints ADD COLUMN IF NOT EXISTS is_active INTEGER DEFAULT 0;
ALTER TABLE IF EXISTS exam_blueprints ADD COLUMN IF NOT EXISTS allow_full_mode BOOLEAN DEFAULT TRUE;
ALTER TABLE IF EXISTS exam_blueprints ADD COLUMN IF NOT EXISTS allow_practice_mode BOOLEAN DEFAULT TRUE;
ALTER TABLE IF EXISTS exam_blueprints ADD COLUMN IF NOT EXISTS allow_image_generation BOOLEAN DEFAULT FALSE;
ALTER TABLE IF EXISTS exam_blueprints ADD COLUMN IF NOT EXISTS default_figure_ratio_percent INTEGER DEFAULT 20;

UPDATE exam_blueprints SET is_active = 0 WHERE is_active IS NULL;
UPDATE exam_blueprints SET allow_full_mode = TRUE WHERE allow_full_mode IS NULL;
UPDATE exam_blueprints SET allow_practice_mode = TRUE WHERE allow_practice_mode IS NULL;
UPDATE exam_blueprints SET allow_image_generation = FALSE WHERE allow_image_generation IS NULL;
UPDATE exam_blueprints SET default_figure_ratio_percent = 20 WHERE default_figure_ratio_percent IS NULL;

CREATE TABLE IF NOT EXISTS literature_author_bank (
    id BIGSERIAL PRIMARY KEY,
    pen_name TEXT NOT NULL,
    real_name TEXT,
    country TEXT,
    period TEXT,
    url TEXT
);

CREATE TABLE IF NOT EXISTS literature_stimuli_bank (
    id BIGSERIAL PRIMARY KEY,
    author_id BIGINT NOT NULL REFERENCES literature_author_bank(id),
    name TEXT NOT NULL,
    content TEXT NOT NULL,
    url TEXT,
    type VARCHAR(32) NOT NULL,
    notes JSONB
);
