/** Starts the app and reacts to logging in and out. */

import { ApiError, getCurrentUser, LOGIN_REQUIRED_EVENT, logout } from "./api.js";
import { runOnce } from "./components/busy.js";
import { showLoaded } from "./components/loading.js";
import { showNotice } from "./components/notice.js";
import { refreshRequestCount } from "./components/requestBadge.js";
import { forgetPages, showCurrentPage } from "./router.js";
import { getUser, onUserChange, setUser } from "./session.js";

const HTTP_UNAUTHORIZED = 401;
const START_ADDRESS = "#/";

const main = document.getElementById("main");
const nav = document.getElementById("site-nav");
const account = document.getElementById("account");
const accountName = document.getElementById("account-name");
const logoutButton = document.getElementById("logout");

async function loadUser() {
  try {
    return await getCurrentUser();
  } catch (error) {
    if (error instanceof ApiError && error.status === HTTP_UNAUTHORIZED) {
      return null;
    }
    throw error;
  }
}

function showUser(user) {
  nav.hidden = !user;
  account.hidden = !user;
  accountName.textContent = user?.username ?? "";
  forgetPages();
  openPage();
}

function openPage() {
  showCurrentPage();
  if (getUser()) {
    refreshRequestCount();
  }
}

function handleLoginRequired() {
  // Without a user this is just a wrong password or the first check at start, and those show their own result.
  if (getUser()) {
    setUser(null);
    showNotice("Your session has ended. Please log in again.");
  }
}

async function logOut() {
  await logout();
  // The next user on this device should start at the feed, not on the page that was open last.
  window.history.replaceState(null, "", START_ADDRESS);
  setUser(null);
}

onUserChange(showUser);
document.addEventListener(LOGIN_REQUIRED_EVENT, handleLoginRequired);
logoutButton.addEventListener("click", () => runOnce(logoutButton, logOut));
window.addEventListener("hashchange", openPage);
// The router puts the page back where the user left it. The browser would try before the content is there.
window.history.scrollRestoration = "manual";

showLoaded(main, loadUser, setUser);
