import { element } from "../dom.js";
import { RATING_MAX } from "../limits.js";

/** A rating as one big number, for example 9/10. */
export function ratingMark(rating) {
  return element("p", { className: "rating" },
    element("span", { className: "rating-value" }, String(rating)),
    `/${RATING_MAX}`);
}
