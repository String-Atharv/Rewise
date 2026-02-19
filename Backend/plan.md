# 🚀 Rewise – Full Project Development Plan

---

# 📌 Project Overview

Rewise is an AI-powered daily revision platform designed to strengthen long-term concept retention through automated, scheduled, tricky quizzes.

This project will be built **step-by-step**, starting with the backend first, fully testing it via Postman, and only then moving to frontend and mobile integration to avoid architectural mistakes.

The system is designed to be:

- Backend-first
- Scalable
- Cleanly architected
- Mobile-first (with web support)
- AI-integrated
- Production-ready

---

# 🧠 Core Philosophy

Rewise is **NOT** a simple quiz app.

It is a:

- Concept depth validation system  
- Misconception detection engine  
- Automated habit-building platform  
- AI-assisted adaptive reinforcement system  

The questions must:

- Be tricky  
- Target conceptual understanding  
- Include common misconceptions  
- Provide structured explanations  

---

# 🛠 Tech Stack

## Backend
- Java 17+
- Spring Boot
- Spring Data JPA
- Spring Security (JWT)
- Spring Scheduler
- Lombok
- Validation API

## Database
- PostgreSQL (Docker during development)

## AI Integration
- Google Gemini API (Free Tier)

## Notifications
- Firebase Cloud Messaging (FCM)

## Frontend (Later Phase)
- React (Web)
- React Native (Mobile – primary focus)

---

# 🎯 MVP Scope (Phase 1 – Backend Only)

We will build only the backend first with:

1. User Registration
2. User Login (JWT)
3. Topic Management
4. User Topic Preferences (scheduled time + difficulty)
5. Static Quiz Generation (NO AI initially)
6. Quiz Submission
7. Streak Tracking
8. Scheduler for daily quiz creation

No frontend.
No mobile.
No AI yet.
No notifications yet.

---


---

# 🔵 Phase 1 – Backend Foundation

## Objective
Set up a clean Spring Boot backend with database connectivity and project structure.

## Tasks
- Initialize Spring Boot project
- Configure PostgreSQL (Docker)
- Setup JPA configuration
- Create layered architecture:
  - Controller
  - Service
  - Repository
  - Model
  - DTO
- Configure global exception handling
- Setup environment variable support

## Deliverable
Backend skeleton running and connected to database.

---

# 🔵 Phase 2 – Authentication System

## Objective
Implement secure user authentication using JWT.

## Tasks
- Create User entity
- Implement registration endpoint
- Implement login endpoint
- Configure Spring Security
- Generate and validate JWT tokens
- Secure all protected routes
- Hash passwords using BCrypt

## Endpoints

# 🔵 Phase 3 – Core Domain Models

## Objective
Create main entities and database schema.

## Entities
- Topic
- UserPreference
- Quiz
- Question
- UserAttempt
- Streak

## Tasks
- Define entity relationships
- Add proper constraints
- Implement repository interfaces
- Create DTOs for safe data transfer

## Deliverable
All core models created and database schema stable.

---

# 🔵 Phase 4 – Static Quiz System (No AI Yet)

## Objective
Build a complete quiz flow using static questions.

## Tasks
- Create quiz generation service
- Fetch 5 static questions per topic
- Save quiz and questions
- Implement quiz submission logic
- Implement streak update logic

## Endpoints


## Deliverable
User can receive and complete daily quiz successfully.

---

# 🔵 Phase 5 – Scheduler Implementation

## Objective
Automatically generate daily quizzes based on user-selected time.

## Tasks
- Enable Spring Scheduler
- Run cron job every minute
- Match users by scheduledTime
- Generate quiz automatically
- Mark quiz as PENDING

## Deliverable
Automatic daily quiz generation working.

---

# 🔵 Phase 6 – Backend Testing (Postman)

## Objective
Thoroughly test backend before AI and frontend.

## Tasks
- Test registration & login
- Test topic creation
- Test preference setup
- Trigger scheduler manually
- Fetch quiz
- Submit quiz
- Validate streak updates
- Check validation & error handling

## Deliverable
Fully stable backend system.

---

# 🔵 Phase 7 – AI Integration (Google Gemini)

## Objective
Replace static question generation with AI-based tricky question generation.

## Tasks
- Create GeminiService
- Build structured prompt
- Enforce strict JSON output
- Parse and validate AI response
- Add timeout handling
- Add retry mechanism
- Add rate limiting (free tier protection)

## Deliverable
AI-generated tricky quizzes integrated successfully.

---

# 🔵 Phase 8 – Notification System (Firebase FCM)

## Objective
Send daily push notifications to users.

## Tasks
- Create UserDevice entity
- Store FCM device tokens
- Implement NotificationService
- Send push when quiz is generated
- Add deep-linking payload
- Handle invalid token removal

## Endpoint

