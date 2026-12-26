import { searchAddress } from "../addresses.js";
import { searchTitles } from "../api.js";
import { field } from "../components/field.js";
import { showLoaded } from "../components/loading.js";
import { cardPlaceholders } from "../components/placeholders.js";
import { recommendationRow } from "../components/recommendationRow.js";
import { titleActions } from "../components/titleActions.js";
import { titleCard } from "../components/titleCard.js";
import { element } from "../dom.js";
import { countLabel } from "../format.js";
import { SEARCH_MAX_LENGTH, SEARCH_MIN_LENGTH } from "../limits.js";
import { loadMyLogs } from "../myLogs.js";

// Waiting for a pause in the typing saves one request per letter.
const TYPING_PAUSE_MS = 400;
const PLACEHOLDER_COUNT = 6;

/** @param startQuery the text from the address, so a search can be reloaded or sent to a friend */
export function renderSearchPage(container, startQuery) {
  const input = element("input", {
    name: "query", type: "search", autocomplete: "off", maxLength: SEARCH_MAX_LENGTH,
    placeholder: "Dune, Severance, Parasite…", value: startQuery,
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
      // Changes the address of this page instead of opening a new one for every search.
      window.history.replaceState(window.history.state, "", searchAddress(query));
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
  searchNow();
  input.focus();
}

function search(query, status, results) {
  status.textContent = "";
  if (query === "") {
    results.replaceChildren(recommendationRow());
    return;
  }
  // Every search gets a new list, so a slow old answer cannot replace a newer one.
  const list = element("div", { className: "title-list title-list-wide" });
  results.replaceChildren(list);
  if (query.length < SEARCH_MIN_LENGTH) {
    status.textContent = `Type at least ${SEARCH_MIN_LENGTH} letters.`;
    return;
  }
  showLoaded(list, () => findTitles(query), (titles) => {
    status.textContent = titles.length === 0
      ? `Nothing found for "${query}". Check the spelling or try the original title.`
      : `${countLabel(titles.length, "title")} found`;
    list.append(...titles.map((media) => titleCard({ media, extras: [titleActions(media)] })));
  }, cardPlaceholders(PLACEHOLDER_COUNT));
}

async function findTitles(query) {
  const [titles] = await Promise.all([searchTitles(query), loadMyLogs()]);
  return titles;
}
