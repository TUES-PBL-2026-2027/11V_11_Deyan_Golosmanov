package bg.tues.sceneit.service;

/**
 * Produces a predictable hash so tests can check what was stored without running BCrypt.
 */
class FakePasswordHasher implements PasswordHasher {

    static final String HASH_PREFIX = "hashed:";

    @Override
    public String hash(String rawPassword) {
        return HASH_PREFIX + new StringBuilder(rawPassword).reverse();
    }
}
