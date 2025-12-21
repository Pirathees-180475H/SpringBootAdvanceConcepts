package com.advance.springboot.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import lombok.Data;

import java.util.List;

@Entity
@Data
public class Person {

    @Id
    //Commented SEQ->@GeneratedValue(strategy = GenerationType.SEQUENCE,generator = "unique_seq_generator")
    //Commented SEQ->@SequenceGenerator(name = "unique_seq_generator",sequenceName = "seq_name_as_DB",initialValue = 100,allocationSize=10)
    //Commented SEQ->Allocation Size-> In single request(Hibernate->DB[select next vale for seq_name_as_DB]) DB will create seq & allocated size for Hibernate, Hibernate will cache and uses it
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;

    //Since CompositePK in Patient @JoinColumns
    //Person it's a parent of patient, in parent we are adding joinColumn with child's mapping details
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumns({
            @JoinColumn(name = "patient_mobile", referencedColumnName = "mobileNumber"),
            @JoinColumn(name = "patient_idNum", referencedColumnName = "idNumber")})
    private Patient patient;

    @OneToMany(cascade = CascadeType.ALL,orphanRemoval = true)//In one to many we will give parent entity details for @JoinColum, so child can store parent PK as FK
    //Default is lazy
    @JoinColumn(name = "person_id",referencedColumnName = "id")
    private List<Visit> visits;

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
