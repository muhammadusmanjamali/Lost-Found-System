# Lost and Found System
A small web app to add, search, edit and delete lost or found items.
## Tech
- Java (built-in `HttpServer`)
- HTML, CSS, JavaScript
- Data structures: linked list (item list) and hash table with chaining (search by ID)

## Run
Requires a JDK (11 or newer).
On Windows, double-click `run.bat`. Or in a terminal:

javac Main.java
java Main

Items are kept in memory, so they are cleared when the server stops.
