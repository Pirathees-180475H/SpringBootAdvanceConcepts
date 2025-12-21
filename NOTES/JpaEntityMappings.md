# JPA One-to-One Relationship Mapping Guide

## Table of Contents
- [One-to-One Unidirectional](#one-to-one-unidirectional)
- [Cascade Types](#cascade-types)
- [Fetch Types](#fetch-types)
- [One-to-One Bidirectional](#one-to-one-bidirectional)
- [Handling JSON Serialization Issues](#handling-json-serialization-issues)

---

## One-to-One Unidirectional

In a unidirectional one-to-one relationship, only one entity holds a reference to the other.

### Key Characteristics
- **Parent (Owner)** entity contains the relationship mapping
- **Child** entity has no knowledge of the parent
- Foreign key is stored in the parent table
- Only `parent.getChild()` works; `child.getParent()` does **not** work

### Example: User → Address

```java
@Entity
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private String email;
    
    // User is the OWNER of the relationship
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id", referencedColumnName = "id")
    private Address address;
}
```

```java
@Entity
@Data
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String street;
    private String city;
    private String state;
    private String zipCode;
    
    // No reference back to User (unidirectional)
}
```

**Database Schema:**
```sql
-- USER table contains the foreign key
USER (id, name, email, address_id)
ADDRESS (id, street, city, state, zip_code)
```

**Usage:**
```java
// Create and save
User user = new User();
user.setName("John Doe");
user.setEmail("john@example.com");

Address address = new Address();
address.setStreet("123 Main St");
address.setCity("New York");
address.setZipCode("10001");

user.setAddress(address);
userRepository.save(user); // Saves both user and address (CascadeType.ALL)

// Retrieve
User retrievedUser = userRepository.findById(1L).get();
System.out.println(retrievedUser.getAddress().getCity()); // Works ✅

// This won't work in unidirectional
Address retrievedAddress = addressRepository.findById(1L).get();
// retrievedAddress.getUser(); // ❌ Method doesn't exist
```

### @JoinColumn Annotation

- **`name`**: Column name in the owner's table (User table) - default would be `address_id`
- **`referencedColumnName`**: Column name in the child's table (Address table) - usually the primary key (`id`)

**Default vs Custom Column Name:**
```java
// Default: creates column named "address_id"
@OneToOne(cascade = CascadeType.ALL)
private Address address;

// Custom: creates column named "user_address_fk"
@OneToOne(cascade = CascadeType.ALL)
@JoinColumn(name = "user_address_fk", referencedColumnName = "id")
private Address address;
```

### Composite Key Example

When the child entity has a composite primary key, use `@JoinColumns`:

```java
// Composite Key Class for Address
public class AddressCompositeKey implements Serializable {
    private String zipCode;
    private String houseNumber;
    
    // Default constructor
    public AddressCompositeKey() {}
    
    public AddressCompositeKey(String zipCode, String houseNumber) {
        this.zipCode = zipCode;
        this.houseNumber = houseNumber;
    }
    
    // equals() and hashCode() required
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AddressCompositeKey that = (AddressCompositeKey) o;
        return Objects.equals(zipCode, that.zipCode) && 
               Objects.equals(houseNumber, that.houseNumber);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(zipCode, houseNumber);
    }
}
```

```java
@Entity
@IdClass(AddressCompositeKey.class)
@Data
public class Address {
    @Id
    private String zipCode;
    
    @Id
    private String houseNumber;
    
    private String street;
    private String city;
    private String state;
}
```

```java
@Entity
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private String email;
    
    // Mapping to Address with composite key
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumns({
        @JoinColumn(name = "address_zip", referencedColumnName = "zipCode"),
        @JoinColumn(name = "address_house", referencedColumnName = "houseNumber")
    })
    private Address address;
}
```

**Database Schema:**
```sql
USER (id, name, email, address_zip, address_house)
ADDRESS (zip_code, house_number, street, city, state)
```

---

## Cascade Types

Cascade types determine how operations on the parent entity affect the child entity.

### Available Cascade Types

| Cascade Type | Description | Use Case |
|-------------|-------------|----------|
| **ALL** | Applies all cascade operations | When child cannot exist without parent |
| **PERSIST** | Insert parent → Insert child | When creating new entities together |
| **MERGE** | Update parent → Update child | When updating entities together |
| **REMOVE** | Delete parent → Delete child | When child should be deleted with parent |
| **REFRESH** | Refresh parent → Refresh child from DB | Rarely used - bypasses persistence context |
| **DETACH** | Detach parent → Detach child from PC | When removing entities from persistence context |

### Example Usage

```java
@Entity
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    
    // Only persist operations cascade
    @OneToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "address_id")
    private Address address;
}
```

**Behavior with Different Cascade Types:**

```java
// WITH CascadeType.ALL
User user = new User();
user.setName("John Doe");

Address address = new Address();
address.setStreet("123 Main St");
address.setCity("New York");

user.setAddress(address);
entityManager.persist(user); // ✅ Both user AND address are saved

entityManager.remove(user); // ✅ Both user AND address are deleted

// WITHOUT cascade (or only PERSIST)
User user = new User();
user.setName("John Doe");

Address address = new Address();
address.setStreet("123 Main St");

user.setAddress(address);
entityManager.persist(address); // ⚠️ Must save address first
entityManager.persist(user);    // Then save user

entityManager.remove(user);    // ⚠️ Only user is deleted
// Address remains in database (orphaned - no user references it)
```

### Real-World Scenario

**Why use CascadeType.ALL for User-Address?**

When a user is deleted, their address should also be deleted because:
- The address is specific to that user
- An address without a user has no meaning in the system
- We don't want orphaned address records

```java
@Entity
public class User {
    @Id
    private Long id;
    
    // When user is deleted, address should also be deleted
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id")
    private Address address;
}
```

### Important Note

**If you specify only certain cascade types, other operations won't cascade automatically.**

```java
// Example: Only PERSIST cascades
@OneToOne(cascade = CascadeType.PERSIST)
@JoinColumn(name = "address_id")
private Address address;

// Operations:
entityManager.persist(user);  // ✅ Address is also saved
entityManager.merge(user);    // ❌ Address is NOT updated
entityManager.remove(user);   // ❌ Address is NOT deleted
```

**Using Multiple Cascade Types:**
```java
@OneToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE})
@JoinColumn(name = "address_id")
private Address address;
```

---

## Fetch Types

Fetch types control **when** related entities are loaded from the database.

### Default Fetch Types

| Relationship | Default | Reason |
|-------------|---------|--------|
| `@OneToOne` | **EAGER** | Single child expected |
| `@ManyToOne` | **EAGER** | Single parent expected |
| `@OneToMany` | **LAZY** | Multiple children - load on demand |
| `@ManyToMany` | **LAZY** | Multiple entities - load on demand |

### Rationale

JPA assumes that when there's only **one** related entity (right side = "One"), it's likely needed most of the time, so it fetches eagerly by default.

**Think of it this way:**
- `@OneToOne` (User → Address): "One" on the right → Only 1 address → Probably need it → **EAGER**
- `@OneToMany` (User → Orders): "Many" on the right → Could be 100s of orders → Load when needed → **LAZY**

### EAGER Loading (Default for @OneToOne)

```java
@Entity
public class User {
    @Id
    private Long id;
    
    // EAGER by default
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id")
    private Address address;
}
```

**Query Behavior:**
```java
// Single query loads both User and Address
User user = userRepository.findById(1L);

// Generated SQL (simplified):
// SELECT u.*, a.* 
// FROM user u 
// LEFT JOIN address a ON u.address_id = a.id 
// WHERE u.id = 1

System.out.println(user.getAddress().getCity()); // ✅ No additional query needed
```

### LAZY Loading (Override Default)

```java
@Entity
public class User {
    @Id
    private Long id;
    
    // Override to LAZY
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "address_id")
    private Address address;
}
```

**Query Behavior:**
```java
// Only User is loaded initially
User user = userRepository.findById(1L);

// Generated SQL:
// SELECT u.* FROM user u WHERE u.id = 1
// Address is a proxy - not yet loaded

System.out.println(user.getName()); // ✅ Works fine

System.out.println(user.getAddress().getCity()); 
// NOW triggers second query:
// SELECT a.* FROM address a WHERE a.id = ?
```

### ⚠️ Common LAZY Loading Pitfall

**Problem:** Returning a LAZY-loaded entity in an API without accessing the child property

```java
@RestController
public class UserController {
    
    @Autowired
    private UserRepository userRepository;
    
    @GetMapping("/users/{id}")
    public User getUser(@PathVariable Long id) {
        User user = userRepository.findById(id).get();
        // address is LAZY - not loaded yet
        // Transaction ends here (after method returns)
        return user; // ❌ LazyInitializationException or HTTP 500
    }
}
```

**Why does it fail?**
- Jackson (JSON serializer) tries to access `user.getAddress()` to serialize it
- By this time, the Hibernate session is closed
- Cannot load the lazy relationship → Exception

**Solutions:**

### Solution 1: `@JsonIgnore` (Exclude from JSON)

```java
@Entity
@Data
public class User {
    @Id
    private Long id;
    
    private String name;
    private String email;
    
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id")
    @JsonIgnore // Jackson won't try to serialize this
    private Address address;
}
```

**JSON Response:**
```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@example.com"
  // address is not included
}
```

### Solution 2: Use DTOs (Recommended)

```java
// Data Transfer Object
public class UserDTO {
    private Long id;
    private String name;
    private String email;
    // No address field - explicit control
    
    public UserDTO(User user) {
        this.id = user.getId();
        this.name = user.getName();
        this.email = user.getEmail();
    }
    
    // Getters and setters
}

@RestController
public class UserController {
    
    @GetMapping("/users/{id}")
    public UserDTO getUser(@PathVariable Long id) {
        User user = userRepository.findById(id).get();
        return new UserDTO(user); // ✅ Only selected fields
    }
}
```

### Solution 3: Access Property Inside Transaction

```java
@RestController
public class UserController {
    
    @Transactional // Keep session open
    @GetMapping("/users/{id}")
    public User getUser(@PathVariable Long id) {
        User user = userRepository.findById(id).get();
        user.getAddress(); // Force load while in transaction
        return user; // ✅ Now works
    }
}
```

### Solution 4: Use EAGER Fetch

```java
@Entity
public class User {
    @Id
    private Long id;
    
    // Back to EAGER (or just remove fetch attribute as it's default)
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "address_id")
    private Address address;
}
```

---

## One-to-One Bidirectional

In a bidirectional relationship, both entities can access each other.

### Key Characteristics
- Both entities have references to each other
- Only **one** table holds the foreign key (the owner/parent)
- Must specify the owner side with `@JoinColumn`
- Must specify the inverse side with `mappedBy`

### Example: User ↔ Address

```java
@Entity
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private String email;
    
    // OWNER side: has @JoinColumn
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id", referencedColumnName = "id")
    private Address address;
}
```

```java
@Entity
@Data
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String street;
    private String city;
    private String state;
    private String zipCode;
    
    // INVERSE side: has mappedBy (refers to field name in User)
    @OneToOne(mappedBy = "address")
    private User user;
}
```

**Database Schema:**
```sql
-- Only USER table has the foreign key
USER (id, name, email, address_id)
ADDRESS (id, street, city, state, zip_code)
-- No user_id column in ADDRESS table
```

### Understanding `mappedBy`

The `mappedBy` attribute points to the **field name** in the owner entity:

```java
// In Address entity
@OneToOne(mappedBy = "address") // "address" is the field name in User class
private User user;
```

This tells JPA: 
- "Don't create a foreign key column in the ADDRESS table"
- "The relationship is already mapped by the `address` field in the User entity"
- "User is the owner, Address is the inverse side"

### Usage Example

```java
// Create and save
User user = new User();
user.setName("John Doe");
user.setEmail("john@example.com");

Address address = new Address();
address.setStreet("123 Main St");
address.setCity("New York");
address.setZipCode("10001");

user.setAddress(address);
address.setUser(user); // Set both sides for bidirectional

userRepository.save(user); // Saves both (CascadeType.ALL)

// Retrieve and navigate both ways
User retrievedUser = userRepository.findById(1L).get();
System.out.println(retrievedUser.getAddress().getCity()); // ✅ Works

Address retrievedAddress = addressRepository.findById(1L).get();
System.out.println(retrievedAddress.getUser().getName()); // ✅ Also works!
```

### Helper Methods for Bidirectional Relationships

It's a good practice to create helper methods that maintain both sides:

```java
@Entity
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id")
    private Address address;
    
    // Helper method to set both sides
    public void setAddress(Address address) {
        this.address = address;
        if (address != null) {
            address.setUser(this);
        }
    }
}
```

---

## Handling JSON Serialization Issues

### The Problem: Infinite Recursion

In bidirectional relationships, Jackson (JSON serializer) can cause infinite loops:

```
User → Address → User → Address → User → ... 
(StackOverflowError or infinite JSON)
```

**Example of the problem:**
```java
@GetMapping("/users/{id}")
public User getUser(@PathVariable Long id) {
    return userRepository.findById(id).get();
    // Jackson tries to serialize:
    // User → includes Address → includes User → includes Address → ...
    // 💥 StackOverflowError
}
```

### Solution 1: `@JsonIgnore` (Breaks one direction)

Ignore one side of the relationship in JSON output:

```java
@Entity
@Data
public class User {
    @Id
    private Long id;
    
    private String name;
    private String email;
    
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id")
    private Address address;
}

@Entity
@Data
public class Address {
    @Id
    private Long id;
    
    private String street;
    private String city;
    
    @OneToOne(mappedBy = "address")
    @JsonIgnore // This won't be included in JSON
    private User user;
}
```

**JSON Output when fetching User:**
```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@example.com",
  "address": {
    "id": 1,
    "street": "123 Main St",
    "city": "New York"
  }
}
```

**JSON Output when fetching Address:**
```json
{
  "id": 1,
  "street": "123 Main St",
  "city": "New York"
}
```

✅ **Pros:** Simple, prevents infinite recursion  
❌ **Cons:** Loses bidirectional navigation in JSON

---

### Solution 2: `@JsonManagedReference` and `@JsonBackReference`

Parent-child relationship where child doesn't serialize parent:

```java
@Entity
@Data
public class User {
    @Id
    private Long id;
    
    private String name;
    private String email;
    
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id")
    @JsonManagedReference // Forward part of reference
    private Address address;
}

@Entity
@Data
public class Address {
    @Id
    private Long id;
    
    private String street;
    private String city;
    
    @OneToOne(mappedBy = "address")
    @JsonBackReference // Back part (won't be serialized)
    private User user;
}
```

**JSON Output when fetching User:**
```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@example.com",
  "address": {
    "id": 1,
    "street": "123 Main St",
    "city": "New York"
  }
}
```

**JSON Output when fetching Address:**
```json
{
  "id": 1,
  "street": "123 Main St",
  "city": "New York"
}
```

✅ **Pros:** Clear parent-child semantics, prevents recursion  
❌ **Cons:** Child never includes parent in JSON

---

### Solution 3: `@JsonIdentityInfo` (Recommended for Bidirectional) ⭐

Handles bidirectional serialization elegantly using object IDs:

```java
@Entity
@Data
@JsonIdentityInfo(
    generator = ObjectIdGenerators.IntSequenceGenerator.class,
    property = "@id"
)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private String email;
    
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "address_id")
    private Address address;
}

@Entity
@Data
@JsonIdentityInfo(
    generator = ObjectIdGenerators.IntSequenceGenerator.class,
    property = "@id"
)
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String street;
    private String city;
    private String state;
    private String zipCode;
    
    @OneToOne(mappedBy = "address")
    private User user;
}
```

**JSON Output when fetching User:**
```json
{
  "@id": 1,
  "id": 1,
  "name": "John Doe",
  "email": "john@example.com",
  "address": {
    "@id": 2,
    "id": 1,
    "street": "123 Main St",
    "city": "New York",
    "state": "NY",
    "zipCode": "10001",
    "user": 1
  }
}
```

Notice:
- First occurrence of User has full data
- `address.user` is just the ID reference `1`, not the full object again
- This prevents infinite recursion while maintaining both directions

**JSON Output when fetching Address:**
```json
{
  "@id": 1,
  "id": 1,
  "street": "123 Main St",
  "city": "New York",
  "state": "NY",
  "zipCode": "10001",
  "user": {
    "@id": 2,
    "id": 1,
    "name": "John Doe",
    "email": "john@example.com",
    "address": 1
  }
}
```

✅ **Pros:** 
- Both directions work in JSON
- No infinite recursion
- First occurrence has full data, subsequent references use ID
- Most flexible solution

❌ **Cons:** 
- Adds `@id` property to JSON
- Slightly more complex JSON structure

---

### Solution 4: DTOs (Best Practice for Production) 🏆

Use Data Transfer Objects to have complete control over JSON structure:

```java
// User DTO
public class UserDTO {
    private Long id;
    private String name;
    private String email;
    private AddressDTO address;
    
    public UserDTO(User user) {
        this.id = user.getId();
        this.name = user.getName();
        this.email = user.getEmail();
        if (user.getAddress() != null) {
            this.address = new AddressDTO(user.getAddress());
        }
    }
    // Getters and setters
}

// Address DTO (without user reference)
public class AddressDTO {
    private Long id;
    private String street;
    private String city;
    private String state;
    private String zipCode;
    
    public AddressDTO(Address address) {
        this.id = address.getId();
        this.street = address.getStreet();
        this.city = address.getCity();
        this.state = address.getState();
        this.zipCode = address.getZipCode();
        // Note: No user field - we break the cycle here
    }
    // Getters and setters
}

// Controller
@RestController
public class UserController {
    
    @GetMapping("/users/{id}")
    public UserDTO getUser(@PathVariable Long id) {
        User user = userRepository.findById(id).orElseThrow();
        return new UserDTO(user); // Clean, controlled JSON
    }
}
```

**JSON Output:**
```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@example.com",
  "address": {
    "id": 1,
    "street": "123 Main St",
    "city": "New York",
    "state": "NY",
    "zipCode": "10001"
  }
}
```

✅ **Pros:**
- Complete control over JSON structure
- No entity annotations needed
- Better security (don't expose internal entity structure)
- Can easily create different views (UserSummaryDTO, UserDetailDTO, etc.)
- Prevents lazy loading issues

❌ **Cons:**
- More code to write
- Need to maintain DTOs alongside entities

---

## Best Practices Summary

### 1. Choose the Right Owner
The entity that "owns" the relationship (has business meaning) should have `@JoinColumn`:
```java
// User "has" an Address - User is the owner
@Entity
public class User {
    @OneToOne
    @JoinColumn(name = "address_id")
    private Address address;
}
```

### 2. Use Appropriate Cascade Types
```java
// When child cannot exist without parent
@OneToOne(cascade = CascadeType.ALL)

// When you need fine-grained control
@OneToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
```

### 3. Be Mindful of Fetch Types
```java
// Use LAZY for better performance when child isn't always needed
@OneToOne(fetch = FetchType.LAZY)

// But remember to handle LazyInitializationException in APIs
```

### 4. Handle JSON Serialization
**For quick prototypes:** Use `@JsonIdentityInfo`
```java
@JsonIdentityInfo(generator = ObjectIdGenerators.IntSequenceGenerator.class, property = "@id")
```

**For production applications:** Use DTOs
```java
public class UserDTO {
    // Controlled fields only
}
```

### 5. Set Both Sides in Bidirectional Relationships
```java
user.setAddress(address);
address.setUser(user); // Don't forget this!
```

Or use helper methods:
```java
public void setAddress(Address address) {
    this.address = address;
    if (address != null) {
        address.setUser(this);
    }
}
```

---

## Quick Reference Table

### Annotations Summary

| Annotation | Purpose | Location | Example |
|-----------|---------|----------|---------|
| `@OneToOne` | Define relationship | Both sides | `@OneToOne(cascade = CascadeType.ALL)` |
| `@JoinColumn` | Specify foreign key column | Owner side only | `@JoinColumn(name = "address_id")` |
| `@JoinColumns` | Multiple foreign keys | Owner side only | For composite keys |
| `mappedBy` | Specify inverse side | Inverse side only | `@OneToOne(mappedBy = "address")` |
| `cascade` | Operation propagation | Owner or both | `cascade = CascadeType.ALL` |
| `fetch` | Loading strategy | Either side | `fetch = FetchType.LAZY` |
| `@JsonIgnore` | Exclude from JSON | Either side | Break one direction |
| `@JsonManagedReference` | Forward reference | Owner side | Parent in parent-child |
| `@JsonBackReference` | Back reference | Inverse side | Child in parent-child |
| `@JsonIdentityInfo` | Handle circular refs | Both entities | Use object IDs |

### Cascade Types Quick Reference

| Type | Create | Update | Delete | Use When |
|------|--------|--------|--------|----------|
| ALL | ✅ | ✅ | ✅ | Child can't exist without parent |
| PERSIST | ✅ | ❌ | ❌ | Only create together |
| MERGE | ❌ | ✅ | ❌ | Only update together |
| REMOVE | ❌ | ❌ | ✅ | Only delete together |
| REFRESH | Special | Special | ❌ | Rarely used |
| DETACH | N/A | N/A | N/A | Remove from context |

### Fetch Types Quick Reference

| Scenario | Use | Reason |
|----------|-----|--------|
| Address always needed with User | EAGER | Avoid extra query |
| Address rarely needed | LAZY | Better performance |
| API returns User without Address | LAZY + `@JsonIgnore` or DTO | Avoid lazy loading exception |

---

## Common Pitfalls and Solutions

### Pitfall 1: Forgetting to set both sides in bidirectional relationships
```java
// ❌ Wrong
user.setAddress(address);
// Missing: address.setUser(user);

// ✅ Correct
user.setAddress(address);
address.setUser(user);
```

### Pitfall 2: Using wrong side for @JoinColumn
```java
// ❌ Wrong - both sides have @JoinColumn
@Entity
public class User {
    @OneToOne
    @JoinColumn(name = "address_id")
    private Address address;
}

@Entity
public class Address {
    @OneToOne
    @JoinColumn(name = "user_id") // Wrong!
    private User user;
}

// ✅ Correct - only owner has @JoinColumn
@Entity
public class Address {
    @OneToOne(mappedBy = "address")
    private User user;
}
```

### Pitfall 3: LazyInitializationException in REST APIs
```java
// ❌ Wrong
@GetMapping("/users/{id}")
public User getUser(@PathVariable Long id) {
    return userRepository.findById(id).get();
}

// ✅ Correct - Use DTO
@GetMapping("/users/{id}")
public UserDTO getUser(@PathVariable Long id) {
    User user = userRepository.findById(id).orElseThrow();
    return new UserDTO(user);
}
```

### Pitfall 4: Orphaned records without cascade
```java
// ❌ Wrong - address remains orphaned after user deletion
@OneToOne
@JoinColumn(name = "address_id")
private Address address;

// ✅ Correct - address is deleted with user
@OneToOne(cascade = CascadeType.ALL)
@JoinColumn(name = "address_id")
private Address address;
```

---

## Conclusion

One-to-One relationships in JPA are powerful but require careful consideration of: