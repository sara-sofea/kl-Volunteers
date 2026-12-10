package klvolunteers;

/**
 * AI FEATURE — Intelligent Opportunity Matching Assistant (Track 7: Community
 * & Social Impact).
 *
 * A rule-based scoring engine (fully in Java, no external services): it ranks
 * every open opportunity against the volunteer's profile — interests,
 * skills, preferred area, languages, age eligibility and remaining capacity —
 * and generates a natural-language explanation of WHY each event matches,
 * plus a recommended search keyword when nothing matches well.
 *
 * Example:
 *   Input : volunteer "Farid Idris" (skills: driving, logistics;
 *           interests: community, food; area: Chow Kit; languages: bm,en)
 *   Output: match 1 — "Food Delivery Run" (score 87) — "matches your food
 *           security interest, uses your driving skill, 2 km from your area,
 *           slots available, and you meet the age requirement."
 */
public class MatchEngine {

    /** One scored recommendation with its explanation. */
    public static class Recommendation {
        public final Opportunity opportunity;
        public final int score;             // 0..100
        public final String reason;         // natural-language explanation
        Recommendation(Opportunity o, int score, String reason) {
            this.opportunity = o; this.score = score; this.reason = reason;
        }
    }

    // scoring weights (sum of maxima ≥ 100)
    private static final int W_INTEREST = 35;
    private static final int W_SKILL    = 25;
    private static final int W_AREA     = 15;
    private static final int W_LANGUAGE = 10;
    private static final int W_CAPACITY = 10;
    private static final int W_ACCESS   = 5;

    /**
     * Rank all open opportunities for one volunteer and explain each pick.
     * Returns a plain array + count (no collections), best score first.
     */
    public static Recommendation[] recommend(DataStore store, Volunteer v, int maxResults) {
        Opportunity[] opps = store.getOpportunities();
        int n = store.getOpportunityCount();
        int volunteerAge = User.ageFromDob(v.getDob());

        Recommendation[] all = new Recommendation[n];
        int count = 0;
        String[] interests = splitKeywords(v.getInterests());
        String[] skills = splitKeywords(v.getSkills());
        String[] languages = splitKeywords(v.getLanguages());

        for (int i = 0; i < n; i++) {
            Opportunity o = opps[i];
            if ("closed".equals(o.status)) continue;
            // age-ineligible events are excluded outright
            if (volunteerAge < o.minAge || volunteerAge > o.maxAge) continue;

            int score = 0;
            StringBuilder why = new StringBuilder();

            // 1. interest overlap (0..35)
            int interestHits = countHits(interests, o.category);
            if (interestHits > 0) {
                int pts = Math.min(W_INTEREST, W_INTEREST / 2 + interestHits * 10);
                score += pts;
                why.append("matches your ").append(categoryLabel(o.category))
                   .append(" interest");
            }

            // 2. skill overlap (0..25)
            int skillHits = countHits(skills, o.skills);
            if (skillHits > 0) {
                int pts = Math.min(W_SKILL, 12 + skillHits * 8);
                score += pts;
                if (why.length() > 0) why.append("; ");
                why.append("uses your ").append(firstHit(skills, o.skills)).append(" skill");
            }

            // 3. same / nearby area (0..15)
            if (v.getArea() != null && v.getArea().equalsIgnoreCase(o.area)) {
                score += W_AREA;
                if (why.length() > 0) why.append("; ");
                why.append("in your home area (").append(o.area).append(")");
            } else if (v.getArea() != null && kmBetween(store, v.getArea(), o.area) < 6.0) {
                score += W_AREA / 2;
                if (why.length() > 0) why.append("; ");
                why.append("near your area (").append(o.area).append(")");
            }

            // 4. language fit (0..10)
            if (hasHit(languages, "en") && ("en".equals(o.languageReq) || "bilingual".equals(o.languageReq))
                    || hasHit(languages, "bm") && ("bm".equals(o.languageReq) || "bilingual".equals(o.languageReq))) {
                score += W_LANGUAGE;
            }

            // 5. remaining capacity (0..10) — more open slots = better chance of being selected
            int slotsLeft = o.volunteersRequired - o.volunteersFilled;
            if (slotsLeft > 3) score += W_CAPACITY;
            else if (slotsLeft > 0) score += W_CAPACITY / 2;
            else if (o.backupFilled < o.backupRequired) score += W_CAPACITY / 4;

            // 6. accessibility fit (0..5)
            String access = v.getAccessibilityNeeds() == null ? "" : v.getAccessibilityNeeds().toLowerCase();
            if (access.contains("wheelchair")) {
                if (o.wheelchairAccessible) { score += W_ACCESS; why.append("; wheelchair accessible"); }
                else score -= 10;   // strong penalty: unsuitable event
            }

            if (why.length() == 0) why.append("open to all volunteers and you meet the age requirement");
            else why.append("; and you meet the age requirement");

            all[count++] = new Recommendation(o, Math.max(0, Math.min(100, score)), why.toString());
        }

        // selection sort: best score first (plain array, no collections)
        for (int i = 0; i < count - 1; i++) {
            int best = i;
            for (int j = i + 1; j < count; j++)
                if (all[j].score > all[best].score) best = j;
            if (best != i) { Recommendation tmp = all[i]; all[i] = all[best]; all[best] = tmp; }
        }

        int limit = Math.min(maxResults, count);
        Recommendation[] out = new Recommendation[limit];
        for (int i = 0; i < limit; i++) out[i] = all[i];
        return out;
    }

    /** Suggest a better search keyword when the volunteer has no strong matches. */
    public static String suggestKeyword(Volunteer v) {
        String[] interests = splitKeywords(v.getInterests());
        if (interests.length > 0) return interests[0];
        String[] skills = splitKeywords(v.getSkills());
        if (skills.length > 0) return skills[0];
        return "";
    }

    // ---- small helpers, all plain arrays ----

    private static String[] splitKeywords(String s) {
        if (s == null || s.trim().isEmpty()) return new String[0];
        String cleaned = s.replace(',', ' ').trim();
        int words = 1;
        for (int i = 0; i < cleaned.length(); i++) if (cleaned.charAt(i) == ' ' && cleaned.charAt(i + 1 < cleaned.length() ? i + 1 : i) != ' ') words++;
        String[] out = new String[words];
        int idx = 0, start = 0;
        for (int i = 0; i < cleaned.length(); i++) {
            if (cleaned.charAt(i) == ' ') {
                if (i > start) out[idx++] = cleaned.substring(start, i);
                start = i + 1;
            }
        }
        if (start < cleaned.length()) out[idx++] = cleaned.substring(start);
        String[] exact = new String[idx];
        for (int i = 0; i < idx; i++) exact[i] = out[i];
        return exact;
    }

    private static boolean containsWord(String haystack, String needle) {
        if (haystack == null || needle == null || needle.isEmpty()) return false;
        return haystack.toLowerCase().contains(needle.toLowerCase());
    }

    private static int countHits(String[] keywords, String haystack) {
        int hits = 0;
        for (int i = 0; i < keywords.length; i++) if (containsWord(haystack, keywords[i])) hits++;
        return hits;
    }

    private static boolean hasHit(String[] keywords, String needle) {
        for (int i = 0; i < keywords.length; i++) if (keywords[i].equalsIgnoreCase(needle)) return true;
        return false;
    }

    private static String firstHit(String[] keywords, String haystack) {
        for (int i = 0; i < keywords.length; i++) if (containsWord(haystack, keywords[i])) return keywords[i];
        return "";
    }

    private static String categoryLabel(String category) {
        if ("food".equals(category)) return "food security";
        return category;
    }

    /** Rough distance between two named areas using their opportunities' coordinates. */
    private static double kmBetween(DataStore store, String areaA, String areaB) {
        double[] a = areaCoords(store, areaA);
        double[] b = areaCoords(store, areaB);
        if (a == null || b == null) return 999;
        double R = 6371;
        double dLat = (b[0] - a[0]) * Math.PI / 180, dLng = (b[1] - a[1]) * Math.PI / 180;
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(a[0] * Math.PI / 180) * Math.cos(b[0] * Math.PI / 180)
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
    }

    private static double[] areaCoords(DataStore store, String area) {
        Opportunity[] opps = store.getOpportunities();
        for (int i = 0; i < store.getOpportunityCount(); i++) {
            if (opps[i].area.equalsIgnoreCase(area)) return new double[]{ opps[i].lat, opps[i].lng };
        }
        return null;
    }
}
