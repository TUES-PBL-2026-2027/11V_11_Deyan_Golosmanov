import { element } from "../dom.js";

/**
 * The poster of a title. If there is none, or it does not load, the title is written in its place. Screen readers skip
 * both, because the title always stands next to the poster as well.
 */
export function poster(media) {
  const frame = element("div", { className: "poster" });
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
