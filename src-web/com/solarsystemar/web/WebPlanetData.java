package com.solarsystemar.web;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java astrophysics dataset & 3D orbital mechanics for the TeaVM web build.
 * Zero AWT dependencies — compiles ahead-of-time via TeaVM into a tiny instant-loading JS bundle.
 */
public class WebPlanetData {
    public final String name;
    public final String type;
    public final double orbitRadius;
    public final double visualRadius;
    public final double orbitSpeed;
    public final double eccentricity;
    public final double inclinationDeg;
    public final double axialTiltDeg;

    public final String primaryHex;
    public final String secondaryHex;
    public final String atmRgba;
    public final boolean isSun;
    public final boolean hasRings;
    public final double ringInnerFactor;
    public final double ringOuterFactor;
    public final String ringRgb;
    public final boolean hasMoon;

    public final double semiMajorAxisAU;
    public final double orbitalPeriodYears;
    public final double diameterKmNum;
    public final double gravityMs2;
    public final double orbitalVelocityKmS;
    public final double escapeVelocityKmS;

    public final String distanceFromSun;
    public final String orbitalPeriod;
    public final String surfaceTemp;
    public final String gravity;
    public final String moonsCount;
    public final String atmosphereComp;
    public final String internalStructure;
    public final String learningTakeaway;

    // Live 3D orbital state
    public double angleRad;
    public double wx, wy, wz;
    public double vx, vy, vz;
    public double screenX, screenY, screenRadius, depth;
    public boolean visible = true;

    public WebPlanetData(
        String name, String type,
        double orbitRadius, double visualRadius, double orbitSpeed,
        double eccentricity, double inclinationDeg, double axialTiltDeg,
        String primaryHex, String secondaryHex, String atmRgba,
        boolean isSun, boolean hasRings, double ringInnerFactor, double ringOuterFactor, String ringRgb,
        boolean hasMoon,
        double semiMajorAxisAU, double orbitalPeriodYears, double diameterKmNum,
        double gravityMs2, double orbitalVelocityKmS, double escapeVelocityKmS,
        String distanceFromSun, String orbitalPeriod, String surfaceTemp,
        String gravity, String moonsCount, String atmosphereComp,
        String internalStructure, String learningTakeaway
    ) {
        this.name = name;
        this.type = type;
        this.orbitRadius = orbitRadius;
        this.visualRadius = visualRadius;
        this.orbitSpeed = orbitSpeed;
        this.eccentricity = eccentricity;
        this.inclinationDeg = inclinationDeg;
        this.axialTiltDeg = axialTiltDeg;
        this.primaryHex = primaryHex;
        this.secondaryHex = secondaryHex;
        this.atmRgba = atmRgba;
        this.isSun = isSun;
        this.hasRings = hasRings;
        this.ringInnerFactor = ringInnerFactor;
        this.ringOuterFactor = ringOuterFactor;
        this.ringRgb = ringRgb;
        this.hasMoon = hasMoon;
        this.semiMajorAxisAU = semiMajorAxisAU;
        this.orbitalPeriodYears = orbitalPeriodYears;
        this.diameterKmNum = diameterKmNum;
        this.gravityMs2 = gravityMs2;
        this.orbitalVelocityKmS = orbitalVelocityKmS;
        this.escapeVelocityKmS = escapeVelocityKmS;
        this.distanceFromSun = distanceFromSun;
        this.orbitalPeriod = orbitalPeriod;
        this.surfaceTemp = surfaceTemp;
        this.gravity = gravity;
        this.moonsCount = moonsCount;
        this.atmosphereComp = atmosphereComp;
        this.internalStructure = internalStructure;
        this.learningTakeaway = learningTakeaway;
        this.angleRad = Math.random() * Math.PI * 2.0;
        updatePosition(0.0);
    }

    public void updatePosition(double dt) {
        if (isSun) {
            wx = wy = wz = 0;
            vx = vy = vz = 0;
            return;
        }
        angleRad = (angleRad + orbitSpeed * dt) % (Math.PI * 2.0);
        if (angleRad < 0) angleRad += Math.PI * 2.0;

        double a = orbitRadius;
        double b = orbitRadius * Math.sqrt(1.0 - eccentricity * eccentricity);
        double inc = Math.toRadians(inclinationDeg);

        wx = a * Math.cos(angleRad) - (a * eccentricity * 0.5);
        double zRaw = b * Math.sin(angleRad);
        wy = zRaw * Math.sin(inc);
        wz = zRaw * Math.cos(inc);

        double dx = -a * Math.sin(angleRad);
        double dzRaw = b * Math.cos(angleRad);
        double dy = dzRaw * Math.sin(inc);
        double dz = dzRaw * Math.cos(inc);
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > 1e-9) {
            vx = dx / len;
            vy = dy / len;
            vz = dz / len;
        }
    }

    public String getLightTravelTime() {
        if (isSun) return "0 sec (Source)";
        double mins = semiMajorAxisAU * 8.317;
        if (mins < 60.0) {
            int m = (int) mins;
            int s = (int) ((mins - m) * 60);
            return m + " min " + (s < 10 ? "0" : "") + s + " sec";
        }
        double hrs = mins / 60.0;
        int h = (int) hrs;
        int m = (int) ((hrs - h) * 60);
        return h + " hr " + (m < 10 ? "0" : "") + m + " min";
    }

    public double getKeplerRatio() {
        if (isSun || orbitalPeriodYears <= 0) return 0.0;
        return (semiMajorAxisAU * semiMajorAxisAU * semiMajorAxisAU) / (orbitalPeriodYears * orbitalPeriodYears);
    }

    public static List<WebPlanetData> createSolarSystem() {
        List<WebPlanetData> list = new ArrayList<>();
        list.add(new WebPlanetData("Sun", "G-Type Main-Sequence Star",
            0, 26, 0, 0, 0, 7.25,
            "#ffd241", "#eb6612", "rgba(255,180,50,0.55)", true, false, 0, 0, null, false,
            0.0, 0.0, 1392700, 274.0, 0.0, 617.7,
            "0 AU (Center)", "230M yrs (Galactic)", "5,500 °C", "274.0 m/s²", "8 Planets",
            "73% Hydrogen, 25% Helium, 2% Heavier Elements",
            "Fusion core (15M °C), radiative zone, convective zone",
            "Gravity Anchor: Holding 99.86% of the Solar System's mass, the Sun's gravity keeps every planet in elliptical orbit."));

        list.add(new WebPlanetData("Mercury", "Terrestrial Planet",
            48, 4.8, 1.45, 0.205, 4.5, 0.03,
            "#afa8a0", "#6e6964", "rgba(190,185,180,0.22)", false, false, 0, 0, null, false,
            0.387, 0.241, 4879, 3.70, 47.36, 4.25,
            "0.39 AU (57.9M km)", "88 Earth days", "-180 to 430 °C", "3.70 m/s²", "0",
            "Ultra-thin exosphere (O2, Na, H2, He)",
            "Huge metallic iron core (~85% radius), thin rocky mantle",
            "Kepler's 3rd Law: Closest to the Sun, Mercury travels fastest (47.4 km/s) and completes a year in just 88 days."));

        list.add(new WebPlanetData("Venus", "Terrestrial Planet",
            68, 7.2, 1.05, 0.007, 2.4, 177.4,
            "#ebc680", "#c48a41", "rgba(255,220,150,0.42)", false, false, 0, 0, null, false,
            0.723, 0.615, 12104, 8.87, 35.02, 10.36,
            "0.72 AU (108.2M km)", "225 Earth days", "465 °C (Hottest)", "8.87 m/s²", "0",
            "96.5% CO2, 3.5% N2, Sulfuric Acid clouds",
            "Iron core, silicate mantle, volcanic basalt crust",
            "Greenhouse Effect: Venus's 96.5% CO2 atmosphere traps extreme heat — hotter than Mercury despite being farther from the Sun."));

        list.add(new WebPlanetData("Earth", "Terrestrial Planet",
            96, 7.8, 0.80, 0.017, 0.0, 23.4,
            "#2d7de1", "#3ea85c", "rgba(105,195,255,0.52)", false, false, 0, 0, null, true,
            1.000, 1.000, 12742, 9.81, 29.78, 11.19,
            "1.00 AU (149.6M km)", "365.25 days", "15 °C (Avg)", "9.81 m/s²", "1 (Moon)",
            "78% Nitrogen, 21% Oxygen, 1% Argon & trace gases",
            "Solid inner iron core, liquid outer core (magnetosphere), tectonic crust",
            "Seasons & Habitability: Earth's 23.4° axial tilt drives seasons while its 1.00 AU orbit sustains liquid water oceans."));

        list.add(new WebPlanetData("Mars", "Terrestrial Planet",
            126, 5.8, 0.62, 0.093, 1.85, 25.2,
            "#d6603a", "#8e3622", "rgba(255,145,100,0.34)", false, false, 0, 0, null, false,
            1.524, 1.881, 6779, 3.72, 24.07, 5.03,
            "1.52 AU (227.9M km)", "687 Earth days", "-65 °C (Avg)", "3.72 m/s²", "2",
            "95% CO2, 2.7% N2, 1.6% Argon (1% Earth pressure)",
            "Iron-nickel-sulfur core, silicate mantle, iron-oxide crust",
            "Atmospheric Loss: Losing its global magnetic field let solar wind strip away Mars's ancient atmosphere and surface water."));

        list.add(new WebPlanetData("Jupiter", "Gas Giant",
            176, 16.5, 0.36, 0.049, 1.3, 3.1,
            "#d8b287", "#ac704a", "rgba(235,200,155,0.34)", false, false, 0, 0, null, false,
            5.204, 11.862, 139820, 24.79, 13.07, 59.5,
            "5.20 AU (778.5M km)", "11.86 Earth yrs", "-110 °C", "24.79 m/s²", "95+",
            "90% Hydrogen, 10% Helium, traces of Methane & Ammonia",
            "Dense rocky/icy core surrounded by liquid metallic hydrogen",
            "Gas Giant Gravity: Jupiter's massive 24.79 m/s² gravity creates an escape velocity of 59.5 km/s — over 5x Earth's."));

        list.add(new WebPlanetData("Saturn", "Gas Giant",
            230, 14.0, 0.25, 0.056, 2.5, 26.7,
            "#e8d098", "#bc9e68", "rgba(245,226,175,0.32)", false, true, 1.35, 2.35, "218,198,156", false,
            9.582, 29.457, 116460, 10.44, 9.68, 35.5,
            "9.58 AU (1.43B km)", "29.45 Earth yrs", "-140 °C", "10.44 m/s²", "146+",
            "96% Hydrogen, 3% Helium, 1% Methane & Ammonia",
            "Rocky core, liquid metallic hydrogen layer, molecular H2 envelope",
            "Roche Limit & Density: Saturn's icy rings orbit inside its Roche limit; Saturn's density (0.69 g/cm³) is lower than water."));

        list.add(new WebPlanetData("Uranus", "Ice Giant",
            280, 10.2, 0.17, 0.046, 0.8, 97.8,
            "#8ae0eb", "#52aec3", "rgba(170,240,250,0.40)", false, true, 1.35, 1.75, "165,220,232", false,
            19.201, 84.02, 50724, 8.69, 6.80, 21.3,
            "19.20 AU (2.87B km)", "84.0 Earth yrs", "-195 °C (Coldest)", "8.69 m/s²", "28",
            "83% Hydrogen, 15% Helium, 2.3% Methane",
            "Small rocky core, supercritical water/ammonia/methane mantle",
            "Extreme Axial Tilt: Uranus's 97.8° sideways tilt causes 42 continuous years of sunlight followed by 42 years of darkness at each pole."));

        list.add(new WebPlanetData("Neptune", "Ice Giant",
            326, 9.8, 0.13, 0.010, 1.8, 28.3,
            "#3e68e6", "#243ea8", "rgba(100,150,255,0.45)", false, false, 0, 0, null, false,
            30.047, 164.79, 49244, 11.15, 5.43, 23.5,
            "30.05 AU (4.50B km)", "164.8 Earth yrs", "-200 °C", "11.15 m/s²", "16",
            "80% Hydrogen, 19% Helium, 1.5% Methane",
            "Rocky silicate core, hot dense water/ammonia/methane mantle",
            "Orbital Mechanics Triumph: Predicted by math before being seen; at 30 AU sunlight takes 4+ hours and orbital speed drops to 5.43 km/s."));

        return list;
    }
}
