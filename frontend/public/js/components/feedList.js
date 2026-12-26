import { friendAddress } from "../addresses.js";
import { element, restoreFocus } from "../dom.js";
import { formatTimeAgo } from "../format.js";
import { loadMyLogs } from "../myLogs.js";
import { avatar } from "./avatar.js";
import { runOnce } from "./busy.js";
import { commentsSection } from "./comments.js";
import { showLoaded } from "./loading.js";
import { cardPlaceholders } from "./placeholders.js";
import { titleActions } from "./titleActions.js";
import { titleCard } from "./titleCard.js";

// The API sends this many entries per page, so a shorter page is the last one.
const PAGE_SIZE = 20;
const PLACEHOLDER_COUNT = 4;

/**
 * Shows friends' logs page by page, with a "Load more" button.
 *
 * @param loadPage receives a page number and returns a promise of its entries
 * @param renderEmpty fills the container when there is not a single entry
 * @param showsName false on the page of a friend, where the name is already at the top
 */
export function showFeedList(container, { loadPage, renderEmpty, showsName = true }) {
  const shownLogIds = new Set();
  const list = element("div", { className: "title-list" });
  const moreButton = element("button", { type: "button", className: "button" }, "Load more");
  let nextPage = 0;

  function showPage(entries) {
    // A log added in the meantime pushes older ones onto the next page, where they would appear a second time.
    const newEntries = entries.filter((entry) => !shownLogIds.has(entry.log.id));
    newEntries.forEach((entry) => shownLogIds.add(entry.log.id));
    const cards = newEntries.map((entry) => feedCard(entry, showsName));
    list.append(...cards);
    moreButton.hidden = entries.length < PAGE_SIZE;
    nextPage++;
    if (cards.length > 0) {
      restoreFocus(cards[0]);
    }
  }

  moreButton.onclick = () => runOnce(moreButton, async () => showPage(await loadPage(nextPage)));

  async function loadFirstPage() {
    const [entries] = await Promise.all([loadPage(nextPage), loadMyLogs()]);
    return entries;
  }

  showLoaded(container, loadFirstPage, (entries) => {
    if (entries.length === 0) {
      renderEmpty();
      return;
    }
    container.append(list, moreButton);
    showPage(entries);
  }, cardPlaceholders(PLACEHOLDER_COUNT));
}

function feedCard({ username, log, commentCount }, showsName) {
  const time = element("time", { dateTime: log.updatedAt }, formatTimeAgo(log.updatedAt));
  const byline = showsName
    ? element("p", { className: "byline" },
      avatar(username),
      element("span", {}, element("a", { href: friendAddress(username) }, username), " watched ", time))
    : element("p", { className: "muted" }, "Watched ", time);
  return titleCard({
    media: log.media,
    length: log.length,
    byline,
    rating: log.rating,
    extras: [
      log.comment && element("p", { className: "subtitle" }, log.comment),
      element("div", { className: "card-footer" },
        titleActions(log.media), commentsSection(log.id, commentCount)),
    ],
  });
}
