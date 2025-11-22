package model;

public class Driver {

    private String licenseNumber;   // UNIQUE id
    private String name;           // e.g. "Mark Brown"
    private String phone;
    private String vehiclePlate;   // e.g. "1234JF"
    private String vehicleDesc;    // e.g. "White Toyota Hiace"

    public Driver(String licenseNumber, String name,
                  String phone, String vehiclePlate, String vehicleDesc) {
        this.licenseNumber = licenseNumber.trim();
        this.name          = name.trim();
        this.phone         = phone.trim();
        this.vehiclePlate  = vehiclePlate.trim();
        this.vehicleDesc   = vehicleDesc.trim();
    }

    public String getLicenseNumber() { return licenseNumber; }
    public String getName()          { return name; }
    public String getPhone()         { return phone; }
    public String getVehiclePlate()  { return vehiclePlate; }
    public String getVehicleDesc()   { return vehicleDesc; }

    @Override
    public String toString() {
        return name + " (" + licenseNumber + ")";
    }
}
