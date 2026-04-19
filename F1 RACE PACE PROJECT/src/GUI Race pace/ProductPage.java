// konrad skoczylas - c00309030
// description: manages the analysis packages that teams can purchase. utilizes a modern sidebar layout for crude operations.

import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;

public class ProductPage extends JPanel {

    // input fields for the user to define a new product
    private JTextField typeField  = new JTextField();
    private JTextField priceField = new JTextField();
    private JTextArea descArea = new JTextArea(3, 20);

    // action buttons for database operations
    private JButton addBtn    = new JButton( "Add" );
    private JButton updateBtn = new JButton( "Save" );
    private JButton deleteBtn = new JButton( "Delete" );
    private JButton clearBtn  = new JButton( "Clear" );

    // mode indicator alerts user if they are editing or creating
    private JLabel modeLabel = new JLabel("🟢 CREATING PACKAGE");

    // defines the table structure and stops user from modifying cells manually
    private DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{ "ID", "Analysis Type", "Description", "Price (€)" }, 0 ) {
        public boolean isCellEditable( int r, int c ) { return false; }
    };
    private JTable table = new JTable( tableModel );
    private int selectedID = -1; // holds the active database id

    public ProductPage() {
        // basic panel setup
        setLayout( new BorderLayout() );
        setBackground( Theme.BG );
        add( Theme.sectionBar( "Analysis Packages" ), BorderLayout.NORTH );

        // sidebar layout logic: we use a borderlayout with the form positioned in the west.
        // the form panel is given a strict fixed width, allowing the table to expand dynamically
        // and fill the rest of the available screen space gracefully.
        JPanel content = new JPanel( new BorderLayout( 15, 0 ) );
        content.setBackground( Theme.BG );
        content.setBorder( new EmptyBorder( 15, 15, 15, 15 ) );
        content.add( buildForm(),  BorderLayout.WEST  );  // anchors form to the left
        content.add( buildTable(), BorderLayout.CENTER ); // table takes remaining space
        add( content, BorderLayout.CENTER );

        // attach event listeners
        addBtn.addActionListener(    new AddHandler() );
        updateBtn.addActionListener( new UpdateHandler() );
        deleteBtn.addActionListener( new DeleteHandler() );
        clearBtn.addActionListener(  new ClearHandler() );
        table.getSelectionModel().addListSelectionListener( new RowHandler() );

        // populate table on launch
        loadProducts();
    }

    // constructs the left-hand sidebar form
    private JPanel buildForm() {
        JPanel card = new JPanel( new BorderLayout() );
        card.setBackground( Theme.WHITE );
        card.setBorder( new LineBorder( Theme.BORDER, 1 ) );
        card.setPreferredSize(new Dimension(320, 0)); // forces the sidebar width constraint

        // boxlayout aligns the form inputs vertically
        JPanel inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setBackground(Theme.WHITE);
        inner.setBorder(new EmptyBorder(15, 15, 15, 15));

        // package name input
        JLabel nameLbl = Theme.label("Package Name:");
        nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(nameLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        Theme.field(typeField);
        typeField.setAlignmentX(Component.LEFT_ALIGNMENT);
        typeField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        inner.add(typeField);
        inner.add(Box.createRigidArea(new Dimension(0, 15)));

        // price input
        JLabel priceLbl = Theme.label("Price (€):");
        priceLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(priceLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        Theme.field(priceField);
        priceField.setAlignmentX(Component.LEFT_ALIGNMENT);
        priceField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        inner.add(priceField);
        inner.add(Box.createRigidArea(new Dimension(0, 15)));

        // description multi-line input
        JLabel descLbl = Theme.label("Package Description:");
        descLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(descLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        descArea.setBackground( Theme.WHITE );
        descArea.setForeground( Theme.TEXT );
        descArea.setCaretColor( Theme.TEXT );
        descArea.setFont( Theme.BODY );
        descArea.setLineWrap(true); // wrap text to next line if it hits the border
        descArea.setWrapStyleWord(true); // dont break words in half when wrapping
        descArea.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        descScroll.setBorder(new LineBorder(Theme.BORDER, 1));
        inner.add(descScroll);

        // button panel using a 2x2 grid format
        JPanel btnPanel = new JPanel(new GridLayout(2, 2, 8, 8));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        // apply theme styling
        Theme.button(addBtn, Theme.BTN_ADD);
        Theme.button(updateBtn, Theme.BTN_UPD);
        Theme.button(deleteBtn, Theme.BTN_DEL);
        Theme.button(clearBtn, Theme.BTN_NEU);
        updateBtn.setEnabled(false); // disable update/delete until a row is selected
        deleteBtn.setEnabled(false);

        btnPanel.add(addBtn);    btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn); btnPanel.add(clearBtn);

        JPanel bottomWrapper = new JPanel(new BorderLayout());
        bottomWrapper.add(btnPanel, BorderLayout.CENTER);

        // context indicator alerts the user to what mode the form is in dynamically
        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        modePanel.setBackground(Theme.WHITE);
        modePanel.setBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER));
        modeLabel.setFont(new Font("Dialog", Font.BOLD, 11));
        modeLabel.setForeground(Theme.BTN_ADD);
        modePanel.add(modeLabel);
        bottomWrapper.add(modePanel, BorderLayout.SOUTH);

        card.add(inner, BorderLayout.CENTER);
        card.add(bottomWrapper, BorderLayout.SOUTH);
        return card;
    }

    // constructs and styles the data table
    private JScrollPane buildTable() {
        Theme.table( table );
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode( ListSelectionModel.SINGLE_SELECTION ); // prevent multi-select bugs
        table.getColumnModel().getColumn(2).setPreferredWidth(250); // allocate more space to description column
        JScrollPane scroll = new JScrollPane( table );
        Theme.scroll( scroll );
        return scroll;
    }

    // retrieves all products from database and populates table
    private void loadProducts() {
        tableModel.setRowCount( 0 ); // flush existing data
        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection(); stmt = conn.createStatement();
            rs = stmt.executeQuery("SELECT product_id, analysis_type, description, price FROM product ORDER BY product_id");

            // loop through result set and construct array objects for the table model
            while ( rs.next() ) {
                String desc = rs.getString("description");
                tableModel.addRow( new Object[]{
                        rs.getInt( "product_id" ),
                        rs.getString( "analysis_type" ),
                        (desc != null) ? desc : "", // handle null descriptions gracefully
                        String.format( "€%.2f", rs.getDouble( "price" ) ) } );
            }
            Theme.stripe( table ); // apply alternating row colors
        } catch ( SQLException ex ) { error( "could not load products:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }
    }

    // executes an sql insert to add a new package
    private void addProduct() {
        if ( !valid() ) return;
        double price = parsePrice();
        if ( price < 0 ) return; // stops execution if price failed to parse
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            // parameterized query prevents sql injection vulnerabilities
            ps   = conn.prepareStatement("INSERT INTO product (analysis_type, description, price) VALUES (?,?,?)");
            ps.setString( 1, typeField.getText().trim() );
            ps.setString( 2, descArea.getText().trim() );
            ps.setDouble( 3, price );
            ps.executeUpdate();

            clearForm(); // reset form to create mode
            loadProducts(); // refresh ui
            JOptionPane.showMessageDialog( this, "new package successfully created!" );
        } catch ( SQLException ex ) { error( "add failed:\n" + ex.getMessage() );
        } finally { close( null, ps, conn ); }
    }

    // executes an sql update to alter an existing package based on the selected id
    private void updateProduct() {
        if ( selectedID == -1 || !valid() ) return;
        double price = parsePrice();
        if ( price < 0 ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement("UPDATE product SET analysis_type=?, description=?, price=? WHERE product_id=?");
            ps.setString( 1, typeField.getText().trim() );
            ps.setString( 2, descArea.getText().trim() );
            ps.setDouble( 3, price );
            ps.setInt(    4, selectedID ); // match where clause to active id
            ps.executeUpdate();

            clearForm();
            loadProducts();
            JOptionPane.showMessageDialog( this, "package #" + selectedID + " updated successfully." );
        } catch ( SQLException ex ) { error( "update failed:\n" + ex.getMessage() );
        } finally { close( null, ps, conn ); }
    }

    // permanently removes a product from the database
    private void deleteProduct() {
        if ( selectedID == -1 ) return;

        // warn user before permanent execution
        int ok = JOptionPane.showConfirmDialog( this,
                "delete package #" + selectedID + "?\nthis will also delete linked purchase history.",
                "confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE );
        if ( ok != JOptionPane.YES_OPTION ) return;

        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement( "DELETE FROM product WHERE product_id=?" );
            ps.setInt( 1, selectedID );
            ps.executeUpdate();

            clearForm();
            loadProducts();
        } catch ( SQLException ex ) { error( "delete failed:\n" + ex.getMessage() );
        } finally { close( null, ps, conn ); }
    }

    // ensures user input is logically sound before attempting sql
    private boolean valid() {
        if ( typeField.getText().trim().isEmpty() ) {
            error( "package name cannot be empty." ); return false;
        }
        return true;
    }

    // safe parsing logic for double values
    private double parsePrice() {
        try {
            double p = Double.parseDouble( priceField.getText().trim() );
            if ( p < 0 ) throw new NumberFormatException( "negative" ); // forces catch block for negative values
            return p;
        } catch ( NumberFormatException ex ) {
            error( "invalid price.\nenter a positive number (e.g. 299.99)" ); return -1;
        }
    }

    // event handler links for buttons
    private class AddHandler    implements ActionListener { public void actionPerformed( ActionEvent e ) { addProduct();    } }
    private class UpdateHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { updateProduct(); } }
    private class DeleteHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { deleteProduct(); } }
    private class ClearHandler  implements ActionListener { public void actionPerformed( ActionEvent e ) { clearForm();     } }

    // dynamic row handler: listens for user clicks on the table. when a row is clicked,
    // it extracts the data from that row, populates the text fields, and switches the ui
    // context from "create mode" into "edit mode" by disabling the add button.
    private class RowHandler implements ListSelectionListener {
        public void valueChanged( ListSelectionEvent e ) {
            if ( e.getValueIsAdjusting() ) return; // ignore intermediate selections
            int row = table.getSelectedRow();
            if ( row == -1 ) return; // do nothing if empty space clicked

            // convert row index guarantees correct data extraction even if user sorted the table columns
            int modelRow = table.convertRowIndexToModel(row);
            selectedID = (int) tableModel.getValueAt( modelRow, 0 );
            typeField.setText( (String) tableModel.getValueAt( modelRow, 1 ) );
            descArea.setText( (String) tableModel.getValueAt( modelRow, 2 ) );
            priceField.setText( tableModel.getValueAt( modelRow, 3 ).toString().replace( "€", "" ).trim() );

            // switch gui state to edit mode
            addBtn.setEnabled( false );
            updateBtn.setEnabled( true );
            deleteBtn.setEnabled( true );
            modeLabel.setText("🔵 EDITING PACKAGE #" + selectedID);
            modeLabel.setForeground(Theme.BTN_UPD);
        }
    }

    // resets form inputs and toggles gui back to creation mode
    private void clearForm() {
        selectedID = -1;
        typeField.setText( "" ); descArea.setText( "" ); priceField.setText( "" );
        table.clearSelection();

        addBtn.setEnabled( true ); updateBtn.setEnabled( false ); deleteBtn.setEnabled( false );
        modeLabel.setText("🟢 CREATING PACKAGE");
        modeLabel.setForeground(Theme.BTN_ADD);
    }

    private void error( String msg ) {
        ErrorLogger.log(msg);
        JOptionPane.showMessageDialog( this, msg, "error", JOptionPane.ERROR_MESSAGE );
    }

    // standardized sql close method to prevent resource leaks
    private void close( ResultSet rs, Statement stmt, Connection conn ) {
        try { if ( rs   != null ) rs.close();  } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
        try { if ( stmt != null ) stmt.close(); } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
        try { if ( conn != null ) conn.close(); } catch ( SQLException e ) { ErrorLogger.log(e.getMessage()); }
    }
}