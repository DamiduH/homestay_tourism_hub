package lk.homestay.model;

import lk.homestay.model.enums.*;

public class Administrator extends User {

    @Override
    public Role getRole() { return Role.ADMIN; }
}
