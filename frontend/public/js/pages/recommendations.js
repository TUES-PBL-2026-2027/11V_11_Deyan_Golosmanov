import { getRecommendations } from "../api.js";
import { titleAddress } from "../addresses.js";
import { emptyState } from "../components/emptyState.js";
import { showLoaded } from "../components/loading.js";
import { matchDial } from "../components/matchDial.js";
import { posterPlaceholders } from "../components/placeholders.js";
import { posterLink } from "../components/poster.js";
import { tabRow } from "../components/tabs.js";
import { titleActions } from "../components/titleActions.js";
import { element, restoreFocus } from "../dom.js";
import { describeMedia } from "../format.js";
import { loadMyLogs } from "../myLogs.js";

const PLACEHOLDER_COUNT = 8;

const FILTERS = [
  { text: "All", includes: () => true },
  { text: "Movies", includes: ({ media }) => media.type === "MOVIE" },
  { text: "Shows", includes: ({ media }) => media.type === "SHOW" },
];

/** The best match as a wide film frame, and all others as a grid of posters below it. */
export function renderRecommendationsPage(container) {
  const content = element("div", { className: "matches" });
  container.append(
    element("h1", {}, "What to watch next"),
    element("p", { className: "lead" },
      "Picked from friends with your taste, the genres you rate highly, and public ratings."),
    content);
  showLoaded(content, loadRecommendations, (recommendations) => {
    if (recommendations.length === 0) {
      content.append(noRecommendations());
      return;
    }
    showMatches(content, recommendations, FILTERS[0]);
  }, posterPlaceholders("match-grid", PLACEHOLDER_COUNT));
}

async function loadRecommendations() {
  const [recommendations] = await Promise.all([getRecommendations(), loadMyLogs()]);
  return recommendations;
}

function showMatches(content, recommendations, openFilter) {
  const [best, ...others] = recommendations.filter(openFilter.includes);
  const filters = tabRow("Kind of title", FILTERS.map((filter) => ({
    text: filter.text,
    isOpen: filter === openFilter,
    onOpen() {
      showMatches(content, recommendations, filter);
      restoreFocus(content.querySelector("[aria-pressed=true]"));
    },
  })));
  content.replaceChildren(filters, ...(best
    ? [bestMatch(best), element("div", { className: "match-grid" }, ...others.map(matchCard))]
    : [element("p", { className: "muted" }, "Nothing of this kind among your matches right now.")]));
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
    posterLink(media),
    matchDial(score),
    element("div", { className: "best-body" },
      element("p", { className: "best-label" }, "Your best match"),
      element("h2", { className: "best-title" }, titleLink(media)),
      element("p", { className: "title-details" }, describeMedia(media)),
      reasonList(reasons),
      titleActions(media)));
}

function matchCard({ media, score, reasons }) {
  return element("article", { className: "match-card" },
    element("div", { className: "match-poster" }, posterLink(media), matchDial(score)),
    element("div", { className: "match-body" },
      element("h2", {}, titleLink(media)),
      element("p", { className: "title-details" }, describeMedia(media)),
      reasonList(reasons),
      titleActions(media)));
}

const titleLink = (media) => element("a", { href: titleAddress(media) }, media.title);

function reasonList(reasons) {
  return element("ul", { className: "subtitle reasons", ariaLabel: "Why we picked it" },
    ...reasons.map((reason) => element("li", {}, reason)));
}
