# Secure Student Records Management System

**Course:** BIT3360 – Advanced Databases  
**Project:** Database Security practical prototype  
**Database:** MySQL 8.0  
**Application:** Java Swing with JDBC and BCrypt

## 1. Project overview

This prototype demonstrates database security for student records. It uses role-based access control (RBAC), separate MySQL accounts with different privileges, BCrypt password hashing, prepared statements, and an audit log.

### Application roles

- **ADMIN:** manages student records and application user accounts, and views audit logs.
- **LECTURER:** views, adds and updates student records. MySQL permissions do not allow this account to delete student records.
- **STUDENT:** views the record linked to their application account. The Java application filters the displayed record using the linked student ID.

The student row restriction is enforced by the application query, not by MySQL row-level security. The shared `bit_student` database account has SELECT permission on the students table; this is a prototype limitation and should be strengthened before production use.

## 2. Folder structure

```text
SecureStudentRecords/
├── database/
│   └── setup.sql
├── lib/
│   ├── jbcrypt-0.4.jar
│   └── mysql-connector-j-26.10.0.jar
├── src/
│   └── App.java
├── BIT3360_Security_Evidence/
├── README.md
└── .gitignore
```

## 3. Requirements

- Java Development Kit (JDK)
- MySQL Server 8.0
- MySQL Workbench (recommended for running the setup script)
- Visual Studio Code with Extension Pack for Java, or another Java IDE

## 4. Database setup

1. Start MySQL Server.
2. Open MySQL Workbench and connect using a MySQL administrator account.
3. Open `database/setup.sql`.
4. Execute the entire script.
5. Confirm that `bit3360_secure_records` contains `students`, `app_users`, and `audit_logs`.
6. Review the `SHOW GRANTS` results at the end of the script.

The script creates the database tables, three demonstration student records, three demo application logins, four restricted database accounts, and their grants. It uses `INSERT IGNORE` for the sample records and demo logins so rerunning the script does not create duplicates.

## 5.  application login accounts

| Role | Username | Password |
|---|---|---|
| Administrator | `Richard Phiri` | `Raygun5000` |
| Lecturer | `Fortune Jere` | `Lecturer123!` |
| Student | `Alintula Silwamba` | `Ali123!` |

The student  account is linked to the student number `ZUCO/BIT/004`.

## 6. Run the Java application

Open the project folder in VS Code. The project settings reference the JAR files in `lib/`.

You can run `src/App.java` using the Java extension's **Run** command. Alternatively, from PowerShell in the project root, compile and run with:

```powershell
javac -cp "lib/*" -d bin src/App.java
java -cp "bin;lib/*" App
```

On Windows, the classpath separator is a semicolon (`;`). If MySQL is not running, the database name or credentials do not match, or the JAR dependencies are missing, the application will not connect.

## 7. Security controls demonstrated

- **Authentication:** the application checks the submitted password against a BCrypt password hash stored in `app_users`.
- **Authorization / RBAC:** the application displays role-appropriate functions for administrators, lecturers and students.
- **Least privilege:** the application connects to MySQL using separate accounts for authentication, administrator, lecturer and student operations.
- **Prepared statements:** parameterized JDBC queries are used for database operations to reduce SQL injection risk.
- **Audit logging:** important application actions are recorded in `audit_logs`.
- **Database permission enforcement:** lecturer deletion and student write attempts are rejected by MySQL grants, not merely hidden in the interface.

## 8. Evidence

The `BIT3360_Security_Evidence` folder contains screenshots of the role dashboards, student management, audit logs and database permission tests. These images support the practical demonstration; they do not replace running the application and explaining the security decisions.

## 9. Important prototype limitations

- The JDBC database credentials are currently written in `src/App.java` for this classroom prototype. A production system should keep secrets outside source code, use environment-based configuration or a secret manager, and rotate credentials if exposed.
- Student-to-own-record filtering is currently performed by the Java application. The shared student database account has SELECT permission on the full students table, so this is not database-enforced row-level isolation.
- BCrypt protects application login passwords. The student records themselves are not encrypted at rest by this prototype.

## 10. Suggested demonstration sequence

1. Log in as administrator and demonstrate student/user management and audit logs.
2. Log in as lecturer and demonstrate viewing/updating a student record.
3. Attempt a lecturer DELETE operation using the lecturer MySQL account and show that MySQL rejects it.
4. Log in as a student and demonstrate the linked student record.
5. Attempt student INSERT or UPDATE using the student MySQL account and show that MySQL rejects it.
6. Explain the database grants and the limitations listed above.
