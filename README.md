# Distributed Library Fine Calculator

A client-server RPC-style system in Java that calculates library book fines
based on due date and return date. Built with the JDK's built-in HTTP
libraries only — **no third-party frameworks, no external dependencies.**

## Architecture

```
┌──────────────────────┐        HTTP (GET)        ┌───────────────────────┐
│ FineCalculatorClient │ ────────────────────────> │  FineCalculatorServer │
│  (HttpURLConnection) │ <──────────────────────── │ (com.sun.net.httpserver) │
└──────────────────────┘        plain-text          └───────────────────────┘
                                                              │
                                                              ▼
                                                    data/library_data.csv
                                                     (in-memory catalog,
                                                      loaded at startup)
```

- **Server** (`FineCalculatorServer.java`) — starts an HTTP server on port
  `8080` using `com.sun.net.httpserver.HttpServer`. Loads a book catalog
  from a CSV data source into memory and exposes two endpoints.
- **Client** (`FineCalculatorClient.java`) — a console client using
  `java.net.HttpURLConnection` to call the server and display results.
- **Data source** (`data/library_data.csv`) — plain-text catalog of book
  IDs, titles, and due dates. Swap in your own rows to test different
  scenarios.

## Endpoints

| Method | Path            | Query Params                | Description                         |
|--------|-----------------|------------------------------|--------------------------------------|
| GET    | `/books`        | —                            | Returns the full catalog (CSV text) |
| GET    | `/calculateFine`| `bookId`, `returnDate` (YYYY-MM-DD) | Returns the fine breakdown for that book |

Fine rate: **₹5/day** for every day past the due date. Returning on or
before the due date produces a fine of `0.0`.

### Sample response

```
bookId=101
title=Introduction to Algorithms
dueDate=2026-08-01
returnDate=2026-08-10
daysLate=9
fine=45.0
```

Invalid `bookId` or malformed dates return a `400` with a plain-text
`error=...` message instead of crashing the server.

## How to run

Requires JDK 11+ (uses `java.time` and `com.sun.net.httpserver`, both
part of the standard library).

```bash
# 1. Compile
javac -d bin src/FineCalculatorServer.java src/FineCalculatorClient.java

# 2. Start the server (run from the project root, so it can find data/)
java -cp bin FineCalculatorServer

# 3. In a second terminal, run the client
java -cp bin FineCalculatorClient
```

You can also hit the server directly with `curl`:

```bash
curl "http://localhost:8080/books"
curl "http://localhost:8080/calculateFine?bookId=101&returnDate=2026-08-10"
```

## Why this project

Originally built as a distributed systems (CSI3012) assignment to
demonstrate RPC-style client-server communication in Java without relying
on any external RPC or web framework — the server, request parsing, and
response formatting are all implemented from the standard library up.

## Possible extensions

- Add a `PUT /books/{id}` endpoint to update due dates
- Multi-threaded executor (`Executors.newFixedThreadPool`) for concurrent
  request handling under load
- Persist the catalog back to disk after updates
