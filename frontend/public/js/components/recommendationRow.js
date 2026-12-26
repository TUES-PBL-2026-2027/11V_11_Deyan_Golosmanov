import { titleAddress } from "../addresses.js";
import { getRecommendations } from "../api.js";
import { element } from "../dom.js";
import { showLoaded } from "./loading.js";
import { matchDial } from "./matchDial.js";
import { posterPlaceholders } from "./placeholders.js";
import { poster } from "./poster.js";

const ROW_LENGTH = 7;

/** The best recommendations as one row of posters, for pages whose main topic is something else. */
export function recommendationRow() {
  const row = element("div");
  showLoaded(row, getRecommendations, (recommendations) => {
    if (recommendations.length > 0) {
      row.append(element("ul", { className: "poster-row" }, ...recommendations.slice(0, ROW_LENGTH).map(rowItem)));
    }
  }, posterPlaceholders("poster-row", ROW_LENGTH));
  return element("section", {},
    element("div", { className: "section-head" },
      element("h2", {}, "Picked for you"),
      element("a", { href: "#/for-you" }, "See all and why")),
    row);
}

function rowItem({ media, score }) {
  return element("li", {},
    element("a", { className: "poster-tile", href: titleAddress(media) },
      element("span", { className: "tile-picture" }, poster(media), matchDial(score)),
      element("span", { className: "tile-name" }, media.title)));
}
