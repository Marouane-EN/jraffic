import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

public class Vehicle {
    double x, y;
    double speed;
    double maxSpeed = 2.0;
    String startDir;
    String route;
    String travelDir;
    Color color;

    boolean hasTurned = false;
    boolean passedIntersection = false;

    // NEW FIX: Tracks if the car has crossed the point of no return
    boolean committedToIntersection = false;

    public Vehicle(String startDir, String route) {
        this.startDir = startDir;
        this.route = route;
        this.speed = maxSpeed;

        if (route.equals("STRAIGHT"))
            color = Color.BLUE;
        else if (route.equals("LEFT"))
            color = Color.YELLOW;
        else if (route.equals("RIGHT"))
            color = Color.RED;

        if (startDir.equals("SOUTH")) {
            x = Config.CENTER + 5;
            y = Config.WINDOW_SIZE;
            travelDir = "UP";
        } else if (startDir.equals("NORTH")) {
            x = Config.CENTER - Config.LANE_WIDTH + 5;
            y = 0 - Config.VEHICLE_LENGTH;
            travelDir = "DOWN";
        } else if (startDir.equals("WEST")) {
            x = 0 - Config.VEHICLE_LENGTH;
            y = Config.CENTER + 5;
            travelDir = "RIGHT";
        } else if (startDir.equals("EAST")) {
            x = Config.WINDOW_SIZE;
            y = Config.CENTER - Config.LANE_WIDTH + 5;
            travelDir = "LEFT";
        }
    }

    public void update(List<Vehicle> allVehicles, String currentGreenDir) {
        boolean shouldStop = false;

        // 1. Check Traffic Lights
        double distToLight = getDistanceToStopLine();

        // If the front bumper crosses the line, the car commits to the intersection
        if (distToLight <= 0) {
            committedToIntersection = true;
        }

        boolean isMyLightGreen = startDir.equals(currentGreenDir);

        // We ONLY obey the red light if we haven't committed to the intersection yet
        if (!isMyLightGreen && !committedToIntersection) {
            if (distToLight > 0 && distToLight < Config.VEHICLE_LENGTH) {
                shouldStop = true;
            }
        }

        // 2. Dynamic Collision
        for (Vehicle other : allVehicles) {
            if (other != this && !this.passedIntersection && !other.passedIntersection) {
                if (this.travelDir.equals(other.travelDir)) {
                    double distToOther = getDistanceTo(other);
                    if (distToOther > 0 && distToOther < Config.VEHICLE_LENGTH + Config.SAFETY_GAP) {
                        shouldStop = true;
                    }
                }
            }
        }

        // Apply speed
        speed = shouldStop ? 0 : maxSpeed;

        // 3. Handle Turning Logic
        if (!hasTurned && speed > 0) {
            checkAndExecuteTurn();
        }

        // 4. Move
        if (travelDir.equals("UP"))
            y -= speed;
        if (travelDir.equals("DOWN"))
            y += speed;
        if (travelDir.equals("RIGHT"))
            x += speed;
        if (travelDir.equals("LEFT"))
            x -= speed;

        // 5. Check if rear bumper has fully cleared the intersection
        if (!passedIntersection) {
            if (travelDir.equals("UP") && y < Config.CENTER - Config.LANE_WIDTH - Config.VEHICLE_LENGTH)
                passedIntersection = true;
            if (travelDir.equals("DOWN") && y > Config.CENTER + Config.LANE_WIDTH)
                passedIntersection = true;
            if (travelDir.equals("RIGHT") && x > Config.CENTER + Config.LANE_WIDTH)
                passedIntersection = true;
            if (travelDir.equals("LEFT") && x < Config.CENTER - Config.LANE_WIDTH - Config.VEHICLE_LENGTH)
                passedIntersection = true;
        }
    }

    private void checkAndExecuteTurn() {
        if (route.equals("STRAIGHT"))
            return;

        if (startDir.equals("SOUTH")) {
            if (route.equals("RIGHT") && y <= Config.CENTER + 5) {
                travelDir = "RIGHT";
                y = Config.CENTER + 5;
                hasTurned = true;
            } else if (route.equals("LEFT") && y <= Config.CENTER - Config.LANE_WIDTH + 5) {
                travelDir = "LEFT";
                y = Config.CENTER - Config.LANE_WIDTH + 5;
                hasTurned = true;
            }
        } else if (startDir.equals("NORTH")) {
            if (route.equals("RIGHT") && y >= Config.CENTER - Config.LANE_WIDTH + 5) {
                travelDir = "LEFT";
                y = Config.CENTER - Config.LANE_WIDTH + 5;
                hasTurned = true;
            } else if (route.equals("LEFT") && y >= Config.CENTER + 5) {
                travelDir = "RIGHT";
                y = Config.CENTER + 5;
                hasTurned = true;
            }
        } else if (startDir.equals("WEST")) {
            if (route.equals("RIGHT") && x >= Config.CENTER - Config.LANE_WIDTH + 5) {
                travelDir = "DOWN";
                x = Config.CENTER - Config.LANE_WIDTH + 5;
                hasTurned = true;
            } else if (route.equals("LEFT") && x >= Config.CENTER + 5) {
                travelDir = "UP";
                x = Config.CENTER + 5;
                hasTurned = true;
            }
        } else if (startDir.equals("EAST")) {
            if (route.equals("RIGHT") && x <= Config.CENTER + 5) {
                travelDir = "UP";
                x = Config.CENTER + 5;
                hasTurned = true;
            } else if (route.equals("LEFT") && x <= Config.CENTER - Config.LANE_WIDTH + 5) {
                travelDir = "DOWN";
                x = Config.CENTER - Config.LANE_WIDTH + 5;
                hasTurned = true;
            }
        }
    }

    // NEW FIX: Math updated to accurately measure from the FRONT BUMPER for all 4
    // directions
    public double getDistanceToStopLine() {
        if (startDir.equals("SOUTH"))
            return y - (Config.CENTER + Config.LANE_WIDTH);
        if (startDir.equals("NORTH"))
            return (Config.CENTER - Config.LANE_WIDTH) - (y + Config.VEHICLE_LENGTH);
        if (startDir.equals("WEST"))
            return (Config.CENTER - Config.LANE_WIDTH) - (x + Config.VEHICLE_LENGTH);
        if (startDir.equals("EAST"))
            return x - (Config.CENTER + Config.LANE_WIDTH);
        return 999;
    }

    private double getDistanceTo(Vehicle other) {
        if (travelDir.equals("UP"))
            return this.y - other.y;
        if (travelDir.equals("DOWN"))
            return other.y - this.y;
        if (travelDir.equals("RIGHT"))
            return other.x - this.x;
        if (travelDir.equals("LEFT"))
            return this.x - other.x;
        return -1;
    }

    public void draw(Graphics2D g) {
        g.setColor(color);
        if (travelDir.equals("UP") || travelDir.equals("DOWN")) {
            g.fillRect((int) x, (int) y, Config.VEHICLE_WIDTH, Config.VEHICLE_LENGTH);
        } else {
            g.fillRect((int) x, (int) y, Config.VEHICLE_LENGTH, Config.VEHICLE_WIDTH);
        }
    }
}