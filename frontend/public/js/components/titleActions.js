import { element, restoreFocus } from "../dom.js";
import { describeLog } from "../format.js";
import { deleteLog, findMyLog, saveLog } from "../myLogs.js";
import { PAGE_RESTORED_EVENT } from "../page.js";
import { runOnce } from "./busy.js";
import { openLogDialog } from "./logDialog.js";
import { showNotice } from "./notice.js";

const EMPTY_WATCHLIST_ENTRY = { status: "WATCHLIST", rating: null, watchedAt: null, comment: null };

/**
 * The buttons for what the user can do with a title: say they watched it, or keep it for later.
 *
 * @param onChange called after the user's log of this title was saved or deleted
 */
export function titleActions(media, onChange = () => {}) {
  const box = element("div", { className: "title-actions shows-my-logs" });
  let removedNote = null;

  function showButtons() {
    const log = findMyLog(media);
    box.replaceChildren(...(log?.status === "WATCHED"
      ? [element("p", { className: "log-state" }, describeLog(log)), watchedButton("Edit", log)]
      : [watchedButton("Seen it", log), watchlistButton(log)]));
  }

  function showChange(text) {
    showButtons();
    restoreFocus(box.querySelector("button"));
    showNotice(`${media.title}: ${text}`);
    onChange();
  }

  function watchedButton(text, log) {
    const onSaved = (savedLog) => showChange(describeLog(savedLog));
    return element("button", {
      type: "button",
      className: "button button-watched",
      ariaLabel: `${text}: ${media.title}`,
      onclick: () => openLogDialog({ media, log, status: "WATCHED", onSaved }),
    }, text);
  }

  // One button for both directions. A note comes back if the user removes the title by mistake.
  function watchlistButton(log) {
    const button = element("button", {
      type: "button",
      className: "button button-watchlist",
      ariaPressed: String(log !== null),
      ariaLabel: `Watchlist: ${media.title}`,
    }, "Watchlist");
    button.onclick = () => runOnce(button, async () => {
      if (log) {
        await deleteLog(log);
        removedNote = log.comment;
        showChange("Removed from your watchlist");
      } else {
        showChange(describeLog(await saveLog(media, { ...EMPTY_WATCHLIST_ENTRY, comment: removedNote })));
      }
    });
    return button;
  }

  box.addEventListener(PAGE_RESTORED_EVENT, showButtons);
  showButtons();
  return box;
}
