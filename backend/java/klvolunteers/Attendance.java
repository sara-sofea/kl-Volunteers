package klvolunteers;

/** QR-scanned attendance record for one application (check-in and check-out). */
public class Attendance {
    public final int id, applicationId;
    public String checkIn, checkOut;
    public double hours;
    public boolean verifiedByOrg;
    public String verifiedAt;

    public Attendance(int id, int applicationId, String checkIn, String checkOut, double hours, boolean verifiedByOrg, String verifiedAt) {
        this.id = id; this.applicationId = applicationId;
        this.checkIn = checkIn; this.checkOut = checkOut;
        this.hours = hours; this.verifiedByOrg = verifiedByOrg; this.verifiedAt = verifiedAt;
    }
}
