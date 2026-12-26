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
    element("span", { className: "leader", ariaHidden: "true" }),
    element("div", { className: "subtitle auth-lines" },
      element("p", {}, "– Was it any good?"),
      element("p", {}, "– Nine out of ten. You have to see it.")));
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
    fields: [field("Username", username), field("Password", password)],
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
      field("Password", password, `At least ${limits.PASSWORD_MIN_LENGTH} characters.`),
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
    element("p", { className: "auth-switch" },
      switchText, " ",
      element("button", { type: "button", className: "link-button", onclick: onSwitch }, switchLabel)));

  onSubmit(form, submitButton, error, submit);
  return form;
}
