-- TMDB's own rating of a title. Both columns stay empty when TMDB has no rating data.
ALTER TABLE media
    ADD COLUMN tmdb_vote_average NUMERIC(3, 1) CHECK (tmdb_vote_average BETWEEN 0 AND 10),
    ADD COLUMN tmdb_vote_count   INTEGER       CHECK (tmdb_vote_count >= 0),
    -- an average means nothing without the number of votes behind it
    ADD CONSTRAINT chk_public_rating_complete
        CHECK ((tmdb_vote_average IS NULL) = (tmdb_vote_count IS NULL));
