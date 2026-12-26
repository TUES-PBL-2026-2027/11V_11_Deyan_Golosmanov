import { ApiError, getIncomingRequests } from "../api.js";

const badge = document.getElementById("request-count");

/** Shows on the "Friends" link how many people wait for an answer. */
export function showRequestCount(count) {
  badge.hidden = count === 0;
  badge.textContent = `${count}`;
  badge.ariaLabel = `${count} waiting`;
}

export async function refreshRequestCount() {
  try {
    showRequestCount((await getIncomingRequests()).length);
  } catch (error) {
    if (!(error instanceof ApiError)) {
      throw error;
    }
    // The number is only a hint. The page itself already tells the user when the server cannot be reached.
    showRequestCount(0);
  }
}
