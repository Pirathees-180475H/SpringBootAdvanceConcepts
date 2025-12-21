package com.advance.springboot.entity;

import com.advance.springboot.primaryKeys.PatientCompositeKey;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;

@Entity
@IdClass(PatientCompositeKey.class)
public class Patient {
    //Primary Key is a composite key used in @IdClass
    @Id
    private String mobileNumber;
    @Id
    private String idNumber;
}
