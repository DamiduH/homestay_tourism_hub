package lk.homestay.model;

import lk.homestay.model.enums.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.List;

public class Property {
    private int propertyId;
    private int hostId;
    private String propertyName;
    private String location;
    private String description;
    private String contactInformation;
    private BigDecimal pricePerNight;
    private int maximumGuests;
    private PropertyStatus activeStatus;
    private LocalDateTime createdAt;
    private List<Facility> facilities;
    private List<PropertyPhoto> photos;
    private String hostName;
    private String hostPhone;

    public int getPropertyId() { return propertyId; }
    public void setPropertyId(int propertyId) { this.propertyId = propertyId; }
    public int getHostId() { return hostId; }
    public void setHostId(int hostId) { this.hostId = hostId; }
    public String getPropertyName() { return propertyName; }
    public void setPropertyName(String propertyName) { this.propertyName = propertyName; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getContactInformation() { return contactInformation; }
    public void setContactInformation(String contactInformation) { this.contactInformation = contactInformation; }
    public BigDecimal getPricePerNight() { return pricePerNight; }
    public void setPricePerNight(BigDecimal pricePerNight) { this.pricePerNight = pricePerNight; }
    public int getMaximumGuests() { return maximumGuests; }
    public void setMaximumGuests(int maximumGuests) { this.maximumGuests = maximumGuests; }
    public PropertyStatus getActiveStatus() { return activeStatus; }
    public void setActiveStatus(PropertyStatus activeStatus) { this.activeStatus = activeStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<Facility> getFacilities() { return facilities; }
    public void setFacilities(List<Facility> facilities) { this.facilities = facilities; }
    public List<PropertyPhoto> getPhotos() { return photos; }
    public void setPhotos(List<PropertyPhoto> photos) { this.photos = photos; }
    public String getHostName() { return hostName; }
    public void setHostName(String hostName) { this.hostName = hostName; }
    public String getHostPhone() { return hostPhone; }
    public void setHostPhone(String hostPhone) { this.hostPhone = hostPhone; }
}
