import { titleAddress } from "../addresses.js";
import { element } from "../dom.js";

/**
 * The poster of a title. If there is none, or it does not load, the title is written in its place. Screen readers skip
 * both, because the title always stands next to the poster as well.
 */
export function poster(media) {
  return fillPoster(element("div", { className: "poster" }), media);
}

/** A poster that opens the title. The keyboard skips it, because the title next to it is the same link. */
export function posterLink(media) {
  return fillPoster(
    element("a", { className: "poster", href: titleAddress(media), tabIndex: -1, ariaHidden: "true" }), media);
}

function fillPoster(frame, media) {
  if (!media.posterUrl) {
    frame.append(posterText(media));
    return frame;
  }
  const image = element("img", { alt: "", loading: "lazy", src: media.posterUrl });
  image.onerror = () => image.replaceWith(posterText(media));
  frame.append(image);
  return frame;
}

function posterText(media) {
  return element("span", { className: "poster-text", ariaHidden: "true" }, media.title);
}
