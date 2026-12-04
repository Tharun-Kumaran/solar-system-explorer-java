package com.solarsystemar.web;

import org.teavm.jso.browser.Window;
import org.teavm.jso.canvas.CanvasGradient;
import org.teavm.jso.canvas.CanvasRenderingContext2D;
import org.teavm.jso.dom.events.MouseEvent;
import org.teavm.jso.dom.events.Touch;
import org.teavm.jso.dom.events.TouchEvent;
import org.teavm.jso.dom.events.WheelEvent;
import org.teavm.jso.dom.html.HTMLButtonElement;
import org.teavm.jso.dom.html.HTMLCanvasElement;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;
import org.teavm.jso.dom.html.HTMLInputElement;
import org.teavm.jso.dom.html.HTMLSelectElement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 100% Java Web Application compiled ahead-of-time via TeaVM into an instant-loading bundle.
 * Renders the 3D VR Deep Space Solar System on HTML5 Canvas + drives the responsive 4-tab
 * Astrophysics Learning Hub for Desktop & Mobile browsers.
 */
public class SolarSystemWebApp {

    private final HTMLDocument doc = Window.current().getDocument();
    private final List<WebPlanetData> planets = WebPlanetData.createSolarSystem();

    // Canvas & 2D context
    private HTMLCanvasElement canvas;
    private CanvasRenderingContext2D ctx;

    // Starfield
    private final double[] starX = new double[220];
    private final double[] starY = new double[220];
    private final double[] starBright = new double[220];

    // Asteroid belt
    private final double[] astR = new double[200];
    private final double[] astAng = new double[200];
    private final double[] astSpd = new double[200];
    private final double[] astY = new double[200];
    private final double[] astSz = new double[200];

    // Camera & simulation state
    private double camYaw = 0.45;
    private double camPitch = 0.44;
    private double camDistance = 540.0;
    private double targetCamDistance = 540.0;
    private double focusX = 0, focusY = 0, focusZ = 0;
    private double moonAngle = 0.0;
    private WebPlanetData selectedPlanet = null;

    // Toggles
    private boolean paused = false;
    private double timeScale = 1.0;
    private boolean showOrbits = true;
    private boolean showLabels = true;
    private boolean showAsteroids = true;
    private boolean showHabitableZone = true;
    private boolean showPhysicsVectors = false;
    private boolean showPerihelion = false;
    private boolean vrStereoMode = false;
    private boolean tourActive = false;
    private int tourIndex = 0;
    private double tourTimer = 0.0;

    // Pointer / touch interaction
    private boolean dragging = false;
    private double lastX = 0, lastY = 0;
    private double dragDist = 0;
    private double lastPinchDist = -1;

    // Timing
    private double lastTimeMs = 0;
    private double elapsedSec = 0;
    private double eyeOffsetX = 0;

    // Missions & Quiz state
    private int missionIndex = 0;
    private int missionsDone = 0;
    private final String[][] missions = new String[][]{
        {"Earth", "Mission 1: Click the planet orbiting inside the Goldilocks Habitable Zone with liquid water oceans.", "Correct! At 1.00 AU, Earth receives the right solar energy for liquid water."},
        {"Venus", "Mission 2: Click the hottest planet (465°C) caused by a runaway CO2 greenhouse effect.", "Correct! Venus's 96.5% CO2 atmosphere traps extreme infrared heat."},
        {"Jupiter", "Mission 3: Click the gas giant with the strongest surface gravity (24.79 m/s²) and Great Red Spot.", "Correct! Jupiter's massive gravity creates an escape velocity of 59.5 km/s."},
        {"Saturn", "Mission 4: Click the ringed gas giant whose average density is lower than liquid water.", "Correct! Saturn's rings orbit inside its Roche limit."},
        {"Uranus", "Mission 5: Click the ice giant that rotates sideways at an extreme 97.8° axial tilt.", "Correct! Uranus's 97.8° tilt causes 42-year polar summers and winters."},
        {"Mercury", "Mission 6: Click the fastest-orbiting planet (47.4 km/s) per Kepler's 3rd Law.", "Correct! Closer planets feel stronger gravity and orbit much faster."}
    };

    private int quizIndex = 0;
    private int quizScore = 0;
    private boolean quizAnswered = false;
    private final String[][] quizQuestions = new String[][]{
        {"Why is Venus hotter than Mercury even though Mercury is closer to the Sun?",
         "Volcanic magma oceans", "Runaway CO2 greenhouse effect (96.5% CO2)", "Venus orbits faster", "Stronger magnetic field",
         "1", "Venus's dense CO2 atmosphere traps heat, reaching 465°C.", "Venus"},
        {"Per Kepler's 3rd Law (a³/T² = 1), what happens as a planet orbits farther from the Sun?",
         "Orbital speed increases", "Orbital speed decreases & year gets longer", "Gravity becomes zero", "Orbit becomes straight",
         "1", "Outer planets feel weaker gravity and travel slower (Neptune: 5.4 km/s vs Mercury: 47.4 km/s).", "Neptune"},
        {"Why don't planets fall straight into the Sun despite its huge gravitational pull?",
         "Solar wind pushes them back", "Tangential orbital velocity balances gravity", "Dark matter holds them", "Rings act like brakes",
         "1", "Turn on Velocity & Gravity Vectors in the Physics tab to see inertia + gravity working together!", "Earth"},
        {"About how long does sunlight take to travel 1 AU from the Sun to Earth?",
         "Instantaneous (0 sec)", "About 8 minutes 20 seconds", "About 4 hours", "About 24 hours",
         "1", "Light travels at 300,000 km/s, covering 149.6M km in ~8 min 20 sec.", "Earth"},
        {"What causes Earth's four seasons?",
         "Distance changing from Sun", "Earth's 23.4° axial tilt", "The Moon's gravity", "Solar flares",
         "1", "Earth's 23.4° tilt angles each hemisphere toward or away from the Sun during orbit.", "Earth"},
        {"Which planet was discovered mathematically before it was seen by telescope?",
         "Mars", "Saturn", "Neptune", "Mercury",
         "2", "Astronomers calculated Neptune's position in 1846 from gravitational tugs on Uranus.", "Neptune"}
    };

    public static void main(String[] args) {
        new SolarSystemWebApp().start();
    }

    private void start() {
        for (int i = 0; i < starX.length; i++) {
            starX[i] = Math.random();
            starY[i] = Math.random();
            starBright[i] = 0.30 + Math.random() * 0.70;
        }
        for (int i = 0; i < astR.length; i++) {
            astR[i] = 142.0 + Math.random() * 18.0;
            astAng[i] = Math.random() * Math.PI * 2.0;
            astSpd[i] = 0.42 + Math.random() * 0.14;
            astY[i] = (Math.random() - 0.5) * 6.0;
            astSz[i] = 1.2 + Math.random() * 1.8;
        }

        canvas = (HTMLCanvasElement) doc.getElementById("solar-canvas");
        ctx = (CanvasRenderingContext2D) canvas.getContext("2d");

        initTopBar();
        initTabs();
        initInspectControls();
        initCompareTab();
        initPhysicsTab();
        initQuizAndMissionsTab();
        initCanvasEvents();

        resizeCanvas();
        Window.current().addEventListener("resize", e -> resizeCanvas());

        updateInspectPanel(null);
        requestNextFrame();
    }

    private void resizeCanvas() {
        HTMLElement wrap = doc.getElementById("canvas-wrap");
        int w = Math.max(300, wrap.getClientWidth());
        int h = Math.max(240, wrap.getClientHeight());
        canvas.setWidth(w);
        canvas.setHeight(h);
    }

    private void initTopBar() {
        HTMLElement bar = doc.getElementById("planet-buttons");
        for (WebPlanetData p : planets) {
            HTMLButtonElement btn = (HTMLButtonElement) doc.createElement("button");
            btn.setClassName("nav-btn");
            btn.setTextContent(p.name);
            btn.addEventListener("click", e -> selectPlanet(p, true));
            bar.appendChild(btn);
        }

        HTMLButtonElement tourBtn = (HTMLButtonElement) doc.getElementById("btn-tour");
        tourBtn.addEventListener("click", e -> {
            tourActive = !tourActive;
            tourBtn.setTextContent(tourActive ? "Stop Tour" : "Guided Tour");
            if (tourActive) {
                tourIndex = 0;
                tourTimer = 0;
                selectPlanet(planets.get(0), true);
            }
        });

        doc.getElementById("btn-reset").addEventListener("click", e -> {
            tourActive = false;
            tourBtn.setTextContent("Guided Tour");
            selectedPlanet = null;
            targetCamDistance = 540.0;
            camPitch = 0.44;
            updateInspectPanel(null);
        });

        HTMLButtonElement toggleLab = (HTMLButtonElement) doc.getElementById("btn-toggle-lab");
        HTMLElement lab = doc.getElementById("learning-hub");
        toggleLab.addEventListener("click", e -> {
            boolean hidden = lab.getClassList().contains("collapsed");
            if (hidden) {
                lab.getClassList().remove("collapsed");
                toggleLab.setTextContent("Hide Lab");
            } else {
                lab.getClassList().add("collapsed");
                toggleLab.setTextContent("Show Lab");
            }
            Window.setTimeout(this::resizeCanvas, 50);
        });
    }

    private void initTabs() {
        String[] tabIds = {"inspect", "compare", "physics", "quiz"};
        for (String id : tabIds) {
            HTMLElement btn = doc.getElementById("tab-btn-" + id);
            btn.addEventListener("click", e -> {
                for (String other : tabIds) {
                    doc.getElementById("tab-btn-" + other).getClassList().remove("active");
                    doc.getElementById("tab-" + other).getClassList().remove("active");
                }
                btn.getClassList().add("active");
                doc.getElementById("tab-" + id).getClassList().add("active");
            });
        }
    }

    private void initInspectControls() {
        HTMLInputElement massInput = (HTMLInputElement) doc.getElementById("mass-input");
        massInput.addEventListener("input", e -> updateWeightCalc());
    }

    private void initCompareTab() {
        HTMLSelectElement selA = (HTMLSelectElement) doc.getElementById("comp-a");
        HTMLSelectElement selB = (HTMLSelectElement) doc.getElementById("comp-b");
        for (WebPlanetData p : planets) {
            HTMLElement optA = doc.createElement("option");
            optA.setTextContent(p.name);
            selA.appendChild(optA);
            HTMLElement optB = doc.createElement("option");
            optB.setTextContent(p.name);
            selB.appendChild(optB);
        }
        selA.setSelectedIndex(3); // Earth
        selB.setSelectedIndex(5); // Jupiter
        selA.addEventListener("change", e -> renderCompareChart());
        selB.addEventListener("change", e -> renderCompareChart());
        renderCompareChart();
    }

    private void renderCompareChart() {
        HTMLSelectElement selA = (HTMLSelectElement) doc.getElementById("comp-a");
        HTMLSelectElement selB = (HTMLSelectElement) doc.getElementById("comp-b");
        WebPlanetData a = planets.get(Math.max(0, selA.getSelectedIndex()));
        WebPlanetData b = planets.get(Math.max(0, selB.getSelectedIndex()));

        StringBuilder html = new StringBuilder();
        appendCompareMetric(html, "Diameter", a, b, a.diameterKmNum, b.diameterKmNum, "km");
        appendCompareMetric(html, "Surface Gravity", a, b, a.gravityMs2, b.gravityMs2, "m/s²");
        appendCompareMetric(html, "Orbital Speed", a, b, a.orbitalVelocityKmS, b.orbitalVelocityKmS, "km/s");
        appendCompareMetric(html, "Escape Velocity", a, b, a.escapeVelocityKmS, b.escapeVelocityKmS, "km/s");
        appendCompareMetric(html, "Distance from Sun", a, b, a.semiMajorAxisAU, b.semiMajorAxisAU, "AU");
        doc.getElementById("compare-results").setInnerHTML(html.toString());
    }

    private void appendCompareMetric(StringBuilder sb, String label, WebPlanetData a, WebPlanetData b,
                                     double va, double vb, String unit) {
        double max = Math.max(1e-6, Math.max(va, vb));
        int pctA = (int) Math.max(3, (va / max) * 100.0);
        int pctB = (int) Math.max(3, (vb / max) * 100.0);
        String ratioTxt = "";
        if (va > 0 && vb > 0) {
            double r = Math.max(va, vb) / Math.min(va, vb);
            String big = (va >= vb) ? a.name : b.name;
            ratioTxt = big + " " + round1(r) + "x";
        }
        sb.append("<div class='cmp-metric'>")
          .append("<div class='cmp-head'><span>").append(label).append("</span><span class='gold'>").append(ratioTxt).append("</span></div>")
          .append("<div class='cmp-row'><div class='cmp-bar' style='width:").append(pctA).append("%;background:").append(a.primaryHex).append("'></div>")
          .append("<span>").append(a.name).append(": ").append(round1(va)).append(" ").append(unit).append("</span></div>")
          .append("<div class='cmp-row'><div class='cmp-bar' style='width:").append(pctB).append("%;background:").append(b.primaryHex).append("'></div>")
          .append("<span>").append(b.name).append(": ").append(round1(vb)).append(" ").append(unit).append("</span></div>")
          .append("</div>");
    }

    private void initPhysicsTab() {
        bindCheckbox("chk-habitable", v -> showHabitableZone = v);
        bindCheckbox("chk-vectors", v -> showPhysicsVectors = v);
        bindCheckbox("chk-perihelion", v -> showPerihelion = v);
        bindCheckbox("chk-orbits", v -> showOrbits = v);
        bindCheckbox("chk-labels", v -> showLabels = v);
        bindCheckbox("chk-asteroids", v -> showAsteroids = v);
        bindCheckbox("chk-vr-stereo", v -> vrStereoMode = v);

        HTMLInputElement spd = (HTMLInputElement) doc.getElementById("speed-slider");
        HTMLElement spdLbl = doc.getElementById("speed-label");
        spd.addEventListener("input", e -> {
            timeScale = Double.parseDouble(spd.getValue()) / 10.0;
            spdLbl.setTextContent("Time Speed: " + round1(timeScale) + "x");
        });

        HTMLButtonElement pauseBtn = (HTMLButtonElement) doc.getElementById("btn-pause");
        pauseBtn.addEventListener("click", e -> {
            paused = !paused;
            pauseBtn.setTextContent(paused ? "Resume Orbits" : "Pause Orbits");
        });

        // Populate Kepler's 3rd Law Proof Table
        StringBuilder tbl = new StringBuilder();
        tbl.append("Planet    a(AU)   T(yr)  a³/T²\n");
        tbl.append("------------------------------\n");
        for (WebPlanetData p : planets) {
            if (p.isSun) continue;
            tbl.append(padRight(p.name, 9))
               .append(padLeft(round2(p.semiMajorAxisAU), 6))
               .append(padLeft(round2(p.orbitalPeriodYears), 8))
               .append(padLeft(round2(p.getKeplerRatio()), 7))
               .append("\n");
        }
        doc.getElementById("kepler-table").setTextContent(tbl.toString());
    }

    private interface BoolConsumer { void accept(boolean v); }

    private void bindCheckbox(String id, BoolConsumer handler) {
        HTMLInputElement cb = (HTMLInputElement) doc.getElementById(id);
        cb.addEventListener("change", e -> handler.accept(cb.isChecked()));
    }

    private void initQuizAndMissionsTab() {
        updateMissionCard("Tip: Click the matching planet in 3D space!", false);
        loadQuizQuestion();

        doc.getElementById("btn-quiz-show3d").addEventListener("click", e -> {
            String targetName = quizQuestions[quizIndex][7];
            for (WebPlanetData p : planets) {
                if (p.name.equalsIgnoreCase(targetName)) {
                    selectPlanet(p, true);
                    break;
                }
            }
        });

        doc.getElementById("btn-quiz-next").addEventListener("click", e -> {
            quizIndex = (quizIndex + 1) % quizQuestions.length;
            if (quizIndex == 0) quizScore = 0;
            loadQuizQuestion();
        });
    }

    private void updateMissionCard(String feedback, boolean success) {
        HTMLElement status = doc.getElementById("mission-status");
        HTMLElement prompt = doc.getElementById("mission-prompt");
        HTMLElement fb = doc.getElementById("mission-feedback");

        if (missionIndex < missions.length) {
            status.setTextContent("3D DISCOVERY MISSION (" + missionsDone + " / " + missions.length + " Done)");
            prompt.setTextContent(missions[missionIndex][1]);
        } else {
            status.setTextContent("ALL " + missions.length + " MISSIONS COMPLETED!");
            prompt.setTextContent("Outstanding! You mastered all 3D Solar System discovery challenges.");
        }
        fb.setTextContent(feedback);
        fb.setClassName(success ? "mission-fb ok" : "mission-fb");
    }

    private void loadQuizQuestion() {
        quizAnswered = false;
        String[] cur = quizQuestions[quizIndex];
        doc.getElementById("quiz-header").setTextContent("QUIZ (Q" + (quizIndex + 1) + "/" + quizQuestions.length + ")  |  Score: " + quizScore);
        doc.getElementById("quiz-question").setTextContent(cur[0]);
        HTMLElement explain = doc.getElementById("quiz-explain");
        explain.setTextContent("");

        HTMLElement optsBox = doc.getElementById("quiz-options");
        optsBox.setInnerHTML("");
        int correctIdx = Integer.parseInt(cur[5]);
        HTMLButtonElement[] btns = new HTMLButtonElement[4];

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            HTMLButtonElement b = (HTMLButtonElement) doc.createElement("button");
            b.setClassName("quiz-opt");
            b.setTextContent((char) ('A' + i) + ") " + cur[1 + i]);
            btns[i] = b;
            b.addEventListener("click", e -> {
                if (quizAnswered) return;
                quizAnswered = true;
                if (idx == correctIdx) {
                    quizScore++;
                    b.getClassList().add("correct");
                    explain.setClassName("quiz-explain ok");
                    explain.setTextContent("CORRECT! " + cur[6]);
                } else {
                    b.getClassList().add("wrong");
                    btns[correctIdx].getClassList().add("correct");
                    explain.setClassName("quiz-explain err");
                    explain.setTextContent("Not quite. " + cur[6]);
                }
                doc.getElementById("quiz-header").setTextContent("QUIZ (Q" + (quizIndex + 1) + "/" + quizQuestions.length + ")  |  Score: " + quizScore);
            });
            optsBox.appendChild(b);
        }
    }

    private void initCanvasEvents() {
        canvas.addEventListener("mousedown", e -> {
            MouseEvent me = (MouseEvent) e;
            dragging = true;
            lastX = me.getClientX();
            lastY = me.getClientY();
            dragDist = 0;
        });

        Window.current().addEventListener("mouseup", e -> dragging = false);

        Window.current().addEventListener("mousemove", e -> {
            if (!dragging) return;
            MouseEvent me = (MouseEvent) e;
            double dx = me.getClientX() - lastX;
            double dy = me.getClientY() - lastY;
            dragDist += Math.abs(dx) + Math.abs(dy);
            lastX = me.getClientX();
            lastY = me.getClientY();
            camYaw -= dx * 0.008;
            camPitch = Math.max(-1.35, Math.min(1.35, camPitch + dy * 0.008));
        });

        canvas.addEventListener("click", e -> {
            if (dragDist > 8) return;
            MouseEvent me = (MouseEvent) e;
            pickPlanetAt(me.getOffsetX(), me.getOffsetY());
        });

        canvas.addEventListener("dblclick", e -> {
            tourActive = false;
            selectedPlanet = null;
            targetCamDistance = 540.0;
            camPitch = 0.44;
            updateInspectPanel(null);
        });

        canvas.addEventListener("wheel", e -> {
            WheelEvent we = (WheelEvent) e;
            we.preventDefault();
            double factor = we.getDeltaY() > 0 ? 1.10 : 0.91;
            targetCamDistance = Math.max(85.0, Math.min(1300.0, targetCamDistance * factor));
        });

        // Native Mobile Touch Orbit & Pinch-to-Zoom!
        canvas.addEventListener("touchstart", e -> {
            TouchEvent te = (TouchEvent) e;
            if (te.getTouches().getLength() == 1) {
                Touch t = te.getTouches().get(0);
                dragging = true;
                lastX = t.getClientX();
                lastY = t.getClientY();
                dragDist = 0;
                lastPinchDist = -1;
            } else if (te.getTouches().getLength() == 2) {
                dragging = false;
                Touch t0 = te.getTouches().get(0);
                Touch t1 = te.getTouches().get(1);
                lastPinchDist = Math.hypot(t1.getClientX() - t0.getClientX(), t1.getClientY() - t0.getClientY());
            }
        });

        canvas.addEventListener("touchmove", e -> {
            TouchEvent te = (TouchEvent) e;
            te.preventDefault();
            if (te.getTouches().getLength() == 1 && dragging) {
                Touch t = te.getTouches().get(0);
                double dx = t.getClientX() - lastX;
                double dy = t.getClientY() - lastY;
                dragDist += Math.abs(dx) + Math.abs(dy);
                lastX = t.getClientX();
                lastY = t.getClientY();
                camYaw -= dx * 0.009;
                camPitch = Math.max(-1.35, Math.min(1.35, camPitch + dy * 0.009));
            } else if (te.getTouches().getLength() == 2) {
                Touch t0 = te.getTouches().get(0);
                Touch t1 = te.getTouches().get(1);
                double dist = Math.hypot(t1.getClientX() - t0.getClientX(), t1.getClientY() - t0.getClientY());
                if (lastPinchDist > 0 && dist > 10) {
                    targetCamDistance = Math.max(85.0, Math.min(1300.0, targetCamDistance * (lastPinchDist / dist)));
                }
                lastPinchDist = dist;
            }
        });

        canvas.addEventListener("touchend", e -> {
            dragging = false;
            lastPinchDist = -1;
        });
    }

    private void pickPlanetAt(double mx, double my) {
        WebPlanetData best = null;
        double bestDepth = Double.MAX_VALUE;
        for (WebPlanetData p : planets) {
            if (!p.visible) continue;
            double dx = mx - p.screenX;
            double dy = my - p.screenY;
            double hitR = Math.max(20.0, p.screenRadius * 1.5);
            if (dx * dx + dy * dy <= hitR * hitR && p.depth < bestDepth) {
                bestDepth = p.depth;
                best = p;
            }
        }
        if (best != null) {
            tourActive = false;
            selectPlanet(best, true);
        }
    }

    private void selectPlanet(WebPlanetData p, boolean zoomIn) {
        selectedPlanet = p;
        if (p != null && zoomIn) {
            targetCamDistance = Math.max(115.0, p.visualRadius * 7.2 + 80.0);
        }
        updateInspectPanel(p);
    }

    private void updateInspectPanel(WebPlanetData p) {
        HTMLElement swatch = doc.getElementById("planet-swatch");
        if (p == null) {
            swatch.getStyle().setProperty("background", "#ffd241");
            setTxt("p-title", "VR SOLAR SYSTEM LAB");
            setTxt("p-type", "Heliocentric Deep Space Overview");
            setTxt("v-dist", "0 – 30.05 AU");
            setTxt("v-light", "0 – 4 hr 10 min");
            setTxt("v-period", "88 d – 164.8 yrs");
            setTxt("v-speed", "5.4 – 47.4 km/s");
            setTxt("v-grav", "3.7 – 274 m/s²");
            setTxt("v-esc", "4.2 – 617 km/s");
            setTxt("v-tilt", "0.03° – 177.4°");
            setTxt("v-temp", "-200 to 5,500 °C");
            setTxt("p-atm", "Click any planet in 3D Deep Space to inspect its atmosphere, internal structure, light travel time, and gravity.");
            setTxt("p-takeaway", "LEARNING GOAL: Explore Kepler's Laws, the Goldilocks Habitable Zone, and planetary physics using the tabs above!");
            updateWeightCalc();
            return;
        }

        swatch.getStyle().setProperty("background", p.primaryHex);
        setTxt("p-title", p.name.toUpperCase());
        setTxt("p-type", p.type + "  •  Moons: " + p.moonsCount);
        setTxt("v-dist", p.distanceFromSun);
        setTxt("v-light", p.getLightTravelTime());
        setTxt("v-period", p.orbitalPeriod);
        setTxt("v-speed", p.isSun ? "220 km/s (Galactic)" : round2(p.orbitalVelocityKmS) + " km/s");
        setTxt("v-grav", p.gravity);
        setTxt("v-esc", round1(p.escapeVelocityKmS) + " km/s");
        setTxt("v-tilt", round1(p.axialTiltDeg) + "°");
        setTxt("v-temp", p.surfaceTemp);
        setTxt("p-atm", "Atmosphere: " + p.atmosphereComp + "\nStructure: " + p.internalStructure);
        setTxt("p-takeaway", "KEY TAKEAWAY: " + p.learningTakeaway);
        updateWeightCalc();

        // Check active 3D Discovery Mission
        if (missionIndex < missions.length && p.name.equalsIgnoreCase(missions[missionIndex][0])) {
            missionsDone++;
            String note = missions[missionIndex][2];
            missionIndex++;
            updateMissionCard(note, true);
        }
    }

    private void updateWeightCalc() {
        HTMLInputElement inp = (HTMLInputElement) doc.getElementById("mass-input");
        double massKg = 65.0;
        try { massKg = Double.parseDouble(inp.getValue()); } catch (Exception ignored) {}
        if (selectedPlanet == null) {
            setTxt("calc-result", "Select a planet to calculate!");
            return;
        }
        double w = massKg * (selectedPlanet.gravityMs2 / 9.81);
        if (selectedPlanet.isSun) {
            setTxt("calc-result", "On Sun: " + (int) w + " kg-f (27.9x Earth)");
        } else {
            double age = 20.0 / selectedPlanet.orbitalPeriodYears;
            setTxt("calc-result", "Weight: " + round1(w) + " kg  |  20 Earth yrs = " + round2(age) + " yrs");
        }
    }

    private void setTxt(String id, String text) {
        doc.getElementById(id).setTextContent(text);
    }

    // ==================== 60 FPS ANIMATION & 3D RENDERING ====================
    private void requestNextFrame() {
        Window.requestAnimationFrame(this::frame);
    }

    private void frame(double nowMs) {
        if (lastTimeMs == 0) lastTimeMs = nowMs;
        double dt = Math.min(0.05, Math.max(0.0, (nowMs - lastTimeMs) / 1000.0));
        lastTimeMs = nowMs;
        elapsedSec += dt;

        if (!paused) {
            double simDt = dt * timeScale;
            for (WebPlanetData p : planets) p.updatePosition(simDt);
            moonAngle = (moonAngle + simDt * 3.8) % (Math.PI * 2.0);
            if (showAsteroids) {
                for (int i = 0; i < astAng.length; i++) {
                    astAng[i] = (astAng[i] + astSpd[i] * simDt) % (Math.PI * 2.0);
                }
            }
        }

        if (tourActive) {
            tourTimer += dt;
            if (tourTimer >= 5.5) {
                tourTimer = 0;
                tourIndex = (tourIndex + 1) % planets.size();
                selectPlanet(planets.get(tourIndex), true);
            }
            camYaw += dt * 0.18;
        }

        double tx = (selectedPlanet != null) ? selectedPlanet.wx : 0;
        double ty = (selectedPlanet != null) ? selectedPlanet.wy : 0;
        double tz = (selectedPlanet != null) ? selectedPlanet.wz : 0;
        double lerp = Math.min(1.0, dt * 6.0);
        focusX += (tx - focusX) * lerp;
        focusY += (ty - focusY) * lerp;
        focusZ += (tz - focusZ) * lerp;
        camDistance += (targetCamDistance - camDistance) * Math.min(1.0, dt * 7.0);

        render();
        requestNextFrame();
    }

    private void render() {
        int w = canvas.getWidth();
        int h = canvas.getHeight();
        if (vrStereoMode) {
            int hw = w / 2;
            ctx.save();
            ctx.beginPath(); ctx.rect(0, 0, hw, h); ctx.clip();
            eyeOffsetX = -6.5;
            renderViewport(0, hw, h, false);
            ctx.restore();

            ctx.save();
            ctx.beginPath(); ctx.rect(hw, 0, w - hw, h); ctx.clip();
            eyeOffsetX = 6.5;
            renderViewport(hw, w - hw, h, false);
            ctx.restore();

            eyeOffsetX = 0;
            ctx.setFillStyle("#000");
            ctx.fillRect(hw - 2, 0, 4, h);
        } else {
            eyeOffsetX = 0;
            renderViewport(0, w, h, true);
        }
    }

    private double[] toCam(double wx, double wy, double wz) {
        double rx = wx - focusX, ry = wy - focusY, rz = wz - focusZ;
        double cy = Math.cos(-camYaw), sy = Math.sin(-camYaw);
        double x1 = rx * cy + rz * sy;
        double z1 = -rx * sy + rz * cy;
        double cp = Math.cos(camPitch), sp = Math.sin(camPitch);
        double y2 = ry * cp - z1 * sp;
        double z2 = ry * sp + z1 * cp;
        return new double[]{x1 - eyeOffsetX, y2, z2 + camDistance};
    }

    private double[] project(double wx, double wy, double wz, int vx, int vw, int vh) {
        double[] c = toCam(wx, wy, wz);
        if (c[2] <= 8.0) return null;
        double fov = Math.min(vw, vh) * 0.92;
        return new double[]{vx + vw * 0.5 + (c[0] * fov) / c[2], vh * 0.5 + (c[1] * fov) / c[2], c[2]};
    }

    private void renderViewport(int vx, int vw, int vh, boolean showHud) {
        double fov = Math.min(vw, vh) * 0.92;

        // 1. Deep Space Starfield & Nebula
        CanvasGradient bg = ctx.createRadialGradient(vx + vw * 0.5, vh * 0.48, 10, vx + vw * 0.5, vh * 0.48, Math.max(vw, vh) * 0.78);
        bg.addColorStop(0, "#0c1224");
        bg.addColorStop(0.55, "#060914");
        bg.addColorStop(1, "#020308");
        ctx.setFillStyle(bg);
        ctx.fillRect(vx, 0, vw, vh);

        double shiftX = (camYaw / (Math.PI * 2.0)) * 0.5;
        for (int i = 0; i < starX.length; i++) {
            double sx = ((starX[i] - shiftX) % 1.0 + 1.0) % 1.0;
            double tw = 0.65 + 0.35 * Math.sin(elapsedSec * 2.2 + i * 1.4);
            double a = Math.min(1.0, starBright[i] * tw);
            ctx.setFillStyle("rgba(225,238,255," + round2(a) + ")");
            int sz = (i % 8 == 0) ? 2 : 1;
            ctx.fillRect(vx + sx * vw, starY[i] * vh, sz, sz);
        }

        // 2. Goldilocks Habitable Zone
        if (showHabitableZone) drawHabitableZone(vx, vw, vh);

        // 3. Orbits
        if (showOrbits) drawOrbits(vx, vw, vh);

        // 4. Depth-sorted Planets, Moon, and Asteroids
        List<double[]> drawOrder = new ArrayList<>(planets.size() + 2);
        for (int i = 0; i < planets.size(); i++) {
            WebPlanetData p = planets.get(i);
            double[] c = toCam(p.wx, p.wy, p.wz);
            if (c[2] <= 8.0) { p.visible = false; continue; }
            p.visible = true;
            p.depth = c[2];
            p.screenX = vx + vw * 0.5 + (c[0] * fov) / c[2];
            p.screenY = vh * 0.5 + (c[1] * fov) / c[2];
            p.screenRadius = Math.max(2.5, (p.visualRadius * fov) / c[2]);
            drawOrder.add(new double[]{c[2], i});
        }
        drawOrder.sort(Comparator.comparingDouble((double[] a) -> a[0]).reversed());

        // Asteroids (drawn cleanly with subtle alpha)
        if (showAsteroids) {
            ctx.setFillStyle("rgba(165,158,150,0.72)");
            for (int i = 0; i < astR.length; i++) {
                double[] p = project(Math.cos(astAng[i]) * astR[i], astY[i], Math.sin(astAng[i]) * astR[i], vx, vw, vh);
                if (p != null) {
                    double ar = Math.max(1.0, (astSz[i] * fov) / p[2]);
                    ctx.fillRect(p[0], p[1], ar, ar);
                }
            }
        }

        for (double[] item : drawOrder) {
            WebPlanetData p = planets.get((int) item[1]);
            drawPlanet(p, vx, vw, vh);
            if (p.hasMoon) {
                double mx = p.wx + Math.cos(moonAngle) * 16.0;
                double my = p.wy + Math.sin(moonAngle) * 4.0;
                double mz = p.wz + Math.sin(moonAngle) * 16.0;
                double[] mp = project(mx, my, mz, vx, vw, vh);
                if (mp != null) {
                    double mr = Math.max(1.8, (2.2 * fov) / mp[2]);
                    ctx.setFillStyle("#cdcfd6");
                    ctx.beginPath();
                    ctx.arc(mp[0], mp[1], mr, 0, Math.PI * 2);
                    ctx.fill();
                }
            }
        }

        // 5. Physics Vectors
        if (showPhysicsVectors) drawPhysicsVectors(vx, vw, vh);

        // 6. Labels & Reticle
        if (showLabels) {
            ctx.setFont("bold 11px sans-serif");
            for (WebPlanetData p : planets) {
                if (!p.visible) continue;
                ctx.setFillStyle(p == selectedPlanet ? "#00f5ff" : "rgba(220,238,255,0.82)");
                ctx.fillText(p.name, p.screenX + p.screenRadius + 6, p.screenY - p.screenRadius * 0.35);
            }
        }
        if (selectedPlanet != null && selectedPlanet.visible) {
            double r = Math.max(20.0, selectedPlanet.screenRadius * 1.42);
            ctx.setStrokeStyle("rgba(0,245,255,0.88)");
            ctx.setLineWidth(1.8);
            for (int i = 0; i < 4; i++) {
                double st = elapsedSec * 1.4 + i * Math.PI * 0.5 + 0.2;
                ctx.beginPath();
                ctx.arc(selectedPlanet.screenX, selectedPlanet.screenY, r, st, st + 0.95);
                ctx.stroke();
            }
        }

        // 7. Minimal VR Solar Lab HUD
        if (showHud) {
            ctx.setFillStyle("rgba(8,16,28,0.72)");
            ctx.fillRect(12, 10, 260, 40);
            ctx.setStrokeStyle("rgba(0,232,255,0.45)");
            ctx.setLineWidth(1.0);
            ctx.strokeRect(12, 10, 260, 40);
            ctx.setFont("bold 11px monospace");
            ctx.setFillStyle("#00eeff");
            String foc = (selectedPlanet != null) ? selectedPlanet.name.toUpperCase() : "FULL SOLAR SYSTEM";
            ctx.fillText("VR SOLAR LAB // " + foc, 20, 27);
            ctx.setFont("10px monospace");
            ctx.setFillStyle("#9ccde8");
            ctx.fillText((showPhysicsVectors ? "VECTORS: ON  " : "") + (showHabitableZone ? "HABITABLE ZONE: ON" : "DEEP SPACE"), 20, 42);
        }
    }

    private void drawHabitableZone(int vx, int vw, int vh) {
        int segs = 64;
        ctx.beginPath();
        boolean ok = true;
        for (int i = 0; i <= segs; i++) {
            double ang = (Math.PI * 2.0 * i) / segs;
            double[] p = project(Math.cos(ang) * 132.0, 0, Math.sin(ang) * 132.0, vx, vw, vh);
            if (p == null) { ok = false; break; }
            if (i == 0) ctx.moveTo(p[0], p[1]); else ctx.lineTo(p[0], p[1]);
        }
        if (ok) {
            for (int i = segs; i >= 0; i--) {
                double ang = (Math.PI * 2.0 * i) / segs;
                double[] p = project(Math.cos(ang) * 86.0, 0, Math.sin(ang) * 86.0, vx, vw, vh);
                if (p == null) { ok = false; break; }
                ctx.lineTo(p[0], p[1]);
            }
            ctx.closePath();
            ctx.setFillStyle("rgba(45,220,120,0.14)");
            ctx.fill();
            ctx.setStrokeStyle("rgba(65,245,145,0.38)");
            ctx.setLineWidth(1.0);
            ctx.stroke();
        }
    }

    private void drawOrbits(int vx, int vw, int vh) {
        int segs = 64;
        for (WebPlanetData p : planets) {
            if (p.isSun) continue;
            boolean sel = (p == selectedPlanet);
            ctx.setStrokeStyle(sel ? "rgba(0,240,255,0.72)" : "rgba(130,185,230,0.25)");
            ctx.setLineWidth(sel ? 1.8 : 1.0);
            double a = p.orbitRadius;
            double b = a * Math.sqrt(1.0 - p.eccentricity * p.eccentricity);
            double inc = Math.toRadians(p.inclinationDeg);

            ctx.beginPath();
            boolean started = false;
            for (int i = 0; i <= segs; i++) {
                double ang = (Math.PI * 2.0 * i) / segs;
                double x = a * Math.cos(ang) - (a * p.eccentricity * 0.5);
                double zRaw = b * Math.sin(ang);
                double[] pt = project(x, zRaw * Math.sin(inc), zRaw * Math.cos(inc), vx, vw, vh);
                if (pt == null) { started = false; continue; }
                if (!started) { ctx.moveTo(pt[0], pt[1]); started = true; } else ctx.lineTo(pt[0], pt[1]);
            }
            ctx.stroke();

            if (showPerihelion && (sel || p.eccentricity >= 0.08)) {
                double[] peri = project(a - a * p.eccentricity * 0.5, 0, 0, vx, vw, vh);
                double[] aphe = project(-a - a * p.eccentricity * 0.5, 0, 0, vx, vw, vh);
                ctx.setFont("9px monospace");
                if (peri != null) {
                    ctx.setFillStyle("#ffc346");
                    ctx.fillRect(peri[0] - 2, peri[1] - 2, 5, 5);
                    ctx.fillText("Perihelion", peri[0] + 5, peri[1]);
                }
                if (aphe != null) {
                    ctx.setFillStyle("#78beff");
                    ctx.fillRect(aphe[0] - 2, aphe[1] - 2, 5, 5);
                    ctx.fillText("Aphelion", aphe[0] + 5, aphe[1]);
                }
            }
        }
    }

    private void drawPlanet(WebPlanetData p, int vx, int vw, int vh) {
        double sx = p.screenX, sy = p.screenY, r = p.screenRadius;
        if (p.isSun) {
            double outerR = r * 2.4 * (1.0 + 0.04 * Math.sin(elapsedSec * 3.0));
            CanvasGradient cor = ctx.createRadialGradient(sx, sy, r * 0.2, sx, sy, outerR);
            cor.addColorStop(0, "rgba(255,250,210,1)");
            cor.addColorStop(0.35, "rgba(255,195,65,0.72)");
            cor.addColorStop(0.7, "rgba(255,110,20,0.25)");
            cor.addColorStop(1, "rgba(255,80,0,0)");
            ctx.setFillStyle(cor);
            ctx.beginPath(); ctx.arc(sx, sy, outerR, 0, Math.PI * 2); ctx.fill();

            CanvasGradient core = ctx.createRadialGradient(sx - r * 0.2, sy - r * 0.2, r * 0.1, sx, sy, r);
            core.addColorStop(0, "#ffffe8");
            core.addColorStop(0.62, "#ffc634");
            core.addColorStop(1, "#eb6612");
            ctx.setFillStyle(core);
            ctx.beginPath(); ctx.arc(sx, sy, r, 0, Math.PI * 2); ctx.fill();
            return;
        }

        if (p.hasRings) drawRings(p, true, vx, vw, vh);

        if (p.atmRgba != null && r > 4.0) {
            CanvasGradient atm = ctx.createRadialGradient(sx, sy, r * 0.7, sx, sy, r * 1.38);
            atm.addColorStop(0, p.atmRgba);
            atm.addColorStop(1, "rgba(0,0,0,0)");
            ctx.setFillStyle(atm);
            ctx.beginPath(); ctx.arc(sx, sy, r * 1.38, 0, Math.PI * 2); ctx.fill();
        }

        // Directional sunlit gradient from Sun (0,0,0)
        double[] sunC = toCam(0, 0, 0);
        double[] pC = toCam(p.wx, p.wy, p.wz);
        double dx = sunC[0] - pC[0], dy = sunC[1] - pC[1], dz = sunC[2] - pC[2];
        double dLen = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double hx = sx + (dx / dLen) * r * 0.42;
        double hy = sy + (dy / dLen) * r * 0.42;

        CanvasGradient body = ctx.createRadialGradient(hx, hy, r * 0.08, sx, sy, r * 1.25);
        body.addColorStop(0, p.primaryHex);
        body.addColorStop(0.65, p.secondaryHex);
        body.addColorStop(1, "#070b14");
        ctx.setFillStyle(body);
        ctx.beginPath(); ctx.arc(sx, sy, r, 0, Math.PI * 2); ctx.fill();

        if (p.hasRings) drawRings(p, false, vx, vw, vh);
    }

    private void drawRings(WebPlanetData p, boolean backHalf, int vx, int vw, int vh) {
        double tilt = Math.toRadians(p.axialTiltDeg);
        double ct = Math.cos(tilt), st = Math.sin(tilt);
        int segs = 56, bands = 4;
        ctx.setLineWidth(Math.max(1.4, p.screenRadius * 0.14));

        for (int b = 0; b < bands; b++) {
            double frac = b / (double) (bands - 1);
            double ringR = p.visualRadius * (p.ringInnerFactor + frac * (p.ringOuterFactor - p.ringInnerFactor));
            double alpha = 0.45 + 0.35 * Math.sin(frac * Math.PI);
            ctx.setStrokeStyle("rgba(" + p.ringRgb + "," + round2(alpha) + ")");
            ctx.beginPath();
            boolean inStroke = false;
            for (int i = 0; i <= segs; i++) {
                double ang = (Math.PI * 2.0 * i) / segs;
                double lx = Math.cos(ang) * ringR;
                double lz = Math.sin(ang) * ringR;
                double wy = -lz * st;
                double wz = lz * ct;
                double[] cam = toCam(p.wx + lx, p.wy + wy, p.wz + wz);
                if ((cam[2] > p.depth) != backHalf) { inStroke = false; continue; }
                double[] pt = project(p.wx + lx, p.wy + wy, p.wz + wz, vx, vw, vh);
                if (pt == null) { inStroke = false; continue; }
                if (!inStroke) { ctx.moveTo(pt[0], pt[1]); inStroke = true; } else ctx.lineTo(pt[0], pt[1]);
            }
            ctx.stroke();
        }
    }

    private void drawPhysicsVectors(int vx, int vw, int vh) {
        for (WebPlanetData p : planets) {
            if (p.isSun || !p.visible) continue;
            double[] p0 = project(p.wx, p.wy, p.wz, vx, vw, vh);
            if (p0 == null) continue;

            double vLen = 14.0 + p.orbitalVelocityKmS * 0.65;
            double[] pv = project(p.wx + p.vx * vLen, p.wy + p.vy * vLen, p.wz + p.vz * vLen, vx, vw, vh);
            if (pv != null) drawArrow(p0[0], p0[1], pv[0], pv[1], "#3cff8c");

            double dist = Math.max(1e-6, Math.sqrt(p.wx * p.wx + p.wy * p.wy + p.wz * p.wz));
            double fgLen = Math.max(16.0, 48.0 / Math.sqrt(Math.max(0.3, p.semiMajorAxisAU)));
            double[] pfg = project(p.wx - (p.wx / dist) * fgLen, p.wy - (p.wy / dist) * fgLen, p.wz - (p.wz / dist) * fgLen, vx, vw, vh);
            if (pfg != null) drawArrow(p0[0], p0[1], pfg[0], pfg[1], "#ff5555");
        }
    }

    private void drawArrow(double x1, double y1, double x2, double y2, String color) {
        ctx.setStrokeStyle(color);
        ctx.setLineWidth(2.0);
        ctx.beginPath();
        ctx.moveTo(x1, y1);
        ctx.lineTo(x2, y2);
        double ang = Math.atan2(y2 - y1, x2 - x1);
        ctx.lineTo(x2 - 7 * Math.cos(ang - 0.45), y2 - 7 * Math.sin(ang - 0.45));
        ctx.moveTo(x2, y2);
        ctx.lineTo(x2 - 7 * Math.cos(ang + 0.45), y2 - 7 * Math.sin(ang + 0.45));
        ctx.stroke();
    }

    private static String round1(double v) {
        return String.valueOf(Math.round(v * 10.0) / 10.0);
    }

    private static String round2(double v) {
        double r = Math.round(v * 100.0) / 100.0;
        String s = String.valueOf(r);
        int dot = s.indexOf('.');
        if (dot < 0) return s + ".00";
        if (s.length() - dot == 2) return s + "0";
        return s;
    }

    private static String padRight(String s, int n) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < n) sb.append(' ');
        return sb.toString();
    }

    private static String padLeft(String s, int n) {
        StringBuilder sb = new StringBuilder();
        while (sb.length() + s.length() < n) sb.append(' ');
        sb.append(s);
        return sb.toString();
    }
}
