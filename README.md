# Lost & Found System

A web app to add, view, search, edit and delete lost or found items.

## Features
- Add an item with ID, name, description, location and status
- View all items as cards (red for Lost, green for Found)
- Search an item by ID
- Edit and delete items
- Basic error handling for duplicate IDs and missing fields

## Technologies
- Java (built-in `HttpServer`)
- HTML, CSS, JavaScript

## Data Structures
- **Linked list:** stores and displays items, newest first
- **Hash table with chaining:** searches items by ID

## Project Structure
```
Main.java        Server and data structures
run.bat          Compiles and runs the app on Windows
public/
  index.html     Page layout
  style.css      Design
  script.js      Browser logic
```

## How to Run
Requires a JDK (11 or newer).

On Windows, double-click `run.bat`. Or in a terminal:

```
javac Main.java
java Main
```

The app opens in your browser. If it does not, open the link shown in the terminal.

## Limitation
Items are kept in memory, so they are cleared when the server stops.

## Future Improvements
- Save data in a database
- Search by name or location
- Add item images and user login
