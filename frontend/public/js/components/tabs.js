import { element } from "../dom.js";

/**
 * A row of buttons of which exactly one is chosen, for example to show only a part of a list.
 *
 * @param label what the buttons choose, read out by screen readers
 * @param tabs objects with a text, "isOpen", and "onOpen", which is called on a click
 */
export function tabRow(label, tabs) {
  return element("div", { className: "tabs", role: "group", ariaLabel: label }, ...tabs.map(({ text, isOpen, onOpen }) =>
    element("button", { type: "button", className: "tab", ariaPressed: String(isOpen), onclick: onOpen }, text)));
}
