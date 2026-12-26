import { getFriendLogs } from "../api.js";
import { avatar } from "../components/avatar.js";
import { emptyState } from "../components/emptyState.js";
import { showFeedList } from "../components/feedList.js";
import { element } from "../dom.js";

/** Everything one friend has watched. */
export function renderFriendPage(container, username) {
  const content = element("div");
  container.append(
    element("p", { className: "back" }, element("a", { href: "#/friends" }, "All friends")),
    element("h1", { className: "person-heading" }, avatar(username), username),
    content);
  showFeedList(content, {
    loadPage: (page) => getFriendLogs(username, page),
    renderEmpty() {
      content.append(emptyState("Nothing watched yet", `${username} has not logged a watched title.`));
    },
    showsName: false,
  });
}
