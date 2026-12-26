/**
 * The user's own logs, shared by all pages. Every page that shows titles needs them, to say what the user already
 * did with each one.
 */

import * as api from "./api.js";

const logsByTitle = new Map();

// TMDB numbers movies and shows separately, so the same number can mean one of each.
const titleKey = (media) => `${media.type}-${media.tmdbId}`;

/** Loads the logs again. Pages wait for this before they show titles. */
export async function loadMyLogs() {
  const logs = await api.getMyLogs();
  logsByTitle.clear();
  logs.forEach(rememberLog);
}

/** The user's log of a title, or null. */
export const findMyLog = (media) => logsByTitle.get(titleKey(media)) ?? null;

/** All logs, last changed first. */
export const getMyLogs = () =>
  [...logsByTitle.values()].sort((one, other) => new Date(other.updatedAt) - new Date(one.updatedAt));

export async function saveLog(media, entry) {
  const existing = findMyLog(media);
  const log = existing ? await api.updateLog(existing.id, entry) : await api.createLog(media, entry);
  rememberLog(log);
  return log;
}

export async function deleteLog(log) {
  await api.deleteLog(log.id);
  logsByTitle.delete(titleKey(log.media));
}

function rememberLog(log) {
  logsByTitle.set(titleKey(log.media), log);
}
