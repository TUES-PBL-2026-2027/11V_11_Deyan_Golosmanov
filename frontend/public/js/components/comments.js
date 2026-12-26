import { addComment, deleteComment, getComments } from "../api.js";
import { element, restoreFocus } from "../dom.js";
import { countLabel, formatTimeAgo } from "../format.js";
import { COMMENT_MAX_LENGTH } from "../limits.js";
import { getUser } from "../session.js";
import { onSubmit } from "./busy.js";
import { confirmButton } from "./confirmButton.js";
import { field, formError } from "./field.js";
import { showLoaded } from "./loading.js";

/**
 * A button that opens the comments of a log below itself. They are loaded only when somebody opens them.
 *
 * @param commentCount the number for the button, or null if it is not known yet
 */
export function commentsSection(logId, commentCount = null) {
  const panel = element("div", { className: "comments-panel", hidden: true, tabIndex: -1 });
  const toggle = element("button", { type: "button", className: "button button-quiet", ariaExpanded: "false" });
  const showCount = (count) => {
    toggle.textContent = buttonText(count);
  };

  toggle.onclick = () => {
    panel.hidden = !panel.hidden;
    toggle.ariaExpanded = String(!panel.hidden);
    if (!panel.hidden) {
      showLoaded(panel, () => getComments(logId), (comments) => renderComments(panel, logId, comments, showCount));
    }
  };

  showCount(commentCount);
  return element("div", { className: "comments" }, toggle, panel);
}

function buttonText(count) {
  if (count === null) {
    return "Comments";
  }
  return count === 0 ? "Comment" : countLabel(count, "comment");
}

function renderComments(panel, logId, comments, showCount) {
  const list = element("ul", { className: "comment-list" });
  const updateCount = () => showCount(list.children.length);
  const afterDelete = () => {
    updateCount();
    restoreFocus(panel);
  };
  const addToList = (comment) => list.append(commentItem(comment, afterDelete));

  comments.forEach(addToList);
  updateCount();
  panel.append(list, commentForm(logId, (comment) => {
    addToList(comment);
    updateCount();
  }));
}

function commentItem(comment, onDeleted) {
  const item = element("li", { className: "comment" },
    element("p", { className: "comment-head" },
      element("strong", {}, comment.author),
      element("time", { dateTime: comment.createdAt }, formatTimeAgo(comment.createdAt))),
    element("p", { className: "comment-text" }, comment.text));

  if (comment.author === getUser()?.username) {
    item.append(confirmButton({
      label: "Delete",
      question: "Delete this comment?",
      confirmLabel: "Delete comment",
      action: async () => {
        await deleteComment(comment.id);
        item.remove();
        onDeleted();
      },
    }));
  }
  return item;
}

function commentForm(logId, onAdded) {
  const text = element("textarea", { name: "comment", rows: 2, required: true, maxLength: COMMENT_MAX_LENGTH });
  const error = formError();
  const sendButton = element("button", { className: "button" }, "Send");
  const form = element("form", { className: "comment-form" }, field("Your comment", text), error, sendButton);

  async function send() {
    onAdded(await addComment(logId, text.value));
    form.reset();
  }

  onSubmit(form, sendButton, error, send);
  return form;
}
