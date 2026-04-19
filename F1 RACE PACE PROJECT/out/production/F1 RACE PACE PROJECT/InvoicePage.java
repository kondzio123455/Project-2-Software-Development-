import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;

/*
 * InvoicePage — Purchases tab
 * Creates and deletes invoices (team purchasing an analysis package for a race).
 *
 * Key SQL: INNER JOIN across invoice, team, product — satisfies the project
 *          requirement for inner joins over multiple tables.
 *
 * DB tables: invoice, team, product, race
 *
 * Swing components: JComboBox, JTextField, JButton, JTable, JLabel, JOptionPane
 * Error handling: empty selection, date format validation, SQLException
 */
public class InvoicePage extends JPanel {

    private JComboBox teamBox    = new JComboBox();
    private JComboBox productBox = new JComboBox();
    private JComboBox raceBox    = new JComboBox();
    private JTextField dateField = new JTextField( 12 );
    private JLabel priceLabel    = new JLabel( "Price: —" );

    private JButton createBtn  = new JButton( "Create Purchase" );
    private JButton deleteBtn  = new JButton( "Delete" );
    private JButton refreshBtn = new JButton( "Refresh" );

    private DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{ "ID", "Team", "Analysis Type", "Race", "Price", "Date" }, 0 ) {
        public boolean isCellEditable( int r, int c ) { return false; }
    };
    private JTable table = new JTable( tableModel );

    private LinkedHashMap teamMap    = new LinkedHashMap();
    private LinkedHashMap productMap = new LinkedHashMap();
    private LinkedHashMap priceMap   = new LinkedHashMap();
    private LinkedHashMap raceMap    = new LinkedHashMap();

    public InvoicePage() {
        setLayout( new BorderLayout() );
        setBackground( Theme.BG );

        add( Theme.sectionBar( "Purchase Management" ), BorderLayout.NORTH );

        JPanel content = new JPanel( new BorderLayout( 0, 8 ) );
        content.setBackground( Theme.BG );
        content.setBorder( new EmptyBorder( 12, 14, 12, 14 ) );
        content.add( buildForm(),  BorderLayout.NORTH  );
        content.add( buildTable(), BorderLayout.CENTER );
        add( content, BorderLayout.CENTER );

        createBtn.addActionListener(  new CreateHandler() );
        deleteBtn.addActionListener(  new DeleteHandler() );
        refreshBtn.addActionListener( new RefreshHandler() );
        productBox.addActionListener( new ProductPickHandler() );
        table.getSelectionModel().addListSelectionListener( new RowHandler() );

        loadDropdowns();
        loadInvoices();
    }

    // ── form ──────────────────────────────────────────────────────────────────
    private JPanel buildForm() {
        JPanel card = new JPanel( new BorderLayout() );
        card.setBackground( Theme.WHITE );
        card.setBorder( new LineBorder( Theme.BORDER, 1 ) );

        JPanel grid = new JPanel( new GridLayout( 4, 2, 6, 6 ) );
        grid.setBackground( Theme.WHITE );
        grid.setBorder( new EmptyBorder( 12, 14, 12, 14 ) );

        Theme.combo( teamBox );
        Theme.combo( productBox );
        Theme.combo( raceBox );
        Theme.field( dateField );
        dateField.setText( LocalDate.now().toString() );

        grid.add( Theme.label( "Client Team:" ) );       grid.add( teamBox );
        grid.add( Theme.label( "Analysis Type:" ) );     grid.add( productBox );
        grid.add( Theme.label( "Grand Prix:" ) );        grid.add( raceBox );
        grid.add( Theme.label( "Date (YYYY-MM-DD):" ) ); grid.add( dateField );

        priceLabel.setFont( Theme.HEADER );
        priceLabel.setForeground( Theme.BTN_UPD );

        JPanel btnRow = new JPanel( new FlowLayout( FlowLayout.LEFT, 6, 0 ) );
        btnRow.setBackground( Theme.WHITE );
        btnRow.setBorder( new CompoundBorder(
                new MatteBorder( 1, 0, 0, 0, Theme.BORDER ),
                new EmptyBorder( 8, 14, 8, 14 ) ) );

        Theme.button( createBtn,  Theme.BTN_ADD );
        Theme.button( deleteBtn,  Theme.BTN_DEL );
        Theme.button( refreshBtn, Theme.BTN_NEU );
        createBtn.setPreferredSize( new Dimension( 140, 30 ) );
        deleteBtn.setEnabled( false );

        btnRow.add( priceLabel );
        btnRow.add( Box.createHorizontalStrut( 14 ) );
        btnRow.add( createBtn );
        btnRow.add( deleteBtn );
        btnRow.add( refreshBtn );

        card.add( grid,   BorderLayout.CENTER );
        card.add( btnRow, BorderLayout.SOUTH  );
        return card;
    }

    private JScrollPane buildTable() {
        Theme.table( table );
        table.setSelectionMode( ListSelectionModel.SINGLE_SELECTION );
        JScrollPane scroll = new JScrollPane( table );
        Theme.scroll( scroll );
        return scroll;
    }

    // ── DB operations ─────────────────────────────────────────────────────────

    private void loadDropdowns() {
        // teams
        teamMap.clear(); teamBox.removeAllItems();
        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs   = stmt.executeQuery( "SELECT team_id, team_name FROM team ORDER BY team_name" );
            while ( rs.next() ) {
                String name = rs.getString( "team_name" );
                teamMap.put( name, Integer.valueOf( rs.getInt( "team_id" ) ) );
                teamBox.addItem( name );
            }
        } catch ( SQLException ex ) { error( "Teams load failed:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }

        // products
        productMap.clear(); priceMap.clear(); productBox.removeAllItems();
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs   = stmt.executeQuery(
                    "SELECT product_id, analysis_type, price FROM product ORDER BY analysis_type" );
            while ( rs.next() ) {
                String type = rs.getString( "analysis_type" );
                productMap.put( type, Integer.valueOf( rs.getInt( "product_id" ) ) );
                priceMap.put(   type, Double.valueOf(  rs.getDouble( "price" ) ) );
                productBox.addItem( type );
            }
        } catch ( SQLException ex ) { error( "Products load failed:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }

        // races
        raceMap.clear(); raceBox.removeAllItems();
        raceBox.addItem( "No specific race" );
        raceMap.put( "No specific race", null );
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs   = stmt.executeQuery(
                    "SELECT race_id, race_name, season FROM race ORDER BY season DESC, race_name" );
            while ( rs.next() ) {
                String label = rs.getString( "race_name" ) + " (" + rs.getInt( "season" ) + ")";
                raceMap.put( label, Integer.valueOf( rs.getInt( "race_id" ) ) );
                raceBox.addItem( label );
            }
        } catch ( SQLException ex ) { error( "Races load failed:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }

        updatePriceLabel();
    }

    /*
     * INNER JOIN across invoice, team, product (plus LEFT JOIN race).
     * Satisfies the project requirement for joins over multiple tables.
     */
    private void loadInvoices() {
        tableModel.setRowCount( 0 );
        String sql =
            "SELECT i.invoice_id, t.team_name, p.analysis_type, " +
            "       COALESCE( r.race_name, '—' ) AS race_name, " +
            "       i.total_price, i.purchase_date " +
            "FROM invoice i " +
            "INNER JOIN team    t ON i.team_id    = t.team_id " +
            "INNER JOIN product p ON i.product_id = p.product_id " +
            "LEFT  JOIN race    r ON i.race_id    = r.race_id " +
            "ORDER BY i.invoice_id DESC";
        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs   = stmt.executeQuery( sql );
            while ( rs.next() )
                tableModel.addRow( new Object[]{
                        rs.getInt(    "invoice_id" ),
                        rs.getString( "team_name" ),
                        rs.getString( "analysis_type" ),
                        rs.getString( "race_name" ),
                        String.format( "£%.2f", rs.getDouble( "total_price" ) ),
                        rs.getString( "purchase_date" ) } );
            Theme.stripe( table );
        } catch ( SQLException ex ) { error( "Could not load invoices:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }
    }

    private void createInvoice() {
        String tKey = (String) teamBox.getSelectedItem();
        String pKey = (String) productBox.getSelectedItem();
        String rKey = (String) raceBox.getSelectedItem();
        String date = dateField.getText().trim();

        if ( tKey == null || !teamMap.containsKey( tKey ) ) {
            error( "Please select a team." ); return;
        }
        if ( pKey == null || !productMap.containsKey( pKey ) ) {
            error( "Please select an analysis type." ); return;
        }
        // date format validation — expects YYYY-MM-DD
        if ( !date.matches( "\\d{4}-\\d{2}-\\d{2}" ) ) {
            error( "Invalid date format.\nUse YYYY-MM-DD  (e.g. 2025-05-25)" ); return;
        }

        int    teamID  = ( (Integer) teamMap.get( tKey ) ).intValue();
        int    prodID  = ( (Integer) productMap.get( pKey ) ).intValue();
        double total   = ( (Double)  priceMap.get( pKey ) ).doubleValue();
        Integer raceID = (Integer) raceMap.get( rKey );

        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "INSERT INTO invoice (team_id, product_id, race_id, total_price, purchase_date)" +
                    " VALUES (?,?,?,?,?)" );
            ps.setInt(    1, teamID );
            ps.setInt(    2, prodID );
            if ( raceID != null ) ps.setInt(  3, raceID.intValue() );
            else                  ps.setNull( 3, Types.INTEGER );
            ps.setDouble( 4, total );
            ps.setString( 5, date );
            ps.executeUpdate();
            loadInvoices();
            JOptionPane.showMessageDialog( this,
                    "Purchase created.\nTeam: " + tKey + "  |  Package: " + pKey +
                    "  |  Total: £" + String.format( "%.2f", total ) );
        } catch ( SQLException ex ) {
            error( "Create failed:\n" + ex.getMessage() );
        } finally {
            close( null, ps, conn );
        }
    }

    private void deleteInvoice() {
        int row = table.getSelectedRow();
        if ( row == -1 ) return;
        int id = (int) tableModel.getValueAt( row, 0 );
        int ok = JOptionPane.showConfirmDialog( this,
                "Delete invoice #" + id + "?",
                "Confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE );
        if ( ok != JOptionPane.YES_OPTION ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement( "DELETE FROM invoice WHERE invoice_id=?" );
            ps.setInt( 1, id );
            ps.executeUpdate();
            deleteBtn.setEnabled( false );
            loadInvoices();
        } catch ( SQLException ex ) {
            error( "Delete failed:\n" + ex.getMessage() );
        } finally {
            close( null, ps, conn );
        }
    }

    // ── inner classes ─────────────────────────────────────────────────────────

    private class CreateHandler     implements ActionListener { public void actionPerformed( ActionEvent e ) { createInvoice(); } }
    private class DeleteHandler     implements ActionListener { public void actionPerformed( ActionEvent e ) { deleteInvoice(); } }
    private class RefreshHandler    implements ActionListener { public void actionPerformed( ActionEvent e ) { loadDropdowns(); loadInvoices(); } }
    private class ProductPickHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { updatePriceLabel(); } }

    private class RowHandler implements ListSelectionListener {
        public void valueChanged( ListSelectionEvent e ) {
            if ( !e.getValueIsAdjusting() )
                deleteBtn.setEnabled( table.getSelectedRow() != -1 );
        }
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private void updatePriceLabel() {
        String pKey = (String) productBox.getSelectedItem();
        if ( pKey != null && priceMap.containsKey( pKey ) ) {
            double p = ( (Double) priceMap.get( pKey ) ).doubleValue();
            priceLabel.setText( String.format( "Price: £%.2f", p ) );
        } else {
            priceLabel.setText( "Price: —" );
        }
    }

    private void error( String msg ) {
        JOptionPane.showMessageDialog( this, msg, "Error", JOptionPane.ERROR_MESSAGE );
    }

    private void close( ResultSet rs, Statement stmt, Connection conn ) {
        try { if ( rs   != null ) rs.close();  } catch ( SQLException e ) { System.err.println( e ); }
        try { if ( stmt != null ) stmt.close(); } catch ( SQLException e ) { System.err.println( e ); }
        try { if ( conn != null ) conn.close(); } catch ( SQLException e ) { System.err.println( e ); }
    }

} // end class InvoicePage
