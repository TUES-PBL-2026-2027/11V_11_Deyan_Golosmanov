import { element } from "../dom.js";

/** A round picture with the first letter of a username. */
export function avatar(username) {
  return element("span", { className: "avatar", ariaHidden: "true" }, username.charAt(0));
}
