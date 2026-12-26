const VISIBLE_MS = 5000;

const notice = document.getElementById("notice");
let hideTimer;

/** Shows a short message at the bottom of the screen. Screen readers read it out (role="status"). */
export function showNotice(text) {
  clearTimeout(hideTimer);
  notice.textContent = text;
  hideTimer = setTimeout(() => {
    notice.textContent = "";
  }, VISIBLE_MS);
}
