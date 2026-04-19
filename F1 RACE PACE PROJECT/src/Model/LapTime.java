// konrad skoczylas - c00309030
// description: data model for individual lap times. handles pushing raw numeric telemetry data directly into the database.

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class LapTime {

    int lapID;
    int driverID;
    String raceName;
    int lapNumber;
    double lapTimeSeconds;

    // constructor inserts a single lap time entry mapping it to a specific driver and grand prix
    public LapTime(int driverID, String raceName, int lapNumber, double lapTimeSeconds) {
        this.driverID = driverID;
        this.raceName = raceName;
        this.lapNumber = lapNumber;
        this.lapTimeSeconds = lapTimeSeconds;

        String sql = "INSERT INTO lap_times (DriverID, RaceName, LapNumber, LapTimeSeconds) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            // strictly set data types for safe insertion
            ps.setInt(1, driverID);
            ps.setString(2, raceName);
            ps.setInt(3, lapNumber);
            ps.setDouble(4, lapTimeSeconds);
            ps.executeUpdate();

            System.out.println("Lap time recorded for driver ID: " + driverID);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}