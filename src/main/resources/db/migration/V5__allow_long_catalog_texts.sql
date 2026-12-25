-- These texts come from TMDB, which sets no limit on them, so a long title must not make logging fail.
ALTER TABLE media
    ALTER COLUMN title TYPE TEXT,
    ALTER COLUMN poster_url TYPE TEXT;
ALTER TABLE genres
    ALTER COLUMN name TYPE TEXT;
