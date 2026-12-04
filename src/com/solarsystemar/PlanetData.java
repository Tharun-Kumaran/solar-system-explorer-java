package com.solarsystemar;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Rich astronomical & astrophysics data model for the Sun and all 8 planets.
 * Includes real quantitative values for Kepler's Laws, Gravity/Weight Calculator,
 * Planet Comparator, Light Travel Time, Atmosphere, and Interactive Learning Missions.
 */
public class PlanetData {
    public final String name;
    public final String type;
    public final double orbitRadius;      // Visual 3D units
    public final double visualRadius;     // Visual 3D units
    public final double orbitSpeed;       // Radians per second (base speed)
    public final double eccentricity;
    public final double inclinationDeg;
    public final double axialTiltDeg;
    public final Color primaryColor;
    public final Color secondaryColor;
    public final Color atmosphereColor;
    public final boolean isSun;
    public final boolean hasRings;
    public final double ringInnerFactor;
    public final double ringOuterFactor;
    public final Color ringColor;
    public final boolean hasMoon;

    // Quantitative Astrophysics Data (NASA Fact Sheet values)
    public final double semiMajorAxisAU;
    public final double orbitalPeriodYears;
    public final double diameterKmNum;
    public final double gravityMs2;
    public final double orbitalVelocityKmS;
    public final double escapeVelocityKmS;
    public final double avgTempC;

    // Display strings & educational explanations
    public final String distanceFromSun;
    public final String orbitalPeriod;
    public final String diameterKm;
    public final String surfaceTemp;
    public final String gravity;
    public final String moonsCount;
    public final String atmosphereComp;
    public final String internalStructure;
    public final String description;
    public final String learningTakeaway;

    // Dynamic 3D simulation state
    public double angleRad;
    public Vec3 worldPos = new Vec3(0, 0, 0);
    public Vec3 velocityDir = new Vec3(0, 0, 1);
    public double screenX, screenY, screenRadius, depth;
    public boolean visible = true;

    public PlanetData(
        String name, String type,
        double orbitRadius, double visualRadius, double orbitSpeed,
        double eccentricity, double inclinationDeg, double axialTiltDeg,
        Color primaryColor, Color secondaryColor, Color atmosphereColor,
        boolean isSun, boolean hasRings, double ringInnerFactor, double ringOuterFactor, Color ringColor,
        boolean hasMoon,
        double semiMajorAxisAU, double orbitalPeriodYears, double diameterKmNum,
        double gravityMs2, double orbitalVelocityKmS, double escapeVelocityKmS, double avgTempC,
        String distanceFromSun, String orbitalPeriod, String diameterKm,
        String surfaceTemp, String gravity, String moonsCount,
        String atmosphereComp, String internalStructure,
        String description, String learningTakeaway
    ) {
        this.name = name;
        this.type = type;
        this.orbitRadius = orbitRadius;
        this.visualRadius = visualRadius;
        this.orbitSpeed = orbitSpeed;
        this.eccentricity = eccentricity;
        this.inclinationDeg = inclinationDeg;
        this.axialTiltDeg = axialTiltDeg;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.atmosphereColor = atmosphereColor;
        this.isSun = isSun;
        this.hasRings = hasRings;
        this.ringInnerFactor = ringInnerFactor;
        this.ringOuterFactor = ringOuterFactor;
        this.ringColor = ringColor;
        this.hasMoon = hasMoon;
        this.semiMajorAxisAU = semiMajorAxisAU;
        this.orbitalPeriodYears = orbitalPeriodYears;
        this.diameterKmNum = diameterKmNum;
        this.gravityMs2 = gravityMs2;
        this.orbitalVelocityKmS = orbitalVelocityKmS;
        this.escapeVelocityKmS = escapeVelocityKmS;
        this.avgTempC = avgTempC;
        this.distanceFromSun = distanceFromSun;
        this.orbitalPeriod = orbitalPeriod;
        this.diameterKm = diameterKm;
        this.surfaceTemp = surfaceTemp;
        this.gravity = gravity;
        this.moonsCount = moonsCount;
        this.atmosphereComp = atmosphereComp;
        this.internalStructure = internalStructure;
        this.description = description;
        this.learningTakeaway = learningTakeaway;
        this.angleRad = Math.random() * Math.PI * 2.0;
        updatePosition(0.0);
    }

    public void updatePosition(double dtSeconds) {
        if (isSun) {
            worldPos = new Vec3(0, 0, 0);
            velocityDir = new Vec3(0, 0, 0);
            return;
        }
        angleRad = (angleRad + orbitSpeed * dtSeconds) % (Math.PI * 2.0);
        if (angleRad < 0) angleRad += Math.PI * 2.0;

        double a = orbitRadius;
        double b = orbitRadius * Math.sqrt(1.0 - eccentricity * eccentricity);
        double incRad = Math.toRadians(inclinationDeg);

        double x = a * Math.cos(angleRad) - (a * eccentricity * 0.5);
        double zRaw = b * Math.sin(angleRad);
        double y = zRaw * Math.sin(incRad);
        double z = zRaw * Math.cos(incRad);
        worldPos = new Vec3(x, y, z);

        // Derivative for tangential velocity vector (Keplerian orbit direction)
        double dx = -a * Math.sin(angleRad);
        double dzRaw = b * Math.cos(angleRad);
        double dy = dzRaw * Math.sin(incRad);
        double dz = dzRaw * Math.cos(incRad);
        velocityDir = new Vec3(dx, dy, dz).normalize();
    }

    /** Light travel time from the Sun in minutes (1 AU = 8.317 light-minutes). */
    public String getLightTravelTime() {
        if (isSun) return "0 sec (Source)";
        double mins = semiMajorAxisAU * 8.317;
        if (mins < 60.0) {
            int m = (int) mins;
            int s = (int) ((mins - m) * 60);
            return String.format("%d min %02d sec", m, s);
        }
        double hrs = mins / 60.0;
        int h = (int) hrs;
        int m = (int) ((hrs - h) * 60);
        return String.format("%d hr %02d min", h, m);
    }

    /** Kepler's 3rd Law ratio: a^3 / T^2 (should equal ~1.00 for all planets orbiting the Sun!). */
    public double getKeplerRatio() {
        if (isSun || orbitalPeriodYears <= 0) return 0.0;
        return Math.pow(semiMajorAxisAU, 3) / Math.pow(orbitalPeriodYears, 2);
    }

    public static List<PlanetData> createSolarSystem() {
        List<PlanetData> list = new ArrayList<>();

        list.add(new PlanetData(
            "Sun", "G-Type Main-Sequence Star",
            0.0, 26.0, 0.0, 0.0, 0.0, 7.25,
            new Color(255, 210, 65), new Color(255, 115, 20), new Color(255, 180, 50, 140),
            true, false, 0, 0, null, false,
            0.0, 0.0, 1392700, 274.0, 0.0, 617.7, 5500,
            "0 AU (Center)", "230M yrs (Galactic)", "1,392,700 km",
            "5,500 °C (Surface)", "274.0 m/s²", "8 Planets",
            "73% Hydrogen, 25% Helium, 2% Heavier Elements",
            "Fusion core (15M °C), radiative zone, convective zone",
            "Contains 99.86% of the Solar System's total mass. Nuclear fusion in its core converts 600 million tons of hydrogen into helium every second.",
            "Gravity Anchor: Because the Sun holds 99.86% of all mass, its gravity bends every planet into an elliptical orbit."
        ));

        list.add(new PlanetData(
            "Mercury", "Terrestrial Planet",
            48.0, 4.8, 1.45, 0.205, 4.5, 0.03,
            new Color(175, 168, 160), new Color(110, 105, 100), new Color(190, 185, 180, 50),
            false, false, 0, 0, null, false,
            0.387, 0.241, 4879, 3.70, 47.36, 4.25, 167,
            "0.39 AU (57.9M km)", "88 Earth days", "4,879 km",
            "-180 to 430 °C", "3.70 m/s²", "0",
            "Ultra-thin exosphere (O2, Na, H2, He)",
            "Huge metallic iron core (~85% of radius), thin rocky mantle",
            "The smallest and fastest-orbiting planet. Without a thick atmosphere to trap heat, its night side plunges to -180 °C.",
            "Kepler's 3rd Law: Being closest to the Sun gives Mercury the fastest orbital speed (47.4 km/s) and shortest year (88 days)."
        ));

        list.add(new PlanetData(
            "Venus", "Terrestrial Planet",
            68.0, 7.2, 1.05, 0.007, 2.4, 177.4,
            new Color(235, 198, 128), new Color(196, 138, 65), new Color(255, 220, 150, 110),
            false, false, 0, 0, null, false,
            0.723, 0.615, 12104, 8.87, 35.02, 10.36, 465,
            "0.72 AU (108.2M km)", "225 Earth days", "12,104 km",
            "465 °C (Hottest)", "8.87 m/s²", "0",
            "96.5% CO2, 3.5% N2, Sulfuric Acid clouds",
            "Iron core, rocky silicate mantle, volcanic basalt crust",
            "Shrouded in thick CO2 clouds creating a runaway greenhouse effect — hotter than Mercury despite being nearly twice as far from the Sun.",
            "Greenhouse Effect: Atmospheric composition matters more than distance alone; Venus's 96.5% CO2 traps extreme heat."
        ));

        list.add(new PlanetData(
            "Earth", "Terrestrial Planet",
            96.0, 7.8, 0.80, 0.017, 0.0, 23.4,
            new Color(45, 125, 225), new Color(62, 168, 92), new Color(105, 195, 255, 130),
            false, false, 0, 0, null, true,
            1.000, 1.000, 12742, 9.81, 29.78, 11.19, 15,
            "1.00 AU (149.6M km)", "365.25 days", "12,742 km",
            "15 °C (Average)", "9.81 m/s²", "1 (The Moon)",
            "78% Nitrogen, 21% Oxygen, 1% Argon & trace gases",
            "Solid inner iron core, liquid outer core (magnetosphere), tectonic crust",
            "Orbits right inside the Sun's Goldilocks Habitable Zone where liquid water exists stably on the surface.",
            "Seasons & Habitability: Earth's 23.4° axial tilt causes seasons, while its 1.00 AU orbit enables liquid water oceans."
        ));

        list.add(new PlanetData(
            "Mars", "Terrestrial Planet",
            126.0, 5.8, 0.62, 0.093, 1.85, 25.2,
            new Color(214, 96, 58), new Color(142, 54, 34), new Color(255, 145, 100, 85),
            false, false, 0, 0, null, false,
            1.524, 1.881, 6779, 3.72, 24.07, 5.03, -65,
            "1.52 AU (227.9M km)", "687 Earth days", "6,779 km",
            "-65 °C (Average)", "3.72 m/s²", "2 (Phobos, Deimos)",
            "95% CO2, 2.7% N2, 1.6% Argon (1% of Earth pressure)",
            "Iron-nickel-sulfur core, silicate mantle, iron-oxide dusty crust",
            "Sits at the outer edge of the Habitable Zone. Ancient dried riverbeds prove liquid water once flowed across Mars.",
            "Atmospheric Loss: Because Mars is smaller and lost its magnetic field, solar wind stripped away most of its early atmosphere."
        ));

        list.add(new PlanetData(
            "Jupiter", "Gas Giant",
            176.0, 16.5, 0.36, 0.049, 1.3, 3.1,
            new Color(216, 178, 135), new Color(172, 112, 74), new Color(235, 200, 155, 85),
            false, false, 0, 0, null, false,
            5.204, 11.862, 139820, 24.79, 13.07, 59.5, -110,
            "5.20 AU (778.5M km)", "11.86 Earth yrs", "139,820 km",
            "-110 °C (Cloud tops)", "24.79 m/s²", "95+",
            "90% Hydrogen, 10% Helium, traces of Methane & Ammonia",
            "Dense rocky/icy core surrounded by liquid metallic hydrogen",
            "The largest planet — more than twice as massive as all other planets combined. Its gravity shields inner planets from many comets.",
            "Gas Giant Gravity: Jupiter's massive 24.79 m/s² gravity creates an escape velocity of 59.5 km/s — over 5x Earth's."
        ));

        list.add(new PlanetData(
            "Saturn", "Gas Giant",
            230.0, 14.0, 0.25, 0.056, 2.5, 26.7,
            new Color(232, 208, 152), new Color(188, 158, 104), new Color(245, 226, 175, 80),
            false, true, 1.35, 2.35, new Color(218, 198, 156, 185), false,
            9.582, 29.457, 116460, 10.44, 9.68, 35.5, -140,
            "9.58 AU (1.43B km)", "29.45 Earth yrs", "116,460 km",
            "-140 °C (Cloud tops)", "10.44 m/s²", "146+",
            "96% Hydrogen, 3% Helium, 1% Methane & Ammonia",
            "Rocky core, liquid metallic hydrogen layer, molecular H2 envelope",
            "Adorned with an iconic ring system made of billions of water-ice and rock fragments orbiting inside its Roche limit.",
            "Roche Limit & Density: Saturn's rings formed where tidal forces tore icy bodies apart; Saturn's density (0.69 g/cm³) is less than water."
        ));

        list.add(new PlanetData(
            "Uranus", "Ice Giant",
            280.0, 10.2, 0.17, 0.046, 0.8, 97.8,
            new Color(138, 224, 235), new Color(82, 174, 195), new Color(170, 240, 250, 100),
            false, true, 1.35, 1.75, new Color(165, 220, 232, 105), false,
            19.201, 84.02, 50724, 8.69, 6.80, 21.3, -195,
            "19.20 AU (2.87B km)", "84.0 Earth yrs", "50,724 km",
            "-195 °C (Coldest)", "8.69 m/s²", "28",
            "83% Hydrogen, 15% Helium, 2.3% Methane (absorbs red light)",
            "Small rocky core, supercritical water/ammonia/methane 'ice' mantle",
            "Rotates on its side with an extreme 97.8° axial tilt — likely caused by a giant proto-planetary collision early in Solar System history.",
            "Extreme Axial Tilt: Uranus's 97.8° tilt means each pole experiences 42 continuous years of sunlight followed by 42 years of darkness."
        ));

        list.add(new PlanetData(
            "Neptune", "Ice Giant",
            326.0, 9.8, 0.13, 0.010, 1.8, 28.3,
            new Color(62, 104, 230), new Color(36, 62, 168), new Color(100, 150, 255, 115),
            false, false, 0, 0, null, false,
            30.047, 164.79, 49244, 11.15, 5.43, 23.5, -200,
            "30.05 AU (4.50B km)", "164.8 Earth yrs", "49,244 km",
            "-200 °C (Cloud tops)", "11.15 m/s²", "16",
            "80% Hydrogen, 19% Helium, 1.5% Methane",
            "Rocky silicate core, hot dense water/ammonia/methane mantle",
            "The first planet discovered using mathematics before being seen by telescope — predicted from gravitational perturbations on Uranus.",
            "Orbital Mechanics Triumph: At 30 AU, sunlight takes over 4 hours to reach Neptune, and its orbital speed slows to just 5.43 km/s."
        ));

        return list;
    }
}
