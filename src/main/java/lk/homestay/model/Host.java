package lk.homestay.model;

import lk.homestay.model.enums.*;

public class Host extends User {
    private String nicNumber;

    public String getNicNumber() { return nicNumber; }
    public void setNicNumber(String nicNumber) { this.nicNumber = nicNumber; }

    @Override
    public Role getRole() { return Role.HOST; }
}
