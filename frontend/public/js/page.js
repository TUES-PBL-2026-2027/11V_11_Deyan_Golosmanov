/** What pages and their parts share with the router. */

const APP_NAME = "SceneIt";

/** Sent to the parts of a page that show the user's own logs when "Back" brings the page onto the screen again. */
export const PAGE_RESTORED_EVENT = "page-restored";

/** Sets the text of the browser tab. */
export function setPageTitle(title) {
  document.title = `${title} - ${APP_NAME}`;
}
