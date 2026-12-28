# GoBeyond

GoBeyond is a Java Swing desktop application for managing flights, bus trips and train journeys. It stores the trip catalog and bookings in a local file.

## Features

- Create, edit and delete trips, then search by origin, destination and transport mode.
- Book available seats, look up booking details and calculate total revenue.
- Save and reload trip and customer booking data. A new catalog starts with sample trips.

## Project structure

| Path | Contents |
| --- | --- |
| `src/main/java/gobeyond/` | Trip models, booking logic and file storage |
| `src/main/java/gobeyond/ui/` | Swing windows and the `BookingApp` entry point |
| `src/test/java/gobeyond/` | JUnit Jupiter tests |
| `docs/` | API documentation and UML diagram |
| `pom.xml` | Maven build and executable JAR configuration |

## Requirements

Use a JDK with Java 8 support, Apache Maven 3.6.3 or later and a graphical desktop. The build targets Java 8 and uses JUnit Jupiter 5.11.4 for testing.

## Build and run

The following commands require the complete source tree, including the storage and UI packages. Run them from the project root.

```sh
mvn clean package
java -jar target/GoBeyond.jar
```

The application opens `go-beyond.tsv` in the working directory by default. To use a separate catalog, pass a file path as the first argument.

```sh
java -jar target/GoBeyond.jar demo.tsv
```

On Windows, `Run-GoBeyond.cmd` launches the bundled `GoBeyond.jar` beside the script.

## Testing

Run `mvn test` to check fare calculations, seat availability, input validation, search, booking history and file persistence. Maven also runs these tests during packaging.
