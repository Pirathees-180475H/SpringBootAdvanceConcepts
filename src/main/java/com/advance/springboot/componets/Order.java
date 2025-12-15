package com.advance.springboot.componets;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Lazy // bean not created when application starts
@Component
public class Order {
    public Order() {
        System.out.println("Order constructor");
    }
}
