# Calc Pad – Desktop Calculator

## Project Overview

Calc Pad is a desktop calculator application developed using Java Swing. It provides a simple graphical user interface with buttons for performing basic mathematical operations.

This project was developed as part of Java Development – Task 5.

## Technologies Used

- Java (JDK 17 or newer)
- Java Swing
- BigDecimal
- VS Code

## Features

- Addition
- Subtraction
- Multiplication
- Division
- Decimal number calculations
- Clear (C) and Clear Entry (CE)
- Backspace functionality
- Positive and negative number conversion
- Division-by-zero error handling
- User-friendly graphical interface

## Project Structure

```text
task 5/
│
├── CalcPad.java
├── CalcPanel.java
├── Calculator.java
├── Op.java
├── Check.java
├── README.md
└── screenshots/
    ├── calculation.png
    └── division-error.png
```

## How to Compile and Run

### Step 1: Compile the project

```bash
javac -d out *.java
```

### Step 2: Run the calculator

```bash
java -cp out CalcPad
```

### Step 3: Run the tests

```bash
java -cp out Check
```

## Testing

The calculator was tested for:

- Addition, subtraction, multiplication and division.
- Decimal calculations.
- Clearing the display.
- Backspace and sign operations.
- Division by zero.
- Maximum digit limits.

Test result: [Enter your actual test result here, for example: 13 of 13 checks passed.]

## Screenshots

### 1. Calculator performing a calculation

![Calculator calculation](screenshots/calculation.png)

### 2. Division by zero error message

![Division by zero](screenshots/division-error.png)

## How the Calculator Works

The CalcPad class creates the main calculator window using Java Swing. The CalcPanel class creates the calculator display and buttons. When a button is clicked, an ActionListener sends the input to the Calculator class.

The Calculator class performs mathematical operations using BigDecimal to maintain decimal accuracy. When division by zero occurs, the application displays an error message instead of crashing.

## What I Learned

Through this project, I learned how to create a graphical user interface using Java Swing, handle button-click events using ActionListener, and perform accurate decimal calculations using BigDecimal.

I also learned how to handle exceptions, test Java programs, and organize a project into multiple classes.

## Author

Java Development – Task 5  
Desktop Calculator with Swing