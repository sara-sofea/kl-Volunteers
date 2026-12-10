package klvolunteers;

/**
 * Session tokens for logged-in users. Plain arrays + counters (no collections).
 * Token format: <random64bit-hex>.<userId>.<role>.<epochMs>
 */
public class TokenRegistry {
    public static class Session {
        public final int userId;
        public final String role;
        Session(int userId, String role) { this.userId = userId; this.role = role; }
    }

    private String[] tokens = new String[100];
    private int[] userIds = new int[100];
    private String[] roles = new String[100];
    private long[] issuedAt = new long[100];
    private int count = 0;

    private static final long SEVEN_DAYS_MS = 7L * 24 * 3600 * 1000;

    public synchronized String issue(int userId, String role) {
        // prune expired sessions while we're here
        long now = System.currentTimeMillis();
        for (int i = count - 1; i >= 0; i--) {
            if (now - issuedAt[i] > SEVEN_DAYS_MS) removeAt(i);
        }
        if (count == tokens.length) grow();
        String token = Long.toHexString(Double.doubleToLongBits(Math.random())) +
                Long.toHexString(System.nanoTime()) + Long.toHexString(userId);
        tokens[count] = token;
        userIds[count] = userId;
        roles[count] = role;
        issuedAt[count] = now;
        count++;
        return token;
    }

    /**
     * Verify a token and RENEW it (sliding expiration): every authenticated
     * request pushes the expiry window 7 days into the future, so active
     * users never get logged out mid-session. Only inactive tokens expire.
     */
    public synchronized Session verify(String token) {
        if (token == null) return null;
        long now = System.currentTimeMillis();
        for (int i = 0; i < count; i++) {
            if (tokens[i].equals(token)) {
                if (now - issuedAt[i] > SEVEN_DAYS_MS) { removeAt(i); return null; }
                issuedAt[i] = now;   // sliding renewal — token refreshed on use
                return new Session(userIds[i], roles[i]);
            }
        }
        return null;
    }

    private void removeAt(int idx) {
        for (int i = idx; i < count - 1; i++) {
            tokens[i] = tokens[i + 1]; userIds[i] = userIds[i + 1];
            roles[i] = roles[i + 1]; issuedAt[i] = issuedAt[i + 1];
        }
        count--;
    }

    private void grow() {
        int cap = tokens.length * 2;
        String[] t2 = new String[cap]; int[] u2 = new int[cap];
        String[] r2 = new String[cap]; long[] i2 = new long[cap];
        for (int i = 0; i < count; i++) { t2[i] = tokens[i]; u2[i] = userIds[i]; r2[i] = roles[i]; i2[i] = issuedAt[i]; }
        tokens = t2; userIds = u2; roles = r2; issuedAt = i2;
    }
}
