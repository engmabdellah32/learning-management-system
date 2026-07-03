# 🎓 Learning Management System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen)
![Docker](https://img.shields.io/badge/Docker-Ready-blue)
![MySQL](https://img.shields.io/badge/MySQL-8.4-blue)
![License](https://img.shields.io/badge/License-MIT-green)

A production-ready **Learning Management System (LMS)** built with **Spring Boot** following clean architecture principles.

The project provides secure authentication using JWT, role-based authorization, course management, quizzes, enrollments, reviews, certificates, and is fully containerized using Docker.

---

# ✨ Features

- 🔐 JWT Authentication & Authorization
- 👥 Role-based Access Control (Admin, Instructor, Student)
- 📚 Course Management
- 📖 Sections & Lessons
- 📝 Quizzes & Questions
- 🎯 Quiz Submission
- 🎓 Course Enrollment
- ⭐ Course Reviews & Ratings
- 🏆 Certificate Generation
- 🐳 Docker & Docker Compose Support
- 🛫 Flyway Database Migration
- 📄 Swagger API Documentation

---

# 🛠 Tech Stack

- Java 21
- Spring Boot 3
- Spring Security
- Spring Data JPA
- Hibernate
- MySQL
- Flyway
- Docker
- Docker Compose
- MapStruct
- Lombok
- Maven
- Swagger (OpenAPI)

---

# 📂 Project Structure

```
src
├── config
├── controller
├── dto
├── entity
├── exception
├── mapper
├── repository
├── security
├── service
└── validation
```

---

# 🚀 Getting Started

## Requirements

Before running the project make sure you have installed:

- Java 21
- Docker Desktop
- Git

---

# Clone Repository

```bash
git clone https://github.com/engmabdellah32/learning-management-system.git

cd learning-management-system
```

---

# Configure Environment Variables

Create a file named:

```
.env
```

in the project root.

Copy the following values:

```env
DB_USERNAME=root
DB_PASSWORD=root

JWT_SECRET=YOUR_BASE64_ENCODED_SECRET
```

> You can copy `.env.example` if available.

---

# Run using Docker

Start the application and MySQL database:

```bash
docker compose up --build
```

The first startup may take a minute because Docker builds the application image and Flyway executes database migrations.

---

# Stop the Application

```bash
docker compose down
```

To remove containers **and database data**:

```bash
docker compose down -v
```

---

# Database

The application uses **MySQL** running inside Docker.

Flyway automatically creates the database schema on startup.

A default administrator account is automatically created if it doesn't already exist.

---

# Default Administrator

Email

```
admin@lms.com
```

Password

```
Admin@123
```

---

# API Documentation

After the application starts successfully, open:

```
http://localhost:8080/swagger-ui/index.html
```

Swagger contains all available endpoints and allows you to test the API directly.

---

# Authentication

Login using the default administrator account or register a new student.

After a successful login you'll receive:

- Access Token
- Refresh Token

Use the access token in every protected request:

```
Authorization: Bearer YOUR_ACCESS_TOKEN
```

---

# Docker Services

The project starts two containers:

| Container | Description |
|------------|-------------|
| lms-app | Spring Boot Application |
| lms-mysql | MySQL Database |

---

# Useful Docker Commands

Build and run

```bash
docker compose up --build
```

Run existing containers

```bash
docker compose up
```

Stop containers

```bash
docker compose down
```

Remove containers and database

```bash
docker compose down -v
```

View logs

```bash
docker compose logs -f
```

---

# Environment Variables

| Variable | Description |
|----------|-------------|
| DB_USERNAME | MySQL username |
| DB_PASSWORD | MySQL password |
| JWT_SECRET | Base64 encoded JWT secret |

---

# Built With

- Spring Boot
- Spring Security
- Hibernate
- Flyway
- Docker
- MySQL
- MapStruct

---

# Future Improvements

- GitHub Actions CI/CD
- Cloud Deployment
- Email Notifications
- File Uploads
- Redis Caching

---

# License

This project was developed for learning purposes and portfolio demonstration.

