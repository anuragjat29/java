# Library Management System (Java + SQL)

Console-based project using Java 17, JDBC and SQLite.

## Features
- Add, search and delete books
- Register and list library members
- Issue and return books
- Track active issues
- List overdue books and calculate fines
- Prevent issuing unavailable books
- Use SQL joins, prepared statements and transactions

## Business rules
- Loan period: 14 days
- Late fine: Rs. 5 per day
- A book cannot be issued if no copies are available.
- A book with an active issue cannot be deleted.
- Member email addresses must be unique.

These are sample rules and can be modified.

## Requirements
- JDK 17+
- Maven 3.8+

Check installation:
```bash
java -version
mvn -version
```

## Run
Open a terminal in this folder (where `pom.xml` exists):
```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="com.anurag.library.Main"
```
Maven downloads the SQLite JDBC driver automatically. The `library.db` file is created in the project directory on first run.

## Database tables

**books:** id, title, author, total_copies, available_copies

**members:** id, name, email

**issued_books:** id, book_id, member_id, issue_date, due_date, return_date, fine

## Project structure
```text
LibraryManagementSystem/
├── pom.xml
├── README.md
└── src/main/java/com/anurag/library/
    ├── Book.java
    ├── Member.java
    ├── Database.java
    ├── Library.java
    └── Main.java
```

## Suggested manual test
1. Add a book with two copies.
2. Add a member.
3. Issue the book using the displayed IDs.
4. View active issues and note the Issue ID.
5. Return the book using that Issue ID.
6. Search for the book and confirm its available-copy count increased.

To test overdue reporting, temporarily change `LOAN_DAYS` in `Library.java` to `0`, issue a book, and check the overdue report on a later date. Restore it to `14`.

## Concepts to explain in an interview
- Encapsulation in `Book` and `Member`
- Separation of responsibilities between `Main`, `Library` and `Database`
- JDBC connection, `PreparedStatement` and `ResultSet`
- Primary keys and foreign keys
- INNER JOIN used to show issue details
- Transactions and rollback during issue/return operations
- Fine calculation using dates

Before submitting this as a portfolio project, run it yourself, test each feature, and make sure you can explain the implementation.
