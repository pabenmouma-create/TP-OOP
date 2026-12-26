import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** @author Ouzar Ali */
interface EnforcementUnit {
    void observe(Vehicle vehicle, double fromPos, double toPos, double speed, int time, Register register);
    String getAuthorDescription();
    boolean reportsOn(Road road);
}

/** @author Ouzar Ali */
abstract class PoliceOfficer {
    private final int badgeNumber;
    private final String name;

    public PoliceOfficer(int badgeNumber, String name) {
        this.badgeNumber = badgeNumber;
        this.name = Objects.requireNonNull(name);
    }

    public int getBadgeNumber() { return badgeNumber; }
    public String getName() { return name; }
}

/** @author Ouzar Ali */
class TrafficOfficer extends PoliceOfficer {
    public TrafficOfficer(int badgeNumber, String name) {
        super(badgeNumber, name);
    }

    public Vehicle chooseVehicle(List<Vehicle> heads) {
        if (heads == null || heads.isEmpty()) return null;
        Vehicle best = heads.get(0);
        for (int i = 1; i < heads.size(); i++) {
            Vehicle candidate = heads.get(i);
            if (candidate.getArrivalTime() < best.getArrivalTime()) {
                best = candidate;
            }
        }
        return best;
    }
}

/** @author Ouzar Ali */
class EnforcementOfficer extends PoliceOfficer implements EnforcementUnit {
    private final Road road;
    private final double position;

    public EnforcementOfficer(int badgeNumber, String name, Road road, double position) {
        super(badgeNumber, name);
        this.road = Objects.requireNonNull(road);
        this.position = position;
    }

    @Override
    public boolean reportsOn(Road road) {
        return this.road.equals(road);
    }

    @Override
    public String getAuthorDescription() {
        return "Officer " + getName() + " (" + road.getName() + " at " + (int) position + " m)";
    }

    @Override
    public void observe(Vehicle vehicle, double fromPos, double toPos, double speed, int time, Register register) {
        if (vehicle.getRoad() == null || !reportsOn(vehicle.getRoad()) || vehicle.isEmergency()) return;
        if (fromPos <= position && position <= toPos) {
            if (speed > vehicle.getLegalSpeed(road)) {
                register.add(new Offence(vehicle, road, time, OffenceType.SPEEDING, this, speed));
            }
            if (road.isProhibitedTo(vehicle)) {
                register.add(new Offence(vehicle, road, time, OffenceType.PROHIBITED_ROAD, this, null));
            }
        }
    }
}

/** @author Ouzar Ali */
class Radar implements EnforcementUnit {
    private final Road road;
    private final double position;
    private final double tolerance; // km/h

    public Radar(Road road, double position, double tolerance) {
        this.road = Objects.requireNonNull(road);
        this.position = position;
        this.tolerance = tolerance;
    }

    @Override
    public boolean reportsOn(Road road) {
        return this.road.equals(road);
    }

    @Override
    public String getAuthorDescription() {
        return "Radar " + road.getName() + " at " + (int) position + " m";
    }

    @Override
    public void observe(Vehicle vehicle, double fromPos, double toPos, double speed, int time, Register register) {
        if (vehicle.getRoad() == null || !reportsOn(vehicle.getRoad()) || vehicle.isEmergency()) return;
        if (fromPos <= position && position <= toPos) {
            double threshold = vehicle.getLegalSpeed(road) + tolerance;
            if (speed > threshold) {
                register.add(new Offence(vehicle, road, time, OffenceType.SPEEDING, this, speed));
            }
        }
    }
}

/** @author Ouzar Ali */
class RedLightCamera implements EnforcementUnit {
    private final Road road;

    public RedLightCamera(Road road) {
        this.road = Objects.requireNonNull(road);
    }

    @Override
    public boolean reportsOn(Road road) {
        return this.road.equals(road);
    }

    @Override
    public String getAuthorDescription() {
        return "Camera at the end of " + road.getName();
    }

    @Override
    public void observe(Vehicle vehicle, double fromPos, double toPos, double speed, int time, Register register) {
        if (vehicle.getRoad() == null || !reportsOn(vehicle.getRoad())) return;
        Intersection end = road.getEndIntersection();
        if (!(end instanceof TrafficLightIntersection tli)) return;

        TrafficLight light = tli.getLightOfRoad().get(road.getCode());
        boolean crossedEnd = toPos >= road.getLength() - 1e-6;
        if (crossedEnd && light != null && light.isRed()) {
            register.add(new Offence(vehicle, road, time, OffenceType.RED_LIGHT, this, null));
        }
    }
}

/** @author Ouzar Ali */
class Offence {
    private final Vehicle vehicle;
    private final Road road;
    private final int time;
    private final OffenceType type;
    private final EnforcementUnit unit;
    private final Double measuredSpeed;

    public Offence(Vehicle vehicle, Road road, int time, OffenceType type,
                   EnforcementUnit unit, Double measuredSpeed) {
        this.vehicle = vehicle;
        this.road = road;
        this.time = time;
        this.type = type;
        this.unit = unit;
        this.measuredSpeed = measuredSpeed;
    }

    public Vehicle getVehicle() { return vehicle; }
    public Road getRoad() { return road; }
    public int getTime() { return time; }
    public OffenceType getType() { return type; }
    public EnforcementUnit getUnit() { return unit; }
    public Double getMeasuredSpeed() { return measuredSpeed; }

    public String getAuthorDescription() {
        return unit.getAuthorDescription();
    }

    public String display() {
        String base = time + " | " + vehicle.getRegistrationNumber() + " | " + road.getName()
                + " | " + type + " | " + getAuthorDescription();
        if (type == OffenceType.SPEEDING && measuredSpeed != null) {
            return String.format(Locale.US, "%s | %.1f km/h", base, measuredSpeed);
        }
        return base;
    }
}

/** @author Ouzar Ali */
class Register {
    private final List<Offence> offences = new ArrayList<>();

    public void add(Offence o) { offences.add(o); }

    public List<Offence> byVehicle(Vehicle v) {
        List<Offence> res = new ArrayList<>();
        for (Offence o : offences) {
            if (o.getVehicle().equals(v)) res.add(o);
        }
        return res;
    }

    public List<Offence> byType(OffenceType t) {
        List<Offence> res = new ArrayList<>();
        for (Offence o : offences) {
            if (o.getType() == t) res.add(o);
        }
        return res;
    }

    public Map<String, Integer> countByVehicle() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Offence o : offences) {
            String reg = o.getVehicle().getRegistrationNumber();
            map.put(reg, map.getOrDefault(reg, 0) + 1);
        }
        return map;
    }

    public Map<String, Integer> countByUnit() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Offence o : offences) {
            String desc = o.getAuthorDescription();
            map.put(desc, map.getOrDefault(desc, 0) + 1);
        }
        return map;
    }

    public Map<OffenceType, Integer> countByType() {
        Map<OffenceType, Integer> map = new EnumMap<>(OffenceType.class);
        for (OffenceType t : OffenceType.values()) map.put(t, 0);
        for (Offence o : offences) {
            map.put(o.getType(), map.get(o.getType()) + 1);
        }
        return map;
    }

    public int total() { return offences.size(); }

    public void removeEmergencyOffences() {
        offences.removeIf(o -> o.getVehicle().isEmergency());
    }

    public boolean contains(Vehicle vehicle, Road road, OffenceType type) {
        for (Offence o : offences) {
            if (o.getVehicle().equals(vehicle) && o.getRoad().equals(road) && o.getType() == type) {
                return true;
            }
        }
        return false;
    }

    public List<Offence> all() { return Collections.unmodifiableList(offences); }
}

/** @author Ouzar Ali */
class Placement {
    private final List<EnforcementOfficer> enforcementOfficers = new ArrayList<>();
    private final List<Radar> radars = new ArrayList<>();
    private final List<RedLightCamera> cameras = new ArrayList<>();

    public Placement() {}

    public void addOfficer(EnforcementOfficer officer) { enforcementOfficers.add(officer); }
    public void addRadar(Radar radar) { radars.add(radar); }

    public void addCamera(RedLightCamera camera, Road road) {
        if (!(road.getEndIntersection() instanceof TrafficLightIntersection)) {
            throw new IllegalArgumentException("Camera rejected: " + road.getName() + " does not arrive at a light intersection.");
        }
        cameras.add(camera);
    }

    public void validate() {}

    public List<EnforcementUnit> allUnits() {
        List<EnforcementUnit> units = new ArrayList<>();
        units.addAll(enforcementOfficers);
        units.addAll(radars);
        units.addAll(cameras);
        return units;
    }
}

/** @author Ouzar Ali */
class Scenario {
    private final List<Vehicle> vehicles = new ArrayList<>();

    public Scenario() {}

    public void addVehicle(Vehicle v) {
        if (v == null || v.getItinerary() == null || v.getItinerary().isEmpty()) {
            throw new IllegalArgumentException("Invalid vehicle itinerary.");
        }
        List<Road> itin = v.getItinerary();
        for (int i = 0; i < itin.size() - 1; i++) {
            Road cur = itin.get(i);
            Road next = itin.get(i + 1);
            if (cur.getEndIntersection() == null || !cur.getEndIntersection().equals(next.getStartIntersection())) {
                throw new IllegalArgumentException("Non-continuous itinerary for " + v.getRegistrationNumber());
            }
        }
        vehicles.add(v);
    }

    public List<Vehicle> getVehicles() { return Collections.unmodifiableList(vehicles); }
}

/** @author Ouzar Ali */
class Simulator {
    private final District district;
    private final Scenario scenario;
    private final Placement placement;
    private final Register register = new Register();
    private int time = 0;
    private int nextDepartureIndex = 0;

    public Simulator(District district, Scenario scenario, Placement placement) {
        this.district = Objects.requireNonNull(district);
        this.scenario = Objects.requireNonNull(scenario);
        this.placement = Objects.requireNonNull(placement);
    }

    public Register getRegister() { return register; }

    public void updateLights() {
        for (Intersection inter : district.getIntersectionMap().values()) {
            if (inter instanceof TrafficLightIntersection tli) {
                tli.tick();
            }
        }
    }

    public void departNextVehicle() {
        List<Vehicle> vehicles = scenario.getVehicles();
        if (nextDepartureIndex < vehicles.size()) {
            Vehicle v = vehicles.get(nextDepartureIndex++);
            v.depart();
            v.setArrivalTime(time);
        }
    }

    public void moveVehicles() {
        for (Vehicle v : scenario.getVehicles()) {
            if (v.getState() != VehicleState.DRIVING) continue;
            Road road = v.getRoad();
            double fromPos = v.getPosition();

            if (road.isProhibitedTo(v) && !v.isEmergency()) {
                v.recordOffence(road, OffenceType.PROHIBITED_ROAD);
            }
            if (v.isSpeeding(road) && !v.isEmergency()) {
                v.recordOffence(road, OffenceType.SPEEDING);
            }

            v.move();
            double toPos = v.getPosition();
            double speed = v.getUsualSpeed();

            for (EnforcementUnit unit : placement.allUnits()) {
                if (unit.reportsOn(road)) {
                    unit.observe(v, fromPos, toPos, speed, time, register);
                }
            }

            if (v.isAtEndOfRoad()) {
                v.setState(VehicleState.QUEUED);
                v.setArrivalTime(time);
                road.enqueue(v);
            }
        }
    }

    public void crossIntersections() {
        Map<Integer, Vehicle> heads = new HashMap<>();
        for (Intersection inter : district.getIntersectionMap().values()) {
            heads.clear();
            for (Road r : inter.getIncomingRoads().values()) {
                if (r.hasWaiting()) {
                    heads.put(r.getCode(), r.head());
                }
            }
            List<Vehicle> crossed = inter.processCrossings(time);
            for (Vehicle v : crossed) {
                if (v == null) continue;
                Road prevRoad = v.getRoad();
                if (prevRoad != null && prevRoad.hasWaiting() && prevRoad.head().equals(v)) {
                    prevRoad.dequeue();
                }
                if (prevRoad != null && prevRoad.getEndIntersection() instanceof TrafficLightIntersection tli) {
                    TrafficLight light = tli.getLightOfRoad().get(prevRoad.getCode());
                    if (light != null && light.isRed()) {
                        v.recordOffence(prevRoad, OffenceType.RED_LIGHT);
                    }
                }
                if (v.isOnLastRoad()) {
                    v.setState(VehicleState.LEFT);
                } else {
                    v.crossToNextRoad();
                }
            }
        }
    }

    public void step() {
        time++;
        updateLights();
        departNextVehicle();
        moveVehicles();
        crossIntersections();
    }

    public void run(int maxSeconds) {
        for (int s = 0; s < maxSeconds; s++) {
            step();
            boolean allDone = true;
            for (Vehicle v : scenario.getVehicles()) {
                if (v.getState() != VehicleState.LEFT) {
                    allDone = false;
                    break;
                }
            }
            if (allDone) break;
        }
    }

    public int totalCommittedOffences(boolean excludeEmergency) {
        int total = 0;
        for (Vehicle v : scenario.getVehicles()) {
            if (excludeEmergency && v.isEmergency()) continue;
            total += v.getCommittedOffenceCount();
        }
        return total;
    }

    public void printReport() {
        register.removeEmergencyOffences();

        System.out.println("=== REGISTER ===");
        for (Offence o : register.all()) {
            System.out.println(o.display());
        }

        Map<OffenceType, Integer> byType = register.countByType();
        System.out.println("=== OFFENCES PER TYPE ===");
        System.out.println("SPEEDING: " + byType.getOrDefault(OffenceType.SPEEDING, 0)
                + " | RED_LIGHT: " + byType.getOrDefault(OffenceType.RED_LIGHT, 0)
                + " | PROHIBITED_ROAD: " + byType.getOrDefault(OffenceType.PROHIBITED_ROAD, 0));

        System.out.println("=== COMMITTED OFFENCES NOT REPORTED ===");
        for (Vehicle v : scenario.getVehicles()) {
            if (v.isEmergency()) continue;
            for (String key : v.getCommittedOffencesView()) {
                String[] parts = key.split(":", 2);
                String roadName = parts[0];
                OffenceType type = OffenceType.valueOf(parts[1]);
                boolean reported = false;
                for (Offence o : register.all()) {
                    if (o.getVehicle().equals(v)
                            && o.getRoad().getName().equals(roadName)
                            && o.getType() == type) {
                        reported = true;
                        break;
                    }
                }
                if (!reported) {
                    System.out.println(v.getRegistrationNumber() + " | " + roadName + " | " + type);
                }
            }
        }

        int reported = register.total();
        int committed = totalCommittedOffences(true);
        double rate = committed == 0 ? 0.0 : (double) reported / committed;
        System.out.println("=== DETECTION RATE ===");
        System.out.printf(Locale.US, "%d/%d = %.2f%n", reported, committed, rate);
    }
}
