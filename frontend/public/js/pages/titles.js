import { titleAddress } from "../addresses.js";
import { emptyState } from "../components/emptyState.js";
import { showLoaded } from "../components/loading.js";
import { posterPlaceholders } from "../components/placeholders.js";
import { poster } from "../components/poster.js";
import { ratingChart } from "../components/ratingChart.js";
import { tabRow } from "../components/tabs.js";
import { element, restoreFocus } from "../dom.js";
import { getMyLogs, loadMyLogs } from "../myLogs.js";
import { PAGE_RESTORED_EVENT } from "../page.js";

const PLACEHOLDER_COUNT = 12;

const TABS = [
  { status: "WATCHED", label: "Watched", emptyHeading: "Nothing watched yet",
    emptyText: "Find something you have seen and rate it. Your ratings also make your recommendations better." },
  { status: "WATCHLIST", label: "Watchlist", emptyHeading: "Your watchlist is empty",
    emptyText: "Save titles here that you want to watch later. Only you can see this list." },
];

const byTitle = (one, other) => one.media.title.localeCompare(other.media.title);

// The logs arrive with the last changed one first, so that order needs no sorting.
const ORDERS = [
  { label: "Last changed" },
  { label: "Best rated", compare: (one, other) => (other.rating ?? 0) - (one.rating ?? 0) || byTitle(one, other) },
  { label: "Title A-Z", compare: byTitle },
];

/** The user's own logs as a shelf of posters. A poster opens the title, where the log can be changed. */
export function renderTitlesPage(container) {
  const content = element("div", { className: "shelf-page shows-my-logs" });
  container.append(element("h1", {}, "My titles"), content);

  let openTab = TABS[0];
  let order = ORDERS[0];

  function show() {
    const logs = getMyLogs();
    const visibleLogs = logs.filter((log) => log.status === openTab.status);
    content.replaceChildren(
      element("div", { className: "shelf-controls" },
        tabRow("Lists", TABS.map((tab) => ({
          text: `${tab.label} (${logs.filter((log) => log.status === tab.status).length})`,
          isOpen: tab === openTab,
          onOpen() {
            openTab = tab;
            show();
            restoreFocus(content.querySelector("[aria-pressed=true]"));
          },
        }))),
        orderSelect(order, (newOrder) => {
          order = newOrder;
          show();
          restoreFocus(content.querySelector("select"));
        })),
      visibleLogs.length > 0 ? shelf(visibleLogs, order) : emptyShelf(openTab));
  }

  content.addEventListener(PAGE_RESTORED_EVENT, show);
  showLoaded(content, loadMyLogs, show, posterPlaceholders("shelf", PLACEHOLDER_COUNT));
}

function orderSelect(currentOrder, onChange) {
  const select = element("select", { name: "order" },
    ...ORDERS.map((order) => element("option", { selected: order === currentOrder }, order.label)));
  select.onchange = () => onChange(ORDERS[select.selectedIndex]);
  return element("label", { className: "order" }, element("span", {}, "Sort by"), select);
}

function shelf(logs, order) {
  const sortedLogs = order.compare ? logs.toSorted(order.compare) : logs;
  const ratings = logs.map((log) => log.rating).filter(Boolean);
  return element("div", { className: "shelf-content" },
    ratings.length > 0 ? ratingChart(ratings) : null,
    element("ul", { className: "shelf" }, ...sortedLogs.map(shelfItem)));
}

function shelfItem({ media, rating }) {
  return element("li", {},
    element("a", { className: "poster-tile", href: titleAddress(media) },
      element("span", { className: "tile-picture" }, poster(media)),
      element("span", { className: "tile-caption" },
        element("span", { className: "tile-name" }, media.title),
        rating && element("span", { className: "tile-rating" },
          String(rating), element("span", { className: "visually-hidden" }, " out of 10")))));
}

function emptyShelf(tab) {
  return emptyState(tab.emptyHeading, tab.emptyText,
    [{ text: "Search titles", address: "#/search" }, { text: "See recommendations", address: "#/for-you" }]);
}
