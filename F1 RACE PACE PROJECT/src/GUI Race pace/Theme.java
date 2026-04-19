// konrad skoczylas - c00309030
// description: custom ui manager class that globally alters the look and feel of the application to adhere to an f1-style dark theme.

import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.plaf.basic.BasicComboBoxUI;

public class Theme {

    // ── f1 premium colours ───────────────────────────────────────────────────
    // central color palette establishing the primary dark mode aesthetics of the application
    static final Color BG        = new Color( 245, 245, 247 );
    static final Color WHITE     = Color.WHITE;
    static final Color BORDER    = new Color( 210, 210, 215 );
    static final Color HEADER_BG = new Color(  21,  21,  30 );
    static final Color ACCENT    = new Color( 225,   6,   0 );
    static final Color TEXT      = new Color(  21,  21,  30 );
    static final Color MUTED     = new Color( 110, 110, 120 );
    static final Color ROW_ALT   = new Color( 250, 250, 252 );
    static final Color SEL       = new Color( 255, 230, 230 );
    static final Color SEL_FG    = new Color( 225,   6,   0 );

    // interaction context colors defining function
    static final Color BTN_ADD   = new Color( 225,   6,   0 );
    static final Color BTN_UPD   = new Color(  40,  40,  50 );
    static final Color BTN_DEL   = new Color( 185,  30,  30 );
    static final Color BTN_NEU   = new Color( 120, 120, 130 );

    // standard font sizes establishing typographic consistency across all views
    static final Font TITLE  = new Font( "Dialog", Font.BOLD,  15 );
    static final Font HEADER = new Font( "Dialog", Font.BOLD,  12 );
    static final Font BODY   = new Font( "Dialog", Font.PLAIN, 13 );
    static final Font SMALL  = new Font( "Dialog", Font.PLAIN, 11 );
    static final Font MONO   = new Font( "Monospaced", Font.PLAIN, 13 );

    // helper method to style buttons uniformly applying specific functional contexts
    static void button( JButton b, Color bg ) {
        b.setBackground( bg );
        b.setForeground( Color.WHITE );
        b.setFont( HEADER );
        b.setFocusPainted( false );
        b.setBorderPainted( false );
        b.setOpaque( true );
        b.setCursor( Cursor.getPredefinedCursor( Cursor.HAND_CURSOR ) );
        b.setPreferredSize( new Dimension( 110, 30 ) );
    }

    // customizes standard text entry parameters enforcing minimal borders
    static void field( JTextField f ) {
        f.setBackground( WHITE );
        f.setForeground( TEXT );
        f.setCaretColor( TEXT );
        f.setFont( BODY );
        f.setBorder( new CompoundBorder(
                new LineBorder( BORDER, 1 ),
                new EmptyBorder( 4, 8, 4, 8 ) ) );
    }

    // builds dropdown formatting overrides specifically targeting graphic incompatibilities
    static void combo( JComboBox<String> c ) {
        c.setBackground( WHITE );
        c.setForeground( TEXT );
        c.setFont( BODY );
        c.setOpaque( true );

        // the nuclear option: this strips native windows graphics from the dropdowns.
        // windows forces its own styling by default, so we override it with a basic ui
        // to guarantee our custom dark text renders correctly.
        c.setUI(new BasicComboBoxUI());

        c.setBorder( new CompoundBorder(
                new LineBorder( BORDER, 1 ),
                new EmptyBorder( 2, 5, 2, 5 ) ) );

        // rendering customization ensuring text contrast when focused
        c.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                Component comp = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (isSelected) {
                    comp.setBackground(SEL);
                    comp.setForeground(SEL_FG);
                } else {
                    comp.setBackground(WHITE);
                    comp.setForeground(TEXT);
                }
                return comp;
            }
        });
    }

    // sets non-editable output rules for monospaced text segments
    static void area( JTextArea a ) {
        a.setBackground( WHITE );
        a.setForeground( TEXT );
        a.setCaretColor( TEXT );
        a.setFont( MONO );
        a.setBorder( new EmptyBorder( 8, 10, 8, 10 ) );
        a.setEditable( false ); // text areas used solely for calculation reports
    }

    // establishes the central rendering rules governing table creation
    static void table( JTable t ) {
        t.setBackground( WHITE );
        t.setForeground( TEXT );
        t.setFont( BODY );
        t.setGridColor( BORDER );
        t.setRowHeight( 26 );
        t.setShowHorizontalLines( true );
        t.setShowVerticalLines( false );
        t.setFillsViewportHeight( true );
        t.setSelectionBackground( SEL );
        t.setSelectionForeground( SEL_FG );
        t.setOpaque(true);

        JTableHeader h = t.getTableHeader();
        h.setOpaque(true);

        // table header nuclear option: overwrites the native windows blue gradient
        // and strictly forces our carbon black and white styling across all table headers.
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBackground(HEADER_BG);
                setForeground(Color.WHITE);
                setFont(HEADER);
                setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
                return this; // returns modified element replacing default windows theme
            }
        });
    }

    // wraps table scroll logic to override default boundary coloring
    static void scroll( JScrollPane s ) {
        s.setBorder( new LineBorder( BORDER, 1 ) );
        s.getViewport().setBackground( WHITE );
    }

    // renders specific ui segment headers utilizing full width background coloring
    static JPanel sectionBar( String title ) {
        JPanel bar = new JPanel( new FlowLayout( FlowLayout.LEFT, 12, 10 ) );
        bar.setBackground( HEADER_BG );

        JLabel lbl = new JLabel( title.toUpperCase() );
        lbl.setFont( TITLE );
        lbl.setForeground( Color.WHITE );
        bar.add( lbl );

        JPanel outer = new JPanel( new BorderLayout() );
        outer.setBackground( HEADER_BG );
        outer.add( bar, BorderLayout.CENTER );

        // colored accent line separating the header block visually from main panel
        JPanel line = new JPanel();
        line.setBackground( ACCENT );
        line.setPreferredSize( new Dimension( 0, 3 ) );
        outer.add( line, BorderLayout.SOUTH );

        return outer;
    }

    // standardized static font logic ensuring uniform application styling
    static JLabel label( String text ) {
        JLabel l = new JLabel( text );
        l.setFont( BODY );
        l.setForeground( TEXT );
        return l;
    }

    // links striping capability targeting specific column bounds
    static void stripe( JTable t ) {
        StripeRenderer r = new StripeRenderer();
        for ( int i = 0; i < t.getColumnCount(); i++ )
            t.getColumnModel().getColumn( i ).setCellRenderer( r );
    }

    // custom striping logic: iterates through rows and alternates the background color
    // to improve table readability for large datasets.
    static class StripeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object val, boolean sel, boolean focus, int row, int col ) {
            super.getTableCellRendererComponent( t, val, sel, focus, row, col );

            if ( sel ) {
                setBackground( SEL );
                setForeground( SEL_FG );
            } else {
                setBackground( row % 2 == 0 ? WHITE : ROW_ALT ); // alternating parity algorithm applies alternating shade
                setForeground( TEXT );
            }
            setBorder( new EmptyBorder( 0, 8, 0, 8 ) );
            setFont( BODY );
            return this;
        }
    }
}