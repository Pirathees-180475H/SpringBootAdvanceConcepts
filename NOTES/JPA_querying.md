# JPA Querying Complete Guide

## Table of Contents
- [Derived Queries](#derived-queries)
- [JPQL Queries](#jpql-queries)
- [N+1 Problem](#n1-problem)
- [Named Queries](#named-queries)
- [Native Queries](#native-queries)
- [Criteria API](#criteria-api)
- [Specifications](#specifications)

---

## NOTE
1. Derived queries allow JPA to auto-generate SQL based on repository method names.
2. Due to limitations with complex querying, JPQL using @Query was introduced.
3. Native queries run directly on the database and bypass JPA entity lifecycle management.
4. To support dynamic queries while retaining JPA features, the Criteria API was introduced.
5. Spring Data JPA Specifications simplify Criteria API usage by reducing boilerplate and improving readability.

## Derived Queries

Derived queries are method names that Spring Data JPA automatically parses and converts into SQL queries.

### How It Works

Spring Data JPA uses a class called **`PartTree`** to parse method names and generate actual queries for JDBC.

### Basic Examples

```java
public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    // SELECT * FROM person WHERE first_name = ?
    List<Person> findByFirstName(String firstName);
    
    // SELECT * FROM person WHERE last_name = ?
    List<Person> findByLastName(String lastName);
    
    // SELECT * FROM person WHERE first_name = ? AND last_name = ?
    List<Person> findByFirstNameAndLastName(String firstName, String lastName);
    
    // SELECT * FROM person WHERE age > ?
    List<Person> findByAgeGreaterThan(Integer age);
    
    // SELECT * FROM person WHERE email LIKE ?
    List<Person> findByEmailContaining(String email);
    
    // SELECT * FROM person WHERE first_name = ? OR last_name = ?
    List<Person> findByFirstNameOrLastName(String firstName, String lastName);
    
    // SELECT * FROM person WHERE age BETWEEN ? AND ?
    List<Person> findByAgeBetween(Integer startAge, Integer endAge);
    
    // SELECT * FROM person ORDER BY first_name ASC
    List<Person> findByLastNameOrderByFirstNameAsc(String lastName);
}
```

### Supported Keywords

| Keyword | Example | SQL Equivalent |
|---------|---------|----------------|
| `And` | `findByFirstNameAndLastName` | `WHERE first_name = ? AND last_name = ?` |
| `Or` | `findByFirstNameOrLastName` | `WHERE first_name = ? OR last_name = ?` |
| `Is`, `Equals` | `findByFirstName`, `findByFirstNameIs` | `WHERE first_name = ?` |
| `Between` | `findByAgeBetween` | `WHERE age BETWEEN ? AND ?` |
| `LessThan` | `findByAgeLessThan` | `WHERE age < ?` |
| `LessThanEqual` | `findByAgeLessThanEqual` | `WHERE age <= ?` |
| `GreaterThan` | `findByAgeGreaterThan` | `WHERE age > ?` |
| `GreaterThanEqual` | `findByAgeGreaterThanEqual` | `WHERE age >= ?` |
| `After` | `findByCreatedDateAfter` | `WHERE created_date > ?` |
| `Before` | `findByCreatedDateBefore` | `WHERE created_date < ?` |
| `IsNull` | `findByEmailIsNull` | `WHERE email IS NULL` |
| `IsNotNull`, `NotNull` | `findByEmailIsNotNull` | `WHERE email IS NOT NULL` |
| `Like` | `findByFirstNameLike` | `WHERE first_name LIKE ?` |
| `NotLike` | `findByFirstNameNotLike` | `WHERE first_name NOT LIKE ?` |
| `StartingWith` | `findByFirstNameStartingWith` | `WHERE first_name LIKE ?%` |
| `EndingWith` | `findByFirstNameEndingWith` | `WHERE first_name LIKE %?` |
| `Containing` | `findByFirstNameContaining` | `WHERE first_name LIKE %?%` |
| `OrderBy` | `findByAgeOrderByFirstNameAsc` | `ORDER BY first_name ASC` |
| `Not` | `findByAgeNot` | `WHERE age <> ?` |
| `In` | `findByAgeIn(Collection<Integer> ages)` | `WHERE age IN (?)` |
| `NotIn` | `findByAgeNotIn(Collection<Integer> ages)` | `WHERE age NOT IN (?)` |
| `True` | `findByActiveTrue` | `WHERE active = true` |
| `False` | `findByActiveFalse` | `WHERE active = false` |
| `IgnoreCase` | `findByFirstNameIgnoreCase` | `WHERE UPPER(first_name) = UPPER(?)` |

### Pagination and Sorting

Derived queries support **paging** and **sorting** using `Pageable` and `Sort` classes.

#### Using Sort

```java
public interface PersonRepository extends JpaRepository<Person, Integer> {
    List<Person> findByLastName(String lastName, Sort sort);
}

// Usage
Sort sort = Sort.by("firstName").ascending();
List<Person> persons = personRepository.findByLastName("Doe", sort);

// Multiple field sorting (order matters!)
Sort multiSort = Sort.by("lastName").ascending()
                      .and(Sort.by("firstName").descending())
                      .and(Sort.by("age").ascending());
List<Person> sortedPersons = personRepository.findByLastName("Doe", multiSort);
```

#### Using Pageable

```java
public interface PersonRepository extends JpaRepository<Person, Integer> {
    Page<Person> findByLastName(String lastName, Pageable pageable);
}

// Usage
Pageable pageable = PageRequest.of(0, 10, Sort.by("firstName").ascending());
Page<Person> page = personRepository.findByLastName("Doe", pageable);

System.out.println("Total Elements: " + page.getTotalElements());
System.out.println("Total Pages: " + page.getTotalPages());
System.out.println("Current Page: " + page.getNumber());
System.out.println("Page Size: " + page.getSize());
List<Person> content = page.getContent();
```

### Limitations of Derived Queries

❌ **Cannot handle complex joins**
❌ **Cannot handle complex queries with subqueries**
❌ **Method names become very long for complex conditions**
❌ **Limited flexibility**

**Example of impractical derived query:**
```java
// This becomes unreadable!
List<Person> findByFirstNameAndLastNameAndAgeGreaterThanAndEmailContainingOrderByCreatedDateDesc(
    String firstName, String lastName, Integer age, String email);
```

**Solution:** Use `@Query`, Criteria API, or Specifications for complex queries.

---

## JPQL Queries

**JPQL (Java Persistence Query Language)** is an object-oriented query language that works on **entities** rather than database tables.

### Key Differences: SQL vs JPQL

| Feature | SQL | JPQL |
|---------|-----|------|
| **Target** | Database tables | JPA Entities |
| **Column Names** | Table column names | Entity field names |
| **Joins** | Requires `ON` clause | No `ON` needed (JPA knows mappings) |
| **Case Sensitive** | No (usually) | Yes (for entity and field names) |

### Basic JPQL Examples

```java
public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    // Simple query
    @Query("SELECT p FROM Person p WHERE p.firstName = :firstName")
    List<Person> findByFirstNameJPQL(@Param("firstName") String firstName);
    
    // Multiple conditions
    @Query("SELECT p FROM Person p WHERE p.firstName = :firstName AND p.age > :age")
    List<Person> findByNameAndAge(@Param("firstName") String firstName, @Param("age") Integer age);
    
    // Using LIKE
    @Query("SELECT p FROM Person p WHERE p.email LIKE %:domain")
    List<Person> findByEmailDomain(@Param("domain") String domain);
    
    // Ordering
    @Query("SELECT p FROM Person p WHERE p.lastName = :lastName ORDER BY p.firstName ASC")
    List<Person> findByLastNameSorted(@Param("lastName") String lastName);
    
    // Count query
    @Query("SELECT COUNT(p) FROM Person p WHERE p.age > :age")
    Long countByAgeGreaterThan(@Param("age") Integer age);
    
    // Using positional parameters (not recommended)
    @Query("SELECT p FROM Person p WHERE p.firstName = ?1 AND p.lastName = ?2")
    List<Person> findByFullName(String firstName, String lastName);
}
```

### JPQL with Joins

**No `ON` clause needed** because JPA already knows the relationships!

```java
@Entity
public class Person {
    @Id
    private Integer id;
    private String name;
    
    @OneToMany(mappedBy = "person")
    private List<Visit> visits;
}

@Entity
public class Visit {
    @Id
    private Long id;
    private boolean haveDecease;
    
    @ManyToOne
    @JoinColumn(name = "person_id")
    private Person person;
}

public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    // JPQL Join (no ON clause needed!)
    @Query("SELECT p FROM Person p JOIN p.visits v WHERE v.haveDecease = true")
    List<Person> findPersonsWithDecease();
    
    // Left Join
    @Query("SELECT p FROM Person p LEFT JOIN p.visits v WHERE p.name = :name")
    List<Person> findPersonWithVisits(@Param("name") String name);
    
    // Join with multiple conditions
    @Query("SELECT p FROM Person p JOIN p.visits v WHERE p.age > :age AND v.isHealthy = true")
    List<Person> findHealthyPersonsAboveAge(@Param("age") Integer age);
}
```

**Generated SQL (simplified):**
```sql
-- For: SELECT p FROM Person p JOIN p.visits v WHERE v.haveDecease = true
SELECT p.* 
FROM person p 
INNER JOIN visit v ON v.person_id = p.id 
WHERE v.have_decease = true
```

### Returning Custom DTOs from JPQL

You can return DTOs directly from queries using constructor expressions:

```java
// DTO class
public class PersonSummaryDTO {
    private String name;
    private Long visitCount;
    
    // Constructor matching query
    public PersonSummaryDTO(String name, Long visitCount) {
        this.name = name;
        this.visitCount = visitCount;
    }
    
    // Getters and setters
}

public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    // Return DTO directly - use fully qualified class name!
    @Query("SELECT new com.example.dto.PersonSummaryDTO(p.name, COUNT(v)) " +
           "FROM Person p LEFT JOIN p.visits v " +
           "GROUP BY p.name")
    List<PersonSummaryDTO> getPersonSummaries();
    
    // Another DTO example
    @Query("SELECT new com.example.dto.PersonSummaryDTO(p.name, COUNT(v)) " +
           "FROM Person p LEFT JOIN p.visits v " +
           "WHERE p.age > :age " +
           "GROUP BY p.name " +
           "HAVING COUNT(v) > :minVisits")
    List<PersonSummaryDTO> getActivePersons(@Param("age") Integer age, 
                                            @Param("minVisits") Long minVisits);
}
```

### @Modifying Annotation

**Why @Modifying?**

`@Query` by default expects **SELECT** queries. For **INSERT**, **UPDATE**, or **DELETE** operations, you must use `@Modifying`.

#### Basic Delete Example

```java
public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    @Modifying
    @Transactional // Required for modifying queries
    @Query("DELETE FROM Person p WHERE p.id = :id")
    int deleteByIdCustom(@Param("id") Integer id);
    
    @Modifying
    @Transactional
    @Query("UPDATE Person p SET p.name = :name WHERE p.id = :id")
    int updatePersonName(@Param("id") Integer id, @Param("name") String name);
}
```

#### Understanding Transactions with @Modifying

**Scenario 1: Parent Method Has @Transactional**

```java
@Service
public class PersonService {
    
    @Autowired
    private PersonRepository personRepository;
    
    @Transactional
    public void deletePerson(Integer id) {
        logger.info("Person Service: deletePerson");
        
        // Load person into persistence context
        Person person = personRepository.findById(id).get();
        logger.info("Person before delete: {}", System.identityHashCode(person));
        
        // Call custom delete
        personRepository.deleteByIdCustom(id);
        // Delete is NOT committed yet (still in parent transaction)
        
        // Try to find person again
        Person personAfterDelete = personRepository.findById(id).get();
        // Entity is STILL in Persistence Context (not committed yet)
        logger.info("Person after delete: {}", System.identityHashCode(personAfterDelete));
        // Both hash codes will be SAME - same object reference!
        
        // Delete is committed when this method ends
    }
}
```

**What happens:**
1. Person loaded into Persistence Context (PC)
2. Delete executed but NOT committed (parent transaction still active)
3. `findById()` returns the cached entity from PC
4. Delete finally committed when `@Transactional` method ends

**Repository method:**
```java
@Modifying
// No @Transactional here - uses parent transaction
@Query("DELETE FROM Person p WHERE p.id = :id")
int deleteByIdCustom(@Param("id") Integer id);
```

---

**Scenario 2: Parent Method Does NOT Have @Transactional**

```java
@Service
public class PersonService {
    
    @Autowired
    private PersonRepository personRepository;
    
    // No @Transactional here!
    public void deletePersonWithoutTransactional(Integer id) {
        logger.info("Person Service: deletePersonWithoutTransactional");
        
        // Load person into persistence context
        Person person = personRepository.findById(id).get();
        logger.info("Person before delete: {}", System.identityHashCode(person));
        
        // Call delete with its own transaction
        personRepository.deleteByIdCustomTransactional(id);
        // Delete is COMMITTED immediately (has its own transaction)
        
        // Try to find person again
        Person personAfterDelete = personRepository.findById(id).get();
        // Entity is STILL in Persistence Context (cached)!
        logger.info("Person after delete: {}", System.identityHashCode(personAfterDelete));
        // Both hash codes will be SAME - returns stale cached object!
        
        // This is WRONG - returns deleted entity from cache!
    }
}
```

**Problem:** Even though the entity is deleted from the database, it's still in the Persistence Context cache.

**Solution:** Use `clearAutomatically` and `flushAutomatically`

```java
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Transactional
@Query("DELETE FROM Person p WHERE p.id = :id")
int deleteByIdCustomTransactional(@Param("id") Integer id);
```

**Now it works correctly:**
```java
public void deletePersonWithoutTransactional(Integer id) {
    Person person = personRepository.findById(id).get();
    
    personRepository.deleteByIdCustomTransactional(id);
    // Entity is deleted AND cleared from Persistence Context
    
    Person personAfterDelete = personRepository.findById(id).get();
    // Throws EntityNotFoundException - entity is gone!
}
```

#### @Modifying Parameters Explained

```java
@Modifying(
    flushAutomatically = true,  // Flush pending changes before executing
    clearAutomatically = true   // Clear Persistence Context after executing
)
```

| Parameter | Description | When to Use |
|-----------|-------------|-------------|
| `flushAutomatically` | Flushes all pending changes to DB before executing the query | When you have unsaved changes in PC |
| `clearAutomatically` | Clears Persistence Context after query execution | When parent method doesn't have `@Transactional` |

**Best Practice:**
- If parent method has `@Transactional`: Just use `@Modifying`
- If parent method doesn't have `@Transactional`: Use `@Modifying(flushAutomatically = true, clearAutomatically = true)` with `@Transactional` on repository method

---

## N+1 Problem

The **N+1 problem** is a performance anti-pattern where:
- **1 query** loads parent entities
- **N additional queries** load related entities (one query per parent)

### Example of N+1 Problem

```java
@Entity
public class Order {
    @Id
    private Long id;
    
    private String orderNumber;
    
    @OneToMany(mappedBy = "order", fetch = FetchType.LAZY)
    private List<OrderItem> items;
}

@Entity
public class OrderItem {
    @Id
    private Long id;
    
    private String product;
    
    @ManyToOne
    private Order order;
}

// Service method
public void processOrders() {
    List<Order> orders = orderRepository.findAll();  // 1 query
    
    for (Order order : orders) {
        // Each getItems() triggers a separate query!
        int itemCount = order.getItems().size();     // N queries (one per order)
        System.out.println("Order " + order.getId() + " has " + itemCount + " items");
    }
}
```

**Generated SQL:**
```sql
-- 1st query
SELECT * FROM orders;  -- Returns 100 orders

-- Then N queries (one for each order)
SELECT * FROM order_item WHERE order_id = 1;
SELECT * FROM order_item WHERE order_id = 2;
SELECT * FROM order_item WHERE order_id = 3;
...
SELECT * FROM order_item WHERE order_id = 100;

-- Total: 101 queries! (1 + 100)
```

### Solution 1: JOIN FETCH

**JOIN FETCH** loads parent and children in a **single query**.

```java
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    @Query("SELECT o FROM Order o JOIN FETCH o.items")
    List<Order> findAllWithItems();
    
    // With WHERE clause
    @Query("SELECT o FROM Order o JOIN FETCH o.items WHERE o.status = :status")
    List<Order> findByStatusWithItems(@Param("status") String status);
}

// Usage
public void processOrders() {
    List<Order> orders = orderRepository.findAllWithItems();  // 1 query only!
    
    for (Order order : orders) {
        int itemCount = order.getItems().size();  // No additional queries!
        System.out.println("Order " + order.getId() + " has " + itemCount + " items");
    }
}
```

**Generated SQL:**
```sql
-- Single query with JOIN
SELECT o.*, oi.* 
FROM orders o 
INNER JOIN order_item oi ON oi.order_id = o.id;
```

✅ **Result:** 1 query instead of 101!

#### Multiple JOIN FETCH

```java
@Entity
public class Person {
    @Id
    private Integer id;
    
    @OneToMany(mappedBy = "person")
    private List<Visit> visits;
    
    @OneToOne
    private Address address;
}

@Query("SELECT p FROM Person p " +
       "JOIN FETCH p.visits " +
       "JOIN FETCH p.address " +
       "WHERE p.name = :name")
Person findPersonWithVisitsAndAddress(@Param("name") String name);
```

### Solution 2: @BatchSize

`@BatchSize` loads related entities in **batches** instead of one-by-one.

```java
@Entity
public class Order {
    @Id
    private Long id;
    
    @OneToMany(mappedBy = "order")
    @BatchSize(size = 10)  // Load 10 at a time
    private List<OrderItem> items;
}

// Usage
public void processOrders() {
    List<Order> orders = orderRepository.findAll();  // 1 query
    
    for (Order order : orders) {
        int itemCount = order.getItems().size();  // Batched queries
    }
}
```

**Generated SQL (for 100 orders):**
```sql
-- 1st query
SELECT * FROM orders;

-- Batched queries (10 at a time)
SELECT * FROM order_item WHERE order_id IN (1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
SELECT * FROM order_item WHERE order_id IN (11, 12, 13, 14, 15, 16, 17, 18, 19, 20);
...
SELECT * FROM order_item WHERE order_id IN (91, 92, 93, 94, 95, 96, 97, 98, 99, 100);

-- Total: 11 queries (1 + 10 batches)
```

✅ **Result:** 11 queries instead of 101!

### Solution 3: @EntityGraph

`@EntityGraph` is a more flexible alternative to JOIN FETCH.

```java
@Entity
@NamedEntityGraph(
    name = "Order.items",
    attributeNodes = @NamedAttributeNode("items")
)
public class Order {
    @Id
    private Long id;
    
    @OneToMany(mappedBy = "order")
    private List<OrderItem> items;
}

public interface OrderRepository extends JpaRepository<Order, Long> {
    
    @EntityGraph(value = "Order.items", type = EntityGraph.EntityGraphType.FETCH)
    List<Order> findAll();
    
    // Or define inline
    @EntityGraph(attributePaths = {"items"})
    List<Order> findByStatus(String status);
    
    // Multiple relationships
    @EntityGraph(attributePaths = {"items", "customer", "shippingAddress"})
    List<Order> findAllWithDetails();
}
```

**EntityGraph Types:**

| Type | Description |
|------|-------------|
| `FETCH` | Only loads specified attributes (ignores default fetch type) |
| `LOAD` | Loads specified attributes + attributes with EAGER fetch type |

**Comparison: JOIN FETCH vs @EntityGraph**

| Feature | JOIN FETCH | @EntityGraph |
|---------|-----------|--------------|
| **Definition** | In JPQL query | As annotation |
| **Flexibility** | Per query | Reusable |
| **Type Safety** | String-based | Type-safe |
| **Multiple queries** | Need separate methods | One method, multiple graphs |

### Solution 4: Filter Parents, Then Load Children

Load only necessary parents first, then load their children:

```java
@Service
public class OrderService {
    
    public void processRecentOrders() {
        // 1. Filter parents first
        List<Order> recentOrders = orderRepository
            .findByCreatedDateAfter(LocalDate.now().minusDays(7));
        
        if (recentOrders.isEmpty()) {
            return; // No need to load items
        }
        
        // 2. Load children for filtered parents only
        List<Long> orderIds = recentOrders.stream()
            .map(Order::getId)
            .collect(Collectors.toList());
        
        // One query to load all items
        List<OrderItem> items = orderItemRepository.findByOrderIdIn(orderIds);
        
        // 3. Manually associate (or use Map for efficiency)
        // Process your data...
    }
}
```

### Summary: N+1 Solutions

| Solution | Queries | Best For | Drawback |
|----------|---------|----------|----------|
| **JOIN FETCH** | 1 | Always loading children | Cartesian product with multiple collections |
| **@BatchSize** | 1 + (N/batchSize) | Sometimes loading children | Still multiple queries |
| **@EntityGraph** | 1 | Flexible loading strategy | Requires configuration |
| **Manual filtering** | 2-3 | Complex logic | More code |

---

## Named Queries

**Named Queries** allow you to define JPQL queries once and reuse them throughout your application.

### Defining Named Queries

#### On Entity Class

```java
@Entity
@NamedQuery(
    name = "Person.findByFirstName",
    query = "SELECT p FROM Person p WHERE p.firstName = :firstName"
)
@NamedQueries({
    @NamedQuery(
        name = "Person.findByAge",
        query = "SELECT p FROM Person p WHERE p.age = :age"
    ),
    @NamedQuery(
        name = "Person.findByLastName",
        query = "SELECT p FROM Person p WHERE p.lastName = :lastName ORDER BY p.firstName"
    )
})
public class Person {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    private String firstName;
    private String lastName;
    private Integer age;
}
```

#### Using Named Queries in Repository

```java
public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    // Method name matches @NamedQuery name
    List<Person> findByFirstName(@Param("firstName") String firstName);
    
    List<Person> findByAge(@Param("age") Integer age);
    
    List<Person> findByLastName(@Param("lastName") String lastName);
}

// Usage
List<Person> persons = personRepository.findByFirstName("John");
```

#### Using Named Queries with EntityManager

```java
@Service
public class PersonService {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    public List<Person> findByFirstName(String firstName) {
        return entityManager.createNamedQuery("Person.findByFirstName", Person.class)
            .setParameter("firstName", firstName)
            .getResultList();
    }
}
```

### Benefits of Named Queries

✅ **Reusability:** Define once, use everywhere
✅ **Validation at startup:** Syntax errors caught early
✅ **Centralized:** Easy to find and maintain
✅ **Performance:** Query plans can be cached

### Named Native Queries

You can also define native SQL queries:

```java
@Entity
@NamedNativeQuery(
    name = "Person.findByAgeNative",
    query = "SELECT * FROM person WHERE age > :age",
    resultClass = Person.class
)
public class Person {
    // ...
}
```

---

## Native Queries

**Native queries** are database-specific SQL queries that bypass JPA's abstraction layer.

### When to Use Native Queries

✅ Database-specific features (window functions, CTEs, etc.)
✅ Complex queries that are difficult in JPQL
✅ Performance optimization with specific SQL
✅ Legacy database with complex stored procedures
✅ Non-standard queries

### Basic Native Query

```java
public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    // Native query - use actual table and column names
    @Query(value = "SELECT * FROM person WHERE first_name = :firstName", nativeQuery = true)
    List<Person> findByFirstNameNative(@Param("firstName") String firstName);
    
    // With joins
    @Query(value = "SELECT p.* FROM person p " +
                   "INNER JOIN visit v ON v.person_id = p.id " +
                   "WHERE v.have_decease = true", 
           nativeQuery = true)
    List<Person> findPersonsWithDecease();
    
    // Aggregate function
    @Query(value = "SELECT COUNT(*) FROM person WHERE age > :age", nativeQuery = true)
    Long countByAge(@Param("age") Integer age);
}
```

### Native Query with DTO Projection

```java
// DTO
public interface PersonVisitCount {
    String getName();
    Long getVisitCount();
}

public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    @Query(value = "SELECT p.name as name, COUNT(v.id) as visitCount " +
                   "FROM person p " +
                   "LEFT JOIN visit v ON v.person_id = p.id " +
                   "GROUP BY p.name",
           nativeQuery = true)
    List<PersonVisitCount> getPersonVisitCounts();
}

// Usage
List<PersonVisitCount> counts = personRepository.getPersonVisitCounts();
for (PersonVisitCount count : counts) {
    System.out.println(count.getName() + ": " + count.getVisitCount());
}
```

### Dynamic Native Queries

Build queries dynamically based on conditions:

```java
@Service
public class PersonService {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    public List<Person> searchPersons(String name, Integer minAge, Integer maxAge, Boolean hasVisits) {
        StringBuilder sql = new StringBuilder("SELECT * FROM person p WHERE 1=1");
        
        // Build query dynamically
        if (name != null && !name.isEmpty()) {
            sql.append(" AND p.name LIKE :name");
        }
        
        if (minAge != null) {
            sql.append(" AND p.age >= :minAge");
        }
        
        if (maxAge != null) {
            sql.append(" AND p.age <= :maxAge");
        }
        
        if (hasVisits != null && hasVisits) {
            sql.append(" AND EXISTS (SELECT 1 FROM visit v WHERE v.person_id = p.id)");
        }
        
        // Create native query
        Query query = entityManager.createNativeQuery(sql.toString(), Person.class);
        
        // Set parameters
        if (name != null && !name.isEmpty()) {
            query.setParameter("name", "%" + name + "%");
        }
        
        if (minAge != null) {
            query.setParameter("minAge", minAge);
        }
        
        if (maxAge != null) {
            query.setParameter("maxAge", maxAge);
        }
        
        return query.getResultList();
    }
}
```

### Pagination and Sorting with Native Queries

```java
public interface PersonRepository extends JpaRepository<Person, Integer> {
    
    @Query(value = "SELECT * FROM person WHERE age > :age",
           countQuery = "SELECT COUNT(*) FROM person WHERE age > :age",
           nativeQuery = true)
    Page<Person> findByAgeGreaterThan(@Param("age") Integer age, Pageable pageable);
}

// Usage
Pageable pageable = PageRequest.of(0, 10, Sort.by("name").ascending());
Page<Person> page = personRepository.findByAgeGreaterThan(25, pageable);
```

### Limitations of Native Queries

❌ **No entity lifecycle management:** Changes not tracked automatically
❌ **No caching:** First-level cache bypassed
❌ **Database-specific:** Not portable across databases
❌ **Manual mapping:** May need to manually map results
❌ **No type safety:** Errors caught at runtime, not compile-time

### Native Query vs JPQL

| Feature | JPQL | Native Query |
|---------|------|--------------|
| **Target** | Entities | Tables |
| **Portability** | Database-independent | Database-specific |
| **Caching** | Yes | No |
| **Type Safety** | Yes | Limited |
| **Complex SQL** | Limited | Full support |
| **Performance** | Good | Can be better |

---

## Criteria API

The **Criteria API** provides a programmatic, type-safe way to build dynamic queries in JPA.

### Why Use Criteria API?

✅ **Type-safe:** Compile-time checking (no string-based queries)
✅ **Dynamic queries:** Build queries based on runtime conditions
✅ **JPA-managed:** Uses entity lifecycle and caching
✅ **Refactoring-friendly:** IDE can detect changes
✅ **No string concatenation:** Safer than dynamic native queries

### Criteria API Components

| Component | Purpose |
|-----------|---------|
| **CriteriaBuilder** | Factory for creating all parts (CriteriaQuery, Predicates, Expressions) |
| **CriteriaQuery** | Defines query structure (SELECT, FROM, WHERE, JOIN, ORDER BY) |
| **Root** | Represents the entity being queried (FROM clause) |
| **Predicate** | Represents conditions (WHERE clause) |
| **TypedQuery** | Executes the query and returns results |

### Basic Criteria Query Example

```java
@Service
public class PersonService {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    public List<Person> findPersonsByFirstName(String firstName) {
        // 1. Get CriteriaBuilder from EntityManager
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        
        // 2. Create CriteriaQuery for Person entity
        CriteriaQuery<Person> cq = cb.createQuery(Person.class);
        
        // 3. Define FROM clause (Root represents the entity)
        Root<Person> person = cq.from(Person.class);
        
        // 4. Build WHERE clause (Predicate)
        Predicate firstNamePredicate = cb.equal(person.get("firstName"), firstName);
        
        // 5. Apply WHERE clause to query
        cq.where(firstNamePredicate);
        
        // 6. Create TypedQuery and execute
        TypedQuery<Person> query = entityManager.createQuery(cq);
        
        // 7. Get results
        return query.getResultList();
    }
}
```

**Equivalent JPQL:**
```java
@Query("SELECT p FROM Person p WHERE p.firstName = :firstName")
```

### Complex Criteria Query with JOIN

Let's build a comprehensive example with JOINs, multiple conditions, and ordering:

```java
@Service
public class PersonService {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    /**
     * Find persons who:
     * - Are older than minAge
     * - Have at least one visit where they had a decease
     * - Name starts with a given prefix
     * - Order by name ascending, then age descending
     */
    public List<Person> findPersonsWithCriteria(String namePrefix, Integer minAge) {
        
        // 1. Get CriteriaBuilder - factory for creating query components
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        
        // 2. Create CriteriaQuery - defines the return type (Person)
        CriteriaQuery<Person> cq = cb.createQuery(Person.class);
        
        // 3. Define Root - the main entity we're querying (FROM Person)
        Root<Person> personRoot = cq.from(Person.class);
        
        // 4. Create JOIN - Join Person with Visit
        // personRoot.join("visits") means: JOIN person.visits
        // JoinType.INNER means INNER JOIN (use LEFT for LEFT JOIN)
        Join<Person, Visit> visitJoin = personRoot.join("visits", JoinType.INNER);
        
        // 5. Build Predicates (WHERE conditions)
        List<Predicate> predicates = new ArrayList<>();
        
        // Condition 1: name LIKE 'prefix%'
        if (namePrefix != null && !namePrefix.isEmpty()) {
            Predicate namePredicate = cb.like(personRoot.get("name"), namePrefix + "%");
            predicates.add(namePredicate);
        }
        
        // Condition 2: age > minAge
        if (minAge != null) {
            Predicate agePredicate = cb.greaterThan(personRoot.get("age"), minAge);
            predicates.add(agePredicate);
        }
        
        // Condition 3: visit.haveDecease = true (from joined table)
        Predicate diseasePredicate = cb.isTrue(visitJoin.get("haveDecease"));
        predicates.add(diseasePredicate);
        
        // 6. Combine predicates with AND
        // cb.and() combines all predicates: WHERE condition1 AND condition2 AND condition3
        Predicate finalPredicate = cb.and(predicates.toArray(new Predicate[0]));
        
        // 7. Apply WHERE clause
        cq.where(finalPredicate);
        
        // 8. Add DISTINCT to avoid duplicate results from JOIN
        cq.distinct(true);
        
        // 9. Add ORDER BY
        // Order by name ASC, then age DESC
        cq.orderBy(
            cb.asc(personRoot.get("name")),
            cb.desc(personRoot.get("age"))
        );
        
        // 10. Create TypedQuery from CriteriaQuery
        TypedQuery<Person> query = entityManager.createQuery(cq);
        
        // 11. Execute and return results
        return query.getResultList();
    }
}
```

**Generated SQL (simplified):**
```sql
SELECT DISTINCT p.* 
FROM person p 
INNER JOIN visit v ON v.person_id = p.id 
WHERE p.name LIKE 'prefix%' 
  AND p.age > 25 
  AND v.have_decease = true 
ORDER BY p.name ASC, p.age DESC
```

### Criteria API Predicate Methods

| Method | SQL Equivalent | Example |
|--------|---------------|---------|
| `cb.equal(x, y)` | `x = y` | `cb.equal(person.get("name"), "John")` |
| `cb.notEqual(x, y)` | `x <> y` | `cb.notEqual(person.get("age"), 25)` |
| `cb.greaterThan(x, y)` | `x > y` | `cb.greaterThan(person.get("age"), 18)` |
| `cb.greaterThanOrEqualTo(x, y)` | `x >= y` | `cb.greaterThanOrEqualTo(person.get("age"), 18)` |
| `cb.lessThan(x, y)` | `x < y` | `cb.lessThan(person.get("age"), 65)` |
| `cb.lessThanOrEqualTo(x, y)` | `x <= y` | `cb.lessThanOrEqualTo(person.get("age"), 65)` |
| `cb.between(x, y, z)` | `x BETWEEN y AND z` | `cb.between(person.get("age"), 18, 65)` |
| `cb.like(x, pattern)` | `x LIKE pattern` | `cb.like(person.get("name"), "J%")` |
| `cb.isNull(x)` | `x IS NULL` | `cb.isNull(person.get("email"))` |
| `cb.isNotNull(x)` | `x IS NOT NULL` | `cb.isNotNull(person.get("email"))` |
| `cb.in(x).value(y)` | `x IN (y)` | `cb.in(person.get("status")).value("ACTIVE")` |
| `cb.and(p1, p2, ...)` | `p1 AND p2 AND ...` | `cb.and(pred1, pred2)` |
| `cb.or(p1, p2, ...)` | `p1 OR p2 OR ...` | `cb.or(pred1, pred2)` |
| `cb.not(p)` | `NOT p` | `cb.not(predicate)` |
| `cb.isTrue(x)` | `x = true` | `cb.isTrue(person.get("active"))` |
| `cb.isFalse(x)` | `x = false` | `cb.isFalse(person.get("deleted"))` |

### Dynamic Query Building

The real power of Criteria API is building queries dynamically:

```java
public List<Person> searchPersons(PersonSearchCriteria criteria) {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<Person> cq = cb.createQuery(Person.class);
    Root<Person> person = cq.from(Person.class);
    
    List<Predicate> predicates = new ArrayList<>();
    
    // Add predicates only if criteria is provided
    if (criteria.getFirstName() != null) {
        predicates.add(cb.equal(person.get("firstName"), criteria.getFirstName()));
    }
    
    if (criteria.getLastName() != null) {
        predicates.add(cb.equal(person.get("lastName"), criteria.getLastName()));
    }
    
    if (criteria.getMinAge() != null) {
        predicates.add(cb.greaterThanOrEqualTo(person.get("age"), criteria.getMinAge()));
    }
    
    if (criteria.getMaxAge() != null) {
        predicates.add(cb.lessThanOrEqualTo(person.get("age"), criteria.getMaxAge()));
    }
    
    if (criteria.getEmail() != null) {
        predicates.add(cb.like(person.get("email"), "%" + criteria.getEmail() + "%"));
    }
    
    if (criteria.getHasVisits() != null && criteria.getHasVisits()) {
        // Add subquery or join for visits
        Join<Person, Visit> visitJoin = person.join("visits", JoinType.INNER);
        predicates.add(cb.isNotNull(visitJoin.get("id")));
        cq.distinct(true);
    }
    
    // Combine all predicates
    if (!predicates.isEmpty()) {
        cq.where(cb.and(predicates.toArray(new Predicate[0])));
    }
    
    // Sorting
    if (criteria.getSortBy() != null) {
        if ("ASC".equals(criteria.getSortDirection())) {
            cq.orderBy(cb.asc(person.get(criteria.getSortBy())));
        } else {
            cq.orderBy(cb.desc(person.get(criteria.getSortBy())));
        }
    }
    
    TypedQuery<Person> query = entityManager.createQuery(cq);
    
    // Pagination
    if (criteria.getPageNumber() != null && criteria.getPageSize() != null) {
        query.setFirstResult(criteria.getPageNumber() * criteria.getPageSize());
        query.setMaxResults(criteria.getPageSize());
    }
    
    return query.getResultList();
}
```

### Subqueries in Criteria API

```java
public List<Person> findPersonsWithMoreThanNVisits(Long minVisits) {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<Person> cq = cb.createQuery(Person.class);
    Root<Person> person = cq.from(Person.class);
    
    // Create subquery to count visits
    Subquery<Long> subquery = cq.subquery(Long.class);
    Root<Visit> visit = subquery.from(Visit.class);
    
    // COUNT(v.id) WHERE v.person = p
    subquery.select(cb.count(visit.get("id")))
            .where(cb.equal(visit.get("person"), person));
    
    // Main query: WHERE (subquery) > minVisits
    cq.where(cb.greaterThan(subquery, minVisits));
    
    return entityManager.createQuery(cq).getResultList();
}
```

**Generated SQL:**
```sql
SELECT p.* 
FROM person p 
WHERE (SELECT COUNT(v.id) FROM visit v WHERE v.person_id = p.id) > 5
```

### Aggregate Functions

```java
public Long countPersonsByAge(Integer age) {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<Long> cq = cb.createQuery(Long.class);
    Root<Person> person = cq.from(Person.class);
    
    // SELECT COUNT(p)
    cq.select(cb.count(person));
    
    // WHERE age = ?
    cq.where(cb.equal(person.get("age"), age));
    
    return entityManager.createQuery(cq).getSingleResult();
}

public Map<Integer, Long> countPersonsGroupedByAge() {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<Object[]> cq = cb.createQuery(Object[].class);
    Root<Person> person = cq.from(Person.class);
    
    // SELECT age, COUNT(p) FROM Person GROUP BY age
    cq.multiselect(person.get("age"), cb.count(person));
    cq.groupBy(person.get("age"));
    cq.orderBy(cb.asc(person.get("age")));
    
    List<Object[]> results = entityManager.createQuery(cq).getResultList();
    
    // Convert to Map
    return results.stream()
        .collect(Collectors.toMap(
            row -> (Integer) row[0],  // age
            row -> (Long) row[1]       // count
        ));
}
```

### Limitations of Criteria API

❌ **Verbose:** Requires more code than JPQL
❌ **Steep learning curve:** Complex syntax
❌ **Boilerplate code:** Repeated CriteriaBuilder, CriteriaQuery setup
❌ **Hard to read:** Less intuitive than SQL/JPQL
❌ **Duplication:** Same predicates rewritten in different methods

**This is where Specifications come in!**

---

## Specifications

**Specifications** are an enhancement over Criteria API that solve its boilerplate and duplication problems.

### Why Use Specifications?

✅ **Reusable predicates:** Write once, use everywhere
✅ **Composable:** Combine specifications with `and()`, `or()`, `not()`
✅ **Less boilerplate:** No manual CriteriaBuilder/CriteriaQuery setup
✅ **Type-safe:** Like Criteria API
✅ **Clean code:** Easier to read and maintain

### Problems Specifications Solve

#### Problem 1: Code Duplication in Criteria API

**Without Specifications (Criteria API):**

```java
// Method 1: Find persons by first name
public List<Person> findByFirstName(String firstName) {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<Person> cq = cb.createQuery(Person.class);
    Root<Person> person = cq.from(Person.class);
    
    // Same predicate logic
    cq.where(cb.equal(person.get("firstName"), firstName));
    
    return entityManager.createQuery(cq).getResultList();
}

// Method 2: Find persons by first name and age
public List<Person> findByFirstNameAndAge(String firstName, Integer age) {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<Person> cq = cb.createQuery(Person.class);
    Root<Person> person = cq.from(Person.class);
    
    // Duplicate predicate logic for firstName!
    Predicate firstNamePred = cb.equal(person.get("firstName"), firstName);
    Predicate agePred = cb.greaterThan(person.get("age"), age);
    
    cq.where(cb.and(firstNamePred, agePred));
    
    return entityManager.createQuery(cq).getResultList();
}

// Method 3: Count persons by first name
public Long countByFirstName(String firstName) {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<Long> cq = cb.createQuery(Long.class);
    Root<Person> person = cq.from(Person.class);
    
    // Duplicate predicate logic again!
    cq.select(cb.count(person));
    cq.where(cb.equal(person.get("firstName"), firstName));
    
    return entityManager.createQuery(cq).getSingleResult();
}
```

**Problem:** `cb.equal(person.get("firstName"), firstName)` is repeated in every method!

#### Problem 2: Boilerplate Code

Every Criteria API method needs:
- Create `CriteriaBuilder`
- Create `CriteriaQuery`
- Create `Root`
- Create `TypedQuery`
- Execute query

### Specifications Solution

#### Step 1: Enable Specifications

Make your repository extend `JpaSpecificationExecutor`:

```java
public interface PersonRepository extends JpaRepository<Person, Integer>, 
                                           JpaSpecificationExecutor<Person> {
    // No need to write custom methods!
}
```

#### Step 2: Create Reusable Specifications

```java
public class PersonSpecifications {
    
    // Specification: firstName equals
    public static Specification<Person> hasFirstName(String firstName) {
        return (root, query, cb) -> {
            if (firstName == null) {
                return null; // No condition
            }
            return cb.equal(root.get("firstName"), firstName);
        };
    }
    
    // Specification: lastName equals
    public static Specification<Person> hasLastName(String lastName) {
        return (root, query, cb) -> {
            if (lastName == null) {
                return null;
            }
            return cb.equal(root.get("lastName"), lastName);
        };
    }
    
    // Specification: age greater than
    public static Specification<Person> ageGreaterThan(Integer age) {
        return (root, query, cb) -> {
            if (age == null) {
                return null;
            }
            return cb.greaterThan(root.get("age"), age);
        };
    }
    
    // Specification: age between
    public static Specification<Person> ageBetween(Integer minAge, Integer maxAge) {
        return (root, query, cb) -> {
            if (minAge == null && maxAge == null) {
                return null;
            }
            if (minAge != null && maxAge != null) {
                return cb.between(root.get("age"), minAge, maxAge);
            }
            if (minAge != null) {
                return cb.greaterThanOrEqualTo(root.get("age"), minAge);
            }
            return cb.lessThanOrEqualTo(root.get("age"), maxAge);
        };
    }
    
    // Specification: email contains
    public static Specification<Person> emailContains(String email) {
        return (root, query, cb) -> {
            if (email == null || email.isEmpty()) {
                return null;
            }
            return cb.like(root.get("email"), "%" + email + "%");
        };
    }
    
    // Specification: has visits with disease
    public static Specification<Person> hasVisitsWithDisease() {
        return (root, query, cb) -> {
            Join<Person, Visit> visitJoin = root.join("visits", JoinType.INNER);
            query.distinct(true); // Avoid duplicates
            return cb.isTrue(visitJoin.get("haveDecease"));
        };
    }
    
    // Specification: has at least N visits
    public static Specification<Person> hasMinimumVisits(Long minVisits) {
        return (root, query, cb) -> {
            if (minVisits == null) {
                return null;
            }
            
            // Subquery: COUNT visits
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Visit> visit = subquery.from(Visit.class);
            subquery.select(cb.count(visit.get("id")))
                    .where(cb.equal(visit.get("person"), root));
            
            return cb.greaterThanOrEqualTo(subquery, minVisits);
        };
    }
}
```

#### Step 3: Use Specifications

**Simple Query:**
```java
@Service
public class PersonService {
    
    @Autowired
    private PersonRepository personRepository;
    
    public List<Person> findByFirstName(String firstName) {
        // Reuse specification!
        return personRepository.findAll(PersonSpecifications.hasFirstName(firstName));
    }
}
```

**Combine Specifications:**
```java
public List<Person> searchPersons(String firstName, String lastName, Integer minAge) {
    // Combine specifications with and()
    Specification<Person> spec = Specification
        .where(PersonSpecifications.hasFirstName(firstName))
        .and(PersonSpecifications.hasLastName(lastName))
        .and(PersonSpecifications.ageGreaterThan(minAge));
    
    return personRepository.findAll(spec);
}
```

**Dynamic Specifications:**
```java
public List<Person> dynamicSearch(PersonSearchCriteria criteria) {
    Specification<Person> spec = Specification.where(null);
    
    // Add conditions dynamically
    if (criteria.getFirstName() != null) {
        spec = spec.and(PersonSpecifications.hasFirstName(criteria.getFirstName()));
    }
    
    if (criteria.getLastName() != null) {
        spec = spec.and(PersonSpecifications.hasLastName(criteria.getLastName()));
    }
    
    if (criteria.getMinAge() != null) {
        spec = spec.and(PersonSpecifications.ageGreaterThan(criteria.getMinAge()));
    }
    
    if (criteria.getEmail() != null) {
        spec = spec.and(PersonSpecifications.emailContains(criteria.getEmail()));
    }
    
    if (criteria.getHasDisease() != null && criteria.getHasDisease()) {
        spec = spec.and(PersonSpecifications.hasVisitsWithDisease());
    }
    
    return personRepository.findAll(spec);
}
```

**Using OR:**
```java
public List<Person> findByFirstOrLastName(String name) {
    Specification<Person> spec = Specification
        .where(PersonSpecifications.hasFirstName(name))
        .or(PersonSpecifications.hasLastName(name));
    
    return personRepository.findAll(spec);
}
```

**Negation:**
```java
public List<Person> findPersonsWithoutDisease() {
    Specification<Person> spec = Specification
        .not(PersonSpecifications.hasVisitsWithDisease());
    
    return personRepository.findAll(spec);
}
```

**With Pagination and Sorting:**
```java
public Page<Person> searchWithPagination(PersonSearchCriteria criteria, Pageable pageable) {
    Specification<Person> spec = buildSpecification(criteria);
    return personRepository.findAll(spec, pageable);
}

// Usage
Pageable pageable = PageRequest.of(0, 20, Sort.by("firstName").ascending());
Page<Person> page = personService.searchWithPagination(criteria, pageable);
```

**Count with Specifications:**
```java
public long countPersons(PersonSearchCriteria criteria) {
    Specification<Person> spec = buildSpecification(criteria);
    return personRepository.count(spec);
}
```

### Complex Specification with JOIN

```java
public class PersonSpecifications {
    
    // JOIN with Visit entity
    public static Specification<Person> hasHealthyVisits() {
        return (root, query, cb) -> {
            // Create JOIN: Person -> Visit
            Join<Person, Visit> visitJoin = root.join("visits", JoinType.INNER);
            
            // Avoid duplicate persons in result
            query.distinct(true);
            
            // WHERE visit.isHealthy = true
            return cb.isTrue(visitJoin.get("isHealthy"));
        };
    }
    
    // JOIN with multiple conditions
    public static Specification<Person> hasVisitsBetweenDates(LocalDate startDate, LocalDate endDate) {
        return (root, query, cb) -> {
            Join<Person, Visit> visitJoin = root.join("visits", JoinType.INNER);
            query.distinct(true);
            
            // Multiple conditions on joined entity
            Predicate startPredicate = cb.greaterThanOrEqualTo(
                visitJoin.get("visitDate"), startDate
            );
            Predicate endPredicate = cb.lessThanOrEqualTo(
                visitJoin.get("visitDate"), endDate
            );
            
            return cb.and(startPredicate, endPredicate);
        };
    }
    
    // LEFT JOIN
    public static Specification<Person> hasNoVisits() {
        return (root, query, cb) -> {
            // LEFT JOIN
            Join<Person, Visit> visitJoin = root.join("visits", JoinType.LEFT);
            
            // WHERE visit.id IS NULL (no visits found)
            return cb.isNull(visitJoin.get("id"));
        };
    }
}
```

### Specifications vs Criteria API Comparison

| Feature | Criteria API | Specifications |
|---------|-------------|----------------|
| **Reusability** | ❌ Duplicate code | ✅ Reusable predicates |
| **Boilerplate** | ❌ Lots of setup code | ✅ Minimal setup |
| **Composability** | ❌ Manual | ✅ Built-in `and()`, `or()`, `not()` |
| **Readability** | ❌ Verbose | ✅ Clean and concise |
| **Type Safety** | ✅ Yes | ✅ Yes |
| **Dynamic Queries** | ✅ Yes | ✅ Yes |
| **JPA Managed** | ✅ Yes | ✅ Yes |

### Best Practices for Specifications

1. **Keep specifications small and focused** - One specification per condition
2. **Handle null values** - Return `null` predicate for null inputs
3. **Use meaningful names** - `hasFirstName()` not `spec1()`
4. **Combine with and/or** - Build complex queries from simple specs
5. **Add distinct() for JOINs** - Avoid duplicate results
6. **Use static factory methods** - Clean API for creating specs

---

## Summary: Choosing the Right Query Method

| Query Method | Best For | Pros | Cons |
|-------------|----------|------|------|
| **Derived Queries** | Simple, static queries | Easy to write, no code | Limited, long method names |
| **@Query (JPQL)** | Medium complexity, static queries | Readable, portable | String-based, not dynamic |
| **@Query (Native)** | DB-specific features, complex SQL | Full SQL power | Not portable, no caching |
| **Criteria API** | Dynamic queries | Type-safe, dynamic | Verbose, boilerplate |
| **Specifications** | Complex dynamic queries | Reusable, composable, clean | Learning curve |
| **Named Queries** | Reusable JPQL | Validated at startup | Less flexible |

### Decision Tree

```
Do you need dynamic queries?
├─ No → Use Derived Queries or @Query (JPQL)
└─ Yes → Do you need database-specific SQL?
    ├─ Yes → Use Native Queries
    └─ No → Use Specifications (recommended) or Criteria API
```

---

## Quick Reference

### Query Annotations

```java
// Derived Query - no annotation needed
List<Person> findByFirstName(String firstName);

// JPQL Query
@Query("SELECT p FROM Person p WHERE p.firstName = :name")
List<Person> findByName(@Param("name") String name);

// Native Query
@Query(value = "SELECT * FROM person WHERE first_name = :name", nativeQuery = true)
List<Person> findByNameNative(@Param("name") String name);

// Modifying Query
@Modifying
@Transactional
@Query("UPDATE Person p SET p.name = :name WHERE p.id = :id")
int updateName(@Param("id") Integer id, @Param("name") String name);

// Named Query (defined on entity)
@NamedQuery(name = "Person.findByAge", query = "SELECT p FROM Person p WHERE p.age = :age")
```

### Specification Template

```java
public static Specification<Entity> specificationName(Type param) {
    return (root, query, cb) -> {
        // Handle null
        if (param == null) {
            return null;
        }
        
        // Build predicate
        return cb.equal(root.get("field"), param);
    };
}
```

### N+1 Problem Solutions

```java
// JOIN FETCH
@Query("SELECT p FROM Person p JOIN FETCH p.visits WHERE p.id = :id")
Person findWithVisits(@Param("id") Integer id);

// @BatchSize
@OneToMany
@BatchSize(size = 10)
private List<Visit> visits;

// @EntityGraph
@EntityGraph(attributePaths = {"visits"})
Person findById(Integer id);
```
