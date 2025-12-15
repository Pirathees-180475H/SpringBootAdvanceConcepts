package com.advance.springboot.controller;

import com.advance.springboot.utils.FirstNamePropertyEditor;
import org.springframework.validation.DataBinder;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

    @InitBinder//used to format the request data
    public void initBinder(DataBinder binder) {
        binder.registerCustomEditor(String.class,"firstName", new FirstNamePropertyEditor());
    }

    @GetMapping(value = "/name")
    public String getName(@RequestParam String firstName) {
        System.out.println(firstName);
        return firstName;
    }

    @GetMapping
}
