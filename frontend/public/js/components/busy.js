import { ApiError } from "../api.js";
import { showNotice } from "./notice.js";

/**
 * Runs an action with its button disabled, so a double click cannot send it twice.
 *
 * @param showError receives the message if the API refuses; by default it appears as a notice
 */
export async function runOnce(button, action, showError = showNotice) {
  const hadFocus = document.activeElement === button;
  button.disabled = true;
  try {
    await action();
  } catch (error) {
    if (!(error instanceof ApiError)) {
      throw error;
    }
    showError(error.message);
  } finally {
    button.disabled = false;
    // Browsers take the focus away from a disabled button, which would send keyboard users back to the top.
    if (hadFocus && document.activeElement === document.body) {
      button.focus();
    }
  }
}

/**
 * Sends a form through JavaScript instead of loading a new page. A refusal is shown in the form's own error text.
 */
export function onSubmit(form, button, error, action) {
  form.onsubmit = (event) => {
    event.preventDefault();
    error.textContent = "";
    runOnce(button, action, (message) => {
      error.textContent = message;
    });
  };
}
