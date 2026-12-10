package klvolunteers;

/** A volunteer account — the primary user of the portal. */
public class Volunteer extends User {
    private String fullName, dob, phone, area, languages, skills, interests, accessibilityNeeds;
    private boolean minor;                 // under 18
    private String guardianName, guardianPhone;
    private boolean guardianConsent;
    private double totalHours;

    public Volunteer(int id, String email, String password, String createdAt,
                     String fullName, String dob, boolean minor,
                     String guardianName, String guardianPhone, boolean guardianConsent,
                     String phone, String area, String languages, String skills,
                     String interests, String accessibilityNeeds, double totalHours) {
        super(id, email, password, createdAt);
        this.fullName = fullName; this.dob = dob; this.minor = minor;
        this.guardianName = guardianName; this.guardianPhone = guardianPhone;
        this.guardianConsent = guardianConsent;
        this.phone = phone; this.area = area; this.languages = languages;
        this.skills = skills; this.interests = interests;
        this.accessibilityNeeds = accessibilityNeeds; this.totalHours = totalHours;
    }

    @Override public String getRole() { return "volunteer"; }

    @Override public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":").append(id)
          .append(",\"email\":\"").append(Json.esc(email)).append('"')
          .append(",\"full_name\":\"").append(Json.esc(fullName)).append('"')
          .append(",\"dob\":\"").append(Json.esc(dob)).append('"')
          .append(",\"is_minor\":").append(minor ? 1 : 0)
          .append(",\"guardian_name\":").append(Json.nullOrStr(guardianName))
          .append(",\"guardian_phone\":").append(Json.nullOrStr(guardianPhone))
          .append(",\"guardian_consent\":").append(guardianConsent ? 1 : 0)
          .append(",\"phone\":").append(Json.nullOrStr(phone))
          .append(",\"area\":").append(Json.nullOrStr(area))
          .append(",\"languages\":\"").append(Json.esc(languages)).append('"')
          .append(",\"skills\":\"").append(Json.esc(skills)).append('"')
          .append(",\"interests\":\"").append(Json.esc(interests)).append('"')
          .append(",\"accessibility_needs\":\"").append(Json.esc(accessibilityNeeds)).append('"')
          .append(",\"total_hours\":").append(totalHours)
          .append(",\"created_at\":\"").append(Json.esc(createdAt)).append('"')
          .append('}');
        return sb.toString();
    }

    public String getFullName() { return fullName; }
    public String getDob() { return dob; }
    public boolean isMinor() { return minor; }
    public boolean hasGuardianConsent() { return guardianConsent; }
    public String getGuardianName() { return guardianName; }
    public String getGuardianPhone() { return guardianPhone; }
    public double getTotalHours() { return totalHours; }
    public String getLanguages() { return languages; }
    public String getSkills() { return skills; }
    public String getInterests() { return interests; }
    public String getAccessibilityNeeds() { return accessibilityNeeds; }
    public String getArea() { return area; }
    public String getPhone() { return phone; }
    public void addHours(double h) { totalHours += h; }
}
