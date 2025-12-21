package com.advance.springboot.entity;

import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.OneToOne;
import lombok.Data;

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
    //Person it's parent in parent we adding joinColumn
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumns({
            @JoinColumn(name = "patient_mobile", referencedColumnName = "mobileNumber"),
            @JoinColumn(name = "patient_idNum", referencedColumnName = "idNumber")})
    private Patient patient;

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
