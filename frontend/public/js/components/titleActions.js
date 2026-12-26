import { createLog } from "../api.js";
import { element } from "../dom.js";
import { RATING_MAX } from "../limits.js";
import { runOnce } from "./busy.js";
import { logForm } from "./logForm.js";
import { showNotice } from "./notice.js";

const WATCHLIST_ENTRY = { status: "WATCHLIST", rating: null, watchedAt: null, comment: null };

/**
 * The "Watched" and "Watchlist" buttons for a title found by search or recommended.
 *
 * @param existingLog the user's own log of this title, or null. Logging a title again replaces the old log,
 *     so a title that is already logged is edited instead, with its old values in the form.
 */
export function titleActions(media, existingLog = null) {
  const box = element("div", { className: "title-actions" });
  let log = existingLog;

  function showButtons() {
    const watchedButton = element("button",
      { type: "button", className: log ? "button" : "button button-main", onclick: showForm },
      log?.status === "WATCHED" ? "Edit my log" : "Watched");
    const children = log
      ? [element("p", { className: "log-state" }, describeState(log)), watchedButton]
      : [watchedButton, watchlistButton()];
    box.replaceChildren(...children);
  }

  function watchlistButton() {
    const button = element("button", { type: "button", className: "button" }, "Watchlist");
    button.onclick = () => runOnce(button, async () => {
      showSaved(await createLog(media, WATCHLIST_ENTRY));
    });
    return button;
  }

  function showForm() {
    box.replaceChildren(logForm({ media, log, status: "WATCHED", onSaved: showSaved, onCancel: closeForm }));
    box.querySelector("input:checked").focus();
  }

  function showSaved(savedLog) {
    log = savedLog;
    closeForm();
    showNotice(`${media.title}: ${describeState(log)}`);
  }

  function closeForm() {
    showButtons();
    box.querySelector("button").focus();
  }

  showButtons();
  return box;
}

function describeState(log) {
  if (log.status === "WATCHLIST") {
    return "On your watchlist";
  }
  return log.rating ? `You gave it ${log.rating}/${RATING_MAX}` : "You watched it";
}
