import { element } from "./dom.js";
import { getUser } from "./session.js";
import { renderAuthPage } from "./pages/auth.js";
import { renderFeedPage } from "./pages/feed.js";
import { renderFriendPage } from "./pages/friend.js";
import { renderFriendsPage } from "./pages/friends.js";
import { renderRecommendationsPage } from "./pages/recommendations.js";
import { renderSearchPage } from "./pages/search.js";
import { renderTitlesPage } from "./pages/titles.js";

const APP_NAME = "SceneIt";

const START_PAGE = "";

// The key is the first part of the address after "#/". An address that does not exist opens the start page.
const PAGES = {
  [START_PAGE]: { title: "Feed", render: renderFeedPage },
  "for-you": { title: "For you", render: renderRecommendationsPage },
  search: { title: "Search", render: renderSearchPage },
  titles: { title: "My titles", render: renderTitlesPage },
  friends: { title: "Friends", render: renderFriendsPage },
};

const main = document.getElementById("main");
const nav = document.getElementById("site-nav");

/**
 * Shows the page for the current address. Without a login that is always the login page; the address stays,
 * so after logging in the user lands where they wanted to go.
 */
export function showCurrentPage() {
  const [, requestedName = "", parameter] = window.location.hash.split("/");
  const name = Object.hasOwn(PAGES, requestedName) ? requestedName : START_PAGE;
  const page = choosePage(name, parameter);
  document.title = `${page.title} - ${APP_NAME}`;
  markCurrentLink(name);

  // Every page gets a new container. An answer that arrives after the user has left finds its old
  // container removed and cannot change the page that is open now.
  const container = element("div", { className: "page" });
  main.replaceChildren(container);
  // Moves keyboard and screen reader users to the new content, as a normal page load would.
  main.focus();
  window.scrollTo(0, 0);
  page.render(container);
}

function choosePage(name, parameter) {
  if (!getUser()) {
    return { title: "Log in", render: renderAuthPage };
  }
  if (name === "friends" && parameter) {
    return { title: parameter, render: (container) => renderFriendPage(container, parameter) };
  }
  return PAGES[name];
}

function markCurrentLink(name) {
  for (const link of nav.querySelectorAll("a")) {
    const isCurrent = link.hash === `#/${name}`;
    link.ariaCurrent = isCurrent ? "page" : null;
  }
}
