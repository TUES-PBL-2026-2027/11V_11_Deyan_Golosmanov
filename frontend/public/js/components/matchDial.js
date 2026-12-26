import { element } from "../dom.js";

const PERCENT = 100;

/** The match score, drawn like the countdown at the start of an old film: the hand stops at the percentage. */
export function matchDial(score) {
  const percent = Math.round(score * PERCENT);
  const dial = element("p", { className: "leader match-dial" },
    element("span", { className: "match-number" }, `${percent}%`),
    element("span", { className: "match-label" }, "match"));
  dial.style.setProperty("--swept", `${percent}%`);
  return dial;
}
