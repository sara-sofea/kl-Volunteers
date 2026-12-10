package klvolunteers;

/** An MRT/LRT/Monorail/KTM station with coordinates and the lines it serves. */
public class Station {
    public final int id;
    public final String name, lines;
    public final double lat, lng;

    public Station(int id, String name, String lines, double lat, double lng) {
        this.id = id; this.name = name; this.lines = lines; this.lat = lat; this.lng = lng;
    }

    public String toJson() {
        return "{\"id\":" + id + ",\"name\":\"" + Json.esc(name) + "\",\"lines\":\"" + Json.esc(lines)
                + "\",\"lat\":" + lat + ",\"lng\":" + lng + "}";
    }
}
