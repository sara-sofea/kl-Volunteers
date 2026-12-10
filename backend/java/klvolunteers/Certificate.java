package klvolunteers;

/** E-certificate issued when an organization verifies a volunteer's hours. */
public class Certificate {
    public final int id, volunteerId, opportunityId;
    public final String certCode, issuedAt;
    public double hours;

    public Certificate(int id, int volunteerId, int opportunityId, String certCode, double hours, String issuedAt) {
        this.id = id; this.volunteerId = volunteerId; this.opportunityId = opportunityId;
        this.certCode = certCode; this.hours = hours; this.issuedAt = issuedAt;
    }
}
