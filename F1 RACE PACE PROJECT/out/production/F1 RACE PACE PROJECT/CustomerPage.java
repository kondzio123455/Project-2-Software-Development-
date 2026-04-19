import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;

/*
 * CustomerPage — Teams tab
 * Full CRUD for the 'team' table.
 *
 * DB table: team ( team_id, team_name, base_country, email )
 *
 * Swing components: JTextField, JButton, JTable, JScrollPane, JLabel, JOptionPane
 * Error handling: empty field check, basic email format validation, SQLException
 */
public class CustomerPage extends JPanel {

    private JTextField nameField    = new JTextField( 22 );
    private JTextField countryField = new JTextField( 14 );
    private JTextField emailField   = new JTextField( 22 );

    private JButton addBtn    = new JButton( "Add" );
    private JButton updateBtn = new JButton( "Update" );
    private JButton deleteBtn = new JButton( "Delete" );
    private JButton clearBtn  = new JButton( "Clear" );

    private DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{ "ID", "Team Name", "Country", "Email" }, 0 ) {
        public boolean isCellEditable( int r, int c ) { return false; }
    };
    private JTable table = new JTable( tableModel );

    private int selectedID = -1;

    public CustomerPage() {
        setLayout( new BorderLayout() );
        setBackground( Theme.BG );

        add( Theme.sectionBar( "Team Management" ), BorderLayout.NORTH );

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

        loadTeams();
    }

    // ── form ──────────────────────────────────────────────────────────────────
    private JPanel buildForm() {
        JPanel card = new JPanel( new BorderLayout() );
        card.setBackground( Theme.WHITE );
        card.setBorder( new LineBorder( Theme.BORDER, 1 ) );

        JPanel grid = new JPanel( new GridLayout( 3, 2, 6, 6 ) );
        grid.setBackground( Theme.WHITE );
        grid.setBorder( new EmptyBorder( 12, 14, 12, 14 ) );

        Theme.field( nameField );
        Theme.field( countryField );
        Theme.field( emailField );

        grid.add( Theme.label( "Team Name:" ) );    grid.add( nameField );
        grid.add( Theme.label( "Base Country:" ) ); grid.add( countryField );
        grid.add( Theme.label( "Email:" ) );        grid.add( emailField );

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

        JLabel hint = Theme.label( "  Click a row to edit" );
        hint.setFont( Theme.SMALL );
        hint.setForeground( Theme.MUTED );

        btnRow.add( addBtn );    btnRow.add( updateBtn );
        btnRow.add( deleteBtn ); btnRow.add( clearBtn );
        btnRow.add( hint );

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

    private void loadTeams() {
        tableModel.setRowCount( 0 );
        Connection conn = null; Statement stmt = null; ResultSet rs = null;
        try {
            conn = DBConfig.getConnection();
            stmt = conn.createStatement();
            rs   = stmt.executeQuery(
                    "SELECT team_id, team_name, base_country, email FROM team ORDER BY team_id" );
            while ( rs.next() )
                tableModel.addRow( new Object[]{
                        rs.getInt(    "team_id" ),
                        rs.getString( "team_name" ),
                        rs.getString( "base_country" ),
                        rs.getString( "email" ) } );
            Theme.stripe( table );
        } catch ( SQLException ex ) {
            error( "Could not load teams:\n" + ex.getMessage() );
        } finally {
            close( rs, stmt, conn );
        }
    }

    private void addTeam() {
        if ( !valid() ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "INSERT INTO team (team_name, base_country, email) VALUES (?,?,?)" );
            ps.setString( 1, nameField.getText().trim() );
            ps.setString( 2, countryField.getText().trim() );
            ps.setString( 3, emailField.getText().trim() );
            ps.executeUpdate();
            clearForm(); loadTeams();
            JOptionPane.showMessageDialog( this, "Team added." );
        } catch ( SQLException ex ) {
            error( "Add failed:\n" + ex.getMessage() );
        } finally {
            close( null, ps, conn );
        }
    }

    private void updateTeam() {
        if ( selectedID == -1 || !valid() ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement(
                    "UPDATE team SET team_name=?, base_country=?, email=? WHERE team_id=?" );
            ps.setString( 1, nameField.getText().trim() );
            ps.setString( 2, countryField.getText().trim() );
            ps.setString( 3, emailField.getText().trim() );
            ps.setInt(    4, selectedID );
            ps.executeUpdate();
            clearForm(); loadTeams();
            JOptionPane.showMessageDialog( this, "Team updated." );
        } catch ( SQLException ex ) {
            error( "Update failed:\n" + ex.getMessage() );
        } finally {
            close( null, ps, conn );
        }
    }

    private void deleteTeam() {
        if ( selectedID == -1 ) return;
        int ok = JOptionPane.showConfirmDialog( this,
                "Delete team #" + selectedID + "? Linked invoices will also be removed.",
                "Confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE );
        if ( ok != JOptionPane.YES_OPTION ) return;
        Connection conn = null; PreparedStatement ps = null;
        try {
            conn = DBConfig.getConnection();
            ps   = conn.prepareStatement( "DELETE FROM team WHERE team_id=?" );
            ps.setInt( 1, selectedID );
            ps.executeUpdate();
            clearForm(); loadTeams();
        } catch ( SQLException ex ) {
            error( "Delete failed:\n" + ex.getMessage() );
        } finally {
            close( null, ps, conn );
        }
    }

    // ── validation ────────────────────────────────────────────────────────────

    private boolean valid() {
        if ( nameField.getText().trim().isEmpty() ) {
            error( "Team name cannot be empty." ); return false;
        }
        String email = emailField.getText().trim();
        // basic email check — must contain @ and a dot
        if ( !email.contains( "@" ) || !email.contains( "." ) ) {
            error( "Invalid email.\nMust contain '@' and '.'  (e.g. team@f1.com)" );
            return false;
        }
        return true;
    }

    // ── inner classes ─────────────────────────────────────────────────────────

    private class AddHandler    implements ActionListener { public void actionPerformed( ActionEvent e ) { addTeam();    } }
    private class UpdateHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { updateTeam(); } }
    private class DeleteHandler implements ActionListener { public void actionPerformed( ActionEvent e ) { deleteTeam(); } }
    private class ClearHandler  implements ActionListener { public void actionPerformed( ActionEvent e ) { clearForm();  } }

    private class RowHandler implements ListSelectionListener {
        public void valueChanged( ListSelectionEvent e ) {
            if ( e.getValueIsAdjusting() ) return;
            int row = table.getSelectedRow();
            if ( row == -1 ) return;
            selectedID = (int) tableModel.getValueAt( row, 0 );
            nameField.setText(    (String) tableModel.getValueAt( row, 1 ) );
            countryField.setText( (String) tableModel.getValueAt( row, 2 ) );
            emailField.setText(   (String) tableModel.getValueAt( row, 3 ) );
            addBtn.setEnabled( false );
            updateBtn.setEnabled( true );
            deleteBtn.setEnabled( true );
        }
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private void clearForm() {
        selectedID = -1;
        nameField.setText( "" ); countryField.setText( "" ); emailField.setText( "" );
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

} // end class CustomerPage
