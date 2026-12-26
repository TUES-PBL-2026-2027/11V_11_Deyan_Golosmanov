import { element } from "../dom.js";
import { countLabel } from "../format.js";
import { RATING_MAX } from "../limits.js";

const AVERAGE_DIGITS = 1;

/** How often the user gave each rating, as ten columns. */
export function ratingChart(ratings) {
  const average = ratings.reduce((sum, rating) => sum + rating, 0) / ratings.length;
  const counts = Array.from({ length: RATING_MAX }, (_, index) =>
    ratings.filter((rating) => rating === index + 1).length);
  const highestCount = Math.max(...counts);
  return element("figure", { className: "rating-chart" },
    element("figcaption", {},
      element("strong", {}, average.toFixed(AVERAGE_DIGITS)),
      ` your average of ${countLabel(ratings.length, "rating")}`),
    element("ol", {}, ...counts.map((count, index) => column(index + 1, count, count / highestCount))));
}

function column(rating, count, share) {
  const bar = element("li", { title: `${rating}/${RATING_MAX}: ${countLabel(count, "title")}` }, String(rating));
  bar.style.setProperty("--share", share);
  return bar;
}
