import { login, register } from "../api.js";
import { onSubmit } from "../components/busy.js";
import { field, formError } from "../components/field.js";
import { element, restoreFocus } from "../dom.js";
import * as limits from "../limits.js";
import { setUser } from "../session.js";

/** Login and registration. Both are the same page, because a new user usually arrives at the login first. */
export function renderAuthPage(container) {
  const formBox = element("div", { className: "auth-form" });
  container.append(element("div", { className: "auth" }, introduction(), formBox));

  const showForm = (form) => {
    formBox.replaceChildren(form);
    restoreFocus(form.querySelector("input"));
  };
  const showLogin = () => showForm(loginForm(showRegistration));
  const showRegistration = () => showForm(registrationForm(showLogin));
  showLogin();
}

function introduction() {
  return element("div", { className: "auth-screen" },
    element("span", { className: "leader", ariaHidden: "true" }, "9"),
    element("div", { className: "subtitle" },
      element("p", {}, "– Was it any good?"),
      element("p", {}, "– Nine out of ten. You have to see it.")),
    element("p", { className: "auth-about" },
      "Log what you watch, see what your friends thought, and get your next film from people with your taste."));
}

function loginForm(showRegistration) {
  const username = element("input", {
    name: "username", autocomplete: "username", autocapitalize: "none", required: true,
  });
  const password = element("input", {
    name: "password", type: "password", autocomplete: "current-password", required: true,
  });
  return accountForm({
    heading: "Log in",
    fields: [field("Username", username), passwordField(password)],
    submitLabel: "Log in",
    submit: () => logIn(username.value, password.value),
    switchText: "New here?",
    switchLabel: "Create an account",
    onSwitch: showRegistration,
  });
}

function registrationForm(showLogin) {
  const username = element("input", {
    name: "username",
    autocomplete: "username",
    autocapitalize: "none",
    required: true,
    minLength: limits.USERNAME_MIN_LENGTH,
    maxLength: limits.USERNAME_MAX_LENGTH,
    pattern: limits.USERNAME_PATTERN,
    title: "Letters, digits, _ and .",
  });
  const email = element("input", {
    name: "email", type: "email", autocomplete: "email", required: true, maxLength: limits.EMAIL_MAX_LENGTH,
  });
  const password = element("input", {
    name: "password",
    type: "password",
    autocomplete: "new-password",
    required: true,
    minLength: limits.PASSWORD_MIN_LENGTH,
    maxLength: limits.PASSWORD_MAX_LENGTH,
  });
  return accountForm({
    heading: "Create an account",
    fields: [
      field("Username", username,
        `${limits.USERNAME_MIN_LENGTH}-${limits.USERNAME_MAX_LENGTH} letters, digits, _ or . `
          + "Friends find you by this name."),
      field("Email", email, "Never shown to other users."),
      passwordField(password, `At least ${limits.PASSWORD_MIN_LENGTH} characters.`),
    ],
    submitLabel: "Create account",
    submit: async () => {
      await register({ username: username.value, email: email.value, password: password.value });
      await logIn(username.value, password.value);
    },
    switchText: "Already have an account?",
    switchLabel: "Log in",
    onSwitch: showLogin,
  });
}

/** People make fewer mistakes on a phone when they can see what they type. */
function passwordField(input, hint) {
  const checkbox = element("input", { type: "checkbox" });
  checkbox.onchange = () => {
    input.type = checkbox.checked ? "text" : "password";
  };
  return element("div", {},
    field("Password", input, hint),
    element("label", { className: "check" }, checkbox, "Show password"));
}

async function logIn(username, password) {
  setUser(await login({ username, password }));
}

function accountForm({ heading, fields, submitLabel, submit, switchText, switchLabel, onSwitch }) {
  const error = formError();
  const submitButton = element("button", { className: "button button-main" }, submitLabel);
  const form = element("form", {},
    element("h1", {}, heading),
    ...fields,
    error,
    submitButton,
    element("p", {},
      switchText, " ",
      element("button", { type: "button", className: "link-button", onclick: onSwitch }, switchLabel)));

  onSubmit(form, submitButton, error, submit);
  return form;
}
