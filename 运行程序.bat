@echo off
chcp 65001 > nul
title 个人运动打卡系统

rem ===== 编译并运行（每次都会重新编译，改了代码直接双击本文件即可）=====
set JDK=E:\develop\JDK\bin
set LIB=lib\mssql-jdbc-13.6.0.jre11.jar

if not exist out mkdir out

echo 正在编译...
"%JDK%\javac.exe" -encoding UTF-8 -cp "%LIB%" -d out src\sport\1_启动和工具\*.java src\sport\2_实体类\*.java src\sport\3_数据库操作\*.java src\sport\4_业务逻辑\*.java src\sport\5_界面\*.java
if errorlevel 1 (
    echo.
    echo 编译失败，请把上面的报错发给老师或贴出来排查。
    pause
    exit /b
)

echo 编译完成，正在启动...
"%JDK%\java.exe" -Dfile.encoding=UTF-8 -cp "out;%LIB%" sport.SportApp

pause
