package com.advance.springboot.controller;

import com.advance.springboot.componets.User;
import com.advance.springboot.dto.UserDTO;
import com.advance.springboot.service.UserService;
import com.advance.springboot.utils.FirstNamePropertyEditor;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.DataBinder;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.ExecutionException;

@RestController
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);


    @Autowired
    private UserService userService;

    @InitBinder//used to format the request data
    public void initBinder(DataBinder binder) {
        binder.registerCustomEditor(String.class,"firstName", new FirstNamePropertyEditor());
    }

    @GetMapping(value = "/name")
    public String getName(@RequestParam String firstName) {
        System.out.println(firstName);
        return firstName;
    }

    @GetMapping("/")
    public String indexPage(){
        return "HOME";
    }

    @PostMapping (value = "/add")
    public User addUser(@RequestParam String firstName,@RequestParam String lastName) {
        return userService.addUser(firstName,lastName);
    }

    @GetMapping (value = "/transactionCheck")
    public void transactionCheck() {
       userService.userTransactionalMethod();
    }

    @GetMapping (value = "/userTransactionalExternalMethod")
    public void transactionExternalCheck() {
        userService.userTransactionalExternalMethod();
    }
    @GetMapping (value = "/asyncCheck")
    public void asyncCheck() throws InterruptedException, ExecutionException {
        logger.info("Controller:asyncCheck :{}",Thread.currentThread().getName());
        userService.asyncCheckSyncMethod();
    }

    @PostMapping (value = "/checkValidations")
    public void checkValidation(@Valid @RequestBody UserDTO userDTO) {
        logger.info("Controller:checkValidation");
        userService.checkCustomValidations(userDTO);
    }


}
