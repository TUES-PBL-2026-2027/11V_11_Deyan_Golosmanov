import { element } from "../dom.js";
import { formatDate } from "../format.js";
import { RATING_MAX } from "../limits.js";

/** What somebody wrote down about a title: rating, date and comment. Missing parts are left out. */
export function logSummary(log) {
  return element("div", { className: "log-summary" },
    log.rating && ratingMark(log.rating),
    log.watchedAt && element("p", { className: "log-date" }, `Watched on ${formatDate(log.watchedAt)}`),
    log.comment && element("p", { className: "subtitle" }, log.comment));
}

function ratingMark(rating) {
  return element("p", { className: "rating" },
    element("span", { className: "rating-value" }, String(rating)),
    `/${RATING_MAX}`);
}
