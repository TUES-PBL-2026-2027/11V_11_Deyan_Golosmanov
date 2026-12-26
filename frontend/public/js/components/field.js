import { element } from "../dom.js";

/** A form field with a visible label. The label wraps the input, so clicking the text focuses the input. */
export function field(labelText, input, hint = null) {
  return element("label", { className: "field" },
    element("span", { className: "field-label" }, labelText),
    input,
    hint && element("span", { className: "field-hint" }, hint));
}

/** An empty place for the error of one form. It exists from the start because screen readers only announce changes. */
export function formError() {
  return element("p", { className: "form-error", role: "alert" });
}
