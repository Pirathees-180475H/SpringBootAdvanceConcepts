# Spring Boot Thread Pools & Async Processing Guide

## 1. What Is a Thread Pool?

A **thread pool** is a collection of reusable threads used to execute tasks efficiently.

### How It Works

1. Tasks are placed into a **waiting queue**
2. Available threads pick tasks from the queue
3. After completing a task, threads remain alive and wait for new tasks
4. No need to create/destroy threads repeatedly (expensive operations)

### Behavior Summary

| Condition | Action |
|-----------|--------|
| Threads available | Task executes immediately |
| All threads busy | Task goes to queue |
| Queue full + threads < maxPoolSize | New threads are created |
| Queue full + threads == maxPoolSize | Rejection policy applies |

---

## 2. Thread Pool Parameters Explained

### Core Parameters

1. **corePoolSize** (Minimum Threads)
2. **maximumPoolSize** (Maximum Threads)
3. **queueCapacity** (Task Queue Size)
4. **keepAliveTime** (Idle Thread Lifetime)
5. **rejectionPolicy** (Overflow Handler)

### 1. corePoolSize (Minimum Threads)

- Minimum number of threads kept alive
- Threads are created on demand
- Remain alive even when idle (by default)
- Always maintained in the pool

### 2. maximumPoolSize (Maximum Threads)

- Maximum number of threads allowed in the pool
- New threads are created **only when the queue is full**
- Extra threads (beyond corePoolSize) are called "excess threads"

### 3. queueCapacity (Task Queue Size)

- Holds waiting tasks when all core threads are busy
- **Queue must be full** before creating threads beyond corePoolSize
- Common implementations: `LinkedBlockingQueue`, `ArrayBlockingQueue`

### 4. keepAliveTime

- Time **excess threads** (> corePoolSize) stay alive when idle
- After this time, excess threads are terminated
- Core threads usually stay alive indefinitely
- Can be configured to allow core thread timeout

### 5. rejectionPolicy

Determines what happens when:
- Queue is full **AND**
- Active threads == maximumPoolSize

#### Common Policies

| Policy | Behavior |
|--------|----------|
| **AbortPolicy** (default) | Throws `RejectedExecutionException` |
| **CallerRunsPolicy** | Caller thread runs the task (slows down submission) |
| **DiscardPolicy** | Silently drops the task |
| **DiscardOldestPolicy** | Drops oldest task in queue, retries submission |

---

## 3. Async Annotations

### @EnableAsync

Enables asynchronous method execution in Spring.

```java
@Configuration
@EnableAsync
public class AsyncConfig {
    // Configuration
}
```

**Placement**: Usually on a `@Configuration` class or main application class

### @Async

Executes the annotated method in a separate thread.

```java
@Async
public void processOrder(Order order) {
    // Runs in separate thread
    // Does not block the caller
}
```

**Key Points**:
- Does not block the caller thread
- Returns immediately to caller
- Actual execution happens in background thread

---

## 4. Two Distinct Thread Domains in Spring Boot

In a Spring Boot application, there are **two independent thread sources**:

| Thread Source | Created By | Purpose |
|--------------|------------|---------|
| **Web server threads** | Tomcat/Jetty/Undertow | Handle HTTP requests |
| **Application threads** | Spring / JVM | Background & internal work |

### Important: These Are Independent!

- Web server threads ≠ Application threads
- Different pools, different purposes
- No automatic sharing between them

---

## 5. Web Server Threads (Tomcat)

### Characteristics

- Created and managed by **Tomcat** (embedded web server)
- Thread name pattern: `http-nio-8080-exec-*`
- Used **only** for HTTP request handling
- One request → one Tomcat thread
- Thread exists until response is sent

### Execution Flow

```
HTTP Request
    ↓
Tomcat Thread
    ↓
Controller
    ↓
Service
    ↓
Repository
    ↓
Response
```

> **Important**: Your application does not create these threads. Tomcat manages them.

### Default Configuration

- Default thread pool size: **~200 threads**
- Configurable via `application.properties`:

```properties
server.tomcat.threads.max=200
server.tomcat.threads.min-spare=10
```

---

## 6. Application Threads

Application threads are created **only when needed** for:

### Use Cases

1. **Asynchronous work** (`@Async`)
2. **Scheduled tasks** (`@Scheduled`)
3. **Message consumers** (Kafka, JMS, RabbitMQ)
4. **Database connection pool** housekeeping
5. **JVM internal threads** (Garbage Collection, JIT compilation, etc.)

### Key Point

If you don't use `@Async` or scheduled tasks, your application may have **zero custom application threads** (besides JVM internals).

---

## 7. Typical Production Setup

### Architecture

```
Tomcat Thread Pool (≈ 200 threads)
        ↓
  Spring Controllers
        ↓
    Service Layer
        ↓
  @Async → Application Thread Pool (10–50 threads)
```

### Why Offload Work?

If work is **not offloaded** to async threads:

❌ Tomcat threads get blocked  
❌ Requests queue up  
❌ Throughput drops  
❌ System may slow down or crash  

### When to Use Async

✅ Long-running operations (email sending, file processing)  
✅ Non-critical background tasks  
✅ External API calls  
✅ Heavy computations  

---

## 8. Responsibility Split (Important Concept)

### Clear Separation

| Responsibility | Owner |
|----------------|-------|
| **Request-handling threads** | Tomcat (Web Server) |
| **Async/scheduled/background threads** | Application (Spring) |

### Key Takeaway

- Tomcat provides request-handling threads automatically
- Application must explicitly configure threads for async work
- These thread pools are **independent** and serve different purposes

---

## 9. Default Executor Behavior for @Async

### Case 1: No @EnableAsync

```java
@Async  // ❌ IGNORED
public void sendEmail() {
    // Runs on calling thread (usually Tomcat thread)
}
```

**Result**: `@Async` is completely ignored, method runs synchronously

### Case 2: @EnableAsync but NO Executor Configured

```java
@Configuration
@EnableAsync  // ✅ Enabled
public class AsyncConfig {
    // ❌ No executor bean defined
}
```

**What happens**: Spring uses `SimpleAsyncTaskExecutor`

#### SimpleAsyncTaskExecutor Behavior

```
@Async
    ↓
SimpleAsyncTaskExecutor
    ↓
new Thread() per call
```

**Characteristics**:
- ❌ Creates a **new thread** for every task
- ❌ No pooling
- ❌ No queue
- ❌ Unlimited thread creation
- ⚠️ **Dangerous for production!**

**Why dangerous?**
- Can create thousands of threads
- Leads to `OutOfMemoryError`
- No backpressure mechanism
- No resource control

---

## 10. Important Correction (Very Common Misconception)

### ❌ MYTH

"Spring Boot automatically configures a safe thread pool for `@Async`"

### ✅ REALITY

- Spring Boot does **NOT** automatically configure a safe bounded thread pool for `@Async`
- There is **no default** `ThreadPoolTaskExecutor` with limits
- If you do nothing, Spring falls back to `SimpleAsyncTaskExecutor`
- **This is by design** (to avoid making assumptions about your requirements)

### What You Must Do

Always explicitly configure a proper thread pool executor when using `@Async` in production.

---

## 11. Proper Async Thread Pool Configuration

### Recommended Configuration

Spring Boot automatically uses a bean named **`taskExecutor`** as the default executor for `@Async`.

```java
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "taskExecutor")  // ← Special bean name
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        
        executor.setCorePoolSize(5);          // Minimum threads
        executor.setMaxPoolSize(10);          // Maximum threads
        executor.setQueueCapacity(100);       // Waiting tasks
        executor.setKeepAliveSeconds(60);     // Excess thread lifetime
        executor.setThreadNamePrefix("Async-"); // Thread naming
        executor.setRejectionPolicy(new ThreadPoolExecutor.CallerRunsPolicy());
        
        executor.initialize();
        return executor;
    }
}
```

### Benefits

✅ No need to specify executor name in `@Async`  
✅ Safe, bounded, production-ready  
✅ Prevents thread explosion  
✅ Provides backpressure via queue  

### Usage

```java
@Async  // ← Automatically uses "taskExecutor"
public void sendEmail(String to, String subject) {
    // Runs in thread pool
}
```

---

## 12. Multiple Executors (Advanced)

You can define multiple executors for different purposes:

```java
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "emailExecutor")
    public Executor emailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("Email-");
        executor.initialize();
        return executor;
    }

    @Bean(name = "reportExecutor")
    public Executor reportExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(3);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("Report-");
        executor.initialize();
        return executor;
    }
}
```

### Specify Executor in @Async

```java
@Async("emailExecutor")
public void sendEmail(String to, String subject) {
    // Uses emailExecutor thread pool
}

@Async("reportExecutor")
public void generateReport(Long reportId) {
    // Uses reportExecutor thread pool
}
```

---

## 13. Common Interview Questions & Pitfalls

### @Async Proxy Behavior (Same as @Transactional)

Like transactions, `@Async` also needs to be in a **different class** for proxying to work.

#### ❌ Problem: Internal Calls Not Intercepted

```java
@Service
public class OrderService {
    
    public void processOrder(Order order) {
        // Internal call - @Async IGNORED!
        sendNotification(order);  // ❌ Runs synchronously
    }
    
    @Async
    public void sendNotification(Order order) {
        // This won't run async when called internally
    }
}
```

#### ✅ Solution 1: Separate Class

```java
@Service
public class OrderService {
    @Autowired
    private NotificationService notificationService;
    
    public void processOrder(Order order) {
        // External call - @Async WORKS!
        notificationService.sendNotification(order);  // ✅ Runs async
    }
}

@Service
public class NotificationService {
    @Async
    public void sendNotification(Order order) {
        // Runs in separate thread
    }
}
```

#### ✅ Solution 2: Self-Injection

```java
@Service
public class OrderService {
    @Autowired
    private OrderService self;  // Self-inject to get proxy
    
    public void processOrder(Order order) {
        // Call through proxy - @Async WORKS!
        self.sendNotification(order);  // ✅ Runs async
    }
    
    @Async
    public void sendNotification(Order order) {
        // Runs in separate thread
    }
}
```

### @Async Method Requirements

#### ❌ Private Methods Don't Work

```java
@Async
private void sendEmail() {  // ❌ IGNORED
    // AOP cannot intercept private methods
}
```

#### ✅ Must Be Public

```java
@Async
public void sendEmail() {  // ✅ WORKS
    // AOP can intercept public methods
}
```

**Reason**: AOP (including `@Async`) works only on public methods because Spring creates proxies that cannot intercept private methods.

---

## 14. @Transactional + @Async Interactions

### Scenario 1: @Transactional Calls @Async

```java
@Service
public class OrderService {
    @Autowired
    private NotificationService notificationService;
    
    @Transactional
    public void processOrder(Order order) {
        orderRepository.save(order);
        // Async method runs in DIFFERENT thread
        notificationService.sendEmail(order);  // Separate transaction
    }
}

@Service
public class NotificationService {
    @Async
    @Transactional
    public void sendEmail(Order order) {
        // Runs in separate thread
        // Has its OWN transaction (not parent's)
    }
}
```

**Result**: Async method runs in a **different thread**, with its **own transaction** (not under parent transaction).

### Scenario 2: @Transactional + @Async on Same Method

```java
@Transactional
@Async
public void processOrder(Order order) {
    // Runs in separate thread
    // Creates a NEW transaction (not participating with any parent)
}
```

**Result**: Method runs asynchronously with a **new, separate transaction**.

---

## 15. Returning Values from @Async Methods

### Using Future<T>

```java
@Service
public class AsyncService {
    
    @Async
    public Future<String> asyncCheckAsyncMethodWithResult() {
        // Simulate long-running task
        Thread.sleep(2000);
        return new AsyncResult<>("Processing complete");
    }
}

@Service
public class CallerService {
    @Autowired
    private AsyncService asyncService;
    
    public void callAsync() throws Exception {
        // Non-blocking call
        Future<String> future = asyncService.asyncCheckAsyncMethodWithResult();
        
        // Do other work...
        
        // Block and wait for result
        String result = future.get();  // Main thread waits here
        System.out.println(result);
    }
}
```

### Using CompletableFuture<T> (Modern Approach)

```java
@Async
public CompletableFuture<String> processDataAsync() {
    // Long-running operation
    String result = performHeavyComputation();
    return CompletableFuture.completedFuture(result);
}

// Usage
CompletableFuture<String> future = asyncService.processDataAsync();
future.thenAccept(result -> {
    System.out.println("Result: " + result);
});
```

---

## 16. Error Handling in @Async Methods

### Case 1: Return Type Present (Future/CompletableFuture)

Wrap `future.get()` in try-catch in the calling thread:

```java
public void callAsyncWithErrorHandling() {
    try {
        Future<String> future = asyncService.processData();
        String result = future.get();  // May throw ExecutionException
    } catch (ExecutionException e) {
        // Handle exception from async method
        Throwable cause = e.getCause();
        log.error("Async method failed: {}", cause.getMessage());
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        log.error("Async call interrupted");
    }
}
```

### Case 2: No Return Type (void)

#### Option 1: Try-Catch Inside Async Method

```java
@Async
public void sendEmail(String to, String subject) {
    try {
        emailService.send(to, subject);
    } catch (Exception e) {
        log.error("Failed to send email: {}", e.getMessage());
        // Handle error (retry, alert, etc.)
    }
}
```

#### Option 2: Global Exception Handler

Spring Boot provides `AsyncUncaughtExceptionHandler` for handling uncaught exceptions in `@Async` methods.

```java
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("Async-");
        executor.initialize();
        return executor;
    }

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return new CustomAsyncExceptionHandler();
    }
}

public class CustomAsyncExceptionHandler implements AsyncUncaughtExceptionHandler {
    
    private static final Logger log = LoggerFactory.getLogger(CustomAsyncExceptionHandler.class);
    
    @Override
    public void handleUncaughtException(Throwable ex, Method method, Object... params) {
        log.error("Async method '{}' threw exception: {}", 
            method.getName(), 
            ex.getMessage());
        log.error("Method parameters: {}", Arrays.toString(params));
        
        // Custom handling: send alert, retry, log to database, etc.
    }
}
```

**Usage**:

```java
@Async
public void processOrder(Order order) {
    // If exception occurs and not caught, 
    // CustomAsyncExceptionHandler.handleUncaughtException() is called
    throw new RuntimeException("Processing failed");
}
```

---

## 17. Best Practices Summary

### Configuration

✅ Always explicitly configure `ThreadPoolTaskExecutor` for production  
✅ Use bean name `taskExecutor` for default executor  
✅ Set appropriate pool sizes based on workload  
✅ Configure rejection policy (prefer `CallerRunsPolicy` for backpressure)  
✅ Use meaningful thread name prefixes for debugging  

### Code Design

✅ Put `@Async` methods in separate classes (or use self-injection)  
✅ Keep `@Async` methods public  
✅ Use `Future` or `CompletableFuture` for methods that return values  
✅ Implement proper error handling  
✅ Use appropriate executor for different types of tasks  

### Performance

✅ Don't use `@Async` for very short operations (overhead not worth it)  
✅ Monitor thread pool metrics (active threads, queue size)  
✅ Adjust pool sizes based on monitoring data  
✅ Use separate executors for CPU-bound vs I/O-bound tasks  

### Monitoring

✅ Log thread pool statistics periodically  
✅ Set up alerts for queue saturation  
✅ Monitor rejection count  
✅ Track async method execution time  

---

## 18. Common Pitfalls to Avoid

| Pitfall | Issue | Solution |
|---------|-------|----------|
| No executor configuration | Uses `SimpleAsyncTaskExecutor` | Always configure `ThreadPoolTaskExecutor` |
| Internal method calls | `@Async` ignored | Move to separate class or use self-injection |
| Private methods | AOP cannot intercept | Use public methods only |
| No error handling | Silent failures | Implement `AsyncUncaughtExceptionHandler` |
| Oversized thread pools | Resource exhaustion | Size appropriately (usually 10-50 threads) |
| Undersized queue | Frequent rejections | Balance queue size with thread count |
| Blocking operations in Tomcat threads | Poor throughput | Offload to async threads |

---

## Conclusion

Proper async configuration is crucial for building scalable Spring Boot applications. Remember:

1. **Always configure a bounded thread pool** for production
2. **Understand the separation** between web server and application threads
3. **Follow AOP rules** for `@Async` to work correctly
4. **Implement proper error handling** for async methods
5. **Monitor and tune** thread pool parameters based on actual workload

With these practices, you'll build robust, scalable applications that efficiently handle concurrent workloads.