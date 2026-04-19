import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;

/*
 * ProductPage — Products tab
 * Full CRUD for the 'product' table (analysis packages).
 *
 * DB table: product ( product_id, analysis_type, price )
 *
 * Swing components: JTextField, JButton, JTable, JScrollPane, JLabel, JOptionPane
 * Error handling: empty field check, NumberFormatException for price, SQLException
 */
public class ProductPage extends JPanel {

    private JTextField typeField  = new JTextField( 24 );
    private JTextField priceField = new JTextField( 12 );

    private JButton addBtn    = new JButton( "Add" );
    private JButton updateBtn = new JButton( "Update" );
    private JButton deleteBtn = new JButton( "Delete" );
    private JButton clearBtn  = new JButton( "Clear" );

    private DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{ "ID", "Analysis Type", "Price (£)" }, 0 ) {
        public boolean isCellEditable( int r, int c ) { return false; }
    };
    private JTable table = new JTable( tableModel );

    private int selectedID = -1;

    public ProductPage() {
        setLayout( new BorderLayout() );
        setBackground( Theme.BG );

        add( Theme.sectionBar( "Analysis Packages" ), BorderLayout.NORTH );

        JPanel content = new JPanel( new BorderLayout( 0, 8 ) );
        content.setBackground( Theme.BG );
        content.setBorder( new EmptyBorder( 12, 14, 12, 14 ) );
        content.add( buildForm(),  BorderLayout.NORTH  );
        content.add( buildTable(), BorderLayout.CENTER );
        add( content, BorderLayout.CENTER );

        addBtn.addActionListener(    new AddHandler() );
        updateBtn.addActionListener( new UpdateHandler() );
        deleteBtn.addActionListener( new DeleteHandler() );
        clearBtn.addActionListener(  new ClearHandler() );
        table.getSelectionModel().addListSelectionListener( new RowHandler() );

        loadProducts();
    }

    // ── form ──────────────────────────────────────────────────────────────────
    private JPanel buildForm() {
        JPanel card = new JPanel( new BorderLayout() );
        card.setBackground( Theme.WHITE );
        card.setBorder( new LineBorder( Theme.BORDER, 1 ) );

        JPanel grid = new JPanel( new GridLayout( 2, 2, 6, 6 ) );
        grid.setBackground( Theme.WHITE );
        grid.setBorder( new EmptyBorder( 12, 14, 12, 14 ) );

        Theme.field( typeField );
        Theme.field( priceField );

        grid.add( Theme.label( "Analysis Type:" ) ); grid.add( typeField );
        grid.add( Theme.label( "Price (£):" ) );      grid.add( priceField );

        JPanel btnRow = new JPanel( new FlowLayout( FlowLayout.LEFT, 6, 0 ) );
        btnRow.setBackground( Theme.WHITE );
        btnRow.setBorder( new CompoundBorder(
                new MatteBorder( 1, 0, 0, 0, Theme.BORDER ),
                new EmptyBorder( 8, 14, 8, 14 ) ) );

        Theme.button( addBtn,    Theme.BTN_ADD );
        Theme.button( updateBtn, Theme.BTN_UPD );
        Theme.button( deleteBtn, Theme.BTN_DEL );
        Theme.button( clearBtn,  Theme.BTN_NEU );

        updateBtn.setEnabled( false );
        deleteBtn.setEnabled( false );

        btnRow.add( addBtn );    btnRow.add( updateBtn );
        btnRow.add( deleteBtn ); btnRow.add( clearBtn );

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

    private void loadProducts() {
        tableModel.setRowCount( 0 );
        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection();
            stmt = conn.createStatement();
            rs   = stmt.executeQuery(
                    "SELECT product_id, analysis_type, price FROM product ORDER BY product_id" );
            while ( rs.next() )
                tableModel.addRow( new Object[]{
                        rs.getInt(    "product_id" ),
                        rs.getString( "analysis_type" ),
                        String.format( "£%.2f", rs.getDouble( "price" ) ) } );
            Theme.stripe( table );
        } catch ( SQLException ex ) {
            error( "Could not load products:\n" + ex.getMessage() );
        } finally {
            close( rs, stmt, conn );
        }
    }

    private void addProduct() {
        if ( !valid() ) return;
        double price = parsePrice();
        if ( price < 0 ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "INSERT INTO product (analysis_type, price) VALUES (?,?)" );
            ps.setString( 1, typeField.getText().trim() );
            ps.setDouble( 2, price );
            ps.executeUpdate();
            clearForm(); loadProducts();
            JOptionPane.showMessageDialog( this, "Package added." );
        } catch ( SQLException ex ) {
            error( "Add failed:\n" + ex.getMessage() );
        } finally {
            close( null, ps, conn );
        }
    }

    private void updateProduct() {
        if ( selectedID == -1 || !valid() ) return;
        double price = parsePrice();
        if ( price < 0 ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "UPDATE product SET analysis_type=?, price=? WHERE product_id=?" );
            ps.setString( 1, typeField.getText().trim() );
            ps.setDouble( 2, price );
            ps.setInt(    3, selectedID );
            ps.executeUpdate();
            clearForm(); loadProducts();
            JOptionPane.showMessageDialog( this, "Package updated." );
        } catch ( SQLException ex ) {
            error( "Update failed:\n" + ex.getMessage() );
        } finally {
            close( null, ps, conn );
        }
    }

    private void deleteProduct() {
        if ( selectedID == -1 ) return;
        int ok = JOptionPane.showConfirmDialog( this,
                "Delete package #" + selectedID + "?",
                "Confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE );
        if ( ok != JOptionPane.YES_OPTION ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement( "DELETE FROM product WHERE product_id=?" );
            ps.setInt( 1, selectedID );
            ps.executeUpdate();
            clearForm(); loadProducts();
        } catch ( SQLException ex ) {
            error( "Delete failed:\n" + ex.getMessage() );
        } finally {
            close( null, ps, conn );
        }
    }

    // ── validation ────────────────────────────────────────────────────────────

    private boolean valid() {
        if ( typeField.getText().trim().isEmpty() ) {
            error( "Analysis type cannot be empty." ); return false;
        }
        return true;
    }

    // catches NumberFormatException — demonstrates error handling for a field
    // that expects a number but could receive a string from the user
    private double parsePrice() {
        try {
            double p = Double.parseDouble( priceField.getText().trim() );
            if ( p < 0 ) throw new NumberFormatException( "negative" );
            return p;
        } catch ( NumberFormatException ex ) {
            error( "Invalid price.\nEnter a positive number (e.g. 299.99)" );
            return -1;
        }
    }

    // ── inner classes ─────────────────────────────────────────────────────────

    private class AddHandler    implements ActionListener { public void actionPerformed( ActionEvent e ) { addProduct();    } }
    private class UpdateHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { updateProduct(); } }
    private class DeleteHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { deleteProduct(); } }
    private class ClearHandler  implements ActionListener { public void actionPerformed( ActionEvent e ) { clearForm();     } }

    private class RowHandler implements ListSelectionListener {
        public void valueChanged( ListSelectionEvent e ) {
            if ( e.getValueIsAdjusting() ) return;
            int row = table.getSelectedRow();
            if ( row == -1 ) return;
            selectedID = (int) tableModel.getValueAt( row, 0 );
            typeField.setText( (String) tableModel.getValueAt( row, 1 ) );
            priceField.setText( tableModel.getValueAt( row, 2 ).toString().replace( "£", "" ).trim() );
            addBtn.setEnabled( false );
            updateBtn.setEnabled( true );
            deleteBtn.setEnabled( true );
        }
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private void clearForm() {
        selectedID = -1;
        typeField.setText( "" ); priceField.setText( "" );
        table.clearSelection();
        addBtn.setEnabled( true ); updateBtn.setEnabled( false ); deleteBtn.setEnabled( false );
    }

    private void error( String msg ) {
        JOptionPane.showMessageDialog( this, msg, "Error", JOptionPane.ERROR_MESSAGE );
    }

    private void close( ResultSet rs, Statement stmt, Connection conn ) {
        try { if ( rs   != null ) rs.close();  } catch ( SQLException e ) { System.err.println( e ); }
        try { if ( stmt != null ) stmt.close(); } catch ( SQLException e ) { System.err.println( e ); }
        try { if ( conn != null ) conn.close(); } catch ( SQLException e ) { System.err.println( e ); }
    }

} // end class ProductPage
