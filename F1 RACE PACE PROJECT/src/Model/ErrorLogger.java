// konrad skoczylas - c00309030
// description: utility class that intercepts application crashes and writes the stack traces to a physical text file on the hard drive.

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ErrorLogger {
    // defines the static output file name stored in the project root directory
    private static final String LOG_FILE = "error_log.txt";

    // static method allows logging from anywhere in the application without needing to instantiate the class
    public static void log(String errorMessage) {
        // filewriter 'true' flag ensures new errors append to the bottom of the file instead of overwriting old ones
        try (FileWriter fw = new FileWriter(LOG_FILE, true);
             PrintWriter pw = new PrintWriter(fw)) {

            // fetches the exact os time and formats it cleanly
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            pw.println("--- ERROR LOGGED AT: " + timestamp + " ---");
            pw.println(errorMessage); // prints the actual error message
            pw.println("--------------------------------------------------\n");

        } catch (IOException e) {
            // fallback generic error if the physical file is locked or unwritable
            System.err.println("CRITICAL: Failed to write to error log file. " + e.getMessage());
        }
    }
}