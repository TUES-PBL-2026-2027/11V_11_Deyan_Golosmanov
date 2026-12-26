import { element } from "../dom.js";
import { describeMedia } from "../format.js";
import { poster } from "./poster.js";

/**
 * One title in a list: the poster on the left, the details and anything extra on the right.
 *
 * @param byline an element above the title, for example who watched it, or null
 * @param extras elements below the details, for example a rating or buttons
 */
export function titleCard({ media, length = null, byline = null, extras = [] }) {
  return element("article", { className: "title-card", tabIndex: -1 },
    poster(media),
    element("div", { className: "title-body" },
      byline,
      element("h2", { className: "title-name" }, media.title),
      element("p", { className: "title-details" }, describeMedia(media, length)),
      ...extras));
}
