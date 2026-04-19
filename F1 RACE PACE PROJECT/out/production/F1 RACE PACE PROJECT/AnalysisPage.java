import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.sql.*;
import java.util.LinkedHashMap;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

/*
 * AnalysisPage — Analysis tab
 * Select race + driver + session → load lap data → run summary analysis.
 * Also supports CSV import of FastF1 lap data.
 *
 * DB tables used (4-table INNER JOIN):
 *   laptime, session, race, driver, team
 *
 * Swing components: JComboBox, JTextArea, JTable, JButton, JFileChooser,
 *                   JLabel, JScrollPane, JOptionPane
 * Error handling: NumberFormatException (CSV bad data), IOException (file),
 *                 SQLException, empty selection
 */
public class AnalysisPage extends JPanel {

    private JComboBox raceBox    = new JComboBox();
    private JComboBox driverBox  = new JComboBox();
    private JComboBox sessionBox = new JComboBox();

    private JButton loadBtn    = new JButton( "Load Data" );
    private JButton analyzeBtn = new JButton( "Run Analysis" );
    private JButton importBtn  = new JButton( "Import CSV" );
    private JButton refreshBtn = new JButton( "Refresh" );

    private JLabel statusLabel = new JLabel( "Select a race and driver, then click Load Data." );

    private JTextArea statsArea = new JTextArea( 8, 0 );

    private DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{ "Lap", "Time (s)", "Tyre", "Tyre Age", "Pos", "S1", "S2", "S3" }, 0 ) {
        public boolean isCellEditable( int r, int c ) { return false; }
    };
    private JTable table = new JTable( tableModel );

    private LinkedHashMap raceMap   = new LinkedHashMap();
    private LinkedHashMap driverMap = new LinkedHashMap();

    public AnalysisPage() {
        setLayout( new BorderLayout() );
        setBackground( Theme.BG );

        add( Theme.sectionBar( "Telemetry & Race Analysis" ), BorderLayout.NORTH );

        JPanel content = new JPanel( new BorderLayout( 0, 8 ) );
        content.setBackground( Theme.BG );
        content.setBorder( new EmptyBorder( 12, 14, 12, 14 ) );
        content.add( buildControls(), BorderLayout.NORTH  );
        content.add( buildMain(),     BorderLayout.CENTER );
        add( content, BorderLayout.CENTER );

        loadBtn.addActionListener(    new LoadHandler() );
        analyzeBtn.addActionListener( new AnalyzeHandler() );
        importBtn.addActionListener(  new ImportHandler() );
        refreshBtn.addActionListener( new RefreshHandler() );

        loadSelectors();
    }

    // ── controls panel ────────────────────────────────────────────────────────
    private JPanel buildControls() {
        JPanel card = new JPanel( new BorderLayout() );
        card.setBackground( Theme.WHITE );
        card.setBorder( new LineBorder( Theme.BORDER, 1 ) );

        JPanel row = new JPanel( new GridLayout( 1, 6, 6, 0 ) );
        row.setBackground( Theme.WHITE );
        row.setBorder( new EmptyBorder( 12, 14, 12, 14 ) );

        sessionBox.addItem( "RACE" ); sessionBox.addItem( "FP1" );
        sessionBox.addItem( "FP2" );  sessionBox.addItem( "FP3" );
        sessionBox.addItem( "Q1" );   sessionBox.addItem( "Q2" );
        sessionBox.addItem( "Q3" );

        Theme.combo( raceBox );
        Theme.combo( driverBox );
        Theme.combo( sessionBox );

        row.add( Theme.label( "Grand Prix:" ) ); row.add( raceBox );
        row.add( Theme.label( "Driver:" ) );     row.add( driverBox );
        row.add( Theme.label( "Session:" ) );    row.add( sessionBox );

        JPanel btnRow = new JPanel( new FlowLayout( FlowLayout.LEFT, 6, 0 ) );
        btnRow.setBackground( Theme.WHITE );
        btnRow.setBorder( new CompoundBorder(
                new MatteBorder( 1, 0, 0, 0, Theme.BORDER ),
                new EmptyBorder( 8, 14, 8, 14 ) ) );

        Theme.button( loadBtn,    Theme.BTN_UPD );
        Theme.button( analyzeBtn, Theme.BTN_ADD );
        Theme.button( importBtn,  Theme.BTN_NEU );
        Theme.button( refreshBtn, Theme.BTN_NEU );

        statusLabel.setFont( Theme.SMALL );
        statusLabel.setForeground( Theme.MUTED );

        btnRow.add( loadBtn );    btnRow.add( analyzeBtn );
        btnRow.add( importBtn );  btnRow.add( refreshBtn );
        btnRow.add( Box.createHorizontalStrut( 10 ) );
        btnRow.add( statusLabel );

        card.add( row,    BorderLayout.CENTER );
        card.add( btnRow, BorderLayout.SOUTH  );
        return card;
    }

    // ── main split view: stats + lap table ────────────────────────────────────
    private JPanel buildMain() {
        Theme.area( statsArea );
        statsArea.setText( "Run an analysis to see results here." );
        JScrollPane statsScroll = new JScrollPane( statsArea );
        statsScroll.setBorder( new LineBorder( Theme.BORDER, 1 ) );
        statsScroll.getViewport().setBackground( Theme.WHITE );

        JPanel statsCard = new JPanel( new BorderLayout() );
        statsCard.setBackground( Theme.WHITE );
        statsCard.setBorder( new LineBorder( Theme.BORDER, 1 ) );

        JLabel statsTitle = new JLabel( " Analysis Results" );
        statsTitle.setFont( Theme.HEADER );
        statsTitle.setForeground( Theme.TEXT );
        statsTitle.setBackground( new Color( 240, 240, 240 ) );
        statsTitle.setOpaque( true );
        statsTitle.setBorder( new CompoundBorder(
                new MatteBorder( 0, 0, 1, 0, Theme.BORDER ),
                new EmptyBorder( 5, 0, 5, 0 ) ) );

        statsCard.add( statsTitle,  BorderLayout.NORTH  );
        statsCard.add( statsScroll, BorderLayout.CENTER );

        Theme.table( table );
        JScrollPane tableScroll = new JScrollPane( table );
        Theme.scroll( tableScroll );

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
                new EmptyBorder( 5, 0, 5, 0 ) ) );

        tableCard.add( tableTitle,  BorderLayout.NORTH  );
        tableCard.add( tableScroll, BorderLayout.CENTER );

        JPanel split = new JPanel( new GridLayout( 1, 2, 8, 0 ) );
        split.setBackground( Theme.BG );
        split.add( statsCard );
        split.add( tableCard );
        return split;
    }

    // ── DB operations ─────────────────────────────────────────────────────────

    private void loadSelectors() {
        raceMap.clear(); raceBox.removeAllItems();
        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs   = stmt.executeQuery(
                    "SELECT r.race_id, r.race_name, r.season, c.country " +
                    "FROM race r INNER JOIN circuit c ON r.circuit_id = c.circuit_id " +
                    "ORDER BY r.season DESC, r.race_name" );
            while ( rs.next() ) {
                String label = rs.getString( "race_name" ) +
                               " (" + rs.getInt( "season" ) + ")  — " +
                               rs.getString( "country" );
                raceMap.put( label, Integer.valueOf( rs.getInt( "race_id" ) ) );
                raceBox.addItem( label );
            }
        } catch ( SQLException ex ) { error( "Could not load races:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }

        driverMap.clear(); driverBox.removeAllItems();
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs   = stmt.executeQuery(
                    "SELECT d.driver_id, d.driver_name, d.number, t.team_name " +
                    "FROM driver d INNER JOIN team t ON d.team_id = t.team_id " +
                    "ORDER BY t.team_name, d.driver_name" );
            while ( rs.next() ) {
                String label = "#" + rs.getInt( "number" ) + "  " +
                               rs.getString( "driver_name" ) +
                               "  (" + rs.getString( "team_name" ) + ")";
                driverMap.put( label, Integer.valueOf( rs.getInt( "driver_id" ) ) );
                driverBox.addItem( label );
            }
        } catch ( SQLException ex ) { error( "Could not load drivers:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }
    }

    /*
     * 4-table INNER JOIN: laptime → session → race → driver
     * Filters by race, driver, and session type.
     */
    private void loadLapData() {
        tableModel.setRowCount( 0 );
        String rKey  = (String) raceBox.getSelectedItem();
        String dKey  = (String) driverBox.getSelectedItem();
        String sType = (String) sessionBox.getSelectedItem();
        if ( rKey == null || dKey == null ) {
            statusLabel.setText( "Please select a race and a driver." ); return;
        }
        Integer raceID   = (Integer) raceMap.get( rKey );
        Integer driverID = (Integer) driverMap.get( dKey );

        String sql =
            "SELECT lt.lap_number, lt.lap_time, lt.tyre_compound, lt.tyre_age, " +
            "       lt.position, lt.sector1, lt.sector2, lt.sector3 " +
            "FROM laptime lt " +
            "INNER JOIN session s ON lt.session_id = s.session_id " +
            "INNER JOIN race    r ON s.race_id     = r.race_id " +
            "INNER JOIN driver  d ON lt.driver_id  = d.driver_id " +
            "WHERE r.race_id = ? AND lt.driver_id = ? AND s.session_type = ? " +
            "ORDER BY lt.lap_number";

        Connection conn = null; PreparedStatement ps = null; ResultSet rs = null;
        int count = 0;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement( sql );
            ps.setInt(    1, raceID.intValue() );
            ps.setInt(    2, driverID.intValue() );
            ps.setString( 3, sType );
            rs = ps.executeQuery();
            while ( rs.next() ) {
                double s1 = rs.getDouble( "sector1" );
                String sec1 = rs.wasNull() ? "—" : String.format( "%.3f", s1 );
                double s2 = rs.getDouble( "sector2" );
                String sec2 = rs.wasNull() ? "—" : String.format( "%.3f", s2 );
                double s3 = rs.getDouble( "sector3" );
                String sec3 = rs.wasNull() ? "—" : String.format( "%.3f", s3 );
                String tyre = rs.getString( "tyre_compound" );
                tableModel.addRow( new Object[]{
                        rs.getInt( "lap_number" ),
                        String.format( "%.3f", rs.getDouble( "lap_time" ) ),
                        tyre != null ? tyre : "—",
                        rs.getInt( "tyre_age" ),
                        rs.getInt( "position" ),
                        sec1, sec2, sec3 } );
                count++;
            }
            Theme.stripe( table );
            statusLabel.setText( count + " laps loaded." );
        } catch ( SQLException ex ) {
            error( "Load failed:\n" + ex.getMessage() );
        } finally { close( rs, ps, conn ); }
    }

    // summary stats + tyre breakdown
    private void runAnalysis() {
        String rKey  = (String) raceBox.getSelectedItem();
        String dKey  = (String) driverBox.getSelectedItem();
        String sType = (String) sessionBox.getSelectedItem();
        if ( rKey == null || dKey == null ) {
            error( "Please select a race and driver first." ); return;
        }
        Integer raceID   = (Integer) raceMap.get( rKey );
        Integer driverID = (Integer) driverMap.get( dKey );

        StringBuilder sb = new StringBuilder();
        Connection conn = null; PreparedStatement ps = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection();

            // overall stats
            ps = conn.prepareStatement(
                    "SELECT COUNT(*) AS cnt, MIN(lt.lap_time) AS fastest, " +
                    "       MAX(lt.lap_time) AS slowest, AVG(lt.lap_time) AS avg_t " +
                    "FROM laptime lt " +
                    "INNER JOIN session s ON lt.session_id = s.session_id " +
                    "INNER JOIN race    r ON s.race_id     = r.race_id " +
                    "WHERE r.race_id = ? AND lt.driver_id = ? AND s.session_type = ?" );
            ps.setInt(    1, raceID.intValue() );
            ps.setInt(    2, driverID.intValue() );
            ps.setString( 3, sType );
            rs = ps.executeQuery();

            if ( rs.next() && rs.getInt( "cnt" ) > 0 ) {
                double fastest = rs.getDouble( "fastest" );
                double slowest = rs.getDouble( "slowest" );
                sb.append( "DRIVER SUMMARY\n" );
                sb.append( "─────────────────────────────────────\n" );
                sb.append( String.format( "%-22s %d%n",      "Total Laps:",  rs.getInt( "cnt" ) ) );
                sb.append( String.format( "%-22s %.3f s%n",  "Fastest Lap:", fastest ) );
                sb.append( String.format( "%-22s %.3f s%n",  "Slowest Lap:", slowest ) );
                sb.append( String.format( "%-22s %.3f s%n",  "Average Lap:", rs.getDouble( "avg_t" ) ) );
                sb.append( String.format( "%-22s %.3f s%n",  "Pace Delta:",  slowest - fastest ) );
                sb.append( "\n" );
            } else {
                statsArea.setText( "No data found.\n\nTip: Import a CSV or choose a different session." );
                return;
            }
            rs.close(); ps.close();

            // tyre breakdown
            ps = conn.prepareStatement(
                    "SELECT lt.tyre_compound, COUNT(*) AS laps, " +
                    "       AVG(lt.lap_time) AS avg_t, MIN(lt.lap_time) AS best " +
                    "FROM laptime lt " +
                    "INNER JOIN session s ON lt.session_id = s.session_id " +
                    "INNER JOIN race    r ON s.race_id     = r.race_id " +
                    "WHERE r.race_id = ? AND lt.driver_id = ? AND s.session_type = ? " +
                    "GROUP BY lt.tyre_compound ORDER BY avg_t" );
            ps.setInt(    1, raceID.intValue() );
            ps.setInt(    2, driverID.intValue() );
            ps.setString( 3, sType );
            rs = ps.executeQuery();

            sb.append( "TYRE BREAKDOWN\n" );
            sb.append( "─────────────────────────────────────\n" );
            sb.append( String.format( "%-10s %-6s %-10s %s%n", "Compound", "Laps", "Avg (s)", "Best (s)" ) );
            while ( rs.next() ) {
                String compound = rs.getString( "tyre_compound" );
                sb.append( String.format( "%-10s %-6d %-10.3f %.3f%n",
                        compound != null ? compound : "Unknown",
                        rs.getInt( "laps" ),
                        rs.getDouble( "avg_t" ),
                        rs.getDouble( "best" ) ) );
            }
        } catch ( SQLException ex ) {
            error( "Analysis failed:\n" + ex.getMessage() ); return;
        } finally { close( rs, ps, conn ); }

        statsArea.setText( sb.toString() );
        statusLabel.setText( "Analysis complete." );
    }

    /*
     * Imports a FastF1 CSV file.
     * Expected columns: driver_name, lap_time, tyre_compound, stint
     *
     * Demonstrates IOException (file read) and NumberFormatException (bad CSV data).
     */
    private void importCSV() {
        String rKey  = (String) raceBox.getSelectedItem();
        String sType = (String) sessionBox.getSelectedItem();
        if ( rKey == null ) { error( "Please select a race first." ); return; }
        Integer raceID = (Integer) raceMap.get( rKey );
        int sessionID = findOrCreateSession( raceID.intValue(), sType );
        if ( sessionID == -1 ) return;

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle( "Select FastF1 CSV File" );
        if ( chooser.showOpenDialog( this ) != JFileChooser.APPROVE_OPTION ) return;

        File file = chooser.getSelectedFile();
        int imported = 0, skipped = 0;
        Connection conn = null; PreparedStatement ps = null; BufferedReader br = null;
        try {
            br   = new BufferedReader( new FileReader( file ) );
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "INSERT INTO laptime " +
                    "(session_id, driver_id, lap_number, lap_time, tyre_compound," +
                    " tyre_age, position, sector1, sector2, sector3) " +
                    "VALUES (?,?,?,?,?,?,?,?,?,?)" );

            br.readLine(); // skip header
            String line;
            int lapNum = 1;
            while ( ( line = br.readLine() ) != null ) {
                line = line.trim();
                if ( line.isEmpty() ) continue;
                String[] cols = line.split( ",", -1 );
                if ( cols.length < 4 ) { skipped++; continue; }
                try {
                    String driver  = cols[ 0 ].trim();
                    double lapTime = Double.parseDouble( cols[ 1 ].trim() ); // NumberFormatException if bad
                    String tyre    = cols[ 2 ].trim();
                    int    stint   = Integer.parseInt(  cols[ 3 ].trim() ); // NumberFormatException if bad
                    int driverID   = findDriver( driver );
                    ps.setInt(    1, sessionID );
                    ps.setInt(    2, driverID > 0 ? driverID : 1 );
                    ps.setInt(    3, lapNum++ );
                    ps.setDouble( 4, lapTime );
                    ps.setString( 5, tyre.isEmpty() ? null : tyre );
                    ps.setInt(    6, stint );
                    ps.setNull(   7, Types.INTEGER );
                    ps.setNull(   8, Types.DECIMAL );
                    ps.setNull(   9, Types.DECIMAL );
                    ps.setNull(  10, Types.DECIMAL );
                    ps.addBatch();
                    imported++;
                } catch ( NumberFormatException ex ) {
                    skipped++;
                }
            }
            ps.executeBatch();
            loadLapData();
            JOptionPane.showMessageDialog( this,
                    "Import complete!  Imported: " + imported + "   Skipped: " + skipped );
        } catch ( IOException ex ) {
            error( "File read error:\n" + ex.getMessage() );
        } catch ( SQLException ex ) {
            error( "Database error during import:\n" + ex.getMessage() );
        } finally {
            try { if ( br != null ) br.close(); } catch ( IOException e ) { System.err.println( e ); }
            close( null, ps, conn );
        }
    }

    /*
     * Finds an existing session or creates one.
     * Uses two separate try/catch blocks to avoid reassigning ps/rs
     * inside a single block — prevents resource-leak bugs.
     */
    private int findOrCreateSession( int raceID, String sessionType ) {
        Connection conn = null; PreparedStatement ps = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "SELECT session_id FROM session WHERE race_id=? AND session_type=?" );
            ps.setInt(    1, raceID );
            ps.setString( 2, sessionType );
            rs = ps.executeQuery();
            if ( rs.next() ) return rs.getInt( "session_id" );
        } catch ( SQLException ex ) {
            error( "Session lookup failed:\n" + ex.getMessage() ); return -1;
        } finally { close( rs, ps, conn ); }

        conn = null; ps = null; rs = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "INSERT INTO session (race_id, session_type) VALUES (?,?)",
                    Statement.RETURN_GENERATED_KEYS );
            ps.setInt(    1, raceID );
            ps.setString( 2, sessionType );
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if ( rs.next() ) return rs.getInt( 1 );
        } catch ( SQLException ex ) {
            error( "Session create failed:\n" + ex.getMessage() );
        } finally { close( rs, ps, conn ); }
        return -1;
    }

    private int findDriver( String name ) {
        Connection conn = null; PreparedStatement ps = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "SELECT driver_id FROM driver WHERE driver_name LIKE ?" );
            ps.setString( 1, "%" + name + "%" );
            rs = ps.executeQuery();
            if ( rs.next() ) return rs.getInt( "driver_id" );
        } catch ( SQLException ex ) {
            System.err.println( "Driver lookup: " + ex.getMessage() );
        } finally { close( rs, ps, conn ); }
        return -1;
    }

    // ── inner classes ─────────────────────────────────────────────────────────

    private class LoadHandler    implements ActionListener { public void actionPerformed( ActionEvent e ) { loadLapData();   } }
    private class AnalyzeHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { runAnalysis();   } }
    private class ImportHandler  implements ActionListener { public void actionPerformed( ActionEvent e ) { importCSV();     } }
    private class RefreshHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { loadSelectors(); } }

    // ── helpers ───────────────────────────────────────────────────────────────

    private void error( String msg ) {
        JOptionPane.showMessageDialog( this, msg, "Error", JOptionPane.ERROR_MESSAGE );
    }

    private void close( ResultSet rs, Statement stmt, Connection conn ) {
        try { if ( rs   != null ) rs.close();  } catch ( SQLException e ) { System.err.println( e ); }
        try { if ( stmt != null ) stmt.close(); } catch ( SQLException e ) { System.err.println( e ); }
        try { if ( conn != null ) conn.close(); } catch ( SQLException e ) { System.err.println( e ); }
    }

} // end class AnalysisPage
