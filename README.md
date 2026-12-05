<div align="center">
<img src="assets/spendly-logo.svg" alt="Spendly Logo" width="320" />
    
### Personal Expense Tracker

**Track your money. Understand your habits. Stay in control.**

A native Android application for recording daily income and expenses, monitoring your balance, and understanding spending patterns through a simple dashboard and statistics.

<br/>

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Java-orange?logo=openjdk&logoColor=white)
![UI](https://img.shields.io/badge/UI-XML%20%7C%20Material%20Components-4285F4)
![Database](https://img.shields.io/badge/Database-Room%20%7C%20SQLite-4479A1)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24-informational)

</div>

---

## Overview

Spendly is an Android expense-tracking application designed to help users keep a clear record of their everyday finances. Users can create an account or continue in Guest Mode, record income and expenses, review their transaction history, and view a summary of their financial activity.

The application uses **Room (SQLite)** for on-device data storage. Its interface is organized into three main sections: Home, Statistics, and Profile.

## Features

### 1. Account Access

- **Registration:** Create a local account using a name, email address, password, and password confirmation.
- **Login:** Sign in using the registered email address and password.
- **Input validation:** Checks required fields, email format, password length, and password confirmation.
- **Guest Mode:** Open the tracker without registering.
- **Session handling:** Keeps the current login or guest session available when the app is reopened.
- **Logout:** End the current session from the Profile section.

### 2. Income & Expense Management

Record both sides of your finances from one transaction form.

Each transaction includes:

- Amount
- Title
- Transaction type (Income or Expense)
- Category
- Date
- Optional note

Users can **add, view, edit, and delete** transactions. Transactions are displayed in date order, with income and expenses visually distinguished in the list.

### 3. Balance & Spending Checks

- View total income, total expenses, and the calculated balance.
- See the available balance while entering a transaction.
- Prevent an expense from exceeding the available balance.
- Apply balance checks when editing transactions.
- Prevent deletion of an income record when doing so would make the resulting balance negative.

### 4. Search & Filters

Find transactions using the Home screen controls:

- Search by transaction title or category.
- Filter by transaction type: All, Income, or Expense.
- Filter by category.
- Switch between the current month and all recorded transactions.

The transaction list and the selected-period income, expense, and balance summaries update according to the selected filters.

### 5. Statistics & Financial Insights

The Statistics section calculates summaries from the user's recorded transactions, including:

- Total income and total expenses
- Net savings (income minus expenses)
- Savings rate
- Average daily expense across days with recorded expenses
- Largest expense
- Highest-spending category
- Total number of transaction records
- Category-wise expense breakdown with a pie chart and progress bars

These summaries help users understand where their money is going.

### 6. Guest Data Transfer

Guest transactions are stored locally under the guest session. When a guest registers or logs in to an existing account on the device, the app transfers the guest transactions to that account.

### 7. Profile

The Profile section displays the current session's account information and financial summary.

- Registered account name and email
- Guest-mode status
- Current balance
- Number of recorded transactions
- Create-account option for guest users
- Logout option

---

## Application Navigation Flow

The following flow represents the navigation implemented in the current application.

```mermaid
flowchart TD
    A([Launch App]) --> B[Splash Screen]
    B --> C{Existing Session?}
    C -- Yes --> D[Home Screen]
    C -- No --> E[Authentication Screen]

    E --> F[Login]
    E --> G[Register]
    E --> H[Continue as Guest]

    F --> D
    G --> I[Transfer Guest Transactions]
    I --> D
    H --> D

    D --> J[Home]
    D --> K[Statistics]
    D --> L[Profile]

    J --> M[Add Transaction]
    J --> N[Edit Transaction]
    J --> O[Delete Transaction]
    J --> P[Search & Filter]

    L --> Q[Create Account]
    L --> R[Logout]
    Q --> E
    R --> E
```

### Main Navigation

| Section | Purpose |
|---|---|
| **Home** | View balance, income, expenses, quick insights, and transactions. Add, edit, delete, search, and filter transactions. |
| **Statistics** | Review savings, spending metrics, highest-spending category, and category-wise chart. |
| **Profile** | View account details, guest status, balance, transaction count, create an account, or log out. |

---

## Technology Stack

| Technology | Usage |
|---|---|
| Java | Application logic |
| XML | Screen layouts |
| Android SDK | Native Android development |
| Material Components | UI components and interaction elements |
| Room | Local database abstraction |
| SQLite | On-device relational data storage |
| ViewModel | Holds and provides UI-related data |
| LiveData | Observes database changes and updates the UI |
| RecyclerView | Displays the transaction list |
| Bottom Navigation | Navigation between Home, Statistics, and Profile |
| AndroidX SplashScreen | App launch experience |
| Gradle Kotlin DSL | Build configuration |

## Architecture & Data Flow

Spendly separates UI components, data operations, and database access into focused packages.

```text
app/src/main/java/com/example/personalexpensetrackerapp/
│
├── adapter/
│   └── TransactionAdapter.java
│
├── dao/
│   ├── TransactionDao.java
│   ├── UserDao.java
│   └── SessionDao.java
│
├── db/
│   └── AppDatabase.java
│
├── model/
│   ├── Transaction.java
│   ├── User.java
│   └── Session.java
│
├── ui/
│   ├── AuthActivity.java
│   ├── HomeFragment.java
│   ├── StatsFragment.java
│   ├── ProfileFragment.java
│   └── TransactionBottomSheet.java
│
├── utils/
│   ├── SessionManager.java
│   └── PasswordUtil.java
│
├── viewmodel/
│   ├── AuthViewModel.java
│   └── TransactionViewModel.java
│
├── MainActivity.java
└── SplashActivity.java
```

### Transaction Data Flow

```text
User Interaction
      ↓
Activity / Fragment
      ↓
ViewModel
      ↓
Room DAO
      ↓
SQLite Database
      ↓
LiveData
      ↓
UI Updates
```

Room stores user, session, and transaction records locally on the device. There is no remote server or cloud synchronization in the current implementation.

---

## Getting Started

### Requirements

- Android Studio
- Android SDK
- JDK compatible with the project's Android Gradle Plugin
- Android device or emulator (API 24 or higher)

### 1. Clone the repository

```bash
git clone https://github.com/Uzairakra/Spendly.git
```

### 2. Open the project

1. Open Android Studio.
2. Select **Open**.
3. Choose the cloned `Spendly` project folder.
4. Allow Gradle to sync.

### 3. Run the application

1. Connect an Android device or start an emulator.
2. Select the app run configuration.
3. Click **Run**.

---

## Current Implementation Scope

The current codebase includes account registration/login, Guest Mode, transaction management, transaction search and filters, dashboard summaries, statistics, category-wise expense visualization, and guest transaction transfer.

The assignment document also describes custom category management, monthly category budgets, and monthly/yearly reports. These features are **not represented in the code reviewed for this README**, so they are not listed as implemented features here.

---

## Developer

**Uzair Akram**  
BS Software Engineering

- GitHub: [@Uzairakra](https://github.com/Uzairakra)
- Project: [Spendly — Personal Expense Tracker](https://github.com/Uzairakra/Spendly)

---

<div align="center">

**Spendly — Make every transaction count.**

</div>
