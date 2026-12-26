import { element } from "../dom.js";

let openDialogElement = null;

/**
 * Shows content in a window above the page. The browser itself keeps the focus inside, closes it with Escape and gives
 * the focus back to the button that opened it.
 *
 * @param label what the dialog is for, read out by screen readers
 */
export function openDialog(label, ...content) {
  closeDialog();
  const dialog = element("dialog", { className: "dialog", ariaLabel: label }, ...content);
  dialog.onclose = () => {
    dialog.remove();
    if (openDialogElement === dialog) {
      openDialogElement = null;
    }
  };
  document.body.append(dialog);
  dialog.showModal();
  openDialogElement = dialog;
  return dialog;
}

/** Closes the open dialog, if there is one. */
export function closeDialog() {
  openDialogElement?.close();
}
