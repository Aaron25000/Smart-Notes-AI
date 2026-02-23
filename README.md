# SmartNotes
Luke (C23339021) + Aaron (C23333446)

A note-taking Android app with AI-powered editing capabilities.

## Features

- **User Authentication**: Login and signup with secure password hashing
- **Note Management**: Create, edit, and delete notes with auto-save
- **Note Metadata**: Automatic tracking of creation time, last edited time, and location (GPS coordinates)
- **AI Integration**: OpenAI-powered chat interface for note enhancement
- **Dark Mode**: Theme toggle in settings
- **Local Storage**: Room database for offline-first experience

## Architecture

Built with **MVVM architecture** using Jetpack Compose:

- **UI Layer**: Compose screens (Login, Signup, NotesList, NoteEditor, Settings, AiChatSheet, NoteMetadataSheet)
- **State Management**: ViewModels with StateFlow for reactive state
- **Data Layer**: Room database with repositories (UserRepository, NotesRepository)
- **AI Service**: OpenAIService using HttpURLConnection, AiChatService for tool execution
- **Utilities**: SessionManager, PasswordHasher, EnvReader, LocationService

### Key Components

- **MainActivity**: Navigation setup and session management
- **NoteEditorViewModel**: Manages note editing and AI chat interactions
- **OpenAIService**: HTTP client for OpenAI API (uses standard SDK, no external libraries)
- **AppDatabase**: Room database with User and Note entities
- **NoteMetadataSheet**: Modal bottom sheet displaying note metadata (timestamps, location)
- **LocationService**: Captures GPS coordinates when creating notes (with permission handling)

## Setup

1. Create `app/src/main/assets/env` with your OpenAI API key:
   ```
   OPENAI_API_KEY=sk-proj-...
   ```

2. Build and run the app

## Dependencies

- **Jetpack Compose**: UI toolkit with Material3
- **Room**: Local database with Flow support
- **ViewModel & Lifecycle**: State management
- **Coroutines**: Asynchronous operations
- **Navigation Compose**: Screen routing

**Note**: Uses only standard Android SDK components - `HttpURLConnection` for HTTP and `org.json` for JSON parsing (no Retrofit, OkHttp, or Gson).

## Technical Details

- StateFlow for reactive state management
- Coroutines for async operations
- Room Flow for reactive database queries
- PBKDF2 password hashing
- Session persistence via SharedPreferences