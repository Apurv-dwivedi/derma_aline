package com.dermaaline.backend.dto;

public class ClinicSettingsRequest {
    private String clinicName;
    private String contactEmail;
    private String contactPhone;
    private String address;
    private String openingHours;
    private String generalInformation;

    public String getClinicName() { return clinicName; }
    public void setClinicName(String clinicName) { this.clinicName = clinicName; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getOpeningHours() { return openingHours; }
    public void setOpeningHours(String openingHours) { this.openingHours = openingHours; }

    public String getGeneralInformation() { return generalInformation; }
    public void setGeneralInformation(String generalInformation) { this.generalInformation = generalInformation; }
}
