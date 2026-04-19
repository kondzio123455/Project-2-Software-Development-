// konrad skoczylas - c00309030
// description: the main application entry point. handles frame initialization, loads custom graphics, and enforces global look-and-feel logic.

import java.awt.*;
import java.io.File;
import javax.swing.*;

public class RacePaceAnalyzer extends JFrame {

    // core initialization block establishing application constraints
    public RacePaceAnalyzer() {
        setTitle( "F1 Race Pace Analyzer " );
        setSize( 1050, 680 ); // defines optimal application aspect ratio
        setMinimumSize( new Dimension( 800, 520 ) ); // enforces minimum size constraint
        setDefaultCloseOperation( JFrame.EXIT_ON_CLOSE );
        setLocationRelativeTo( null ); // centers execution frame immediately upon creation
        getContentPane().setBackground( Theme.BG );

        add( buildHeader(), BorderLayout.NORTH  );
        add( buildTabs(),   BorderLayout.CENTER );

        setVisible( true );
    }

    // construct top banner identifying the project context
    private JPanel buildHeader() {
        JPanel outer = new JPanel( new BorderLayout() );
        outer.setBackground( Theme.HEADER_BG );

        JPanel inner = new JPanel( new FlowLayout( FlowLayout.LEFT, 16, 12 ) );
        inner.setBackground( Theme.HEADER_BG );

        // image handler: checks safely if the image exists before loading
        // to prevent the application from crashing if logo.png is unattached
        File logoFile = new File("logo.png");
        if (logoFile.exists()) {
            ImageIcon logoIcon = new ImageIcon(new ImageIcon("logo.png").getImage().getScaledInstance(100, 25, Image.SCALE_SMOOTH));
            JLabel logoLabel = new JLabel(logoIcon);
            inner.add(logoLabel);
        }

        JLabel title = new JLabel( "F1 RACE PACE ANALYZER" );
        title.setFont( new Font( "Segoe UI", Font.BOLD, 22 ) );
        title.setForeground( Color.WHITE );

        JLabel sub = new JLabel( "  |  OOSD Project — SETU Carlow" );
        sub.setFont( Theme.BODY );
        sub.setForeground( Theme.MUTED );

        inner.add( title );
        inner.add( sub );

        JPanel line = new JPanel();
        line.setBackground( Theme.ACCENT ); // red separator stripe
        line.setPreferredSize( new Dimension( 0, 4 ) );

        outer.add( inner, BorderLayout.CENTER );
        outer.add( line,  BorderLayout.SOUTH );
        return outer;
    }

    // defines central view swapping context
    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont( Theme.HEADER );
        tabs.setBackground( Theme.BG );

        // checks independently if graphic icon exists
        ImageIcon tabIcon = null;
        if (new File("icon.png").exists()) {
            tabIcon = new ImageIcon(new ImageIcon("icon.png").getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH));
        }

        // binds string identifiers to their respective panel classes and assigns contextual descriptions
        tabs.addTab( "Teams",     tabIcon, new CustomerPage(), "manage f1 teams and their contact details" );
        tabs.addTab( "Products",  tabIcon, new ProductPage(),  "manage the analysis packages available for purchase" );
        tabs.addTab( "Purchases", tabIcon, new InvoicePage(),  "create and view team purchase history" );
        tabs.addTab( "Analysis",  tabIcon, new AnalysisPage(), "view and analyze telemetry lap data" );

        return tabs;
    }

    // main thread entry logic handling system calls
    public static void main( String[] args ) {
        try {
            UIManager.setLookAndFeel( UIManager.getSystemLookAndFeelClassName() );

            // global bug fix: these uimanager instructions force java to ignore default windows
            // colours for dropdown lists and lists and instead utilize our custom theme.
            // without this, windows applies incorrect background elements making text invisible.
            UIManager.put("ComboBox.background", Theme.WHITE);
            UIManager.put("ComboBox.foreground", Theme.TEXT);
            UIManager.put("ComboBox.selectionBackground", Theme.SEL);
            UIManager.put("ComboBox.selectionForeground", Theme.SEL_FG);

            UIManager.put("List.background", Theme.WHITE);
            UIManager.put("List.foreground", Theme.TEXT);
            UIManager.put("List.selectionBackground", Theme.SEL);
            UIManager.put("List.selectionForeground", Theme.SEL_FG);

        } catch ( Exception ex ) {
            ErrorLogger.log(ex.getMessage());
        }

        // instantiates application within strict ui thread confines protecting execution state
        SwingUtilities.invokeLater( new Runnable() {
            public void run() { new RacePaceAnalyzer(); }
        } );
    }
}