public class Config {
    public static final int WINDOW_SIZE = 800;
    public static final int LANE_WIDTH = 40;
    public static final int CENTER = WINDOW_SIZE / 2;
    public static final int VEHICLE_LENGTH = 30;
    public static final int VEHICLE_WIDTH = 20;
    public static final int SAFETY_GAP = 30;
    public static final double LANE_LENGTH = CENTER - LANE_WIDTH;
    public static final int MAX_CAPACITY = (int) Math.floor(LANE_LENGTH / (VEHICLE_LENGTH + SAFETY_GAP));
}
