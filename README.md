# FavoriteFeeds - Docker Project

A Dockerized build of the **FavoriteFeeds** Android application, an RSS feed bookmark manager built with Kotlin and Jetpack Compose.

## Project Structure

```
FavoriteFeeds-Docker/
├── Dockerfile              # Multi-stage build (builder + nginx)
├── docker-compose.yml      # Docker Compose configuration
├── .dockerignore           # Files excluded from Docker build context
├── .gitignore              # Files excluded from Git
├── README.md               # This file
└── src/                    # Android project source code
    ├── app/
    │   ├── build.gradle.kts
    │   ├── proguard-rules.pro
    │   └── src/main/
    │       ├── AndroidManifest.xml
    │       └── java/com/example/favoritefeeds/
    ├── build.gradle.kts
    ├── gradle/
    ├── gradlew
    ├── gradlew.bat
    └── settings.gradle.kts
```

## How It Works

This project uses a **multi-stage Docker build** (builder pattern):

1. **Builder Stage** (`eclipse-temurin:17-jdk-alpine`):
   - Installs the Android SDK command-line tools
   - Accepts SDK licenses automatically
   - Downloads required SDK platforms and build tools (Android 36)
   - Compiles the APK using Gradle (`assembleRelease`)

2. **Final Stage** (`alpine:3.19`):
   - Uses a minimal Alpine image with nginx
   - Copies only the built APK from the builder stage
   - Serves a download page on port 8080

## How to Run

### Using Docker Compose (recommended)

```bash
docker-compose up --build
```

### Using Docker directly

```bash
docker build -t favoritefeeds .
docker run -p 8080:8080 favoritefeeds
```

### Accessing the APK

Once the container is running, open your browser and navigate to:

```
http://localhost:8080
```

You will see a download page where you can download the **FavoriteFeeds.apk** file.

Direct APK download link: `http://localhost:8080/FavoriteFeeds.apk`

## Requirements

- Docker (version 20.10+)
- Docker Compose (version 1.29+)
- ~4 GB of disk space (Android SDK downloads during build)

## Notes

- The first build may take several minutes as it downloads the Android SDK and Gradle dependencies.
- Subsequent builds will be faster due to Docker layer caching.
- The builder stage is discarded in the final image, keeping it lightweight (~10 MB).
