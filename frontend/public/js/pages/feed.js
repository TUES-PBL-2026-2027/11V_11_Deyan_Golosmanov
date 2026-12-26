import { getFeed, getFriends } from "../api.js";
import { emptyState } from "../components/emptyState.js";
import { showFeedList } from "../components/feedList.js";
import { showLoaded } from "../components/loading.js";
import { recommendationRow } from "../components/recommendationRow.js";
import { element } from "../dom.js";

export function renderFeedPage(container) {
  const content = element("div");
  container.append(recommendationRow(), element("h1", {}, "What your friends watched"), content);
  showFeedList(content, { loadPage: getFeed, renderEmpty: () => showEmptyFeed(content) });
}

// An empty feed has two different reasons, and each one needs another next step.
function showEmptyFeed(content) {
  showLoaded(content, getFriends, (friends) => {
    content.append(friends.length === 0 ? withoutFriends() : withQuietFriends());
  });
}

function withoutFriends() {
  return emptyState(
    "Nobody is here yet",
    "SceneIt gets good with friends. Add one by username and their ratings and comments appear here. "
      + "You can also start by logging something you watched.",
    [{ text: "Add a friend", address: "#/friends" }, { text: "Log a title", address: "#/search" }]);
}

function withQuietFriends() {
  return emptyState(
    "Your friends have not logged anything yet",
    "Be the first. Log something you watched, and they will see it in their feed.",
    [{ text: "Log a title", address: "#/search" }]);
}
