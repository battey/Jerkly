# Jerky Driving Detector

An Android app that scores trip smoothness using phone motion sensors. The app detects jerky driving patterns by analyzing acceleration changes (jerk) and provides real-time feedback on driving quality.

## Features

- **Real-time Score**: Live trip score (0-100) based on jerk detection
- **Smoothness Meter**: Visual indicator of driving smoothness
- **Event Detection**: Detects and logs jerk spikes during the trip
- **Event History**: Scrollable list of recent events with timestamps
- **Elapsed Time**: Track trip duration
- **Safety-First Design**: Minimal interaction required while driving

## How It Works

The app uses the phone's `TYPE_LINEAR_ACCELERATION` sensor (gravity removed) to detect motion changes:

1. **Magnitude Calculation**: Computes acceleration magnitude from X, Y, Z axes
2. **Smoothing**: Applies exponential smoothing to reduce noise
3. **Jerk Detection**: Calculates jerk as the rate of change of acceleration
4. **Event Detection**: Flags jerk spikes above threshold (8.0 m/s³) with 1.5s cooldown
5. **Scoring**: Starts at 100, deducts points for events and continuous jerk

## Requirements

- Android 7.0 (API 24) or higher
- Device with linear acceleration sensor
- Android Studio Hedgehog (2023.1.1) or newer recommended

## Build Instructions

### Prerequisites

1. Install [Android Studio](https://developer.android.com/studio) on **Windows** (not WSL)
   - **Note**: Android SDK is automatically installed as part of Android Studio installation
   - During Android Studio setup, it will download and install the SDK automatically
   - The SDK location will be: `C:\Users\david\AppData\Local\Android\Sdk` (example)
2. After Android Studio installation, ensure these SDK components are installed:
   - Android SDK Platform 34
   - Android SDK Build-Tools 34.0.0
   - Android SDK Command-line Tools (usually included by default)

### Building on Ubuntu 22.04 (WSL on Windows 11)

> **Note**: WSL (Windows Subsystem for Linux) has some specific considerations. Android Studio GUI should be installed on Windows, but you can build from WSL using either the Windows SDK or WSL command-line tools.

#### Recommended Approach: Use Windows Android Studio + WSL Build

**Best of both worlds**: Use Android Studio GUI on Windows for development, but build from WSL command line.

#### Step 1: Install Android Studio and SDK on Windows

1. Download and install [Android Studio](https://developer.android.com/studio) on **Windows** (not WSL)
   - During installation, Android Studio will automatically download and install the Android SDK
   - Note the SDK location when prompted (default: `C:\Users\YourName\AppData\Local\Android\Sdk`)
   - Example: `C:\Users\david\AppData\Local\Android\Sdk`

2. After Android Studio launches, complete the setup wizard:
   - It will download additional SDK components automatically
   - Wait for the initial setup to complete

3. Verify and install required SDK components:
   - In Android Studio, go to **Tools → SDK Manager** (or **File → Settings → Appearance & Behavior → System Settings → Android SDK**)
   - In the **SDK Platforms** tab, ensure **Android 14.0 (API 34)** is checked
   - In the **SDK Tools** tab, ensure these are checked:
     - ✅ Android SDK Build-Tools 34.0.0
     - ✅ Android SDK Command-line Tools (latest)
     - ✅ Android SDK Platform-Tools
   - ❌ **Android Virtual Device (AVD) is NOT required** - This app uses motion sensors that work best on physical devices, so you'll be testing on a real phone
   - ❌ **Performance (Android Emulator hypervisor driver) is NOT required** - This is only needed for running emulators, which you won't be using
   - Click **Apply** to install any missing components

4. Verify SDK location:
   - The SDK path is shown at the top of the SDK Manager window
   - Default location: `C:\Users\YourName\AppData\Local\Android\Sdk`
   - Example: `C:\Users\david\AppData\Local\Android\Sdk`
   - You'll need this path for WSL configuration in the next step

#### Step 2: Set Up WSL to Use Windows Android SDK

**Find your SDK location** (if you're not sure):
- In Android Studio: **Tools → SDK Manager** → SDK location is shown at the top
- Or check: `C:\Users\YourName\AppData\Local\Android\Sdk` (replace `YourName` with your Windows username)
- Example: `C:\Users\david\AppData\Local\Android\Sdk`

From your WSL terminal:

```bash
# Set ANDROID_HOME to Windows SDK location
# Replace 'david' with your Windows username
export ANDROID_HOME=/mnt/c/Users/david/AppData/Local/Android/Sdk

# Add to ~/.bashrc to make it permanent
echo 'export ANDROID_HOME=/mnt/c/Users/david/AppData/Local/Android/Sdk' >> ~/.bashrc
echo 'export PATH=$PATH:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/34.0.0' >> ~/.bashrc
source ~/.bashrc

# Verify SDK is accessible
ls $ANDROID_HOME/platforms
```

#### Step 3: Install Java in WSL

```bash
# Update package list
sudo apt update

# Install Java Development Kit (JDK 17)
sudo apt install -y openjdk-17-jdk

# Set JAVA_HOME
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
echo 'export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64' >> ~/.bashrc
source ~/.bashrc

# Verify
java -version
```

#### Step 4: Build from WSL

```bash
# Navigate to project
cd ~/computer/jerkly

# Fix line endings (CRLF to LF) - REQUIRED if file shows "CRLF line terminators"
# Check first: file gradlew
# If it shows "CRLF line terminators", run:
sed -i 's/\r$//' gradlew

# Alternative fix using dos2unix (if installed):
# dos2unix gradlew

# Verify line endings are fixed (should NOT show "CRLF")
file gradlew

# Download Gradle wrapper JAR if missing (required for gradlew to work)
if [ ! -f gradle/wrapper/gradle-wrapper.jar ]; then
    curl -L https://raw.githubusercontent.com/gradle/gradle/v8.2.0/gradle/wrapper/gradle-wrapper.jar -o gradle/wrapper/gradle-wrapper.jar
fi

# Make gradlew executable
chmod +x gradlew

# Create local.properties pointing to SDK
echo "sdk.dir=$ANDROID_HOME" > local.properties

# Create launcher icons if missing (run this if you get icon-related build errors)
# Install Pillow if needed: pip3 install Pillow
# Then run the script:
python3 create_icons.py

# Alternative: Use Android Studio Image Asset Studio
# Right-click res folder → New → Image Asset → Create launcher icons

# Build (first run will download Gradle automatically)
./gradlew assembleDebug
```

**Note**: On the first build, Gradle will automatically download the Gradle distribution (about 100MB). This only happens once.

**If you get launcher icon errors**: The project includes adaptive icons (API 26+), but you may need to create PNG launcher icons for older Android versions. Run `./create_launcher_icons.sh` or use Android Studio's Image Asset Studio.

The APK will be at: `app/build/outputs/apk/debug/app-debug.apk`

### Building from Source (General)

1. Clone or download this repository
2. Open Android Studio
3. Select **File → Open** and navigate to the project directory
4. Wait for Gradle sync to complete
5. Build the project:
   - **Build → Make Project** (Ctrl+F9 / Cmd+F9)
   - Or use the terminal: `./gradlew build`

### Building APK

**Debug APK:**
```bash
./gradlew assembleDebug
```
The APK will be generated at: `app/build/outputs/apk/debug/app-debug.apk`

**Release APK:**
```bash
./gradlew assembleRelease
```
The APK will be generated at: `app/build/outputs/apk/release/app-release.apk`

Note: Release builds require signing configuration. For testing, use the debug APK.

### Troubleshooting Build Issues

#### WSL-Specific Issues

**Issue: "SDK location not found" or "ANDROID_HOME not set"**
```bash
# For Windows SDK path (replace 'david' with your Windows username)
echo "sdk.dir=/mnt/c/Users/david/AppData/Local/Android/Sdk" > local.properties

# Or set ANDROID_HOME
export ANDROID_HOME=/mnt/c/Users/david/AppData/Local/Android/Sdk
```

**Issue: "Cannot access Windows files"**
- Ensure you're using `/mnt/c/` path format (forward slashes)
- Check file permissions: `ls -la /mnt/c/Users/david/AppData/Local/Android/Sdk`

**Issue: "ADB not found"**
- Use Windows ADB: `/mnt/c/Users/david/AppData/Local/Android/Sdk/platform-tools/adb`
- Or add Windows platform-tools to PATH (see ADB section above)

**Issue: "Gradle daemon fails"**
- Try: `./gradlew --no-daemon build`
- Or increase WSL memory in `.wslconfig` (Windows file: `C:\Users\david\.wslconfig`):
  ```
  [wsl2]
  memory=4GB
  processors=2
  ```

#### General Issues

**Issue: "JAVA_HOME not set"**
```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
```

**Issue: "Permission denied" for gradlew**
```bash
chmod +x gradlew
```

**Issue: "Build fails with out of memory"**
- Increase Gradle memory in `gradle.properties`:
  ```properties
  org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
  ```
- Or increase WSL memory in `.wslconfig` (Windows file: `C:\Users\david\.wslconfig`):
  ```
  [wsl2]
  memory=4GB
  processors=2
  ```

## Install Instructions

### Via Android Studio

1. Connect your Android device via USB
2. Enable **USB Debugging** in Developer Options
3. In Android Studio, click **Run** (green play button) or press Shift+F10
4. Select your device from the list
5. The app will install and launch automatically

### Via ADB (Command Line)

#### For WSL on Windows 11:

**Recommended: Use Windows ADB**

1. Install ADB on Windows (comes with Android Studio or download [platform-tools](https://developer.android.com/tools/releases/platform-tools))
2. Enable USB debugging on your device
3. Connect device via USB to Windows
4. From WSL, use Windows ADB:
   ```bash
   # Use Windows ADB (replace 'david' with your Windows username)
   /mnt/c/Users/david/AppData/Local/Android/Sdk/platform-tools/adb devices
   
   # Or add Windows platform-tools to PATH
   export PATH=$PATH:/mnt/c/Users/david/AppData/Local/Android/Sdk/platform-tools
   echo 'export PATH=$PATH:/mnt/c/Users/david/AppData/Local/Android/Sdk/platform-tools' >> ~/.bashrc
   ```
5. Install the APK:
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

**Alternative: USB Passthrough to WSL (Advanced)**

USB passthrough in WSL requires additional setup. The Windows ADB method above is simpler.

### Manual Installation

1. Transfer the APK file to your device
2. On your device, open the APK file
3. Allow installation from unknown sources if prompted
4. Follow the installation prompts

## Usage

1. **Mount your phone securely** in your vehicle (dashboard mount recommended)
2. Launch the app
3. Tap **Start Trip** when you begin driving
4. The app will display:
   - Current score (starts at 100)
   - Smoothness meter (higher is better)
   - Elapsed time
   - Event counter
   - Recent events log
5. Tap **Stop Trip** when you finish driving

### Interpreting Results

- **Score 90-100**: Very smooth driving
- **Score 70-89**: Good driving with minor events
- **Score 50-69**: Moderate jerkiness detected
- **Score <50**: Frequent jerky events detected

### Tips

- Mount the phone securely to avoid false readings from phone movement
- The app works best when the phone is stationary relative to the vehicle
- Avoid interacting with the phone while driving
- Scores are relative - use for comparison between trips, not absolute assessment

## Technical Details

### Architecture

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM with StateFlow
- **Sensors**: TYPE_LINEAR_ACCELERATION at ~50Hz (SENSOR_DELAY_GAME)

### Key Components

- `SensorRepository`: Manages sensor listeners and emits Flow<SensorSample>
- `MotionProcessor`: Computes acceleration magnitude, smoothing, and jerk
- `EventDetector`: Detects jerk spikes above threshold with cooldown
- `TripStats`: Manages scoring, event tracking, and statistics
- `TripViewModel`: Orchestrates data flow and UI updates

### Constants

- **Jerk Threshold**: 8.0 m/s³
- **Cooldown**: 1.5 seconds between events
- **Smoothing Alpha**: 0.2
- **RMS Window**: 10 seconds (~500 samples at 50Hz)
- **UI Update Rate**: 10Hz (throttled)

## Safety Disclaimer

⚠️ **IMPORTANT**: This app is for entertainment purposes only. 

- Mount your phone securely before driving
- Do not interact with the app while driving
- Keep your attention on the road at all times
- The app does not replace safe driving practices
- Use responsibly and in accordance with local traffic laws

## Development

### Project Structure

```
app/
├── src/main/java/com/jerkly/detector/
│   ├── MainActivity.kt
│   ├── sensors/
│   │   ├── SensorRepository.kt
│   │   └── SensorSample.kt
│   ├── processing/
│   │   ├── MotionProcessor.kt
│   │   ├── EventDetector.kt
│   │   ├── RollingRms.kt
│   │   └── TripStats.kt
│   ├── viewmodel/
│   │   ├── TripViewModel.kt
│   │   └── UiState.kt
│   └── ui/
│       ├── MainScreen.kt
│       └── theme/
│           ├── Theme.kt
│           └── Type.kt
```

### Testing

**Desk Testing:**
- Shake phone → should detect jerk spikes
- Slow tilt → should NOT detect events (linear accel near 0)

**Car Testing:**
- Gentle driving → score should remain high
- Intentional stops/turns → should detect events appropriately

### Tuning Thresholds

If the app is too sensitive or not sensitive enough, adjust constants in:
- `EventDetector.kt`: `jerkSpikeThreshold` and `cooldownNs`
- `MotionProcessor.kt`: `smoothingAlpha` and `rmsWindowSize`

## License

This project is provided as-is for educational and personal use.

## Version

Current Version: 1.0

## Support

For issues or questions, please check the code comments or review the implementation details in the source files.

