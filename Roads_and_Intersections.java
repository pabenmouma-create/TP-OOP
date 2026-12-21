import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;


class District{
    private HashMap<Integer,Road> roads;
    private HashMap<Integer,Intersection> intersections;
    public District() {
        roads = new HashMap<>();
        intersections = new HashMap<>();
    }
    public District(Road[] roads, Intersection[] intersections) {
        this.roads = new HashMap<>();
        this.intersections = new HashMap<>();
        for(Road r : roads){
            this.roads.putIfAbsent(r.getCode(), r);
        }
        for(Intersection i : intersections){
            this.intersections.putIfAbsent(i.getCode(), i);
        }
    }
    public void addRoad(Road r) {
        roads.put(r.getCode(),r);
    }
    public void addIntersection(Intersection i) {
        intersections.put(i.getCode(),i);
    }
    public Road getRoad(int code) {
        return roads.get(code);
    }
    public Intersection getIntersection(int code) {
        return intersections.get(code);
    }
}

class CostumeQueue {
    private  int sequ = 0;
    class item {
        public Vehicle v;
        public int seq;
        public item(Vehicle v) {
            this.v = v;
            this.seq = sequ++;
        }
    }
    private PriorityQueue<item> q;
    public CostumeQueue() {
        q = new PriorityQueue<>((a,b) -> {
            if(a.v.isEmergency() != b.v.isEmergency()) {
                return Boolean.compare(!a.v.isEmergency(),!b.v.isEmergency());
            } else if(a.v.getArrivalTime() != b.v.getArrivalTime()) {
                return Integer.compare(a.v.getArrivalTime(),b.v.getArrivalTime());
            }
            return Integer.compare(a.seq,b.seq);
        });
    }
    public boolean hasWaiting() {
        return !q.isEmpty();
    }
    public int enqueue(Vehicle v) {
        q.add(new item(v));
        return q.size();
    }
    public Vehicle head() {
        if(!hasWaiting()) {
            return null;
        }
        return q.peek().v;
    }
    public Vehicle dequeue() {
        if(!hasWaiting()) {
            return null;
        }
        return q.poll().v;
    }

}

abstract class Road {
    private int code;
    private String name;
    private double length;
    private double speedLimit;
    private Intersection startIntersection;
    private Intersection endIntersection;
    private CostumeQueue queue;
    public Road(int code, String name, double length, double speedLimit,
                Intersection startIntersection, Intersection endIntersection) {
        this.code = code;
        this.name = name;
        this.length = length;
        this.speedLimit = speedLimit;
        this.startIntersection = startIntersection;
        this.endIntersection = endIntersection;
        queue = new CostumeQueue();

    }
    abstract public boolean isProhibitedTo(Vehicle v);
    public int enqueue(Vehicle v) {
        return queue.enqueue(v);
    }
    public Vehicle head(){
        return queue.head();
    }
    public Vehicle dequeue(){
        return queue.dequeue();
    } 
    public boolean hasWaiting() {
        return queue.hasWaiting();
    }
    public int getCode() {
        return code;
    }
    public String getName() {
        return name;
    }
    public double getLength() {
        return length;
    }
    public double getSpeedLimit() {
        return speedLimit;
    }
    public Intersection getStartIntersection() {
        return startIntersection;
    }
    public Intersection getEndIntersection() {
        return endIntersection;
    }
    public CostumeQueue getQueue() {
        return queue;
    }
    public void setEndIntersection(Intersection i) {
        endIntersection = i;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Road)) {
            return false;
        }
        Road road = (Road) o;
        return code == road.getCode();
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(code);
    }
}

class UrbanStreet extends Road {
    private boolean closedToHeavy;
    public UrbanStreet(int code, String name, double length, double speedLimit,
                       Intersection startIntersection, Intersection endIntersection,
                       boolean closedToHeavy) {
        super(code, name, length, speedLimit, startIntersection, endIntersection);
        this.closedToHeavy = closedToHeavy;
    }
    public boolean isClosedToHeavy() {
        return closedToHeavy;
    }
    @Override
    public boolean isProhibitedTo(Vehicle v) {
        return (v instanceof HeavyVehicle && closedToHeavy);
    }
}

class MotorwaySection extends Road {
    private double minSpeed;
    public MotorwaySection(int code, String name, double length, double speedLimit,
                          Intersection startIntersection, Intersection endIntersection, double minSpeed) {
        super(code, name, length, speedLimit, startIntersection, endIntersection);
        this.minSpeed = minSpeed;
    }
    public double getMinSpeed() {
        return minSpeed;
    }
    @Override
    public boolean isProhibitedTo(Vehicle v) {
       return !v.isEmergency() && (v.getMaxSpeed() < minSpeed || v.getLegalSpeed(this) < minSpeed);
    }
}

abstract class Intersection {
    private int code;
    private String name;
    private Map<Integer,Road> incomingRoads;
    public Intersection(int code, String name) {
        this.code = code;
        this.name = name;
        incomingRoads = new LinkedHashMap<>();
    }
    public int getCode() {
        return code;
    }
    public String getName() {
        return name;
    }
    public Map<Integer,Road> getIncomingRoads() {
        return incomingRoads;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Intersection)) {
            return false;
        }
        Intersection intersection = (Intersection) o;
        return code == intersection.code;
    }
    @Override
    public int hashCode() {
        return Integer.hashCode(code);
    }
    abstract public boolean canCross(Vehicle v);
    public List<Vehicle> processCrossings(int time){
        Queue<Vehicle> q = new ArrayDeque<>();
        List<Vehicle> l = new ArrayList<>();
        incomingRoads.forEach((code,road) -> {
            if(road.hasWaiting() && canCross(road.head())) {
                q.add(road.head());
            }
        });
        while (!q.isEmpty()) {
            l.add(q.poll().crossToNextRoad());
        }
        return l;
    };   
}

class TrafficLightIntersection extends Intersection {
    private TrafficLight light1;
    private TrafficLight light2;
    private HashMap<Integer,TrafficLight> lightOfRoad;
    public TrafficLightIntersection(int code, String name) {
        super(code, name);
        light1 = new TrafficLight();
        light1.setColor(LightColor.GREEN);
        light2 = new TrafficLight();
        light2.setColor(LightColor.RED);
        lightOfRoad = new HashMap<>();
    }
    public TrafficLight getLight1() {
        return light1;
    }
    public TrafficLight getLight2() {
        return light2;
    }
    public HashMap<Integer,TrafficLight> getLightOfRoad() {
        return lightOfRoad;
    }
    @Override
    public boolean canCross(Vehicle v) {
        return v.isEmergency() || v.runsRedLights() || (getIncomingRoads().containsKey(v.getRoad().getCode()) && lightOfRoad.get(v.getRoad().getCode()).isGreen());
    }
    public boolean assignRoad(Road r,TrafficLight light) {
        if(!(light.equals(light1) || light.equals(light2))) {
            return false;
        }
        if(getIncomingRoads().containsKey(r.getCode())) {
            lightOfRoad.put(r.getCode(), light);
            return true;
        }
        return false;
    }
    public void addIncomingRoad(Road r,TrafficLight light) {
        if(!(light.equals(light1) || light.equals(light2))) {
        }else {
            getIncomingRoads().put(r.getCode(),r);
            lightOfRoad.put(r.getCode(), light);
        }


    }
    public void tick() {
        light1.tick();
        light2.tick();
    }
}

class PriorityIntersection extends Intersection {
    Road mainRoad;
    public PriorityIntersection(int code, String name, Road mainRoad) {
        super(code, name);
        addIncomingRoad(mainRoad, true);
        mainRoad.setEndIntersection(this);
    }
    @Override
    public boolean canCross(Vehicle v) {
        return v.isEmergency() || (getIncomingRoads().containsKey(v.getRoad().getCode()) && (v.getRoad().equals(mainRoad) || !mainRoad.hasWaiting()));
    }
    public boolean setMainRoad(Road r) {
        if(getIncomingRoads().containsKey(r.getCode())) {
            mainRoad = r;
            return true;
        }
        return false;
    }
    public void addIncomingRoad(Road r,boolean isMain) {
        getIncomingRoads().put(r.getCode(),r);
        if(isMain) {
            setMainRoad(r);
        }
    }
}

//class OfficerIntersection extends Intersection {
//    private TrafficOfficer officer;
//    public OfficerIntersection(int code, String name, TrafficOfficer officer) {
//        super(code, name);   
//        this.officer = officer;
//    }
//    @Override
//    public boolean canCross(Vehicle v) {
//        return getIncomingRoads().containsKey(v.getRoad().getCode());
//    }
//}





class TrafficLight {
    private LightColor color;
    private int elapsed = 0;
    public TrafficLight() {
        color = LightColor.GREEN;
    }
    public boolean isGreen() {
        return color == LightColor.GREEN;
    }
    public boolean isRed() {
        return color == LightColor.RED;
    }
    public void tick() {
        elapsed++;
        if(color == LightColor.GREEN && elapsed == 30) { // GREEN TO ORANGE
            elapsed = 0;
            color = LightColor.ORANGE;
        } else if(color == LightColor.ORANGE && elapsed == 5) { // ORANGE TO RED
            elapsed = 0;
            color = LightColor.RED;
        } else if(color == LightColor.RED && elapsed == 35) { // RED TO GREEN
            elapsed = 0;
            color = LightColor.GREEN;
        }
    }
    public void setColor(LightColor color) {
        this.color = color;
    }
}

abstract class Vehicle {
    private String registrationNumber;
    private double maxSpeed;                 // km/h
    private double usualSpeed;               // km/h
    private boolean runsRedLights;
    private ArrayList<Road> itinerary;
    private int roadIndex = 0;
    private double position = 0;             // metres from the start of the current road
    private double previousPosition = 0;     // position at the start of the last second
    private int arrivalTime = -1;            // second it joined the queue of its road
    private VehicleState state = VehicleState.NOT_DEPARTED;
    private HashSet<String> committedOffences = new HashSet<>();

    public Vehicle(String registrationNumber, double maxSpeed, double usualSpeed,
                   boolean runsRedLights, ArrayList<Road> itinerary) throws InvalidSpeedException {
        if (usualSpeed <= 0 || usualSpeed > maxSpeed) {
            throw new InvalidSpeedException("Invalid usual speed for " + registrationNumber);
        }
        this.registrationNumber = registrationNumber;
        this.maxSpeed = maxSpeed;
        this.usualSpeed = usualSpeed;
        this.runsRedLights = runsRedLights;
        this.itinerary = itinerary;
    }

    abstract public double getLegalSpeed(Road road);

    public double getLegalSpeed() {
        return getLegalSpeed(getRoad());
    }

    public boolean isEmergency() {
        return false;
    }

    public boolean isSpeeding(Road road) {
        return usualSpeed > getLegalSpeed(road);
    }

    public boolean isProhibitedOn(Road road) {
        return road.isProhibitedTo(this);
    }

    public void depart() {
        position = 0;
        previousPosition = 0;
        state = VehicleState.DRIVING;
    }

    public void move() {
        previousPosition = position;
        double distance = usualSpeed * 1000.0 / 3600.0;
        position = Math.min(position + distance, getRoad().getLength());
    }

    public double getActualSpeed() {
        return (position - previousPosition) * 3600.0 / 1000.0;
    }

    public boolean isAtEndOfRoad() {
        return position >= getRoad().getLength();
    }

    public boolean isOnLastRoad() {
        return roadIndex == itinerary.size() - 1;
    }

    public Vehicle crossToNextRoad() {
        roadIndex++;
        position = 0;
        previousPosition = 0;
        state = VehicleState.DRIVING;
        return this;
    }

    public boolean recordOffence(Road road, OffenceType type) {
        return committedOffences.add(road.getCode() + ":" + type);
    }

    public int getCommittedOffenceCount() {
        return committedOffences.size();
    }

    public Road getRoad() { return itinerary.get(roadIndex); }
    public String getRegistrationNumber() { return registrationNumber; }
    public double getMaxSpeed() { return maxSpeed; }
    public double getUsualSpeed() { return usualSpeed; }
    public boolean runsRedLights() { return runsRedLights; }
    public ArrayList<Road> getItinerary() { return itinerary; }
    public double getPosition() { return position; }
    public double getPreviousPosition() { return previousPosition; }
    public int getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(int arrivalTime) { this.arrivalTime = arrivalTime; }
    public VehicleState getState() { return state; }
    public void setState(VehicleState state) { this.state = state; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicle)) return false;
        return registrationNumber.equals(((Vehicle) o).registrationNumber);
    }

    @Override
    public int hashCode() {
        return registrationNumber.hashCode();
    }
}

class PrivateVehicle extends Vehicle {
    public PrivateVehicle(String registrationNumber, double maxSpeed, double usualSpeed,
                          boolean runsRedLights, ArrayList<Road> itinerary) throws InvalidSpeedException {
        super(registrationNumber, maxSpeed, usualSpeed, runsRedLights, itinerary);
    }

    @Override
    public double getLegalSpeed(Road road) {
        return road.getSpeedLimit();
    }
}

class HeavyVehicle extends Vehicle {
    public HeavyVehicle(String registrationNumber, double maxSpeed, double usualSpeed,
                        boolean runsRedLights, ArrayList<Road> itinerary) throws InvalidSpeedException {
        super(registrationNumber, maxSpeed, usualSpeed, runsRedLights, itinerary);
    }

    @Override
    public double getLegalSpeed(Road road) {
        return 0.8 * road.getSpeedLimit();
    }
}

class EmergencyVehicle extends Vehicle {
    public EmergencyVehicle(String registrationNumber, double maxSpeed, double usualSpeed,
                            boolean runsRedLights, ArrayList<Road> itinerary) throws InvalidSpeedException {
        super(registrationNumber, maxSpeed, usualSpeed, runsRedLights, itinerary);
    }

    @Override
    public double getLegalSpeed(Road road) {
        return 1.3 * road.getSpeedLimit();
    }

    @Override
    public boolean isEmergency() { return true; }

    @Override
    public boolean isSpeeding(Road road) { return false; }

    @Override
    public boolean isProhibitedOn(Road road) { return false; }
}

enum LightColor { GREEN, ORANGE, RED}

enum OffenceType { SPEEDING, RED_LIGHT, PROHIBITED_ROAD }

enum VehicleState { NOT_DEPARTED, DRIVING, QUEUED, LEFT }

class InvalidSpeedException extends Exception {
    public InvalidSpeedException(String message) { super(message); }
}

class InvalidPriorityRoadException extends Exception{
    public InvalidPriorityRoadException(String message) { super(message); }
}