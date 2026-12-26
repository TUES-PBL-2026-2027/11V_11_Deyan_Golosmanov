import { element } from "../dom.js";
import { describeMedia } from "../format.js";
import { closeDialog, openDialog } from "./dialog.js";
import { logForm } from "./logForm.js";
import { poster } from "./poster.js";

/**
 * Asks what the user thought of a title and saves it as watched, or lets them change the note of a watchlist entry.
 *
 * @param log the existing log, or null for a new one
 * @param status "WATCHED" or "WATCHLIST"
 * @param onSaved receives the saved log after the dialog has closed
 */
export function openLogDialog({ media, log, status, onSaved }) {
  const form = logForm({
    media,
    log,
    status,
    onSaved(savedLog) {
      closeDialog();
      onSaved(savedLog);
    },
    onCancel: closeDialog,
  });
  openDialog(`${media.title}: my log`,
    element("div", { className: "dialog-head" },
      poster(media),
      element("div", {},
        element("h2", {}, media.title),
        element("p", { className: "title-details" }, describeMedia(media)))),
    form);
  form.querySelector("input:checked, textarea").focus();
}
