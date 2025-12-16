package com.advance.springboot.aop;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
public class UserLoggingAOP {

    private static final Logger logger = LoggerFactory.getLogger(UserLoggingAOP.class);

    // Pointcut only for UserService
   // @Pointcut("execution(* com.advance.springboot.service.UserService.*(..))")
    //removed tem to avoid logs
    public void userServiceLayer() {}

    // Before advice
    @Before("userServiceLayer()")
    public void logBefore(JoinPoint joinPoint) {
        String methodName = joinPoint.getSignature().toShortString();
        logger.info("==> Method: {} | Parameters: {}", methodName, Arrays.toString(joinPoint.getArgs()));
    }

    // After returning advice
    @AfterReturning(pointcut = "userServiceLayer()", returning = "result")
    public void logAfterReturning(JoinPoint joinPoint, Object result) {
        String methodName = joinPoint.getSignature().toShortString();
        logger.info("<== Method: {} | Returned: {}", methodName, result);
    }

    // Around advice combained before and after ,joinPoint.proceed() will be tigger method - logs execution time and full details
    @Around("userServiceLayer()")
    public Object logAround(ProceedingJoinPoint joinPoint) throws Throwable {
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        logger.info("╔═══════════════════════════════════════════════════════");
        logger.info("║ Class: {}", className);
        logger.info("║ Method: {}", methodName);
        logger.info("║ Parameters: {}", Arrays.toString(args));

        // Log each parameter with its type
        for (int i = 0; i < args.length; i++) {
            if (args[i] != null) {
                logger.info("║   Param[{}]: {} = {}", i, args[i].getClass().getSimpleName(), args[i]);
            } else {
                logger.info("║   Param[{}]: null", i);
            }
        }

        long startTime = System.currentTimeMillis();
        Object result = null;

        try {
            // Proceed with actual method execution
            result = joinPoint.proceed();
            long timeTaken = System.currentTimeMillis() - startTime;
            logger.info("║ Result: {}", result);
            logger.info("║ Execution Time: {} ms", timeTaken);
            logger.info("╚═══════════════════════════════════════════════════════");

            return result;
        } catch (Throwable throwable) {
            long timeTaken = System.currentTimeMillis() - startTime;
            logger.error("║ Exception: {}", throwable.getMessage());
            logger.error("║ Execution Time: {} ms", timeTaken);
            logger.error("╚═══════════════════════════════════════════════════════");
            throw throwable;
        }
    }
}
