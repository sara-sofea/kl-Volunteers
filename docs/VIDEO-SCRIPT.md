# KLVolunteers.my — Video Presentation Script

**Target length: ~6:30 (must stay 5–7 min)**
**Format: Google Meet recording — share the presenter's screen (PowerPoint + browser + code editor), each member speaks their part**

> Fill in before recording: `[Member 1..4]`, `[Group name]`, `[Matric numbers]`
> `[SCREEN: ...]` cues tell whoever is screen-sharing what to show at that moment.
> Rehearse once with a timer — the script lands at ~6:30 at normal speaking pace.

---

## CHAPTER 1 — Introduction (0:00 – 0:45) · Speaker: [Member 1]

**[SCREEN: Slide 1 — title slide with logo and member names]**

> "Assalamualaikum and good evening. We are [Group name] from Fundamentals of Programming. I'm [Member 1], and with me are [Member 2], [Member 3] and [Member 4]."

**[SCREEN: Slide 2 — the problem]**

> "Our project is **KLVolunteers dot my** — a centralized volunteer portal for Kuala Lumpur, under **Track 7, Community and Social Impact**. In KL today, finding volunteer work is fragmented: every NGO has its own website, its own Google Form, its own WhatsApp group. There is no single place to discover opportunities, track your hours, or prove your volunteering."

**[SCREEN: Slide 3 — what it does]**

> "Inspired by the UAE's national platform, volunteers dot a-e, we built one portal that does all of it — and we built it with a **pure Java backend** and a web frontend. I'll hand over to [Member 2] to walk you through the code."

---

## CHAPTER 2 — Backend classes & inheritance (0:45 – 1:45) · Speaker: [Member 2]

**[SCREEN: Slide 5 — backend class map]**

> "Everything in the backend is Java — around thirty classes, no external libraries. The entry point is the **Server** class: it uses the JDK's built-in HTTP server to serve the website *and* a REST API on one port. The **DataStore** class holds all data. Models like **Opportunity**, **Application**, **Attendance**, **Certificate** and **Station** represent the domain."

**[SCREEN: Code editor — open User.java, then Volunteer.java]**

> "The inheritance requirement sits here: **User is our abstract parent class**, with **Volunteer** and **Organization** as subclasses. Both override two methods — `getRole()` and `toJson()` — that's polymorphism. The same `user.toJson()` call serializes a volunteer's profile or an organization's profile depending on which subclass the object really is."

**[SCREEN: Slide 6 — inheritance diagram]**

> "Volunteers get guardian-consent fields and the `addHours` method; organizations get their approval status and verified badge. The server treats them uniformly as `User`."

---

## CHAPTER 3 — Arrays & counters, no Collections (1:45 – 2:30) · Speaker: [Member 2]

**[SCREEN: Code editor — DataStore.java, scroll to addApplication]**

> "The hackathon forbids the Java Collections framework, so all storage is **plain arrays with a separate integer counter**. Here's the pattern — `Application[] applications` with `int applicationCount`. Adding an element checks whether the array is full, doubles it with a manual copy loop if needed, then does `applications[applicationCount++] = a` — store and bump the counter in one line."

**[SCREEN: Highlight the insertion-sort block in Server.java]**

> "Even sorting is hand-written — an insertion sort for the area list — and Base64, CRC-32 and zlib compression in our QR and PDF generators are all written by hand. The whole project has **zero java dot u-t-i-l imports**."

---

## CHAPTER 4 — Custom exceptions & File I/O (2:30 – 3:15) · Speaker: [Member 2]

**[SCREEN: Code editor — exceptions folder]**

> "We designed **eleven custom exceptions**, one per business rule. For example, `QuotaFullException` when an event is full, `AgeRestrictionException` when the applicant's age is outside the event's range, and `MinorConsentException` protecting under-18 volunteers. Each is thrown exactly where the rule lives and caught in the server's request handler, which converts it into a proper HTTP error the frontend displays."

**[SCREEN: Show data folder in file explorer]**

> "For file I/O, every change is saved to **pipe-delimited text files** in the data folder — volunteers, organizations, opportunities, attendance, certificates — and on startup the server reads them back and rebuilds the arrays. [Member 4] will prove that live in the demo."

---

## CHAPTER 5 — Implementation: rules, AI, connection (3:15 – 4:30) · Speaker: [Member 3]

**[SCREEN: Slide 4 — system diagram]**

> "I'll explain the implementation. **How the frontend connects**: the Java server serves the web pages and the API on the same origin. The browser calls endpoints like slash a-p-i slash opportunities using fetch, attaching a login token in the header. Java makes every decision — the frontend only renders JSON. That's the connection the report requires."

**[SCREEN: Code editor — applyFlow in Server.java]**

> "Key business rules live in `applyFlow`: age checked, guardian consent checked, duplicates rejected, and the quota model from volunteers dot a-e — required slots fill first, then a standby list; when someone withdraws, the earliest standby volunteer is **automatically promoted**. QR attendance records check-in and check-out, and hours are computed as elapsed time, clamped between half an hour and twice the event's minimum."

**[SCREEN: Code editor — MatchEngine.java]**

> "Our **AI feature** is the Intelligent Matching Assistant. It scores every open opportunity against the volunteer's profile — interests, skills, home-area distance, language, remaining capacity and accessibility — then ranks them and *explains* why each one fits, in natural language. It's fully rule-based, in pure Java, using only plain arrays."

---

## CHAPTER 6 — Live demonstration (4:30 – 5:45) · Speaker: [Member 4]

**[SCREEN: Terminal — run the two commands]**

> "Let's run it live. I compile with javac, start the server — one line each — and open localhost colon three thousand."

**[SCREEN: Browser — homepage, then browse with Near me clicked]**

> "This is the homepage with live statistics. Browsing shows real KL organizations — Kechara, PERTIWI, SPCA — with filters and a map. The **Near me** button uses GPS to sort events by distance. Each event shows what to bring, what's provided, and the organizer's WhatsApp — one tap opens a real chat."

**[SCREEN: Event page — transit route section]**

> "The transit assistant finds your nearest rail station and builds the MRT or LRT route, with a Google Maps link."

**[SCREEN: Log in as farid@demo.my → profile with AI matches]**

> "Logging in as Farid — the profile shows his hours, and the **AI recommendations**: sixty-four percent match, 'matches your food security interest, uses your driving skill, near your area'."

**[SCREEN: Apply to an event → QR code appears → org dashboard scan → verify → certificate]**

> "Applying selects him and shows his personal **QR code**. As the organization, I scan it — check-in, check-out — verify the hours, and a **certificate is issued instantly** with a public verification code."

---

## CHAPTER 7 — Results & error handling (5:45 – 6:15) · Speaker: [Member 4]

**[SCREEN: File explorer — data folder with certificates.txt; open it]**

> "Here are the **output files** the program created — certificates dot txt has our new entry. Now I restart the server… and the certificate is still there and still verifiable — **data reloads correctly from the text files**."

**[SCREEN: Browser — try applying as an underage or wrong-age scenario; also double-apply]**

> "Finally, error handling on purpose. Farid is 28 — this event is 12 to 17 only, so applying throws **AgeRestrictionException** — 'age requirement 12 to 17'. Applying twice throws **DuplicateApplicationException**. Every rule we showed in code shows up in the GUI."

---

## CHAPTER 8 — Contributions & closing (6:15 – 6:35) · Speaker: [Member 1]

**[SCREEN: Slide 16 — team & contributions]**

> "To close: [Member 2] built the backend architecture, storage and exceptions; [Member 3] implemented the business rules, AI matching and QR attendance; [Member 4] did the live demo, testing and documentation; and I led the project, built the frontend and put it all together. The full source is on GitHub — thank you for watching."

**[SCREEN: Slide 17 — thank-you slide with logo]**

*(end — hold 2 seconds)*

---

## Timing summary

| Chapter | Content | Time |
|---|---|---|
| 1 | Introduction (all 7 required intro elements) | 0:00–0:45 |
| 2 | Classes & inheritance | 0:45–1:45 |
| 3 | Arrays + counters | 1:45–2:30 |
| 4 | Exceptions + file I/O | 2:30–3:15 |
| 5 | Implementation: rules, AI, connection | 3:15–4:30 |
| 6 | Live demo | 4:30–5:45 |
| 7 | Results + error handling | 5:45–6:15 |
| 8 | Contributions + closing | 6:15–6:35 |

**Demo prep checklist (before recording):**
- [ ] Server running: `java -cp backend/classes klvolunteers.Server` at localhost:3000
- [ ] A volunteer account ready (farid@demo.my / demo1234) with at least one *selected* application
- [ ] Terminal open in the project folder; data folder open in File Explorer
- [ ] Code editor open at: User.java, DataStore.java, MatchEngine.java, applyFlow in Server.java
- [ ] Under-age test opportunity ready for the error-handling scene (sign up a minor without guardian consent, or find an event whose age range excludes the demo user)
- [ ] Do one full rehearsal with a timer
