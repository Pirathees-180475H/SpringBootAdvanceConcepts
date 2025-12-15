package com.advance.springboot.componets;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
//1.@Component needs default constructor(AutoConfiguration),it working without in latest springboot
//2.By default it's singleton (Eager Initialization)
public class User {

    public User() {
        System.out.println("User constructor");
    }

    @Autowired //3.In bean lifecycle after creation of user bean, it will inject the dependencies of it
    //4.Order will create when user creation, since it's autowired
    Order order;

    @Autowired
    @Lazy //Eventhough marked as Autowired, with Lazy it wont create the Address,proxy will use until actual use,helps to eliminate circular dep
    Address address;

    @Autowired
    PaymentMode paymentMode; // cash will use since it's marked as @primary

    @Autowired
    @Qualifier("subPaymentMode")
    PaymentMode subPaymentMode;

    @Autowired(required = false) // in Autowired not compulsary Car for user
    Car car;

    @PostConstruct
    public void init() {
        System.out.println("user post constructor");

        System.out.println("Primary Payment");
        this.paymentMode.pay();
        System.out.println("Sub Payment");
        this.subPaymentMode.pay();
    }

    @PreDestroy
    public void destroy() {
        System.out.println("user pre distory can have codes for cleanup, disconnect manualy created db connections");
    }
}
