package com.advance.springboot.service;

import com.advance.springboot.aop.UserLoggingAOP;
import com.advance.springboot.componets.User;
import java.lang.Thread;

import com.advance.springboot.dto.UserDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

@Service
public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    PaymentService paymentService;

    private UserService getSelf() {
        return applicationContext.getBean(UserService.class);
    }

    public User addUser(String firstName, String lastName) {
        return new User();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    // Direct internal calls - all share same transaction, for public if new needed use self
    public void userTransactionalMethod() {
        logger.info("UserService::userTransactionalMethod");
        boolean isTransactionActive = TransactionSynchronizationManager.isActualTransactionActive();
        String transactionName = TransactionSynchronizationManager.getCurrentTransactionName();
        logger.info("UserService::userTransactionalMethod is transaction active :{} transactionName:{}", isTransactionActive, transactionName);
        userTransactionalMethod2();
        userTransactionalMethod3();
        userTransactionalMethod4();//even 4,5 it's requied new , since it's internal call it will under same transaction
        userTransactionalMethod5();

        getSelf().userTransactionalMethod4();// since it's private uses same-transaction // no proxy works
        getSelf().userTransactionalMethod5();// self+public can use new transaction
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void userTransactionalExternalMethod() {
        logger.info("UserService::userTransactionalExternalMethod");
        boolean isTransactionActive = TransactionSynchronizationManager.isActualTransactionActive();
        String transactionName = TransactionSynchronizationManager.getCurrentTransactionName();
        logger.info("UserService::userTransactionalExternalMethod is transaction active :{} transactionName:{}", isTransactionActive, transactionName);
        paymentService.paymentMethod();
    }


    public void userTransactionalMethod2() {
        //This method aslo will under same parent transaction
        logger.info("UserService::userTransactionalMethod2");
        boolean isTransactionActive = TransactionSynchronizationManager.isActualTransactionActive();
        String transactionName = TransactionSynchronizationManager.getCurrentTransactionName();
        logger.info("UserService::userTransactionalMethod2 is transaction active :{} transactionName:{}", isTransactionActive, transactionName);
    }

    private void userTransactionalMethod3() {
        //This method aslo will under same parent transaction
        logger.info("UserService::userTransactionalMethod3");
        boolean isTransactionActive = TransactionSynchronizationManager.isActualTransactionActive();
        String transactionName = TransactionSynchronizationManager.getCurrentTransactionName();
        logger.info("UserService::userTransactionalMethod3 is transaction active :{} transactionName:{}", isTransactionActive, transactionName);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    private void userTransactionalMethod4() {
        //This method aslo will under same parent transaction sice it's internal calls
        logger.info("UserService::userTransactionalMethod4");
        boolean isTransactionActive = TransactionSynchronizationManager.isActualTransactionActive();
        String transactionName = TransactionSynchronizationManager.getCurrentTransactionName();
        logger.info("UserService::userTransactionalMethod4 is transaction active :{} transactionName:{}", isTransactionActive, transactionName);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void userTransactionalMethod5() {
        //This method aslo will under same parent transaction sice it's internal call
        logger.info("UserService::userTransactionalMethod5");
        boolean isTransactionActive = TransactionSynchronizationManager.isActualTransactionActive();
        String transactionName = TransactionSynchronizationManager.getCurrentTransactionName();
        logger.info("UserService::userTransactionalMethod5 is transaction active :{} transactionName:{}", isTransactionActive, transactionName);
    }

    public void asyncCheckSyncMethod() throws InterruptedException, ExecutionException {
        logger.info("UserService::asyncCheckSyncMethod :{}",Thread.currentThread().getName());
        this.asyncCheckAsyncMethod(); // it will use same main Thread since same class proxy not work
        getSelf().asyncCheckAsyncMethod(); // it will use separate thread like transaction

        //For return results
        Future<String> stringFuture = getSelf().asyncCheckAsyncMethodWithResult();
        stringFuture.get(); // it will wait until result came
        logger.info("UserService::asyncCheckSyncMethod -result of asyncCheckAsyncMethod :{}",stringFuture.get());

    }

    @Async
    public void asyncCheckAsyncMethod() {
        logger.info("UserService::asyncCheckAsyncMethod :{}",Thread.currentThread().getName());

    }


    @Async
    public Future<String> asyncCheckAsyncMethodWithResult() throws InterruptedException {
        logger.info("UserService::asyncCheckAsyncMethodWithResult :{}",Thread.currentThread().getName());
        Thread.sleep(5000);
        return new AsyncResult<>("asyncCheckAsyncMethodWithResult");
    }

    public void checkCustomValidations(UserDTO userDTO) {

    }
}
