/** Turns API values into text for people. */

import { RATING_MAX } from "./limits.js";

const LOCALE = "en-GB";
const TYPE_LABELS = { MOVIE: "Movie", SHOW: "Show" };
const SECONDS_PER_UNIT = [
  ["year", 31_536_000],
  ["month", 2_592_000],
  ["day", 86_400],
  ["hour", 3_600],
  ["minute", 60],
];

// The API sends a plain date without a time zone. Reading and writing it in UTC keeps the day unchanged.
const dateFormat = new Intl.DateTimeFormat(LOCALE, { dateStyle: "medium", timeZone: "UTC" });
const relativeFormat = new Intl.RelativeTimeFormat(LOCALE, { numeric: "auto", style: "short" });

export const formatDate = (isoDate) => dateFormat.format(new Date(isoDate));

/** For example "9 min ago" or "yesterday". */
export function formatTimeAgo(isoTime) {
  const seconds = (Date.now() - new Date(isoTime)) / 1000;
  const unit = SECONDS_PER_UNIT.find(([, unitSeconds]) => seconds >= unitSeconds);
  if (!unit) {
    return "just now";
  }
  const [name, unitSeconds] = unit;
  return relativeFormat.format(-Math.floor(seconds / unitSeconds), name);
}

/** For example "Movie · 2021 · 2h 35m · Science Fiction, Adventure". Unknown parts are left out. */
export function describeMedia(media, length = null) {
  const parts = [TYPE_LABELS[media.type], media.releaseYear, length, media.genres.join(", ")];
  return parts.filter(Boolean).join(" · ");
}

/** How the user stands to a title, for example "You gave it 9/10". */
export function describeLog(log) {
  if (log.status === "WATCHLIST") {
    return "On your watchlist";
  }
  return log.rating ? `You gave it ${log.rating}/${RATING_MAX}` : "You watched it";
}

export function countLabel(count, singular) {
  return count === 1 ? `1 ${singular}` : `${count} ${singular}s`;
}

/** Today in the user's own time zone, in the YYYY-MM-DD form that the API and date fields use. */
export function today() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}
