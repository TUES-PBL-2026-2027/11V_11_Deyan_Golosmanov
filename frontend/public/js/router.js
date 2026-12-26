import { closeDialog } from "./components/dialog.js";
import { element } from "./dom.js";
import { PAGE_RESTORED_EVENT, setPageTitle } from "./page.js";
import { getUser } from "./session.js";
import { renderAuthPage } from "./pages/auth.js";
import { renderFeedPage } from "./pages/feed.js";
import { renderFriendPage } from "./pages/friend.js";
import { renderFriendsPage } from "./pages/friends.js";
import { renderRecommendationsPage } from "./pages/recommendations.js";
import { renderSearchPage } from "./pages/search.js";
import { renderTitlePage } from "./pages/title.js";
import { renderTitlesPage } from "./pages/titles.js";

const START_PAGE = "";

// The key is the first part of the address after "#/". An address that does not exist opens the start page.
const PAGES = {
  [START_PAGE]: { title: "Feed", render: renderFeedPage },
  "for-you": { title: "For you", render: renderRecommendationsPage },
  search: { title: "Search", render: renderSearchPage },
  titles: { title: "My titles", render: renderTitlesPage },
  title: { title: "Title", render: renderTitlePage },
  friends: { title: "Friends", render: renderFriendsPage },
};

// Pages the user has left stay in memory, so "Back" shows them at once and exactly as they were: same place in the
// list, same search results. Older ones are dropped and simply load again.
const MAX_KEPT_PAGES = 5;
const keptPages = new Map();
let openPage = null;
// The browser remembers page numbers even after a reload, so they must not start from 1 again.
let nextPageId = Date.now();

const main = document.getElementById("main");
const nav = document.getElementById("site-nav");

/**
 * Shows the page for the current address. Without a login that is always the login page; the address stays,
 * so after logging in the user lands where they wanted to go.
 */
export function showCurrentPage() {
  keepOpenPage();
  closeDialog();
  // Only "Back" and "Forward" lead to an address that already has a number. A click on a link opens a fresh page.
  const keptPage = keptPages.get(window.history.state?.pageId);
  if (keptPage) {
    restorePage(keptPage);
  } else {
    openNewPage();
  }
}

/** Forgets everything on the screen and in memory. Needed when another user logs in or out. */
export function forgetPages() {
  keptPages.clear();
  openPage = null;
}

function openNewPage() {
  const [name, parameter] = readAddress();
  const page = choosePage(name, parameter);
  const id = nextPageId++;
  window.history.replaceState({ pageId: id }, "");

  // Every page gets a new container. An answer that arrives after the user has left finds its old
  // container removed and cannot change the page that is open now.
  const container = element("div", { className: "page" });
  showPage({ id, name, title: page.title, container });
  // Moves keyboard and screen reader users to the new content, as a normal page load would.
  main.focus({ preventScroll: true });
  window.scrollTo(0, 0);
  page.render(container, parameter);
}

function restorePage(page) {
  keptPages.delete(page.id);
  showPage(page);
  for (const part of page.container.querySelectorAll(".shows-my-logs")) {
    part.dispatchEvent(new Event(PAGE_RESTORED_EVENT));
  }
  (page.focused?.isConnected ? page.focused : main).focus({ preventScroll: true });
  window.scrollTo(0, page.scrollTop);
}

function showPage(page) {
  openPage = page;
  setPageTitle(page.title);
  markCurrentLink(page.name);
  main.replaceChildren(page.container);
}

function keepOpenPage() {
  // A page that is still loading would stay unfinished, because its answer arrives while it is not on the screen.
  if (!openPage || openPage.container.querySelector("[aria-busy=true]")) {
    return;
  }
  keptPages.set(openPage.id, { ...openPage, scrollTop: window.scrollY, focused: document.activeElement });
  if (keptPages.size > MAX_KEPT_PAGES) {
    const [oldestId] = keptPages.keys();
    keptPages.delete(oldestId);
  }
}

function readAddress() {
  const [, requestedName = "", parameter = ""] = window.location.hash.split("/");
  return [Object.hasOwn(PAGES, requestedName) ? requestedName : START_PAGE, decodeText(parameter)];
}

function decodeText(text) {
  try {
    return decodeURIComponent(text);
  } catch {
    // Somebody typed a "%" by hand, so the text was never encoded.
    return text;
  }
}

function choosePage(name, parameter) {
  if (!getUser()) {
    return { title: "Log in", render: renderAuthPage };
  }
  if (name === "friends" && parameter) {
    return { title: parameter, render: renderFriendPage };
  }
  return PAGES[name];
}

function markCurrentLink(name) {
  for (const link of nav.querySelectorAll("a")) {
    const isCurrent = link.hash === `#/${name}`;
    link.ariaCurrent = isCurrent ? "page" : null;
  }
}
