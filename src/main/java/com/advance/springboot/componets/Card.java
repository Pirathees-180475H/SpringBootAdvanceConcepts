package com.advance.springboot.componets;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
@Qualifier("subPaymentMode")
public class Card implements PaymentMode {
    public Card() {
        System.out.println("Card Constructor");
    }

    @Override
    public void pay() {
        System.out.println("Card Pay");
    }
}
