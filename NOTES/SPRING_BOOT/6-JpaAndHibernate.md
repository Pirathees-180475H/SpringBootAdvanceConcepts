# Spring Boot Data Access: From JDBC to JPA

## Architecture Overview

```
Application Layer
    ↓
ORM Framework (JPA Interface + Hibernate Implementation)
    ↓
JDBC API (Java Database Connector Interface)
    ↓
Specific DB Driver (JDBC Implementation)
    ↓
Database
```

---

## Part 1: Pure JDBC (Without Spring Boot)

### What is JDBC?

JDBC (Java Database Connectivity) provides interface methods to:
- **Connect to Database** - Establish connection
- **Query Database** - Execute SQL statements
- **Process Results** - Handle returned data

**Actual implementation is in specific database drivers:**
- PostgreSQL: `org.postgresql.Driver`
- MySQL: `com.mysql.cj.jdbc.Driver`
- Oracle: `oracle.jdbc.driver.OracleDriver`

---

### Pure JDBC Example

#### 1. Database Connection Class

```java
public class DatabaseConnection {

    private static final String URL = 
        "jdbc:postgresql://localhost:5432/testdb";
    private static final String USER = "postgres";
    private static final String PASSWORD = "password";

    public static Connection getConnection() throws SQLException {
        try {
            // Manually load PostgreSQL JDBC Driver
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("PostgreSQL Driver not found", e);
        }

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
```

#### 2. Create Table (Manual DDL)

```java
public class DatabaseSetup {
    
    public void createUsersTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS users (
                id SERIAL PRIMARY KEY,
                name VARCHAR(100) NOT NULL,
                email VARCHAR(100) UNIQUE NOT NULL,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            stmt.executeUpdate(sql);
            System.out.println("Users table created successfully");
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
```

#### 3. CRUD Operations with Pure JDBC

```java
public class UserDao {

    // CREATE
    public void createUser(User user) {
        String sql = "INSERT INTO users (name, email) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());

            int rowsAffected = ps.executeUpdate();
            System.out.println("User created: " + rowsAffected + " row(s)");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // READ - Find by ID
    public User findUserById(Long id) {
        String sql = "SELECT id, name, email FROM users WHERE id = ?";
        User user = null;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                user = new User();
                user.setId(rs.getLong("id"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return user;
    }

    // READ - Find all
    public List<User> findAllUsers() {
        String sql = "SELECT id, name, email FROM users";
        List<User> users = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                User user = new User();
                user.setId(rs.getLong("id"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                users.add(user);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return users;
    }

    // UPDATE
    public void updateUser(User user) {
        String sql = "UPDATE users SET name = ?, email = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setLong(3, user.getId());

            int rowsAffected = ps.executeUpdate();
            System.out.println("User updated: " + rowsAffected + " row(s)");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // DELETE
    public void deleteUser(Long id) {
        String sql = "DELETE FROM users WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);

            int rowsAffected = ps.executeUpdate();
            System.out.println("User deleted: " + rowsAffected + " row(s)");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // SEARCH - Find by email
    public User findUserByEmail(String email) {
        String sql = "SELECT id, name, email FROM users WHERE email = ?";
        User user = null;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                user = new User();
                user.setId(rs.getLong("id"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return user;
    }
}
```

---

### CONS of Pure JDBC

❌ **Manual Driver Loading**: Must explicitly load driver classes  
❌ **Connection Management**: Need to handle database connections manually  
❌ **No Connection Pooling**: Each request creates new DB connection (inefficient)  
❌ **Exception Handling**: Verbose try-catch blocks everywhere  
❌ **Manual Resource Cleanup**: Must carefully close connections, statements, result sets  
❌ **Boilerplate Code**: Repetitive code for opening/closing connections  
❌ **Manual Result Mapping**: Convert ResultSet to Java objects manually  
❌ **No Transaction Management**: Must handle transactions explicitly  

---

## Part 2: Spring Boot JDBC Template

Spring Boot eliminates direct JDBC boilerplate with `spring-boot-starter-jdbc`.

### Dependencies

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jdbc</artifactId>
</dependency>
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
</dependency>
```

### Configuration (application.properties)

```properties
# Database Configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/testdb
spring.datasource.username=postgres
spring.datasource.password=password
spring.datasource.driver-class-name=org.postgresql.Driver

# HikariCP Connection Pool (Default)
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.idle-timeout=30000
spring.datasource.hikari.max-lifetime=1800000
spring.datasource.hikari.connection-timeout=30000
```

**What Spring Boot Auto-Configuration Does:**
✅ Automatically loads the driver class  
✅ Creates DataSource with HikariCP connection pool  
✅ Manages database connections  
✅ Handles exception translation  
✅ Provides JdbcTemplate for easy queries  

---

### HikariCP Connection Pool

**What is Connection Pool?**
Instead of creating a new database connection for each request (expensive), a pool of connections is maintained and reused.

```
Request 1 → Borrows Connection #1 → Executes Query → Returns to Pool
Request 2 → Borrows Connection #2 → Executes Query → Returns to Pool
Request 3 → Borrows Connection #1 (reused) → Executes Query → Returns to Pool
```

**Default Settings:**
- Minimum Idle: 10 connections
- Maximum Pool Size: 10 connections

**Custom Configuration:**

```properties
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.maximum-pool-size=20
```

**Override with Different DataSource:**

```java
@Configuration
public class DataSourceConfig {
    
    @Bean
    public DataSource customDataSource() {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl("jdbc:postgresql://localhost:5432/testdb");
        dataSource.setUsername("postgres");
        dataSource.setPassword("password");
        dataSource.setMaximumPoolSize(30);
        dataSource.setMinimumIdle(10);
        return dataSource;
    }
}
```

---

### CRUD with JdbcTemplate

```java
@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // CREATE
    public int createUser(User user) {
        String sql = "INSERT INTO users (name, email) VALUES (?, ?)";
        return jdbcTemplate.update(sql, user.getName(), user.getEmail());
    }

    // READ - Find by ID
    public User findUserById(Long id) {
        String sql = "SELECT id, name, email FROM users WHERE id = ?";
        
        return jdbcTemplate.queryForObject(sql, 
            (rs, rowNum) -> {
                User user = new User();
                user.setId(rs.getLong("id"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                return user;
            }, 
            id
        );
    }

    // READ - Find all
    public List<User> findAllUsers() {
        String sql = "SELECT id, name, email FROM users";
        
        return jdbcTemplate.query(sql, 
            (rs, rowNum) -> {
                User user = new User();
                user.setId(rs.getLong("id"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                return user;
            }
        );
    }

    // UPDATE
    public int updateUser(User user) {
        String sql = "UPDATE users SET name = ?, email = ? WHERE id = ?";
        return jdbcTemplate.update(sql, 
            user.getName(), 
            user.getEmail(), 
            user.getId()
        );
    }

    // DELETE
    public int deleteUser(Long id) {
        String sql = "DELETE FROM users WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    // COUNT
    public int countUsers() {
        String sql = "SELECT COUNT(*) FROM users";
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }

    // BATCH INSERT
    public int[] batchCreateUsers(List<User> users) {
        String sql = "INSERT INTO users (name, email) VALUES (?, ?)";
        
        return jdbcTemplate.batchUpdate(sql, users, users.size(),
            (ps, user) -> {
                ps.setString(1, user.getName());
                ps.setString(2, user.getEmail());
            }
        );
    }
}
```

---

### Service Layer with JdbcTemplate

```java
@Service
public class UserService {

    private final UserRepository userRepository;

    @Autowired
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User createUser(String name, String email) {
        User user = new User(name, email);
        userRepository.createUser(user);
        return user;
    }

    public User getUserById(Long id) {
        return userRepository.findUserById(id);
    }

    public List<User> getAllUsers() {
        return userRepository.findAllUsers();
    }

    @Transactional
    public void updateUser(Long id, String name, String email) {
        User user = new User(id, name, email);
        userRepository.updateUser(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteUser(id);
    }

    @Transactional
    public void createMultipleUsers(List<User> users) {
        userRepository.batchCreateUsers(users);
    }
}
```

---

### Benefits of JdbcTemplate

✅ No manual connection management  
✅ Automatic connection pooling (HikariCP)  
✅ Exception translation to Spring's DataAccessException  
✅ No need to close connections manually  
✅ Cleaner, more concise code  
✅ Still need to write SQL queries  
✅ Still need to map ResultSet to objects manually  

---

## Part 3: Spring Data JPA (ORM)

### The Problem with JDBC/JdbcTemplate

Even with JdbcTemplate, you still need to:
- Write SQL queries manually
- Map ResultSet to Java objects manually
- Handle relationships between tables manually

**JPA solves this by mapping Java Objects to Database Relations automatically.**

### Dependencies

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
</dependency>
```

**What's included:**
- JPA API (specification)
- Hibernate (default JPA implementation)
- Spring Data JPA (repository abstraction)

---

### Configuration

```properties
# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/testdb
spring.datasource.username=postgres
spring.datasource.password=password

# JPA/Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
```

**DDL Auto Options:**
- `none` - No automatic schema generation
- `validate` - Validate schema, don't make changes throws error if not valid
- `update` - Update schema (add missing tables/columns) 
- `create` - Create schema, drop existing data
- `create-drop` - Create schema, drop on shutdown

  JPA/Hibernate will NOT delete columns automatically when you remove a field from an entity
  
  Create and Create-Drop similer, on start up create schema
  in application stop Create-Do nothing,Create:Drop -Drop schema

---

### Entity Class

```java
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Constructors
    public User() {}

    public User(String name, String email) {
        this.name = name;
        this.email = email;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { 
        this.createdAt = createdAt; 
    }
}
```

---

### Repository Interface

```java
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    // Spring Data JPA provides:
    // - save(User)
    // - findById(Long)
    // - findAll()
    // - deleteById(Long)
    // - count()
    // - existsById(Long)
    
    // Custom query methods (automatically implemented)
    User findByEmail(String email);
    
    List<User> findByNameContaining(String name);
    
    @Query("SELECT u FROM User u WHERE u.email LIKE %:domain")
    List<User> findByEmailDomain(@Param("domain") String domain);
    
    @Query(value = "SELECT * FROM users WHERE created_at > :date", 
           nativeQuery = true)
    List<User> findUsersCreatedAfter(@Param("date") LocalDateTime date);
}
```

---

### Service Layer with JPA

```java
@Service
public class UserService {

    private final UserRepository userRepository;

    @Autowired
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User createUser(String name, String email) {
        User user = new User(name, email);
        return userRepository.save(user);  // INSERT
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Transactional
    public User updateUser(Long id, String name, String email) {
        User user = getUserById(id);
        user.setName(name);      // Automatic dirty checking
        user.setEmail(email);    // No need to call save()!
        return user;             // UPDATE on transaction commit
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public List<User> searchByName(String name) {
        return userRepository.findByNameContaining(name);
    }
}
```

---

## JPA Architecture Deep Dive
//Include Diagalet also, Diagalet resides between JDBC and JPA which is responsible for query mapping  JPA Query <-> JDBC SQL
### Complete Flow Diagram

```
┌─────────────────────────────────────────────────────────┐
│         Application (Spring Boot)                        │
│  @Service → @Repository (JpaRepository)                 │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ↓
┌─────────────────────────────────────────────────────────┐
│    EntityManagerFactory (One per Application/DB)        │
│  - Created at startup                                    │
│  - Reads configuration (application.properties)         │
│  - Scans @Entity classes                                │
│  - Creates mappings (User.class → users table)          │
│  - Loads JDBC driver                                     │
│  - Creates HikariCP connection pool                     │
└─────────────────────┬───────────────────────────────────┘
                      │
                      │ Creates (per request/transaction)
                      ↓
┌─────────────────────────────────────────────────────────┐
│         EntityManager (One per Transaction)              │
│  - Manages entity lifecycle                              │
│  - Coordinates with Persistence Context                 │
│  - Executes queries                                      │
│  - Manages transactions                                  │
└─────────────────────┬───────────────────────────────────┘
                      │
                      │ Uses
                      ↓
┌─────────────────────────────────────────────────────────┐
│      Persistence Context (Cache/Staging Area)            │
│  - Tracks entity state changes                           │
│  - First-level cache                                     │
│  - Dirty checking                                        │
│  - Determines SQL to execute                             │
└─────────────────────┬───────────────────────────────────┘
                      │
                      │ Generates SQL and passes to
                      ↓
┌─────────────────────────────────────────────────────────┐
│              JDBC API                                    │
│  - Executes SQL via PreparedStatement                   │
│  - Manages database connections from pool               │
│  - Handles ResultSet                                     │
└─────────────────────┬───────────────────────────────────┘
                      │
                      │ Uses
                      ↓
┌─────────────────────────────────────────────────────────┐
│       Database Driver (PostgreSQL/MySQL/etc)             │
│  - Converts JDBC calls to DB-specific protocol          │
│  - Network communication                                 │
│  - Binary protocol handling                              │
└─────────────────────┬───────────────────────────────────┘
                      │
                      │ Sends queries to
                      ↓
┌─────────────────────────────────────────────────────────┐
│              Database Server                             │
│  - Parses SQL                                            │
│  - Executes queries                                      │
│  - Stores data on disk                                   │
│  - Returns results                                       │
└─────────────────────────────────────────────────────────┘
```

---

### Component Details

#### 1. EntityManagerFactory

**Creation:** Once per application (or once per database if multiple DBs)

```java
// Spring Boot creates this automatically
// Manual creation example:
EntityManagerFactory emf = Persistence.createEntityManagerFactory("myPU");
```

**Responsibilities:**
- Load database configuration
- Scan and map all `@Entity` classes
- Create metadata mappings
- Initialize JDBC driver
- Set up connection pool
- Stay alive for entire application lifetime

**Multiple Databases:**

```java
@Configuration
public class DatabaseConfig {
    
    @Primary
    @Bean
    @ConfigurationProperties("spring.datasource.primary")
    public DataSource primaryDataSource() {
        return DataSourceBuilder.create().build();
    }
    
    @Bean
    @ConfigurationProperties("spring.datasource.secondary")
    public DataSource secondaryDataSource() {
        return DataSourceBuilder.create().build();
    }
    
    @Primary
    @Bean
    public LocalContainerEntityManagerFactoryBean primaryEntityManagerFactory(
            @Qualifier("primaryDataSource") DataSource dataSource) {
        // EntityManagerFactory for primary DB
    }
    
    @Bean
    public LocalContainerEntityManagerFactoryBean secondaryEntityManagerFactory(
            @Qualifier("secondaryDataSource") DataSource dataSource) {
        // EntityManagerFactory for secondary DB
    }
}
```

---

#### 2. EntityManager

**Creation:** One per HTTP request or one per transaction

```java
// Spring Boot manages this automatically via @Transactional
// Manual example:
EntityManager em = entityManagerFactory.createEntityManager();
em.getTransaction().begin();
// ... operations ...
em.getTransaction().commit();
em.close();
```

**Lifecycle:**

```
HTTP Request arrives
    ↓
@Transactional method called
    ↓
EntityManager created
    ↓
Business logic executes
    ↓
Transaction commits
    ↓
EntityManager closed
```

**Important:** One EntityManager handles multiple entities in the same transaction

```java
@Transactional
public void createMultipleUsers() {
    // Same EntityManager for all operations
    User user1 = new User("Alice", "alice@email.com");
    User user2 = new User("Bob", "bob@email.com");
    
    userRepository.save(user1);  // Same EntityManager
    userRepository.save(user2);  // Same EntityManager
}
```

---

#### 3. Persistence Context

**Creation:** Created with EntityManager, lives as long as EntityManager

**What it stores:**

```java
// Conceptual representation
class PersistenceContext {
    Map<EntityId, Entity> managedEntities = new HashMap<>();
    List<Entity> pendingInserts = new ArrayList<>();
    List<Entity> pendingUpdates = new ArrayList<>();
    List<Entity> pendingDeletes = new ArrayList<>();
    Map<EntityId, EntitySnapshot> originalStates = new HashMap<>();
}
```

**Job #1: Track Entity States**

```java
@Transactional
public void demonstratePersistenceContext() {
    // TRANSIENT - Not tracked
    User user = new User("John", "john@email.com");
    
    // MANAGED - Now tracked in persistence context
    entityManager.persist(user);
    // persistenceContext.managedEntities.put(user.id, user);
    // persistenceContext.pendingInserts.add(user);
    
    // Still MANAGED - Change detected automatically
    user.setEmail("newemail@email.com");
    // persistenceContext compares current vs original state
    // Detects change, adds to pendingUpdates
    
    // On commit:
    // 1. Flush: Execute INSERT and UPDATE
    // 2. Commit: Make changes permanent
    // 3. Clear: Remove from persistence context (DETACHED)
}
```

**Job #2: Dirty Checking (Automatic Change Detection)**

```java
@Transactional
public void updateUser(Long id) {
    User user = userRepository.findById(id).get();
    // Persistence Context stores original state:
    // original = {id: 1, name: "John", email: "john@email.com"}
    
    user.setName("Johnny");
    user.setEmail("johnny@newmail.com");
    // Current state: {id: 1, name: "Johnny", email: "johnny@newmail.com"}
    
    // NO NEED TO CALL save()!
    
    // On transaction commit:
    // Persistence Context compares original vs current
    // Detects changes
    // Generates: UPDATE users SET name='Johnny', 
    //            email='johnny@newmail.com' WHERE id=1
}
```

**Job #3: First-Level Cache**

```java
@Transactional
public void cacheDemo(Long id) {
    User user1 = userRepository.findById(id).get();
    // SQL: SELECT * FROM users WHERE id = 1
    // Stored in persistence context cache
    
    User user2 = userRepository.findById(id).get();
    // NO SQL! Retrieved from persistence context cache
    
    System.out.println(user1 == user2);  // true (same object)
}
```

---

### Complete Example: From Service to Database

```java
// =====================================================
// Entity
// =====================================================
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;
    
    // constructors, getters, setters
}


// =====================================================
// Repository
// =====================================================
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    // Spring Data JPA provides implementation
}


// =====================================================
// Service Method
// =====================================================
@Service
public class UserService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Transactional
    public User createAndUpdateUser(String name, String email) {
        
        // ==========================================
        // STEP 1: Create Entity (TRANSIENT)
        // ==========================================
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        // State: TRANSIENT
        // Not tracked by persistence context
        
        
        // ==========================================
        // STEP 2: Save Entity
        // ==========================================
        User savedUser = userRepository.save(user);
        // Internally calls: entityManager.persist(user)
        
        // What happens:
        // 1. EntityManager receives persist() call
        // 2. Persistence Context stores user
        // 3. State changes: TRANSIENT → MANAGED
        // 4. Marks for INSERT (but doesn't execute yet)
        
        // Persistence Context now looks like:
        // {
        //   managedEntities: { tempId: user },
        //   pendingInserts: [ user ]
        // }
        
        
        // ==========================================
        // STEP 3: Modify Entity (Automatic Tracking)
        // ==========================================
        savedUser.setEmail("updated@email.com");
        // NO need to call save() again!
        
        // Persistence Context detects change:
        // originalEmail: "alice@email.com"
        // currentEmail: "updated@email.com"
        // Result: Adds to pendingUpdates
        
        
        // ==========================================
        // STEP 4: Method Ends - Transaction Commits
        // ==========================================
        return savedUser;
    }
    // @Transactional annotation triggers commit here
}


// =====================================================
// What Happens Behind the Scenes on Commit
// =====================================================

// LAYER 1: Persistence Context Flush
// ====================================
// Persistence context reviews pending operations:
// - pendingInserts: [user]
// - pendingUpdates: [user (email changed)]

// Generates SQL:
// 1. INSERT INTO users (name, email) VALUES (?, ?)
// 2. UPDATE users SET email = ? WHERE id = ?


// LAYER 2: EntityManager → JDBC
// ================================
// EntityManager converts to JDBC calls:

Connection conn = dataSource.getConnection();  // From HikariCP pool

// INSERT
PreparedStatement ps1 = conn.prepareStatement(
    "INSERT INTO users (name, email) VALUES (?, ?)",
    Statement.RETURN_GENERATED_KEYS
);
ps1.setString(1, "Alice");
ps1.setString(2, "alice@email.com");
ps1.executeUpdate();

ResultSet rs = ps1.getGeneratedKeys();
if (rs.next()) {
    Long generatedId = rs.getLong(1);  // Get ID: 1
    user.setId(generatedId);  // Set back to entity
}

// UPDATE
PreparedStatement ps2 = conn.prepareStatement(
    "UPDATE users SET email = ? WHERE id = ?"
);
ps2.setString(1, "updated@email.com");
ps2.setLong(2, 1);
ps2.executeUpdate();

// Commit transaction
conn.commit();

// Return connection to pool
conn.close();


// LAYER 3: JDBC → Database Driver
// ==================================
// Driver converts JDBC calls to database protocol:
// - Opens TCP socket to localhost:5432
// - Converts to PostgreSQL wire protocol
// - Sends binary packets containing SQL
// - Waits for response


// LAYER 4: Database
// ==================
// PostgreSQL Server:
// 1. Receives SQL statements
// 2. Parses and validates
// 3. Executes INSERT (writes to disk)
// 4. Returns: "1 row inserted, ID=1"
// 5. Executes UPDATE (writes to disk)
// 6. Returns: "1 row updated"
// 7. Commits transaction (makes permanent)


// LAYER 5: Return Path
// ======================
// Database → Driver → JDBC → EntityManager → Persistence Context
// Generated ID (1) flows back and is set on the entity object
// user.getId() now returns 1


// LAYER 6: Cleanup
// =================
// EntityManager closed
// Persistence Context destroyed
// User object

```

### Why @Transactional is Important

**Without @Transactional:**
- Each repository method creates its own short-lived EntityManager
- Persistence Context exists only briefly
- Not suitable for complex operations requiring multiple DB interactions
- Dirty checking doesn't work across separate method calls

**With @Transactional:**
- Single EntityManager for the entire method
- All entities share one Persistence Context
- Changes tracked automatically (dirty checking)
- All operations flushed and committed atomically

### Transaction Manager Types

#### 1. Resource Local (Single Database)
- Manages transactions in one database
- 1 EntityManagerFactory ↔ 1 TransactionManager

#### 2. JTA (Multiple Databases)
- Manages transactions across 2+ databases (distributed transactions)
- 2+ EntityManagerFactory ↔ 1 TransactionManager

---

## Entity Manager & Persistence Context

### What is Persistence Context?

The **Persistence Context** is a first-level cache managed by the EntityManager that:
- Tracks entity instances within a transaction
- Synchronizes entity state with the database
- Enables dirty checking (automatic change detection)
- One Persistence Context per transaction (default in Spring)

### Spring Data JPA Flow

```
Controller
↓
Service Layer (@Transactional)
↓
Spring Data JPA Repository (UserRepository)
↓
JpaRepository.save(user)
↓
EntityManager.persist() (JPA interface)
↓
Hibernate (JPA provider implementation)
↓
Persistence Context (first-level cache)
↓
Flush (SQL generation)
↓
Dialect (SQL translation between JPQL-JPA query Language and SQL)
↓
JDBC
↓
JDBC Driver
↓
Database
```
### How save() Method Works

```java
@Transactional
public <S extends T> S save(S entity) {
    Assert.notNull(entity, "Entity must not be null");
    if (this.entityInformation.isNew(entity)) {
        this.entityManager.persist(entity);
        return entity;
    } else {
        return this.entityManager.merge(entity);
    }
}
```

**Key Points:**
- `.save()` internally calls `entityManager.persist()` for new entities
- `.save()` internally calls `entityManager.merge()` for existing entities
- `@Transactional` ensures EntityManager has an active transaction
- Without `@Transactional`, you'll get: `No EntityManager with actual transaction available`

### Using EntityManager Directly

```java
@Service
public class UserService {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Transactional
    public void createUser() {
        User user = new User("John", "john@example.com");
        entityManager.persist(user); // Requires @Transactional
    }
}
```

---

## Entity Lifecycle States

JPA defines four primary states for entities:

### 1. Transient State

**Definition:** Entity object not associated with any Persistence Context

**Characteristics:**
- Created using `new` keyword
- No database identity (no primary key assigned)
- Hibernate does not track changes
- Not stored in database

```java
User user = new User();   // TRANSIENT
user.setName("John");
// No SQL executed - entity exists only in JVM memory
```

### 2. Managed (Persistent) State

**Definition:** Entity is associated with an active Persistence Context and tracked by Hibernate

**How entities become Managed:**
- `persist()` - persist new entity
- `find()` - retrieve by ID
- `getReference()` - lazy proxy retrieval
- JPQL / Criteria query results

**Example:**
```java
@Transactional
public void createUser() {
    User user = new User();          // TRANSIENT
    user.setName("John");
    
    entityManager.persist(user);     // MANAGED
    // Entity is now tracked by Persistence Context
}
```

**Internal Flow:**
```
persist()
   ↓
Add to Persistence Context
   ↓
Dirty checking enabled
   ↓
SQL generated at flush/commit
```

**Important Notes:**
- `persist()` does NOT immediately execute SQL
- SQL executes on:
    - `flush()` call
    - Transaction commit
    - Query execution (auto-flush before query)

**Example with Automatic Dirty Checking:**
```java
@Transactional
public void updateUser(Long id) {
    User user = entityManager.find(User.class, id);  // MANAGED
    user.setName("Updated Name");                    // Change tracked
    user.setEmail("new@example.com");                // Change tracked
    
    // NO need to call save() or persist()!
    // Changes automatically detected and persisted on commit
}
```

### 3. Detached State

**Definition:** Entity was managed but is no longer attached to a Persistence Context

**How entities become Detached:**
- Transaction ends/commits
- `entityManager.close()`
- `entityManager.clear()`
- `entityManager.detach(entity)`

**Example:**
```java
@Transactional
public User getUser(Long id) {
    User user = entityManager.find(User.class, id);  // MANAGED
    return user;
} // Transaction ends, user becomes DETACHED

// Outside transaction
user.setName("New Name");  // Change NOT tracked
```

**Working with Detached Entities:**
```java
User user = entityManager.find(User.class, 1L);     // MANAGED
entityManager.detach(user);                         // DETACHED

user.setName("No Effect");  // Not tracked - no SQL generated
```

### 4. Removed State

**Definition:** Entity is marked for deletion

**Example:**
```java
@Transactional
public void deleteUser(Long id) {
    User user = entityManager.find(User.class, id);  // MANAGED
    entityManager.remove(user);                      // REMOVED
}

// SQL at flush/commit:
// DELETE FROM user WHERE id = ?
```

**After commit:**
- Entity becomes Detached
- Row removed from database

**Note:** Before flush, you can bring a REMOVED entity back to MANAGED state using `persist()`

### 5. Reattaching Detached Entities (merge)

**merge()** copies detached entity state into a managed instance

```java
@Transactional
public User updateDetachedUser(User detachedUser) {
    User managedUser = entityManager.merge(detachedUser);  // MANAGED
    return managedUser;  // Returns managed instance, not the same object!
}
```

### Complete Lifecycle Example

```java
@Transactional
public void demonstrateLifecycle() {
    // 1. TRANSIENT
    User user = new User();
    user.setName("John");
    
    // 2. MANAGED
    entityManager.persist(user);
    
    // 3. Flush to DB (still MANAGED)
    entityManager.flush();           // INSERT executed
    
    // 4. DETACHED
    entityManager.detach(user);
    
    // 5. MANAGED again (new instance)
    User managedUser = entityManager.merge(user);
    
    // 6. REMOVED
    entityManager.remove(managedUser);
    
    // 7. Commit - DELETE executed, entity becomes DETACHED
}
```

---

## Entity Manager Lifecycle

### When is EntityManager Created?

**Key Rule:** ONE EntityManager per transaction (or per request without @Transactional)

### Scenario 1: Simple @Transactional Method

```java
@Service
public class UserService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Transactional
    public User createUser(String name, String email) {
        // ═══════════════════════════════════════════════════════
        // EntityManager CREATED here (beginning of method)
        // ═══════════════════════════════════════════════════════
        
        User user = new User(name, email);
        userRepository.save(user);  // Uses SAME EntityManager
        
        User found = userRepository.findById(user.getId()).get();
        // Still uses SAME EntityManager
        
        found.setEmail("new@email.com");  // Tracked by SAME EntityManager
        
        return found;
        
        // ═══════════════════════════════════════════════════════
        // EntityManager DESTROYED here (end of method)
        // Transaction commits, EntityManager closes
        // ═══════════════════════════════════════════════════════
    }
}
```

**Lifecycle Flow:**
```
Method starts
    ↓
EntityManager created (1 EntityManager)
    ↓
All operations use SAME EntityManager:
  - save()
  - findById()
  - setEmail() (dirty checking)
    ↓
Method ends
    ↓
Transaction commits
    ↓
EntityManager destroyed
```

### Scenario 2: Multiple @Transactional Methods (Default Propagation)

```java
@Service
public class UserService {
    
    @Autowired
    private OrderService orderService;
    
    @Transactional
    public void processUserOrder(Long userId, OrderDto orderDto) {
        // ═══════════════════════════════════════════════════════
        // EntityManager #1 CREATED HERE
        // ═══════════════════════════════════════════════════════
        
        User user = userRepository.findById(userId).get();
        user.setLastOrderDate(LocalDateTime.now());
        
        // Calling another @Transactional method
        orderService.createOrder(orderDto);
        // ⚠️ Does NOT create new EntityManager!
        // Reuses EntityManager #1 (REQUIRED propagation - default)
        
        // ═══════════════════════════════════════════════════════
        // EntityManager #1 DESTROYED HERE
        // ═══════════════════════════════════════════════════════
    }
}

@Service
public class OrderService {
    
    @Transactional  // Default: propagation = Propagation.REQUIRED
    public Order createOrder(OrderDto dto) {
        // Joins existing transaction
        // Uses SAME EntityManager from processUserOrder()
        
        Order order = new Order(dto.getItem(), dto.getPrice());
        return orderRepository.save(order);
    }
}
```

**Flow:**
```
processUserOrder() starts
    ↓
EntityManager #1 created
    ↓
user operations → EntityManager #1
    ↓
Calls createOrder()
    ↓
createOrder() joins existing transaction
    ↓
Reuses EntityManager #1
    ↓
order operations → EntityManager #1
    ↓
processUserOrder() ends
    ↓
EntityManager #1 destroyed, transaction commits
```

### Scenario 3: REQUIRES_NEW Propagation

```java
@Service
public class UserService {
    
    @Transactional
    public void updateUser(Long userId) {
        // ═══════════════════════════════════════════════════════
        // EntityManager #1 CREATED
        // ═══════════════════════════════════════════════════════
        
        User user = userRepository.findById(userId).get();
        user.setName("Updated");
        
        try {
            auditService.logUpdate(userId);
        } catch (Exception e) {
            // Audit failure doesn't affect user update
        }
        
        // ═══════════════════════════════════════════════════════
        // EntityManager #1 DESTROYED
        // ═══════════════════════════════════════════════════════
    }
}

@Service
public class AuditService {
    
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logUpdate(Long userId) {
        // ═══════════════════════════════════════════════════════
        // EntityManager #2 CREATED (NEW transaction!)
        // Parent transaction SUSPENDED
        // ═══════════════════════════════════════════════════════
        
        AuditLog log = new AuditLog(userId, "UPDATE");
        auditRepository.save(log);
        
        // ═══════════════════════════════════════════════════════
        // EntityManager #2 DESTROYED (commits independently)
        // Parent transaction RESUMED
        // ═══════════════════════════════════════════════════════
    }
}
```

**Flow:**
```
updateUser() starts
    ↓
EntityManager #1 created
    ↓
user operations → EntityManager #1
    ↓
Calls logUpdate()
    ↓
REQUIRES_NEW suspends parent transaction
    ↓
EntityManager #2 created (independent transaction)
    ↓
audit operations → EntityManager #2
    ↓
logUpdate() ends → EntityManager #2 commits & destroyed
    ↓
Parent transaction resumes
    ↓
updateUser() continues with EntityManager #1
    ↓
updateUser() ends → EntityManager #1 commits & destroyed
```

### Without @Transactional Ideal - (But Springboot Dispatcher servelet creates EM per Request)

```java
@Service
public class UserService {
    
    // NO @Transactional
    public void updateUser(Long userId) {
        // ────────────────────────────────────────────────
        // EntityManager #1 created for findById()
        User user = userRepository.findById(userId).get();
        // EntityManager #1 DESTROYED immediately
        // ────────────────────────────────────────────────
        
        user.setName("Updated Name");
        // ⚠️ No EntityManager tracking this change!
        // User is now DETACHED
        
        // ────────────────────────────────────────────────
        // EntityManager #2 created for save()
        userRepository.save(user);
        // EntityManager #2 DESTROYED
        // ────────────────────────────────────────────────
        
        // Problem: Created 2 EntityManagers instead of 1!
        // Dirty checking doesn't work
    }
}
```

**With @Transactional (Correct Approach):**
```java
@Transactional
public void updateUser(Long userId) {
    // ═══════════════════════════════════════════════════════
    // EntityManager created ONCE
    // ═══════════════════════════════════════════════════════
    
    User user = userRepository.findById(userId).get();
    
    user.setName("Updated Name");
    // EntityManager detects change (dirty checking)
    
    // NO need to call save()!
    // UPDATE generated automatically on commit
    
    // ═══════════════════════════════════════════════════════
    // EntityManager destroyed ONCE at end
    // ═══════════════════════════════════════════════════════
}
```
### Spring Boot Request Handling

```java
// Without @Transactional
@Service
public class PersonService {
    
    public void savePerson() {
        // Spring creates default EntityManager for the request
        Person person = new Person();
        personRepository.save(person);           // DB call - INSERT
        
        Person found = personRepository.findById(person.getId()).get();
        // No DB call - retrieved from Persistence Context cache
    }
}

// With @Transactional - Creates own EntityManager
@Service
public class PersonService {
    
    @Transactional
    public void savePersonTrans() {
        EntityManager em = EntityManagerFactoryUtils
            .getTransactionalEntityManager(entityManagerFactory);
        
        logger.info("EM HashCode: {}", System.identityHashCode(em));
        
        Person person = new Person();
        personRepository.save(person);           // DB call - INSERT
        
        Person found = personRepository.findById(person.getId()).get();
        // No DB call - same EntityManager, fetched from cache
        
        getSelf().getPersonTrans(found.getId());
    }
    
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void getPersonTrans(Integer id) {
        EntityManager em = EntityManagerFactoryUtils
            .getTransactionalEntityManager(entityManagerFactory);
        
        logger.info("EM HashCode: {}", System.identityHashCode(em));
        // Different EntityManager!
        
        Person found = personRepository.findById(id).get();
        // DB call WILL happen - different EntityManager
        // May throw error if parent transaction is suspended
        // and entity not yet committed
    }
}
```
### Key Rules Summary

✅ **ONE EntityManager Per:**
- One HTTP Request (if @Transactional not at service level)
- One @Transactional method
- One Transaction boundary

⚠️ **Multiple EntityManagers Created When:**
- No @Transactional - each repository call creates/destroys EntityManager
- `REQUIRES_NEW` propagation - forces new transaction = new EntityManager
- Multiple separate @Transactional methods called sequentially (non-nested)

---

## Second Level Cache (L2)

### What is L2 Cache?

The **Second Level Cache (L2)** is a session-factory-scoped cache that:
- Shared across multiple Persistence Contexts (EntityManagers)
- Shared across multiple requests/transactions
- Can be shared across different API endpoints
- Reduces database hits for frequently accessed data

**Difference from L1 Cache (Persistence Context):**
- L1: Per transaction/EntityManager (first-level cache)
- L2: Across all transactions/EntityManagers (second-level cache)

NOTE:
Two Entities, Two Save Methods (NO @Transactional)
```java
public void saveBoth() {
    personRepository.save(new Person()); // same EM Creates Persistence Context 1, commits, closes
    orderRepository.save(new Order()); // same EM  Creates Persistence Context 2, commits, closes
}
```
Behavior:
 Same EntityManager instance ✔
 Two separate transactions ✔
 Two separate persistence contexts ✔
No cross-entity managed state ✔

So:
Entities are not managed together
No shared first-level cache effect
No transactional consistency
