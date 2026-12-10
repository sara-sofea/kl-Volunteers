package klvolunteers;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * KLVolunteers.my — pure Java backend.
 *
 * Requirements mapping:
 *  - Backend logic in Java only ................ this class + the whole package
 *  - Frontend↔backend connection ................ REST API over HTTP; the Java
 *      server also serves the static web folder (single origin, no CORS issues)
 *  - No java.util collections for storage ........ DataStore plain arrays + counters
 *  - Inheritance & polymorphism .................. User → Volunteer / Organization
 *  - Custom exceptions ........................... thrown by services, caught here
 *      and converted into proper HTTP error responses
 *  - File I/O ..................................... DataStore text files in backend/data
 */
public class Server {
    static final DataStore store = new DataStore();
    static final TokenRegistry tokens = new TokenRegistry();
    // hosting platforms (Render etc.) assign the port via the PORT env variable
    static final int PORT = Integer.parseInt(System.getenv().getOrDefault("PORT", "3000"));

    public static void main(String[] args) throws IOException {
        String dataDir = "data";
        File seed = new File(dataDir, "volunteers.txt");
        if (!seed.exists()) {
            System.out.println("No data files found — seeding demo data…");
            Seed.run(store);
        }
        store.loadAll();

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", Server::handle);
        server.setExecutor(null); // JDK default executor — no java.util.concurrent in our code
        server.start();
        System.out.println("KLVolunteers.my Java backend running on http://localhost:" + PORT);
        System.out.println("Data files: " + new File(dataDir).getAbsolutePath());
    }

    // ------------------------------------------------------------------
    // dispatch
    // ------------------------------------------------------------------
    static void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        try {
            if (path.startsWith("/api/")) {
                handleApi(ex, path, method);
            } else {
                serveStatic(ex, path);
            }
        } catch (AppExceptionWrapper w) {
            sendJson(ex, w.status, "{\"error\":" + quote(w.getMessage()) + "}");
        } catch (Exception e) {
            System.err.println("Internal error on " + path + ": " + e);
            sendJson(ex, 500, "{\"error\":\"Internal server error\"}");
        } finally {
            ex.close();
        }
    }

    /** Wraps a custom exception with its HTTP status. */
    static class AppExceptionWrapper extends RuntimeException {
        final int status;
        AppExceptionWrapper(int status, String message) { super(message); this.status = status; }
    }
    static void fail(int status, String message) { throw new AppExceptionWrapper(status, message); }

    // ------------------------------------------------------------------
    // REST API
    // ------------------------------------------------------------------
    static void handleApi(HttpExchange ex, String path, String method) throws IOException {
        String body = method.equals("POST") ? readBody(ex) : "";
        String query = ex.getRequestURI().getQuery() == null ? "" : ex.getRequestURI().getQuery();

        // ---------- AUTH ----------
        if (path.equals("/api/auth/volunteer/signup") && method.equals("POST")) {
            require(body, "email", "password", "full_name", "dob");
            String email = Json.field(body, "email");
            if (store.findVolunteerByEmail(email) != null)
                throw wrapped(new DuplicateEmailException("Email already registered"), 409);
            int age = User.ageFromDob(Json.field(body, "dob"));
            boolean minor = age < 18;
            if (minor && (!Json.boolField(body, "guardian_consent") || Json.field(body, "guardian_name") == null))
                throw wrapped(new MinorConsentException("Guardian name and consent required for under-18 volunteers"), 400);
            int id = nextVolunteerId();
            Volunteer v = new Volunteer(id, email, Json.field(body, "password"), now(), 
                    Json.field(body, "full_name"), Json.field(body, "dob"), minor,
                    minor ? Json.field(body, "guardian_name") : null,
                    minor ? Json.field(body, "guardian_phone") : null, minor,
                    Json.field(body, "phone"), Json.field(body, "area"),
                    orDefault(Json.field(body, "languages"), "en"),
                    orEmpty(Json.field(body, "skills")), orEmpty(Json.field(body, "interests")),
                    orEmpty(Json.field(body, "accessibility_needs")), 0);
            store.addVolunteer(v);
            store.saveAll();
            String token = tokens.issue(v.getId(), "volunteer");
            sendJson(ex, 200, "{\"token\":" + quote(token) + ",\"volunteer\":" + v.toJson() + "}");
            return;
        }

        if (path.equals("/api/auth/volunteer/login") && method.equals("POST")) {
            require(body, "email", "password");
            Volunteer v = store.findVolunteerByEmail(Json.field(body, "email"));
            if (v == null || !v.checkPassword(Json.field(body, "password")))
                throw wrapped(new InvalidCredentialsException("Invalid email or password"), 401);
            sendJson(ex, 200, "{\"token\":" + quote(tokens.issue(v.getId(), "volunteer"))
                    + ",\"volunteer\":" + v.toJson() + "}");
            return;
        }

        if (path.equals("/api/auth/org/login") && method.equals("POST")) {
            require(body, "email", "password");
            Organization o = store.findOrgByEmail(Json.field(body, "email"));
            if (o == null || !o.checkPassword(Json.field(body, "password")))
                throw wrapped(new InvalidCredentialsException("Invalid email or password"), 401);
            if (!"approved".equals(o.getStatus()))
                fail(403, "Organization status: " + o.getStatus() + ". Await admin approval.");
            sendJson(ex, 200, "{\"token\":" + quote(tokens.issue(o.getId(), "org"))
                    + ",\"organization\":" + o.toJson() + "}");
            return;
        }

        if (path.equals("/api/auth/org/register") && method.equals("POST")) {
            require(body, "name_en", "email", "password", "license_no");
            String email = Json.field(body, "email");
            if (store.findOrgByEmail(email) != null)
                throw wrapped(new DuplicateEmailException("Email already registered"), 409);
            int id = nextOrgId();
            Organization o = new Organization(id, email, Json.field(body, "password"), now(),
                    Json.field(body, "name_en"), orDefault(Json.field(body, "name_bm"), Json.field(body, "name_en")),
                    orDefault(Json.field(body, "org_type"), "NGO"),
                    orDefault(Json.field(body, "category"), "community"),
                    orEmpty(Json.field(body, "description_en")), orEmpty(Json.field(body, "description_bm")),
                    Json.field(body, "website"), "🏢", Json.field(body, "license_no"), "pending",
                    Json.field(body, "contact_person"), Json.field(body, "contact_phone"), false);
            store.addOrganization(o);
            store.saveAll();
            sendJson(ex, 200, "{\"message\":\"Application received. Admin review takes up to 5 working days (volunteers.ae model).\",\"org_id\":" + id + "}");
            return;
        }

        if (path.equals("/api/auth/me")) {
            TokenRegistry.Session s = auth(ex);
            if ("volunteer".equals(s.role)) {
                Volunteer v = store.findVolunteerById(s.userId);
                sendJson(ex, 200, "{\"role\":\"volunteer\",\"user\":" + v.toJson() + "}");
            } else {
                Organization o = store.findOrgById(s.userId);
                sendJson(ex, 200, "{\"role\":\"org\",\"user\":" + o.toJson() + "}");
            }
            return;
        }

        // ---------- AI FEATURE: personalized match recommendations ----------
        if (path.equals("/api/my/matches")) {
            TokenRegistry.Session s = auth(ex);
            if (!"volunteer".equals(s.role)) fail(403, "Volunteer account required");
            Volunteer v = store.findVolunteerById(s.userId);
            MatchEngine.Recommendation[] recs = MatchEngine.recommend(store, v, 6);
            StringBuilder sb = new StringBuilder("{\"matches\":[");
            for (int i = 0; i < recs.length; i++) {
                if (i > 0) sb.append(',');
                sb.append("{\"score\":").append(recs[i].score)
                  .append(",\"reason\":\"").append(Json.esc(recs[i].reason)).append('"')
                  .append(",\"opportunity\":").append(recs[i].opportunity.toJson(store.findOrgById(recs[i].opportunity.orgId)))
                  .append('}');
            }
            sb.append("],\"suggest_keyword\":\"").append(Json.esc(MatchEngine.suggestKeyword(v))).append("\"}");
            sendJson(ex, 200, sb.toString());
            return;
        }

        // ---------- OPPORTUNITIES ----------
        if (path.equals("/api/opportunities") && method.equals("GET")) {
            sendJson(ex, 200, opportunitiesJson(query));
            return;
        }

        if (path.startsWith("/api/opportunities/") && path.endsWith("/qr") && method.equals("GET")) {
            int oppId = intPath(path, "/api/opportunities/", "/qr");
            TokenRegistry.Session s = auth(ex);
            if (!"volunteer".equals(s.role)) fail(403, "Volunteer account required");
            Application a = store.findApplication(oppId, s.userId);
            if (a == null || !("selected".equals(a.status) || "standby".equals(a.status) || "completed".equals(a.status)))
                fail(403, "You must be selected for this opportunity");
            String token = "KLV|" + oppId + "|" + a.id + "|" + s.userId;
            // build a data-URL QR PNG in pure Java (QRCode generator below)
            String dataUrl = QrCode.dataUrl(token);
            sendJson(ex, 200, "{\"qr_data\":" + quote(dataUrl) + ",\"token\":" + quote(token) + "}");
            return;
        }

        if (path.startsWith("/api/opportunities/") && path.endsWith("/apply") && method.equals("POST")) {
            int oppId = intPath(path, "/api/opportunities/", "/apply");
            TokenRegistry.Session s = auth(ex);
            if (!"volunteer".equals(s.role)) fail(403, "Volunteer account required");
            applyFlow(ex, s.userId, oppId);
            return;
        }

        if (path.matches("/api/opportunities/\\d+")) {
            Opportunity o = store.findOpportunityById(intPath(path, "/api/opportunities/", ""));
            if (o == null) throw wrapped(new NotFoundException("Not found"), 404);
            sendJson(ex, 200, o.toJson(store.findOrgById(o.orgId)));
            return;
        }

        if (path.equals("/api/areas")) {
            String[] seen = new String[store.getOpportunityCount()];
            int n = 0;
            Opportunity[] opps = store.getOpportunities();
            for (int i = 0; i < store.getOpportunityCount(); i++) {
                boolean dup = false;
                for (int j = 0; j < n; j++) if (seen[j].equals(opps[i].area)) { dup = true; break; }
                if (!dup) seen[n++] = opps[i].area;
            }
            // hand-written insertion sort — no java.util.Arrays
        for (int i = 1; i < n; i++) {
            String key = seen[i];
            int j = i - 1;
            while (j >= 0 && seen[j].compareTo(key) > 0) { seen[j + 1] = seen[j]; j--; }
            seen[j + 1] = key;
        }
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < n; i++) { if (i > 0) sb.append(','); sb.append(quote(seen[i])); }
            sb.append(']');
            sendJson(ex, 200, sb.toString());
            return;
        }

        if (path.equals("/api/stations")) {
            StringBuilder sb = new StringBuilder("[");
            Station[] stations = store.getStations();
            for (int i = 0; i < store.getStationCount(); i++) {
                if (i > 0) sb.append(',');
                sb.append(stations[i].toJson());
            }
            sb.append(']');
            sendJson(ex, 200, sb.toString());
            return;
        }

        // ---------- STATS ----------
        if (path.equals("/api/stats")) {
            double hours = 0; int certs = 0, orgs = 0;
            Attendance[] atts = store.getAttendances();
            for (int i = 0; i < store.getAttendanceCount(); i++)
                if (atts[i].verifiedByOrg) hours += atts[i].hours;
            certs = store.getCertificateCount();
            Organization[] os = store.getOrganizations();
            for (int i = 0; i < store.getOrganizationCount(); i++) if ("approved".equals(os[i].getStatus())) orgs++;
            sendJson(ex, 200, "{\"volunteers\":" + store.getVolunteerCount()
                    + ",\"orgs\":" + orgs
                    + ",\"opportunities\":" + store.getOpportunityCount()
                    + ",\"hours\":" + Math.round(hours)
                    + ",\"certificates\":" + certs
                    + ",\"org_impact\":[]}");
            return;
        }

        // ---------- APPLICATIONS ----------
        if (path.equals("/api/my/applications")) {
            TokenRegistry.Session s = auth(ex);
            if (!"volunteer".equals(s.role)) fail(403, "Volunteer account required");
            sendJson(ex, 200, myApplicationsJson(s.userId));
            return;
        }

        if (path.startsWith("/api/applications/") && path.endsWith("/withdraw") && method.equals("POST")) {
            int appId = intPath(path, "/api/applications/", "/withdraw");
            TokenRegistry.Session s = auth(ex);
            withdrawFlow(ex, s, appId);
            return;
        }

        // ---------- QR ATTENDANCE ----------
        if (path.equals("/api/attendance/scan") && method.equals("POST")) {
            TokenRegistry.Session s = auth(ex);
            if (!"org".equals(s.role)) fail(403, "Organization account required");
            scanFlow(ex, s.userId, Json.field(body, "token"));
            return;
        }

        if (path.equals("/api/attendance/verify") && method.equals("POST")) {
            TokenRegistry.Session s = auth(ex);
            if (!"org".equals(s.role)) fail(403, "Organization account required");
            verifyFlow(ex, s.userId, Json.intField(body, "attendance_id", -1));
            return;
        }

        // ---------- ORG DASHBOARD ----------
        if (path.equals("/api/org/dashboard")) {
            TokenRegistry.Session s = auth(ex);
            if (!"org".equals(s.role)) fail(403, "Organization account required");
            sendJson(ex, 200, orgDashboardJson(s.userId));
            return;
        }

        if (path.equals("/api/org/opportunities") && method.equals("POST")) {
            TokenRegistry.Session s = auth(ex);
            if (!"org".equals(s.role)) fail(403, "Organization account required");
            postOpportunityFlow(ex, s.userId, body);
            return;
        }

        // ---------- CERTIFICATES ----------
        if (path.matches("/api/certificates/[^/]+/pdf")) {
            String code = path.substring("/api/certificates/".length(), path.length() - "/pdf".length());
            Certificate c = store.findCertificateByCode(urlDecode(code));
            if (c == null) throw wrapped(new NotFoundException("Certificate not found"), 404);
            byte[] pdf = CertificatePdf.build(store, c);
            ex.getResponseHeaders().set("Content-Type", "application/pdf");
            ex.getResponseHeaders().set("Content-Disposition", "inline; filename=\"KLVolunteers-" + c.certCode + ".pdf\"");
            ex.sendResponseHeaders(200, pdf.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(pdf); }
            return;
        }

        if (path.equals("/api/my/certificates")) {
            TokenRegistry.Session s = auth(ex);
            sendJson(ex, 200, myCertificatesJson(s.userId));
            return;
        }

        if (path.matches("/api/certificates/[^/]+/verify")) {
            String code = path.substring("/api/certificates/".length(), path.length() - "/verify".length());
            Certificate c = store.findCertificateByCode(urlDecode(code));
            if (c == null) { sendJson(ex, 404, "{\"valid\":false}"); return; }
            Volunteer v = store.findVolunteerById(c.volunteerId);
            Opportunity o = store.findOpportunityById(c.opportunityId);
            sendJson(ex, 200, "{\"valid\":true,\"cert_code\":" + quote(c.certCode)
                    + ",\"hours\":" + c.hours
                    + ",\"issued_at\":" + quote(c.issuedAt)
                    + ",\"full_name\":" + quote(v == null ? "" : v.getFullName())
                    + ",\"title_en\":" + quote(o == null ? "" : o.titleEn) + "}");
            return;
        }

        fail(404, "Unknown API endpoint");
    }

    // ------------------------------------------------------------------
    // business flows
    // ------------------------------------------------------------------
    static void applyFlow(HttpExchange ex, int volunteerId, int oppId) throws IOException {
        Opportunity o = store.findOpportunityById(oppId);
        if (o == null) throw wrapped(new NotFoundException("Not found"), 404);
        Volunteer v = store.findVolunteerById(volunteerId);
        int age = User.ageFromDob(v.getDob());

        if (age < o.minAge || age > o.maxAge)
            throw wrapped(new AgeRestrictionException("Age requirement: " + o.minAge + "–" + o.maxAge), 403);
        if (v.isMinor() && !v.hasGuardianConsent())
            throw wrapped(new MinorConsentException("Guardian consent required"), 403);

        Application existing = store.findApplication(oppId, volunteerId);
        if (existing != null)
            throw wrapped(new DuplicateApplicationException("Already applied"), 409);

        String status;
        if (o.volunteersFilled < o.volunteersRequired) { status = "selected"; o.volunteersFilled++; }
        else if (o.backupFilled < o.backupRequired) { status = "standby"; o.backupFilled++; }
        else throw wrapped(new QuotaFullException("Opportunity full (required and backup quotas)"), 409);

        store.addApplication(new Application(nextApplicationId(), oppId, volunteerId, status, now(),
                "selected".equals(status) || "standby".equals(status) ? now() : null));
        store.saveAll();
        String msg = "selected".equals(status) ? "You have been selected!"
                : "standby".equals(status) ? "You are on the standby list" : "Application submitted";
        sendJson(ex, 200, "{\"message\":" + quote(msg) + ",\"status\":" + quote(status) + "}");
    }

    static void withdrawFlow(HttpExchange ex, TokenRegistry.Session s, int appId) throws IOException {
        Application a = store.findApplicationById(appId);
        if (a == null || a.volunteerId != s.userId) fail(404, "Not found");
        if ("withdrawn".equals(a.status)) { sendJson(ex, 200, "{\"message\":\"Already withdrawn\"}"); return; }
        Opportunity o = store.findOpportunityById(a.opportunityId);
        String prevStatus = a.status;
        if ("selected".equals(prevStatus) && o.volunteersFilled > 0) o.volunteersFilled--;
        if ("standby".equals(prevStatus) && o.backupFilled > 0) o.backupFilled--;
        a.status = "withdrawn";

        // promote earliest standby volunteer into the freed required slot
        if ("selected".equals(prevStatus) && o.volunteersFilled < o.volunteersRequired) {
            Application promote = null;
            Application[] apps = store.getApplications();
            for (int i = 0; i < store.getApplicationCount(); i++) {
                Application cand = apps[i];
                if (cand.opportunityId == o.id && "standby".equals(cand.status)
                        && (promote == null || cand.appliedAt.compareTo(promote.appliedAt) < 0)) promote = cand;
            }
            if (promote != null) {
                promote.status = "selected";
                o.volunteersFilled++;
                if (o.backupFilled > 0) o.backupFilled--;
            }
        }
        store.saveAll();
        sendJson(ex, 200, "{\"message\":\"Withdrawn. Your spot may go to a standby volunteer.\"}");
    }

    static void scanFlow(HttpExchange ex, int orgId, String token) throws IOException {
        if (token == null) throw wrapped(new InvalidQRTokenException("Invalid QR token"), 400);
        String[] parts = token.split("\\|");
        if (parts.length != 4 || !"KLV".equals(parts[0]))
            throw wrapped(new InvalidQRTokenException("Invalid QR token"), 400);
        int oppId, appId, volId;
        try {
            oppId = Integer.parseInt(parts[1]); appId = Integer.parseInt(parts[2]); volId = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            throw wrapped(new InvalidQRTokenException("Invalid QR token"), 400);
        }
        Opportunity o = store.findOpportunityById(oppId);
        if (o == null || o.orgId != orgId)
            throw wrapped(new InvalidQRTokenException("This QR code belongs to another organization"), 403);
        Application a = store.findApplicationById(appId);
        if (a == null || a.volunteerId != volId || !("selected".equals(a.status) || "standby".equals(a.status)))
            throw wrapped(new InvalidQRTokenException("No active application for this volunteer"), 404);

        Attendance att = store.findAttendanceByApplication(appId);
        String now = now();
        if (att == null) {
            store.addAttendance(new Attendance(nextAttendanceId(), appId, now, null, 0, false, null));
            store.saveAll();
            sendJson(ex, 200, "{\"message\":\"Check-in recorded. Welcome to the shift!\",\"check_in\":" + quote(now) + "}");
            return;
        }
        if (att.checkOut == null) {
            long ms = Instant.parse(now).toEpochMilli() - Instant.parse(att.checkIn).toEpochMilli();
            double hours = Math.max(0.5, ms / 3600000.0);
            hours = Math.min(hours, o.minHours * 2);
            hours = Math.round(hours * 10) / 10.0;
            att.checkOut = now;
            att.hours = hours;
            a.status = "completed";
            store.saveAll();
            sendJson(ex, 200, "{\"message\":\"Check-out recorded. " + hours + " hours pending verification.\",\"check_out\":" + quote(now) + ",\"hours\":" + hours + "}");
            return;
        }
        throw wrapped(new InvalidQRTokenException("Attendance already completed"), 409);
    }

    static void verifyFlow(HttpExchange ex, int orgId, int attendanceId) throws IOException {
        if (attendanceId < 0) fail(400, "attendance_id required");
        Attendance att = store.findAttendanceById(attendanceId);
        if (att == null) throw wrapped(new NotFoundException("Not found"), 404);
        Application a = store.findApplicationById(att.applicationId);
        Opportunity o = store.findOpportunityById(a.opportunityId);
        if (o.orgId != orgId) throw wrapped(new NotFoundException("Not found"), 404);
        if (att.verifiedByOrg) throw wrapped(new AlreadyVerifiedException("Already verified"), 409);

        att.verifiedByOrg = true;
        att.verifiedAt = now();
        double hours = att.hours > 0 ? att.hours : o.minHours;
        att.hours = hours;

        Volunteer v = store.findVolunteerById(a.volunteerId);
        v.addHours(hours);

        String code = "KLV-" + LocalDate.now().getYear() + "-" + randomCode();
        store.addCertificate(new Certificate(nextCertificateId(), a.volunteerId, o.id, code, hours, now()));
        store.saveAll();
        sendJson(ex, 200, "{\"message\":\"Hours verified and certificate " + code + " issued to " + v.getFullName()
                + "\",\"cert_code\":" + quote(code) + "}");
    }

    static void postOpportunityFlow(HttpExchange ex, int orgId, String body) throws IOException {
        require(body, "title_en", "area", "start_date");
        Opportunity o = new Opportunity(
                nextOpportunityId(), orgId,
                Json.field(body, "title_en"), orDefault(Json.field(body, "title_bm"), Json.field(body, "title_en")),
                orEmpty(Json.field(body, "description_en")), orEmpty(Json.field(body, "description_bm")),
                orDefault(Json.field(body, "category"), "community"),
                Json.field(body, "area"), orEmpty(Json.field(body, "address")),
                Json.doubleField(body, "lat", 3.139), Json.doubleField(body, "lng", 101.6869),
                orEmpty(Json.field(body, "nearest_station")),
                Json.field(body, "start_date"), orDefault(Json.field(body, "end_date"), Json.field(body, "start_date")),
                orDefault(Json.field(body, "start_time"), "09:00"), orDefault(Json.field(body, "end_time"), "13:00"),
                Json.intField(body, "volunteers_required", 10), 0,
                Json.intField(body, "backup_required", 2), 0,
                Json.intField(body, "min_age", 12), Json.intField(body, "max_age", 99),
                "any", "any",
                Json.boolField(body, "wheelchair_accessible"), Json.boolField(body, "family_friendly"),
                Json.boolField(body, "virtual_event"),
                Json.doubleField(body, "min_hours", 3), orEmpty(Json.field(body, "skills")),
                Json.field(body, "coordinator_name"), Json.field(body, "coordinator_phone"),
                Json.field(body, "coordinator_whatsapp"), Json.field(body, "whatsapp_group_url"),
                Json.field(body, "signup_form_url"),
                orEmpty(Json.field(body, "what_to_bring")), orEmpty(Json.field(body, "whats_provided")),
                Json.boolField(body, "cert_provided"), Json.boolField(body, "food_provided"),
                Json.boolField(body, "transport_provided"),
                "open");
        store.addOpportunity(o);
        store.saveAll();
        sendJson(ex, 200, "{\"message\":\"Opportunity posted\",\"id\":" + o.id + "}");
    }

    // ------------------------------------------------------------------
    // list serializers
    // ------------------------------------------------------------------
    static String opportunitiesJson(String query) {
        String area = param(query, "area"), category = param(query, "category"),
               railLine = param(query, "rail_line"), lang = param(query, "lang"),
               search = param(query, "search"), orgIdS = param(query, "org_id"),
               wheelchair = param(query, "wheelchair"), family = param(query, "family"),
               virtual = param(query, "virtual"), ageS = param(query, "age");

        // resolve stations serving the requested rail line
        String[] lineStations = new String[store.getStationCount()];
        int lineStationCount = 0;
        if (railLine != null && !railLine.isEmpty()) {
            Station[] st = store.getStations();
            for (int i = 0; i < store.getStationCount(); i++)
                if (st[i].lines.contains(railLine)) lineStations[lineStationCount++] = st[i].name;
            if (lineStationCount == 0) return "[]";
        }

        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        Opportunity[] opps = store.getOpportunities();
        for (int i = 0; i < store.getOpportunityCount(); i++) {
            Opportunity o = opps[i];
            if ("closed".equals(o.status)) continue;
            if (area != null && !area.isEmpty() && !area.equals(o.area)) continue;
            if (category != null && !category.isEmpty() && !category.equals(o.category)) continue;
            if ("true".equals(wheelchair) && !o.wheelchairAccessible) continue;
            if ("true".equals(family) && !o.familyFriendly) continue;
            if ("true".equals(virtual) && !o.virtualEvent) continue;
            if (lang != null && !lang.isEmpty() && !"any".equals(o.languageReq) && !lang.equals(o.languageReq)) continue;
            if (orgIdS != null && !orgIdS.isEmpty()) {
                try { if (o.orgId != Integer.parseInt(orgIdS)) continue; }
                catch (NumberFormatException e) { continue; }
            }
            if (search != null && !search.isEmpty()) {
                String needle = search.toLowerCase();
                if (o.titleEn.toLowerCase().indexOf(needle) < 0
                        && o.titleBm.toLowerCase().indexOf(needle) < 0
                        && o.area.toLowerCase().indexOf(needle) < 0) continue;
            }
            if (lineStationCount > 0) {
                boolean match = false;
                for (int j = 0; j < lineStationCount && !match; j++)
                    if (o.nearestStation != null && o.nearestStation.contains(lineStations[j])) match = true;
                if (!match) continue;
            }
            if (ageS != null && !ageS.isEmpty()) {
                try {
                    int a = Integer.parseInt(ageS);
                    if (a < o.minAge || a > o.maxAge) continue;
                } catch (NumberFormatException ignored) { }
            }
            if (!first) sb.append(',');
            sb.append(o.toJson(store.findOrgById(o.orgId)));
            first = false;
        }
        sb.append(']');
        return sb.toString();
    }

    static String myApplicationsJson(int volunteerId) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        Application[] apps = store.getApplications();
        for (int i = 0; i < store.getApplicationCount(); i++) {
            Application a = apps[i];
            if (a.volunteerId != volunteerId) continue;
            Opportunity o = store.findOpportunityById(a.opportunityId);
            Organization org = o == null ? null : store.findOrgById(o.orgId);
            Attendance att = store.findAttendanceByApplication(a.id);
            Certificate cert = store.findCertificate(volunteerId, a.opportunityId);
            if (!first) sb.append(',');
            sb.append("{\"id\":").append(a.id)
              .append(",\"opportunity_id\":").append(a.opportunityId)
              .append(",\"volunteer_id\":").append(a.volunteerId)
              .append(",\"status\":\"").append(Json.esc(a.status)).append('"')
              .append(",\"applied_at\":\"").append(Json.esc(a.appliedAt)).append('"')
              .append(",\"title_en\":").append(o == null ? "null" : quote(o.titleEn))
              .append(",\"title_bm\":").append(o == null ? "null" : quote(o.titleBm))
              .append(",\"start_date\":\"").append(o == null ? "" : Json.esc(o.startDate)).append('"')
              .append(",\"start_time\":\"").append(o == null ? "" : Json.esc(o.startTime)).append('"')
              .append(",\"end_time\":\"").append(o == null ? "" : Json.esc(o.endTime)).append('"')
              .append(",\"area\":").append(o == null ? "null" : quote(o.area))
              .append(",\"nearest_station\":").append(o == null ? "null" : Json.nullOrStr(o.nearestStation))
              .append(",\"min_hours\":").append(o == null ? 0 : o.minHours)
              .append(",\"org_id\":").append(o == null ? 0 : o.orgId)
              .append(",\"org_name\":").append(org == null ? "null" : quote(org.getNameEn()))
              .append(",\"org_emoji\":").append(org == null ? "null" : quote(org.getLogoEmoji()))
              .append(",\"att_id\":").append(att == null ? 0 : att.id)
              .append(",\"check_in\":").append(att == null ? "null" : quote(att.checkIn))
              .append(",\"check_out\":").append(att == null ? "null" : quote(att.checkOut))
              .append(",\"hours\":").append(att == null ? 0 : att.hours)
              .append(",\"verified_by_org\":").append(att != null && att.verifiedByOrg ? 1 : 0)
              .append(",\"cert_id\":").append(cert == null ? 0 : cert.id)
              .append(",\"cert_code\":").append(cert == null ? "null" : quote(cert.certCode))
              .append('}');
            first = false;
        }
        sb.append(']');
        return sb.toString();
    }

    static String myCertificatesJson(int volunteerId) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        Certificate[] certs = store.getCertificates();
        for (int i = 0; i < store.getCertificateCount(); i++) {
            Certificate c = certs[i];
            if (c.volunteerId != volunteerId) continue;
            Opportunity o = store.findOpportunityById(c.opportunityId);
            Organization org = o == null ? null : store.findOrgById(o.orgId);
            if (!first) sb.append(',');
            sb.append("{\"id\":").append(c.id)
              .append(",\"cert_code\":\"").append(Json.esc(c.certCode)).append('"')
              .append(",\"hours\":").append(c.hours)
              .append(",\"issued_at\":\"").append(Json.esc(c.issuedAt)).append('"')
              .append(",\"title_en\":").append(o == null ? "null" : quote(o.titleEn))
              .append(",\"title_bm\":").append(o == null ? "null" : quote(o.titleBm))
              .append(",\"start_date\":\"").append(o == null ? "" : Json.esc(o.startDate)).append('"')
              .append(",\"org_name\":").append(org == null ? "null" : quote(org.getNameEn()))
              .append(",\"logo_emoji\":").append(org == null ? "null" : quote(org.getLogoEmoji()))
              .append('}');
            first = false;
        }
        sb.append(']');
        return sb.toString();
    }

    static String orgDashboardJson(int orgId) {
        StringBuilder oppsSb = new StringBuilder("[");
        boolean first = true;
        Opportunity[] opps = store.getOpportunities();
        for (int i = 0; i < store.getOpportunityCount(); i++) {
            Opportunity o = opps[i];
            if (o.orgId != orgId) continue;
            if (!first) oppsSb.append(',');
            oppsSb.append(o.toJson(null));
            first = false;
        }
        oppsSb.append(']');

        StringBuilder appsSb = new StringBuilder("[");
        first = true;
        Application[] apps = store.getApplications();
        for (int i = 0; i < store.getApplicationCount(); i++) {
            Application a = apps[i];
            Opportunity o = store.findOpportunityById(a.opportunityId);
            if (o == null || o.orgId != orgId) continue;
            Volunteer v = store.findVolunteerById(a.volunteerId);
            Attendance att = store.findAttendanceByApplication(a.id);
            if (!first) appsSb.append(',');
            appsSb.append("{\"id\":").append(a.id)
              .append(",\"status\":\"").append(Json.esc(a.status)).append('"')
              .append(",\"applied_at\":\"").append(Json.esc(a.appliedAt)).append('"')
              .append(",\"opp_id\":").append(o.id)
              .append(",\"title_en\":").append(quote(o.titleEn))
              .append(",\"full_name\":").append(quote(v == null ? "" : v.getFullName()))
              .append(",\"email\":").append(quote(v == null ? "" : v.getEmail()))
              .append(",\"is_minor\":").append(v != null && v.isMinor() ? 1 : 0)
              .append(",\"att_id\":").append(att == null ? 0 : att.id)
              .append(",\"hours\":").append(att == null ? 0 : att.hours)
              .append(",\"verified_by_org\":").append(att != null && att.verifiedByOrg ? 1 : 0)
              .append('}');
            first = false;
        }
        appsSb.append(']');
        return "{\"opportunities\":" + oppsSb + ",\"applications\":" + appsSb + "}";
    }

    // ------------------------------------------------------------------
    // auth + static files + misc helpers
    // ------------------------------------------------------------------
    static TokenRegistry.Session auth(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer "))
            fail(401, "Login required");
        TokenRegistry.Session s = tokens.verify(header.substring(7).trim());
        if (s == null) fail(401, "Invalid session");
        return s;
    }

    static void serveStatic(HttpExchange ex, String path) throws IOException {
        if ("/".equals(path)) path = "/index.html";
        File web = new File("web", path.substring(1).replace('/', File.separatorChar));
        if (!web.exists() || web.isDirectory()) {
            // SPA-ish fallback to home
            web = new File("web", "index.html");
            if (!web.exists()) { fail(404, "Not found"); }
        }
        String name = web.getName();
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                : name.endsWith(".css") ? "text/css; charset=utf-8"
                : name.endsWith(".js") ? "application/javascript; charset=utf-8"
                : name.endsWith(".svg") ? "image/svg+xml"
                : name.endsWith(".png") ? "image/png"
                : name.endsWith(".ico") ? "image/x-icon"
                : name.endsWith(".webmanifest") ? "application/manifest+json"
                : "application/octet-stream";
        byte[] bytes = Files.readAllBytes(web.toPath());
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody(); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    static void require(String body, String... fields) {
        for (int i = 0; i < fields.length; i++)
            if (Json.field(body, fields[i]) == null || Json.field(body, fields[i]).isEmpty())
                throw wrapped(new ValidationException(fields[i] + " required"), 400);
    }

    static AppExceptionWrapper wrapped(Exception cause, int status) {
        return new AppExceptionWrapper(status, cause.getMessage());
    }

    static String quote(String s) { return "\"" + Json.esc(s) + "\""; }

    static String param(String query, String name) {
        String[] pairs = query.split("&");
        for (int i = 0; i < pairs.length; i++) {
            int eq = pairs[i].indexOf('=');
            if (eq > 0 && pairs[i].substring(0, eq).equals(name))
                return urlDecode(pairs[i].substring(eq + 1));
        }
        return null;
    }

    static String urlDecode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    static String orDefault(String v, String d) { return v == null || v.isEmpty() ? d : v; }
    static String orEmpty(String v) { return v == null ? "" : v; }
    static String now() { return Instant.now().toString(); }

    static int intPath(String path, String prefix, String suffix) {
        String mid = path.substring(prefix.length(), path.length() - suffix.length());
        return Integer.parseInt(mid);
    }

    static int nextVolunteerId() { return store.getVolunteerCount() == 0 ? 1 : store.getVolunteers()[store.getVolunteerCount() - 1].getId() + 1; }
    static int nextOrgId() { return store.getOrganizationCount() == 0 ? 1 : store.getOrganizations()[store.getOrganizationCount() - 1].getId() + 1; }
    static int nextOpportunityId() { return store.getOpportunityCount() == 0 ? 1 : store.getOpportunities()[store.getOpportunityCount() - 1].id + 1; }
    static int nextApplicationId() { return store.getApplicationCount() == 0 ? 1 : store.getApplications()[store.getApplicationCount() - 1].id + 1; }
    static int nextAttendanceId() { return store.getAttendanceCount() == 0 ? 1 : store.getAttendances()[store.getAttendanceCount() - 1].id + 1; }
    static int nextCertificateId() { return store.getCertificateCount() == 0 ? 1 : store.getCertificates()[store.getCertificateCount() - 1].id + 1; }

    static String randomCode() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) sb.append(alphabet.charAt((int) (Math.random() * alphabet.length())));
        return sb.toString();
    }
}
