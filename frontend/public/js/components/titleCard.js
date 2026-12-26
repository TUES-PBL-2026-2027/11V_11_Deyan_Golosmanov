import { titleAddress } from "../addresses.js";
import { element } from "../dom.js";
import { describeMedia } from "../format.js";
import { posterLink } from "./poster.js";
import { ratingMark } from "./ratingMark.js";

/**
 * One title in a list: the poster on the left, the details and anything extra in the middle, a rating on the right.
 *
 * @param byline an element above the title, for example who watched it, or null
 * @param rating a number from 1 to 10, or null
 * @param extras elements below the details, for example a comment or buttons
 */
export function titleCard({ media, length = null, byline = null, rating = null, extras = [] }) {
  return element("article", { className: "title-card", tabIndex: -1 },
    posterLink(media),
    element("div", { className: "title-body" },
      byline,
      element("h2", {}, element("a", { href: titleAddress(media) }, media.title)),
      element("p", { className: "title-details" }, describeMedia(media, length)),
      ...extras),
    rating && ratingMark(rating));
}
