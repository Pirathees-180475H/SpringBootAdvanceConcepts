package com.advance.springboot.componets;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@ConditionalOnProperty(prefix = "car",value = "init",havingValue = "true")//create bean based on application.property
@Component
public class Car {
    public Car() {
        System.out.println("Car constructor");
    }
}
