import { deleteLog, getMyLogs } from "../api.js";
import { commentsSection } from "../components/comments.js";
import { confirmButton } from "../components/confirmButton.js";
import { emptyState } from "../components/emptyState.js";
import { showLoaded } from "../components/loading.js";
import { logForm } from "../components/logForm.js";
import { logSummary } from "../components/logSummary.js";
import { showNotice } from "../components/notice.js";
import { titleCard } from "../components/titleCard.js";
import { element, restoreFocus } from "../dom.js";

const TABS = [
  { status: "WATCHED", label: "Watched", emptyHeading: "Nothing watched yet",
    emptyText: "Find something you have seen and rate it. Your ratings also make your recommendations better." },
  { status: "WATCHLIST", label: "Watchlist", emptyHeading: "Your watchlist is empty",
    emptyText: "Save titles here that you want to watch later. Only you can see this list." },
];

/** The user's own logs in two tabs. */
export function renderTitlesPage(container) {
  const content = element("div");
  container.append(element("h1", {}, "My titles"), content);
  showLoaded(content, getMyLogs, (logs) => showTab(content, logs, TABS[0]));
}

function showTab(content, logs, openTab) {
  const visibleLogs = logs.filter((log) => log.status === openTab.status);
  const showLogs = (changedLogs) => showTab(content, changedLogs, openTab);

  const actions = {
    onSaved(savedLog) {
      // The API lists the last changed log first, so the saved one moves to the front here too.
      showLogs([savedLog, ...logs.filter((log) => log.id !== savedLog.id)]);
      showNotice(`${savedLog.media.title} saved`);
    },
    onDeleted(deletedLog) {
      showLogs(logs.filter((log) => log.id !== deletedLog.id));
      showNotice(`${deletedLog.media.title} deleted`);
    },
  };

  content.replaceChildren(
    tabButtons(logs, openTab, (tab) => showTab(content, logs, tab)),
    visibleLogs.length > 0
      ? element("div", { className: "title-list" }, ...visibleLogs.map((log) => logCard(log, actions)))
      : emptyState(openTab.emptyHeading, openTab.emptyText, [{ text: "Search titles", address: "#/search" }]));
  restoreFocus(content.querySelector("[aria-pressed=true]"));
}

function tabButtons(logs, openTab, onOpen) {
  const buttons = TABS.map((tab) => {
    const count = logs.filter((log) => log.status === tab.status).length;
    return element("button",
      { type: "button", className: "tab", ariaPressed: String(tab === openTab), onclick: () => onOpen(tab) },
      `${tab.label} (${count})`);
  });
  return element("div", { className: "tabs", role: "group", ariaLabel: "Lists" }, ...buttons);
}

function logCard(log, actions) {
  const details = element("div", { className: "log-details" });

  function showDetails() {
    details.replaceChildren(logSummary(log), logButtons(log, showForm, actions.onDeleted));
    restoreFocus(details.querySelector("button"));
  }

  function showForm(status) {
    details.replaceChildren(logForm({
      media: log.media, log, status, onSaved: actions.onSaved, onCancel: showDetails,
    }));
    details.querySelector("input:checked, textarea").focus();
  }

  showDetails();
  return titleCard({
    media: log.media,
    length: log.length,
    extras: log.status === "WATCHED" ? [details, commentsSection(log.id)] : [details],
  });
}

function logButtons(log, showForm, onDeleted) {
  const formButton = (text, status) =>
    element("button", { type: "button", className: "button", onclick: () => showForm(status) }, text);
  return element("div", { className: "button-row" },
    log.status === "WATCHLIST" ? formButton("I watched it", "WATCHED") : null,
    formButton(log.status === "WATCHLIST" ? "Edit note" : "Edit", log.status),
    confirmButton({
      label: "Delete",
      question: "Delete this title and its comments?",
      confirmLabel: "Delete title",
      action: async () => {
        await deleteLog(log.id);
        onDeleted(log);
      },
    }));
}
