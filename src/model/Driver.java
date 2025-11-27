package model;

import java.util.ArrayList;
import java.util.List;

public class Driver extends User {

    private String fname;
    private String lname;
    private String licenseNumber;          // unique ID for driver
    private String vehicleType;            // Truck / Van / Bike / Car / Other
    private int vehicleCapacity;           // auto for known types, manual for "Other"
    private String phoneNumber;

    // simple status for manager UI (e.g. "Available", "On Route", etc.)
    private String status;

    // packages this driver is currently responsible for
    private final List<String> assignedPackageTrackingNumbers;

    // ---------------- Constructors ----------------

    public Driver() {
        super("", "", "driver");
        this.fname = "";
        this.lname = "";
        this.licenseNumber = "";
        this.vehicleType = "";
        this.vehicleCapacity = 0;
        this.phoneNumber = "";
        this.status = "Available";
        this.assignedPackageTrackingNumbers = new ArrayList<>();
    }

    public Driver(String username,
                  String password,
                  String fname,
                  String lname,
                  String licenseNumber,
                  String phoneNumber,
                  String vehicleType) {

        super(username, password, "driver");
        this.fname = fname;
        this.lname = lname;
        this.licenseNumber = licenseNumber;
        this.phoneNumber = phoneNumber;
        this.vehicleType = vehicleType;
        this.status = "Available";
        this.assignedPackageTrackingNumbers = new ArrayList<>();
        updateCapacity();   // will auto-set for Truck/Van/Car/Bike
    }

    public Driver(Driver d) {
        super(d.getUsername(), d.getPassword(), "driver");
        this.fname = d.fname;
        this.lname = d.lname;
        this.licenseNumber = d.licenseNumber;
        this.vehicleType = d.vehicleType;
        this.vehicleCapacity = d.vehicleCapacity;
        this.phoneNumber = d.phoneNumber;
        this.status = d.status;
        this.assignedPackageTrackingNumbers =
                new ArrayList<>(d.assignedPackageTrackingNumbers);
    }

    // ---------------- Private helpers ----------------

    /**
     * Auto-sets capacity for known vehicle types.
     * For "Other", we leave vehicleCapacity as-is so the manager can set it manually.
     */
    private void updateCapacity() {
        if (vehicleType == null) {
            vehicleCapacity = 0;
            return;
        }

        switch (vehicleType.toLowerCase()) {
            case "truck":
                vehicleCapacity = 50;
                break;
            case "van":
                vehicleCapacity = 30;
                break;
            case "car":
                vehicleCapacity = 20;
                break;
            case "bike":
                vehicleCapacity = 10;
                break;
            case "other":
                // Do NOT override; allow manual capacity from UI.
                // Just make sure it's not negative.
                if (vehicleCapacity < 0) {
                    vehicleCapacity = 0;
                }
                break;
            default:
                // Unknown type – leave as is (manager can set manually enter it if needed)
                if (vehicleCapacity < 0) {
                    vehicleCapacity = 0;
                }
        }
    }

    // ---------------- Getters / setters ----------------

    public String getFname() { return fname; }
    public void setFname(String fname) { this.fname = fname; }

    public String getLname() { return lname; }
    public void setLname(String lname) { this.lname = lname; }

    public String getFullName() { return fname + " " + lname; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getVehicleType() { return vehicleType; }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
        updateCapacity();   // auto-adjust for known types, keep manual for "Other"
    }

    public int getVehicleCapacity() { return vehicleCapacity; }

    /** Allows Manager UI to manually set capacity (especially for "Other"). */
    public void setVehicleCapacity(int vehicleCapacity) {
        this.vehicleCapacity = Math.max(0, vehicleCapacity);
    }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    /** canonical method name. */
    public int getNumOfPackages() { return assignedPackageTrackingNumbers.size(); }

    /** Backwards-compatible alias used by ManagerDriversPanel. */
    public int getNumofpackages() { return getNumOfPackages(); }

    public List<String> getAssignedPackageTrackingNumbers() {
        return new ArrayList<>(assignedPackageTrackingNumbers);
    }

    // --- status for UI ---

    public String getStatus() { return status; }

    public void setStatus(String status) {
        this.status = (status == null || status.isBlank()) ? "Available" : status.trim();
    }

    public boolean isAvailable() {
        return hasCapacity() && "Available".equalsIgnoreCase(status);
    }

    // ---------------- Driver–Shipment logic ----------------

    /** Returns true if there is still room for another package. */
    public boolean hasCapacity() {
        return getNumOfPackages() < vehicleCapacity;
    }

    /** Add a package tracking number to this driver (if not already assigned). */
    public boolean addAssignedPackage(String trackingNumber) {
        if (trackingNumber == null || trackingNumber.isBlank()) return false;
        if (assignedPackageTrackingNumbers.contains(trackingNumber)) return false;
        if (!hasCapacity()) return false;

        assignedPackageTrackingNumbers.add(trackingNumber);
        return true;
    }

    /** Remove a tracking number from this driver. */
    public void removeAssignedPackage(String trackingNumber) {
        assignedPackageTrackingNumbers.remove(trackingNumber);
    }

    public void setPassword(String newPassword) {
        super.setPassword(newPassword);   // assuming User has setPassword(...)
    }

    public boolean hasAssignedPackage(String trackingNumber) {
        return assignedPackageTrackingNumbers.contains(trackingNumber);
    }

    @Override
    public String toString() {
        return String.format("%s %s (%s)", fname, lname, licenseNumber);
    }
}
