# 📘 ALGOARCHIVE Installation & Setup Guide

This guide helps you set up and run the **ALGOARCHIVE** project, a JavaFX-based algorithm management tool powered by Maven and SQLite.

---

## ⚙️ 1. Prerequisites

Make sure you have:

- Java Development Kit (**JDK 17 or higher**) installed and `JAVA_HOME` configured  
- Apache Maven installed and accessible via terminal (`mvn` command works)  
- JavaFX SDK *(optional if Maven dependencies are configured properly)*  

---

## 📥 2. Project Setup

1. Download or clone the ALGOARCHIVE project to your local machine  
2. Ensure the file `algoarchive.db` exists in the root directory  

---

## ▶️ 3. Runner Script Setup (`runner.bat`)

Create a file named **`runner.bat`** in the root folder and add:

```bat
@echo off
echo Cleaning and Compiling ALGOARCHIVE...
call mvn clean compile
if %errorlevel% neq 0 (
    echo Compilation failed. Please check your JDK/Maven setup.
    pause
    exit /b %errorlevel%
)

echo Starting ALGOARCHIVE Application...
call mvn javafx:run
pause