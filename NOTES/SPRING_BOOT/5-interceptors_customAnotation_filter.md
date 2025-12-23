# Spring HTTP Interceptors & Filters Guide

## Table of Contents
1. [Request Lifecycle Overview](#request-lifecycle-overview)
2. [HandlerInterceptor Methods](#handlerinterceptor-methods)
3. [Creating and Registering Interceptors](#creating-and-registering-interceptors)
4. [Custom Annotations with Validation](#custom-annotations-with-validation)
5. [Filters vs Interceptors](#filters-vs-interceptors)
6. [Complete Code Examples](#complete-code-examples)

---

## Request Lifecycle Overview

### Complete HTTP Request Flow in Spring MVC

```
Client (Browser/API)
        ↓
   Web Server (Tomcat)
        ↓
   Filter Chain (javax.servlet.Filter)
        ↓
   DispatcherServlet
        ↓
   HandlerInterceptor.preHandle()
        ↓
   Controller Method (@RequestMapping)
        ↓
   HandlerInterceptor.postHandle()
        ↓
   View Rendering / Response Body
        ↓
   HandlerInterceptor.afterCompletion()
        ↓
   Filter Chain (response)
        ↓
   Client receives response
```

### Key Insight

HTTP requests can be intercepted at **3 main places**:

1. **Filters** - Before reaching DispatcherServlet
2. **HandlerInterceptor.preHandle()** - After DispatcherServlet, before Controller
3. **HandlerInterceptor.postHandle()** - After Controller, before view rendering

---

## HandlerInterceptor Methods

`HandlerInterceptor` is a Spring MVC interface that allows you to intercept HTTP requests at different stages.

### Interface Definition

```java
public interface HandlerInterceptor {
    
    boolean preHandle(HttpServletRequest request, 
                     HttpServletResponse response, 
                     Object handler) throws Exception;
    
    void postHandle(HttpServletRequest request, 
                   HttpServletResponse response, 
                   Object handler, 
                   ModelAndView modelAndView) throws Exception;
    
    void afterCompletion(HttpServletRequest request, 
                        HttpServletResponse response, 
                        Object handler, 
                        Exception ex) throws Exception;
}
```

---

### 1. preHandle()

#### When It Executes

- **Before** the controller method is invoked
- **After** handler mapping is resolved
- **First** interception point in Spring MVC layer

#### Method Signature

```java
boolean preHandle(HttpServletRequest request,
                 HttpServletResponse response,
                 Object handler) throws Exception
```

#### Parameters

| Parameter | Description |
|-----------|-------------|
| `request` | HTTP request object |
| `response` | HTTP response object |
| `handler` | The controller method that will handle the request (HandlerMethod) |

#### Return Value

| Value | Behavior |
|-------|----------|
| `true` | Continue request processing → Controller will execute |
| `false` | Stop execution → Controller will **NOT** run |

#### Typical Responsibilities

✅ Authentication / Authorization  
✅ Request validation (headers, parameters)  
✅ Rate limiting  
✅ Logging incoming requests  
✅ Setting request-scoped attributes  
✅ CORS handling  
✅ Request throttling  

#### Example 1: Authentication Check

```java
@Override
public boolean preHandle(HttpServletRequest request,
                        HttpServletResponse response,
                        Object handler) throws Exception {
    
    String authHeader = request.getHeader("Authorization");
    
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write("{\"error\": \"Unauthorized\"}");
        return false;  // Stop processing
    }
    
    // Validate token
    String token = authHeader.substring(7);
    if (!tokenService.isValid(token)) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return false;
    }
    
    return true;  // Continue to controller
}
```

#### Example 2: Rate Limiting

```java
@Override
public boolean preHandle(HttpServletRequest request,
                        HttpServletResponse response,
                        Object handler) throws Exception {
    
    String clientIp = request.getRemoteAddr();
    
    if (rateLimiter.isExceeded(clientIp)) {
        response.setStatus(HttpServletResponse.SC_TOO_MANY_REQUESTS);
        response.getWriter().write("{\"error\": \"Rate limit exceeded\"}");
        return false;
    }
    
    rateLimiter.increment(clientIp);
    return true;
}
```

#### Example 3: Request Logging

```java
@Override
public boolean preHandle(HttpServletRequest request,
                        HttpServletResponse response,
                        Object handler) throws Exception {
    
    long startTime = System.currentTimeMillis();
    request.setAttribute("startTime", startTime);
    
    log.info("Request: {} {} from {}", 
        request.getMethod(), 
        request.getRequestURI(), 
        request.getRemoteAddr());
    
    return true;
}
```

#### Key Points

- ✅ **Can block a request** by returning `false`
- ✅ Ideal place for **security checks**
- ✅ Runs for **every matching request**
- ✅ Access to handler (controller method) information
- ⚠️ Response may not be committed yet

---

### 2. postHandle()

#### When It Executes

- **After** controller method execution
- **Before** view is rendered or response is committed
- **Only if** controller executed successfully

#### Method Signature

```java
void postHandle(HttpServletRequest request,
               HttpServletResponse response,
               Object handler,
               ModelAndView modelAndView) throws Exception
```

#### Parameters

| Parameter | Description |
|-----------|-------------|
| `request` | HTTP request object |
| `response` | HTTP response object |
| `handler` | The controller method that handled the request |
| `modelAndView` | Model and view data (may be null for REST APIs) |

#### Behavior

**Only executes if:**
- Controller method completes successfully
- `preHandle()` returned `true`

**Not called if:**
- `preHandle()` returns `false`
- An exception is thrown in controller
- Using `@ResponseBody` (REST API) - `modelAndView` will be `null`

#### Typical Responsibilities

✅ Modify `ModelAndView` (for traditional MVC)  
✅ Add common response attributes  
✅ Apply response headers  
✅ Logging business-level info  
✅ Response manipulation  

#### Example 1: Add Common Model Attributes

```java
@Override
public void postHandle(HttpServletRequest request,
                      HttpServletResponse response,
                      Object handler,
                      ModelAndView modelAndView) throws Exception {
    
    if (modelAndView != null) {
        // Add server time to all views
        modelAndView.addObject("serverTime", System.currentTimeMillis());
        
        // Add user info to all views
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            modelAndView.addObject("currentUser", auth.getName());
        }
    }
}
```

#### Example 2: Response Headers

```java
@Override
public void postHandle(HttpServletRequest request,
                      HttpServletResponse response,
                      Object handler,
                      ModelAndView modelAndView) throws Exception {
    
    // Add custom headers
    response.setHeader("X-Processed-By", "CustomInterceptor");
    response.setHeader("X-Response-Time", 
        String.valueOf(System.currentTimeMillis()));
}
```

#### Example 3: Business Logging

```java
@Override
public void postHandle(HttpServletRequest request,
                      HttpServletResponse response,
                      Object handler,
                      ModelAndView modelAndView) throws Exception {
    
    if (handler instanceof HandlerMethod) {
        HandlerMethod method = (HandlerMethod) handler;
        
        log.info("Controller: {}.{} executed successfully",
            method.getBeanType().getSimpleName(),
            method.getMethod().getName());
    }
}
```

#### Key Points

- ⚠️ **MVC-specific** - not very useful for REST-only applications
- ❌ **Cannot stop request processing** (void return type)
- ✅ Useful for **view-related concerns**
- ⚠️ **Not called if exception occurs** in controller
- ℹ️ `modelAndView` is `null` for `@ResponseBody` methods

---

### 3. afterCompletion()

#### When It Executes

- **After** the request is fully completed
- **After** view rendering / response writing
- **Always executes**, even if an exception occurs

#### Method Signature

```java
void afterCompletion(HttpServletRequest request,
                    HttpServletResponse response,
                    Object handler,
                    Exception ex) throws Exception
```

#### Parameters

| Parameter | Description |
|-----------|-------------|
| `request` | HTTP request object |
| `response` | HTTP response object (already committed) |
| `handler` | The controller method |
| `ex` | Exception thrown (null if no exception) |

#### Typical Responsibilities

✅ **Cleanup resources** (close connections, files)  
✅ **Performance metrics** (execution time)  
✅ **Auditing** (log completed requests)  
✅ **Exception logging**  
✅ **ThreadLocal cleanup**  

#### Example 1: Performance Monitoring

```java
@Override
public void afterCompletion(HttpServletRequest request,
                           HttpServletResponse response,
                           Object handler,
                           Exception ex) throws Exception {
    
    Long startTime = (Long) request.getAttribute("startTime");
    if (startTime != null) {
        long executionTime = System.currentTimeMillis() - startTime;
        
        log.info("Request completed: {} {} - Status: {} - Time: {}ms",
            request.getMethod(),
            request.getRequestURI(),
            response.getStatus(),
            executionTime);
        
        // Send metrics to monitoring system
        metricsService.recordRequestTime(request.getRequestURI(), executionTime);
    }
}
```

#### Example 2: Exception Logging

```java
@Override
public void afterCompletion(HttpServletRequest request,
                           HttpServletResponse response,
                           Object handler,
                           Exception ex) throws Exception {
    
    if (ex != null) {
        log.error("Request failed: {} {} - Exception: {}",
            request.getMethod(),
            request.getRequestURI(),
            ex.getMessage(),
            ex);
        
        // Send alert
        alertService.notifyError(request.getRequestURI(), ex);
    }
}
```

#### Example 3: ThreadLocal Cleanup

```java
@Override
public void afterCompletion(HttpServletRequest request,
                           HttpServletResponse response,
                           Object handler,
                           Exception ex) throws Exception {
    
    // Clean up ThreadLocal to prevent memory leaks
    RequestContext.clear();
    SecurityContext.clear();
    
    log.debug("ThreadLocal cleaned up for request: {}", request.getRequestURI());
}
```

#### Example 4: Audit Logging

```java
@Override
public void afterCompletion(HttpServletRequest request,
                           HttpServletResponse response,
                           Object handler,
                           Exception ex) throws Exception {
    
    AuditLog auditLog = new AuditLog();
    auditLog.setMethod(request.getMethod());
    auditLog.setUri(request.getRequestURI());
    auditLog.setStatusCode(response.getStatus());
    auditLog.setUserAgent(request.getHeader("User-Agent"));
    auditLog.setTimestamp(LocalDateTime.now());
    auditLog.setSuccess(ex == null);
    
    auditRepository.save(auditLog);
}
```

#### Key Points

- ✅ **Always executes** (guaranteed)
- ✅ **Best place for final logging and cleanup**
- ✅ **Exception details available** via `ex` parameter
- ⚠️ **Response already committed** - cannot modify response
- ✅ Executes even if controller throws exception
- ✅ Executes even if `postHandle()` throws exception

---

## Execution Flow Chart

### Normal Flow (No Exception)

```
preHandle() → return true
    ↓
Controller Method
    ↓
postHandle()
    ↓
View Rendering / @ResponseBody
    ↓
afterCompletion(ex = null)
```

### Exception in Controller

```
preHandle() → return true
    ↓
Controller Method → throws Exception
    ↓
postHandle() ❌ SKIPPED
    ↓
Exception Handling (@ExceptionHandler)
    ↓
afterCompletion(ex = Exception)
```

### preHandle Returns False

```
preHandle() → return false
    ↓
Controller Method ❌ SKIPPED
    ↓
postHandle() ❌ SKIPPED
    ↓
afterCompletion() ❌ SKIPPED
```

---

## Creating and Registering Interceptors

### Step 1: Create Interceptor Class

```java
@Component
public class CustomHttpInterceptor implements HandlerInterceptor {
    
    private static final Logger log = LoggerFactory.getLogger(CustomHttpInterceptor.class);
    
    @Override
    public boolean preHandle(HttpServletRequest request,
                            HttpServletResponse response,
                            Object handler) throws Exception {
        
        log.info("=== preHandle ===");
        log.info("Request URI: {}", request.getRequestURI());
        log.info("Method: {}", request.getMethod());
        
        // Store start time for performance monitoring
        request.setAttribute("startTime", System.currentTimeMillis());
        
        // Authentication check
        String token = request.getHeader("Authorization");
        if (token == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
        
        return true;
    }
    
    @Override
    public void postHandle(HttpServletRequest request,
                          HttpServletResponse response,
                          Object handler,
                          ModelAndView modelAndView) throws Exception {
        
        log.info("=== postHandle ===");
        
        // Add response headers
        response.setHeader("X-Custom-Header", "ProcessedByInterceptor");
    }
    
    @Override
    public void afterCompletion(HttpServletRequest request,
                               HttpServletResponse response,
                               Object handler,
                               Exception ex) throws Exception {
        
        log.info("=== afterCompletion ===");
        
        Long startTime = (Long) request.getAttribute("startTime");
        if (startTime != null) {
            long duration = System.currentTimeMillis() - startTime;
            log.info("Request completed in {}ms", duration);
        }
        
        if (ex != null) {
            log.error("Request failed with exception", ex);
        }
    }
}
```

### Step 2: Register Interceptor

```java
@Configuration
public class WebMvcConfiguration implements WebMvcConfigurer {

    private final CustomHttpInterceptor customHttpInterceptor;
    
    // Constructor injection
    public WebMvcConfiguration(CustomHttpInterceptor customHttpInterceptor) {
        this.customHttpInterceptor = customHttpInterceptor;
    }
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(customHttpInterceptor)
                .addPathPatterns("/**")              // Apply to all paths
                .excludePathPatterns("/login",       // Exclude login
                                   "/register",      // Exclude registration
                                   "/public/**",     // Exclude public APIs
                                   "/health",        // Exclude health check
                                   "/actuator/**");  // Exclude actuator
    }
}
```

### Advanced Registration with Order

```java
@Configuration
public class WebMvcConfiguration implements WebMvcConfigurer {

    @Autowired
    private AuthenticationInterceptor authInterceptor;
    
    @Autowired
    private LoggingInterceptor loggingInterceptor;
    
    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        
        // 1. Rate limiting (first check)
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**")
                .order(1);
        
        // 2. Authentication (second check)
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/public/**")
                .order(2);
        
        // 3. Logging (last, after auth)
        registry.addInterceptor(loggingInterceptor)
                .addPathPatterns("/**")
                .order(3);
    }
}
```

---

## Custom Annotations with Validation

### Annotation Components

#### @Target - Where annotation can be used

```java
@Target({ElementType.METHOD, ElementType.FIELD})
```

| Element Type | Where It Can Be Applied |
|-------------|------------------------|
| `ElementType.METHOD` | On methods |
| `ElementType.FIELD` | On class fields |
| `ElementType.TYPE` | On classes, interfaces, enums |
| `ElementType.PARAMETER` | On method parameters |
| `ElementType.CONSTRUCTOR` | On constructors |
| `ElementType.LOCAL_VARIABLE` | On local variables |
| `ElementType.ANNOTATION_TYPE` | On other annotations |
| `ElementType.PACKAGE` | On packages |

#### @Retention - When annotation is available

```java
@Retention(RetentionPolicy.RUNTIME)
```

| Retention Policy | Availability |
|-----------------|--------------|
| `RetentionPolicy.SOURCE` | Discarded by compiler (e.g., `@Override`) |
| `RetentionPolicy.CLASS` | Stored in .class file, not available at runtime |
| `RetentionPolicy.RUNTIME` | Available at runtime via reflection ✅ |

### Two Approaches for Custom Validation

#### Approach 1: Custom Validator Class (Bean Validation)

**Step 1: Create Custom Annotation**

```java
@Constraint(validatedBy = FirstNameStartsWithValidator.class)
@Target({ElementType.METHOD, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface FirstNameStartsWith {

    // Default value
    char value() default 'P';

    // Error message
    String message() default "First name must start with '{value}'";

    // Validation groups
    Class<?>[] groups() default {};

    // Payload for metadata
    Class<? extends Payload>[] payload() default {};
}
```

**Step 2: Create Validator Implementation**

```java
public class FirstNameStartsWithValidator 
        implements ConstraintValidator<FirstNameStartsWith, String> {

    private char requiredStartChar;

    @Override
    public void initialize(FirstNameStartsWith annotation) {
        this.requiredStartChar = annotation.value();
    }

    @Override
    public boolean isValid(String firstName, ConstraintValidatorContext context) {
        // Null values are valid (use @NotNull separately)
        if (firstName == null) {
            return true;
        }

        // Check if first character matches
        return !firstName.isEmpty() 
            && Character.toLowerCase(firstName.charAt(0)) == Character.toLowerCase(requiredStartChar);
    }
}
```

**Step 3: Use in Entity/DTO**

```java
public class UserDTO {
    
    @FirstNameStartsWith(value = 'J', message = "First name must start with J")
    @NotBlank
    private String firstName;
    
    @Email
    private String email;
    
    // Getters and setters
}
```

**Step 4: Validate in Controller**

```java
@RestController
@RequestMapping("/api/users")
public class UserController {

    @PostMapping
    public ResponseEntity<String> createUser(@Valid @RequestBody UserDTO userDTO) {
        // If validation fails, MethodArgumentNotValidException is thrown
        // Handle with @ControllerAdvice
        return ResponseEntity.ok("User created successfully");
    }
}
```

**Step 5: Global Exception Handler**

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(
            MethodArgumentNotValidException ex) {
        
        Map<String, String> errors = new HashMap<>();
        
        ex.getBindingResult().getFieldErrors().forEach(error -> {
            errors.put(error.getField(), error.getDefaultMessage());
        });
        
        return ResponseEntity.badRequest().body(errors);
    }
}
```

#### Approach 2: AOP-Based Validation

**Step 1: Create Custom Annotation**

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidateFirstName {
    char startsWith() default 'P';
}
```

**Step 2: Create AOP Aspect**

```java
@Aspect
@Component
public class ValidationAspect {
    
    private static final Logger log = LoggerFactory.getLogger(ValidationAspect.class);

    @Around("@annotation(validateFirstName)")
    public Object validateFirstName(ProceedingJoinPoint joinPoint, 
                                   ValidateFirstName validateFirstName) throws Throwable {
        
        // Get method arguments
        Object[] args = joinPoint.getArgs();
        
        for (Object arg : args) {
            if (arg instanceof UserDTO) {
                UserDTO userDTO = (UserDTO) arg;
                String firstName = userDTO.getFirstName();
                
                if (firstName == null || firstName.isEmpty()) {
                    throw new ValidationException("First name is required");
                }
                
                char requiredChar = validateFirstName.startsWith();
                if (Character.toLowerCase(firstName.charAt(0)) != Character.toLowerCase(requiredChar)) {
                    throw new ValidationException(
                        "First name must start with '" + requiredChar + "'"
                    );
                }
            }
        }
        
        // Proceed with method execution
        return joinPoint.proceed();
    }
}
```

**Step 3: Use in Service Method**

```java
@Service
public class UserService {

    @ValidateFirstName(startsWith = 'J')
    public User createUser(UserDTO userDTO) {
        // Validation happens before this method executes
        User user = new User();
        user.setFirstName(userDTO.getFirstName());
        return userRepository.save(user);
    }
}
```

### Comparison: Validator vs AOP

| Aspect | Custom Validator | AOP Approach |
|--------|-----------------|--------------|
| **Validation Point** | Field/Parameter level | Method level |
| **Integration** | Built-in with `@Valid` | Requires AOP setup |
| **Flexibility** | Limited to single field | Can validate across multiple parameters |
| **Error Handling** | Standard validation errors | Custom exception handling |
| **Use Case** | Simple field validation | Complex cross-parameter validation |
| **Best Practice** | ✅ Recommended for standard validation | Use for complex business rules |

---

## Filters vs Interceptors

### Architecture Comparison

```
HTTP Request
    ↓
┌─────────────────────────────────────────┐
│  Filter Chain (Servlet API)            │ ← Filters operate here
│  - SecurityFilter                       │
│  - CorsFilter                          │
│  - LoggingFilter                       │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│  DispatcherServlet                     │ ← Spring MVC entry point
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│  HandlerInterceptor Chain              │ ← Interceptors operate here
│  - preHandle()                         │
│  - Controller                          │
│  - postHandle()                        │
│  - afterCompletion()                   │
└─────────────────────────────────────────┘
    ↓
HTTP Response
```

### Key Differences

| Feature | Filters | HandlerInterceptors |
|---------|---------|---------------------|
| **API** | Servlet API (javax.servlet) | Spring MVC API |
| **Timing** | Before DispatcherServlet | After DispatcherServlet |
| **Access** | Request & Response only | Request, Response, Handler, ModelAndView |
| **Lifecycle** | init(), doFilter(), destroy() | preHandle(), postHandle(), afterCompletion() |
| **Spring Context** | Limited access | Full Spring context access |
| **URL Patterns** | Servlet patterns | Spring MVC patterns |
| **Exception Handling** | Try-catch only | Spring exception handlers |
| **Use Case** | Low-level, servlet concerns | High-level, MVC concerns |

### When to Use Filters

✅ Authentication & Authorization (Security)  
✅ CORS handling  
✅ Request/Response encoding  
✅ Compression  
✅ Request logging (before Spring)  
✅ Rate limiting (early rejection)  
✅ XSS protection  

**Note:** Spring Security operates at the Filter level

### When to Use Interceptors

✅ Controller-specific logic  
✅ Request validation (after routing)  
✅ Model manipulation  
✅ Performance monitoring  
✅ Audit logging (with handler info)  
✅ Business-level concerns  

---

## Complete Code Examples

### Filter Example

```java
@Component
@Order(1)
public class CustomFilter implements Filter {
    
    private static final Logger log = LoggerFactory.getLogger(CustomFilter.class);

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        log.info("CustomFilter initialized");
    }

    @Override
    public void doFilter(ServletRequest request, 
                        ServletResponse response, 
                        FilterChain chain) throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        
        log.info("Filter: Before request - {}", httpRequest.getRequestURI());
        
        // Add custom header
        httpResponse.setHeader("X-Filter-Applied", "true");
        
        // Continue filter chain
        chain.doFilter(request, response);
        
        log.info("Filter: After request - Status: {}", httpResponse.getStatus());
    }

    @Override
    public void destroy() {
        log.info("CustomFilter destroyed");
    }
}
```

### Registering Filter (Alternative Method)

```java
@Configuration
public class FilterConfiguration {

    @Bean
    public FilterRegistrationBean<CustomFilter> loggingFilter() {
        FilterRegistrationBean<CustomFilter> registrationBean = new FilterRegistrationBean<>();
        
        registrationBean.setFilter(new CustomFilter());
        registrationBean.addUrlPatterns("/api/*");
        registrationBean.setOrder(1);
        
        return registrationBean;
    }
}
```

### Complete Interceptor Example with Logging

```java
@Component
@Slf4j
public class RequestLoggingInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                            HttpServletResponse response,
                            Object handler) throws Exception {
        
        long startTime = System.currentTimeMillis();
        request.setAttribute("startTime", startTime);
        request.setAttribute("requestId", UUID.randomUUID().toString());
        
        log.info("[{}] Request started: {} {}",
            request.getAttribute("requestId"),
            request.getMethod(),
            request.getRequestURI());
        
        // Log headers
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            log.debug("Header: {} = {}", headerName, request.getHeader(headerName));
        }
        
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request,
                          HttpServletResponse response,
                          Object handler,
                          ModelAndView modelAndView) throws Exception {
        
        log.info("[{}] Request processed successfully",
            request.getAttribute("requestId"));
    }

    @Override
    public void afterCompletion(HttpServletRequest request,
                               HttpServletResponse response,
                               Object handler,
                               Exception ex) throws Exception {
        
        Long startTime = (Long) request.getAttribute("startTime");
        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;
        
        log.info("[{}] Request completed: {} {} - Status: {} - Duration: {}ms",
            request.getAttribute("requestId"),
            request.getMethod(),
            request.getRequestURI(),
            response.getStatus(),
            executionTime);
        
        if (ex != null) {
            log.error("[{}] Request failed with exception",
                request.getAttribute("requestId"), ex);
        }
    }
}
```

---

## Best Practices

### Filters

1. ✅ Keep filters lightweight
2. ✅ Use `@Order` to control execution order
3. ✅ Always call `chain.doFilter()` unless intentionally blocking
4. ✅ Handle exceptions properly
5. ✅ Use for security and low-level concerns

### Interceptors

1. ✅ Use for business-level concerns
2. ✅ Keep `preHandle()` lightweight (affects all requests)
3. ✅ Use `afterCompletion()` for cleanup and monitoring
4. ✅ Be careful with `postHandle()` - not called on exceptions
5. ✅ Configure path patterns appropriately
6. ✅ Use multiple interceptors with proper ordering

### Custom Annotations

1. ✅ Use standard Bean Validation for field validation
2. ✅ Use AOP for complex method-level validation
3. ✅ Always use `@Retention(RetentionPolicy.RUNTIME)` for runtime checks
4. ✅ Provide meaningful error messages
5. ✅ Document annotation usage with examples

---

## Summary

### Quick Reference

| Need | Use |
|------|-----|
| Early request rejection | **Filter** |
| Security checks | **Filter** (Spring Security) |
| Controller-specific logic | **Interceptor** |
| Performance monitoring | **Interceptor** (`afterCompletion`) |
| Field validation | **Custom Validator** |
| Method-level validation | **AOP** |
| Access to handler info | **Interceptor** |
| Modify model/view | **Interceptor** (`postHandle`) |

### Key Takeaways

1. **Filters** operate at the Servlet level, before Spring MVC
2. **Interceptors** operate at the Spring MVC level, with full context access
3. **Spring Security** operates as a Filter
4. Use **Custom Validators** for standard field validation
5. Use **AOP** for complex business rule validation
6. Always clean up resources in `afterCompletion()`
7. Order matters when using multiple filters/interceptors