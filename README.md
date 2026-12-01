# RapidoCampus — SMVITM Campus Ride-Share (Team 05)

**Course:** Object Oriented Programming with Java (`25CSIP320`) — 3rd Semester, Dept. of AI & DS, SMVITM Bantakal  
**Tagline:** *Share empty pillion seats and split petrol costs between riders.*

## Project Structure
- `com.ride.vehicle`: `Shareable` (JDK 9+ `default`, `static`, `private` methods), `CampusVehicle` (abstract), `Scooter`, `ElectricScooter`
- `com.ride.trip`: `RouteNetwork` (2D `DISTANCES` matrix, route string parser, recursive multi-stop fare split), `RideStatus` (`enum` with `values()` & `valueOf()`), `RideTrip` (inner class `FareReceipt`, `synchronized`/`wait()`/`notify()` seat pool)
- `com.ride.matching`: `RiderRequestThread` (`Thread` subclass using `join()` & `try-catch-finally`), `RideMatcher` (matching, dynamic dispatch demo, Eco-Leaderboard)
- `com.ride.exception`: `NoSeatsLeftException`, `RouteMismatchException`
- `com.ride`: `Main` (interactive `switch` menu + `--demo` mode)

## Run Commands
Compile and run interactively (JDK 17+):
```powershell
javac -d out (Get-ChildItem -Recurse src\main\java\*.java)
java -cp out com.ride.Main
```

Run the 1-click guided class demo:
```powershell
java -cp out com.ride.Main --demo
```

Run JUnit 5 tests with Maven:
```powershell
mvn test
```
