package lk.homestay.model;


public class Facility {
    private int facilityId;
    private String facilityName;

    public int getFacilityId() { return facilityId; }
    public void setFacilityId(int facilityId) { this.facilityId = facilityId; }
    public String getFacilityName() { return facilityName; }
    public void setFacilityName(String facilityName) { this.facilityName = facilityName; }

    @Override
    public String toString() { return facilityName; }
}
