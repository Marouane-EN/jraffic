import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.*;

public class IntersectionPanel extends JPanel implements ActionListener {
    private List<Vehicle> vehicles = new ArrayList<>();
    private Random random = new Random();

    // -1 = CLEARING (ALL RED), 0=NORTH, 1=EAST, 2=SOUTH, 3=WEST
    private int activeLightIndex = 0;
    private int nextLightIndex = 0;

    private final String[] DIRECTIONS = { "NORTH", "EAST", "SOUTH", "WEST" };
    private int lightTimer = 0;

    // Timer constants
    private final int BASE_LIGHT_DURATION = 200; // ~3 seconds minimum
    private final int MAX_LIGHT_DURATION = 600; // Exactly 10 seconds maximum

    // CYCLE TRACKER: Keeps track of who already had a turn in this cycle
    private boolean[] servedThisCycle = new boolean[4];

    public IntersectionPanel() {
        setPreferredSize(new Dimension(Config.WINDOW_SIZE, Config.WINDOW_SIZE));
        setBackground(Color.DARK_GRAY);
        setFocusable(true);

        // Mark the starting light as served so it doesn't double-dip immediately
        servedThisCycle[0] = true;

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP:
                        trySpawnVehicle("SOUTH");
                        break;
                    case KeyEvent.VK_DOWN:
                        trySpawnVehicle("NORTH");
                        break;
                    case KeyEvent.VK_LEFT:
                        trySpawnVehicle("EAST");
                        break;
                    case KeyEvent.VK_RIGHT:
                        trySpawnVehicle("WEST");
                        break;
                    case KeyEvent.VK_R:
                        trySpawnVehicle(DIRECTIONS[random.nextInt(4)]);
                        break;
                    case KeyEvent.VK_ESCAPE:
                        System.exit(0);
                        break;
                }
            }
        });

        Timer timer = new Timer(16, this);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        updateTrafficLights();
        updateVehicles();
        repaint();
    }

    private void updateTrafficLights() {
        // 1. ALL RED CLEARANCE PHASE
        if (activeLightIndex == -1) {
            if (isIntersectionClear()) {
                activeLightIndex = nextLightIndex;
                lightTimer = 0;
            }
            return;
        }

        // 2. NORMAL GREEN LIGHT OPERATION
        lightTimer++;
        String currentGreenDir = DIRECTIONS[activeLightIndex];
        int currentQueue = countQueue(currentGreenDir);
        boolean isCongested = currentQueue >= Config.MAX_CAPACITY;

        boolean maxTimeReached = lightTimer >= MAX_LIGHT_DURATION;
        boolean baseTimeReached = lightTimer >= BASE_LIGHT_DURATION && !isCongested;
        boolean laneEmpty = currentQueue == 0 && lightTimer > 60;

        if (maxTimeReached || baseTimeReached || laneEmpty) {

            int busiestIndex = -1;
            int maxCars = -1;

            // STEP A: Find the busiest lane that HAS NOT had a turn yet
            for (int i = 0; i < 4; i++) {
                if (!servedThisCycle[i]) {
                    int queue = countQueue(DIRECTIONS[i]);
                    if (queue > maxCars) {
                        maxCars = queue;
                        busiestIndex = i;
                    }
                }
            }

            // STEP B: If all remaining unserved lanes are totally empty (or everyone has
            // been served)
            // It means our cycle is complete! We reset the cycle and find the absolute
            // busiest lane again.
            if (maxCars <= 0) {
                for (int i = 0; i < 4; i++) {
                    servedThisCycle[i] = false; // Reset!
                }

                maxCars = -1;
                for (int i = 0; i < 4; i++) {
                    int queue = countQueue(DIRECTIONS[i]);
                    if (queue > maxCars) {
                        maxCars = queue;
                        busiestIndex = i;
                    }
                }
            }

            // STEP C: If the whole map is 100% empty, just round-robin so the light doesn't
            // freeze
            if (maxCars == 0) {
                busiestIndex = (activeLightIndex + 1) % 4;
            }

            // STEP D: Execute the switch
            if (busiestIndex != activeLightIndex) {
                nextLightIndex = busiestIndex;
                servedThisCycle[busiestIndex] = true; // Mark this lane as served!
                activeLightIndex = -1; // Trigger ALL RED clearance
            } else {
                // If the map was empty and we stayed on the same lane, OR if this is the ONLY
                // lane with cars and the cycle reset, just keep it green. No need to stop.
                lightTimer = 0;
            }
        }
    }

    private boolean isIntersectionClear() {
        for (Vehicle v : vehicles) {
            if (v.getDistanceToStopLine() <= 0 && !v.passedIntersection) {
                return false;
            }
        }
        return true;
    }

    private int countQueue(String startDir) {
        return (int) vehicles.stream()
                .filter(v -> v.startDir.equals(startDir) && !v.passedIntersection)
                .count();
    }

    private void updateVehicles() {
        String currentGreenDir = activeLightIndex == -1 ? "NONE" : DIRECTIONS[activeLightIndex];

        for (int i = 0; i < vehicles.size(); i++) {
            vehicles.get(i).update(vehicles, currentGreenDir);
        }
        vehicles.removeIf(
                v -> v.x < -50 || v.x > Config.WINDOW_SIZE + 50 || v.y < -50 || v.y > Config.WINDOW_SIZE + 50);
    }

    private void trySpawnVehicle(String startDir) {
        for (Vehicle v : vehicles) {
            if (v.startDir.equals(startDir) && !v.passedIntersection) {
                double distFromSpawn = 0;
                if (startDir.equals("SOUTH"))
                    distFromSpawn = Config.WINDOW_SIZE - v.y;
                if (startDir.equals("NORTH"))
                    distFromSpawn = v.y;
                if (startDir.equals("EAST"))
                    distFromSpawn = Config.WINDOW_SIZE - v.x;
                if (startDir.equals("WEST"))
                    distFromSpawn = v.x;

                if (distFromSpawn < Config.VEHICLE_LENGTH + Config.SAFETY_GAP)
                    return;
            }
        }
        String[] routes = { "STRAIGHT", "LEFT", "RIGHT" };
        vehicles.add(new Vehicle(startDir, routes[random.nextInt(3)]));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        g2d.setColor(Color.LIGHT_GRAY);
        g2d.fillRect(Config.CENTER - Config.LANE_WIDTH, 0, Config.LANE_WIDTH * 2, Config.WINDOW_SIZE);
        g2d.fillRect(0, Config.CENTER - Config.LANE_WIDTH, Config.WINDOW_SIZE, Config.LANE_WIDTH * 2);

        g2d.setColor(Color.WHITE);
        Stroke dashed = new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[] { 9 }, 0);
        g2d.setStroke(dashed);
        g2d.drawLine(Config.CENTER, 0, Config.CENTER, Config.WINDOW_SIZE);
        g2d.drawLine(0, Config.CENTER, Config.WINDOW_SIZE, Config.CENTER);

        drawLight(g2d, Config.CENTER - Config.LANE_WIDTH - 15, Config.CENTER - Config.LANE_WIDTH - 15,
                activeLightIndex == 0);
        drawLight(g2d, Config.CENTER + Config.LANE_WIDTH + 5, Config.CENTER - Config.LANE_WIDTH - 15,
                activeLightIndex == 1);
        drawLight(g2d, Config.CENTER + Config.LANE_WIDTH + 5, Config.CENTER + Config.LANE_WIDTH + 5,
                activeLightIndex == 2);
        drawLight(g2d, Config.CENTER - Config.LANE_WIDTH - 15, Config.CENTER + Config.LANE_WIDTH + 5,
                activeLightIndex == 3);

        for (Vehicle v : vehicles) {
            v.draw(g2d);
        }

        g2d.setColor(Color.WHITE);
        g2d.drawString("Controls: ARROWS to spawn, R for random, ESC to exit", 10, 20);

        String status = activeLightIndex == -1 ? "ALL RED (Clearing Intersection...)" : DIRECTIONS[activeLightIndex];
        g2d.drawString("Current Green: " + status, 10, 40);
    }

    private void drawLight(Graphics2D g, int x, int y, boolean isGreen) {
        g.setColor(isGreen ? Color.GREEN : Color.RED);
        g.fillOval(x, y, 10, 10);
    }
}