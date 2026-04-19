// konrad skoczylas - c00309030
// description: handles the creation of purchase invoices. utilizes linkedhashmaps to safely link string names in dropdowns to integer primary keys in the database.

import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;

public class InvoicePage extends JPanel {

    // dropdown selections referencing database constraints
    private JComboBox<String> teamBox    = new JComboBox<>();
    private JComboBox<String> productBox = new JComboBox<>();
    private JComboBox<String> raceBox    = new JComboBox<>();

    // date input utilizing current date defaulting
    private JTextField dateField = new JTextField();
    private JLabel priceLabel    = new JLabel( "Price: —" );

    // primary execution controls
    private JButton createBtn  = new JButton( "Checkout" );
    private JButton deleteBtn  = new JButton( "Delete" );
    private JButton refreshBtn = new JButton( "Refresh Dropdowns" );

    // table structure optimized for viewing combined relation table data
    private DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{ "ID", "Team", "Analysis Type", "Race", "Price", "Date" }, 0 ) {
        public boolean isCellEditable( int r, int c ) { return false; }
    };
    private JTable table = new JTable( tableModel );

    // hash maps to link ui strings to database ids. the user sees the 'string' name (e.g. 'ferrari'),
    // but the map stores the underlying integer primary key (e.g. '3') required to properly execute an sql insert.
    private LinkedHashMap<String, Integer> teamMap    = new LinkedHashMap<>();
    private LinkedHashMap<String, Integer> productMap = new LinkedHashMap<>();

    // calculates total price based on product selection asynchronously
    private LinkedHashMap<String, Double>  priceMap   = new LinkedHashMap<>();

    public InvoicePage() {
        setLayout( new BorderLayout() );
        setBackground( Theme.BG );
        add( Theme.sectionBar( "Purchase Management" ), BorderLayout.NORTH );

        // fixed sidebar content wrapper setup
        JPanel content = new JPanel( new BorderLayout( 15, 0 ) );
        content.setBackground( Theme.BG );
        content.setBorder( new EmptyBorder( 15, 15, 15, 15 ) );
        content.add( buildForm(),  BorderLayout.WEST  );
        content.add( buildTable(), BorderLayout.CENTER );
        add( content, BorderLayout.CENTER );

        // listener linking to action commands
        createBtn.addActionListener(  new CreateHandler() );
        deleteBtn.addActionListener(  new DeleteHandler() );
        refreshBtn.addActionListener( new RefreshHandler() );
        productBox.addActionListener( new ProductPickHandler() ); // updates price string when altered
        table.getSelectionModel().addListSelectionListener( new RowHandler() );

        // prefill structures on panel construction
        loadDropdowns();
        loadInvoices();
    }

    // produces the interactive checkout segment on the left
    private JPanel buildForm() {
        JPanel card = new JPanel( new BorderLayout() );
        card.setBackground( Theme.WHITE );
        card.setBorder( new LineBorder( Theme.BORDER, 1 ) );
        card.setPreferredSize(new Dimension(320, 0));

        JPanel inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setBackground(Theme.WHITE);
        inner.setBorder(new EmptyBorder(15, 15, 15, 15));

        // client selection
        JLabel cLbl = Theme.label("Client Team:");
        cLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(cLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        Theme.combo(teamBox);
        teamBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        teamBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        inner.add(teamBox);
        inner.add(Box.createRigidArea(new Dimension(0, 15)));

        // product package selection
        JLabel pLbl = Theme.label("Analysis Type:");
        pLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(pLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        Theme.combo(productBox);
        productBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        productBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        inner.add(productBox);
        inner.add(Box.createRigidArea(new Dimension(0, 15)));

        // race location linking option
        JLabel rLbl = Theme.label("Grand Prix:");
        rLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(rLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        Theme.combo(raceBox);
        raceBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        raceBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        inner.add(raceBox);
        inner.add(Box.createRigidArea(new Dimension(0, 15)));

        // text entry for the transaction completion date
        JLabel dLbl = Theme.label("Date (YYYY-MM-DD):");
        dLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(dLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        Theme.field(dateField);

        // inject computers current physical date string natively
        dateField.setText( LocalDate.now().toString() );
        dateField.setAlignmentX(Component.LEFT_ALIGNMENT);
        dateField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        inner.add(dateField);

        inner.add(Box.createVerticalGlue());

        // vertically stack buttons for clean ui structure
        JPanel btnPanel = new JPanel(new GridLayout(3, 1, 8, 8));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        Theme.button(createBtn, Theme.BTN_ADD);
        Theme.button(deleteBtn, Theme.BTN_DEL);
        Theme.button(refreshBtn, Theme.BTN_NEU);
        deleteBtn.setEnabled(false);

        btnPanel.add(createBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(refreshBtn);

        JPanel bottomWrapper = new JPanel(new BorderLayout());
        bottomWrapper.add(btnPanel, BorderLayout.CENTER);

        // pricing component highlighting amount required for checkout
        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        modePanel.setBackground(Theme.WHITE);
        modePanel.setBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER));
        priceLabel.setFont(new Font("Dialog", Font.BOLD, 16));
        priceLabel.setForeground(Theme.BTN_UPD);
        modePanel.add(priceLabel);
        bottomWrapper.add(modePanel, BorderLayout.SOUTH);

        card.add(inner, BorderLayout.CENTER);
        card.add(bottomWrapper, BorderLayout.SOUTH);
        return card;
    }

    private JScrollPane buildTable() {
        Theme.table( table );
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode( ListSelectionModel.SINGLE_SELECTION );
        JScrollPane scroll = new JScrollPane( table );
        Theme.scroll( scroll );
        return scroll;
    }

    // refreshes all dictionary mappings tying dropdowns to actual tables
    private void loadDropdowns() {
        teamMap.clear(); teamBox.removeAllItems();
        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();

            // parse active clients and map names to structural ids
            rs   = stmt.executeQuery( "SELECT customer_id, team_name FROM customer ORDER BY team_name" );
            while ( rs.next() ) {
                String name = rs.getString( "team_name" );
                teamMap.put( name, rs.getInt( "customer_id" ) );
                teamBox.addItem( name );
            }
        } catch ( SQLException ex ) { error( "teams load failed:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }

        productMap.clear(); priceMap.clear(); productBox.removeAllItems();
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();

            // extract pricing and identifiers
            rs   = stmt.executeQuery("SELECT product_id, analysis_type, price FROM product ORDER BY analysis_type");
            while ( rs.next() ) {
                String type = rs.getString( "analysis_type" );
                productMap.put( type, rs.getInt( "product_id" ) );
                priceMap.put(   type, rs.getDouble( "price" ) );
                productBox.addItem( type );
            }
        } catch ( SQLException ex ) { error( "products load failed:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }

        // reset generic race options
        raceBox.removeAllItems();
        raceBox.addItem( "No specific race" );
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs   = stmt.executeQuery("SELECT race_name, season FROM race ORDER BY season DESC, race_name");
            while ( rs.next() ) {
                String label = rs.getString( "race_name" ) + " (" + rs.getInt( "season" ) + ")";
                raceBox.addItem( label );
            }
        } catch ( SQLException ex ) { error( "races load failed:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }

        updatePriceLabel(); // initialize visual cost state on mount
    }

    // calls the database using a compound structure resolving foreign values
    private void loadInvoices() {
        tableModel.setRowCount( 0 );

        // complex inner join execution. merges records bridging three tables, mapping the abstract numerical
        // identifiers (e.g. customer_id 5) into readable string formats (e.g. 'mclaren') for display
        String sql =
                "SELECT i.invoice_id, c.team_name, p.analysis_type, " +
                        "       i.race_name, i.total_price, i.purchase_date " +
                        "FROM invoice i " +
                        "INNER JOIN customer c ON i.customer_id = c.customer_id " +
                        "INNER JOIN product  p ON i.product_id  = p.product_id " +
                        "ORDER BY i.invoice_id DESC";

        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs   = stmt.executeQuery( sql );
            while ( rs.next() ) {
                String raceName = rs.getString( "race_name" );
                tableModel.addRow( new Object[]{
                        rs.getInt( "invoice_id" ),
                        rs.getString( "team_name" ),
                        rs.getString( "analysis_type" ),
                        (raceName != null && !raceName.isEmpty()) ? raceName : "—",
                        String.format( "€%.2f", rs.getDouble( "total_price" ) ),
                        rs.getString( "purchase_date" ) } );
            }
            Theme.stripe( table );
        } catch ( SQLException ex ) { error( "could not load invoices:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }
    }

    // processes form and extracts map identifiers prior to insertion
    private void createInvoice() {
        String tKey = (String) teamBox.getSelectedItem();
        String pKey = (String) productBox.getSelectedItem();
        String rKey = (String) raceBox.getSelectedItem();
        String date = dateField.getText().trim();

        // hardstop evaluation prevents corrupted data entry
        if ( tKey == null || !teamMap.containsKey( tKey ) ) { error( "please select a team." ); return; }
        if ( pKey == null || !productMap.containsKey( pKey ) ) { error( "please select an analysis type." ); return; }

        // verify date format strings using strict java temporal standard evaluation
        try { LocalDate.parse(date);
        } catch (DateTimeParseException e) { error("invalid date! please use a real calendar format (yyyy-mm-dd)."); return; }

        // resolve key mappings back to integer requirements
        int    customerID = teamMap.get( tKey );
        int    prodID     = productMap.get( pKey );
        double total      = priceMap.get( pKey );

        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "INSERT INTO invoice (customer_id, product_id, race_name, total_price, purchase_date)" +
                            " VALUES (?,?,?,?,?)" );
            ps.setInt(    1, customerID );
            ps.setInt(    2, prodID );

            // split race tag strings on parenthesis to format correctly
            if ( rKey != null && !rKey.equals("No specific race") ) {
                ps.setString( 3, rKey.split(" \\(")[0] );
            } else { ps.setNull( 3, Types.VARCHAR ); } // safely handle non-assignment nulls

            ps.setDouble( 4, total );
            ps.setString( 5, date );
            ps.executeUpdate();

            loadInvoices(); // reload the table structure rendering new record immediately
            JOptionPane.showMessageDialog( this, "purchase created successfully!" );
        } catch ( SQLException ex ) { error( "create failed:\n" + ex.getMessage() );
        } finally { close( null, ps, conn ); }
    }

    // permanent execution destroying targeted invoice and its dependencies
    private void deleteInvoice() {
        int row = table.getSelectedRow();
        if ( row == -1 ) return;

        int modelRow = table.convertRowIndexToModel(row);
        int id = (int) tableModel.getValueAt( modelRow, 0 );

        int ok = JOptionPane.showConfirmDialog( this,
                "delete invoice #" + id + "?",
                "confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE );
        if ( ok != JOptionPane.YES_OPTION ) return;

        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement( "DELETE FROM invoice WHERE invoice_id=?" );
            ps.setInt( 1, id );
            ps.executeUpdate();

            deleteBtn.setEnabled( false );
            loadInvoices();
        } catch ( SQLException ex ) { error( "delete failed:\n" + ex.getMessage() );
        } finally { close( null, ps, conn ); }
    }

    // direct linkage classes between form actions and methods
    private class CreateHandler      implements ActionListener { public void actionPerformed( ActionEvent e ) { createInvoice(); } }
    private class DeleteHandler      implements ActionListener { public void actionPerformed( ActionEvent e ) { deleteInvoice(); } }
    private class RefreshHandler     implements ActionListener { public void actionPerformed( ActionEvent e ) { loadDropdowns(); loadInvoices(); } }
    private class ProductPickHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { updatePriceLabel(); } } // triggers math re-calculation

    // evaluates active user selection state allowing deletion capability
    private class RowHandler implements ListSelectionListener {
        public void valueChanged( ListSelectionEvent e ) {
            if ( !e.getValueIsAdjusting() )
                deleteBtn.setEnabled( table.getSelectedRow() != -1 );
        }
    }

    // queries the internal map resolving the current choice against known pricing arrays
    private void updatePriceLabel() {
        String pKey = (String) productBox.getSelectedItem();
        if ( pKey != null && priceMap.containsKey( pKey ) ) {
            double p = priceMap.get( pKey );
            priceLabel.setText( String.format( "Price: €%.2f", p ) );
        } else { priceLabel.setText( "Price: —" ); }
    }

    private void error( String msg ) {
        ErrorLogger.log(msg);
        JOptionPane.showMessageDialog( this, msg, "error", JOptionPane.ERROR_MESSAGE );
    }

    private void close( ResultSet rs, Statement stmt, Connection conn ) {
        try { if ( rs   != null ) rs.close();  } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
        try { if ( stmt != null ) stmt.close(); } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
        try { if ( conn != null ) conn.close(); } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
    }
}