import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

/*
 * Theme — clean light theme
 * Simple white/grey palette, easy to read, nothing flashy.
 */
public class Theme {

    // ── colours ───────────────────────────────────────────────────────────────
    static final Color BG        = new Color( 245, 245, 245 ); // page background
    static final Color WHITE     = Color.WHITE;
    static final Color BORDER    = new Color( 210, 210, 210 );
    static final Color HEADER_BG = new Color(  30,  30,  30 ); // black header
    static final Color ACCENT    = new Color( 220,  30,  30 ); // red accent line
    static final Color TEXT      = new Color(  30,  30,  30 );
    static final Color MUTED     = new Color( 110, 110, 110 );
    static final Color ROW_ALT   = new Color( 250, 250, 252 );
    static final Color SEL       = new Color( 220, 235, 255 );
    static final Color SEL_FG    = new Color(  20,  20,  80 );
    static final Color BTN_ADD   = new Color(  40, 120,  40 );
    static final Color BTN_UPD   = new Color(  30,  90, 180 );
    static final Color BTN_DEL   = new Color( 185,  30,  30 );
    static final Color BTN_NEU   = new Color(  90,  90,  90 );

    // ── fonts ─────────────────────────────────────────────────────────────────
    static final Font TITLE  = new Font( "Dialog", Font.BOLD,  15 );
    static final Font HEADER = new Font( "Dialog", Font.BOLD,  12 );
    static final Font BODY   = new Font( "Dialog", Font.PLAIN, 13 );
    static final Font SMALL  = new Font( "Dialog", Font.PLAIN, 11 );
    static final Font MONO   = new Font( "Monospaced", Font.PLAIN, 13 );

    // ── button ────────────────────────────────────────────────────────────────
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

    // ── text field ────────────────────────────────────────────────────────────
    static void field( JTextField f ) {
        f.setBackground( WHITE );
        f.setForeground( TEXT );
        f.setFont( BODY );
        f.setBorder( new CompoundBorder(
                new LineBorder( BORDER, 1 ),
                new EmptyBorder( 4, 8, 4, 8 ) ) );
    }

    // ── combo box ─────────────────────────────────────────────────────────────
    static void combo( JComboBox c ) {
        c.setBackground( WHITE );
        c.setForeground( TEXT );
        c.setFont( BODY );
    }

    // ── text area ─────────────────────────────────────────────────────────────
    static void area( JTextArea a ) {
        a.setBackground( WHITE );
        a.setForeground( TEXT );
        a.setFont( MONO );
        a.setBorder( new EmptyBorder( 8, 10, 8, 10 ) );
        a.setEditable( false );
    }

    // ── table ─────────────────────────────────────────────────────────────────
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

        JTableHeader h = t.getTableHeader();
        h.setBackground( HEADER_BG );
        h.setForeground( Color.WHITE );
        h.setFont( HEADER );
        h.setBorder( BorderFactory.createEmptyBorder() );
    }

    // ── scroll pane ───────────────────────────────────────────────────────────
    static void scroll( JScrollPane s ) {
        s.setBorder( new LineBorder( BORDER, 1 ) );
        s.getViewport().setBackground( WHITE );
    }

    // ── section header ────────────────────────────────────────────────────────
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

        // thin red accent line at bottom
        JPanel line = new JPanel();
        line.setBackground( ACCENT );
        line.setPreferredSize( new Dimension( 0, 3 ) );
        outer.add( line, BorderLayout.SOUTH );

        return outer;
    }

    // ── label ─────────────────────────────────────────────────────────────────
    static JLabel label( String text ) {
        JLabel l = new JLabel( text );
        l.setFont( BODY );
        l.setForeground( TEXT );
        return l;
    }

    // ── re-apply alternating rows ─────────────────────────────────────────────
    static void stripe( JTable t ) {
        StripeRenderer r = new StripeRenderer();
        for ( int i = 0; i < t.getColumnCount(); i++ )
            t.getColumnModel().getColumn( i ).setCellRenderer( r );
    }

    static class StripeRenderer extends DefaultTableCellRenderer {
        public Component getTableCellRendererComponent(
                JTable t, Object val, boolean sel, boolean focus, int row, int col ) {
            super.getTableCellRendererComponent( t, val, sel, focus, row, col );
            if ( sel ) {
                setBackground( SEL );
                setForeground( SEL_FG );
            } else {
                setBackground( row % 2 == 0 ? WHITE : ROW_ALT );
                setForeground( TEXT );
            }
            setBorder( new EmptyBorder( 0, 8, 0, 8 ) );
            setFont( BODY );
            return this;
        }
    }

} // end class Theme
