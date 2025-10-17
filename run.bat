@echo off
REM Run DDoS Globe JavaFX Application

REM Set path to your JavaFX SDK lib folder
set JAVAFX_LIB="D:\Program Files\javafx-sdk-25\lib"

REM Run the app
java --module-path %JAVAFX_LIB% --add-modules javafx.controls,javafx.fxml -cp target\classes com.ddos.globe.DDosGlobe

@REM pause
