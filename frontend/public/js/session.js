/** Remembers who is logged in. The login itself lives in a cookie that JavaScript cannot read. */

let currentUser = null;
let userChanged = () => {};

export const getUser = () => currentUser;

/** Call this with the user after a login, and with null after a logout. */
export function setUser(user) {
  currentUser = user;
  userChanged(user);
}

/** Sets the one function that updates the screen when somebody logs in or out. */
export function onUserChange(listener) {
  userChanged = listener;
}
