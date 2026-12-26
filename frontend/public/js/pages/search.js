import { getMyLogs, searchTitles } from "../api.js";
import { field } from "../components/field.js";
import { showLoaded } from "../components/loading.js";
import { titleActions } from "../components/titleActions.js";
import { titleCard } from "../components/titleCard.js";
import { element } from "../dom.js";
import { countLabel } from "../format.js";
import { SEARCH_MAX_LENGTH, SEARCH_MIN_LENGTH } from "../limits.js";

// Waiting for a pause in the typing saves one request per letter.
const TYPING_PAUSE_MS = 400;

export function renderSearchPage(container) {
  const input = element("input", {
    name: "query", type: "search", autocomplete: "off", maxLength: SEARCH_MAX_LENGTH,
    placeholder: "Dune, Severance, Parasite…",
  });
  const form = element("form", { className: "inline-form", role: "search" },
    field("Movie or show", input), element("button", { className: "button button-main" }, "Search"));
  const status = element("p", { className: "muted", role: "status" });
  const results = element("div");
  container.append(element("h1", {}, "What did you watch?"), form, status, results);

  let typingTimer;
  let lastQuery = null;
  const searchNow = () => {
    clearTimeout(typingTimer);
    const query = input.value.trim();
    // The button right after typing, or a double click on it, would only repeat the same search.
    if (query !== lastQuery) {
      lastQuery = query;
      search(query, status, results);
    }
  };
  input.oninput = () => {
    clearTimeout(typingTimer);
    typingTimer = setTimeout(searchNow, TYPING_PAUSE_MS);
  };
  form.onsubmit = (event) => {
    event.preventDefault();
    searchNow();
  };
  input.focus();
}

function search(query, status, results) {
  status.textContent = "";
  // Every search gets a new list, so a slow old answer cannot replace a newer one.
  const list = element("div", { className: "title-list title-list-wide" });
  results.replaceChildren(list);
  if (query.length < SEARCH_MIN_LENGTH) {
    status.textContent = `Type at least ${SEARCH_MIN_LENGTH} letters.`;
    return;
  }
  showLoaded(list, () => findTitles(query), ({ titles, logsByTitle }) => {
    status.textContent = titles.length === 0
      ? `Nothing found for "${query}". Check the spelling or try the original title.`
      : `${countLabel(titles.length, "title")} found`;
    list.append(...titles.map((media) => titleCard({
      media,
      extras: [titleActions(media, logsByTitle.get(titleKey(media)))],
    })));
  });
}

async function findTitles(query) {
  const [titles, logs] = await Promise.all([searchTitles(query), getMyLogs()]);
  const logsByTitle = new Map(logs.map((log) => [titleKey(log.media), log]));
  return { titles, logsByTitle };
}

// TMDB numbers movies and shows separately, so the same number can mean one of each.
const titleKey = (media) => `${media.type}-${media.tmdbId}`;
