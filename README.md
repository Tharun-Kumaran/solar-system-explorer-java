# VR 3D Solar System Explorer & Astrophysics Lab

An interactive **VR 3D Deep Space Solar System Explorer & Astronomy Learning Lab** built in Java — running **natively on desktop** (`SolarSystemAR.jar`) and **instantly in any Desktop or Mobile browser** on GitHub Pages via **TeaVM** (Java compiled ahead-of-time to a tiny web bundle).

🔗 **Live Public Web App (GitHub Pages):**  
 **[https://tharun-kumaran.github.io/solar-system-explorer-java/](https://tharun-kumaran.github.io/solar-system-explorer-java/)**

---

##  Key Features & Learning Outcomes

### 1. Custom 3D Deep Space Software Renderer
- 60 FPS perspective-projected 3D Solar System built from scratch in pure Java (`Graphics2D` + custom 3D vector math).
- Directional solar lighting & planetary night-side shading, atmospheric rim glow, animated solar plasma granulation & sunspots, smooth front/back-sorted planetary rings (Saturn & Uranus), Earth's Moon, and a 220-body 3D Asteroid Belt.
- Interactive 3D controls: **Left-drag** to orbit, **Shift+drag / Right-drag** to pan, **Scroll** to zoom, **Click** any planet to lock on & inspect, **Double-click** to reset, plus **Guided Tour** and **VR Stereo 3D** split-screen mode.

### 2. 4-Tab Interactive Astrophysics Learning Hub
- **Inspect Tab**: Real NASA planetary data including **Light Travel Time from the Sun** (`8 min 20 sec` to Earth), orbital velocity (`km/s`), escape velocity, axial tilt, atmosphere composition, internal structure, **Key Learning Takeaway**, and an interactive **Gravity Weight & Age Calculator** ($W = m \cdot g / 9.81$).
- **Compare Tab**: Side-by-side 2-planet visual bar comparator with exact multiplier ratios for diameter, surface gravity, orbital speed, escape velocity, and distance (AU).
- **Physics Lab Tab**:
  - Toggle the **Goldilocks Habitable Zone** (`0.95 – 1.67 AU`) directly in 3D space.
  - Toggle live 3D **Orbital Velocity ($\vec{v}$)** (green) and **Solar Gravity Pull ($\vec{F}_g$)** (red) vectors on every planet.
  - Toggle **Kepler Perihelion & Aphelion** markers and inspect the **Kepler's 3rd Law Proof Table** ($a^3 / T^2 \approx 1.00$).
- **Quiz & Missions Tab**:
  - **6 Interactive 3D Discovery Missions** — click the right planet in 3D space to complete each challenge.
  - **6-Question Astrophysics Quiz** with instant explanations, live score tracking, and a **`Show in 3D`** button.

### 3. Responsive Desktop & Mobile UI
- Automatically adapts between a **side-by-side Desktop layout** (`width >= 820px`) and a **stacked vertical Mobile layout** (`width < 820px`) with a horizontally scrollable planet bar and a **`Hide Lab` / `Show Lab`** toggle.

---

## Run with Docker (Recommended)

Everything (TeaVM Java web build + Desktop JAR + Nginx web server) is containerized in a multi-stage `Dockerfile`:

```bash
docker compose up --build
```

Or with Docker CLI directly:

```bash
docker build -t vr-solar-system-lab .
docker run -p 8080:80 vr-solar-system-lab
```

Then open **http://localhost:8080** in your browser (works completely offline with zero external runtime dependencies!).

---

##  Run Locally (Desktop)

Requires **Java 8 or newer** (JDK/JRE):

```bash
java -jar SolarSystemAR.jar
```

Or compile directly from source:

```bash
javac --release 8 -d build src/com/solarsystemar/*.java
java -cp build com.solarsystemar.SolarSystemARApp
```

---

## 📁 Project Structure

```text
├── index.html                           # GitHub Pages live web launcher (CheerpJ WebAssembly JVM)
├── SolarSystemAR.jar                    # Pre-built pure Java 8 runnable JAR (zero dependencies)
├── README.md
└── src/com/solarsystemar/
    ├── SolarSystemARApp.java            # Main responsive Swing window (Desktop & Mobile layout)
    ├── SolarSystemCanvas.java           # 3D Deep Space renderer, physics vectors & Goldilocks Zone
    ├── PlanetInfoPanel.java             # 4-Tab Learning Hub (Inspect, Compare, Physics, Quiz)
    ├── PlanetData.java                  # Quantitative NASA astrophysics dataset & orbital mechanics
    └── Vec3.java                        # Pure Java 3D vector math
```
