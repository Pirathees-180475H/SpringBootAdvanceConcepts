package com.advance.springboot.controller;

import com.advance.springboot.componets.User;
import com.advance.springboot.service.PersonService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
}
