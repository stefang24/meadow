# 🌿 Meadow - ByStudents4Students

---

**Mobile application for connecting students for collaborative learning and socializing**

Meadow is an Android application designed exclusively for students, created to enable easy and secure connections with peers for collaborative studying, exam preparation, project work, or informal activities. Registration is only allowed through academic email addresses, ensuring that all users are verified students.

---

## 📱 About the Project

Meadow solves the problem of finding peers with whom students can study the same subjects, share materials, work on projects, or simply meet for coffee. Unlike traditional social networks that aren't optimized for the academic community, Meadow provides a completely student-oriented, verified, and secure space for connections.

### ✨ Key Features

- 🎓 **Verified academic community** - Access only with academic emails
- 🔒 **Security first** - Chat only after mutual consent
- 🎯 **Personalized recommendations** - Algorithm connects students with similar interests
- 🌍 **Privacy protection** - GPS zone instead of exact location
- 🤝 **Flexible meetings** - Organization of study sessions, projects, or social gatherings
- 🚫 **Moderation and protection** - System for blocking and reporting inappropriate behavior

---

## 🚀 Implemented Features

### 1. Registration and Account Verification

- ✅ Registration exclusively through academic email
- ✅ Automatic verification email with activation link
- ✅ Required input:
  - University (dropdown from database)
  - Faculty (filtered by university)
  - Study program (filtered by faculty)
  - City of study
  - Study level and year (OAS1-OAS6, MAS1-MAS2, DAS1-DAS3)
  - Gender (male, female, prefer not to say)
- ✅ Required profile photo with Computer Vision decency check

### 2. User Profile and Interests

- ✅ Profile contains: name, surname, faculty, program, year of study, city
- ✅ Selection of interests from predefined categories:
  - Academic interests (Mathematics, Computer Science, Programming, etc.)
  - Activity types (studying, projects, coffee, cinema, sports, etc.)
  - Study/socializing style (small group, larger group, online, in-person)
- ✅ Ability to modify interests at any time

### 3. User Recommendations

- ✅ Algorithm recommends students based on:
  - City
  - Faculty/program
  - Activity types
  - Similar academic interests
- ✅ View basic information and interests of recommended profiles

### 4. Advanced Search with Filters

Users can search for students by:
- ✅ University / Faculty
- ✅ City
- ✅ Gender
- ✅ Study level and year
- ✅ Activity type
- ✅ Specific subject
- ✅ Combining multiple filters

### 5. Creating Meetings

- ✅ Create meetings with options:
  - Activity type (studying, project, coffee, cinema, events)
  - Subject (for academic meetings)
  - Number of participants (1-on-1 or group)
  - Preferred gender (optional)
  - Time range (optional)
  - Location (reading room, library, campus, café, online)
- ✅ Send invitations to students or create open meetings
- ✅ Display joined meetings and invitations

### 6. Chat System

- ✅ Chat opens only after accepting invitation
- ✅ Real-time communication via SignalR
- ✅ Typing indicators ("typing...")
- ✅ Online/offline status
- ✅ Read receipts (✓✓)
- ✅ Group and private chats
- ✅ List of active conversations

### 7. Security and Moderation

- ✅ User blocking
- ✅ Reporting system for inappropriate behavior
- ✅ Automatic ban after 5 reports
- ✅ Unban request with reason
- ✅ Admin panel for reviewing reports and banned users
- ✅ Blocked users don't appear in search and recommendations

### 8. Map and Location

- ✅ Display users on map within radius (zone instead of exact GPS location)
- ✅ Filters on map
- ✅ Clickable markers with basic information
- ✅ Privacy protection - exact location not displayed

### 9. Admin Panel

- ✅ Dashboard with statistics
- ✅ View all user reports
- ✅ View banned users
- ✅ Approve/reject unban requests
- ✅ Ability to ban/unban users

---

## 🛠️ Technologies

### Frontend (Android)
- **Kotlin** - Programming language
- **Jetpack Compose** - UI framework
- **Coil** - Image loading
- **Retrofit** - HTTP client
- **SignalR** - Real-time communication
- **OpenStreetMap** - Map display

### Backend
- **ASP.NET Core 8** - Web API framework
- **Entity Framework Core** - ORM
- **PostgreSQL** - Relational database
- **SignalR** - WebSocket communication
- **JWT Authentication** - Authentication

---

## 📊 Database

Database structure contains the following tables:

- **Universities** - List of universities
- **Faculties** - Faculties linked to universities
- **StudyPrograms** - Study programs linked to faculties
- **Cities** - Cities in Serbia
- **Users** - User profiles
- **Interests** - Defined interests
- **UserInterests** - Links between users and interests
- **Meetings** - Created events/meetings
- **MeetingParticipants** - Meeting participants
- **MeetingInvitations** - Meeting invitations
- **Chats** - Chat rooms (private and group)
- **ChatParticipants** - Chat participants
- **Messages** - Messages
- **BlockedUsers** - Blocked users
- **Reports** - User reports
- **BannedUsers** - Banned users
- **UnbanRequests** - Unban requests
- **Locations** - User GPS locations

## 🎯 Implemented Required Features

### ✅ All required features from the project assignment are fully implemented:

1. ✅ Registration and verification with academic email
2. ✅ User profile and interest system
3. ✅ Display of recommended users
4. ✅ Advanced search with filters
5. ✅ Creating meeting requests
6. ✅ Accepting invitations and chat system
7. ✅ Security, reports, and blocking
8. ✅ Map without exact GPS location display

---

## 📱 Installation and Launch

### Prerequisites
- Android 8.0 (API 26) or newer
- Minimum 100MB free storage

### Step 1: Download APK
Download the latest APK version from [http://softeng.pmf.kg.ac.rs:10036/](http://softeng.pmf.kg.ac.rs:10036/)

### Step 2: Install
1. Open the downloaded APK file
2. Allow installation from unknown sources if needed
3. Follow on-screen instructions

### Step 3: Registration
1. Launch the application
2. Click "Sign up"
3. Enter academic email (must be from educational institution domain)
4. Check email and confirm account
5. Complete registration by filling out profile

---

## 🔐 Security Measures

- **Email verification** - Required confirmation of academic email
- **Computer Vision** - Automatic profile photo check
- **JWT authentication** - Secure user authentication
- **Rate limiting** - Protection against spam and abuse
- **Middleware check** - Real-time ban status verification
- **Encryption** - Secure communication via HTTPS
- **Privacy by design** - GPS zone instead of exact location

---

## 👨‍💻 Team

**Project developed as part of Mobile Application Development course**
- Institute of Mathematics and Computer Science
- Faculty of Science, Kragujevac
- Academic year 2025/2026

---

## 📄 License

This project was developed for educational purposes as part of the Mobile Application Development course at the Faculty of Science in Kragujevac.

---

## 🐛 Bug Reporting

If you find bugs or have suggestions, you can:
1. Create an issue on the GitLab repository
2. Contact the development team through official channels

---

## 📞 Contact

For additional questions and information, contact the project team via:
- GitLab repository
- Email: meadow2090@gmail.com

---

**🌿 Meadow - Connecting students, building community! 🎓**
