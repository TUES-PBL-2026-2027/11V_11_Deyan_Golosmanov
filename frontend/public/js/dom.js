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
