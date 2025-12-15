package com.advance.springboot.componets;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
public class Cash implements PaymentMode {
    public Cash() {
        System.out.println("Cash Constructor");
    }
    @Override
    public void pay() {
        System.out.println("Cash Pay");
    }
}
