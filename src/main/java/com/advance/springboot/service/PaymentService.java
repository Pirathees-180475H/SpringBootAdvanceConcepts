package com.advance.springboot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class PaymentService {
    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    //it also will join with parent user service transaction if Transaction type is not specified
    public void paymentMethod() {
        logger.info("PaymentService::paymentMethod");
        boolean isTransactionActive = TransactionSynchronizationManager.isActualTransactionActive();
        String transactionName = TransactionSynchronizationManager.getCurrentTransactionName();
        logger.info("PaymentService::paymentMethod is transaction active :{} transactionName:{}", isTransactionActive, transactionName);
    }

}
