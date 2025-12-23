# Java Reflection - Complete Guide

## What is Reflection?

**Reflection** is a powerful feature in Java that allows a program to **examine and modify its own structure and behavior at runtime**. With reflection, you can:

- Inspect classes, interfaces, fields, and methods at runtime
- Create new instances of classes
- Access and modify field values (even private ones)
- Invoke methods dynamically
- Access metadata about program elements

Think of reflection as giving your program a "mirror" to look at itself while it's running.

---

## What Can We Do With Reflection?

### 1. **Examine Class Structure**
- Get all fields (variables) in a class
- Get all methods in a class
- Get constructors
- Get annotations
- Get superclass and interfaces
- Get modifiers (public, private, static, etc.)

### 2. **Dynamic Object Creation**
- Create objects without using the `new` keyword
- Instantiate classes whose names are determined at runtime

### 3. **Access and Modify Fields**
- Read field values
- Modify field values (even private fields)

### 4. **Invoke Methods Dynamically**
- Call methods without knowing their names at compile time
- Invoke private methods

### 5. **Bypass Access Restrictions**
- Access private constructors, fields, and methods
- Break encapsulation (this is controversial!)

---

## How Reflection Works

### The Class Object

When you compile a Java class, the **JVM creates a special `Class` object** for each class at runtime. This `Class` object contains all metadata about that class:

- Field names and types
- Method names, return types, and parameters
- Constructors
- Annotations
- Modifiers (public, private, static, final, etc.)

### Three Ways to Get a Class Object

```java
// Method 1: Using Class.forName() - requires fully qualified class name
Class birdClass = Class.forName("com.example.Bird");

// Method 2: Using .class literal
Class birdClass = Bird.class;

// Method 3: Using getClass() on an object instance
Bird birdObj = new Bird();
Class birdClass = birdObj.getClass();
```

---

## Accessing Class Information (Metadata Only)

### Getting Fields

```java
// Get all PUBLIC fields (including inherited from Object)
Field[] publicFields = birdClass.getFields();

// Get all fields (public + private) ONLY from Bird class
Field[] allFields = birdClass.getDeclaredFields();

// Example usage
for (Field field : allFields) {
    System.out.println("Field: " + field.getName());
    System.out.println("Type: " + field.getType());
    System.out.println("Modifiers: " + Modifier.toString(field.getModifiers()));
}
```

### Getting Methods

```java
// Get all PUBLIC methods (including inherited from Object class)
Method[] publicMethods = birdClass.getMethods();

// Get all methods (public + private) ONLY from Bird class
Method[] allMethods = birdClass.getDeclaredMethods();

// Example usage
for (Method method : allMethods) {
    System.out.println("Method: " + method.getName());
    System.out.println("Return Type: " + method.getReturnType());
    System.out.println("Parameters: " + Arrays.toString(method.getParameterTypes()));
}
```

### Getting Constructors

```java
// Get all public constructors
Constructor[] constructors = birdClass.getConstructors();

// Get all constructors (public + private)
Constructor[] allConstructors = birdClass.getDeclaredConstructors();
```

---

## Invoking Methods Dynamically

### Invoking Public Methods

```java
public class Bird {
    public void fly() {
        System.out.println("Bird is flying");
    }
    
    public void sing(String song, int times) {
        for (int i = 0; i < times; i++) {
            System.out.println("Singing: " + song);
        }
    }
}

// Get the method - specify method name and parameter types
Method flyMethod = birdClass.getMethod("fly");
Method singMethod = birdClass.getMethod("sing", String.class, int.class);

// Create an instance
Bird bird = new Bird();

// Invoke the methods
flyMethod.invoke(bird);  // No parameters
singMethod.invoke(bird, "Tweet", 3);  // With parameters
```

### Invoking Private Methods

```java
public class Bird {
    private void secretMethod(int value, String text) {
        System.out.println("Secret: " + text + " - " + value);
    }
}

// Get the private method
Method secretMethod = birdClass.getDeclaredMethod("secretMethod", int.class, String.class);

// Make it accessible (bypass private modifier)
secretMethod.setAccessible(true);

// Create instance and invoke
Bird bird = new Bird();
secretMethod.invoke(bird, 42, "Hidden");
```

---

## Accessing and Modifying Fields

### Accessing Public Fields

```java
public class Bird {
    public String name = "Sparrow";
}

Field nameField = birdClass.getField("name");
Bird bird = new Bird();

// Get field value
String value = (String) nameField.get(bird);
System.out.println("Name: " + value);

// Set field value
nameField.set(bird, "Eagle");
System.out.println("New Name: " + bird.name);
```

### Accessing Private Fields

```java
public class Bird {
    private int age = 5;
}

Field ageField = birdClass.getDeclaredField("age");
ageField.setAccessible(true);  // Bypass private modifier

Bird bird = new Bird();

// Get private field value
int age = (int) ageField.get(bird);
System.out.println("Age: " + age);

// Modify private field value
ageField.set(bird, 10);
```

---

## How Reflection Breaks Encapsulation

### Example 1: Accessing Private Methods

```java
public class BankAccount {
    private double balance = 1000.0;
    
    private void deductFees(double amount) {
        balance -= amount;
        System.out.println("Fees deducted: $" + amount);
    }
    
    public double getBalance() {
        return balance;
    }
}

public class ReflectionBreakEncapsulation {
    public static void main(String[] args) throws Exception {
        BankAccount account = new BankAccount();
        System.out.println("Initial Balance: $" + account.getBalance());
        
        // Access private method using reflection
        Method deductFeesMethod = BankAccount.class.getDeclaredMethod("deductFees", double.class);
        deductFeesMethod.setAccessible(true);
        
        // Invoke private method - bypassing encapsulation!
        deductFeesMethod.invoke(account, 500.0);
        
        System.out.println("Balance after unauthorized deduction: $" + account.getBalance());
        // Output: Balance after unauthorized deduction: $500.0
    }
}
```

**Explanation:** The `deductFees()` method was intentionally made private to prevent external access, but reflection allows us to call it anyway, breaking the intended encapsulation.

---

## How Reflection Breaks Singleton Pattern

The Singleton pattern ensures only one instance of a class exists by making the constructor private.

### Singleton Implementation

```java
public class DatabaseConnection {
    private static DatabaseConnection instance;
    
    // Private constructor prevents external instantiation
    private DatabaseConnection() {
        System.out.println("DatabaseConnection created");
    }
    
    public static DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }
}
```

### Breaking Singleton with Reflection

```java
public class BreakSingleton {
    public static void main(String[] args) throws Exception {
        // Get the singleton instance normally
        DatabaseConnection instance1 = DatabaseConnection.getInstance();
        System.out.println("Instance 1: " + instance1.hashCode());
        
        // Break singleton using reflection
        Constructor<DatabaseConnection> constructor = 
            DatabaseConnection.class.getDeclaredConstructor();
        
        // Make private constructor accessible
        constructor.setAccessible(true);
        
        // Create new instance - breaking singleton!
        DatabaseConnection instance2 = constructor.newInstance();
        System.out.println("Instance 2: " + instance2.hashCode());
        
        // Verify they are different objects
        System.out.println("Are they same? " + (instance1 == instance2));
        // Output: false - Singleton is broken!
    }
}
```

**Output:**
```
DatabaseConnection created
Instance 1: 123456789
DatabaseConnection created
Instance 2: 987654321
Are they same? false
```

**Explanation:** Reflection allows us to access the private constructor and create multiple instances, completely defeating the purpose of the Singleton pattern.

---

## Real-World Use Cases for Reflection

### 1. **Unit Testing Frameworks (JUnit, TestNG)**
Testing private methods for code coverage:

```java
@Test
public void testPrivateMethod() throws Exception {
    Calculator calc = new Calculator();
    
    Method privateMethod = Calculator.class.getDeclaredMethod("complexCalculation", int.class);
    privateMethod.setAccessible(true);
    
    int result = (int) privateMethod.invoke(calc, 10);
    assertEquals(100, result);
}
```

### 2. **Dependency Injection Frameworks (Spring, Guice)**
Injecting dependencies into private fields:

```java
// Spring uses reflection to inject dependencies
public class UserService {
    @Autowired
    private UserRepository userRepository;  // Private field injection
}
```

### 3. **ORM Frameworks (Hibernate, JPA)**
Mapping database columns to private fields:

```java
@Entity
public class User {
    @Id
    private Long id;
    
    @Column
    private String username;  // Hibernate uses reflection to set these
}
```

### 4. **Serialization Libraries (Jackson, Gson)**
Converting objects to JSON and vice versa:

```java
public class Person {
    private String name;
    private int age;
}

// Jackson uses reflection to access private fields
ObjectMapper mapper = new ObjectMapper();
String json = mapper.writeValueAsString(person);
```

### 5. **Plugin Architectures**
Loading classes dynamically at runtime:

```java
String pluginClassName = config.getPluginClass();
Class<?> pluginClass = Class.forName(pluginClassName);
Plugin plugin = (Plugin) pluginClass.newInstance();
```

---

## Complete Working Example

```java
import java.lang.reflect.*;

public class Bird {
    public String species = "Sparrow";
    private int age = 2;
    
    public Bird() {
        System.out.println("Bird created");
    }
    
    private Bird(String species, int age) {
        this.species = species;
        this.age = age;
        System.out.println("Private constructor called");
    }
    
    public void fly() {
        System.out.println(species + " is flying");
    }
    
    public void eat(String food, int quantity) {
        System.out.println(species + " eating " + quantity + " " + food);
    }
    
    private void sleep(int hours) {
        System.out.println(species + " sleeping for " + hours + " hours");
    }
}

public class ReflectionDemo {
    public static void main(String[] args) throws Exception {
        // 1. Get Class object
        Class<Bird> birdClass = Bird.class;
        System.out.println("Class Name: " + birdClass.getName());
        System.out.println("\n" + "=".repeat(50) + "\n");
        
        // 2. Get all fields
        System.out.println("ALL FIELDS (public + private):");
        Field[] fields = birdClass.getDeclaredFields();
        for (Field field : fields) {
            System.out.println("  - " + field.getName() + 
                             " (Type: " + field.getType().getSimpleName() + ")");
        }
        System.out.println("\n" + "=".repeat(50) + "\n");
        
        // 3. Get all methods
        System.out.println("ALL METHODS (public + private):");
        Method[] methods = birdClass.getDeclaredMethods();
        for (Method method : methods) {
            System.out.print("  - " + method.getName() + "(");
            Class<?>[] params = method.getParameterTypes();
            for (int i = 0; i < params.length; i++) {
                System.out.print(params[i].getSimpleName());
                if (i < params.length - 1) System.out.print(", ");
            }
            System.out.println(")");
        }
        System.out.println("\n" + "=".repeat(50) + "\n");
        
        // 4. Create instance using public constructor
        Bird bird = birdClass.newInstance();
        System.out.println("\n" + "=".repeat(50) + "\n");
        
        // 5. Invoke public method without parameters
        Method flyMethod = birdClass.getMethod("fly");
        flyMethod.invoke(bird);
        
        // 6. Invoke public method with parameters
        Method eatMethod = birdClass.getMethod("eat", String.class, int.class);
        eatMethod.invoke(bird, "seeds", 10);
        System.out.println("\n" + "=".repeat(50) + "\n");
        
        // 7. Invoke PRIVATE method
        System.out.println("Invoking PRIVATE method:");
        Method sleepMethod = birdClass.getDeclaredMethod("sleep", int.class);
        sleepMethod.setAccessible(true);
        sleepMethod.invoke(bird, 8);
        System.out.println("\n" + "=".repeat(50) + "\n");
        
        // 8. Access and modify PRIVATE field
        System.out.println("Accessing PRIVATE field:");
        Field ageField = birdClass.getDeclaredField("age");
        ageField.setAccessible(true);
        System.out.println("Original age: " + ageField.get(bird));
        ageField.set(bird, 5);
        System.out.println("Modified age: " + ageField.get(bird));
        System.out.println("\n" + "=".repeat(50) + "\n");
        
        // 9. Use PRIVATE constructor
        System.out.println("Creating object with PRIVATE constructor:");
        Constructor<Bird> privateConstructor = 
            birdClass.getDeclaredConstructor(String.class, int.class);
        privateConstructor.setAccessible(true);
        Bird eagle = privateConstructor.newInstance("Eagle", 10);
        System.out.println("Created: " + eagle.species);
    }
}
```

**Output:**
```
Class Name: Bird

==================================================

ALL FIELDS (public + private):
  - species (Type: String)
  - age (Type: int)

==================================================

ALL METHODS (public + private):
  - fly()
  - eat(String, int)
  - sleep(int)

==================================================

Bird created

==================================================

Sparrow is flying
Sparrow eating 10 seeds

==================================================

Invoking PRIVATE method:
Sparrow sleeping for 8 hours

==================================================

Accessing PRIVATE field:
Original age: 2
Modified age: 5

==================================================

Creating object with PRIVATE constructor:
Private constructor called
Created: Eagle
```

---

## Disadvantages of Reflection

### 1. **Performance Overhead**
Reflection is significantly slower than direct code because:
- JVM cannot optimize reflective calls
- Type checking happens at runtime
- Additional lookups and validations required

```java
// Direct call - Fast
bird.fly();

// Reflective call - Slower (can be 10-100x slower)
Method method = birdClass.getMethod("fly");
method.invoke(bird);
```

### 2. **Breaks Encapsulation**
- Violates the principle of information hiding
- Can access and modify private members
- Makes code harder to maintain and debug

### 3. **Security Risks**
- Can bypass security checks
- May not work with SecurityManager enabled
- Can expose sensitive internal implementation

### 4. **Breaks OOP Principles**
- Violates encapsulation
- Makes singleton pattern ineffective
- Allows breaking of immutability

### 5. **Compile-Time Safety Lost**
```java
// Compile-time error - caught immediately
bird.nonExistentMethod();

// Runtime error - only discovered when code runs
Method method = birdClass.getMethod("nonExistentMethod");
method.invoke(bird);  // Throws NoSuchMethodException at runtime
```

### 6. **Code Complexity**
- More verbose and harder to read
- Requires exception handling
- Difficult to debug

### 7. **Maintenance Issues**
- Refactoring becomes risky
- IDEs cannot reliably find reflective usages
- Method/field names as strings are error-prone

---

## When to Use Reflection

**Use reflection when:**
- Building frameworks or libraries (Spring, Hibernate)
- Writing testing frameworks (JUnit)
- Implementing serialization/deserialization
- Creating plugin systems
- Analyzing code structure (documentation generators)

**Avoid reflection when:**
- Performance is critical
- Direct access is possible
- It can be solved with interfaces or design patterns
- Working on security-sensitive code

---

## Best Practices

1. **Cache reflection objects** - Don't repeatedly look up methods/fields
2. **Handle exceptions properly** - Reflection throws many checked exceptions
3. **Use sparingly** - Only when absolutely necessary
4. **Document why** - Explain why reflection is needed
5. **Consider alternatives** - Use interfaces, dependency injection, or design patterns first
6. **Test thoroughly** - Reflective code is harder to debug

---

## Summary

Reflection is a powerful but dangerous tool:

| Pros | Cons |
|------|------|
| Dynamic class loading | Slow performance |
| Framework development | Breaks encapsulation |
| Flexible code | Security risks |
| Testing private methods | Runtime errors |
| Plugin architectures | Complex code |

Use reflection judiciously and only when the benefits outweigh the costs!

---

## Quick Reference Table

| Task | Method | Access Level |
|------|--------|--------------|
| Get all public fields | `getFields()` | Public only (+ inherited) |
| Get all fields | `getDeclaredFields()` | Public + Private (class only) |
| Get all public methods | `getMethods()` | Public only (+ inherited) |
| Get all methods | `getDeclaredMethods()` | Public + Private (class only) |
| Get public constructors | `getConstructors()` | Public only |
| Get all constructors | `getDeclaredConstructors()` | Public + Private |
| Invoke method | `method.invoke(obj, args)` | Based on method access |
| Access private member | `member.setAccessible(true)` | Bypasses access control |
| Get field value | `field.get(obj)` | Based on field access |
| Set field value | `field.set(obj, value)` | Based on field access |

---

**End of Document**

*Generated for Java Reflection Learning*