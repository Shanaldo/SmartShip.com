package model;

import java.util.ArrayList;
import java.util.List;

/**
 * Driver
 * ------
 * A delivery driver. The licence number is the driver's ID (driver_id in the
 * database) and also their login username.
 *
 * The list of packages a driver is carrying is NOT stored separately: the
 * DriverController fills it from the shipment table (shipments whose
 * driver_id is this licence and that are Ready for Pickup or In Transit).
 * That way the count can never drift out of sync with the shipments.
 */
public class Driver extends User {
    private static final long serialVersionUID = 2L;

    public static final String DEFAULT_PASSWORD = "driver123";
    public static final String STATUS_AVAILABLE = "Available";
    public static final String STATUS_OFF_DUTY = "Off Duty";

    private String fname = "";
    private String lname = "";
    private String licenseNumber = "";
    private String vehicleType = "";
    private int vehicleCapacity;
    private String phoneNumber = "";
    private String status = STATUS_AVAILABLE;

    private List<String> activePackages = new ArrayList<>();

    public Driver() {
        super("", "", "driver");
    }

    public Driver(String fname, String lname, String licenseNumber, String phoneNumber, String vehicleType) {
        super(licenseNumber, "", "driver");
        this.fname = fname;
        this.lname = lname;
        this.licenseNumber = licenseNumber;
        this.phoneNumber = phoneNumber;
        setVehicleType(vehicleType);
    }

    /** Default capacity for each vehicle type ("Other" is set by the manager). */
    public static int defaultCapacity(String vehicleType) {
        if (vehicleType == null) return 0;
        return switch (vehicleType.toLowerCase()) {
            case "truck" -> 50;
            case "van"   -> 30;
            case "car"   -> 20;
            case "bike"  -> 10;
            default      -> -1;   // manual
        };
    }

    // ---------------- Getters / setters ----------------
    public String getFname() { return fname; }
    public void setFname(String fname) { this.fname = fname; }

    public String getLname() { return lname; }
    public void setLname(String lname) { this.lname = lname; }

    public String getFullName() { return (fname + " " + lname).trim(); }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getVehicleType() { return vehicleType; }

    /** Setting a known type also sets its default capacity. */
    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
        int def = defaultCapacity(vehicleType);
        if (def >= 0) vehicleCapacity = def;
    }

    public int getVehicleCapacity() { return vehicleCapacity; }
    public void setVehicleCapacity(int vehicleCapacity) { this.vehicleCapacity = Math.max(0, vehicleCapacity); }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        this.status = (status == null || status.isBlank()) ? STATUS_AVAILABLE : status.trim();
    }

    // ---------------- Packages / capacity ----------------
    public List<String> getActivePackages() { return new ArrayList<>(activePackages); }
    public void setActivePackages(List<String> trackingNumbers) {
        this.activePackages = new ArrayList<>(trackingNumbers);
    }

    public int getNumOfPackages() { return activePackages.size(); }

    public boolean hasCapacity() { return getNumOfPackages() < vehicleCapacity; }

    /** Can be given another shipment: on duty and with room in the vehicle. */
    public boolean isAvailable() {
        return STATUS_AVAILABLE.equalsIgnoreCase(status) && hasCapacity();
    }

    /** What the manager sees: "On Route" while carrying packages. */
    public String getDisplayStatus() {
        if (STATUS_AVAILABLE.equalsIgnoreCase(status) && getNumOfPackages() > 0) return "On Route";
        return status;
    }

    @Override
    public String toString() {
        return getFullName() + " (" + licenseNumber + ")";
    }
}
