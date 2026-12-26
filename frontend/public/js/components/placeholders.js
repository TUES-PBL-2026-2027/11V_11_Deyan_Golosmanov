import { element } from "../dom.js";

/** Grey shapes in the size of the real cards, so the page does not jump when the titles arrive. */
export const cardPlaceholders = (count) => placeholders("title-list", count, () =>
  element("div", { className: "title-card" },
    element("div", { className: "poster placeholder" }),
    element("div", { className: "title-body" },
      element("div", { className: "placeholder placeholder-title" }),
      element("div", { className: "placeholder placeholder-line" }))));

/** The same for a grid or row of posters. */
export const posterPlaceholders = (className, count) => placeholders(className, count, () =>
  element("div", { className: "poster placeholder" }));

function placeholders(className, count, createShape) {
  return element("div", { role: "status" },
    element("span", { className: "visually-hidden" }, "Loading…"),
    element("div", { className, ariaHidden: "true" }, ...Array.from({ length: count }, createShape)));
}
