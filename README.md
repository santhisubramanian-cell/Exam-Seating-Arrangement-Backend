# Automated Exam Seating System - Backend Module
**Member Role**: Member 1 (Backend Developer)  
**Technology Stack**: Java 17, Spring Boot 3, Spring Security (JWT), Hibernate JPA, Maven  

---

## 🚀 Features Implemented
- **RESTful API Architecture**: Exposes endpoints for Students, Rooms, Departments, Subjects, Seating Allocations, and Reports.
- **Stateless JWT Security**: Secure authentication and password management using Spring Security 6 & BCrypt.
- **Interleaved Seating Algorithm**: Prevents adjacent cheating using Department Round-Robin and Year Interleaving.
- **Database Auto-Seeding**: Automatic initialization of admin credentials, default departments, and year-specific subjects.

---

## 🛠️ How to Run Locally

1. Ensure MySQL is running locally on port `3306` with database `exam_seating_db`.
2. Configure credentials in `src/main/resources/application.properties` if needed.
3. Build and run using Maven:
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```
4. Backend API runs on: `http://localhost:8080/api`

---

## 📤 GitHub Push Commands

```bash
git init
git add .
git commit -m "Add complete Spring Boot backend module"
git branch -M main
git remote add origin <YOUR_GITHUB_REPO_URL>
git push -u origin main
```
