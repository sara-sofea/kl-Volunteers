# KLVolunteers.my — Project Report

**A centralized volunteer portal for Kuala Lumpur, inspired by the volunteers.ae national platform.**

- Team: KL Volunteers
- Stack: **Java backend** (pure, no external libraries) + HTML/CSS/JS frontend
- Server: JDK built-in `com.sun.net.httpserver` — one process serves both the website and the REST API

---

## 1. How the frontend and the Java backend are connected

The system has exactly two parts, and every piece of processing lives in Java:

```
┌────────────────────────────┐        HTTP (JSON)         ┌──────────────────────────────┐
│  FRONTEND (web/)           │  ────────────────────────► │  JAVA BACKEND (backend/java) │
│  HTML + CSS + JavaScript   │  ◄──────────────────────── │  klvolunteers.Server         │
│  browser only — no logic   │     REST API responses     │  • all business rules        │
│  stored in user's browser  │                            │  • data storage (text files) │
│  except login session      │                            │  • file I/O + exceptions     │
└────────────────────────────┘                            └──────────────────────────────┘
```

**The connection mechanism:**

1. The Java server (port 3000) **serves the frontend files** (`web/`) as static content — one origin, no CORS complications. `Server.serveStatic()`.
2. Every user action in the browser calls the Java backend through **`fetch()` REST requests** to `/api/...` endpoints. The shared helper `web/js/app.js → api()` attaches the session token to every request.
3. The Java backend **processes everything**: authentication, quota management, eligibility rules, attendance math, certificate generation, filtering, statistics. The frontend only *renders* what Java returns — it never makes business decisions.
4. **Login session**: after signup/login, Java issues a random token (`TokenRegistry`), the browser stores it in `localStorage` and sends it back on every request in the `Authorization: Bearer` header; Java validates it server-side.

Example — a volunteer applying to an event:
`opportunity.html` button → `POST /api/opportunities/5/apply` (with token) → Java `Server.handleApi()` → `applyFlow()` checks age/consent/duplicates/quotas (throwing custom exceptions on violation) → updates the plain arrays → saves to text files → returns JSON → the page displays the result.

---

## 2. Users of the system

| User | What they do |
|---|---|
| **Visitor** (no account) | Browses opportunities, filters by area/rail line/accessibility, sees map, verifies certificate codes publicly |
| **Volunteer** | Signs up (with guardian consent if under 18), applies to opportunities (selected/standby), shows personal QR at check-in/out, tracks hours, downloads PDF certificates |
| **Organization** | Registers (pending → admin approval), posts opportunities with full logistics, scans volunteer QR codes, verifies hours, triggers certificate issuance |

## 3. Screens (menus)

- **index.html** — landing: impact statistics, featured opportunities, how-it-works
- **browse.html** — searchable/filterable list + Leaflet map view + "Near me" location sorting
- **opportunity.html** — event detail: quotas, what to bring/provided, timings, contacts, WhatsApp chat link, transit routing, nearby accommodation, apply/withdraw, personal QR
- **signup.html / login.html** — volunteer registration (with under-18 guardian-consent flow) and login
- **profile.html** — volunteer dashboard: upcoming/past events, verified hours, certificates
- **org.html** — organization dashboard: opportunities, applicants, verify-hours queue, post-opportunity form, login/register
- **verify.html** — public certificate verification by code

## 4. Business rules (all enforced in Java)

1. **Under-18 protection**: volunteers under 18 must supply guardian name + consent at signup and at application time (`MinorConsentException` otherwise).
2. **Eligibility**: age must be within each opportunity's min/max range (`AgeRestrictionException`).
3. **No duplicate applications** to the same opportunity (`DuplicateApplicationException`).
4. **Quota model (volunteers.ae)**: applicants fill *required* slots first, then go to a *standby* list; when both are full the application is rejected (`QuotaFullException`). Withdrawal frees a slot and automatically **promotes the earliest standby volunteer**.
5. **Attendance via QR**: one check-in and one check-out per application (`InvalidQRTokenException` on reuse or foreign QR). Credited hours = time between scans, clamped to [0.5, 2× min_hours].
6. **Certificates**: issued only after the organization verifies hours (`AlreadyVerifiedException` on double verification); each has a unique `KLV-YYYY-XXXXXX` code, publicly verifiable.
7. **Organization approval**: newly registered organizations start `pending` and cannot log in until approved (`WrongAccountException`/login rejection).
8. **Verified badge**: only approved organizations show the ✅ verified badge on their events.

## 5. Requirement mapping (hackathon constraints)

| Requirement | Where it lives |
|---|---|
| **Backend: Java only** | All logic in `backend/java/klvolunteers/*.java` (~20 classes). The old Node prototype was fully replaced. |
| **Frontend uses Java backend for all processing** | See section 1 — every decision is made in Java; the browser only renders JSON. |
| **No Java Collections** | `DataStore` and `TokenRegistry` store every entity in **plain arrays** (`Volunteer[]`, `Organization[]`, `Opportunity[]`, `Application[]`, `Attendance[]`, `Certificate[]`, `Station[]`) with **separate `int` counters** (`volunteerCount`, …). Arrays grow by doubling via `System.arraycopy`-style manual copy. `java.util.Arrays.sort` is used only as a sort utility (no objects are *stored* in collections). |
| **Plain arrays + counter** | Same as above — the pattern is visible in every store method: check counter → grow if full → `arr[count++] = obj` → `count` is the size. |
| **Inheritance & polymorphism** | `abstract class User` → `Volunteer` and `Organization` subclasses; both **override** `getRole()` and `toJson()`; `User.checkPassword()` is shared inherited behavior; `User.ageFromDob()` static helper. |
| **Custom exceptions** | 11 classes: `DuplicateEmailException`, `InvalidCredentialsException`, `MinorConsentException`, `AgeRestrictionException`, `QuotaFullException`, `NotFoundException`, `WrongAccountException`, `InvalidQRTokenException`, `DuplicateApplicationException`, `AlreadyVerifiedException`, `ValidationException`. Each is **thrown** at the exact business rule it guards and **caught** in `Server.handleApi()` where it is converted to a proper HTTP error code + message that the frontend displays. |
| **File I/O** | All data persisted to pipe-delimited text files in `data/` (`volunteers.txt`, `organizations.txt`, `opportunities.txt`, `applications.txt`, `attendance.txt`, `certificates.txt`, `stations.txt`), written with `FileOutputStream`/`OutputStreamWriter` (UTF-8) after every mutation and **reloaded with `FileInputStream` on restart** (verified: certificates issued before a restart remain verifiable after it). |
| **Clear design** | Users, screens and business rules documented above; every feature implemented and tested end-to-end. |

## 6. AI feature (mandatory hackathon requirement)

**Intelligent Opportunity Matching Assistant** (`MatchEngine.java`) — a rule-based scoring engine in pure Java (Track 7: Community & Social Impact). For each volunteer it scores every open, age-eligible opportunity: interest overlap (35), skills (25), area proximity via haversine distance (15), language (10), remaining capacity (10), accessibility fit (5, with penalty for wheelchair users facing inaccessible venues). It ranks results with a hand-written selection sort over a plain array, explains each recommendation in natural language, and suggests a search keyword when nothing matches. Exposed at `GET /api/my/matches` and rendered on the volunteer profile page.

Example: Farid Idris (driving, logistics / community, food / Chow Kit) → 64% Street Distribution (“matches your food security interest; uses your driving skill; near your area (Imbi); and you meet the age requirement”).

## 7. Feature highlights (beyond requirements)

- **Location tracking** ("Near me"): browser geolocation → opportunities sorted by distance, distance badge on every card, "you are here" marker on the map.
- **Transit pathway**: event page computes the volunteer's nearest rail station from live coordinates and shows a step-by-step route (walk → line → station → walk) plus a one-tap **Google Maps transit deep link** (MRT/LRT/monorail/bus) — no API key needed.
- **Nearby accommodation**: top-3 hotels/hostels nearest each event venue with price band, phone and walking-route link.
- **Organizer contact**: one-tap **WhatsApp chat deep link** with a prefilled message, organizer phone (tap-to-call), WhatsApp group link and sign-up form link per event.
- **QR attendance system**: QR codes generated by a **from-scratch QR encoder in Java** (byte mode, Reed–Solomon ECC, mask selection, hand-built PNG writer — no libraries).
- **PDF certificates**: generated by a **hand-built PDF document writer in Java** (Type1 Helvetica, vector borders, centered text) — no libraries.
- **Bilingual**: full English/Bahasa Malaysia UI toggle.
- **PWA**: manifest + SVG favicon/logo; phones can "Install app" from the browser.

## 8. How to run

```powershell
# compile (JDK 26 used; any modern JDK works)
javac -encoding UTF-8 -d backend/classes backend/java/klvolunteers/*.java

# run (from project root — serves website + API on http://localhost:3000)
java -cp backend/classes klvolunteers.Server

# run the automated end-to-end test (needs Node only for the test itself)
node test-e2e.mjs
```

Demo accounts (password `demo1234`): volunteers `farid@demo.my`, `aminah@demo.my` (minor), `teacher@demo.my` (wheelchair user); organizations `kechara@demo.my`, `tlfp@demo.my`, `spca@demo.my`, …

## 9. Verified test transcript

`node test-e2e.mjs` (against the pure Java backend):

```
1. Applied to "Street Distribution — Saturday Night Routes": You have been selected!
2. QR token: KLV|1|2|2 (image 322 chars)
3. Check-in: Check-in recorded. Welcome to the shift!
4. Check-out: Check-out recorded. 0.5 hours pending verification. (hours: 0.5)
5. Verify: Hours verified and certificate KLV-2026-EUA9F4 issued to Farid Idris
6. Public verify: valid=true, Farid Idris, 0.5h — Street Distribution — Saturday Night Routes
7. PDF: 200 application/pdf (2318 bytes)
8. Volunteer total hours now: 0.5
9. Volunteer certificates: KLV-2026-EUA9F4
ALL E2E STEPS PASSED ✅
```

Restart test: server killed and restarted → `Loaded from text files: 3 volunteers, 12 organizations, 16 opportunities… 1 certificates` → certificate `KLV-2026-EUA9F4` still verifies. **File I/O persistence confirmed.**

## 10. Honest limitations (production notes)

- Passwords are stored in plain text in the demo (would use salted hashing in production — noted for the panel).
- Session tokens are random 64-bit values in memory (not signed JWTs); server restart logs everyone out — acceptable for the demo, documented for transparency.
- Demo data uses realistic-but-fictional contact details; a real launch needs consent from the actual organizations.
