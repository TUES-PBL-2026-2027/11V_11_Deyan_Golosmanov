import { getRecommendations } from "../api.js";
import { emptyState } from "../components/emptyState.js";
import { showLoaded } from "../components/loading.js";
import { matchDial } from "../components/matchDial.js";
import { poster } from "../components/poster.js";
import { titleActions } from "../components/titleActions.js";
import { element } from "../dom.js";
import { describeMedia } from "../format.js";

/** The best match as a wide film frame, and all others as a grid of posters below it. */
export function renderRecommendationsPage(container) {
  const content = element("div");
  container.append(
    element("h1", {}, "What to watch next"),
    element("p", { className: "lead" },
      "Picked from friends with your taste, the genres you rate highly, and public ratings."),
    content);
  showLoaded(content, getRecommendations, (recommendations) => {
    if (recommendations.length === 0) {
      content.append(noRecommendations());
      return;
    }
    const [best, ...others] = recommendations;
    content.append(bestMatch(best), element("div", { className: "match-grid" }, ...others.map(matchCard)));
  });
}

function noRecommendations() {
  return emptyState(
    "We need something to go on",
    "Rate a few titles you know well, or add a friend. Your first recommendations appear right after that.",
    [{ text: "Rate a title", address: "#/search" }, { text: "Add a friend", address: "#/friends" }]);
}

function bestMatch({ media, score, reasons }) {
  return element("article", { className: "best-match" },
    media.posterUrl ? element("img", { className: "best-backdrop", src: media.posterUrl, alt: "" }) : null,
    poster(media),
    matchDial(score),
    element("div", { className: "best-body" },
      element("p", { className: "best-label" }, "Your best match"),
      element("h2", { className: "best-title" }, media.title),
      element("p", { className: "title-details" }, describeMedia(media)),
      reasonList(reasons),
      titleActions(media)));
}

function matchCard({ media, score, reasons }) {
  return element("article", { className: "match-card" },
    element("div", { className: "match-poster" }, poster(media), matchDial(score)),
    element("div", { className: "match-body" },
      element("h2", { className: "title-name" }, media.title),
      element("p", { className: "title-details" }, describeMedia(media)),
      reasonList(reasons),
      titleActions(media)));
}

function reasonList(reasons) {
  return element("ul", { className: "subtitle reasons", ariaLabel: "Why we picked it" },
    ...reasons.map((reason) => element("li", {}, reason)));
}
