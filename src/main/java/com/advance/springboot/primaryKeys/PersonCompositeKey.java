package com.advance.springboot.primaryKeys;

import java.io.Serializable;
import java.util.Objects;

public class PersonCompositeKey implements Serializable {
    private String mobileNumber;
    private String idNumber;

    public PersonCompositeKey() {
    }

    //Equal We wrote the logic to return 2 objects are same
    //It's used in JPA for cashing aswell
    //Cashing will do equal checking
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PersonCompositeKey pck = (PersonCompositeKey) o;
        return this.mobileNumber.equals(pck.mobileNumber) && this.idNumber.equals(pck.idNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mobileNumber, idNumber);
    }

}
