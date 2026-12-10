package klvolunteers;

/** Debug harness for the QR generator. */
public class QrDebug {
    public static void main(String[] args) {
        String[] tokens = { "KLV|5|1|2", "KLV|12|34|56", "https://klvolunteers.my/verify" };
        for (int t = 0; t < tokens.length; t++) {
            try {
                boolean[][] m = QrCode.encode(tokens[t]);
                System.out.println(tokens[t] + " -> matrix " + m.length + "x" + m.length + " OK");
                String url = QrCode.dataUrl(tokens[t]);
                System.out.println("  dataUrl length: " + url.length());
            } catch (Exception e) {
                System.out.println(tokens[t] + " -> FAILED: " + e);
                e.printStackTrace();
            }
        }
    }
}
