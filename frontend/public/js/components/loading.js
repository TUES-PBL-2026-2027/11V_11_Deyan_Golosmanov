import { ApiError } from "../api.js";
import { element } from "../dom.js";

const HTTP_NOT_FOUND = 404;

/**
 * Fills the container with loaded data: first a loading sign, then the content, or an error. The error has a retry
 * button if trying again can help.
 *
 * @param load returns a promise of the data
 * @param render receives the data and fills the container
 * @param placeholder what stands in the container until the data arrives
 */
export async function showLoaded(container, load, render, placeholder = loadingSign()) {
  container.replaceChildren(placeholder);
  container.ariaBusy = "true";
  let data;
  try {
    data = await load();
  } catch (error) {
    if (!(error instanceof ApiError)) {
      throw error;
    }
    container.replaceChildren(loadError(error, () => showLoaded(container, load, render, placeholder)));
    return;
  } finally {
    container.ariaBusy = null;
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

function loadError(error, retry) {
  // Something that does not exist will not appear by asking again.
  const canRetry = error.status !== HTTP_NOT_FOUND;
  return element("div", { className: "load-error", role: "alert" },
    element("p", {}, error.message),
    canRetry ? element("button", { type: "button", className: "button", onclick: retry }, "Try again") : null);
}
