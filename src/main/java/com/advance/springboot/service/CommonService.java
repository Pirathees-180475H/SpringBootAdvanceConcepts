package com.advance.springboot.service;

import com.advance.springboot.dto.JwtLoginRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

@Service
public class CommonService {
    private static final Logger logger = LoggerFactory.getLogger(CommonService.class);

    public void callReflection() throws NoSuchMethodException, InvocationTargetException,
            IllegalAccessException, NoSuchFieldException, InstantiationException {

        logger.info("Method: callReflection");

        // Obtain the Class object at runtime
        Class jwtLoginRequestClass = JwtLoginRequest.class;

        // Create a new instance using reflection
        // (Reflection can modify only this specific instance, not all instances)
        Object jwtLoginRequestObject = jwtLoginRequestClass.newInstance();

        // List all declared methods and fields of the class
        logger.info("Method: callReflection Class: JwtLoginRequestClass : Methods :{}",
                jwtLoginRequestClass.getDeclaredMethods());
        logger.info("Method: callReflection Class: JwtLoginRequestClass : Fields :{}",
                jwtLoginRequestClass.getDeclaredFields());

        // Invoke a public setter method using reflection
        Method setNameMethod = jwtLoginRequestClass.getMethod("setUsername", String.class);
        setNameMethod.invoke(jwtLoginRequestObject, "pirathees");

        // Access and modify a private field using reflection
        Field password = jwtLoginRequestClass.getDeclaredField("password");
        password.setAccessible(true); // Override private access modifier
        password.set(jwtLoginRequestObject, "kamal");

        // Reflection changes apply only to the instance used above
        // A new object created normally will NOT have those values
        JwtLoginRequest request = new JwtLoginRequest();
        logger.info("Method: callReflection : UserName:{} PassWord {}",
                request.getUsername(), request.getPassword());
    }
}
