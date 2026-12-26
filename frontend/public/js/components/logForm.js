import { createLog, updateLog } from "../api.js";
import { element } from "../dom.js";
import { today } from "../format.js";
import { COMMENT_MAX_LENGTH } from "../limits.js";
import { onSubmit } from "./busy.js";
import { field, formError } from "./field.js";
import { ratingInput, readRating } from "./ratingInput.js";

/**
 * The form for logging a title or changing its log. A watchlist entry has only a note, because nobody can
 * rate or date something they have not watched yet.
 *
 * @param log the existing log, or null for a new one
 * @param status what the title becomes when the form is saved: "WATCHED" or "WATCHLIST"
 * @param onSaved receives the saved log
 */
export function logForm({ media, log = null, status, onSaved, onCancel }) {
  const isWatched = status === "WATCHED";
  const wasWatched = log?.status === "WATCHED";
  const rating = ratingInput(log?.rating);
  const watchedAt = element("input", {
    name: "watchedAt", type: "date", max: today(), value: wasWatched ? log.watchedAt ?? "" : today(),
  });
  const comment = element("textarea", {
    name: "comment", rows: 3, maxLength: COMMENT_MAX_LENGTH, value: log?.comment ?? "",
  });
  const error = formError();
  const saveButton = element("button", { className: "button button-main" }, "Save");

  const form = element("form", { className: "log-form", ariaLabel: `${media.title}: my log` },
    isWatched ? rating : null,
    isWatched ? field("Watched on (optional)", watchedAt) : null,
    field(isWatched ? "Comment (optional)" : "Note (optional)", comment),
    error,
    element("div", { className: "button-row" },
      saveButton,
      element("button", { type: "button", className: "button", onclick: onCancel }, "Cancel")));

  async function save() {
    const entry = {
      status,
      rating: isWatched ? readRating(form) : null,
      watchedAt: isWatched ? watchedAt.value || null : null,
      comment: comment.value.trim() || null,
    };
    onSaved(log ? await updateLog(log.id, entry) : await createLog(media, entry));
  }

  onSubmit(form, saveButton, error, save);
  return form;
}
