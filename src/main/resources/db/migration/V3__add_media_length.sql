-- A movie has a running time and a show has seasons, so each column is only allowed for its own type.
ALTER TABLE media
    ADD COLUMN runtime_minutes INTEGER CHECK (runtime_minutes > 0),
    ADD COLUMN season_count    INTEGER CHECK (season_count > 0),
    ADD CONSTRAINT chk_length_matches_type
        CHECK ((media_type = 'MOVIE' AND season_count IS NULL)
            OR (media_type = 'SHOW' AND runtime_minutes IS NULL));
