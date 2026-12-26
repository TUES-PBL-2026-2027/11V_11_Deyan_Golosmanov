/** Every call to the SceneIt API. No other file uses fetch. */

const API_ROOT = "/api";
const HTTP_UNAUTHORIZED = 401;
const UNREACHABLE = "Cannot reach SceneIt. Check your connection and try again.";
const UNKNOWN_ERROR = "Something went wrong. Please try again.";

export const LOGIN_REQUIRED_EVENT = "login-required";

/** A failed request. The message can be shown to the user as it is. */
export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;
  }
}

// Accounts
export const register = (account) => request("POST", "/users", account);
export const login = (credentials) => request("POST", "/auth/login", credentials);
export const logout = () => request("POST", "/auth/logout");
export const getCurrentUser = () => request("GET", "/users/me");

// Titles and logs
export const searchTitles = (query) => request("GET", `/search?query=${encodeURIComponent(query)}`);
export const getTitle = ({ type, tmdbId }) => request("GET", `/titles/${type}/${tmdbId}`);
export const getRecommendations = () => request("GET", "/recommendations");
export const getMyLogs = () => request("GET", "/logs");
export const createLog = (media, entry) =>
  request("POST", "/logs", { tmdbId: media.tmdbId, type: media.type, ...entry });
export const updateLog = (logId, entry) => request("PUT", `/logs/${logId}`, entry);
export const deleteLog = (logId) => request("DELETE", `/logs/${logId}`);

// Feed and comments
export const getFeed = (page) => request("GET", `/feed?page=${page}`);
export const getFriendLogs = (username, page) =>
  request("GET", `/friends/${encodeURIComponent(username)}/logs?page=${page}`);
export const getComments = (logId) => request("GET", `/logs/${logId}/comments`);
export const addComment = (logId, text) => request("POST", `/logs/${logId}/comments`, { text });
export const deleteComment = (commentId) => request("DELETE", `/comments/${commentId}`);

// Friends
export const getFriends = () => request("GET", "/friends");
export const removeFriend = (username) => request("DELETE", `/friends/${encodeURIComponent(username)}`);
export const getIncomingRequests = () => request("GET", "/friends/requests/incoming");
export const getOutgoingRequests = () => request("GET", "/friends/requests/outgoing");
export const sendFriendRequest = (username) => request("POST", "/friends/requests", { username });
export const acceptFriendRequest = (requestId) => request("POST", `/friends/requests/${requestId}/accept`);
export const declineFriendRequest = (requestId) => request("POST", `/friends/requests/${requestId}/decline`);

async function request(method, path, body) {
  const response = await send(method, path, body);
  const data = await readJson(response);
  if (response.ok) {
    return data;
  }
  if (response.status === HTTP_UNAUTHORIZED) {
    document.dispatchEvent(new Event(LOGIN_REQUIRED_EVENT));
  }
  throw new ApiError(data?.error ?? UNKNOWN_ERROR, response.status);
}

async function send(method, path, body) {
  const options = { method };
  if (body !== undefined) {
    options.headers = { "Content-Type": "application/json" };
    options.body = JSON.stringify(body);
  }
  try {
    return await fetch(API_ROOT + path, options);
  } catch {
    // fetch fails like this only when no answer arrived at all, so there is no status to report.
    throw new ApiError(UNREACHABLE);
  }
}

// Some answers have no body (204), and an error page from a server in between is not JSON.
async function readJson(response) {
  const isJson = response.headers.get("Content-Type")?.includes("json");
  return isJson ? response.json() : null;
}
