import { friendAddress, readTitleKey } from "../addresses.js";
import { getTitle } from "../api.js";
import { avatar } from "../components/avatar.js";
import { commentsSection } from "../components/comments.js";
import { confirmButton } from "../components/confirmButton.js";
import { emptyState } from "../components/emptyState.js";
import { showLoaded } from "../components/loading.js";
import { openLogDialog } from "../components/logDialog.js";
import { showNotice } from "../components/notice.js";
import { poster } from "../components/poster.js";
import { ratingMark } from "../components/ratingMark.js";
import { titleActions } from "../components/titleActions.js";
import { element, restoreFocus } from "../dom.js";
import { describeMedia, formatDate, formatTimeAgo } from "../format.js";
import { deleteLog, findMyLog, loadMyLogs } from "../myLogs.js";
import { setPageTitle } from "../page.js";
import { getUser } from "../session.js";

const PUBLIC_RATING_DIGITS = 1;

/** One movie or show: what it is about, the user's own log, and what friends thought. */
export function renderTitlePage(container, keyText) {
  const key = readTitleKey(keyText);
  if (!key) {
    container.append(emptyState("There is no such title", "The address may be incomplete. Try to find it by name.",
      [{ text: "Search titles", address: "#/search" }]));
    return;
  }
  showLoaded(container, () => loadTitle(key), (title) => {
    setPageTitle(title.media.title);
    showTitle(container, title);
  });
}

async function loadTitle(key) {
  const [title] = await Promise.all([getTitle(key), loadMyLogs()]);
  return title;
}

function showTitle(container, title) {
  const { media, friendLogs } = title;
  const ownLog = element("div", { tabIndex: -1 });
  const actions = element("div");

  // The buttons at the top and the user's log below show the same thing, so a change in one updates both.
  function showOwnLog() {
    actions.replaceChildren(titleActions(media, showOwnLog));
    const log = findMyLog(media);
    ownLog.replaceChildren(...(log ? [ownLogSection(log, showOwnLog)] : []));
    restoreFocus(actions.querySelector("button"));
  }

  showOwnLog();
  container.append(
    hero(title, actions),
    element("div", { className: "title-sections" }, ownLog, friendsSection(friendLogs)));
}

function hero({ media, length, overview, backdropUrl, publicRating }, actions) {
  return element("article", { className: "hero" },
    backdropUrl ? element("img", { className: "hero-picture", src: backdropUrl, alt: "" }) : null,
    poster(media),
    element("div", { className: "hero-body" },
      element("h1", {}, media.title),
      element("p", { className: "title-details" }, describeMedia(media, length)),
      publicRating === null ? null : element("p", { className: "public-rating" },
        element("strong", {}, publicRating.toFixed(PUBLIC_RATING_DIGITS)), " on TMDB"),
      element("p", { className: "overview" }, overview ?? "Nobody has written a description yet."),
      actions));
}

function ownLogSection(log, onChange) {
  return element("section", { className: "opinions" },
    ...(log.status === "WATCHED" ? ownOpinion(log, onChange) : watchlistNote(log, onChange)));
}

function ownOpinion(log, onChange) {
  const { username } = getUser();
  const deleteButton = confirmButton({
    label: "Delete",
    question: "Delete your log and its comments?",
    confirmLabel: "Delete log",
    action: async () => {
      await deleteLog(log);
      showNotice(`${log.media.title} deleted`);
      onChange();
    },
  });
  return [
    element("h2", {}, "Your log"),
    opinion({
      username,
      heading: ["You", log.watchedAt ? ` watched it on ${formatDate(log.watchedAt)}` : " watched it"],
      log,
      buttons: [commentsSection(log.id), deleteButton],
    }),
  ];
}

function watchlistNote(log, onChange) {
  const onSaved = () => {
    showNotice(`${log.media.title} saved`);
    onChange();
  };
  return [
    element("h2", {}, "On your watchlist"),
    log.comment && element("p", { className: "subtitle" }, log.comment),
    element("div", { className: "button-row" },
      element("button", {
        type: "button",
        className: "button",
        onclick: () => openLogDialog({ media: log.media, log, status: log.status, onSaved }),
      }, log.comment ? "Edit note" : "Add a note")),
  ];
}

function friendsSection(friendLogs) {
  return element("section", { className: "opinions" },
    element("h2", {}, "What your friends thought"),
    ...(friendLogs.length > 0
      ? friendLogs.map(friendOpinion)
      : [element("p", { className: "muted" }, "None of your friends has watched it yet.")]));
}

function friendOpinion({ username, log, commentCount }) {
  return opinion({
    username,
    heading: [element("a", { href: friendAddress(username) }, username), ` ${formatTimeAgo(log.updatedAt)}`],
    log,
    buttons: [commentsSection(log.id, commentCount)],
  });
}

function opinion({ username, heading, log, buttons }) {
  return element("article", { className: "opinion" },
    avatar(username),
    element("div", { className: "opinion-body" },
      element("p", {}, ...heading),
      log.comment && element("p", { className: "subtitle" }, log.comment),
      element("div", { className: "card-footer" }, ...buttons)),
    log.rating && ratingMark(log.rating));
}
