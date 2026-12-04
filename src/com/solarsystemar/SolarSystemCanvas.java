package com.solarsystemar;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Pure Java 3D Deep Space Solar System Renderer & Interactive Astrophysics Lab.
 * Features:
 *  - Clean Deep Space starfield & nebula backdrop
 *  - Educational 3D Physics Overlays: Goldilocks Habitable Zone, Velocity (v) & Gravity (Fg) Vectors,
 *    Kepler Perihelion/Aphelion markers
 *  - Smooth 3D Orbit Camera + Optional VR Spaceship Free-Flight & Stereoscopic 3D Mode
 */
public class SolarSystemCanvas extends JPanel {

    private final List<PlanetData> planets;
    private final Consumer<PlanetData> onPlanetSelected;

    // Deep Space starfield
    private final double[] starX = new double[260];
    private final double[] starY = new double[260];
    private final float[] starBright = new float[260];

    // 3D Asteroid Belt particles
    private static class Asteroid {
        double orbitR, angle, speed, yOffset, size;
        Color color;
    }
    private final List<Asteroid> asteroids = new ArrayList<>();

    // Earth's Moon state
    private double moonAngle = 0.0;

    // Orbit Camera state
    private double camYaw = 0.45;
    private double camPitch = 0.44;
    private double camDistance = 540.0;
    private double targetCamDistance = 540.0;
    private Vec3 panOffset = new Vec3(0, 0, 0);
    private Vec3 focusTarget = new Vec3(0, 0, 0);
    private PlanetData selectedPlanet = null;

    // Stereoscopic VR 3D Toggle
    private boolean vrStereoMode = false;

    // Simulation & Educational Physics Lab Toggles
    private boolean paused = false;
    private double timeScale = 1.0;
    private boolean showOrbits = true;
    private boolean showLabels = true;
    private boolean showAsteroids = true;
    private boolean showHabitableZone = true;
    private boolean showPhysicsVectors = false;
    private boolean showPerihelionMarkers = false;

    // Guided Tour
    private boolean tourActive = false;
    private int tourIndex = 0;
    private double tourTimer = 0.0;

    // Mouse interaction
    private Point lastMouse = null;
    private boolean draggingPan = false;
    private boolean draggingLeft = false;
    private int dragDistance = 0;

    // Timing & FPS
    private long lastFrameNs = System.nanoTime();
    private double elapsedSec = 0.0;
    private int fpsCounter = 0;
    private int currentFps = 60;
    private long lastFpsTimeMs = System.currentTimeMillis();

    // Per-pass camera state
    private double effYaw, effPitch;
    private Vec3 effFocus = new Vec3(0, 0, 0);
    private double eyeOffsetX = 0.0;

    public SolarSystemCanvas(List<PlanetData> planets, Consumer<PlanetData> onPlanetSelected) {
        this.planets = planets;
        this.onPlanetSelected = onPlanetSelected;
        setBackground(Color.BLACK);
        setFocusable(true);

        for (int i = 0; i < starX.length; i++) {
            starX[i] = Math.random();
            starY[i] = Math.random();
            starBright[i] = 0.30f + (float) (Math.random() * 0.70);
        }

        initAsteroids();
        initMouseAndKeyboardListeners();

        Timer timer = new Timer(16, e -> tick());
        timer.start();
    }

    private void initAsteroids() {
        for (int i = 0; i < 220; i++) {
            Asteroid a = new Asteroid();
            a.orbitR = 142.0 + Math.random() * 18.0;
            a.angle = Math.random() * Math.PI * 2.0;
            a.speed = 0.42 + Math.random() * 0.14;
            a.yOffset = (Math.random() - 0.5) * 6.0;
            a.size = 1.2 + Math.random() * 1.8;
            int shade = 125 + (int) (Math.random() * 70);
            a.color = new Color(shade, shade - 8, shade - 16, 195);
            asteroids.add(a);
        }
    }

    private void initMouseAndKeyboardListeners() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                lastMouse = e.getPoint();
                dragDistance = 0;
                draggingPan = SwingUtilities.isRightMouseButton(e) || e.isShiftDown();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                draggingPan = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (lastMouse == null) return;
                int dx = e.getX() - lastMouse.x;
                int dy = e.getY() - lastMouse.y;
                dragDistance += Math.abs(dx) + Math.abs(dy);
                lastMouse = e.getPoint();

                if (draggingPan) {
                    panOffset.x += dx * 0.65;
                    panOffset.y += dy * 0.65;
                } else {
                    camYaw -= dx * 0.008;
                    camPitch = Math.max(-1.35, Math.min(1.35, camPitch + dy * 0.008));
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                requestFocusInWindow();
                if (dragDistance > 8) return;
                if (e.getClickCount() == 2) {
                    resetView();
                    return;
                }
                pickPlanetAt(e.getX(), e.getY());
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = Math.pow(1.12, e.getPreciseWheelRotation());
                targetCamDistance = Math.max(85.0, Math.min(1300.0, targetCamDistance * factor));
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);
    }

    private void tick() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastFrameNs) / 1e9);
        lastFrameNs = now;
        elapsedSec += dt;

        fpsCounter++;
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastFpsTimeMs >= 1000) {
            currentFps = fpsCounter;
            fpsCounter = 0;
            lastFpsTimeMs = nowMs;
        }

        if (!paused) {
            double simDt = dt * timeScale;
            for (PlanetData p : planets) {
                p.updatePosition(simDt);
            }
            moonAngle = (moonAngle + simDt * 3.8) % (Math.PI * 2.0);
            if (showAsteroids) {
                for (Asteroid a : asteroids) {
                    a.angle = (a.angle + a.speed * simDt) % (Math.PI * 2.0);
                }
            }
        }

        if (tourActive) {
            tourTimer += dt;
            if (tourTimer >= 5.5) {
                tourTimer = 0.0;
                tourIndex = (tourIndex + 1) % planets.size();
                selectPlanet(planets.get(tourIndex), true);
            }
            camYaw += dt * 0.18;
        }
        Vec3 desiredFocus = (selectedPlanet != null) ? selectedPlanet.worldPos : new Vec3(0, 0, 0);
        focusTarget = Vec3.lerp(focusTarget, desiredFocus, Math.min(1.0, dt * 6.0));
        camDistance += (targetCamDistance - camDistance) * Math.min(1.0, dt * 7.0);

        repaint();
    }

    // --- Public Controls API ---
    public void selectPlanet(PlanetData p, boolean zoomIn) {
        this.selectedPlanet = p;
        if (p != null && zoomIn) {
            targetCamDistance = Math.max(115.0, p.visualRadius * 7.2 + 80.0);
        }
        if (onPlanetSelected != null) {
            onPlanetSelected.accept(p);
        }
    }

    public void resetView() {
        tourActive = false;
        selectedPlanet = null;
        panOffset = new Vec3(0, 0, 0);
        targetCamDistance = 540.0;
        camPitch = 0.44;
        if (onPlanetSelected != null) onPlanetSelected.accept(null);
    }

    public void toggleTour() {
        tourActive = !tourActive;
        if (tourActive) {
            tourIndex = 0;
            tourTimer = 0.0;
            selectPlanet(planets.get(0), true);
        }
    }

    public void setVrStereoMode(boolean enabled) { this.vrStereoMode = enabled; }
    public boolean isTourActive() { return tourActive; }
    public void setPaused(boolean p) { this.paused = p; }
    public boolean isPaused() { return paused; }
    public void setTimeScale(double s) { this.timeScale = s; }
    public void setShowOrbits(boolean v) { this.showOrbits = v; }
    public void setShowLabels(boolean v) { this.showLabels = v; }
    public void setShowAsteroids(boolean v) { this.showAsteroids = v; }
    public void setShowHabitableZone(boolean v) { this.showHabitableZone = v; }
    public void setShowPhysicsVectors(boolean v) { this.showPhysicsVectors = v; }
    public void setShowPerihelionMarkers(boolean v) { this.showPerihelionMarkers = v; }
    public PlanetData getSelectedPlanet() { return selectedPlanet; }

    private void pickPlanetAt(int mx, int my) {
        PlanetData best = null;
        double bestDepth = Double.MAX_VALUE;
        for (PlanetData p : planets) {
            if (!p.visible) continue;
            double dx = mx - p.screenX;
            double dy = my - p.screenY;
            double hitR = Math.max(18.0, p.screenRadius * 1.45);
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

    // --- 3D Projection Math ---
    private Vec3 worldToCamera(Vec3 worldPt) {
        Vec3 rel = worldPt.sub(effFocus);
        Vec3 r = rel.rotateY(-effYaw).rotateX(effPitch);
        r.x -= eyeOffsetX;
        r.z += camDistance;
        return r;
    }

    private Point2D.Double projectPoint(Vec3 worldPt, int viewX, int viewW, int viewH) {
        Vec3 c = worldToCamera(worldPt);
        if (c.z <= 8.0) return null;
        double fov = Math.min(viewW, viewH) * 0.92;
        double sx = viewX + (viewW * 0.5 + panOffset.x) + (c.x * fov) / c.z;
        double sy = (viewH * 0.5 + panOffset.y) + (c.y * fov) / c.z;
        return new Point2D.Double(sx, sy);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        if (vrStereoMode) {
            int halfW = w / 2;
            Shape origClip = g.getClip();

            g.setClip(0, 0, halfW, h);
            eyeOffsetX = -6.5;
            renderViewport(g, 0, halfW, h, false);

            g.setClip(halfW, 0, w - halfW, h);
            eyeOffsetX = 6.5;
            renderViewport(g, halfW, w - halfW, h, false);

            g.setClip(origClip);
            eyeOffsetX = 0.0;

            g.setColor(Color.BLACK);
            g.fillRect(halfW - 3, 0, 6, h);
            g.setColor(new Color(0, 235, 255, 110));
            g.setStroke(new BasicStroke(2.0f));
            g.drawRoundRect(8, 8, halfW - 16, h - 16, 48, 48);
            g.drawRoundRect(halfW + 8, 8, w - halfW - 16, h - 16, 48, 48);
        } else {
            eyeOffsetX = 0.0;
            renderViewport(g, 0, w, h, true);
        }
    }

    private void renderViewport(Graphics2D g, int viewX, int viewW, int viewH, boolean drawHud) {
        double fov = Math.min(viewW, viewH) * 0.92;
        effYaw = camYaw;
        effPitch = camPitch;
        effFocus = focusTarget;

        // 1. Clean Deep Space Starfield & Nebula Backdrop
        Graphics2D bgG = (Graphics2D) g.create(viewX, 0, viewW, viewH);
        drawDeepSpaceBackdrop(bgG, viewW, viewH);
        bgG.dispose();

        // 2. Goldilocks Habitable Zone (0.95 – 1.67 AU band around Earth & Mars)
        if (showHabitableZone) {
            drawHabitableZone(g, viewX, viewW, viewH);
        }

        // 3. Orbital paths + optional Kepler Perihelion / Aphelion markers
        if (showOrbits) {
            drawOrbits(g, viewX, viewW, viewH);
        }

        // 4. Depth-sorted Planets, Moon, and Asteroid Belt
        List<RenderItem> items = new ArrayList<>(planets.size() + asteroids.size() + 2);
        double offX = panOffset.x;
        double offY = panOffset.y;

        for (PlanetData p : planets) {
            Vec3 camPos = worldToCamera(p.worldPos);
            if (camPos.z <= 8.0) {
                p.visible = false;
                continue;
            }
            p.visible = true;
            p.depth = camPos.z;
            p.screenX = viewX + (viewW * 0.5 + offX) + (camPos.x * fov) / camPos.z;
            p.screenY = (viewH * 0.5 + offY) + (camPos.y * fov) / camPos.z;
            p.screenRadius = Math.max(2.5, (p.visualRadius * fov) / camPos.z);

            final PlanetData planetRef = p;
            items.add(new RenderItem(camPos.z, g2 -> drawPlanet(g2, planetRef, viewX, viewW, viewH)));

            if (p.hasMoon) {
                double mR = 16.0;
                Vec3 moonWorld = p.worldPos.add(new Vec3(
                    Math.cos(moonAngle) * mR, Math.sin(moonAngle) * mR * 0.25, Math.sin(moonAngle) * mR
                ));
                Vec3 moonCam = worldToCamera(moonWorld);
                if (moonCam.z > 8.0) {
                    double mx = viewX + (viewW * 0.5 + offX) + (moonCam.x * fov) / moonCam.z;
                    double my = (viewH * 0.5 + offY) + (moonCam.y * fov) / moonCam.z;
                    double mr = Math.max(1.8, (2.2 * fov) / moonCam.z);
                    items.add(new RenderItem(moonCam.z, g2 -> {
                        g2.setColor(new Color(205, 205, 212));
                        g2.fill(new Ellipse2D.Double(mx - mr, my - mr, mr * 2, mr * 2));
                    }));
                }
            }
        }

        if (showAsteroids) {
            for (Asteroid a : asteroids) {
                Vec3 aw = new Vec3(Math.cos(a.angle) * a.orbitR, a.yOffset, Math.sin(a.angle) * a.orbitR);
                Vec3 ac = worldToCamera(aw);
                if (ac.z > 10.0) {
                    double ax = viewX + (viewW * 0.5 + offX) + (ac.x * fov) / ac.z;
                    double ay = (viewH * 0.5 + offY) + (ac.y * fov) / ac.z;
                    double ar = Math.max(1.0, (a.size * fov) / ac.z);
                    final Color col = a.color;
                    items.add(new RenderItem(ac.z, g2 -> {
                        g2.setColor(col);
                        g2.fill(new Ellipse2D.Double(ax - ar * 0.5, ay - ar * 0.5, ar, ar));
                    }));
                }
            }
        }

        items.sort(Comparator.comparingDouble((RenderItem it) -> it.depth).reversed());
        for (RenderItem it : items) it.drawAction.accept(g);

        // 5. Educational 3D Physics Vectors: Velocity (green) & Gravity Pull (red)
        if (showPhysicsVectors) {
            drawPhysicsVectors(g, viewX, viewW, viewH);
        }

        // 6. Labels & Selection Reticle
        if (showLabels) drawPlanetLabels(g);
        if (selectedPlanet != null && selectedPlanet.visible) drawSelectionReticle(g, selectedPlanet);

        // 7. Clean Deep Space Observatory Telemetry HUD
        if (drawHud) {
            drawDeepSpaceHud(g, viewW, viewH);
        }
    }

    private void drawDeepSpaceBackdrop(Graphics2D g, int w, int h) {
        RadialGradientPaint bg = new RadialGradientPaint(
            new Point2D.Double(w * 0.5, h * 0.48),
            Math.max(w, h) * 0.78f,
            new float[]{0f, 0.55f, 1f},
            new Color[]{new Color(12, 18, 36), new Color(6, 9, 20), new Color(2, 3, 8)}
        );
        g.setPaint(bg);
        g.fillRect(0, 0, w, h);

        // Subtle Milky Way nebula clouds
        RadialGradientPaint neb1 = new RadialGradientPaint(
            new Point2D.Double(w * 0.22, h * 0.28), w * 0.42f,
            new float[]{0f, 1f},
            new Color[]{new Color(52, 24, 92, 42), new Color(0, 0, 0, 0)}
        );
        g.setPaint(neb1);
        g.fillRect(0, 0, w, h);

        RadialGradientPaint neb2 = new RadialGradientPaint(
            new Point2D.Double(w * 0.78, h * 0.72), w * 0.38f,
            new float[]{0f, 1f},
            new Color[]{new Color(18, 62, 105, 36), new Color(0, 0, 0, 0)}
        );
        g.setPaint(neb2);
        g.fillRect(0, 0, w, h);

        double shiftX = (effYaw / (Math.PI * 2.0)) * 0.5;
        for (int i = 0; i < starX.length; i++) {
            double sx = ((starX[i] - shiftX) % 1.0 + 1.0) % 1.0;
            int px = (int) (sx * w);
            int py = (int) (starY[i] * h);
            float twinkle = 0.65f + 0.35f * (float) Math.sin(elapsedSec * 2.3 + i * 1.4);
            int alpha = Math.min(255, (int) (starBright[i] * twinkle * 240));
            g.setColor(i % 9 == 0 ? new Color(180, 215, 255, alpha) : new Color(230, 240, 255, alpha));
            int sz = (i % 8 == 0) ? 2 : 1;
            g.fillRect(px, py, sz, sz);
        }
    }

    /**
     * Renders the Sun's Goldilocks Habitable Zone (0.95 AU to 1.67 AU) as a glowing translucent band.
     */
    private void drawHabitableZone(Graphics2D g, int viewX, int viewW, int viewH) {
        double innerR = 86.0;   // ~0.90 AU (just inside Earth's 96.0)
        double outerR = 132.0;  // ~1.60 AU (just outside Mars's 126.0)
        int segs = 72;

        Path2D.Double band = new Path2D.Double();
        boolean ok = true;
        for (int i = 0; i <= segs; i++) {
            double ang = (Math.PI * 2.0 * i) / segs;
            Point2D.Double p = projectPoint(new Vec3(Math.cos(ang) * outerR, 0, Math.sin(ang) * outerR), viewX, viewW, viewH);
            if (p == null) { ok = false; break; }
            if (i == 0) band.moveTo(p.x, p.y);
            else band.lineTo(p.x, p.y);
        }
        if (ok) {
            for (int i = segs; i >= 0; i--) {
                double ang = (Math.PI * 2.0 * i) / segs;
                Point2D.Double p = projectPoint(new Vec3(Math.cos(ang) * innerR, 0, Math.sin(ang) * innerR), viewX, viewW, viewH);
                if (p == null) { ok = false; break; }
                band.lineTo(p.x, p.y);
            }
            band.closePath();
        }
        if (ok) {
            g.setColor(new Color(45, 220, 120, 34));
            g.fill(band);
            g.setColor(new Color(65, 245, 145, 95));
            g.setStroke(new BasicStroke(1.0f));
            g.draw(band);

            Point2D.Double lbl = projectPoint(new Vec3(0, 0, outerR + 6), viewX, viewW, viewH);
            if (lbl != null) {
                g.setFont(new Font("Monospaced", Font.BOLD, 10));
                g.setColor(new Color(90, 245, 155, 210));
                g.drawString("GOLDILOCKS HABITABLE ZONE (0.95 - 1.67 AU)", (float) (lbl.x - 110), (float) lbl.y);
            }
        }
    }

    /**
     * Draws real 3D Physics Vectors on each planet:
     *  - Green Arrow: Tangential Orbital Velocity (v)
     *  - Red Arrow: Gravitational Force Pull (Fg) toward the Sun
     */
    private void drawPhysicsVectors(Graphics2D g, int viewX, int viewW, int viewH) {
        for (PlanetData p : planets) {
            if (p.isSun || !p.visible) continue;

            // Green velocity vector (scaled by real orbital speed so inner planets visibly have longer arrows!)
            double vLen = 14.0 + p.orbitalVelocityKmS * 0.65;
            Vec3 vEnd = p.worldPos.add(p.velocityDir.scale(vLen));
            Point2D.Double p0 = projectPoint(p.worldPos, viewX, viewW, viewH);
            Point2D.Double pv = projectPoint(vEnd, viewX, viewW, viewH);
            if (p0 != null && pv != null) {
                drawArrow(g, p0.x, p0.y, pv.x, pv.y, new Color(60, 255, 140, 220));
            }

            // Red gravitational pull vector pointing directly toward the Sun (0,0,0)
            Vec3 toSun = p.worldPos.scale(-1.0).normalize();
            double fgLen = Math.max(16.0, 48.0 / Math.sqrt(Math.max(0.3, p.semiMajorAxisAU)));
            Vec3 fgEnd = p.worldPos.add(toSun.scale(fgLen));
            Point2D.Double pfg = projectPoint(fgEnd, viewX, viewW, viewH);
            if (p0 != null && pfg != null) {
                drawArrow(g, p0.x, p0.y, pfg.x, pfg.y, new Color(255, 85, 85, 220));
            }
        }
    }

    private void drawArrow(Graphics2D g, double x1, double y1, double x2, double y2, Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(2.0f));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
        double ang = Math.atan2(y2 - y1, x2 - x1);
        double head = 7.0;
        g.draw(new Line2D.Double(x2, y2, x2 - head * Math.cos(ang - 0.45), y2 - head * Math.sin(ang - 0.45)));
        g.draw(new Line2D.Double(x2, y2, x2 - head * Math.cos(ang + 0.45), y2 - head * Math.sin(ang + 0.45)));
    }

    private void drawDeepSpaceHud(Graphics2D g, int w, int h) {
        // Minimal top-left Deep Space Observatory badge
        g.setColor(new Color(8, 16, 28, 170));
        g.fillRoundRect(16, 14, 295, 48, 10, 10);
        g.setColor(new Color(0, 232, 255, 105));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(16, 14, 295, 48, 10, 10);

        g.setFont(new Font("Monospaced", Font.BOLD, 12));
        g.setColor(new Color(0, 238, 255));
        String focus = (selectedPlanet != null) ? selectedPlanet.name.toUpperCase() : "FULL SOLAR SYSTEM";
        g.drawString("DEEP SPACE LAB // " + focus, 28, 33);

        g.setFont(new Font("Monospaced", Font.PLAIN, 10));
        g.setColor(new Color(160, 210, 235));
        String activeLayers = (showPhysicsVectors ? "VECTORS: ON  " : "") + (showHabitableZone ? "HABITABLE ZONE: ON  " : "") + "FPS: " + currentFps;
        g.drawString(activeLayers, 28, 51);

        // Physics Vector Legend when vectors are active
        if (showPhysicsVectors) {
            g.setColor(new Color(8, 16, 28, 185));
            g.fillRoundRect(16, 70, 255, 44, 8, 8);
            g.setFont(new Font("Monospaced", Font.BOLD, 10));
            g.setColor(new Color(60, 255, 140));
            g.drawString("--> Green: Orbital Velocity (v)", 26, 88);
            g.setColor(new Color(255, 95, 95));
            g.drawString("--> Red:   Solar Gravity Pull (Fg)", 26, 104);
        }

        // Bottom controls hint
        g.setColor(new Color(8, 16, 28, 165));
        g.fillRoundRect(16, h - 38, 435, 24, 8, 8);
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g.setColor(new Color(185, 225, 240));
        g.drawString("Drag: Orbit 3D  •  Scroll: Zoom  •  Click Planet: Inspect / Complete Mission  •  Double-Click: Reset", 26, h - 22);
    }

    private void drawOrbits(Graphics2D g, int viewX, int viewW, int viewH) {
        int segs = 72;
        for (PlanetData p : planets) {
            if (p.isSun) continue;
            boolean isSel = (p == selectedPlanet);
            g.setColor(isSel ? new Color(0, 240, 255, 175) : new Color(130, 185, 230, 62));
            g.setStroke(new BasicStroke(isSel ? 1.8f : 1.0f));

            double a = p.orbitRadius;
            double b = a * Math.sqrt(1.0 - p.eccentricity * p.eccentricity);
            double incRad = Math.toRadians(p.inclinationDeg);

            Point2D.Double prev = null;
            for (int i = 0; i <= segs; i++) {
                double ang = (Math.PI * 2.0 * i) / segs;
                double x = a * Math.cos(ang) - (a * p.eccentricity * 0.5);
                double z = b * Math.sin(ang);
                double y = z * Math.sin(incRad);
                z = z * Math.cos(incRad);

                Point2D.Double cur = projectPoint(new Vec3(x, y, z), viewX, viewW, viewH);
                if (prev != null && cur != null) g.draw(new Line2D.Double(prev.x, prev.y, cur.x, cur.y));
                prev = cur;
            }

            // Kepler's 1st Law: Perihelion (closest) & Aphelion (farthest) markers for eccentric orbits
            if (showPerihelionMarkers && (isSel || p.eccentricity >= 0.08)) {
                Point2D.Double peri = projectPoint(new Vec3(a - a * p.eccentricity * 0.5, 0, 0), viewX, viewW, viewH);
                Point2D.Double aphe = projectPoint(new Vec3(-a - a * p.eccentricity * 0.5, 0, 0), viewX, viewW, viewH);
                g.setFont(new Font("Monospaced", Font.PLAIN, 9));
                if (peri != null) {
                    g.setColor(new Color(255, 195, 70));
                    g.fill(new Ellipse2D.Double(peri.x - 3, peri.y - 3, 6, 6));
                    g.drawString("Perihelion", (float) peri.x + 5, (float) peri.y - 2);
                }
                if (aphe != null) {
                    g.setColor(new Color(120, 190, 255));
                    g.fill(new Ellipse2D.Double(aphe.x - 3, aphe.y - 3, 6, 6));
                    g.drawString("Aphelion", (float) aphe.x + 5, (float) aphe.y - 2);
                }
            }
        }
    }

    private void drawPlanet(Graphics2D g, PlanetData p, int viewX, int viewW, int viewH) {
        double sx = p.screenX, sy = p.screenY, r = p.screenRadius;
        if (p.isSun) { drawSun(g, sx, sy, r); return; }

        if (p.hasRings) drawPlanetaryRings(g, p, true, viewX, viewW, viewH);

        if (p.atmosphereColor != null && r > 4.0) {
            float glowR = (float) (r * 1.38);
            g.setPaint(new RadialGradientPaint(
                new Point2D.Double(sx, sy), glowR,
                new float[]{0.65f, 1.0f},
                new Color[]{p.atmosphereColor, new Color(0, 0, 0, 0)}
            ));
            g.fill(new Ellipse2D.Double(sx - glowR, sy - glowR, glowR * 2, glowR * 2));
        }

        Vec3 sunCam = worldToCamera(new Vec3(0, 0, 0));
        Vec3 pCam = worldToCamera(p.worldPos);
        Vec3 toSun = sunCam.sub(pCam).normalize();
        float hx = (float) (sx + toSun.x * r * 0.42);
        float hy = (float) (sy + toSun.y * r * 0.42);

        Shape oldClip = g.getClip();
        Ellipse2D.Double sphere = new Ellipse2D.Double(sx - r, sy - r, r * 2, r * 2);
        g.setClip(sphere);
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(hx, hy), (float) Math.max(1.0, r * 1.45),
            new float[]{0.0f, 0.48f, 1.0f},
            new Color[]{brighten(p.primaryColor, 1.25f), p.primaryColor, darken(p.secondaryColor, 0.22f)}
        ));
        g.fill(sphere);
        if (r > 7.5) drawSurfaceDetails(g, p, sx, sy, r);
        g.setClip(oldClip);

        if (p.hasRings) drawPlanetaryRings(g, p, false, viewX, viewW, viewH);
    }

    private void drawSun(Graphics2D g, double sx, double sy, double r) {
        double pulse = 1.0 + 0.04 * Math.sin(elapsedSec * 3.2);
        float outerR = (float) (r * 2.5 * pulse);
        g.setPaint(new RadialGradientPaint(
            new Point2D.Double(sx, sy), outerR,
            new float[]{0.0f, 0.35f, 0.7f, 1.0f},
            new Color[]{new Color(255, 250, 210, 255), new Color(255, 195, 65, 185), new Color(255, 110, 20, 70), new Color(255, 80, 0, 0)}
        ));
        g.fill(new Ellipse2D.Double(sx - outerR, sy - outerR, outerR * 2, outerR * 2));

        Shape oldClip = g.getClip();
        Ellipse2D.Double sunDisc = new Ellipse2D.Double(sx - r, sy - r, r * 2, r * 2);
        g.setClip(sunDisc);
        g.setPaint(new RadialGradientPaint(
            new Point2D.Double(sx - r * 0.18, sy - r * 0.18), (float) (r * 1.15),
            new float[]{0.0f, 0.62f, 1.0f},
            new Color[]{new Color(255, 255, 232), new Color(255, 198, 52), new Color(235, 102, 18)}
        ));
        g.fill(sunDisc);

        if (r > 12.0) {
            for (int i = 0; i < 14; i++) {
                double ang = i * 1.37 + elapsedSec * 0.25;
                double dist = ((i * 37) % 100) / 100.0 * r * 0.78;
                double pr = r * (0.12 + (i % 3) * 0.05);
                g.setColor(i % 2 == 0 ? new Color(255, 240, 140, 62) : new Color(210, 82, 12, 55));
                g.fill(new Ellipse2D.Double(sx + Math.cos(ang) * dist - pr, sy + Math.sin(ang) * dist - pr, pr * 2, pr * 2));
            }
            g.setColor(new Color(145, 48, 8, 85));
            g.fill(new Ellipse2D.Double(sx + r * 0.18, sy - r * 0.12, r * 0.16, r * 0.12));
            g.fill(new Ellipse2D.Double(sx - r * 0.34, sy + r * 0.22, r * 0.13, r * 0.10));
        }
        g.setClip(oldClip);
    }

    private void drawSurfaceDetails(Graphics2D g, PlanetData p, double sx, double sy, double r) {
        if ("Jupiter".equals(p.name) || "Saturn".equals(p.name)) {
            int bands = "Jupiter".equals(p.name) ? 6 : 4;
            for (int i = -bands / 2; i <= bands / 2; i++) {
                double by = sy + (i / (double) bands) * r * 1.65;
                g.setColor(new Color(p.secondaryColor.getRed(), p.secondaryColor.getGreen(), p.secondaryColor.getBlue(), 68));
                g.fill(new Rectangle2D.Double(sx - r, by, r * 2, r * 0.22));
            }
            if ("Jupiter".equals(p.name)) {
                g.setColor(new Color(195, 78, 52, 165));
                g.fill(new Ellipse2D.Double(sx + r * 0.12, sy + r * 0.16, r * 0.42, r * 0.24));
            }
        } else if ("Earth".equals(p.name)) {
            g.setColor(new Color(60, 175, 95, 115));
            g.fill(new Ellipse2D.Double(sx - r * 0.55, sy - r * 0.35, r * 0.72, r * 0.52));
            g.fill(new Ellipse2D.Double(sx + r * 0.10, sy + r * 0.05, r * 0.58, r * 0.45));
            g.setColor(new Color(255, 255, 255, 75));
            g.fill(new Ellipse2D.Double(sx - r * 0.65, sy - r * 0.55, r * 0.95, r * 0.22));
            g.fill(new Ellipse2D.Double(sx - r * 0.20, sy + r * 0.28, r * 0.85, r * 0.20));
        } else if ("Mars".equals(p.name)) {
            g.setColor(new Color(245, 245, 255, 150));
            g.fill(new Ellipse2D.Double(sx - r * 0.32, sy - r * 0.98, r * 0.64, r * 0.24));
        }
    }

    private void drawPlanetaryRings(Graphics2D g, PlanetData p, boolean backHalf, int viewX, int viewW, int viewH) {
        double tilt = Math.toRadians(p.axialTiltDeg);
        int segs = 64, bands = 5;
        for (int b = 0; b < bands; b++) {
            double frac = b / (double) (bands - 1);
            double ringR = p.visualRadius * (p.ringInnerFactor + frac * (p.ringOuterFactor - p.ringInnerFactor));
            int alpha = (int) (p.ringColor.getAlpha() * (0.52 + 0.48 * Math.sin(frac * Math.PI)));
            g.setColor(new Color(p.ringColor.getRed(), p.ringColor.getGreen(), p.ringColor.getBlue(), alpha));
            g.setStroke(new BasicStroke((float) Math.max(1.4, p.screenRadius * 0.13), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            Path2D.Double path = new Path2D.Double();
            boolean inStroke = false;
            for (int i = 0; i <= segs; i++) {
                double ang = (Math.PI * 2.0 * i) / segs;
                Vec3 world = p.worldPos.add(new Vec3(Math.cos(ang) * ringR, 0, Math.sin(ang) * ringR).rotateX(tilt));
                Vec3 cam = worldToCamera(world);
                if ((cam.z > p.depth) != backHalf) { inStroke = false; continue; }
                Point2D.Double cur = projectPoint(world, viewX, viewW, viewH);
                if (cur == null) { inStroke = false; continue; }
                if (!inStroke) { path.moveTo(cur.x, cur.y); inStroke = true; }
                else path.lineTo(cur.x, cur.y);
            }
            g.draw(path);
        }
    }

    private void drawPlanetLabels(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        for (PlanetData p : planets) {
            if (!p.visible) continue;
            g.setColor(p == selectedPlanet ? new Color(0, 245, 255) : new Color(220, 238, 255, 200));
            g.drawString(p.name, (float) (p.screenX + p.screenRadius + 6), (float) (p.screenY - p.screenRadius * 0.4));
        }
    }

    private void drawSelectionReticle(Graphics2D g, PlanetData p) {
        double r = Math.max(20.0, p.screenRadius * 1.42);
        double x = p.screenX, y = p.screenY;
        g.setColor(new Color(0, 245, 255, 220));
        g.setStroke(new BasicStroke(1.8f));
        double rot = elapsedSec * 1.4;
        for (int i = 0; i < 4; i++) {
            g.draw(new Arc2D.Double(x - r, y - r, r * 2, r * 2, Math.toDegrees(rot) + i * 90.0 + 12.0, 56.0, Arc2D.OPEN));
        }
        g.draw(new Line2D.Double(x - r - 6, y, x - r + 2, y));
        g.draw(new Line2D.Double(x + r - 2, y, x + r + 6, y));
        g.draw(new Line2D.Double(x, y - r - 6, x, y - r + 2));
        g.draw(new Line2D.Double(x, y + r - 2, x, y + r + 6));
    }

    private static Color brighten(Color c, float f) {
        return new Color(Math.min(255, (int) (c.getRed() * f + 35)), Math.min(255, (int) (c.getGreen() * f + 35)), Math.min(255, (int) (c.getBlue() * f + 35)));
    }
    private static Color darken(Color c, float f) {
        return new Color(Math.max(4, (int) (c.getRed() * f)), Math.max(4, (int) (c.getGreen() * f)), Math.max(8, (int) (c.getBlue() * f)));
    }

    private static class RenderItem {
        final double depth;
        final Consumer<Graphics2D> drawAction;
        RenderItem(double depth, Consumer<Graphics2D> drawAction) { this.depth = depth; this.drawAction = drawAction; }
    }
}
