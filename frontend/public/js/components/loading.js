import { ApiError } from "../api.js";
import { element } from "../dom.js";

/**
 * Fills the container with loaded data: first a loading sign, then the content, or an error with a retry button.
 *
 * @param load returns a promise of the data
 * @param render receives the data and fills the container
 */
export async function showLoaded(container, load, render) {
  container.replaceChildren(loadingSign());
  let data;
  try {
    data = await load();
  } catch (error) {
    if (!(error instanceof ApiError)) {
      throw error;
    }
    container.replaceChildren(errorWithRetry(error.message, () => showLoaded(container, load, render)));
    return;
  }
  // The user may have opened another page or started a newer search while this one was loading.
  if (container.isConnected) {
    container.replaceChildren();
    render(data);
  }
}

function loadingSign() {
  return element("div", { className: "loading", role: "status" },
    element("span", { className: "leader leader-loading", ariaHidden: "true" }),
    "Loading…");
}

function errorWithRetry(message, retry) {
  return element("div", { className: "load-error", role: "alert" },
    element("p", {}, message),
    element("button", { type: "button", className: "button", onclick: retry }, "Try again"));
}
