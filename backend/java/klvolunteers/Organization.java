package klvolunteers;

/** An organization account — posts opportunities and verifies volunteer hours. */
public class Organization extends User {
    private String nameEn, nameBm, orgType, category, descriptionEn, descriptionBm;
    private String website, logoEmoji, licenseNo, status;   // status: pending/approved/rejected
    private String contactPerson, contactPhone;
    private boolean verifiedBadge;

    public Organization(int id, String email, String password, String createdAt,
                        String nameEn, String nameBm, String orgType, String category,
                        String descriptionEn, String descriptionBm, String website,
                        String logoEmoji, String licenseNo, String status,
                        String contactPerson, String contactPhone, boolean verifiedBadge) {
        super(id, email, password, createdAt);
        this.nameEn = nameEn; this.nameBm = nameBm; this.orgType = orgType;
        this.category = category; this.descriptionEn = descriptionEn;
        this.descriptionBm = descriptionBm; this.website = website;
        this.logoEmoji = logoEmoji; this.licenseNo = licenseNo; this.status = status;
        this.contactPerson = contactPerson; this.contactPhone = contactPhone;
        this.verifiedBadge = verifiedBadge;
    }

    @Override public String getRole() { return "org"; }

    @Override public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":").append(id)
          .append(",\"email\":\"").append(Json.esc(email)).append('"')
          .append(",\"name_en\":\"").append(Json.esc(nameEn)).append('"')
          .append(",\"name_bm\":\"").append(Json.esc(nameBm)).append('"')
          .append(",\"org_type\":\"").append(Json.esc(orgType)).append('"')
          .append(",\"category\":\"").append(Json.esc(category)).append('"')
          .append(",\"description_en\":\"").append(Json.esc(descriptionEn)).append('"')
          .append(",\"description_bm\":\"").append(Json.esc(descriptionBm)).append('"')
          .append(",\"website\":").append(Json.nullOrStr(website))
          .append(",\"logo_emoji\":\"").append(Json.esc(logoEmoji)).append('"')
          .append(",\"license_no\":\"").append(Json.esc(licenseNo)).append('"')
          .append(",\"status\":\"").append(Json.esc(status)).append('"')
          .append(",\"contact_person\":").append(Json.nullOrStr(contactPerson))
          .append(",\"contact_phone\":").append(Json.nullOrStr(contactPhone))
          .append(",\"verified_badge\":").append(verifiedBadge ? 1 : 0)
          .append(",\"created_at\":\"").append(Json.esc(createdAt)).append('"')
          .append('}');
        return sb.toString();
    }

    public String getNameEn() { return nameEn; }
    public String getNameBm() { return nameBm; }
    public String getLogoEmoji() { return logoEmoji; }
    public boolean isVerifiedBadge() { return verifiedBadge; }
    public String getStatus() { return status; }
    public String getOrgType() { return orgType; }
    public String getCategory() { return category; }
    public String getWebsite() { return website; }
    public String getDescriptionEn() { return descriptionEn; }
    public String getDescriptionBm() { return descriptionBm; }
    public String getLicenseNo() { return licenseNo; }
    public String getContactPerson() { return contactPerson; }
    public String getContactPhone() { return contactPhone; }
}
