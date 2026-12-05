-- V107: Add image_url to incidents for photographic disaster assessment
ALTER TABLE incidents ADD COLUMN IF NOT EXISTS image_url TEXT;
