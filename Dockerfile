# ============================================================
# Stage 1: BUILDER - Compile the Android APK
# ============================================================
FROM eclipse-temurin:17-jdk-alpine AS builder

# Install required packages for Android SDK and Gradle
RUN apk add --no-cache \
    bash \
    curl \
    unzip \
    wget \
    git

# Set Android SDK environment variables
ENV ANDROID_HOME=/opt/android-sdk
ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV PATH="${PATH}:${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools"

# Download and install Android command-line tools
RUN mkdir -p ${ANDROID_HOME}/cmdline-tools && \
    cd ${ANDROID_HOME}/cmdline-tools && \
    wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O cmdline-tools.zip && \
    unzip -q cmdline-tools.zip && \
    mv cmdline-tools latest && \
    rm cmdline-tools.zip

# Accept licenses and install required SDK components
RUN yes | sdkmanager --licenses > /dev/null 2>&1 && \
    sdkmanager --update && \
    sdkmanager \
    "platforms;android-36" \
    "build-tools;36.0.0" \
    "platform-tools"

# Copy the Android project source code
WORKDIR /app
COPY src/ .

# Make gradlew executable and build the release APK
RUN chmod +x gradlew && \
    ./gradlew assembleRelease --no-daemon --stacktrace

# ============================================================
# Stage 2: FINAL - Serve the built APK via nginx
# ============================================================
FROM alpine:3.19

# Install nginx
RUN apk add --no-cache nginx

# Create directory for serving files
RUN mkdir -p /var/www/html /run/nginx

# Copy the built APK from the builder stage
COPY --from=builder /app/app/build/outputs/apk/release/app-release.apk /var/www/html/FavoriteFeeds.apk

# Create a simple index page to download the APK
RUN cat > /var/www/html/index.html <<'HTMLEOF'
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>FavoriteFeeds - Android APK Download</title>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
        }
        .card {
            background: white;
            border-radius: 16px;
            padding: 48px;
            max-width: 480px;
            text-align: center;
            box-shadow: 0 20px 60px rgba(0,0,0,0.3);
        }
        .icon { font-size: 64px; margin-bottom: 16px; }
        h1 { color: #333; margin-bottom: 8px; font-size: 28px; }
        p { color: #666; margin-bottom: 32px; line-height: 1.6; }
        .download-btn {
            display: inline-block;
            background: linear-gradient(135deg, #667eea, #764ba2);
            color: white;
            padding: 16px 48px;
            border-radius: 50px;
            text-decoration: none;
            font-size: 18px;
            font-weight: 600;
            transition: transform 0.2s, box-shadow 0.2s;
        }
        .download-btn:hover {
            transform: translateY(-2px);
            box-shadow: 0 8px 25px rgba(102,126,234,0.4);
        }
        .info { margin-top: 24px; font-size: 13px; color: #999; }
    </style>
</head>
<body>
    <div class="card">
        <div class="icon">📡</div>
        <h1>FavoriteFeeds</h1>
        <p>A Kotlin Jetpack Compose Android app for managing and organizing your favorite RSS feed bookmarks.</p>
        <a href="/FavoriteFeeds.apk" class="download-btn">Download APK</a>
        <p class="info">Built with Docker multi-stage build<br>Android SDK 36 &bull; Kotlin &bull; Jetpack Compose</p>
    </div>
</body>
</html>
HTMLEOF

# Configure nginx
RUN cat > /etc/nginx/http.d/default.conf <<'NGINXEOF'
server {
    listen 8080 default_server;
    server_name _;

    root /var/www/html;
    index index.html;

    location / {
        try_files $uri $uri/ =404;
    }

    # Proper MIME type for APK files
    location ~* \.apk$ {
        types { application/vnd.android.package-archive apk; }
        add_header Content-Disposition 'attachment; filename="FavoriteFeeds.apk"';
    }
}
NGINXEOF

# Expose port 8080
EXPOSE 8080

# Start nginx in the foreground
CMD ["nginx", "-g", "daemon off;"]
