// konrad skoczylas - c00309030
// description: team management dashboard. handles the creation, reading, updating, and deletion of f1 client teams.

import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;

public class CustomerPage extends JPanel {

    // text fields for capturing user input
    private JTextField nameField  = new JTextField();
    private JTextField emailField = new JTextField();

    // interface buttons tied to database methods
    private JButton addBtn    = new JButton( "Add" );
    private JButton updateBtn = new JButton( "Save" );
    private JButton deleteBtn = new JButton( "Delete" );
    private JButton clearBtn  = new JButton( "Clear" );

    // tracks visual context state for user clarity
    private JLabel modeLabel = new JLabel("🟢 ADDING TEAM");

    // standard table model to display records pulled from sql query
    private DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{ "ID", "Team Name", "Email" }, 0 ) {
        public boolean isCellEditable( int r, int c ) { return false; } // stop direct cell typing
    };
    private JTable table = new JTable( tableModel );

    // variable required to store id when selecting records for update/delete
    private int selectedID = -1;

    public CustomerPage() {
        // configures main outer panel
        setLayout( new BorderLayout() );
        setBackground( Theme.BG );
        add( Theme.sectionBar( "Team Management" ), BorderLayout.NORTH );

        // sets up inner split with sidebar
        JPanel content = new JPanel( new BorderLayout( 15, 0 ) );
        content.setBackground( Theme.BG );
        content.setBorder( new EmptyBorder( 15, 15, 15, 15 ) );
        content.add( buildForm(),  BorderLayout.WEST  );
        content.add( buildTable(), BorderLayout.CENTER );
        add( content, BorderLayout.CENTER );

        // connect java backend logic to frontend buttons
        addBtn.addActionListener(    new AddHandler() );
        updateBtn.addActionListener( new UpdateHandler() );
        deleteBtn.addActionListener( new DeleteHandler() );
        clearBtn.addActionListener(  new ClearHandler() );
        table.getSelectionModel().addListSelectionListener( new RowHandler() );

        // fetch from database immediately upon mounting panel
        loadTeams();
    }

    // constructs vertical sidebar form
    private JPanel buildForm() {
        JPanel card = new JPanel( new BorderLayout() );
        card.setBackground( Theme.WHITE );
        card.setBorder( new LineBorder( Theme.BORDER, 1 ) );
        card.setPreferredSize(new Dimension(320, 0));

        // boxlayout groups components vertically
        JPanel inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setBackground(Theme.WHITE);
        inner.setBorder(new EmptyBorder(15, 15, 15, 15));

        // name input setup
        JLabel nameLbl = Theme.label("Team Name:");
        nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(nameLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        Theme.field(nameField);
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32)); // stop horizontal stretch
        inner.add(nameField);
        inner.add(Box.createRigidArea(new Dimension(0, 15)));

        // email input setup
        JLabel emailLbl = Theme.label("Email:");
        emailLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(emailLbl);
        inner.add(Box.createRigidArea(new Dimension(0, 5)));
        Theme.field(emailField);
        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);
        emailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        inner.add(emailField);

        // vertical glue pushes the buttons neatly to the absolute bottom of the form
        inner.add(Box.createVerticalGlue());

        // layout buttons in uniform grid
        JPanel btnPanel = new JPanel(new GridLayout(2, 2, 8, 8));
        btnPanel.setBackground(Theme.WHITE);
        btnPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        // style and disable contextual buttons by default
        Theme.button(addBtn, Theme.BTN_ADD);
        Theme.button(updateBtn, Theme.BTN_UPD);
        Theme.button(deleteBtn, Theme.BTN_DEL);
        Theme.button(clearBtn, Theme.BTN_NEU);
        updateBtn.setEnabled(false);
        deleteBtn.setEnabled(false);

        btnPanel.add(addBtn);    btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn); btnPanel.add(clearBtn);

        // container for bottom area holding buttons and status string
        JPanel bottomWrapper = new JPanel(new BorderLayout());
        bottomWrapper.add(btnPanel, BorderLayout.CENTER);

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

    // construct table rendering context
    private JScrollPane buildTable() {
        Theme.table( table );
        table.setAutoCreateRowSorter(true); // lets user click column headers to sort
        table.setSelectionMode( ListSelectionModel.SINGLE_SELECTION );
        JScrollPane scroll = new JScrollPane( table );
        Theme.scroll( scroll );
        return scroll;
    }

    // queries the database and populates the table model structure
    private void loadTeams() {
        tableModel.setRowCount( 0 ); // ensures no duplication on refresh
        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection();
            stmt = conn.createStatement();

            // fetches fields explicitly requested
            rs   = stmt.executeQuery("SELECT customer_id, team_name, email FROM customer ORDER BY customer_id");
            while ( rs.next() )
                tableModel.addRow( new Object[]{
                        rs.getInt( "customer_id" ),
                        rs.getString( "team_name" ),
                        rs.getString( "email" ) } );

            Theme.stripe( table ); // refresh aesthetic striping
        } catch ( SQLException ex ) { error( "could not load customers:\n" + ex.getMessage() );
        } finally { close( rs, stmt, conn ); }
    }

    // executes an insert to database safely
    private void addTeam() {
        if ( !valid() ) return; // break execution if basic string tests fail
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement("INSERT INTO customer (team_name, email) VALUES (?,?)");

            // set parameters to avoid standard sql injection vectors
            ps.setString( 1, nameField.getText().trim() );
            ps.setString( 2, emailField.getText().trim() );
            ps.executeUpdate();

            clearForm();
            loadTeams(); // show new entry instantly
        } catch ( SQLException ex ) { error( "add failed:\n" + ex.getMessage() );
        } finally { close( null, ps, conn ); }
    }

    // targets specific selected entry and commits edit changes
    private void updateTeam() {
        if ( selectedID == -1 || !valid() ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement("UPDATE customer SET team_name=?, email=? WHERE customer_id=?");
            ps.setString( 1, nameField.getText().trim() );
            ps.setString( 2, emailField.getText().trim() );
            ps.setInt(    3, selectedID );
            ps.executeUpdate();

            clearForm();
            loadTeams();
        } catch ( SQLException ex ) { error( "update failed:\n" + ex.getMessage() );
        } finally { close( null, ps, conn ); }
    }

    // completely drops row from the database utilizing foreign key cascades
    private void deleteTeam() {
        if ( selectedID == -1 ) return;

        // warn the user due to cascading effects to invoices
        int ok = JOptionPane.showConfirmDialog( this,
                "delete team #" + selectedID + "? linked invoices will also be removed.",
                "confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE );
        if ( ok != JOptionPane.YES_OPTION ) return;

        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement( "DELETE FROM customer WHERE customer_id=?" );
            ps.setInt( 1, selectedID );
            ps.executeUpdate();

            clearForm();
            loadTeams();
        } catch ( SQLException ex ) { error( "delete failed:\n" + ex.getMessage() );
        } finally { close( null, ps, conn ); }
    }

    // email validation logic enforcing basic structural requirements
    private boolean valid() {
        if ( nameField.getText().trim().isEmpty() ) { error( "team name cannot be empty." ); return false; }
        String email = emailField.getText().trim();

        // explicit validation ensures that user input structurally looks like a real email format
        if ( !email.contains( "@" ) || !email.contains( "." ) ) {
            error( "invalid email.\nmust contain '@' and '.'  (e.g. team@f1.com)" ); return false;
        }
        return true;
    }

    // linking interfaces between components
    private class AddHandler    implements ActionListener { public void actionPerformed( ActionEvent e ) { addTeam();    } }
    private class UpdateHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { updateTeam(); } }
    private class DeleteHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { deleteTeam(); } }
    private class ClearHandler  implements ActionListener { public void actionPerformed( ActionEvent e ) { clearForm();  } }

    // selection listener monitors table row focus changes
    private class RowHandler implements ListSelectionListener {
        public void valueChanged( ListSelectionEvent e ) {
            if ( e.getValueIsAdjusting() ) return;
            int row = table.getSelectedRow();
            if ( row == -1 ) return; // exit early if clearing table selection

            // match visually sorted row index to actual data model index
            int modelRow = table.convertRowIndexToModel(row);

            selectedID = (int) tableModel.getValueAt( modelRow, 0 );
            nameField.setText(    (String) tableModel.getValueAt( modelRow, 1 ) );
            emailField.setText(   (String) tableModel.getValueAt( modelRow, 2 ) );

            // disable add logic to force the user to save/update explicitly
            addBtn.setEnabled( false );
            updateBtn.setEnabled( true );
            deleteBtn.setEnabled( true );
            modeLabel.setText("🔵 EDITING TEAM #" + selectedID);
            modeLabel.setForeground(Theme.BTN_UPD);
        }
    }

    // clear the form after successful inserts or when cancelled
    private void clearForm() {
        selectedID = -1; // resets stored id
        nameField.setText( "" ); emailField.setText( "" );
        table.clearSelection();

        // visually return to baseline operational state
        addBtn.setEnabled( true ); updateBtn.setEnabled( false ); deleteBtn.setEnabled( false );
        modeLabel.setText("🟢 ADDING TEAM");
        modeLabel.setForeground(Theme.BTN_ADD);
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