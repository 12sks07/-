@echo off
chcp 65001 > nul
title 个人运动打卡系统 - 自测

rem ===== 不开窗口，在控制台逐项检查功能 =====
set JDK=E:\develop\JDK\bin
set LIB=lib\mssql-jdbc-13.6.0.jre11.jar

if not exist out mkdir out

"%JDK%\javac.exe" -encoding UTF-8 -cp "%LIB%" -d out src\sport\1_启动和工具\*.java src\sport\2_实体类\*.java src\sport\3_数据库操作\*.java src\sport\4_业务逻辑\*.java src\sport\5_界面\*.java
if errorlevel 1 (
    echo 编译失败，请检查上面的报错。
    pause
    exit /b
)

"%JDK%\java.exe" -Dfile.encoding=UTF-8 -cp "out;%LIB%" sport.Test

echo.
pause
