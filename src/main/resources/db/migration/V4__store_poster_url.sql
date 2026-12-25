-- The catalog hands the application complete image URLs, so the column holds a URL and not a TMDB path.
ALTER TABLE media RENAME COLUMN poster_path TO poster_url;
