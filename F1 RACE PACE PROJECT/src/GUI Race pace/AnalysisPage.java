// konrad skoczylas - c00309030
// description: the main telemetry dashboard. this is the most feature-packed page in the application.
// it handles dynamic sql filtering to load lap data, executes complex pace calculations (deltas, averages),
// manages smart csv importing with batch processing, and exports generated analysis reports to physical text files.

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

public class AnalysisPage extends JPanel {

    // ─── ui components: dropdown filters ─────────────────────────────────────────
    // these comboboxes allow the user to select specific criteria to filter the database.
    private JComboBox<String> driverBox  = new JComboBox<>();
    private JComboBox<String> raceBox    = new JComboBox<>();
    private JComboBox<String> sessionBox = new JComboBox<>();
    private JComboBox<String> tyreBox    = new JComboBox<>();

    // ─── ui components: interactive buttons ──────────────────────────────────────
    // these buttons trigger the core functionalities of the analysis page.
    private JButton loadBtn    = new JButton( "Load Data" );
    private JButton analyzeBtn = new JButton( "Run Analysis" );
    private JButton importBtn  = new JButton( "Import CSV" );
    private JButton exportBtn  = new JButton( "Export TXT" );
    private JButton refreshBtn = new JButton( "Refresh" );

    // ─── ui components: display areas ────────────────────────────────────────────
    // status label provides immediate feedback to the user (e.g., "10 laps loaded" or error messages).
    private JLabel statusLabel = new JLabel( "welcome! apply filters above, then click load data to begin." );

    // stats area acts as a read-only text canvas where the calculated math reports are printed.
    private JTextArea statsArea = new JTextArea( 8, 0 );

    // table model defines the columns for the lap data.
    // the overridden iscelleditable method strictly prevents the user from typing directly into the table.
    private DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{ "Lap ID", "Race", "Session", "Driver", "Time (s)", "Tyre", "Stint" }, 0 ) {
        public boolean isCellEditable( int r, int c ) { return false; }
    };
    private JTable table = new JTable( tableModel );

    // ─── constructor ─────────────────────────────────────────────────────────────
    public AnalysisPage() {
        // establishes the master layout for the entire analysis tab
        setLayout( new BorderLayout() );
        setBackground( Theme.BG );
        add( Theme.sectionBar( "Telemetry & Race Analysis" ), BorderLayout.NORTH );

        // content wrapper holds the top controls and the main split pane.
        // borderlayout with a 10px vertical gap ensures elements don't clump together.
        JPanel content = new JPanel( new BorderLayout( 0, 10 ) );
        content.setBackground( Theme.BG );
        content.setBorder( new EmptyBorder( 15, 15, 15, 15 ) );
        content.add( buildControls(), BorderLayout.NORTH  );
        content.add( buildMain(),     BorderLayout.CENTER );
        add( content, BorderLayout.CENTER );

        // binds the physical buttons to their corresponding java action listener classes
        loadBtn.addActionListener(    new LoadHandler() );
        analyzeBtn.addActionListener( new AnalyzeHandler() );
        importBtn.addActionListener(  new ImportHandler() );
        exportBtn.addActionListener(  new ExportHandler() );
        refreshBtn.addActionListener( new RefreshHandler() );

        // initialize the dropdowns with data from the database upon panel creation
        loadSelectors();
    }

    // ─── method: buildcontrols ───────────────────────────────────────────────────
    // deeply complex layout architecture designed to prevent widescreen stretching bugs.
    private JPanel buildControls() {
        JPanel card = new JPanel( new BorderLayout() );
        card.setBackground( Theme.WHITE );
        card.setBorder( new LineBorder( Theme.BORDER, 1 ) );

        // gridlayout organizes the labels and dropdowns into a perfect 2-row by 4-column grid
        JPanel grid = new JPanel( new GridLayout( 2, 4, 15, 5 ) );
        grid.setBackground( Theme.WHITE );

        // applies our custom theme to strip out native windows graphics
        Theme.combo( driverBox );
        Theme.combo( raceBox );
        Theme.combo( sessionBox );
        Theme.combo( tyreBox );

        // strictly enforces the width of the dropdowns. without this, expanding the window
        // would cause the dropdowns to stretch comically wide.
        driverBox.setPreferredSize(new Dimension(200, 30));
        raceBox.setPreferredSize(new Dimension(200, 30));
        sessionBox.setPreferredSize(new Dimension(200, 30));
        tyreBox.setPreferredSize(new Dimension(200, 30));

        // add components sequentially (label first, then dropdown) to fill the grid left-to-right
        grid.add( Theme.label( "Select Driver:" ) );   grid.add( driverBox );
        grid.add( Theme.label( "Select Race:" ) );     grid.add( raceBox );
        grid.add( Theme.label( "Select Session:" ) );  grid.add( sessionBox );
        grid.add( Theme.label( "Select Tyre:" ) );     grid.add( tyreBox );

        // the anchor layout trick: by nesting the grid inside a flowlayout that is forced left,
        // it acts as a permanent anchor. the grid will stay locked to the top-left of the screen
        // and ignore any extra horizontal space generated by large monitors.
        JPanel gridWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 12));
        gridWrapper.setBackground( Theme.WHITE );
        gridWrapper.add(grid);

        // a separate flowlayout row specifically for the action buttons
        JPanel btnRow = new JPanel( new FlowLayout( FlowLayout.LEFT, 10, 0 ) );
        btnRow.setBackground( Theme.WHITE );
        btnRow.setBorder( new CompoundBorder(
                new MatteBorder( 1, 0, 0, 0, Theme.BORDER ),
                new EmptyBorder( 10, 15, 10, 15 ) ) );

        // apply contextual theme colors (e.g., analyze is red, generic actions are grey)
        Theme.button( loadBtn,    Theme.BTN_UPD );
        Theme.button( analyzeBtn, Theme.BTN_ADD );
        Theme.button( importBtn,  Theme.BTN_NEU );
        Theme.button( exportBtn,  Theme.BTN_NEU );
        Theme.button( refreshBtn, Theme.BTN_NEU );

        statusLabel.setFont( Theme.SMALL );
        statusLabel.setForeground( Theme.MUTED );

        // construct the button row
        btnRow.add( loadBtn );    btnRow.add( analyzeBtn );
        btnRow.add( importBtn );  btnRow.add( exportBtn );
        btnRow.add( refreshBtn );
        btnRow.add( Box.createHorizontalStrut( 15 ) ); // adds physical spacing before the status label
        btnRow.add( statusLabel );

        // assemble the final control card
        card.add( gridWrapper, BorderLayout.CENTER );
        card.add( btnRow, BorderLayout.SOUTH  );
        return card;
    }

    // ─── method: buildmain ───────────────────────────────────────────────────────
    // constructs the interactive split pane containing the report and the data table.
    private JComponent buildMain() {
        Theme.area( statsArea );

        // inject default instruction text before any calculations are run
        statsArea.setText( "👋 welcome to the race pace analyzer!\n\n" +
                "how to use:\n" +
                "1. use the dropdown menus above to filter the data you want to see.\n" +
                "2. click the blue 'load data' button to view the laps in the table.\n" +
                "3. click the red 'run analysis' button to generate a pace summary here.\n" +
                "4. click 'export txt' to save your report." );

        // wrap text area in a scroll pane so large reports don't clip off screen
        JScrollPane statsScroll = new JScrollPane( statsArea );
        statsScroll.setBorder( BorderFactory.createEmptyBorder() );
        statsScroll.getViewport().setBackground( Theme.WHITE );

        // panel to hold the text area and its styled header
        JPanel statsCard = new JPanel( new BorderLayout() );
        statsCard.setBackground( Theme.WHITE );
        statsCard.setBorder( new LineBorder( Theme.BORDER, 1 ) );

        JLabel statsTitle = new JLabel( " Analysis Results" );
        statsTitle.setFont( Theme.HEADER );
        statsTitle.setForeground( Theme.TEXT );
        statsTitle.setBackground( new Color( 240, 240, 240 ) );
        statsTitle.setOpaque( true ); // forces background color to render
        statsTitle.setBorder( new CompoundBorder(
                new MatteBorder( 0, 0, 1, 0, Theme.BORDER ),
                new EmptyBorder( 8, 10, 8, 10 ) ) );

        statsCard.add( statsTitle,  BorderLayout.NORTH  );
        statsCard.add( statsScroll, BorderLayout.CENTER );

        Theme.table( table );
        table.setAutoCreateRowSorter(true); // natively allows user to sort data by clicking column headers

        JScrollPane tableScroll = new JScrollPane( table );
        tableScroll.setBorder( BorderFactory.createEmptyBorder() );
        Theme.scroll( tableScroll );

        // panel to hold the table and its styled header
        JPanel tableCard = new JPanel( new BorderLayout() );
        tableCard.setBackground( Theme.WHITE );
        tableCard.setBorder( new LineBorder( Theme.BORDER, 1 ) );

        JLabel tableTitle = new JLabel( " Lap Data" );
        tableTitle.setFont( Theme.HEADER );
        tableTitle.setForeground( Theme.TEXT );
        tableTitle.setBackground( new Color( 240, 240, 240 ) );
        tableTitle.setOpaque( true );
        tableTitle.setBorder( new CompoundBorder(
                new MatteBorder( 0, 0, 1, 0, Theme.BORDER ),
                new EmptyBorder( 8, 10, 8, 10 ) ) );

        tableCard.add( tableTitle,  BorderLayout.NORTH  );
        tableCard.add( tableScroll, BorderLayout.CENTER );

        // the pro layout drag bar: jsplitpane is a highly advanced swing component.
        // it places the stats card on the left and the table card on the right, injecting a physical,
        // draggable divider between them. setcontinuouslayout ensures the ui repaints smoothly while dragging.
        JSplitPane splitPane = new JSplitPane( JSplitPane.HORIZONTAL_SPLIT, statsCard, tableCard );
        splitPane.setBackground( Theme.BG );
        splitPane.setBorder( BorderFactory.createEmptyBorder() );
        splitPane.setDividerSize( 8 ); // makes the drag handle thick enough to easily grab
        splitPane.setContinuousLayout( true );
        splitPane.setDividerLocation( 450 ); // explicitly starts the text box at 450 pixels wide

        return splitPane;
    }

    // ─── method: loadselectors ───────────────────────────────────────────────────
    // populates the dropdown filters. dynamic elements (drivers, races) are pulled directly from the database
    // so the ui automatically adapts if new drivers or races are added to the system elsewhere.
    private void loadSelectors() {
        driverBox.removeAllItems(); raceBox.removeAllItems();
        sessionBox.removeAllItems(); tyreBox.removeAllItems();

        driverBox.addItem("All Drivers");
        raceBox.addItem("All Races");

        // static session and tyre data defined explicitly
        sessionBox.addItem("All Sessions");
        sessionBox.addItem("RACE"); sessionBox.addItem("Q1");
        sessionBox.addItem("Q2"); sessionBox.addItem("Q3");
        sessionBox.addItem("FP1"); sessionBox.addItem("FP2"); sessionBox.addItem("FP3");

        tyreBox.addItem("All Tyres");
        tyreBox.addItem("SOFT"); tyreBox.addItem("MEDIUM");
        tyreBox.addItem("HARD"); tyreBox.addItem("INTERMEDIATE"); tyreBox.addItem("WET");

        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();

            // dynamically fetch unique driver names
            rs = stmt.executeQuery("SELECT driver_name FROM driver ORDER BY driver_name");
            while ( rs.next() ) driverBox.addItem( rs.getString( "driver_name" ) );
            rs.close(); // close immediately to reuse the statement safely

            // dynamically fetch races, sorting by most recent season first
            rs = stmt.executeQuery("SELECT race_name FROM race ORDER BY season DESC, race_name");
            while ( rs.next() ) raceBox.addItem( rs.getString( "race_name" ) );

        } catch ( Exception ex ) { error( "could not load dropdowns:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }
    }

    // ─── method: loadlapdata ─────────────────────────────────────────────────────
    // a highly complex dynamic sql builder. it reads the state of every dropdown box and conditionally
    // constructs an sql query to fetch only the exact data the user is asking for.
    private void loadLapData() {
        tableModel.setRowCount( 0 ); // flush the table visually before loading new data

        // stringbuilder is used instead of string concatenation for massive performance gains.
        // we start with 'where 1=1' which is a fake true statement. this allows us to blindly
        // append 'and' statements later without worrying about sql syntax errors.
        StringBuilder sql = new StringBuilder(
                "SELECT lap_id, race_name, session_type, driver_name, lap_time, tyre_compound, stint " +
                        "FROM laptime WHERE 1=1 "
        );

        // arraylist tracks the variables we need to inject into the preparedstatement later
        ArrayList<String> params = new ArrayList<>();

        // explicit null-safe checks. if the ui glitches and a dropdown is null, the app won't crash.
        // if the selection is not the default 'all',  append the specific filter to my sql query.
        Object selDriver = driverBox.getSelectedItem();
        if (selDriver != null && !selDriver.toString().equals("All Drivers")) {
            sql.append("AND driver_name = ? ");
            params.add(selDriver.toString());
        }

        Object selRace = raceBox.getSelectedItem();
        if (selRace != null && !selRace.toString().equals("All Races")) {
            sql.append("AND race_name = ? ");
            params.add(selRace.toString());
        }

        Object selSession = sessionBox.getSelectedItem();
        if (selSession != null && !selSession.toString().equals("All Sessions")) {
            sql.append("AND session_type = ? ");
            params.add(selSession.toString());
        }

        Object selTyre = tyreBox.getSelectedItem();
        if (selTyre != null && !selTyre.toString().equals("All Tyres")) {
            sql.append("AND tyre_compound = ? ");
            params.add(selTyre.toString());
        }

        // enforce strict chronological sorting so the fastest laps appear at the top
        sql.append("ORDER BY lap_time ASC");

        Connection conn = null; PreparedStatement ps = null; ResultSet rs = null;
        int count = 0;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement( sql.toString() );

            // loop through our dynamically built arraylist and inject the parameters into the sql statement.
            // this strictly prevents sql injection attacks, as the database treats them as literal strings.
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }

            rs = ps.executeQuery();
            while ( rs.next() ) {
                String tyre = rs.getString( "tyre_compound" );
                tableModel.addRow( new Object[]{
                        rs.getInt( "lap_id" ),
                        rs.getString( "race_name" ),
                        rs.getString( "session_type" ),
                        rs.getString( "driver_name" ),
                        // locale.us is critically important here. it forces java to format decimals with a dot (.)
                        // instead of a comma (,). if a comma is printed, the math analyzer later will crash.
                        String.format( Locale.US, "%.3f", rs.getDouble( "lap_time" ) ),
                        tyre != null ? tyre : "—", // visual fallback for missing tyre data
                        rs.getInt( "stint" ) } );
                count++; // tracks total rows loaded
            }
            Theme.stripe( table ); // re-apply custom alternating row colors
            statusLabel.setText( count + " laps loaded." );

            // catching general 'exception' rather than 'sqlexception' ensures that if the locale formatting
            // or arraylist logic fails, the user still gets a popup instead of a silent console crash.
        } catch ( Exception ex ) {
            error( "load failed:\n" + ex.getMessage() );
        } finally { close( rs, ps, conn ); }
    }

    // ─── method: runanalysis ─────────────────────────────────────────────────────
    // executes mathematical calculations by parsing the string data currently sitting inside the visual table.
    private void runAnalysis() {
        // block execution if the user tries to analyze an empty grid
        if (tableModel.getRowCount() == 0) {
            error("no data to analyze! please click 'load data' first.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        // baseline comparators. fastest is set artificially high so any real lap will overwrite it.
        double fastest = 999.999, slowest = 0.0, total = 0.0;
        int count = tableModel.getRowCount();

        try {
            // iterate through every single row currently visible in the data model
            for (int i = 0; i < count; i++) {
                // extract the string from column 4 (time) and parse it into a double for math
                double time = Double.parseDouble((String) tableModel.getValueAt(i, 4));

                if (time < fastest) fastest = time; // if current lap is lower than record, it becomes the new fastest
                if (time > slowest) slowest = time; // if current lap is higher than record, it becomes the new slowest
                total += time; // accumulate total sum for averaging
            }
            double avg = total / count; // mathematical mean

            // construct the visual string output using highly controlled string formatting.
            // %-22s left-aligns the text and pads it with exactly 22 spaces for perfect column alignment.
            sb.append( "specific filter analysis\n" );
            sb.append( "─────────────────────────────────────\n" );
            sb.append( String.format( "%-22s %s%n",      "driver:",  driverBox.getSelectedItem() ) );
            sb.append( String.format( "%-22s %s%n",      "race:",    raceBox.getSelectedItem() ) );
            sb.append( String.format( "%-22s %s%n",      "session:", sessionBox.getSelectedItem() ) );
            sb.append( String.format( "%-22s %s%n",      "tyre:",    tyreBox.getSelectedItem() ) );
            sb.append( "─────────────────────────────────────\n" );
            // locale.us ensures decimal math prints safely globally
            sb.append( String.format( Locale.US, "%-22s %d%n",      "total laps:",  count ) );
            sb.append( String.format( Locale.US, "%-22s %.3f s%n",  "fastest lap:", fastest ) );
            sb.append( String.format( Locale.US, "%-22s %.3f s%n",  "slowest lap:", slowest ) );
            sb.append( String.format( Locale.US, "%-22s %.3f s%n",  "average lap:", avg ) );
            // the pace delta is the total time difference between the drivers best and worst lap in the selected stint
            sb.append( String.format( Locale.US, "%-22s %.3f s%n",  "pace delta:",  slowest - fastest ) );
            sb.append( "\n" );

            // push the generated string to the text area
            statsArea.setText( sb.toString() );
            statusLabel.setText( "analysis complete." );

        } catch (Exception ex) {
            // this catches numberformatexceptions if the string to double parsing fails
            error("math calculation failed. check data formatting.\n" + ex.getMessage());
        }
    }

    // ─── method: exportreport ────────────────────────────────────────────────────
    // physically generates a text file on the local machine containing the analysis results.
    private void exportReport() {
        // verify there is actual generated math to export, avoiding blank or default text
        if (statsArea.getText().contains("how to use") || statsArea.getText().isEmpty()) {
            error("no analysis to export! please run an analysis first.");
            return;
        }

        // safely extract the driver name for the file name, defaulting to "report" if null
        String driver = driverBox.getSelectedItem() != null ? driverBox.getSelectedItem().toString() : "Report";

        // replaces spaces with underscores (e.g., 'max verstappen' -> 'report_max_verstappen.txt') to ensure os compatibility
        String filename = "report_" + driver.replace(" ", "_") + ".txt";

        // printwriter is used inside a try-with-resources block so it automatically closes the file stream when finished
        try (PrintWriter out = new PrintWriter(filename)) {
            out.println("f1 race pace analyzer pro - exported report");
            // injects a real-time timestamp into the document
            out.println("generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-mm-dd hh:mm:ss")));
            out.println("====================================================\n");
            out.println(statsArea.getText()); // dump the exact contents of the ui text area into the file
            JOptionPane.showMessageDialog(this, "report exported successfully as: " + filename);
        } catch (Exception ex) {
            error("failed to export report: " + ex.getMessage());
        }
    }

    // ─── method: importcsv ───────────────────────────────────────────────────────
    // deeply complex data injection algorithm. reads a raw text file, maps it to current ui state,
    // and batch inserts massive amounts of telemetry directly into the relational database.
    private void importCSV() {
        // 1. capture current ui state. this makes the importer "smart".
        // whatever race and session the user is looking at is what the imported laps will be tagged as.
        Object selRaceObj = raceBox.getSelectedItem();
        Object selSessionObj = sessionBox.getSelectedItem();

        if (selRaceObj == null || selSessionObj == null) return;

        String selRace = selRaceObj.toString();
        String selSession = selSessionObj.toString();

        // strictly block imports if the user hasn't explicitly defined the race and session
        if (selRace.equals("All Races") || selSession.equals("All Sessions")) {
            error("please select a specific race and session from the dropdowns before importing csv data.");
            return;
        }

        // 2. request the foreign key reference required by the laptime table
        String invoiceStr = JOptionPane.showInputDialog(this, "enter invoice id to attach these laps to:");
        if (invoiceStr == null || invoiceStr.trim().isEmpty()) return;

        int invoiceID;
        try { invoiceID = Integer.parseInt(invoiceStr); // safely test if user typed a real number
        } catch (NumberFormatException e) { error("invoice id must be a valid number."); return; }

        // 3. trigger native os file explorer dialogue
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle( "select fastf1 csv file" );
        if ( chooser.showOpenDialog( this ) != JFileChooser.APPROVE_OPTION ) return; // exit if user hits cancel

        File file = chooser.getSelectedFile();
        int imported = 0, skipped = 0; // trackers for final report

        Connection conn = null; PreparedStatement ps = null; BufferedReader br = null;
        try {
            // bufferedreader efficiently streams file data line by line into ram rather than loading the whole massive file at once
            br   = new BufferedReader( new FileReader( file ) );
            conn = DBConfig.getConnection();

            // construct the insert statement containing our ? parameters
            ps   = conn.prepareStatement(
                    "INSERT INTO laptime (invoice_id, driver_name, lap_time, tyre_compound, stint, race_name, session_type) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?)" );

            br.readLine(); // completely skips the first line of the csv (the headers: driver,time,tyre,stint)
            String line;

            // loop executes continuously as long as there is a next line to read
            while ( ( line = br.readLine() ) != null ) {
                line = line.trim();
                if ( line.isEmpty() ) continue; // bypass blank lines

                // split the raw comma-separated string into an array of isolated columns
                String[] cols = line.split( ",", -1 );
                if ( cols.length < 4 ) { skipped++; continue; } // skip line if it is missing expected columns

                try {
                    // parse structural data from the array
                    String driver  = cols[ 0 ].trim();
                    double lapTime = Double.parseDouble( cols[ 1 ].trim() );
                    String tyre    = cols[ 2 ].trim();
                    int    stint   = Integer.parseInt( cols[ 3 ].trim() );

                    // map everything to the sql prepared statement
                    ps.setInt(    1, invoiceID );
                    ps.setString( 2, driver );
                    ps.setDouble( 3, lapTime );
                    ps.setString( 4, tyre.isEmpty() ? null : tyre ); // insert null safely if tyre is blank
                    ps.setInt(    5, stint );
                    ps.setString( 6, selRace );    // dynamic tag from ui
                    ps.setString( 7, selSession ); // dynamic tag from ui

                    // addbatch is a critical performance feature. instead of executing 100 separate inserts
                    // and locking up the database connection, it groups them all into one massive packet.
                    ps.addBatch();
                    imported++;
                } catch ( NumberFormatException ex ) { skipped++; } // silently skip corrupt individual rows
            }
            // fire the entire packet to mysql in one burst
            ps.executeBatch();

            // automatically reload the table to show the user their freshly imported data
            loadLapData();
            JOptionPane.showMessageDialog( this,
                    "import complete for " + selRace + " (" + selSession + ")!\nimported: " + imported + "   skipped: " + skipped );

        } catch ( Exception ex ) {
            error( "database error during import:\n" + ex.getMessage() );
        } finally {
            // meticulously close streams and connections to prevent system memory leaks
            try { if ( br != null ) br.close(); } catch ( IOException e ) { ErrorLogger.log(e.getMessage()); }
            close( null, ps, conn );
        }
    }

    // ─── action listeners ────────────────────────────────────────────────────────
    // these classes implement actionlistener, allowing our physical buttons to trigger the complex methods above.
    private class LoadHandler    implements ActionListener { public void actionPerformed( ActionEvent e ) { loadLapData();   } }
    private class AnalyzeHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { runAnalysis();   } }
    private class ImportHandler  implements ActionListener { public void actionPerformed( ActionEvent e ) { importCSV();     } }
    private class ExportHandler  implements ActionListener { public void actionPerformed( ActionEvent e ) { exportReport();  } }
    private class RefreshHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { loadSelectors(); } }

    // ─── utility methods ─────────────────────────────────────────────────────────
    // universal error handler intercepts crashes, logs them to a text file via errorlogger, and shows user a clean popup.
    private void error( String msg ) {
        ErrorLogger.log(msg);
        JOptionPane.showMessageDialog( this, msg, "error", JOptionPane.ERROR_MESSAGE );
    }

    // strictly closes database communication pipelines. wrapped in individual try-catches so if
    // the resultset fails to close, it doesn't prevent the statement or connection from attempting to close.
    private void close( ResultSet rs, Statement stmt, Connection conn ) {
        try { if ( rs   != null ) rs.close();  } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
        try { if ( stmt != null ) stmt.close(); } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
        try { if ( conn != null ) conn.close(); } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
    }
}
