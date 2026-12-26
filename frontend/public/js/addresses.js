/** Addresses inside the app. The router reads them, and everything that links to a page writes them. */

export const titleAddress = (media) => `#/title/${media.type}-${media.tmdbId}`;
export const friendAddress = (username) => `#/friends/${encodeURIComponent(username)}`;
export const searchAddress = (query) => (query ? `#/search/${encodeURIComponent(query)}` : "#/search");

/** Reads what titleAddress wrote, for example "MOVIE-27205". Returns null if it is something else. */
export function readTitleKey(text) {
  const match = /^(MOVIE|SHOW)-(\d+)$/.exec(text);
  return match && { type: match[1], tmdbId: match[2] };
}
