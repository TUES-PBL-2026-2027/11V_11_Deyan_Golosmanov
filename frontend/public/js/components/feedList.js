import { element, restoreFocus } from "../dom.js";
import { formatTimeAgo } from "../format.js";
import { runOnce } from "./busy.js";
import { commentsSection } from "./comments.js";
import { showLoaded } from "./loading.js";
import { logSummary } from "./logSummary.js";
import { titleCard } from "./titleCard.js";

// The API sends this many entries per page, so a shorter page is the last one.
const PAGE_SIZE = 20;

/**
 * Shows friends' logs page by page, with a "Load more" button.
 *
 * @param loadPage receives a page number and returns a promise of its entries
 * @param renderEmpty fills the container when there is not a single entry
 */
export function showFeedList(container, loadPage, renderEmpty) {
  const shownLogIds = new Set();
  const list = element("div", { className: "title-list" });
  const moreButton = element("button", { type: "button", className: "button" }, "Load more");
  let nextPage = 0;

  function showPage(entries) {
    // A log added in the meantime pushes older ones onto the next page, where they would appear a second time.
    const newEntries = entries.filter((entry) => !shownLogIds.has(entry.log.id));
    newEntries.forEach((entry) => shownLogIds.add(entry.log.id));
    const cards = newEntries.map(feedCard);
    list.append(...cards);
    moreButton.hidden = entries.length < PAGE_SIZE;
    nextPage++;
    if (cards.length > 0) {
      restoreFocus(cards[0]);
    }
  }

  moreButton.onclick = () => runOnce(moreButton, async () => showPage(await loadPage(nextPage)));

  showLoaded(container, () => loadPage(nextPage), (entries) => {
    if (entries.length === 0) {
      renderEmpty();
      return;
    }
    container.append(list, moreButton);
    showPage(entries);
  });
}

function feedCard({ username, log, commentCount }) {
  const byline = element("p", { className: "byline" },
    element("a", { href: `#/friends/${username}` }, username),
    " watched ",
    element("time", { dateTime: log.updatedAt }, formatTimeAgo(log.updatedAt)));
  return titleCard({
    media: log.media,
    length: log.length,
    byline,
    extras: [logSummary(log), commentsSection(log.id, commentCount)],
  });
}
