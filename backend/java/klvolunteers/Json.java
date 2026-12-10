package klvolunteers;

/** Minimal JSON helpers — hand-built, no external libraries, no collections. */
public class Json {
    public static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String nullOrStr(String s) {
        return s == null ? "null" : "\"" + esc(s) + "\"";
    }

    /** Extract a string field from a flat JSON object body. Returns null if absent. */
    public static String field(String json, String name) {
        if (json == null) return null;
        String needle = "\"" + name + "\"";
        int i = json.indexOf(needle);
        if (i < 0) return null;
        int colon = json.indexOf(':', i + needle.length());
        if (colon < 0) return null;
        int j = colon + 1;
        while (j < json.length() && Character.isWhitespace(json.charAt(j))) j++;
        if (j >= json.length()) return null;
        char c = json.charAt(j);
        if (c == '"') {
            StringBuilder sb = new StringBuilder();
            j++;
            while (j < json.length()) {
                char ch = json.charAt(j);
                if (ch == '\\' && j + 1 < json.length()) {
                    char nx = json.charAt(j + 1);
                    if (nx == 'n') sb.append('\n');
                    else if (nx == 't') sb.append('\t');
                    else sb.append(nx);
                    j += 2;
                } else if (ch == '"') { break; }
                else { sb.append(ch); j++; }
            }
            return sb.toString();
        }
        int k = j;
        while (k < json.length() && ",}] \n\r\t".indexOf(json.charAt(k)) < 0) k++;
        String raw = json.substring(j, k);
        if ("null".equals(raw) || "false".equals(raw) || "true".equals(raw)) return raw;
        return raw;
    }

    /** Extract a boolean field (checkbox-style body: true/false string or boolean). */
    public static boolean boolField(String json, String name) {
        String v = field(json, name);
        if (v == null) return false;
        return "true".equals(v) || "1".equals(v) || "on".equals(v) || "\"true\"".equals(v);
    }

    public static int intField(String json, String name, int fallback) {
        String v = field(json, name);
        if (v == null) return fallback;
        try { return (int) Double.parseDouble(v.trim()); }
        catch (NumberFormatException e) { return fallback; }
    }

    public static double doubleField(String json, String name, double fallback) {
        String v = field(json, name);
        if (v == null) return fallback;
        try { return Double.parseDouble(v.trim()); }
        catch (NumberFormatException e) { return fallback; }
    }
}
