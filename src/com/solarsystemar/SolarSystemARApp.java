package com.solarsystemar;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/**
 * Main Entry Point for the 100% Pure Java Deep Space 3D Solar System Explorer & Astrophysics Lab.
 * Responsive layout:
 *  - Desktop (>= 820px wide): 3D Deep Space Canvas left + 4-Tab Learning Hub docked right
 *  - Mobile  (<  820px wide): 3D Deep Space Canvas top  + 4-Tab Learning Hub stacked bottom
 *  - Includes a one-click Panel Toggle so mobile & desktop users can go full-screen 3D anytime.
 */
public class SolarSystemARApp extends JFrame {

    private static final Color BG_DARK = new Color(10, 16, 28);
    private static final Color PANEL_BG = new Color(14, 22, 38);
    private static final Color ACCENT = new Color(0, 232, 255);
    private static final Color TEXT_MAIN = new Color(232, 242, 252);

    private final List<PlanetData> planets;
    private final SolarSystemCanvas canvas;
    private final PlanetInfoPanel learningHub;
    private final JPanel mainContainer = new JPanel(new BorderLayout());
    private JButton tourBtn;
    private JButton togglePanelBtn;

    private boolean isMobileLayout = false;
    private boolean panelVisible = true;

    public SolarSystemARApp() {
        super("Interactive 3D Solar System Explorer & Astrophysics Lab — Pure Java");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int initW = Math.min(1280, Math.max(360, screen.width));
        int initH = Math.min(780, Math.max(560, screen.height));
        setSize(initW, initH);
        setMinimumSize(new Dimension(360, 520));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout());

        planets = PlanetData.createSolarSystem();

        final PlanetInfoPanel[] hubHolder = new PlanetInfoPanel[1];
        canvas = new SolarSystemCanvas(planets, p -> {
            if (hubHolder[0] != null) hubHolder[0].showPlanet(p);
        });
        learningHub = new PlanetInfoPanel(planets, canvas);
        hubHolder[0] = learningHub;

        mainContainer.setBackground(BG_DARK);
        add(buildResponsiveTopBar(), BorderLayout.NORTH);
        add(mainContainer, BorderLayout.CENTER);

        applyResponsiveLayout(true);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout(false);
            }
        });

        learningHub.showPlanet(null);
    }

    private void applyResponsiveLayout(boolean force) {
        int w = getWidth();
        int h = getHeight();
        boolean mobile = (w < 820);

        if (!force && mobile == isMobileLayout) {
            if (mobile && panelVisible) {
                learningHub.setPreferredSize(new Dimension(w, Math.max(240, (int) (h * 0.46))));
                mainContainer.revalidate();
            }
            return;
        }
        isMobileLayout = mobile;

        mainContainer.removeAll();
        mainContainer.add(canvas, BorderLayout.CENTER);

        if (panelVisible) {
            if (mobile) {
                learningHub.setPreferredSize(new Dimension(w, Math.max(240, (int) (h * 0.46))));
                learningHub.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0, 232, 255, 75)));
                mainContainer.add(learningHub, BorderLayout.SOUTH);
            } else {
                learningHub.setPreferredSize(new Dimension(370, 0));
                learningHub.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(0, 232, 255, 75)));
                mainContainer.add(learningHub, BorderLayout.EAST);
            }
        }
        mainContainer.revalidate();
        mainContainer.repaint();
    }

    private JComponent buildResponsiveTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 6));
        bar.setBackground(PANEL_BG);

        JLabel brand = new JLabel(" DEEP SPACE LAB ");
        brand.setFont(new Font("SansSerif", Font.BOLD, 12));
        brand.setForeground(ACCENT);
        bar.add(brand);

        for (PlanetData p : planets) {
            JButton btn = createStyledButton(p.name, false);
            btn.addActionListener(e -> canvas.selectPlanet(p, true));
            bar.add(btn);
        }

        bar.add(Box.createHorizontalStrut(6));

        tourBtn = createStyledButton("Guided Tour", true);
        tourBtn.addActionListener(e -> {
            canvas.toggleTour();
            tourBtn.setText(canvas.isTourActive() ? "Stop Tour" : "Guided Tour");
        });
        bar.add(tourBtn);

        JButton resetBtn = createStyledButton("Reset", false);
        resetBtn.addActionListener(e -> {
            canvas.resetView();
            tourBtn.setText("Guided Tour");
        });
        bar.add(resetBtn);

        togglePanelBtn = createStyledButton("Hide Lab", false);
        togglePanelBtn.addActionListener(e -> {
            panelVisible = !panelVisible;
            togglePanelBtn.setText(panelVisible ? "Hide Lab" : "Show Lab");
            applyResponsiveLayout(true);
        });
        bar.add(togglePanelBtn);

        // Horizontal scroll pane so mobile screens stay a clean single-row bar without wrapping
        JScrollPane topScroll = new JScrollPane(bar);
        topScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        topScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        topScroll.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0, 232, 255, 65)));
        topScroll.getViewport().setBackground(PANEL_BG);
        topScroll.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 6));
        return topScroll;
    }

    private JButton createStyledButton(String text, boolean highlight) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setForeground(highlight ? BG_DARK : TEXT_MAIN);
        b.setBackground(highlight ? ACCENT : new Color(24, 38, 64));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(highlight ? ACCENT : new Color(0, 232, 255, 85)),
            new EmptyBorder(5, 8, 5, 8)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}
            SolarSystemARApp app = new SolarSystemARApp();
            app.setVisible(true);
        });
    }
}
