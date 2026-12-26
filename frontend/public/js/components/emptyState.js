import { element } from "../dom.js";

/**
 * Tells the user why a page is empty and what to do next.
 *
 * @param links a list of { text, address }; the first one is the main step
 */
export function emptyState(heading, text, links = []) {
  const buttons = links.map(({ text: linkText, address }, index) =>
    element("a", { className: index === 0 ? "button button-main" : "button", href: address }, linkText));
  return element("section", { className: "empty" },
    element("h2", {}, heading),
    element("p", {}, text),
    buttons.length > 0 ? element("div", { className: "button-row" }, ...buttons) : null);
}
