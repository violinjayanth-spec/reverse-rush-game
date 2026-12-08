# Reverse Rush

A small, self-contained Java Swing arcade game. The road scrolls beneath your car as traffic and obstacles approach. No external assets or libraries are required.

## Requirements

- Java Development Kit (JDK) 8 or newer

## Run on Windows

Double-click `run.bat`, or open a terminal in this folder and run:

```text
javac ReverseRush.java
java ReverseRush
```

## Controls

- **Left / Right arrows** or **A / D**: steer
- **Space**: jump over traffic and obstacles
- **P**: pause or resume
- **R**: restart after a crash

Collect 10 coins to activate 10 seconds of fire mode. During fire mode, hitting traffic smashes it and earns bonus points. Obstacles still require a jump.

## Project files

- `ReverseRush.java` - complete game source; graphics and gameplay are drawn in Java.
- `run.bat` - compiles and launches the game on Windows.
- `.gitignore` - excludes compiled Java class files.

This repository contains the Java desktop game source; GitHub does not run Swing games directly in a web browser.
