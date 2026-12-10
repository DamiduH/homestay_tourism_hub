package lk.homestay.model;

import lk.homestay.model.enums.*;

public class Guest extends User {
    private String nationality;

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    @Override
    public Role getRole() { return Role.GUEST; }
}
