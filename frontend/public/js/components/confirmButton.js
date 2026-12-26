import { element } from "../dom.js";
import { runOnce } from "./busy.js";

/**
 * A button for something that cannot be undone. The first click only asks; the second one does it.
 *
 * @param action runs after the user confirms; returns a promise
 */
export function confirmButton({ label, question, confirmLabel, action }) {
  const box = element("div", { className: "confirm" });
  const openButton = element("button", { type: "button", className: "button button-quiet", onclick: ask }, label);
  const confirm = element("button", { type: "button", className: "button button-danger" }, confirmLabel);
  const cancel = element("button", { type: "button", className: "button button-quiet", onclick: close }, "Cancel");
  confirm.onclick = () => runOnce(confirm, action);

  function ask() {
    box.replaceChildren(element("span", { className: "confirm-question" }, question), confirm, cancel);
    // The safe choice gets the focus, so pressing Enter twice by accident deletes nothing.
    cancel.focus();
  }

  function close() {
    box.replaceChildren(openButton);
    openButton.focus();
  }

  box.append(openButton);
  return box;
}
