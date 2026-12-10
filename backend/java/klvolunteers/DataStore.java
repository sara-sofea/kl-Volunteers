package klvolunteers;

import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * Central data store: PLAIN ARRAYS + a separate int counter per array
 * (the "no Java Collections" requirement). All data is persisted to
 * pipe-delimited text files in backend/data and reloaded on restart.
 *
 * The pipe character is the field separator; the tilde escapes a literal
 * pipe inside a field. Every field is written even when empty so column
 * indices stay stable.
 */
public class DataStore {
    private static final String DATA_DIR = "data";

    // ---- plain arrays + counters ----
    private Volunteer[] volunteers = new Volunteer[50];
    private int volunteerCount = 0;

    private Organization[] organizations = new Organization[20];
    private int organizationCount = 0;

    private Opportunity[] opportunities = new Opportunity[60];
    private int opportunityCount = 0;

    private Application[] applications = new Application[80];
    private int applicationCount = 0;

    private Attendance[] attendances = new Attendance[80];
    private int attendanceCount = 0;

    private Certificate[] certificates = new Certificate[80];
    private int certificateCount = 0;

    private Station[] stations = new Station[40];
    private int stationCount = 0;

    // ---- growable-array helper: doubles capacity when full ----
    private static Object[] grow(Object[] arr, int count) {
        if (count < arr.length) return arr;
        Object[] bigger = new Object[arr.length * 2];
        for (int i = 0; i < arr.length; i++) bigger[i] = arr[i];
        return bigger;
    }

    // ------------------------------------------------------------------
    // File I/O: pipe-delimited text files, one line per record
    // ------------------------------------------------------------------

    public void loadAll() {
        volunteers = new Volunteer[50]; volunteerCount = 0;
        organizations = new Organization[20]; organizationCount = 0;
        opportunities = new Opportunity[60]; opportunityCount = 0;
        applications = new Application[80]; applicationCount = 0;
        attendances = new Attendance[80]; attendanceCount = 0;
        certificates = new Certificate[80]; certificateCount = 0;
        stations = new Station[40]; stationCount = 0;

        String[][] files = {
            {"volunteers.txt", "volunteers"},
            {"organizations.txt", "organizations"},
            {"opportunities.txt", "opportunities"},
            {"applications.txt", "applications"},
            {"attendance.txt", "attendances"},
            {"certificates.txt", "certificates"},
            {"stations.txt", "stations"},
        };
        for (int f = 0; f < files.length; f++) {
            File file = new File(DATA_DIR, files[f][0]);
            if (!file.exists()) continue;
            String[] lines = readLines(file);
            for (int i = 0; i < lines.length; i++) {
                String ln = lines[i].trim();
                if (ln.isEmpty()) continue;
                String[] p = split(ln);
                try {
                    if ("volunteers".equals(files[f][1])) {
                        addVolunteer(new Volunteer(
                            Integer.parseInt(p[0]), p[1], p[2], p[3], p[4], p[5],
                            "1".equals(p[6]), unesc(p[7]), unesc(p[8]), "1".equals(p[9]),
                            unesc(p[10]), unesc(p[11]), p[12], unesc(p[13]), unesc(p[14]), unesc(p[15]),
                            Double.parseDouble(emptyZero(p[16]))));
                    } else if ("organizations".equals(files[f][1])) {
                        addOrganization(new Organization(
                            Integer.parseInt(p[0]), p[1], p[2], p[3], p[4], p[5], p[6], p[7],
                            unesc(p[8]), unesc(p[9]), unesc(p[10]), unesc(p[11]), unesc(p[12]), p[13],
                            unesc(p[14]), unesc(p[15]), "1".equals(p[16])));
                    } else if ("opportunities".equals(files[f][1])) {
                        addOpportunity(new Opportunity(
                            Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2], p[3], p[4], p[5],
                            p[6], p[7], unesc(p[8]), Double.parseDouble(p[9]), Double.parseDouble(p[10]),
                            unesc(p[11]), p[12], p[13], p[14], p[15],
                            Integer.parseInt(p[16]), Integer.parseInt(p[17]), Integer.parseInt(p[18]), Integer.parseInt(p[19]),
                            Integer.parseInt(p[20]), Integer.parseInt(p[21]), p[22], p[23],
                            "1".equals(p[24]), "1".equals(p[25]), "1".equals(p[26]),
                            Double.parseDouble(emptyZero(p[27])), unesc(p[28]),
                            unesc(p[29]), unesc(p[30]), unesc(p[31]), unesc(p[32]), unesc(p[33]),
                            unesc(p[34]), unesc(p[35]), "1".equals(p[36]), "1".equals(p[37]), "1".equals(p[38]),
                            p[39]));
                    } else if ("applications".equals(files[f][1])) {
                        addApplication(new Application(
                            Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                            p[3], p[4], unesc(p[5])));
                    } else if ("attendances".equals(files[f][1])) {
                        addAttendance(new Attendance(
                            Integer.parseInt(p[0]), Integer.parseInt(p[1]), unesc(p[2]), unesc(p[3]),
                            Double.parseDouble(emptyZero(p[4])), "1".equals(p[5]), unesc(p[6])));
                    } else if ("certificates".equals(files[f][1])) {
                        addCertificate(new Certificate(
                            Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                            p[3], Double.parseDouble(emptyZero(p[4])), p[5]));
                    } else if ("stations".equals(files[f][1])) {
                        addStation(new Station(
                            Integer.parseInt(p[0]), p[1], p[2],
                            Double.parseDouble(p[3]), Double.parseDouble(p[4])));
                    }
                } catch (Exception e) {
                    System.err.println("Skipping corrupt line in " + files[f][0] + ": " + ln);
                }
            }
        }
        System.out.println("Loaded from text files: " + volunteerCount + " volunteers, "
                + organizationCount + " organizations, " + opportunityCount + " opportunities, "
                + stationCount + " stations, " + applicationCount + " applications, "
                + attendanceCount + " attendance records, " + certificateCount + " certificates");
    }

    public synchronized void saveAll() {
        File dir = new File(DATA_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            System.err.println("Could not create data directory: " + dir.getAbsolutePath());
            return;
        }
        try {
            writeLines(new File(dir, "volunteers.txt"), volunteerLines());
            writeLines(new File(dir, "organizations.txt"), organizationLines());
            writeLines(new File(dir, "opportunities.txt"), opportunityLines());
            writeLines(new File(dir, "applications.txt"), applicationLines());
            writeLines(new File(dir, "attendance.txt"), attendanceLines());
            writeLines(new File(dir, "certificates.txt"), certificateLines());
            writeLines(new File(dir, "stations.txt"), stationLines());
        } catch (IOException e) {
            System.err.println("Failed to save data files: " + e.getMessage());
        }
    }

    // ---- line builders ----
    private String[] volunteerLines() {
        String[] out = new String[volunteerCount];
        for (int i = 0; i < volunteerCount; i++) {
            Volunteer v = volunteers[i];
            out[i] = String.join("|", String.valueOf(v.getId()), v.getEmail(), v.getPassword(), v.getCreatedAt(),
                    v.getFullName(), v.getDob(), v.isMinor() ? "1" : "0",
                    esc(v.getGuardianName()), esc(v.getGuardianPhone()), v.hasGuardianConsent() ? "1" : "0",
                    esc(v.getPhone() == null ? "" : v.getPhone()), esc(v.getArea() == null ? "" : v.getArea()),
                    v.getLanguages() == null ? "" : v.getLanguages(),
                    esc(v.getSkills()), esc(v.getInterests()), esc(v.getAccessibilityNeeds()),
                    String.valueOf(v.getTotalHours()));
        }
        return out;
    }

    private String[] organizationLines() {
        String[] out = new String[organizationCount];
        for (int i = 0; i < organizationCount; i++) {
            Organization o = organizations[i];
            out[i] = String.join("|", String.valueOf(o.getId()), o.getEmail(), o.getPassword(), o.getCreatedAt(),
                    o.getNameEn(), o.getNameBm(), o.getOrgType(), o.getCategory(),
                    esc(o.getDescriptionEn() == null ? "" : o.getDescriptionEn()),
                    esc(o.getDescriptionBm() == null ? "" : o.getDescriptionBm()),
                    esc(o.getWebsite() == null ? "" : o.getWebsite()),
                    esc(o.getLogoEmoji() == null ? "" : o.getLogoEmoji()),
                    esc(o.getLicenseNo() == null ? "" : o.getLicenseNo()),
                    o.getStatus(),
                    esc(o.getContactPerson() == null ? "" : o.getContactPerson()),
                    esc(o.getContactPhone() == null ? "" : o.getContactPhone()),
                    o.isVerifiedBadge() ? "1" : "0");
        }
        return out;
    }

    private String[] opportunityLines() {
        String[] out = new String[opportunityCount];
        for (int i = 0; i < opportunityCount; i++) {
            Opportunity o = opportunities[i];
            out[i] = String.join("|", String.valueOf(o.id), String.valueOf(o.orgId),
                    o.titleEn, o.titleBm, o.descriptionEn, o.descriptionBm,
                    o.category, o.area, esc(o.address), String.valueOf(o.lat), String.valueOf(o.lng),
                    esc(o.nearestStation == null ? "" : o.nearestStation),
                    o.startDate, o.endDate, o.startTime, o.endTime,
                    String.valueOf(o.volunteersRequired), String.valueOf(o.volunteersFilled),
                    String.valueOf(o.backupRequired), String.valueOf(o.backupFilled),
                    String.valueOf(o.minAge), String.valueOf(o.maxAge), o.genderReq, o.languageReq,
                    o.wheelchairAccessible ? "1" : "0", o.familyFriendly ? "1" : "0",
                    o.virtualEvent ? "1" : "0", String.valueOf(o.minHours),
                    esc(o.skills),
                    esc(o.coordinatorName == null ? "" : o.coordinatorName),
                    esc(o.coordinatorPhone == null ? "" : o.coordinatorPhone),
                    esc(o.coordinatorWhatsapp == null ? "" : o.coordinatorWhatsapp),
                    esc(o.whatsappGroupUrl == null ? "" : o.whatsappGroupUrl),
                    esc(o.signupFormUrl == null ? "" : o.signupFormUrl),
                    esc(o.whatToBring), esc(o.whatsProvided),
                    o.certProvided ? "1" : "0", o.foodProvided ? "1" : "0", o.transportProvided ? "1" : "0",
                    o.status);
        }
        return out;
    }

    private String[] applicationLines() {
        String[] out = new String[applicationCount];
        for (int i = 0; i < applicationCount; i++) {
            Application a = applications[i];
            out[i] = String.join("|", String.valueOf(a.id), String.valueOf(a.opportunityId),
                    String.valueOf(a.volunteerId), a.status, a.appliedAt, esc(a.decidedAt == null ? "" : a.decidedAt));
        }
        return out;
    }

    private String[] attendanceLines() {
        String[] out = new String[attendanceCount];
        for (int i = 0; i < attendanceCount; i++) {
            Attendance a = attendances[i];
            out[i] = String.join("|", String.valueOf(a.id), String.valueOf(a.applicationId),
                    esc(a.checkIn == null ? "" : a.checkIn), esc(a.checkOut == null ? "" : a.checkOut),
                    String.valueOf(a.hours), a.verifiedByOrg ? "1" : "0", esc(a.verifiedAt == null ? "" : a.verifiedAt));
        }
        return out;
    }

    private String[] certificateLines() {
        String[] out = new String[certificateCount];
        for (int i = 0; i < certificateCount; i++) {
            Certificate c = certificates[i];
            out[i] = String.join("|", String.valueOf(c.id), String.valueOf(c.volunteerId),
                    String.valueOf(c.opportunityId), c.certCode, String.valueOf(c.hours), c.issuedAt);
        }
        return out;
    }

    private String[] stationLines() {
        String[] out = new String[stationCount];
        for (int i = 0; i < stationCount; i++) {
            Station s = stations[i];
            out[i] = String.join("|", String.valueOf(s.id), s.name, s.lines,
                    String.valueOf(s.lat), String.valueOf(s.lng));
        }
        return out;
    }

    // ---- raw file helpers ----
    private static String[] readLines(File f) {
        // read whole file then split manually (no java.util)
        byte[] bytes;
        try (FileInputStream in = new FileInputStream(f); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            bytes = bos.toByteArray();
        } catch (IOException e) {
            return new String[0];
        }
        String content = new String(bytes, StandardCharsets.UTF_8);
        int lines = 1;
        for (int i = 0; i < content.length(); i++) if (content.charAt(i) == '\n') lines++;
        String[] out = new String[lines];
        int idx = 0, start = 0;
        for (int i = 0; i < content.length(); i++) {
            if (content.charAt(i) == '\n') {
                String ln = content.substring(start, i);
                if (ln.endsWith("\r")) ln = ln.substring(0, ln.length() - 1);
                out[idx++] = ln;
                start = i + 1;
            }
        }
        out[idx] = content.substring(start);
        String[] trimmed = new String[idx + 1];
        for (int i = 0; i <= idx; i++) trimmed[i] = out[i];
        return trimmed;
    }

    private static void writeLines(File f, String[] lines) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            for (int i = 0; i < lines.length; i++) {
                w.write(lines[i]);
                w.write("\r\n");
            }
        }
    }

    // ---- escaping: '|' is the separator, '~' escapes it ----
    private static String esc(String s) { return s == null ? "" : s.replace("|", "~P~"); }
    private static String unesc(String s) { return s == null ? null : s.replace("~P~", "|"); }
    private static String[] split(String line) {
        int count = 1;
        for (int i = 0; i < line.length(); i++) if (line.charAt(i) == '|') count++;
        String[] parts = new String[count];
        int idx = 0, start = 0;
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == '|') { parts[idx++] = line.substring(start, i); start = i + 1; }
        }
        parts[idx] = line.substring(start);
        return parts;
    }
    private static String emptyZero(String s) { return s == null || s.isEmpty() ? "0" : s; }

    // ------------------------------------------------------------------
    // mutators — grow arrays when full, bump counters
    // ------------------------------------------------------------------
    public synchronized void addVolunteer(Volunteer v) {
        if (volunteerCount == volunteers.length) {
            Volunteer[] bigger = new Volunteer[volunteers.length * 2];
            for (int i = 0; i < volunteerCount; i++) bigger[i] = volunteers[i];
            volunteers = bigger;
        }
        volunteers[volunteerCount++] = v;
    }

    public synchronized void addOrganization(Organization o) {
        if (organizationCount == organizations.length) {
            Organization[] bigger = new Organization[organizations.length * 2];
            for (int i = 0; i < organizationCount; i++) bigger[i] = organizations[i];
            organizations = bigger;
        }
        organizations[organizationCount++] = o;
    }

    public synchronized void addOpportunity(Opportunity o) {
        if (opportunityCount == opportunities.length) {
            Opportunity[] bigger = new Opportunity[opportunities.length * 2];
            for (int i = 0; i < opportunityCount; i++) bigger[i] = opportunities[i];
            opportunities = bigger;
        }
        opportunities[opportunityCount++] = o;
    }

    public synchronized void addApplication(Application a) {
        if (applicationCount == applications.length) {
            Application[] bigger = new Application[applications.length * 2];
            for (int i = 0; i < applicationCount; i++) bigger[i] = applications[i];
            applications = bigger;
        }
        applications[applicationCount++] = a;
    }

    public synchronized void addAttendance(Attendance a) {
        if (attendanceCount == attendances.length) {
            Attendance[] bigger = new Attendance[attendances.length * 2];
            for (int i = 0; i < attendanceCount; i++) bigger[i] = attendances[i];
            attendances = bigger;
        }
        attendances[attendanceCount++] = a;
    }

    public synchronized void addCertificate(Certificate c) {
        if (certificateCount == certificates.length) {
            Certificate[] bigger = new Certificate[certificates.length * 2];
            for (int i = 0; i < certificateCount; i++) bigger[i] = certificates[i];
            certificates = bigger;
        }
        certificates[certificateCount++] = c;
    }

    public synchronized void addStation(Station s) {
        if (stationCount == stations.length) {
            Station[] bigger = new Station[stations.length * 2];
            for (int i = 0; i < stationCount; i++) bigger[i] = stations[i];
            stations = bigger;
        }
        stations[stationCount++] = s;
    }

    // ------------------------------------------------------------------
    // lookups — linear scans over the plain arrays
    // ------------------------------------------------------------------
    public Volunteer findVolunteerByEmail(String email) {
        for (int i = 0; i < volunteerCount; i++)
            if (volunteers[i].getEmail().equalsIgnoreCase(email)) return volunteers[i];
        return null;
    }

    public Organization findOrgByEmail(String email) {
        for (int i = 0; i < organizationCount; i++)
            if (organizations[i].getEmail().equalsIgnoreCase(email)) return organizations[i];
        return null;
    }

    public Volunteer findVolunteerById(int id) {
        for (int i = 0; i < volunteerCount; i++) if (volunteers[i].getId() == id) return volunteers[i];
        return null;
    }

    public Organization findOrgById(int id) {
        for (int i = 0; i < organizationCount; i++) if (organizations[i].getId() == id) return organizations[i];
        return null;
    }

    public Opportunity findOpportunityById(int id) {
        for (int i = 0; i < opportunityCount; i++) if (opportunities[i].id == id) return opportunities[i];
        return null;
    }

    public Application findApplicationById(int id) {
        for (int i = 0; i < applicationCount; i++) if (applications[i].id == id) return applications[i];
        return null;
    }

    public Application findApplication(int opportunityId, int volunteerId) {
        for (int i = 0; i < applicationCount; i++)
            if (applications[i].opportunityId == opportunityId && applications[i].volunteerId == volunteerId)
                return applications[i];
        return null;
    }

    public Attendance findAttendanceByApplication(int applicationId) {
        for (int i = 0; i < attendanceCount; i++)
            if (attendances[i].applicationId == applicationId) return attendances[i];
        return null;
    }

    public Attendance findAttendanceById(int id) {
        for (int i = 0; i < attendanceCount; i++) if (attendances[i].id == id) return attendances[i];
        return null;
    }

    public Certificate findCertificateByCode(String code) {
        for (int i = 0; i < certificateCount; i++)
            if (certificates[i].certCode.equalsIgnoreCase(code)) return certificates[i];
        return null;
    }

    public Certificate findCertificate(int volunteerId, int opportunityId) {
        for (int i = 0; i < certificateCount; i++)
            if (certificates[i].volunteerId == volunteerId && certificates[i].opportunityId == opportunityId)
                return certificates[i];
        return null;
    }

    // ---- getters exposing the plain arrays and their counters ----
    public Volunteer[] getVolunteers() { return volunteers; }
    public int getVolunteerCount() { return volunteerCount; }
    public Organization[] getOrganizations() { return organizations; }
    public int getOrganizationCount() { return organizationCount; }
    public Opportunity[] getOpportunities() { return opportunities; }
    public int getOpportunityCount() { return opportunityCount; }
    public Application[] getApplications() { return applications; }
    public int getApplicationCount() { return applicationCount; }
    public Attendance[] getAttendances() { return attendances; }
    public int getAttendanceCount() { return attendanceCount; }
    public Certificate[] getCertificates() { return certificates; }
    public int getCertificateCount() { return certificateCount; }
    public Station[] getStations() { return stations; }
    public int getStationCount() { return stationCount; }
}
