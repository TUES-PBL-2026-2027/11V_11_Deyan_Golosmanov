import { element } from "../dom.js";
import { RATING_MAX } from "../limits.js";

const FIELD_NAME = "rating";
const NO_RATING = "";

/** Radio buttons from 1 to 10, plus "No rating". Real radio buttons work with the arrow keys by themselves. */
export function ratingInput(currentRating) {
  const scale = element("div", { className: "rating-scale" });
  for (let value = 1; value <= RATING_MAX; value++) {
    scale.append(option(String(value), String(value), value === currentRating));
  }
  return element("fieldset", { className: "rating-input" },
    element("legend", { className: "field-label" }, "Rating"),
    scale,
    option(NO_RATING, "No rating", !currentRating));
}

/** Reads the chosen rating from the form that contains the input: a number, or null for "No rating". */
export function readRating(form) {
  const value = form.elements[FIELD_NAME].value;
  return value === NO_RATING ? null : Number(value);
}

function option(value, text, checked) {
  return element("label", { className: "rating-option" },
    element("input", { type: "radio", name: FIELD_NAME, value, checked }),
    element("span", {}, text));
}
