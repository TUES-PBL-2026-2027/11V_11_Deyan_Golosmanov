package bg.tues.sceneit.service;

/**
 * Turns a raw password into a one-way hash that is safe to store.
 */
public interface PasswordHasher {

    String hash(String rawPassword);
}
