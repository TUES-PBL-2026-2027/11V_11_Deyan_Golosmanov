import { friendAddress } from "../addresses.js";
import * as api from "../api.js";
import { avatar } from "../components/avatar.js";
import { onSubmit, runOnce } from "../components/busy.js";
import { confirmButton } from "../components/confirmButton.js";
import { field, formError } from "../components/field.js";
import { showLoaded } from "../components/loading.js";
import { showNotice } from "../components/notice.js";
import { showRequestCount } from "../components/requestBadge.js";
import { element, restoreFocus } from "../dom.js";
import { USERNAME_MAX_LENGTH } from "../limits.js";
import { getUser } from "../session.js";

export function renderFriendsPage(container) {
  const lists = element("div", { className: "friend-lists", tabIndex: -1 });
  const reload = () => showLoaded(lists, loadLists, (data) => {
    lists.append(...friendSections(data, reload));
    showRequestCount(data.incoming.length);
    restoreFocus(lists);
  });
  container.append(
    element("h1", {}, "Friends"),
    element("p", { className: "lead" },
      "Your friends can add you as ", element("strong", { className: "own-name" }, getUser().username), "."),
    requestForm(reload),
    lists);
  reload();
}

async function loadLists() {
  const [incoming, outgoing, friends] = await Promise.all([
    api.getIncomingRequests(),
    api.getOutgoingRequests(),
    api.getFriends(),
  ]);
  return { incoming, outgoing, friends };
}

function requestForm(onSent) {
  const username = element("input", {
    name: "username", required: true, maxLength: USERNAME_MAX_LENGTH, autocomplete: "off", autocapitalize: "none",
    spellcheck: false,
  });
  const error = formError();
  const sendButton = element("button", { className: "button button-main" }, "Send request");
  const form = element("form", { className: "inline-form" },
    field("Add a friend by username", username), sendButton, error);

  async function send() {
    const request = await api.sendFriendRequest(username.value);
    form.reset();
    showNotice(`Request sent to ${request.addressee}`);
    onSent();
  }

  onSubmit(form, sendButton, error, send);
  return form;
}

function friendSections({ incoming, outgoing, friends }, reload) {
  const sections = [
    section("Your friends", friends.map((friend) => friendRow(friend, reload)),
      "No friends yet. Tell a friend your username, or ask for theirs and send a request."),
  ];
  if (outgoing.length > 0) {
    sections.unshift(section("Waiting for an answer", outgoing.map(outgoingRow)));
  }
  if (incoming.length > 0) {
    sections.unshift(section("Requests for you", incoming.map((request) => incomingRow(request, reload))));
  }
  return sections;
}

function section(heading, rows, emptyText) {
  return element("section", {},
    element("h2", {}, heading),
    rows.length > 0
      ? element("ul", {}, ...rows)
      : element("p", { className: "muted" }, emptyText));
}

function incomingRow(request, reload) {
  return personRow(request.requester, element("strong", {}, request.requester),
    actionButton("Accept", "button button-main", async () => {
      await api.acceptFriendRequest(request.id);
      showNotice(`You and ${request.requester} are now friends`);
      reload();
    }),
    actionButton("Decline", "button", async () => {
      await api.declineFriendRequest(request.id);
      reload();
    }));
}

function outgoingRow(request) {
  return personRow(request.addressee, element("strong", {}, request.addressee),
    element("span", { className: "muted" }, "Request sent"));
}

function friendRow(friend, reload) {
  return personRow(friend.username, element("a", { href: friendAddress(friend.username) }, friend.username),
    confirmButton({
      label: "Remove",
      question: `Remove ${friend.username}?`,
      confirmLabel: "Remove friend",
      action: async () => {
        await api.removeFriend(friend.username);
        reload();
      },
    }));
}

function personRow(username, name, ...actions) {
  return element("li", { className: "person" },
    element("div", { className: "person-name" }, avatar(username), name),
    element("div", { className: "button-row" }, ...actions));
}

function actionButton(text, className, action) {
  const button = element("button", { type: "button", className }, text);
  button.onclick = () => runOnce(button, action);
  return button;
}
