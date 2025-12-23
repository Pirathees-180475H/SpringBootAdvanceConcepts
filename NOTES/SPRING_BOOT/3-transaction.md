# Spring Transaction Management Guide

## Configuration

### @EnableTransactionManagement
- Required for older Spring Boot versions
- **Latest versions**: Not needed (auto-configured)

### @Transactional
- Internally uses AOP (Aspect-Oriented Programming)
- Implements ACID properties
- Works with `@Around` aspect

---

## Transaction Manager Types

Spring provides several transaction manager implementations:

1. **JDBC Transaction Manager**
2. **Hibernate Transaction Manager**
3. **JPA Transaction Manager**
4. **JTA Transaction Manager**

---

## Transaction Management Approaches

### 1. Declarative Transaction Management

Add `@Transactional` annotation on methods - this is the declarative approach.

- Spring Boot automatically chooses the appropriate transaction manager based on the underlying data source
- You can also create a custom configuration bean to specify your own transaction manager:

```java
@Transactional(transactionManager="customTransactionManager")
```

### 2. Programmatic Transaction Management

Write your own transaction logic for commit, rollback, etc.

- Provides more flexibility
- Useful for external calls and updates in different places

---

## Transaction Propagation

### Internal vs External Calls

#### Internal Calls (within same service)
- Methods run in the **SAME transaction**
- Internal calls **CANNOT** decide propagation (REQUIRES_NEW, NOT_SUPPORTED, etc) - **IGNORED**
- **Private methods**: ALWAYS ignored (proxy can't intercept private) ❌
- **Public methods**: IGNORED if called internally (bypasses proxy) ❌

**Solution for public methods**: Use SELF injection to go through proxy
```java
self.method() → Goes through proxy → Propagation works ✅
```

#### External Calls (different service)
- Methods can have their own transaction based on propagation
- If no `@Transactional` specified, joins parent by default (REQUIRED is default)
- Always goes through proxy → Propagation always works ✅

---

### Propagation Types

| Propagation Level | Behavior |
|------------------|----------|
| **REQUIRED** | Join existing transaction or create new one |
| **REQUIRES_NEW** | Always create new transaction, suspend parent |
| **SUPPORTS** | Optional TX - join if exists or execute without TX |
| **NOT_SUPPORTED** | Run without any TX, suspend parent transaction |
| **MANDATORY** | TX required, throws error if none exists |
| **NEVER** | TX forbidden, throws error if TX exists |
| **NESTED** | Savepoint-based rollback |

---

## Transaction Isolation

### Common Problems

#### 1. Dirty Read Problem
- **T1** reads uncommitted data of **T2**
- **T2** may not commit/rollback, so data visible to **T1** is dirty

#### 2. Non-Repeatable Read Problem
- **T1** reads the same row in different places
- Values are different each time (because **T2** changed the values)
- Affects single row reads

#### 3. Phantom Read Problem
- Similar to non-repeatable read, but for queries rather than single rows
- Same query returns different number of rows

**Example**:
- **T1** executes: `SELECT * FROM invoice WHERE amount > 1000` → returns 5 rows
- **T2** updates another invoice's amount to 10001
- **T1** queries again → returns 6 rows

---

### Database Locks

#### 1. Shared Locks (Read Lock)
- If **T1** puts a read lock, other transactions can:
  - Put read locks and read
  - **Cannot** write (exclusive lock)

#### 2. Exclusive Locks (Write Lock)
- If **T1** puts a write lock, others **cannot** read or write

---

### Isolation Levels

| Isolation Level | Dirty Read | Non-Repeatable Read | Phantom Read | Concurrency |
|----------------|------------|---------------------|--------------|-------------|
| **READ_UNCOMMITTED** | Yes | Yes | Yes | High |
| **READ_COMMITTED** | No | Yes | Yes | Medium-High |
| **REPEATABLE_READ** | No | No | Yes | Medium-Low |
| **SERIALIZABLE** | No | No | No | Low |

*Note: Concurrency ability reduces as isolation level increases*

---

### Locking Strategies Behind Isolation Levels

#### READ_UNCOMMITTED
- **Locks**: No read or write locks on rows
- **Use case**: Only useful for read-only applications
- **Implications**: All read problems are possible

#### READ_COMMITTED (Default for most databases)
- **Read lock**: Acquired and released as soon as read is done
- **Write lock**: Acquired and released only at transaction end
- **Effects**:
  - Dirty Read: **Not possible** (exclusive lock prevents reading uncommitted data,since if T2 writes (exclusive lock), T1 cannot read that uncommitted data)
  - Non-Repeatable Read: **Possible** (since T1 reads R1 (releases read lock), T2 commits (releases write lock), and T1 can read the new changes made by T2)
  - Phantom Read: **Possible** (new rows may appear in query results,because new or modified rows by T2 may appear in T1’s query results)

#### REPEATABLE_READ
- **Read lock**: Acquired and held until transaction commits
- **Write lock**: Acquired and released only at transaction end
- **Effects**:
  - Dirty Read: **Not possible** Not possible, since if T2 writes (exclusive lock), T1 cannot read that uncommitted data
  - Non-Repeatable Read: **Not possible** (read lock held until commit,since T1 holds the read lock until commit, preventing T2 from writing the same rows)
  - Phantom Read: **Possible** (new rows may be inserted,since T2 may insert or modify different rows that affect T1’s query results)

#### SERIALIZABLE
- Same locks as REPEATABLE_READ, plus:
- **Range locks**: Locks all rows in the range specified by a query
- **Effects**: Prevents all read problems (dirty, non-repeatable, phantom)
- Ensures transactions execute serially

---

## Entity and Field Level Locks

Beyond transaction isolation levels, you can apply locks at:
- **Entity level** (table locks)
- **Field level** (row locks)

> **Note**: Even with isolation levels like READ_COMMITTED or REPEATABLE_READ, concurrent transactions can still interfere because isolation levels operate at the transaction level.

---

## Optimistic vs Pessimistic Locking

### Optimistic Locking

Uses a version field to detect concurrent modifications.

**Characteristics**:
- No database lock during reads
- At commit time, checks if another transaction modified the entity
- If conflict occurs → transaction rolls back
- **Use case**: Low contention, read-heavy applications

**Implementation**:
```java
@Version  // Optimistic lock field
private Long version;
```

### Pessimistic Locking

Uses database locks (row-level locks) when reading or updating entities.

**Characteristics**:
- Prevents other transactions from reading/writing the same entity until lock is released
- **Use case**: High contention, critical updates (e.g., bank transactions, inventory)
- No change in entity class, code is in service layer

**Implementation**:
```java
@Transactional
public void transferMoneyPessimistic(Long fromId, Long toId, BigDecimal amount) {
    // Acquire PESSIMISTIC_WRITE lock on the entities
    Account from = entityManager.find(Account.class, fromId, LockModeType.PESSIMISTIC_WRITE);
    Account to = entityManager.find(Account.class, toId, LockModeType.PESSIMISTIC_WRITE);

    from.setBalance(from.getBalance().subtract(amount));
    to.setBalance(to.getBalance().add(amount));

    // Changes automatically flushed at transaction commit
}
```

---

## Isolation Level Limitations & Solutions

### READ_COMMITTED Limitation

Guarantees that a transaction cannot read uncommitted changes, but **does not prevent** data from being updated between reads within the same transaction.

**Example**:
```sql
-- T1 starts
SELECT balance FROM Account WHERE id=1;  -- reads 100

-- T2 starts
UPDATE Account SET balance = 150 WHERE id=1;
COMMIT;

-- T1 reads again
SELECT balance FROM Account WHERE id=1;  -- reads 150
```

**Problem**: T1 read different values for the same entity (non-repeatable read)

**Solution**: Use entity-level locks (Optimistic or Pessimistic)

### REPEATABLE_READ Limitation

Guarantees that a transaction reads the same row values for repeated reads, but **cannot prevent** new rows from being inserted or deleted (phantom problem).

**Example**:
```sql
-- T1
SELECT * FROM Invoice WHERE amount > 1000;  -- returns 5 rows

-- T2
INSERT INTO Invoice(amount) VALUES (1500);
COMMIT;

-- T1
SELECT * FROM Invoice WHERE amount > 1000;  -- now returns 6 rows
```

**Problem**: T1 sees a different set of rows (phantom read)

**Solution**: Use entity-level locks (Optimistic or Pessimistic)

---

## Key Takeaway

> **Problems of isolation levels can be solved by Optimistic OR Pessimistic Locking**

Choose the appropriate locking strategy based on your application's concurrency requirements and contention levels.
