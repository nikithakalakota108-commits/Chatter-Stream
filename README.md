# ChatterStream

**Your Thoughts. Your Stream.**

A standalone desktop microblogging application built with **Java 25 LTS**, **JavaFX 21**, **FXML**, **JavaFX CSS**, **SQLite (JDBC)**, and **BCrypt**.

## Architecture

```
com.chatterstream
├── Main.java                  # JavaFX Application entry point
├── Launcher.java              # Non-Application launcher helper
├── controller                 # JavaFX controllers, NavigationManager, reusable components
├── model                      # Domain models (User, Post, Comment, Notification, etc.)
├── service                    # Business logic, validation, SessionManager, ServiceContext
├── dao                        # SQLite PreparedStatement DAOs
├── database                   # DatabaseManager & automatic schema initialization
├── util                       # ValidationUtil, PasswordUtil (BCrypt), TimeFormatter, AsyncExecutor
└── exception                  # Typed application exceptions
```

## Database Persistence

ChatterStream automatically initializes its SQLite database (`chatterstream.db`) with foreign key enforcement (`PRAGMA foreign_keys = ON`) in a dedicated application data directory:
- **Windows:** `%LOCALAPPDATA%\ChatterStream\chatterstream.db`
- **macOS / Linux:** `~/.chatterstream/chatterstream.db`

## Build, Test, and Run

Run automated integration & UI smoke tests:
```bash
mvn test
```

Launch the desktop application:
```bash
mvn javafx:run
```
