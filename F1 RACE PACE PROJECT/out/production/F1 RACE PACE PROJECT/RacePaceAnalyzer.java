import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;

/*
 * RacePaceAnalyzer — Main window
 *
 * Four tabs:
 *   Teams     — CRUD for F1 teams  (satisfies 'Customer' requirement)
 *   Products  — CRUD for analysis packages
 *   Purchases — Create / delete invoices with INNER JOIN
 *   Analysis  — Race pace / lap data analysis with CSV import
 */
public class RacePaceAnalyzer extends JFrame {

    public RacePaceAnalyzer() {
        setTitle( "F1 Race Pace Analyzer" );
        setSize( 1050, 680 );
        setMinimumSize( new Dimension( 800, 520 ) );
        setDefaultCloseOperation( JFrame.EXIT_ON_CLOSE );
        setLocationRelativeTo( null );
        getContentPane().setBackground( Theme.BG );

        add( buildHeader(), BorderLayout.NORTH  );
        add( buildTabs(),   BorderLayout.CENTER );

        setVisible( true );
    }

    // ── header ────────────────────────────────────────────────────────────────
    private JPanel buildHeader() {
        JPanel outer = new JPanel( new BorderLayout() );
        outer.setBackground( Theme.HEADER_BG );

        JPanel inner = new JPanel( new FlowLayout( FlowLayout.LEFT, 16, 12 ) );
        inner.setBackground( Theme.HEADER_BG );

        JLabel title = new JLabel( "F1 Race Pace Analyzer" );
        title.setFont( new Font( "Dialog", Font.BOLD, 20 ) );
        title.setForeground( Color.WHITE );

        JLabel sub = new JLabel( "  |  OOSD Project — SETU Carlow" );
        sub.setFont( Theme.BODY );
        sub.setForeground( Theme.MUTED );

        inner.add( title );
        inner.add( sub );

        // red accent line at bottom
        JPanel line = new JPanel();
        line.setBackground( Theme.ACCENT );
        line.setPreferredSize( new Dimension( 0, 3 ) );

        outer.add( inner, BorderLayout.CENTER );
        outer.add( line,  BorderLayout.SOUTH );
        return outer;
    }

    // ── tabs ──────────────────────────────────────────────────────────────────
    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont( Theme.HEADER );
        tabs.setBackground( Theme.BG );

        tabs.addTab( "Teams",     new CustomerPage() );
        tabs.addTab( "Products",  new ProductPage()  );
        tabs.addTab( "Purchases", new InvoicePage()  );
        tabs.addTab( "Analysis",  new AnalysisPage() );

        return tabs;
    }

    // ── main ──────────────────────────────────────────────────────────────────
    public static void main( String[] args ) {
        try {
            UIManager.setLookAndFeel( UIManager.getSystemLookAndFeelClassName() );
        } catch ( Exception ex ) {
            System.err.println( ex.getMessage() );
        }
        SwingUtilities.invokeLater( new Runnable() {
            public void run() { new RacePaceAnalyzer(); }
        } );
    }

} // end class RacePaceAnalyzer
