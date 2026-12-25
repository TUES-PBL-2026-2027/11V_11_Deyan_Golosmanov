-- "Ana" and "ana" must not be two people, or one could pretend to be the other.
CREATE UNIQUE INDEX uq_users_username_lower ON users (lower(username));
