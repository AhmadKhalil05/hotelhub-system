# HotelHub - Starter Files

Advanced Software Engineering - Final Project
An-Najah National University

This archive contains two folders and one configuration file. Read the project PDF first.

## 1. legacy-hotel/  (Part A)

The old hotel booking system you must diagnose. It compiles and runs as it is:

    cd legacy-hotel
    javac *.java
    java Main

Do NOT fix or extend this code. Study it, find its design problems (Part A),
and build your new system in a separate project.

## 2. payment-sdk/  (Part C - Adapter pattern)

Two "third-party" payment libraries with different, incompatible APIs:

- com.thirdparty.PayFastClient     - amounts in cents, returns error codes
                                     (declines payments above 5,000.00)
- com.thirdparty.GlobalPayGateway  - BigDecimal amounts, throws exceptions
                                     (declines payments above 3,000.00)

Copy the folder src/com/thirdparty into your project's source folder
(e.g. src/main/java/com/thirdparty) and DO NOT MODIFY these classes.
Your adapters must work with them exactly as they are.

## 3. rooms.txt  (Part C - Factory Method)

The hotel's rooms. Your system must load its rooms from this file at startup.
Format: TYPE;ROOM_NUMBER[;STATUS]   Lines starting with # are comments.
The acceptance scenarios in the project PDF (Appendix A) use these rooms.
