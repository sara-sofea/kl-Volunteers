package klvolunteers;

/**
 * Demo data seeding: real KL organizations and realistic opportunities with
 * full logistics (WhatsApp contacts, group links, signup forms, what to
 * bring / what is provided). Data is written through DataStore to text files.
 *
 * All phone numbers use the +60 12-3xx format reserved for examples; form
 * and group links point to placeholder hosts so nothing contacts real
 * organizations.
 */
public class Seed {

    static void run(DataStore store) {
        String now = java.time.Instant.now().toString();

        // ---------- rail stations ----------
        String[][] stations = {
            {"Imbi Monorail", "Monorail"},
            {"Bukit Bintang MRT", "MRT Kajang Line, Monorail"},
            {"Medan Tuanku Monorail", "Monorail"},
            {"Bandaraya LRT", "LRT Ampang, LRT Sri Petaling"},
            {"Chow Kit Monorail", "Monorail"},
            {"Chan Sow Lin LRT", "LRT Ampang, LRT Sri Petaling"},
            {"Cempaka LRT", "LRT Ampang"},
            {"Ampang LRT", "LRT Ampang"},
            {"Lembah Subang LRT", "LRT Kelana Jaya"},
            {"Bangsar LRT", "LRT Kelana Jaya"},
            {"Abdullah Hukum LRT", "LRT Kelana Jaya, KTM"},
            {"Mid Valley KTM", "KTM"},
            {"Titiwangsa LRT/MRT", "LRT Ampang, LRT Sri Petaling, Monorail, MRT Putrajaya"},
            {"Sentul KTM", "KTM"},
            {"Pudu LRT", "LRT Sri Petaling"},
            {"Pasar Seni LRT", "LRT Kelana Jaya, MRT Kajang, KTM, Monorail"},
            {"KL Sentral", "LRT Kelana Jaya, MRT Kajang, KTM, ERL, Monorail"},
            {"Wangsa Maju LRT", "LRT Kelana Jaya"},
        };
        double[][] coords = {
            {3.1426, 101.7040}, {3.1450, 101.7080}, {3.1560, 101.6970}, {3.1610, 101.6940},
            {3.1620, 101.6990}, {3.1290, 101.7170}, {3.1530, 101.7560}, {3.1490, 101.7600},
            {3.1090, 101.5890}, {3.1290, 101.6780}, {3.1170, 101.6720}, {3.1180, 101.6790},
            {3.1700, 101.7110}, {3.1680, 101.6880}, {3.1430, 101.7150}, {3.1350, 101.6950},
            {3.1340, 101.6870}, {3.1840, 101.7340},
        };
        for (int i = 0; i < stations.length; i++) {
            store.addStation(new Station(i + 1, stations[i][0], stations[i][1], coords[i][0], coords[i][1]));
        }

        // ---------- organizations (demo contacts) ----------
        String[][] orgs = {
            // name_en, name_bm, type, category, desc_en, website, emoji, license, email, contact, phone
            {"Kechara Soup Kitchen", "Dapur Bantuan Kechara", "NGO", "food",
             "Founded 2008, serving the homeless and urban poor of KL. Over 2,500 registered B40 families receive monthly groceries; 580,000+ kg of surplus food rescued in 2024.",
             "https://www.kecharasoupkitchen.com", "🍲", "ROS-2008-KSK", "kechara@demo.my", "Sharon Chong", "+60 12-330 1001"},
            {"PERTIWI Soup Kitchen", "Dapur Soup PERTIWI", "NGO", "food",
             "In partnership with DBKL, serves ~18,000 halal meals monthly to the homeless and urban poor regardless of race or religion. Also runs Sunday mobile health clinics.",
             "https://pertiwi.org.my", "🥘", "ROS-PERTIWI", "pertiwi@demo.my", "Dato' Sofia", "+60 12-330 1002"},
            {"The Lost Food Project", "Projek Makanan Hilang", "NGO", "food",
             "Malaysia's leading food rescue organisation. Collects in-date surplus food from supermarkets, wholesalers and hotels, redistributes to charities and B40 communities.",
             "https://www.thelostfoodproject.org", "🥕", "TLS-TLFP", "tlfp@demo.my", "Gayathri Liew", "+60 12-330 1003"},
            {"Yayasan Food Bank Malaysia", "Yayasan Food Bank Malaysia", "Foundation", "food",
             "Charitable foundation (Trust Deed 2018) rescuing surplus from manufacturers and hypermarkets for B40 families, welfare homes and PPRT communities.",
             "https://yfbm.org", "📦", "YFB-2018-22", "yfbm@demo.my", "Info YFBM", "+60 12-330 1004"},
            {"Befrienders KL", "Befrienders KL", "NGO", "health",
             "Since 1970, providing free 24-hour confidential emotional support. Part of Befrienders Worldwide (349 centres, 32 countries). Volunteer training programme runs ~8 months.",
             "https://befrienders.org.my", "💚", "ROS-BFKL", "befrienders@demo.my", "Admin", "+60 12-330 1005"},
            {"SPCA Selangor", "SPCA Selangor", "NGO", "animals",
             "Est. 1958. 86,000+ animals rehomed; 100,000+ dogs and cats neutered in Klang Valley since 2003. Runs the ERA Centre animal shelter in Ampang.",
             "https://www.spca.org.my", "🐕", "SPCA-1958", "spca@demo.my", "Volunteer Desk", "+60 12-330 1006"},
            {"PAWS Animal Welfare Society", "PAWS Animal Welfare Society", "NGO", "animals",
             "Est. 1987 animal shelter for abandoned and stray dogs, cats and other animals in Ara Damansara — directly on the Kelana Jaya LRT line.",
             "https://www.paws.org.my", "🐈", "PAWS-1987", "paws@demo.my", "Shelter Office", "+60 12-330 1007"},
            {"Free Tree Society", "Free Tree Society", "NGO", "environment",
             "Est. 2012, sprouting and giving away free seedlings to improve the Malaysian city greenscape. Bangsar and Taman Tugu nurseries plus the Pulai Trail urban forest restoration.",
             "https://www.freetreesociety.org", "🌱", "FTS-2012", "fts@demo.my", "Bita Jagdish", "+60 12-330 1008"},
            {"Malaysian Nature Society", "Persatuan Alam Sekitar Malaysia", "NGO", "environment",
             "Malaysia's oldest conservation NGO (est. 1940, Merdeka Award winner). Birdwatching, botanical, caving and citizen-science programmes from its Bukit Persekutuan headquarters.",
             "https://mns.my", "🦅", "MNS-1940", "mns@demo.my", "Membership Desk", "+60 12-330 1009"},
            {"Dignity for Children Foundation", "Yayasan Dignity untuk Kanak-kanak", "Foundation", "education",
             "Est. 1998, transformative education for 2,000+ urban poor, refugee and Orang Asli children aged 2–19 in Sentul. Transformational enterprises: eat X dignity, cut X dignity.",
             "https://dignityforchildren.org", "📚", "DIGN-1998", "dignity@demo.my", "Volunteer Coordinator", "+60 12-330 1010"},
            {"Pusat Darah Negara", "Pusat Darah Negara", "Government", "health",
             "The national blood service of Malaysia on Jalan Tun Razak. Ministry of Health target: 5% of Malaysians as regular blood donors. Donors 18–60, min 45kg.",
             "https://pdn.gov.my", "🩸", "MOH-PDN", "pdn@demo.my", "Campaign Unit", "+60 12-330 1011"},
            {"Alliance of River Three (ART!)", "Perikatan Sungai Tiga (ART!)", "Community Group", "environment",
             "Founded 2018, conserving the Klang River through the River CPR Programme and GREduAction weekend clean-ups at Mid Valley River Three (MVR3) and Taman Melawati.",
             "https://riverthree.org", "🌊", "ART-2018", "art@demo.my", "Syuen Toh", "+60 12-330 1012"},
        };
        for (int i = 0; i < orgs.length; i++) {
            String[] o = orgs[i];
            store.addOrganization(new Organization(
                i + 1, o[8], "demo1234", now,
                o[0], o[1], o[2], o[3], o[4], o[4], o[5], o[6], o[7], "approved", o[9], o[10], true));
        }

        // ---------- demo volunteers ----------
        String[][] vols = {
            // email, name, dob, minor, guardian, guardianPhone, area, languages, skills, interests, accessibility
            {"aminah@demo.my", "Aminah Yusof", "2008-05-14", "1", "Uncle Rahim", "+60 12-333 4455", "Bangsar", "bm,en", "packing, teamwork", "environment, food", ""},
            {"farid@demo.my", "Farid Idris", "1998-11-02", "0", "", "", "Chow Kit", "bm,en", "driving, logistics", "community, food", ""},
            {"teacher@demo.my", "Mei Ling Tan", "1990-03-25", "0", "", "", "Sentul", "en,bm", "teaching, crafts", "education, community", "wheelchair user"},
        };
        for (int i = 0; i < vols.length; i++) {
            String[] v = vols[i];
            store.addVolunteer(new Volunteer(
                i + 1, v[0], "demo1234", now, v[1], v[2], "1".equals(v[3]),
                v[3].equals("1") ? v[4] : null, v[3].equals("1") ? v[5] : null, "1".equals(v[3]),
                "+60 12-555 000" + (i + 1), v[6], v[7], v[8], v[9], v[10], 0));
        }

        // ---------- opportunities with full logistics ----------
        // orgId(1-based), title, cat, area, address, lat, lng, station,
        // start, end, times, req/fill, backup/fill, ages, flags, hours, skills,
        // coordName, coordPhone, coordWA (digits), groupLink, formLink,
        // whatToBring, whatsProvided, cert, food, transport
        Object[][] opps = {
            {1, "Street Distribution — Saturday Night Routes", "food", "Imbi",
             "17 Jalan Barat, Off Jalan Imbi, 55100 KL", 3.1426, 101.7042, "Imbi Monorail",
             "2026-12-12", "2026-12-12", "19:15", "22:30", 20, 14, 5, 1, 18, 99, "any", 3,
             false, false, false, "teamwork, driving",
             "Sharon Chong", "+60 12-330 1001", "60123301001",
             "https://chat.example-demo.my/kechara-street", "https://forms.example-demo.my/kechara-street-signup",
             "Refillable water bottle, covered shoes, light rain jacket. Long pants recommended.",
             "Safety vest, route briefing, halal dinner pack after shift, drinking water.",
             true, true, false},

            {1, "Static Distribution — Weekday Lunch Service", "food", "Imbi",
             "Kechara Food Bank Hub, Jalan Barat, 55100 KL", 3.1426, 101.7042, "Imbi Monorail",
             "2026-12-09", "2026-12-11", "10:30", "13:00", 8, 3, 2, 0, 12, 99, "any", 2.5,
             true, true, false, "serving, packing",
             "Sharon Chong", "+60 12-330 1001", "60123301001",
             "https://chat.example-demo.my/kechara-static", "https://forms.example-demo.my/kechara-static-signup",
             "Cap/hijab for food handling, covered shoes, your own tupperware for lunch.",
             "Hair nets, gloves, halal lunch, 2.5 volunteer-hour certificate.",
             true, true, false},

            {2, "Weekday Lunch Packing — Chow Kit Community Centre", "food", "Chow Kit",
             "Pusat Pembelajaran Komuniti Chow Kit, KL", 3.1620, 101.6990, "Chow Kit Monorail",
             "2026-12-08", "2026-12-10", "10:30", "13:00", 6, 2, 2, 0, 12, 99, "any", 2.5,
             true, true, false, "kitchen prep",
             "Dato' Sofia", "+60 12-330 1002", "60123301002",
             "https://chat.example-demo.my/pertiwi-chowkit", "https://forms.example-demo.my/pertiwi-chowkit-signup",
             "Covered shoes, tie long hair, bring own apron if you have one.",
             "Disposable aprons and gloves, halal lunch box, prayer room available.",
             true, true, false},

            {2, "Sunday Dinner Service — Medan Tuanku", "food", "Medan Tuanku",
             "Pusat Khidmat Gelandangan Medan Tuanku, KL", 3.1560, 101.6972, "Medan Tuanku Monorail",
             "2026-12-13", "2026-12-13", "16:30", "19:30", 6, 4, 2, 0, 12, 99, "any", 3,
             true, true, false, "packing, serving",
             "Dato' Sofia", "+60 12-330 1002", "60123301002",
             "https://chat.example-demo.my/pertiwi-medan", "https://forms.example-demo.my/pertiwi-medan-signup",
             "Cap/hijab, covered shoes, water bottle. Arrive 15 min early for briefing.",
             "Dinner pack, gloves, briefing, certificate of participation.",
             true, true, false},

            {3, "Warehouse Sorting Session — Chan Sow Lin", "food", "Chan Sow Lin",
             "Pusat Bekalan POS Malaysia, Jalan Chan Sow Lin, 55200 KL", 3.1290, 101.7170, "Chan Sow Lin LRT",
             "2026-12-08", "2026-12-08", "09:00", "12:00", 12, 5, 4, 1, 12, 99, "any", 3,
             true, true, false, "sorting, packing",
             "Gayathri Liew", "+60 12-330 1003", "60123301003",
             "https://chat.example-demo.my/tlfp-sorting", "https://forms.example-demo.my/tlfp-sorting-signup",
             "Closed-toe shoes (mandatory in warehouse), comfortable clothes that can get dusty.",
             "Gloves, trolleys, refreshments, CEFR-certified hours letter on request.",
             true, true, false},

            {3, "Food Delivery Run — Klang Valley Charities", "food", "Chan Sow Lin",
             "From TLFP warehouse to charity homes across KL", 3.1290, 101.7170, "Chan Sow Lin LRT",
             "2026-12-11", "2026-12-11", "10:00", "15:00", 5, 2, 2, 0, 18, 99, "any", 5,
             false, false, false, "driving",
             "Gayathri Liew", "+60 12-330 1003", "60123301003",
             "https://chat.example-demo.my/tlfp-delivery", "https://forms.example-demo.my/tlfp-delivery-signup",
             "Own transport with valid license (state it in the form), smartphone for delivery app, water bottle.",
             "Route list, fuel reimbursement on presentation of receipts, lunch allowance.",
             true, true, true},

            {4, "Food Box Packing for B40 Families", "food", "Sentul",
             "YFBM Klang Valley distribution point, Sentul", 3.1650, 101.6900, "Sentul KTM",
             "2026-12-09", "2026-12-09", "09:30", "13:00", 15, 6, 5, 2, 12, 99, "any", 3.5,
             true, true, false, "packing, teamwork",
             "Info YFBM", "+60 12-330 1004", "60123301004",
             "https://chat.example-demo.my/yfbm-packing", "https://forms.example-demo.my/yfbm-packing-signup",
             "Covered shoes, long pants, reusbottle. Lockers available for bags.",
             "Gloves, face masks, halal lunch, prayer breaks, certificate.",
             true, true, false},

            {5, "Volunteer Preview Session — Learn About Helpline Work", "health", "Petaling Jaya (Greater KL)",
             "Befrienders KL Centre, 95 Jalan Templer, PJ", 3.1080, 101.6380, "KL Sentral",
             "2026-12-12", "2026-12-12", "10:00", "11:30", 25, 8, 10, 3, 21, 99, "any", 1.5,
             true, false, true, "listening",
             "Admin", "+60 12-330 1005", "60123301005",
             "https://chat.example-demo.my/befrienders-preview", "https://forms.example-demo.my/befrienders-preview-signup",
             "Notebook and pen. This is a preview session — full training enrolment discussed on the day.",
             "Info pack, tea and coffee, Q&A with senior volunteers.",
             false, false, false},

            {6, "Shelter Day — Dog Walking & Socialisation", "animals", "Ampang",
             "ERA Centre, Jalan Kerja Ayer Lama, Ampang Jaya 68000", 3.1530, 101.7560, "Cempaka LRT",
             "2026-12-12", "2026-12-12", "10:00", "13:00", 10, 7, 3, 1, 12, 99, "any", 3,
             true, true, false, "animal handling",
             "Volunteer Desk", "+60 12-330 1006", "60123301006",
             "https://chat.example-demo.my/spca-dogwalk", "https://forms.example-demo.my/spca-dogwalk-signup",
             "Long pants, closed shoes, clothes that can get dirty/muddy, own water bottle.",
             "Handler orientation, dog treats, gloves, washing station, light refreshments.",
             true, true, false},

            {7, "Weekend Dog Walking Shift — Ara Damansara", "animals", "Ara Damansara",
             "PAWS Shelter, Lot 93316, Jalan PJU 1A/20, Ara Damansara", 3.1090, 101.5890, "Lembah Subang LRT",
             "2026-12-13", "2026-12-13", "10:00", "12:00", 10, 6, 3, 1, 12, 15, "any", 2,
             true, true, false, "animal handling",
             "Shelter Office", "+60 12-330 1007", "60123301007",
             "https://chat.example-demo.my/paws-dogwalk", "https://forms.example-demo.my/paws-dogwalk-signup",
             "Own leash if you have one (loaners available), sun hat, mosquito repellent.",
             "Leash loan, orientation, water refill station, certificate of hours.",
             true, false, false},

            {8, "Environmental Stewardship Workshop — Bangsar Nursery", "environment", "Bangsar",
             "Lot 35813 Jalan Limau Purut, Bangsar", 3.1290, 101.6780, "Bangsar LRT",
             "2026-12-08", "2026-12-08", "09:30", "12:00", 20, 12, 5, 2, 12, 99, "any", 2.5,
             false, true, false, "gardening",
             "Bita Jagdish", "+60 12-330 1008", "60123301008",
             "https://chat.example-demo.my/fts-workshop", "https://forms.example-demo.my/fts-workshop-signup",
             "Hat, sunscreen, gardening gloves if you have them, water bottle, clothes that can get soil-stained.",
             "All tools, seedlings to take home, gloves (loan), herbal tea break.",
             true, true, false},

            {9, "Bird Group Sunday Morning Walk — Bukit Persekutuan", "environment", "Bukit Persekutuan",
             "MNS HQ, JKR 641, Jalan Kelantan, Federal Hill, 50480 KL", 3.1280, 101.6810, "KL Sentral",
             "2026-12-13", "2026-12-13", "07:30", "10:30", 15, 5, 5, 1, 12, 99, "any", 3,
             false, true, false, "birdwatching",
             "Bird Group Leader", "+60 12-330 1009", "60123301009",
             "https://chat.example-demo.my/mns-birdwalk", "https://forms.example-demo.my/mns-birdwalk-signup",
             "Binoculars if you have them (shared scopes provided), mosquito repellent, walking shoes, light rain jacket.",
             "Shared binoculars and scope, species checklist, guide, certificate of participation.",
             true, false, false},

            {10, "Saturday Skills Class — Teach a Craft", "education", "Sentul",
             "Dignity campus, 5-G Jalan 15/48A, Sentul Raya, 51000 KL", 3.1680, 101.6880, "Sentul KTM",
             "2026-12-12", "2026-12-12", "13:00", "15:00", 6, 2, 2, 0, 20, 99, "any", 2,
             true, false, false, "teaching, crafts",
             "Volunteer Coordinator", "+60 12-330 1010", "60123301010",
             "https://chat.example-demo.my/dignity-skills", "https://forms.example-demo.my/dignity-skills-signup",
             "Materials for your craft (paper, beads, etc. — small budget reimbursable), lesson plan ideas.",
             "Classroom, whiteboard, students aged 12–16, teaching assistant support, certificate.",
             true, false, false},

            {11, "Blood Donation Drive — Mid Valley Megamall", "health", "Mid Valley",
             "Centre Court, Mid Valley Megamall, KL", 3.1180, 101.6790, "Abdullah Hukum LRT",
             "2026-12-12", "2026-12-12", "10:00", "16:00", 30, 11, 10, 4, 16, 60, "any", 3,
             true, true, false, "donor registration, marshalling",
             "Campaign Unit", "+60 12-330 1011", "60123301011",
             "https://chat.example-demo.my/pdn-midvalley", "https://forms.example-demo.my/pdn-midvalley-signup",
             "Donors: eat a proper meal before, bring IC. Marshals: comfortable shoes for standing.",
             "Donor refreshments, volunteer T-shirt, parking validation, appreciation certificate.",
             true, true, true},

            {11, "Whole Blood Donation — Pusat Darah Negara HQ", "health", "Titiwangsa",
             "Pusat Darah Negara, Jalan Tun Razak, 50400 KL", 3.1730, 101.7120, "Titiwangsa LRT/MRT",
             "2026-12-08", "2026-12-31", "08:30", "16:00", 40, 18, 15, 5, 18, 60, "any", 1,
             true, true, false, "donation",
             "Campaign Unit", "+60 12-330 1011", "60123301011",
             "https://chat.example-demo.my/pdn-hq", "https://forms.example-demo.my/pdn-hq-signup",
             "IC/passport, eat before donating, drink water, 45kg+ and 18–60 years old.",
             "Post-donation snacks, juice, rest area, donor certificate and blood donor card.",
             true, true, false},

            {12, "Sunday River Clean-Up — Mid Valley River 3 (MVR3)", "environment", "Mid Valley",
             "MVR3 site, near Abdullah Hukum, Klang River bank", 3.1170, 101.6720, "Abdullah Hukum LRT",
             "2026-12-13", "2026-12-13", "08:30", "11:30", 20, 12, 5, 2, 12, 99, "any", 3,
             false, true, false, "outdoor, teamwork",
             "Syuen Toh", "+60 12-330 1012", "60123301012",
             "https://chat.example-demo.my/art-river", "https://forms.example-demo.my/art-river-signup",
             "Old clothes and shoes that can get muddy, change of clothes, towel, sunblock, water bottle.",
             "Gloves, tongs, trash bags, drinking water, light lunch after the clean-up, certificate.",
             true, true, false},
        };

        String[] descEn = {
            "Join a real KL food security programme. You will help sort, pack or distribute meals to the homeless and B40 communities. Training and briefing provided on-site.",
            "Hands-on conservation work in the heart of KL. Help restore urban green spaces, clean the Klang River, or care for native seedlings. All tools provided.",
            "Support transformative education for urban poor and refugee children. Assist teachers, run skills classes, or tutor young learners in reading and counting.",
            "Support public health programmes — blood donation drives and community clinics. Duties include donor registration, marshalling and translation.",
            "Care for rescued shelter animals: dog walking, cat socialisation, grooming and kennel upkeep. Great for animal lovers; wear clothes you don't mind getting dirty.",
            "Direct community service with KL's vulnerable communities. Assist with ration distribution, community events and outreach. Malay language skills are a plus.",
        };

        int oppId = 1;
        for (int i = 0; i < opps.length; i++) {
            Object[] o = opps[i];
            String category = (String) o[1 + 1];
            String area = (String) o[3];
            int catIdx = categoryIndex(category);
            String titleEn = (String) o[1];

            // data row layout (34 fields):
            // 0 orgId, 1 title, 2 cat, 3 area, 4 address, 5 lat, 6 lng, 7 station,
            // 8 start, 9 end, 10 st, 11 et, 12 req, 13 fill, 14 bkreq, 15 bkfill,
            // 16 minAge, 17 maxAge, 18 gender, 19 hours, 20 wc, 21 fam, 22 virt, 23 skills,
            // 24 coordName, 25 coordPhone, 26 coordWA, 27 groupLink, 28 formLink,
            // 29 whatToBring, 30 whatsProvided, 31 cert, 32 food, 33 transport
            store.addOpportunity(new Opportunity(
                oppId, (Integer) o[0],
                titleEn, bmTitle(titleEn),
                descEn[catIdx], descEn[catIdx],
                category, area, (String) o[4],
                ((Number) o[5]).doubleValue(), ((Number) o[6]).doubleValue(), (String) o[7],
                (String) o[8], (String) o[9], (String) o[10], (String) o[11],
                (Integer) o[12], (Integer) o[13], (Integer) o[14], (Integer) o[15],
                (Integer) o[16], (Integer) o[17],
                (String) o[18], "any",
                (Boolean) o[20], (Boolean) o[21], (Boolean) o[22],
                ((Number) o[19]).doubleValue(), (String) o[23],
                (String) o[24], (String) o[25], (String) o[26],
                (String) o[27], (String) o[28],
                (String) o[29], (String) o[30],
                (Boolean) o[31], (Boolean) o[32], (Boolean) o[33],
                "open"));
            oppId++;
        }

        // ---------- pre-made demo application so profile isn't empty ----------
        store.addApplication(new Application(1, 5, 2, "selected", now, now));

        store.saveAll();
        System.out.println("Seeded " + orgs.length + " organizations, " + opps.length
                + " opportunities, " + stations.length + " stations, " + vols.length + " demo volunteers.");
        System.out.println("Demo logins (password: demo1234):");
        System.out.println("  Volunteers: aminah@demo.my (minor) | farid@demo.my | teacher@demo.my (wheelchair user)");
        System.out.println("  Organizations: kechara@demo.my, pertiwi@demo.my, spca@demo.my, …");
    }

    private static int categoryIndex(String cat) {
        switch (cat) {
            case "food": return 0;
            case "environment": return 1;
            case "education": return 2;
            case "health": return 3;
            case "animals": return 4;
            default: return 5;
        }
    }

    /** Simple BM title adaptation for the demo (same meaning keywords). */
    private static String bmTitle(String en) {
        return en
            .replace("Street Distribution", "Pengagihan Jalanan")
            .replace("Static Distribution", "Pengagihan Statik")
            .replace("Weekday Lunch Packing", "Pembungkusan Makan Tengah Hari")
            .replace("Sunday Dinner Service", "Perkhidmatan Makan Malam Ahad")
            .replace("Warehouse Sorting Session", "Sesi Isihan Gudang")
            .replace("Food Delivery Run", "Penghantaran Makanan")
            .replace("Food Box Packing", "Pembungkusan Kotak Makanan")
            .replace("Volunteer Preview Session", "Sesi Pratonton Sukarelawan")
            .replace("Shelter Day", "Hari Shelter")
            .replace("Weekend Dog Walking Shift", "Syif Jalan Anjing Hujung Minggu")
            .replace("Environmental Stewardship Workshop", "Bengkel Penjagaan Alam Sekitar")
            .replace("Bird Group Sunday Morning Walk", "Jalan Pagi Kumpulan Burung")
            .replace("Saturday Skills Class", "Kelas Kemahiran Sabtu")
            .replace("Blood Donation Drive", "Kempen Pendermaan Darah")
            .replace("Whole Blood Donation", "Pendermaan Darah")
            .replace("Sunday River Clean-Up", "Gotong-Royong Sungai Ahad");
    }
}
