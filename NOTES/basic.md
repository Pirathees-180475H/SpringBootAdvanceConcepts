# Basics: Packaging, Spring Boot Layers, Maven Lifecycle, and Checkstyle

## Packaging Types
- JAR (Java Archive): for a single Java application (commonly used for microservices)
- WAR (Web Archive): includes Java + web resources (HTML, JSP, etc.) for full web apps

## Spring Boot Layered Architecture
Controller layer → Service layer → Repository layer

## Maven Default Lifecycle (7 Core Phases)
1. validate — Validates the project structure and configuration (e.g., checks pom.xml, required directories).
2. compile — Compiles the main source code of the project.
3. test — Runs unit tests using a suitable testing framework (e.g., JUnit). Test source code is compiled before execution.
4. package — Packages the compiled code into a distributable format such as a JAR or WAR.
5. verify — Runs additional checks on the package (e.g., integration tests).
6. install — Installs the packaged artifact into the local Maven repository (.m2).
7. deploy — Deploys the artifact to a remote repository for sharing with other projects. (mvn repository or company's repo)

## Extending the Lifecycle with Plugins
You can attach additional tasks to lifecycle phases by declaring plugins under the `<build>` section of the POM.

Example: Run Checkstyle during the validate phase and fail the build on violations.

```xml
<build>
  <plugins>
    <plugin>
      <groupId>org.apache.maven.plugins</groupId>
      <artifactId>maven-checkstyle-plugin</artifactId>
      <version>3.3.1</version>
      <executions>
        <execution>
          <id>validate-checkstyle</id>
          <phase>validate</phase>
          <goals>
            <goal>check</goal>
          </goals>
        </execution>
      </executions>
      <configuration>
        <configLocation>checkstyle.xml</configLocation>
        <encoding>UTF-8</encoding>
        <consoleOutput>true</consoleOutput>
        <failsOnError>true</failsOnError>
      </configuration>
    </plugin>
  </plugins>
</build>
```

### What This Does
- Phase: validate → Checkstyle runs before compilation starts.
- Goal: check → Fails the build if code style violations are found.
- configLocation → Uses checkstyle.xml (typically placed in the project root or `config/checkstyle/`).

mvn compile phase will create target folder with compiled code

### settings.xml
Settings.xml comes with maven install(inside m2) in here we can alter the default m2 location aswell as we can specify remote mvn
repositories such as company's repo

when dependency respolution maven first check in local repository , if not it will download from remote and put in local

@Component
Class-level annotation for automatic component scanning:
java@Component
public class UserService {
private final UserRepository userRepository;

    @Autowired
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
}

Applied directly to classes
Spring automatically detects and registers the bean during component scanning
You don't control the instantiation logic
Best for your own classes where you have full control

@Bean
Method-level annotation used within @Configuration classes:
java@Configuration
public class AppConfig {

    @Bean
    public DataSource dataSource() {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl("jdbc:mysql://localhost/mydb");
        dataSource.setUsername("user");
        dataSource.setPassword("pass");
        return dataSource;
    }
}

Applied to methods that return bean instances
Gives you full control over bean instantiation
Useful for third-party classes you can't modify
Allows complex initialization logic

Key Differences
Control: @Bean gives you complete control over object creation; @Component uses default constructor or autowired constructor
Usage: @Component for your own classes; @Bean for third-party classes or when you need custom instantiation
Location: @Component on the class itself; @Bean on methods inside @Configuration classes
Flexibility: @Bean methods can have parameters (autowired by Spring), perform conditional logic, and create multiple beans from one class
When to Use Which?
Use @Component when:

The class is yours and you want simple auto-detection
Default instantiation is sufficient

Use @Bean when:

Working with third-party libraries
Need complex initialization logic
Want to create multiple beans of the same type with different configurations
Need conditional bean creation

@service,@repositories,@configurations are more specific versions of @component

how spring boot find these beans ? using @componentScan springboot will lock for components, configuration beans which in specified package or sub
package

@springbootApplication contais @componetScan,@EnableAutoConfiguration,@SpringBootConfiguration internally


### Bean Scopes in Spring

Bean Scopes in Spring
Singleton Scope (Default)
One instance per Spring container - the default scope for all beans.
java@Component
@Scope("singleton")  // This is default, so annotation is optional
public class UserService {
// Only ONE instance of this class exists in the Spring container
}
Characteristics:

Spring creates only one instance of the bean
The same instance is shared across the entire application
All requests for this bean return the same object
Created eagerly by default (at application startup)
Stored in Spring container's cache

Example:
java@Autowired
private UserService userService1;

@Autowired
private UserService userService2;

// userService1 == userService2 (same instance)

Prototype Scope
New instance every time the bean is requested.
java@Component
@Scope("prototype")
public class ShoppingCart {
// A NEW instance is created each time this bean is requested
}
Characteristics:

Spring creates a new instance every time the bean is requested
No shared state between instances
Created lazily (only when requested)
Spring doesn't manage the complete lifecycle of prototype beans (no destruction callbacks)

Example:
java@Autowired
private ShoppingCart cart1;

@Autowired
private ShoppingCart cart2;

// cart1 != cart2 (different instances)

Bean Creation Timing
1. Eager Initialization (Default)
   Beans are created when the application starts.
   java@Component
   public class DatabaseService {
   public DatabaseService() {
   System.out.println("DatabaseService created at startup");
   }
   }
   Default behavior:

Singleton beans → Always Eager
Created during application context initialization


2. Lazy Initialization
   Beans are created only when they are actually needed.
   java@Component
   @Lazy
   public class ReportService {
   public ReportService() {
   System.out.println("ReportService created when first used");
   }
   }
   Default behavior:

Prototype beans → Always Lazy
Singleton beans with @Lazy → Lazy


Bean Creation Rules Summary
Bean TypeDefault CreationCan Override?SingletonEager (at startup)Yes, with @LazyPrototypeLazy (when needed)Cannot be eagerSingleton + @LazyLazy (when needed)N/A

 
### bean life cycle

Application start -> IOC container start -> Construct Beans -> Inject Dependencies into constructed beans
->@PostConstruct will run -> use the bean -> @PreDistroy -> bean distroyed

### Anotations
@Contoller+@ResponseBody =  @RestContoller
@RequestMapping(path="/x",method=RequestMethod.GET) = @GetMapping(path ="/x")
@InitBinder//used to format the request data
@JsonProperty - to map data and DTO  if have diffrent names
ResponseEntity<DATA> - Consider as http response(status, header and body) 
  (if @RestContoller it will internally handled, if @Contoller we have to return responseEntity or have to add @ResponseBody)

@ConditionalProperty(prefix="keyX",value="valueX",havingValue="valueOfX") - conditionally create beans
this keyX.valueX need to be set in application.yml
//add advanctage,Disadvantage here

### Dependecy Injection
Spring Dependency Injection Complete Guide
What is Dependency Injection?
Dependency Injection (DI) is a design pattern where objects receive their dependencies from an external source rather than creating them internally.
Without DI (Tight Coupling)
javapublic class UserService {
private UserRepository repository = new UserRepository(); // ❌ Creates own dependency

    public User getUser(Long id) {
        return repository.findById(id);
    }
}
Problems:

Tight coupling between classes
Hard to test (can't mock UserRepository)
Hard to change implementation
UserService controls lifecycle of UserRepository

With DI (Loose Coupling)
java@Service
public class UserService {
private final UserRepository repository;

    @Autowired  // ✅ Dependency injected by Spring
    public UserService(UserRepository repository) {
        this.repository = repository;
    }
    
    public User getUser(Long id) {
        return repository.findById(id);
    }
}
Benefits:

Loose coupling
Easy to test (can inject mocks)
Easy to swap implementations
Spring manages lifecycle

injection types
->constructor injection(no null pointer, fully resolved dependecies, testing is easy),
in testing no need of @Autowired dependencies we can easily give them in constructor as mocks
Order mockOrder = Mockito.mock(Order.class);
this.user= new User(mockOrder) like that insted of @Autowired Order order
disadvantage-> constructor became huge

Setter injection, 
Field Injection -> (DisAdvantage:Can't be used with immutable fields, can't have final variables)
Field injeection null pointer
Why NullPointerException Occurs with @Component and @Autowired
Scenario Description
@Component
public class User {

    @Autowired
    private Order order;

    public void processOrder() {
        order.process();   // NullPointerException
    }
}

User x = new User();
x.processOrder();

Problem

order is null, resulting in a NullPointerException.

Root Cause (Key Concept)

Spring performs dependency injection only for beans it creates and manages.

When you do:

User x = new User();


You are:

Creating the object manually

Bypassing the Spring container

Skipping the dependency injection lifecycle

As a result:

@Autowired is never executed

order remains null

Correct Way to Use @Component Beans
Let Spring Create and Inject the Bean
@Component
public class User {

    private final Order order;

    public User(Order order) {
        this.order = order;
    }

    public void processOrder() {
        order.process();
    }
}

@Autowired
private User user;

user.processOrder();  // Works correctly


OR

ApplicationContext context =
new AnnotationConfigApplicationContext(AppConfig.class);

User user = context.getBean(User.class);
user.processOrder();  // Works correctly

Why Constructor Injection Fixes This

Dependencies are injected at object creation time

Prevents creation of invalid objects

Makes misuse (new User()) obvious and discouraged

Ensures order is never null

Key Takeaways

@Component works only when Spring manages the object

@Autowired does not work with new

Field injection hides dependencies and causes runtime failures

Constructor injection prevents this class of errors

Interview-Ready Explanation

The NullPointerException occurs because the object is instantiated using new, bypassing the Spring container. Since Spring is not managing the bean, dependency injection does not occur, leaving the @Autowired field uninitialized.



Circular dependecy A->B->A
1 can remove by code refactor
2 or Together with @Lazy anotation
User
{
  @Lazy - it will not initailize Order even it marked as @Autowired, this lazy only initialize when needed, before that it will use some proxies
  @Autowired
  Address address
}
3.PostConstructor to resolve Circular dependecy
Circular Dependency: User ↔ Address
Problem Scenario (Circular Dependency)
@Component
public class User {

    private final Address address;

    public User(Address address) {
        this.address = address;
    }
}

@Component
public class Address {

    private final User user;

    public Address(User user) {
        this.user = user;
    }
}

What Happens

Spring tries to create User

User needs Address

Address needs User

BeanCurrentlyInCreationException is thrown

Constructor injection cannot resolve circular dependencies.

Solution 1: Using @Lazy
How @Lazy Works

Defers bean initialization until it is actually needed

Breaks the immediate circular reference

Example Using @Lazy
@Component
public class User {

    private final Address address;

    public User(@Lazy Address address) {
        this.address = address;
    }
}

@Component
public class Address {

    private final User user;

    public Address(User user) {
        this.user = user;
    }
}

Explanation

User receives a lazy proxy for Address

Address is created only when accessed

Circular dependency is resolved

Solution 2: Using @PostConstruct
When to Use

When circular dependency exists due to initialization logic

Allows delayed wiring after bean creation

Example Using @PostConstruct
@Component
public class User {

    @Autowired
    private Address address;

    @PostConstruct
    public void init() {
        address.setUser(this);
    }
}

@Component
public class Address {

    private User user;

    public void setUser(User user) {
        this.user = user;
    }
}

Explanation

Spring creates both beans first

@PostConstruct runs after dependency injection

Circular reference is established manually post-initialization

Comparison
Approach	When to Use	Trade-offs
@Lazy	Simple circular dependency	Introduces proxies, delayed init
@PostConstruct	Initialization-time dependency	Field injection, manual wiring

### Multiple types of same bean
@Primary and @Qualifier in Spring

When multiple beans of the same type exist in the Spring context, Spring cannot decide which one to inject and throws a NoUniqueBeanDefinitionException.
@Primary and @Qualifier are used to resolve this ambiguity.

Problem Scenario (Multiple Beans)
public interface NotificationService {
void send(String message);
}

@Component
public class EmailNotificationService implements NotificationService {
public void send(String message) {
System.out.println("Email sent");
}
}

@Component
public class SmsNotificationService implements NotificationService {
public void send(String message) {
System.out.println("SMS sent");
}
}


Injecting without clarification:

@Autowired
private NotificationService notificationService;


❌ Results in:

NoUniqueBeanDefinitionException

@Primary
Purpose

Marks one bean as the default choice

Used when a single implementation is preferred most of the time

Example
@Component
@Primary
public class EmailNotificationService implements NotificationService {
}

@Autowired
private NotificationService notificationService;

Behavior

Spring injects the primary bean

No qualifier needed unless overridden

Limitations

Only one primary bean per type

Cannot dynamically choose implementation

@Qualifier
Purpose

Explicitly specifies which bean to inject

Used when multiple implementations are required

Example
@Component("emailService")
public class EmailNotificationService implements NotificationService {
}

@Component("smsService")
public class SmsNotificationService implements NotificationService {
}

@Autowired
@Qualifier("smsService")
private NotificationService notificationService;

Behavior

Spring injects the bean matching the qualifier name

Overrides @Primary

@Primary vs @Qualifier
Aspect	@Primary	@Qualifier
Purpose	Default bean	Explicit bean selection
Usage location	Bean definition	Injection point
Overrides other	No	Yes (overrides @Primary)
Best for	Common default	Specific use cases
Combined Usage Example
@Component
@Primary
public class EmailNotificationService implements NotificationService {
}

@Component("smsService")
public class SmsNotificationService implements NotificationService {
}

@Autowired
@Qualifier("smsService")
private NotificationService notificationService;


➡ Even though EmailNotificationService is @Primary, Spring injects SMS because @Qualifier has higher priority.

Best Practices

Use @Primary

### Scops

One instance per Spring IoC container - The same bean instance is shared across the entire application.
userService1.incrementCounter();
userService2.incrementCounter();
// Both reference the SAME instance
System.out.println("userService1 counter: " + userService1.getCounter());
System.out.println("userService2 counter: " + userService2.getCounter());
System.out.println("Same instance? " + (userService1 == userService2));
//Output
UserService constructor called (only once at startup)
userService1 counter: 2
userService2 counter: 2
Same instance? true

Characteristics
PropertyValueInstancesOne per containerCreation TimeEager (at startup) unless @LazyShared StateYes - all injections share same instanceThread SafetyYou must ensure thread safetyDestruction@PreDestroy called on shutdownDefaultYes
When to Use Singleton
✅ Good for:
Stateless services (no instance variables that change)
Repository classes
Configuration classes
Utility classes
Controllers (usually stateless)

❌ Bad for:
Stateful objects (objects with changing instance variables)
User-specific data
Request-specific data

Prototype Scope
Definition
New instance every time the bean is requested from the container.

Property Value
Instances  New instance each request
Creation Time Lazy (when requested)
Shared StateNo - each instance independent
Thread SafetyEach 
instance is isolated
Destruction @PreDestroy NOT called by Spring

✅ Good for:

Stateful objects (objects with changing state)
User-specific objects (shopping carts, user sessions)
Command objects (one per request/operation)
Objects with mutable state

❌ Bad for:

Stateless services
Objects with expensive creation
Objects requiring @PreDestroy cleanup


Request Scope (Web Only)
Definition
One instance per HTTP request - A new bean is created for each HTTP request
A same bean in there for an request,
for new request new bean will be created

note: B(scope request) used in A(scope singleTon) -> When A's Initaliaztion
B wont't be in IOC because B is only created when a request came, so application will fail to start
Solution: mark B as @Scope(value='request',proxyMode=ScopedProxyMode.TRAGET_CLASS), so a B's proxy will 
be created when A's initailation


Session Scope (Web Only)
Definition
One instance per HTTP session - A new bean is created for each user session
in here also use ->@Scope(value='session',proxyMode=ScopedProxyMode.TRAGET_CLASS)

Application Scope
if rare cases , multiple IOC's are running Application Scope used to share same object accross multiple IOCS
super version of singleton

