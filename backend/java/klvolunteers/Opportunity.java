package klvolunteers;

/**
 * A volunteer opportunity posted by an Organization.
 * Carries realistic logistics: organizer WhatsApp/phone, group link,
 * Google Form signup link, what to bring, what is provided.
 */
public class Opportunity {
    public final int id, orgId;
    public final String titleEn, titleBm, descriptionEn, descriptionBm;
    public final String category, area, address, nearestStation;
    public final double lat, lng;
    public final String startDate, endDate, startTime, endTime;
    public int volunteersRequired, volunteersFilled, backupRequired, backupFilled;
    public final int minAge, maxAge;
    public final String genderReq, languageReq;
    public final boolean wheelchairAccessible, familyFriendly, virtualEvent;
    public final double minHours;
    public final String skills;
    public String coordinatorName, coordinatorPhone, coordinatorWhatsapp, whatsappGroupUrl, signupFormUrl;
    public final String whatToBring, whatsProvided;
    public final boolean certProvided, foodProvided, transportProvided;
    public String status;

    public Opportunity(int id, int orgId, String titleEn, String titleBm,
                       String descriptionEn, String descriptionBm, String category,
                       String area, String address, double lat, double lng, String nearestStation,
                       String startDate, String endDate, String startTime, String endTime,
                       int volunteersRequired, int volunteersFilled, int backupRequired, int backupFilled,
                       int minAge, int maxAge, String genderReq, String languageReq,
                       boolean wheelchairAccessible, boolean familyFriendly, boolean virtualEvent,
                       double minHours, String skills,
                       String coordinatorName, String coordinatorPhone, String coordinatorWhatsapp,
                       String whatsappGroupUrl, String signupFormUrl,
                       String whatToBring, String whatsProvided,
                       boolean certProvided, boolean foodProvided, boolean transportProvided,
                       String status) {
        this.id = id; this.orgId = orgId;
        this.titleEn = titleEn; this.titleBm = titleBm;
        this.descriptionEn = descriptionEn; this.descriptionBm = descriptionBm;
        this.category = category; this.area = area; this.address = address;
        this.lat = lat; this.lng = lng; this.nearestStation = nearestStation;
        this.startDate = startDate; this.endDate = endDate;
        this.startTime = startTime; this.endTime = endTime;
        this.volunteersRequired = volunteersRequired; this.volunteersFilled = volunteersFilled;
        this.backupRequired = backupRequired; this.backupFilled = backupFilled;
        this.minAge = minAge; this.maxAge = maxAge;
        this.genderReq = genderReq; this.languageReq = languageReq;
        this.wheelchairAccessible = wheelchairAccessible; this.familyFriendly = familyFriendly;
        this.virtualEvent = virtualEvent;
        this.minHours = minHours; this.skills = skills;
        this.coordinatorName = coordinatorName; this.coordinatorPhone = coordinatorPhone;
        this.coordinatorWhatsapp = coordinatorWhatsapp; this.whatsappGroupUrl = whatsappGroupUrl;
        this.signupFormUrl = signupFormUrl;
        this.whatToBring = whatToBring; this.whatsProvided = whatsProvided;
        this.certProvided = certProvided; this.foodProvided = foodProvided;
        this.transportProvided = transportProvided;
        this.status = status;
    }

    /** JSON with joined organization fields (org_name_en etc.) as the frontend expects. */
    public String toJson(Organization org) {
        int fillPctInt = volunteersRequired == 0 ? 0 : (int) Math.round(100.0 * volunteersFilled / volunteersRequired);
        int backupPctInt = backupRequired == 0 ? 0 : (int) Math.round(100.0 * backupFilled / backupRequired);
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":").append(id)
          .append(",\"org_id\":").append(orgId)
          .append(",\"title_en\":\"").append(Json.esc(titleEn)).append('"')
          .append(",\"title_bm\":\"").append(Json.esc(titleBm)).append('"')
          .append(",\"description_en\":\"").append(Json.esc(descriptionEn)).append('"')
          .append(",\"description_bm\":\"").append(Json.esc(descriptionBm)).append('"')
          .append(",\"category\":\"").append(Json.esc(category)).append('"')
          .append(",\"area\":\"").append(Json.esc(area)).append('"')
          .append(",\"address\":\"").append(Json.esc(address)).append('"')
          .append(",\"lat\":").append(lat).append(",\"lng\":").append(lng)
          .append(",\"nearest_station\":").append(Json.nullOrStr(nearestStation))
          .append(",\"start_date\":\"").append(Json.esc(startDate)).append('"')
          .append(",\"end_date\":\"").append(Json.esc(endDate)).append('"')
          .append(",\"start_time\":\"").append(Json.esc(startTime)).append('"')
          .append(",\"end_time\":\"").append(Json.esc(endTime)).append('"')
          .append(",\"volunteers_required\":").append(volunteersRequired)
          .append(",\"volunteers_filled\":").append(volunteersFilled)
          .append(",\"backup_required\":").append(backupRequired)
          .append(",\"backup_filled\":").append(backupFilled)
          .append(",\"min_age\":").append(minAge).append(",\"max_age\":").append(maxAge)
          .append(",\"gender_req\":\"").append(Json.esc(genderReq)).append('"')
          .append(",\"language_req\":\"").append(Json.esc(languageReq)).append('"')
          .append(",\"wheelchair_accessible\":").append(wheelchairAccessible ? 1 : 0)
          .append(",\"family_friendly\":").append(familyFriendly ? 1 : 0)
          .append(",\"virtual_event\":").append(virtualEvent ? 1 : 0)
          .append(",\"min_hours\":").append(minHours)
          .append(",\"skills\":\"").append(Json.esc(skills)).append('"')
          .append(",\"coordinator_name\":").append(Json.nullOrStr(coordinatorName))
          .append(",\"coordinator_phone\":").append(Json.nullOrStr(coordinatorPhone))
          .append(",\"coordinator_whatsapp\":").append(Json.nullOrStr(coordinatorWhatsapp))
          .append(",\"whatsapp_group_url\":").append(Json.nullOrStr(whatsappGroupUrl))
          .append(",\"signup_form_url\":").append(Json.nullOrStr(signupFormUrl))
          .append(",\"what_to_bring\":\"").append(Json.esc(whatToBring)).append('"')
          .append(",\"whats_provided\":\"").append(Json.esc(whatsProvided)).append('"')
          .append(",\"cert_provided\":").append(certProvided ? 1 : 0)
          .append(",\"food_provided\":").append(foodProvided ? 1 : 0)
          .append(",\"transport_provided\":").append(transportProvided ? 1 : 0)
          .append(",\"status\":\"").append(Json.esc(status)).append('"')
          .append(",\"org_name_en\":").append(org == null ? "null" : "\"" + Json.esc(org.getNameEn()) + "\"")
          .append(",\"org_name_bm\":").append(org == null ? "null" : "\"" + Json.esc(org.getNameBm()) + "\"")
          .append(",\"org_emoji\":").append(org == null ? "null" : "\"" + Json.esc(org.getLogoEmoji()) + "\"")
          .append(",\"org_verified\":").append(org != null && org.isVerifiedBadge() ? 1 : 0)
          .append(",\"org_website\":").append(org == null ? "null" : Json.nullOrStr(org.getWebsite()))
          .append(",\"fill_pct\":").append(fillPctInt)
          .append(",\"backup_pct\":").append(backupPctInt)
          .append('}');
        return sb.toString();
    }
}
