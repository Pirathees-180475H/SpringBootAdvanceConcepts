package com.advance.springboot.entity;

import com.advance.springboot.primaryKeys.PersonCompositeKey;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;

@Entity
@IdClass(PersonCompositeKey.class)
public class Patient {
    //Primary Key is a composite key used in @IdClass
    @Id
    private String firstName;
    @Id
    private String lastName;
}
