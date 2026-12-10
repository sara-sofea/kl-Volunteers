# KLVolunteers.my 🤝

**A centralized volunteer portal for Kuala Lumpur — connecting volunteers with verified organizations in one place.** Inspired by the [volunteers.ae](https://volunteers.ae) national platform. Built for **Track 7: Community & Social Impact**.

Built for the hackathon with a **pure Java backend** (no external libraries, no Java Collections — plain arrays + counters) and a bilingual (EN/BM) web frontend.

![KLVolunteers logo](web/img/logo.svg)

## ✨ Features

- **AI matching assistant**: recommends opportunities scored against your profile (interests, skills, area, language, age) with natural-language explanations of why each fits

- **Browse & search opportunities** from real KL organizations (Kechara, PERTIWI, SPCA, Pusat Darah Negara, …) — filter by area, rail line, wheelchair access, family-friendliness
- **Location-aware**: "Near me" sorting by GPS distance + map view with your position
- **Public transit routing**: step-by-step LRT/MRT/monorail pathway from your live location + one-tap Google Maps transit route (no API key needed)
- **Nearby accommodation**: top-3 hotels/hostels closest to each event venue
- **Organizer contact**: one-tap WhatsApp chat (prefilled message), tap-to-call phone, WhatsApp group + sign-up form links
- **Full event logistics**: what to bring, what's provided, certificate/food/transport badges, arrive-early note
- **volunteers.ae-style application flow**: required slots → standby list → auto-promotion on withdrawal
- **QR attendance**: personal QR code scanned at check-in/check-out; hours compute automatically
- **Verified e-certificates**: PDF generated in pure Java, publicly verifiable by code
- **Under-18 protection**: guardian consent enforced at signup and application
- **Bilingual UI**: English ⇄ Bahasa Malaysia toggle
- **PWA**: installable on phones from the browser

## 🚀 Run it

Requirements: any modern JDK (javac + java).

```bash
# compile
javac -encoding UTF-8 -d backend/classes backend/java/klvolunteers/*.java

# run (serves website + REST API on http://localhost:3000)
java -cp backend/classes klvolunteers.Server
```

Open **http://localhost:3000** in your browser.

**Demo accounts** (password `demo1234`):

| Role | Account |
|---|---|
| Volunteer (adult) | `farid@demo.my` |
| Volunteer (minor, guardian consent) | `aminah@demo.my` |
| Volunteer (wheelchair user) | `teacher@demo.my` |
| Organization | `kechara@demo.my`, `tlfp@demo.my`, `spca@demo.my` |

**End-to-end test** (needs Node just for the test script):

```bash
node test-e2e.mjs
```

## 📁 Project structure

```
KLVolunteers/
├── backend/java/klvolunteers/   # ALL logic — pure Java
│   ├── Server.java              #   HTTP server + REST API + static files
│   ├── DataStore.java           #   plain arrays + counters, text-file persistence
│   ├── User.java                #   abstract parent (inheritance)
│   ├── Volunteer.java           #   subclass — overrides getRole()/toJson()
│   ├── Organization.java        #   subclass — overrides getRole()/toJson()
│   ├── Opportunity.java, Application.java, Attendance.java, Certificate.java, Station.java
│   ├── 11 custom exceptions     #   DuplicateEmail, QuotaFull, AgeRestriction, MinorConsent, …
│   ├── QrCode.java              #   from-scratch QR encoder + PNG writer
│   ├── CertificatePdf.java      #   hand-built PDF certificate writer
│   ├── TokenRegistry.java       #   session tokens (plain arrays)
│   └── Seed.java                #   demo data
├── web/                         # frontend (renders only — all logic is in Java)
│   ├── index / browse / opportunity / login / signup / profile / org / verify / about
│   ├── js/app.js                #   shared REST client + geolocation helpers
│   ├── css/style.css
│   ├── img/logo.svg             #   KL skyline logo
│   └── manifest.json            #   PWA manifest
├── data/                        # persisted text files (reloaded on restart)
├── docs/REPORT.md               # full report: architecture, rules, requirements mapping
├── docs/PUBLISHING-GUIDE.md     # hosting + app-store publishing guide
└── test-e2e.mjs                 # automated end-to-end test
```

## 🔗 How the frontend connects to the Java backend

The Java server serves the website **and** the REST API on one origin (port 3000). The browser calls Java endpoints via `fetch()` (`/api/...`) with a session token in the `Authorization` header; Java performs every business decision (quotas, eligibility, attendance math, certificates) and returns JSON, which the frontend only renders. Full explanation with diagrams: **[docs/REPORT.md](docs/REPORT.md)**.

## 📋 Requirements mapping

| Constraint | Implementation |
|---|---|
| Backend in Java only | All logic in `backend/java/` (~20 classes) |
| No Java Collections | Plain arrays + separate int counters in `DataStore`/`TokenRegistry` |
| Inheritance & polymorphism | `abstract User` → `Volunteer`/`Organization`, overridden methods |
| Custom exceptions | 11 exception classes thrown at rules, caught in HTTP layer |
| File I/O | Pipe-delimited `.txt` files in `data/`, saved on every change, reloaded on restart |
| Frontend–backend connection | REST over HTTP; see REPORT.md section 1 |

## 📜 License & credits

Hackathon demo project. Demo data uses realistic-but-fictional contact details; real launch requires consent from the actual organizations.
