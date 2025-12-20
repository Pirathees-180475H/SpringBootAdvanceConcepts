package com.advance.springboot.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;

@Entity
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE,generator = "unique_seq_generator")
    @SequenceGenerator(name = "unique_seq_generator",sequenceName = "seq_name_as_DB",initialValue = 100,allocationSize=10)
    Integer id;
    //Allocation Size-> In single request(Hibernate->DB[select next vale for seq_name_as_DB]) DB will create seq & allocated size for Hibernate, Hibernate will cache and uses it

    public Person(Integer id) {
        this.id = id;
    }

    public Person() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }
}
