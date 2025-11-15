import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Ellipse2D;
import java.awt.BasicStroke;
import java.awt.RenderingHints;
import java.awt.Point;

/**
 * AmmoniumNitrateViewer.java
 *
 * Java 7 compatible Swing program that shows a rotating 3D ball-and-stick
 * model of ammonium nitrate, NH4NO3.
 *
 * Representation:
 *   - NH4+ (ammonium) as a tetrahedral arrangement: N with four H atoms.
 *   - NO3- (nitrate) as a trigonal planar group: N with three O atoms.
 *   - The cation and anion are drawn near each other with a dashed line
 *     to indicate ionic association (not a single covalent bond).
 *
 * Animation:
 *   - Uses a background Thread (no Timer) for continuous rotation.
 *   - Rotation speed is adjustable with a JSlider.
 *   - Pause/Resume button to stop and start rotation.
 *
 * Usage:
 *   javac AmmoniumNitrateViewer.java
 *   java AmmoniumNitrateViewer
 */
public class AmmoniumNitrateViewer extends JFrame {

    public AmmoniumNitrateViewer() {
        super("Ammonium Nitrate (NH4NO3) — Rotating View");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 700);
        setLocationRelativeTo(null);
        getContentPane().setLayout(new BorderLayout());

        final MoleculePanel panel = new MoleculePanel();
        getContentPane().add(panel, BorderLayout.CENTER);

        // Controls at the bottom
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("Rotate speed:"));

        final JSlider speedSlider = new JSlider(1, 100, 30);
        speedSlider.setPreferredSize(new Dimension(200, 20));
        controls.add(speedSlider);

        final JButton pauseButton = new JButton("Pause");
        controls.add(pauseButton);

        pauseButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (panel.isRunning()) {
                    panel.stopAnimation();
                    pauseButton.setText("Resume");
                } else {
                    panel.startAnimation();
                    pauseButton.setText("Pause");
                }
            }
        });

        speedSlider.addChangeListener(new ChangeListener() {
            public void stateChanged(ChangeEvent e) {
                panel.setSpeed(speedSlider.getValue());
            }
        });

        getContentPane().add(controls, BorderLayout.SOUTH);

        setVisible(true);
        panel.startAnimation();
    }

    public static void main(String[] args) {
        // Launch on EDT
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new AmmoniumNitrateViewer();
            }
        });
    }

    /**
     * Panel that draws and animates the NH4+ / NO3- pair.
     */
    static class MoleculePanel extends JPanel {

        // 3D coordinates: atoms[index][x/y/z]
        private double[][] atoms;
        private String[] labels;

        // Indices:
        // 0  -> N (ammonium)
        // 1–4 -> H (ammonium)
        // 5  -> N (nitrate)
        // 6–8 -> O (nitrate)

        private volatile boolean running = false;
        private Thread animator;
        private double angleX = 0.0;
        private double angleY = 0.0;
        private double angleZ = 0.0;
        private int speed = 30; // slider value

        public MoleculePanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(800, 600));

            atoms = new double[9][3];
            labels = new String[9];

            // Place ammonium (NH4+) center-of-mass slightly left
            double offsetAx = -140.0;
            double offsetAy = 0.0;
            double offsetAz = 0.0;

            // Ammonium N at the center of that group
            atoms[0][0] = offsetAx;
            atoms[0][1] = offsetAy;
            atoms[0][2] = offsetAz;
            labels[0] = "N";

            // Tetrahedral arrangement for four H around ammonium N
            double scaleA = 80.0;
            double[][] tet = new double[4][3];
            tet[0] = new double[] {  1.0,  1.0,  1.0 };
            tet[1] = new double[] {  1.0, -1.0, -1.0 };
            tet[2] = new double[] { -1.0,  1.0, -1.0 };
            tet[3] = new double[] { -1.0, -1.0,  1.0 };

            int i;
            for (i = 0; i < 4; i++) {
                double lx = tet[i][0];
                double ly = tet[i][1];
                double lz = tet[i][2];
                double L = Math.sqrt(lx * lx + ly * ly + lz * lz);
                double nx = (lx / L) * scaleA;
                double ny = (ly / L) * scaleA;
                double nz = (lz / L) * scaleA;

                atoms[1 + i][0] = offsetAx + nx;
                atoms[1 + i][1] = offsetAy + ny;
                atoms[1 + i][2] = offsetAz + nz;
                labels[1 + i] = "H";
            }

            // Place nitrate (NO3-) slightly right
            double offsetNx = 140.0;
            double offsetNy = 0.0;
            double offsetNz = 0.0;

            // N (nitrate) at the center of this group
            atoms[5][0] = offsetNx;
            atoms[5][1] = offsetNy;
            atoms[5][2] = offsetNz;
            labels[5] = "N";

            // Trigonal planar for three O around nitrate N
            double scaleN = 90.0;
            // Start in XY plane, then tilt slightly for 3D interest
            double angle120 = 2.0 * Math.PI / 3.0; // 120 degrees

            for (i = 0; i < 3; i++) {
                double ang = i * angle120;
                double x = Math.cos(ang) * scaleN;
                double y = Math.sin(ang) * scaleN;
                double z = 0.0;

                // Tilt plane a bit about X axis
                double tilt = Math.toRadians(18.0);
                double cosa = Math.cos(tilt);
                double sina = Math.sin(tilt);
                double yTilt = y * cosa - z * sina;
                double zTilt = y * sina + z * cosa;

                atoms[6 + i][0] = offsetNx + x;
                atoms[6 + i][1] = offsetNy + yTilt;
                atoms[6 + i][2] = offsetNz + zTilt;
                labels[6 + i] = "O";
            }
        }

        public void setSpeed(int s) {
            this.speed = s;
        }

        public boolean isRunning() {
            return running;
        }

        public void startAnimation() {
            if (running) {
                return;
            }
            running = true;

            animator = new Thread(new Runnable() {
                public void run() {
                    long prev = System.currentTimeMillis();
                    while (running) {
                        long now = System.currentTimeMillis();
                        double dt = (now - prev) / 1000.0;
                        prev = now;

                        double degPerSec = speed * 0.6;

                        angleY += Math.toRadians(degPerSec * dt);
                        angleX += Math.toRadians(degPerSec * 0.4 * dt);
                        angleZ += Math.toRadians(degPerSec * 0.2 * dt);

                        repaint();

                        try {
                            Thread.sleep(16); // ~60 FPS
                        } catch (InterruptedException ex) {
                            // Ignore
                        }
                    }
                }
            });
            animator.setDaemon(true);
            animator.start();
        }

        public void stopAnimation() {
            running = false;
            if (animator != null) {
                animator.interrupt();
                animator = null;
            }
        }

        /**
         * Rotate point (x, y, z) by current Euler angles.
         */
        private double[] rotate(double x, double y, double z) {
            // Rotate around X
            double cosa = Math.cos(angleX);
            double sina = Math.sin(angleX);
            double y1 = y * cosa - z * sina;
            double z1 = y * sina + z * cosa;
            double x1 = x;

            // Rotate around Y
            double cosb = Math.cos(angleY);
            double sinb = Math.sin(angleY);
            double x2 = x1 * cosb + z1 * sinb;
            double z2 = -x1 * sinb + z1 * cosb;
            double y2 = y1;

            // Rotate around Z
            double cosc = Math.cos(angleZ);
            double sinc = Math.sin(angleZ);
            double x3 = x2 * cosc - y2 * sinc;
            double y3 = x2 * sinc + y2 * cosc;
            double z3 = z2;

            return new double[] { x3, y3, z3 };
        }

        /**
         * Simple perspective projection.
         */
        private Point project(double x, double y, double z, int w, int h) {
            double fov = 1000.0;
            double zpos = z + 700.0;
            double sx = (x * (fov / zpos)) + w / 2.0;
            double sy = (-y * (fov / zpos)) + h / 2.0;
            return new Point((int) sx, (int) sy);
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            int n = atoms.length;
            Point[] pts = new Point[n];
            final double[] depths = new double[n];

            int i;

            // Rotate & project
            for (i = 0; i < n; i++) {
                double[] r = rotate(atoms[i][0], atoms[i][1], atoms[i][2]);
                pts[i] = project(r[0], r[1], r[2], w, h);
                depths[i] = r[2];
            }

            // Draw covalent bonds:
            // Ammonium: N(0) to H(1..4)
            g2.setColor(Color.DARK_GRAY);
            for (i = 1; i <= 4; i++) {
                float thickness = (float) Math.max(2.0,
                        6.0 - (depths[i] - depths[0]) / 120.0);
                g2.setStroke(new BasicStroke(thickness,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g2.drawLine(pts[0].x, pts[0].y, pts[i].x, pts[i].y);
            }

            // Nitrate: N(5) to O(6..8)
            for (i = 6; i <= 8; i++) {
                float thickness = (float) Math.max(2.0,
                        6.0 - (depths[i] - depths[5]) / 120.0);
                g2.setStroke(new BasicStroke(thickness,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g2.drawLine(pts[5].x, pts[5].y, pts[i].x, pts[i].y);
            }

            // Dashed line between the two nitrogens to suggest ionic association
            Stroke oldStroke = g2.getStroke();
            float[] dash = new float[] { 8.0f, 8.0f };
            g2.setStroke(new BasicStroke(2.0f,
                    BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_MITER,
                    10.0f,
                    dash,
                    0.0f));
            g2.setColor(Color.GRAY);
            g2.drawLine(pts[0].x, pts[0].y, pts[5].x, pts[5].y);
            g2.setStroke(oldStroke);

            // Depth-sort atoms (farther first)
            Integer[] order = new Integer[n];
            for (i = 0; i < n; i++) {
                order[i] = new Integer(i);
            }

            java.util.Arrays.sort(order, new java.util.Comparator<Integer>() {
                public int compare(Integer a, Integer b) {
                    double da = depths[a.intValue()];
                    double db = depths[b.intValue()];
                    if (da < db) return 1;
                    if (da > db) return -1;
                    return 0;
                }
            });

            // Draw atoms
            for (i = 0; i < n; i++) {
                int idx = order[i].intValue();
                drawAtom(g2, pts[idx].x, pts[idx].y, depths[idx], labels[idx]);
            }

            // Legend
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));

            String title = "NH4NO3  (Ammonium nitrate)";
            String note1 = "NH4+ (left): tetrahedral ammonium cation. NO3- (right): trigonal planar nitrate anion with resonance.";
            String note2 = "Dashed line between the two nitrogens suggests ionic association, not a single covalent bond.";

            g2.drawString(title, 12, 18);
            drawWrappedString(g2, note1, 12, 36, 720);
            drawWrappedString(g2, note2, 12, 54, 720);
        }

        /**
         * Simple word wrapping renderer.
         */
        private void drawWrappedString(Graphics2D g2, String text, int x, int y, int maxWidth) {
            FontMetrics fm = g2.getFontMetrics();
            String[] words = text.split(" ");
            String line = "";
            int curY = y;
            int dy = fm.getHeight();
            int i;

            for (i = 0; i < words.length; i++) {
                String test = (line.length() == 0) ? words[i] : (line + " " + words[i]);
                if (fm.stringWidth(test) > maxWidth && line.length() > 0) {
                    g2.drawString(line, x, curY);
                    curY += dy;
                    line = words[i];
                } else {
                    line = test;
                }
            }
            if (line.length() > 0) {
                g2.drawString(line, x, curY);
            }
        }

        /**
         * Draw a shaded atom and label it.
         */
        private void drawAtom(Graphics2D g2, int cx, int cy, double depth, String element) {
            int radius;
            Color fill;
            Color outline;

            if ("N".equals(element)) {
                radius = 16;
                fill = new Color(130, 180, 230);
                outline = new Color(30, 60, 110);
            } else if ("H".equals(element)) {
                radius = 10;
                fill = new Color(240, 240, 240);
                outline = new Color(150, 150, 150);
            } else if ("O".equals(element)) {
                radius = 14;
                fill = new Color(250, 180, 180);
                outline = new Color(140, 40, 40);
            } else {
                radius = 10;
                fill = Color.LIGHT_GRAY;
                outline = Color.DARK_GRAY;
            }

            // Depth-based shading
            double clamped = depth;
            if (clamped < -500.0) clamped = -500.0;
            if (clamped > 500.0)  clamped = 500.0;
            double shade = 1.0 - clamped / 1500.0;
            if (shade < 0.6) shade = 0.6;
            if (shade > 1.2) shade = 1.2;
            fill = multiplyColor(fill, shade);

            int d = radius * 2;
            Ellipse2D.Double circle = new Ellipse2D.Double(cx - radius, cy - radius, d, d);

            g2.setColor(fill);
            g2.fill(circle);

            g2.setColor(outline);
            g2.setStroke(new BasicStroke(2.0f));
            g2.draw(circle);

            // Element symbol
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();
            int sw = fm.stringWidth(element);
            int textX = cx - sw / 2;
            int textY = cy + fm.getAscent() / 2 - 2;
            g2.drawString(element, textX, textY);
        }

        /**
         * Simple color scaling for shading.
         */
        private Color multiplyColor(Color c, double k) {
            int r = (int) (c.getRed() * k);
            int g = (int) (c.getGreen() * k);
            int b = (int) (c.getBlue() * k);

            if (r < 0)   r = 0;
            if (r > 255) r = 255;
            if (g < 0)   g = 0;
            if (g > 255) g = 255;
            if (b < 0)   b = 0;
            if (b > 255) b = 255;

            return new Color(r, g, b);
        }
    }
}