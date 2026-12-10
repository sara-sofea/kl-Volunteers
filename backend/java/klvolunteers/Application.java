package klvolunteers;

/** A volunteer's application to an opportunity (selected / standby / completed / ...). */
public class Application {
    public final int id, opportunityId, volunteerId;
    public String status;
    public final String appliedAt, decidedAt;

    public Application(int id, int opportunityId, int volunteerId, String status, String appliedAt, String decidedAt) {
        this.id = id; this.opportunityId = opportunityId; this.volunteerId = volunteerId;
        this.status = status; this.appliedAt = appliedAt; this.decidedAt = decidedAt;
    }
}
