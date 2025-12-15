package com.advance.springboot.componets;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
@Lazy
public class Address {
    public Address() {
        System.out.println("Address constructor");
    }
}
