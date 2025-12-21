package com.advance.springboot.entity;

import com.advance.springboot.primaryKeys.PatientCompositeKey;
import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.OneToOne;
import lombok.Data;

@Entity
@JsonIdentityInfo(
        generator = ObjectIdGenerators.IntSequenceGenerator.class,
        property = "@id"
)
@IdClass(PatientCompositeKey.class)
@Data
public class Patient {
    //Primary Key is a composite key used in @IdClass
    @Id
    private String mobileNumber;
    @Id
    private String idNumber;

    //Since Bi Directional, we have to add mapped by
    @OneToOne(mappedBy = "patient")
    private Person person;


}
