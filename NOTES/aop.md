AOP helps to intercept methods and allow us to focus on business logic by handling boilerplate and 
reptive code like logging,transaction management,security in a layer without distrubing business method

-re usability, maintainability

@Before - Logs method name and parameters before execution
@AfterReturning - Logs return value after successful execution
@AfterThrowing - Logs exceptions if any occur
@Around - Comprehensive logging with execution time and detailed parameter info
// Around advice combained before and after ,joinPoint.proceed() will be tigger method

@Pointcut - It's an expression, which tells where and advice should be applied
we can express single method or group , based on type etc
we can combain multiple pointcuts

Methods in Aspect called as Advice


Performance Impact of AOP
Short Answer: AOP has a small overhead, but it's usually negligible for most applications. However, it can become costly if used incorrectly.
Typical Overhead:

Proxy creation: 5-15 microseconds per proxied bean (one-time cost at startup)
Method interception: 0.01-0.1 milliseconds per method call
For most business logic: This is less than 1-5% overhead

When AOP Becomes Costly ❌
1. High-Frequency Methods
 2. Complex Logging Logic
3. Too Broad Pointcuts
   // BAD - Intercepts EVERYTHING including getters/setters
   @Around("execution(* com.advance..*(..))")
4. 

✅ Use AOP for:

Security/Authorization
Transaction management
Audit logging (occasional)
Performance monitoring
Caching

❌ Don't use AOP for:

Logging in tight loops
Real-time processing systems
Methods called > 1000 times/second
Simple getters/setters
