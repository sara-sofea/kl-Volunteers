package klvolunteers;

import java.io.ByteArrayOutputStream;

/**
 * Generates the certificate PDF entirely in Java — a hand-built PDF document
 * using the standard Type1 fonts (Helvetica), so no font embedding or
 * external libraries are needed. Landscape A4 (842 x 595 pt).
 */
public class CertificatePdf {

    // approximate average glyph width factor for Helvetica (for centering)
    private static final double AVG_W = 0.5;

    public static byte[] build(DataStore store, Certificate cert) {
        Volunteer v = store.findVolunteerById(cert.volunteerId);
        Opportunity o = store.findOpportunityById(cert.opportunityId);
        Organization org = o == null ? null : store.findOrgById(o.orgId);
        String name = v == null ? "Volunteer" : v.getFullName();
        String title = o == null ? "Volunteer Service" : o.titleEn;
        String orgName = org == null ? "Organization" : org.getNameEn();
        String dateRange = o == null ? "" : o.startDate + (o.startDate.equals(o.endDate) ? "" : " to " + o.endDate);
        String issued = cert.issuedAt.substring(0, Math.min(10, cert.issuedAt.length()));

        // ---------- content stream ----------
        StringBuilder cs = new StringBuilder();

        // double border frame (purple #6D28D9, light lilac #DDD6FE)
        cs.append("0.427 0.157 0.851 RG 3 w 20 20 802 555 re S\n");
        cs.append("0.8 0.75 0.9 RG 1 w 28 28 786 539 re S\n");

        // header
        text(cs, "F2", 11, 60, 535, "KLVolunteers.my", "#6D28D9", 'l');
        text(cs, "F1", 10, 60, 522, "The Kuala Lumpur Volunteer Platform", "#666666", 'l');
        text(cs, "F1", 10, 60, 510, "In partnership with verified organizations", "#666666", 'l');

        // main heading
        centered(cs, "F2", 30, 420, "CERTIFICATE OF PARTICIPATION", "#111111");
        centered(cs, "F1", 13, 390, "This certifies that", "#444444");
        centered(cs, "F2", 24, 358, name, "#6D28D9");
        centered(cs, "F1", 13, 335, "has completed verified volunteer service at", "#444444");
        centered(cs, "F2", 16, 310, title, "#111111");
        centered(cs, "F1", 12, 292, "organized by " + orgName + "  \u00b7  " + dateRange, "#444444");
        centered(cs, "F2", 18, 258, cert.hours + " volunteer hours", "#111111");
        centered(cs, "F1", 11, 243, "accredited in accordance with the KLVolunteers verified-hours standard", "#888888");

        // footer
        text(cs, "F1", 9, 60, 80, "Certificate code: " + cert.certCode + " (verify at klvolunteers.my/verify)", "#666666", 'l');
        text(cs, "F1", 9, 60, 67, "Issued: " + issued, "#666666", 'l');
        centered(cs, "F3", 10, 50, "Demo platform inspired by the volunteers.ae national standard, adapted for Kuala Lumpur, Malaysia.", "#888888");

        // ---------- assemble the PDF objects ----------
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        w(pdf, "%PDF-1.4\n");

        long[] offsets = new long[7];
        offsets[0] = pdf.size();
        w(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets[1] = pdf.size();
        w(pdf, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets[2] = pdf.size();
        w(pdf, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 842 595] "
                + "/Resources << /Font << /F1 5 0 R /F2 6 0 R /F3 7 0 R >> >> /Contents 4 0 R >>\nendobj\n");

        offsets[3] = pdf.size();
        String content = cs.toString();
        w(pdf, "4 0 obj\n<< /Length " + content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length + " >>\nstream\n");
        w(pdf, content);
        w(pdf, "endstream\nendobj\n");

        offsets[4] = pdf.size();
        w(pdf, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        offsets[5] = pdf.size();
        w(pdf, "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        offsets[6] = pdf.size();
        w(pdf, "7 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Oblique >>\nendobj\n");

        long xrefPos = pdf.size();
        w(pdf, "xref\n0 8\n0000000000 65535 f \n");
        for (int i = 0; i < 7; i++) {
            w(pdf, String.format("%010d 00000 n \n", offsets[i]));
        }
        w(pdf, "trailer\n<< /Size 8 /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF\n");
        return pdf.toByteArray();
    }

    // ---- helpers: build the content-stream operators ----

    /** width estimate of a string at a given size (Helvetica average) */
    private static double widthOf(String s, double size) {
        double w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == 'i' || c == 'l' || c == 'j' || c == 't' || c == 'f' || c == 'r' || c == 'I' || c == '.' || c == ',' || c == ':' || c == '\'') w += 0.3;
            else if (c == 'm' || c == 'w' || c == 'M' || c == 'W') w += 0.85;
            else if (c >= 'A' && c <= 'Z') w += 0.7;
            else if (c >= '0' && c <= '9') w += 0.55;
            else w += AVG_W;
        }
        return w * size;
    }

    private static void text(StringBuilder cs, String font, int size, double x, double y,
                             String s, String hexColor, char align) {
        double w = widthOf(s, size);
        double px = x;
        if (align == 'c') px = x - w / 2;
        else if (align == 'r') px = x - w;
        String rgb = hex(hexColor);
        cs.append("BT ").append(rgb).append(" rg /").append(font).append(' ').append(size)
          .append(" Tf 1 0 0 1 ").append(fmt(px)).append(' ').append(fmt(y)).append(" Tm (")
          .append(escape(s)).append(") Tj ET\n");
    }

    private static void centered(StringBuilder cs, String font, int size, double y, String s, String hexColor) {
        text(cs, font, size, 421, y, s, hexColor, 'c');   // 842/2
    }

    private static String fmt(double d) {
        return fixed1(d);
    }

    private static String hex(String hexColor) {
        String h = hexColor.startsWith("#") ? hexColor.substring(1) : hexColor;
        int r = Integer.parseInt(h.substring(0, 2), 16);
        int g = Integer.parseInt(h.substring(2, 4), 16);
        int b = Integer.parseInt(h.substring(4, 6), 16);
        return fixed3(r / 255.0) + " " + fixed3(g / 255.0) + " " + fixed3(b / 255.0);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    /** one-decimal fixed format, hand-built (no java.util). */
    private static String fixed1(double d) {
        int tenths = (int) Math.round(d * 10);
        return (tenths / 10) + "." + Math.abs(tenths % 10);
    }

    /** three-decimal fixed format, hand-built (no java.util). */
    private static String fixed3(double d) {
        int thousandths = (int) Math.round(d * 1000);
        int intPart = thousandths / 1000;
        int frac = Math.abs(thousandths % 1000);
        String fracStr = (frac < 100 ? "0" : "") + (frac < 10 ? "0" : "") + frac;
        return intPart + "." + fracStr;
    }

    private static void w(ByteArrayOutputStream out, String s) {
        byte[] bytes = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        out.write(bytes, 0, bytes.length);
    }
}
