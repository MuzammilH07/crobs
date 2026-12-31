# Crobs: Campus Room Booking System

A Java app for booking rooms on a university campus. It stops two people booking the same room at the same time, and it runs as a command-line app or in a window.

Built by a team of four for an object-oriented programming course at The Hong Kong Polytechnic University. Shared with the team's and lecturer's permission.

## What it does

- Three kinds of user: regular, admin and superadmin, each with different permissions
- Search for free rooms by date, time, capacity and features
- Book, change and cancel bookings, with automatic clash detection
- Undo and redo
- Saves the commands you ran to a text file and an HTML file

## Try it

You need a Java JDK. From this folder:

```
javac -d out $(find src -name "*.java")
java -cp out hk.edu.polyu.comp.comp2021.crobs.Application -html log.html -txt log.txt
```

On Windows, open the folder in IntelliJ IDEA and run `Application` with the same `-html` and `-txt` options. Add `-gui` to use the window version.

A short session to paste in:

```
login U0
addUser Sam
addRoom seminarRoom 20 projector
logout
login U1
book R1 2027-01-20 10:00 11:00 Study group
book R1 2027-01-20 10:30 11:30 Meeting
undo
quit
```

The second booking is refused because it overlaps the first.

## How it is built

The code follows the Model-View-Controller pattern:

| Folder | Job |
| --- | --- |
| `model` | All the rules: permissions, clash checks, undo and redo |
| `controller` | Reads commands and passes them to the model |
| `view` | Shows results on the command line or in the window |

- **Users** share an abstract `User` class, and each type answers for itself what it is allowed to do.
- **Undo and redo** save a snapshot of the system before and after each change.
- **Both interfaces** send commands through the same code, so they follow the same rules.

## Tests

There are 82 JUnit 5 tests in `test`. JUnit is not included here, so add it when your IDE offers to.

## My part

I was responsible for understanding the code and checking that it worked: reviewing it and testing it against the 18 project requirements.

## Use of AI

The team used AI tools to learn some of the ideas and to help while coding.

## Known limits

- Data is not saved when the app closes
- There are no passwords
- Bookings can be made for past dates
