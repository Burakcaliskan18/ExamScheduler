# Windows Setup

Builds `ExamScheduler-Setup-1.1.0.exe`. The setup file contains its own Java runtime, so the target computer does not need Java.

## Requirements (build computer only)

- JDK 21 or newer
- Inno Setup 6 or newer: `winget install JRSoftware.InnoSetup`
- Internet connection on the first build (libraries are downloaded from Maven Central into `installer/cache`)

## Build

Run from the project folder:

```powershell
powershell -ExecutionPolicy Bypass -File installer\build-installer.ps1
```

The result is written to `installer/output`.

## Installation

1. Double-click `ExamScheduler-Setup-1.1.0.exe`.
2. If Windows SmartScreen appears, choose **More info** and then **Run anyway**. The setup file is not code-signed.
3. Follow the wizard.
4. Click **Finish** to start the application.

No Java installation, internet connection or database is needed on the target computer.

## Running

Open the Start menu and select **Exam Scheduler**, or use the desktop shortcut if you created one.

The user manual is inside the application: open **Help** and click **View** on the user guide card. The setup also installs it as a PDF in the `docs` folder and adds an **Exam Scheduler User Manual** entry to the Start menu.

## Uninstalling

Open Windows **Settings > Apps > Installed apps**, find **Exam Scheduler** and choose **Uninstall**.

## Running from source

Requires JDK 21 or newer and Apache Maven. Run from the project folder:

```powershell
mvn javafx:run
```

```powershell
mvn test
```

## What the setup does

- Installs for the current user, no administrator rights needed
- Runs at below-normal priority with a small decompression dictionary, so the computer stays responsive during installation
- Adds a Start menu shortcut and, optionally, a desktop shortcut
- Adds an uninstaller to Windows "Installed apps"
