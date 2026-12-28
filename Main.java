import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

// Item Node for Linked List
class Item {
    int id;
    String name, description, location, status;
    Item next;      // linked list pointer
    Item hashNext;  // hash table chain pointer

    // Makes a new item with its details
    Item(int id, String name, String description, String location, String status) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.location = location;
        this.status = status;
    }

    // Changes the item into JSON text for the browser
    String toJson() {
        return "{\"id\":" + id + ",\"name\":" + quote(name) + ",\"description\":" + quote(description)
            + ",\"location\":" + quote(location) + ",\"status\":" + quote(status) + "}";
    }

    // Adds quotes and handles special characters
    private static String quote(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 32) b.append(' ');
            else b.append(c);
        }
        return b.append('"').toString();
    }
}

// Hash Table for Searching (chaining)
class HashTable {
    private static final int SIZE = 100;
    private final Item[] table = new Item[SIZE];

    // Finds the table position (index) from the ID
    private int hashFunction(int id) {
        return Math.floorMod(id, SIZE);
    }

    // Adds the item at the start of its chain
    void insert(Item item) {
        int index = hashFunction(item.id);
        item.hashNext = table[index];
        table[index] = item;
    }

    // Looks for an ID in its chain. Returns null if not found
    Item search(int id) {
        for (Item c = table[hashFunction(id)]; c != null; c = c.hashNext) {
            if (c.id == id) return c;
        }
        return null;
    }

    // Removes the item from its chain
    void delete(int id) {
        int index = hashFunction(id);
        Item previous = null;
        for (Item c = table[index]; c != null; previous = c, c = c.hashNext) {
            if (c.id == id) {
                if (previous == null) table[index] = c.hashNext;
                else previous.hashNext = c.hashNext;
                return;
            }
        }
    }
}

// Main Application (web server)
public class Main {
    static Item head = null;
    static final HashTable hashTable = new HashTable();

    // Saves the item in the linked list and the hash table
    static void addItem(Item item) {
        item.next = head;
        head = item;
        hashTable.insert(item);
    }

    // Removes the item from the linked list and the hash table
    static void deleteItem(int id) {
        if (head.id == id) {
            head = head.next;
        } else {
            Item current = head;
            while (current.next != null && current.next.id != id) current = current.next;
            if (current.next != null) current.next = current.next.next;
        }
        hashTable.delete(id);
    }

    // Goes through the list and returns all items
    static String allItems() {
        StringBuilder b = new StringBuilder("[");
        for (Item c = head; c != null; c = c.next) {
            if (b.length() > 1) b.append(',');
            b.append(c.toJson());
        }
        return b.append(']').toString();
    }

    // Splits form data into names and values
    static Map<String, String> parse(String data) {
        Map<String, String> map = new HashMap<>();
        if (data == null) return map;
        for (String pair : data.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) map.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return map;
    }

    // Sends a response to the browser
    static void send(HttpExchange ex, int code, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(code, body.length);
        ex.getResponseBody().write(body);
        ex.close();
    }

    // Sends a JSON response
    static void json(HttpExchange ex, int code, String body) throws IOException {
        send(ex, code, "application/json", body.getBytes(StandardCharsets.UTF_8));
    }

    // Sends a short message, like success or error
    static void message(HttpExchange ex, int code, String text) throws IOException {
        json(ex, code, "{\"message\":\"" + text + "\"}");
    }

    // Handles all requests for items
    static void api(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            Map<String, String> q = parse(ex.getRequestURI().getRawQuery());

            // GET: show all items or search one by ID
            if (method.equals("GET")) {
                if (!q.containsKey("id")) {
                    json(ex, 200, allItems());
                    return;
                }
                Item item = hashTable.search(Integer.parseInt(q.get("id")));
                if (item == null) message(ex, 404, "Item not found!");
                else json(ex, 200, "[" + item.toJson() + "]");
                return;
            }

            // DELETE: remove an item
            if (method.equals("DELETE")) {
                int id = Integer.parseInt(q.get("id"));
                if (hashTable.search(id) == null) {
                    message(ex, 404, "Item not found!");
                    return;
                }
                deleteItem(id);
                message(ex, 200, "Item deleted successfully!");
                return;
            }

            // Only POST (add) and PUT (update) are left
            if (!method.equals("POST") && !method.equals("PUT")) {
                message(ex, 405, "Method not allowed");
                return;
            }

            Map<String, String> f = parse(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            int id = Integer.parseInt(f.get("id"));
            String name = f.getOrDefault("name", "").trim();
            String description = f.getOrDefault("description", "").trim();
            String location = f.getOrDefault("location", "").trim();
            String status = f.getOrDefault("status", "");

            // Check that the required fields are filled
            if (name.isEmpty() || location.isEmpty()
                    || !(status.equals("Lost") || status.equals("Found"))) {
                message(ex, 400, "Name, location and status are required.");
                return;
            }

            Item item = hashTable.search(id);
            // POST adds a new item, PUT updates an old one
            if (method.equals("POST")) {
                if (item != null) {
                    message(ex, 409, "Item ID already exists!");
                    return;
                }
                addItem(new Item(id, name, description, location, status));
                message(ex, 201, "Item added successfully!");
            } else {
                if (item == null) {
                    message(ex, 404, "Item not found!");
                    return;
                }
                item.name = name;
                item.description = description;
                item.location = location;
                item.status = status;
                message(ex, 200, "Item updated successfully!");
            }
        } catch (IllegalArgumentException e) {
            message(ex, 400, "Enter a valid numeric ID.");
        }
    }

    // Sends the HTML, CSS and JavaScript files
    static void file(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String name = path.equals("/") ? "index.html" : path.substring(1);
        String type = name.equals("index.html") ? "text/html"
            : name.equals("style.css") ? "text/css"
            : name.equals("script.js") ? "text/javascript" : null;
        if (type == null) send(ex, 404, "text/plain", "Not found".getBytes());
        else send(ex, 200, type, Files.readAllBytes(Path.of("public", name)));
    }

    // Starts the server and opens the browser
    public static void main(String[] args) throws IOException {
        // port 0 = Windows picks a free port
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/items", Main::api);
        server.createContext("/", Main::file);
        server.start();
        String url = "http://localhost:" + server.getAddress().getPort();
        System.out.println("Lost and Found running: " + url);
        try {
            java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
        } catch (Exception e) {
            System.out.println("Open this link in your browser: " + url);
        }
    }
}
