package klvolunteers;

/**
 * Abstract parent of every account on the platform.
 * Subclasses (Volunteer, Organization) override getRole() and toProfileJson()
 * — the polymorphism requirement of the project.
 */
public abstract class User {
    protected int id;
    protected String email;
    protected String password;   // plain for the demo; see report on production hardening
    protected String createdAt;

    public User(int id, String email, String password, String createdAt) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.createdAt = createdAt;
    }

    public abstract String getRole();           // "volunteer" or "org"
    public abstract String toJson();            // full profile JSON (no password)

    public int getId() { return id; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getCreatedAt() { return createdAt; }

    public void setEmail(String email) { this.email = email; }
    public void setPassword(String password) { this.password = password; }

    /** Login credential check shared by all account types. */
    public boolean checkPassword(String attempt) {
        return attempt != null && attempt.equals(password);
    }

    public static int ageFromDob(String dob) {
        // years since dob, using java.time (not a collection)
        java.time.LocalDate birth = java.time.LocalDate.parse(dob);
        return java.time.Period.between(birth, java.time.LocalDate.now()).getYears();
    }
}
