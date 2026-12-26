/**
 * Creates an HTML element. Children given as strings become plain text, never HTML, so usernames,
 * comments and titles from the API cannot add tags or scripts to the page.
 *
 * @param properties JavaScript properties of the element, for example { className: "card", onclick: open }
 * @param children elements or strings; null is skipped, which keeps optional parts easy to write
 */
export function element(tag, properties = {}, ...children) {
  const node = document.createElement(tag);
  Object.assign(node, properties);
  node.append(...children.filter((child) => child !== null));
  return node;
}

/**
 * Call this after replacing a part of the page. If the focused button was in the old part, the browser has dropped
 * the focus and keyboard users would start again from the top, so the target gets it. Otherwise nothing changes.
 */
export function restoreFocus(target) {
  if (document.activeElement === document.body) {
    target.focus({ preventScroll: true });
  }
}
