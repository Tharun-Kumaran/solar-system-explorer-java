package com.solarsystemar;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Responsive 4-Tab Astronomy & Astrophysics Learning Hub.
 * Uses custom dark-themed tab buttons and a ScrollablePanel (tracks viewport width)
 * so text, telemetry, charts, and quizzes NEVER clip on desktop OR mobile widths.
 */
public class PlanetInfoPanel extends JPanel {

    private static final Color BG_DARK = new Color(10, 16, 28);
    private static final Color CARD_BG = new Color(16, 26, 46);
    private static final Color BORDER_CYAN = new Color(0, 215, 245, 75);
    private static final Color ACCENT = new Color(0, 232, 255);
    private static final Color GREEN = new Color(65, 240, 145);
    private static final Color GOLD = new Color(255, 205, 75);
    private static final Color TEXT_MAIN = new Color(232, 242, 252);
    private static final Color TEXT_MUTED = new Color(148, 178, 208);

    private final List<PlanetData> planets;
    private final SolarSystemCanvas canvas;
    private PlanetData currentPlanet = null;

    // Custom tab bar + CardLayout
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);
    private final JButton[] tabButtons = new JButton[4];
    private final String[] tabNames = {"Inspect", "Compare", "Physics", "Quiz"};

    // Tab 1: Inspect widgets
    private final JLabel titleLabel = new JLabel("VR SOLAR SYSTEM LAB");
    private final JLabel typeLabel = new JLabel("Heliocentric Deep Space Overview");
    private final JLabel distVal = new JLabel("—");
    private final JLabel lightVal = new JLabel("—");
    private final JLabel periodVal = new JLabel("—");
    private final JLabel speedVal = new JLabel("—");
    private final JLabel gravVal = new JLabel("—");
    private final JLabel escapeVal = new JLabel("—");
    private final JLabel tiltVal = new JLabel("—");
    private final JLabel tempVal = new JLabel("—");
    private final JTextArea atmArea = makeWrappedArea(TEXT_MAIN, CARD_BG, new Font("SansSerif", Font.PLAIN, 11));
    private final JTextArea takeawayArea = makeWrappedArea(GREEN, new Color(13, 36, 42), new Font("SansSerif", Font.BOLD, 11));
    private final SwatchPanel swatch = new SwatchPanel();
    private final JSpinner earthWeightSpinner = new JSpinner(new SpinnerNumberModel(65, 10, 250, 5));
    private final JLabel calcResultLabel = new JLabel("Select a planet to calculate");

    // Tab 2: Compare widgets
    private JComboBox<String> compA;
    private JComboBox<String> compB;
    private CompareChartPanel compareChart;

    // Tab 4: Missions & Quiz state
    private int missionIndex = 0;
    private int missionsDone = 0;
    private JLabel missionStatusLbl;
    private JTextArea missionPromptArea;
    private JTextArea missionFeedbackArea;

    private static class Mission {
        final String targetName, prompt, learningNote;
        Mission(String t, String p, String n) { targetName = t; prompt = p; learningNote = n; }
    }
    private final Mission[] missions = new Mission[]{
        new Mission("Earth", "Mission 1: Click the planet orbiting inside the Goldilocks Habitable Zone with liquid water oceans.", "Correct! At 1.00 AU, Earth receives the right solar energy for liquid water."),
        new Mission("Venus", "Mission 2: Click the hottest planet (465°C) caused by a runaway CO2 greenhouse effect.", "Correct! Venus is hotter than Mercury because its 96.5% CO2 atmosphere traps heat."),
        new Mission("Jupiter", "Mission 3: Click the gas giant with the strongest surface gravity (24.79 m/s²) and Great Red Spot.", "Correct! Jupiter's massive gravity gives it an escape velocity of 59.5 km/s."),
        new Mission("Saturn", "Mission 4: Click the ringed gas giant whose average density is lower than liquid water.", "Correct! Saturn's rings orbit inside its Roche limit where tidal forces prevent moons from forming."),
        new Mission("Uranus", "Mission 5: Click the ice giant that rotates sideways at an extreme 97.8° axial tilt.", "Correct! Uranus's sideways tilt causes 42-year-long polar summers and winters."),
        new Mission("Mercury", "Mission 6: Click the fastest-orbiting planet (47.4 km/s) per Kepler's 3rd Law.", "Correct! Closer planets feel stronger solar gravity and must orbit much faster.")
    };

    private static class QuizQ {
        final String q;
        final String[] opts;
        final int correct;
        final String explain, focusPlanet;
        QuizQ(String q, String[] opts, int correct, String explain, String focusPlanet) {
            this.q = q; this.opts = opts; this.correct = correct; this.explain = explain; this.focusPlanet = focusPlanet;
        }
    }
    private final QuizQ[] quizBank = new QuizQ[]{
        new QuizQ("Why is Venus hotter than Mercury even though Mercury is closer to the Sun?",
            new String[]{"Volcanic magma oceans", "Runaway CO2 greenhouse effect (96.5% CO2)", "Venus orbits faster", "Stronger magnetic field"},
            1, "Venus's dense CO2 atmosphere traps infrared heat, reaching 465°C.", "Venus"),
        new QuizQ("Per Kepler's 3rd Law (a³/T² = 1), what happens as a planet orbits farther from the Sun?",
            new String[]{"Orbital speed increases", "Orbital speed decreases & year gets longer", "Gravity becomes zero", "Orbit becomes straight"},
            1, "Outer planets feel weaker solar gravity and travel slower (Neptune: 5.4 km/s vs Mercury: 47.4 km/s).", "Neptune"),
        new QuizQ("Why don't planets fall straight into the Sun despite its huge gravitational pull?",
            new String[]{"Solar wind pushes them back", "Tangential orbital velocity balances gravity", "Dark matter holds them", "Planetary rings act as brakes"},
            1, "Turn on Velocity & Gravity Vectors in the Physics tab to see how tangential velocity + gravity form an orbit!", "Earth"),
        new QuizQ("About how long does sunlight take to travel 1 AU from the Sun to Earth?",
            new String[]{"Instantaneous (0 sec)", "About 8 minutes 20 seconds", "About 4 hours", "About 24 hours"},
            1, "Light travels at 300,000 km/s, covering 149.6 million km (1 AU) in ~8 min 20 sec.", "Earth"),
        new QuizQ("What causes Earth's four seasons?",
            new String[]{"Distance changing from Sun", "Earth's 23.4° axial tilt", "The Moon's gravity", "Solar flares"},
            1, "As Earth orbits, its 23.4° tilt angles each hemisphere toward or away from the Sun.", "Earth"),
        new QuizQ("Which planet was discovered mathematically before it was seen by telescope?",
            new String[]{"Mars", "Saturn", "Neptune", "Mercury"},
            2, "Astronomers noticed gravitational tugs on Uranus and calculated Neptune's exact position in 1846.", "Neptune")
    };
    private int quizIndex = 0;
    private int quizScore = 0;
    private boolean quizAnswered = false;

    public PlanetInfoPanel(List<PlanetData> planets, SolarSystemCanvas canvas) {
        this.planets = planets;
        this.canvas = canvas;
        setLayout(new BorderLayout());
        setBackground(BG_DARK);

        // Custom crisp dark tab bar (always legible, high contrast)
        JPanel tabBar = new JPanel(new GridLayout(1, 4, 4, 0));
        tabBar.setBackground(new Color(8, 13, 24));
        tabBar.setBorder(new EmptyBorder(6, 8, 6, 8));

        for (int i = 0; i < tabNames.length; i++) {
            final int idx = i;
            JButton tb = new JButton(tabNames[i]);
            tb.setFocusPainted(false);
            tb.setFont(new Font("SansSerif", Font.BOLD, 11));
            tb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tb.setBorder(new EmptyBorder(7, 4, 7, 4));
            tb.addActionListener(e -> selectTab(idx));
            tabButtons[i] = tb;
            tabBar.add(tb);
        }

        cardContainer.setBackground(BG_DARK);
        cardContainer.add(wrapScroll(buildInspectTab()), tabNames[0]);
        cardContainer.add(wrapScroll(buildCompareTab()), tabNames[1]);
        cardContainer.add(wrapScroll(buildPhysicsLabTab()), tabNames[2]);
        cardContainer.add(wrapScroll(buildQuizMissionsTab()), tabNames[3]);

        add(tabBar, BorderLayout.NORTH);
        add(cardContainer, BorderLayout.CENTER);
        selectTab(0);
    }

    private void selectTab(int idx) {
        cardLayout.show(cardContainer, tabNames[idx]);
        for (int i = 0; i < tabButtons.length; i++) {
            boolean active = (i == idx);
            tabButtons[i].setBackground(active ? ACCENT : new Color(20, 32, 54));
            tabButtons[i].setForeground(active ? BG_DARK : TEXT_MAIN);
            tabButtons[i].setOpaque(true);
        }
    }

    /**
     * Panel that implements Scrollable and tracks viewport width so children wrap cleanly
     * with ZERO horizontal clipping on any screen width (desktop or mobile).
     */
    private static class ScrollablePanel extends JPanel implements Scrollable {
        ScrollablePanel() {
            setLayout(new GridBagLayout());
            setBackground(BG_DARK);
            setBorder(new EmptyBorder(8, 10, 12, 10));
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 64; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private void addFullWidthCard(ScrollablePanel parent, Component comp, int row) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(0, 0, 8, 0);
        parent.add(comp, gbc);
    }

    private void addVerticalFiller(ScrollablePanel parent, int row) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        parent.add(Box.createGlue(), gbc);
    }

    private JScrollPane wrapScroll(ScrollablePanel panel) {
        JScrollPane sp = new JScrollPane(panel);
        sp.setBorder(null);
        sp.getViewport().setBackground(BG_DARK);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    // ==================== TAB 1: INSPECT ====================
    private ScrollablePanel buildInspectTab() {
        ScrollablePanel p = new ScrollablePanel();
        int row = 0;

        // 1. Header Card
        JPanel header = makeCard(new BorderLayout(10, 0), BORDER_CYAN);
        swatch.setPreferredSize(new Dimension(38, 38));
        header.add(swatch, BorderLayout.WEST);

        JPanel tb = new JPanel(new GridLayout(2, 1, 0, 2));
        tb.setOpaque(false);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        titleLabel.setForeground(ACCENT);
        typeLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        typeLabel.setForeground(TEXT_MUTED);
        tb.add(titleLabel);
        tb.add(typeLabel);
        header.add(tb, BorderLayout.CENTER);
        addFullWidthCard(p, header, row++);

        // 2. Telemetry Grid (GridBagLayout so left key and right value NEVER clip!)
        JPanel grid = makeCard(new GridBagLayout(), BORDER_CYAN);
        addKvRow(grid, 0, "Distance", distVal);
        addKvRow(grid, 1, "Light Time", lightVal);
        addKvRow(grid, 2, "Orbital Period", periodVal);
        addKvRow(grid, 3, "Orbital Speed", speedVal);
        addKvRow(grid, 4, "Gravity (g)", gravVal);
        addKvRow(grid, 5, "Escape Vel", escapeVal);
        addKvRow(grid, 6, "Axial Tilt", tiltVal);
        addKvRow(grid, 7, "Temperature", tempVal);
        addFullWidthCard(p, grid, row++);

        // 3. Atmosphere & Structure Card
        JPanel atmCard = makeCard(new BorderLayout(), BORDER_CYAN);
        atmCard.add(atmArea, BorderLayout.CENTER);
        addFullWidthCard(p, atmCard, row++);

        // 4. Key Learning Takeaway Card
        JPanel takeCard = makeCard(new BorderLayout(), new Color(65, 240, 145, 115));
        takeCard.setBackground(new Color(13, 36, 42));
        takeCard.add(takeawayArea, BorderLayout.CENTER);
        addFullWidthCard(p, takeCard, row++);

        // 5. Gravity Weight & Age Calculator
        JPanel calc = makeCard(new GridBagLayout(), new Color(255, 205, 75, 110));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.WEST;
        JLabel calcTitle = new JLabel("GRAVITY WEIGHT & AGE CALCULATOR");
        calcTitle.setFont(new Font("SansSerif", Font.BOLD, 11));
        calcTitle.setForeground(GOLD);
        calc.add(calcTitle, c);

        c.gridy = 1; c.insets = new Insets(6, 0, 6, 0);
        JPanel spinRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        spinRow.setOpaque(false);
        JLabel wl = new JLabel("Your Earth Mass (kg):");
        wl.setForeground(TEXT_MUTED);
        wl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        spinRow.add(wl);
        earthWeightSpinner.setPreferredSize(new Dimension(62, 24));
        earthWeightSpinner.addChangeListener(e -> updateWeightCalc());
        spinRow.add(earthWeightSpinner);
        calc.add(spinRow, c);

        c.gridy = 2; c.insets = new Insets(0, 0, 0, 0);
        calcResultLabel.setFont(new Font("Monospaced", Font.BOLD, 11));
        calcResultLabel.setForeground(TEXT_MAIN);
        calc.add(calcResultLabel, c);
        addFullWidthCard(p, calc, row++);

        addVerticalFiller(p, row);
        return p;
    }

    // ==================== TAB 2: COMPARE ====================
    private ScrollablePanel buildCompareTab() {
        ScrollablePanel p = new ScrollablePanel();
        int row = 0;

        JLabel h = new JLabel("SIDE-BY-SIDE PLANET COMPARATOR");
        h.setFont(new Font("SansSerif", Font.BOLD, 12));
        h.setForeground(ACCENT);
        addFullWidthCard(p, h, row++);

        String[] names = new String[planets.size()];
        for (int i = 0; i < planets.size(); i++) names[i] = planets.get(i).name;

        JPanel pickers = new JPanel(new GridLayout(1, 2, 8, 0));
        pickers.setOpaque(false);
        compA = new JComboBox<>(names);
        compB = new JComboBox<>(names);
        compA.setSelectedItem("Earth");
        compB.setSelectedItem("Jupiter");
        pickers.add(compA);
        pickers.add(compB);
        addFullWidthCard(p, pickers, row++);

        compareChart = new CompareChartPanel();
        compareChart.setPreferredSize(new Dimension(260, 360));
        addFullWidthCard(p, compareChart, row++);

        Runnable refresh = () -> compareChart.setPlanets(
            findByName((String) compA.getSelectedItem()),
            findByName((String) compB.getSelectedItem())
        );
        compA.addActionListener(e -> refresh.run());
        compB.addActionListener(e -> refresh.run());
        refresh.run();

        addVerticalFiller(p, row);
        return p;
    }

    // ==================== TAB 3: PHYSICS LAB ====================
    private ScrollablePanel buildPhysicsLabTab() {
        ScrollablePanel p = new ScrollablePanel();
        int row = 0;

        JLabel h = new JLabel("3D ASTROPHYSICS OVERLAYS");
        h.setFont(new Font("SansSerif", Font.BOLD, 12));
        h.setForeground(ACCENT);
        addFullWidthCard(p, h, row++);

        JPanel checks = makeCard(new GridLayout(4, 2, 4, 4), BORDER_CYAN);
        checks.add(makeCheck("Habitable Zone", true, canvas::setShowHabitableZone));
        checks.add(makeCheck("v & Fg Vectors", false, canvas::setShowPhysicsVectors));
        checks.add(makeCheck("Perihelion/Aphel.", false, canvas::setShowPerihelionMarkers));
        checks.add(makeCheck("Orbital Paths", true, canvas::setShowOrbits));
        checks.add(makeCheck("Planet Labels", true, canvas::setShowLabels));
        checks.add(makeCheck("Asteroid Belt", true, canvas::setShowAsteroids));
        checks.add(makeCheck("VR Stereo 3D", false, canvas::setVrStereoMode));
        addFullWidthCard(p, checks, row++);

        // Simulation Speed Control
        JPanel simCard = makeCard(new GridBagLayout(), BORDER_CYAN);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        JLabel spdLbl = new JLabel("Time Speed: 1.0x");
        spdLbl.setForeground(TEXT_MAIN);
        spdLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        simCard.add(spdLbl, c);

        c.gridy = 1; c.insets = new Insets(4, 0, 6, 0);
        JSlider spdSlider = new JSlider(-40, 80, 10);
        spdSlider.setOpaque(false);
        spdSlider.addChangeListener(e -> {
            double s = spdSlider.getValue() / 10.0;
            canvas.setTimeScale(s);
            spdLbl.setText(String.format("Time Speed: %.1fx", s));
        });
        simCard.add(spdSlider, c);

        c.gridy = 2; c.insets = new Insets(0, 0, 0, 0);
        JButton pauseBtn = makeBtn("Pause Orbits", true);
        pauseBtn.addActionListener(e -> {
            canvas.setPaused(!canvas.isPaused());
            pauseBtn.setText(canvas.isPaused() ? "Resume Orbits" : "Pause Orbits");
        });
        simCard.add(pauseBtn, c);
        addFullWidthCard(p, simCard, row++);

        // Kepler's 3rd Law Proof Table
        JPanel keplerCard = makeCard(new BorderLayout(0, 6), new Color(255, 205, 75, 100));
        JLabel kh = new JLabel("KEPLER'S 3RD LAW (a³ / T² ≈ 1.00)");
        kh.setFont(new Font("SansSerif", Font.BOLD, 11));
        kh.setForeground(GOLD);
        keplerCard.add(kh, BorderLayout.NORTH);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-8s %5s %6s %5s\n", "Planet", "a(AU)", "T(yr)", "a³/T²"));
        sb.append("---------------------------\n");
        for (PlanetData pl : planets) {
            if (pl.isSun) continue;
            sb.append(String.format("%-8s %5.2f %6.2f %5.2f\n",
                pl.name, pl.semiMajorAxisAU, pl.orbitalPeriodYears, pl.getKeplerRatio()));
        }
        JTextArea keplerTable = new JTextArea(sb.toString());
        keplerTable.setEditable(false);
        keplerTable.setOpaque(false);
        keplerTable.setForeground(GREEN);
        keplerTable.setFont(new Font("Monospaced", Font.PLAIN, 11));
        keplerCard.add(keplerTable, BorderLayout.CENTER);
        addFullWidthCard(p, keplerCard, row++);

        addVerticalFiller(p, row);
        return p;
    }

    // ==================== TAB 4: QUIZ & MISSIONS ====================
    private ScrollablePanel buildQuizMissionsTab() {
        ScrollablePanel p = new ScrollablePanel();
        int row = 0;

        // 3D Discovery Mission Card
        JPanel mCard = makeCard(new GridBagLayout(), BORDER_CYAN);
        GridBagConstraints mc = new GridBagConstraints();
        mc.gridx = 0; mc.gridy = 0; mc.weightx = 1.0; mc.fill = GridBagConstraints.HORIZONTAL;
        missionStatusLbl = new JLabel("3D MISSION (0 / " + missions.length + " Done)");
        missionStatusLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        missionStatusLbl.setForeground(ACCENT);
        mCard.add(missionStatusLbl, mc);

        mc.gridy = 1; mc.insets = new Insets(5, 0, 5, 0);
        missionPromptArea = makeWrappedArea(TEXT_MAIN, CARD_BG, new Font("SansSerif", Font.PLAIN, 12));
        missionPromptArea.setText(missions[0].prompt);
        mCard.add(missionPromptArea, mc);

        mc.gridy = 2; mc.insets = new Insets(0, 0, 0, 0);
        missionFeedbackArea = makeWrappedArea(GOLD, CARD_BG, new Font("SansSerif", Font.BOLD, 11));
        missionFeedbackArea.setText("Tip: Click the matching planet in 3D space!");
        mCard.add(missionFeedbackArea, mc);
        addFullWidthCard(p, mCard, row++);

        // Multiple-Choice Astrophysics Quiz Card
        JPanel qCard = makeCard(new GridBagLayout(), new Color(255, 205, 75, 100));
        GridBagConstraints qc = new GridBagConstraints();
        qc.gridx = 0; qc.gridy = 0; qc.weightx = 1.0; qc.fill = GridBagConstraints.HORIZONTAL;

        JLabel qHeader = new JLabel("ASTROPHYSICS QUIZ");
        qHeader.setFont(new Font("SansSerif", Font.BOLD, 11));
        qHeader.setForeground(GOLD);
        qCard.add(qHeader, qc);

        qc.gridy = 1; qc.insets = new Insets(6, 0, 8, 0);
        JTextArea qText = makeWrappedArea(TEXT_MAIN, CARD_BG, new Font("SansSerif", Font.BOLD, 12));
        qCard.add(qText, qc);

        JButton[] optBtns = new JButton[4];
        JTextArea explainArea = makeWrappedArea(GREEN, CARD_BG, new Font("SansSerif", Font.PLAIN, 11));
        Runnable[] loadQ = new Runnable[1];

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            qc.gridy = 2 + i;
            qc.insets = new Insets(0, 0, 5, 0);
            optBtns[i] = makeBtn("", false);
            optBtns[i].setHorizontalAlignment(SwingConstants.LEFT);
            optBtns[i].addActionListener(e -> {
                if (quizAnswered) return;
                quizAnswered = true;
                QuizQ cur = quizBank[quizIndex];
                if (idx == cur.correct) {
                    quizScore++;
                    optBtns[idx].setBackground(new Color(32, 130, 74));
                    explainArea.setForeground(GREEN);
                    explainArea.setText("CORRECT! " + cur.explain);
                } else {
                    optBtns[idx].setBackground(new Color(145, 45, 45));
                    optBtns[cur.correct].setBackground(new Color(32, 130, 74));
                    explainArea.setForeground(new Color(255, 145, 135));
                    explainArea.setText("Not quite. " + cur.explain);
                }
                qHeader.setText("QUIZ (Q" + (quizIndex + 1) + "/" + quizBank.length + ")  |  Score: " + quizScore);
            });
            qCard.add(optBtns[i], qc);
        }

        qc.gridy = 6; qc.insets = new Insets(4, 0, 6, 0);
        qCard.add(explainArea, qc);

        qc.gridy = 7; qc.insets = new Insets(0, 0, 0, 0);
        JPanel qActions = new JPanel(new GridLayout(1, 2, 6, 0));
        qActions.setOpaque(false);
        JButton show3dBtn = makeBtn("Show in 3D", false);
        show3dBtn.addActionListener(e -> {
            PlanetData target = findByName(quizBank[quizIndex].focusPlanet);
            if (target != null) canvas.selectPlanet(target, true);
        });
        JButton nextQBtn = makeBtn("Next Question ->", true);
        nextQBtn.addActionListener(e -> {
            quizIndex = (quizIndex + 1) % quizBank.length;
            if (quizIndex == 0) quizScore = 0;
            loadQ[0].run();
        });
        qActions.add(show3dBtn);
        qActions.add(nextQBtn);
        qCard.add(qActions, qc);

        loadQ[0] = () -> {
            quizAnswered = false;
            QuizQ cur = quizBank[quizIndex];
            qHeader.setText("QUIZ (Q" + (quizIndex + 1) + "/" + quizBank.length + ")  |  Score: " + quizScore);
            qText.setText(cur.q);
            for (int i = 0; i < 4; i++) {
                optBtns[i].setText((char) ('A' + i) + ") " + cur.opts[i]);
                optBtns[i].setBackground(new Color(24, 38, 64));
            }
            explainArea.setText("");
        };
        loadQ[0].run();

        addFullWidthCard(p, qCard, row++);
        addVerticalFiller(p, row);
        return p;
    }

    public void showPlanet(PlanetData p) {
        this.currentPlanet = p;
        if (p == null) {
            titleLabel.setText("VR SOLAR SYSTEM LAB");
            typeLabel.setText("Heliocentric Deep Space Overview");
            distVal.setText("0 – 30.05 AU");
            lightVal.setText("0 – 4 hr 10 min");
            periodVal.setText("88 d – 164.8 yrs");
            speedVal.setText("5.4 – 47.4 km/s");
            gravVal.setText("3.7 – 274 m/s²");
            escapeVal.setText("4.2 – 617 km/s");
            tiltVal.setText("0.03° – 177.4°");
            tempVal.setText("-200 to 5,500 °C");
            atmArea.setText("Click any planet in 3D Deep Space to inspect its atmosphere, internal structure, light travel time, and gravity.");
            takeawayArea.setText("LEARNING GOAL: Explore Kepler's Laws, the Goldilocks Habitable Zone, and planetary physics using the tabs above!");
            swatch.setPlanetColor(new Color(255, 200, 60));
            updateWeightCalc();
            return;
        }

        titleLabel.setText(p.name.toUpperCase());
        typeLabel.setText(p.type + "  •  Moons: " + p.moonsCount);
        distVal.setText(p.distanceFromSun);
        lightVal.setText(p.getLightTravelTime());
        periodVal.setText(p.orbitalPeriod);
        speedVal.setText(p.isSun ? "220 km/s (Galactic)" : String.format("%.2f km/s", p.orbitalVelocityKmS));
        gravVal.setText(p.gravity);
        escapeVal.setText(String.format("%.1f km/s", p.escapeVelocityKmS));
        tiltVal.setText(String.format("%.1f°", p.axialTiltDeg));
        tempVal.setText(p.surfaceTemp);
        atmArea.setText("Atmosphere: " + p.atmosphereComp + "\nStructure: " + p.internalStructure);
        takeawayArea.setText("KEY TAKEAWAY: " + p.learningTakeaway);
        swatch.setPlanetColor(p.primaryColor);
        updateWeightCalc();

        // Check if this click completes the active 3D Discovery Mission
        if (missionIndex < missions.length && p.name.equalsIgnoreCase(missions[missionIndex].targetName)) {
            missionsDone++;
            String note = missions[missionIndex].learningNote;
            missionIndex++;
            if (missionIndex < missions.length) {
                missionStatusLbl.setText("3D MISSION (" + missionsDone + " / " + missions.length + " Done)");
                missionPromptArea.setText(missions[missionIndex].prompt);
                missionFeedbackArea.setForeground(GREEN);
                missionFeedbackArea.setText(note);
            } else {
                missionStatusLbl.setText("ALL " + missions.length + " MISSIONS COMPLETED!");
                missionPromptArea.setText("Outstanding! You mastered all 3D Solar System challenges.");
                missionFeedbackArea.setForeground(GREEN);
                missionFeedbackArea.setText(note);
            }
        }
    }

    private void updateWeightCalc() {
        double massKg = ((Number) earthWeightSpinner.getValue()).doubleValue();
        if (currentPlanet == null) {
            calcResultLabel.setText("Select a planet to calculate!");
            return;
        }
        double planetWeight = massKg * (currentPlanet.gravityMs2 / 9.81);
        if (currentPlanet.isSun) {
            calcResultLabel.setText(String.format("On Sun: %.0f kg-f (27.9x Earth)", planetWeight));
        } else {
            double ageYears = 20.0 / currentPlanet.orbitalPeriodYears;
            calcResultLabel.setText(String.format("Weight: %.1f kg | Age: %.2f yrs", planetWeight, ageYears));
        }
    }

    private PlanetData findByName(String name) {
        if (name == null) return null;
        for (PlanetData pl : planets) if (pl.name.equalsIgnoreCase(name)) return pl;
        return null;
    }

    private static JPanel makeCard(LayoutManager lm, Color borderColor) {
        JPanel p = new JPanel(lm);
        p.setBackground(CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderColor),
            new EmptyBorder(8, 10, 8, 10)
        ));
        return p;
    }

    private static JTextArea makeWrappedArea(Color fg, Color bg, Font font) {
        JTextArea ta = new JTextArea();
        ta.setEditable(false);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setForeground(fg);
        ta.setBackground(bg);
        ta.setOpaque(false);
        ta.setFont(font);
        return ta;
    }

    private void addKvRow(JPanel grid, int y, String key, JLabel val) {
        GridBagConstraints c1 = new GridBagConstraints();
        c1.gridx = 0; c1.gridy = y; c1.weightx = 0.0; c1.anchor = GridBagConstraints.WEST;
        c1.insets = new Insets(2, 0, 2, 10);
        JLabel k = new JLabel(key + ":");
        k.setFont(new Font("SansSerif", Font.BOLD, 11));
        k.setForeground(TEXT_MUTED);
        grid.add(k, c1);

        GridBagConstraints c2 = new GridBagConstraints();
        c2.gridx = 1; c2.gridy = y; c2.weightx = 1.0; c2.fill = GridBagConstraints.HORIZONTAL;
        c2.anchor = GridBagConstraints.EAST;
        c2.insets = new Insets(2, 0, 2, 0);
        val.setHorizontalAlignment(SwingConstants.RIGHT);
        val.setFont(new Font("Monospaced", Font.PLAIN, 11));
        val.setForeground(TEXT_MAIN);
        grid.add(val, c2);
    }

    private JCheckBox makeCheck(String label, boolean initial, Consumer<Boolean> onToggle) {
        JCheckBox cb = new JCheckBox(label, initial);
        cb.setOpaque(false);
        cb.setForeground(TEXT_MAIN);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 11));
        cb.setFocusPainted(false);
        cb.addActionListener(e -> onToggle.accept(cb.isSelected()));
        return cb;
    }

    private JButton makeBtn(String text, boolean highlight) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setForeground(highlight ? BG_DARK : TEXT_MAIN);
        b.setBackground(highlight ? ACCENT : new Color(24, 38, 64));
        b.setOpaque(true);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(highlight ? ACCENT : new Color(0, 232, 255, 85)),
            new EmptyBorder(6, 8, 6, 8)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static class SwatchPanel extends JPanel {
        private Color color = new Color(255, 200, 60);
        SwatchPanel() { setOpaque(false); }
        void setPlanetColor(Color c) { this.color = c; repaint(); }
        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight()) - 4;
            g.setColor(color);
            g.fillOval((getWidth() - s) / 2, (getHeight() - s) / 2, s, s);
            g.setColor(new Color(255, 255, 255, 110));
            g.drawOval((getWidth() - s) / 2, (getHeight() - s) / 2, s, s);
        }
    }

    /** Responsive painted comparison bars that scale cleanly to any width (mobile or desktop). */
    private static class CompareChartPanel extends JPanel {
        private PlanetData a, b;
        CompareChartPanel() { setBackground(CARD_BG); setBorder(BorderFactory.createLineBorder(BORDER_CYAN)); }
        void setPlanets(PlanetData a, PlanetData b) { this.a = a; this.b = b; repaint(); }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (a == null || b == null) return;
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int y = 20;
            y = drawMetric(g, y, "Diameter", a.diameterKmNum, b.diameterKmNum, "km");
            y = drawMetric(g, y, "Surface Gravity", a.gravityMs2, b.gravityMs2, "m/s²");
            y = drawMetric(g, y, "Orbital Speed", a.orbitalVelocityKmS, b.orbitalVelocityKmS, "km/s");
            y = drawMetric(g, y, "Escape Velocity", a.escapeVelocityKmS, b.escapeVelocityKmS, "km/s");
            drawMetric(g, y, "Distance from Sun", a.semiMajorAxisAU, b.semiMajorAxisAU, "AU");
        }

        private int drawMetric(Graphics2D g, int y, String title, double va, double vb, String unit) {
            int pad = 10;
            int innerW = Math.max(120, getWidth() - pad * 2);
            double max = Math.max(1e-6, Math.max(va, vb));

            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.setColor(ACCENT);
            g.drawString(title, pad, y);

            if (va > 0 && vb > 0) {
                double ratio = Math.max(va, vb) / Math.min(va, vb);
                String bigger = (va >= vb) ? a.name : b.name;
                String rTxt = String.format("%s %.1fx", bigger, ratio);
                g.setFont(new Font("Monospaced", Font.PLAIN, 10));
                g.setColor(GOLD);
                int tw = g.getFontMetrics().stringWidth(rTxt);
                g.drawString(rTxt, getWidth() - pad - tw, y);
            }

            // Bar A + label right-aligned so it never overflows
            int maxBarW = Math.max(40, innerW - 118);
            int barA = (int) Math.max(4, (va / max) * maxBarW);
            g.setColor(a.primaryColor);
            g.fillRoundRect(pad, y + 7, barA, 13, 4, 4);
            g.setFont(new Font("Monospaced", Font.PLAIN, 10));
            g.setColor(TEXT_MAIN);
            g.drawString(String.format("%s: %.1f %s", a.name, va, unit), pad + maxBarW + 6, y + 17);

            int barB = (int) Math.max(4, (vb / max) * maxBarW);
            g.setColor(b.primaryColor);
            g.fillRoundRect(pad, y + 24, barB, 13, 4, 4);
            g.setColor(TEXT_MAIN);
            g.drawString(String.format("%s: %.1f %s", b.name, vb, unit), pad + maxBarW + 6, y + 34);

            return y + 66;
        }
    }
}
