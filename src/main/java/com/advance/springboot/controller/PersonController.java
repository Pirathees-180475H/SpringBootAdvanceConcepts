package com.advance.springboot.controller;

import com.advance.springboot.componets.User;
import com.advance.springboot.entity.Patient;
import com.advance.springboot.entity.Person;
import com.advance.springboot.entity.Visit;
import com.advance.springboot.service.PersonService;
import jakarta.persistence.criteria.CriteriaBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PersonController {

    @Autowired
    PersonService personService;

    @PostMapping(value = "/person/add")
    public void addPerson() {
        personService.savePerson();
    }

    @PostMapping(value = "/person/trans/add")
    public void addPersonTrans() {
        personService.savePersonTrans();
    }

    @PostMapping(value="person/saveAndFetch")
    public Person personSaveAndFetch(@RequestBody  Person person) {
        return personService.personSaveAndFetch(person);
    }

    @PostMapping(value="patient/saveAndFetch")
    public Patient patientSaveAndFetch(@RequestBody Person person) {
        return personService.patientSaveAndFetch(person);
    }

    @PostMapping(value="patient/visit/add")
    public List<Visit> saveVisits(@RequestBody Person person) {
        return personService.storeVisits(person);
    }
    @DeleteMapping(value="person/{id}")
    public void deletePerson(@PathVariable Integer id) {
         personService.deletePerson(id);
    }

    @DeleteMapping(value="personWithOutTransactional/{id}")
    public void deletePersonWithOutTransactional(@PathVariable Integer id) {
        personService.deletePersonWithOutTransactional(id);
    }
}
