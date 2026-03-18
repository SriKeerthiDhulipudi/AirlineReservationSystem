package project;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class AirlineReservationSystem {
    private static final String url = "jdbc:mysql://localhost:3306/airline_reservation";
    private static final String username = "root";
    private static final String password = "HappyLearning";

    public static void main(String[] args) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.out.println("❌ MySQL Driver not found!");
            return;
        }

        Scanner sc = new Scanner(System.in);

        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            Passengers passengers = new Passengers(connection, sc);
            Admin admin = new Admin(connection, sc);

            while (true) {
                System.out.println("\n===== Airline Reservation System =====");
                System.out.println("1. Passenger Menu");
                System.out.println("2. Admin Menu");
                System.out.println("3. Exit");
                System.out.print("Enter choice: ");
                int choice = sc.nextInt();

                switch (choice) {
                    case 1:
                        passengerMenu(passengers, connection, sc);
                        break;
                    case 2:
                        if (admin.login()) {
                            adminMenu(admin, sc);
                        } else {
                            System.out.println("❌ Access denied.");
                        }
                        break;

                    case 3:
                        System.out.println("👋 Exiting... Thank you!");
                        sc.close();
                        return;
                    default:
                        System.out.println("❌ Invalid choice! Try again.");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ================= PASSENGER MENU =================
    private static void passengerMenu(Passengers passengers, Connection connection, Scanner sc) throws SQLException {
        while (true) {
            System.out.println("\n===== Passenger Menu =====");
            System.out.println("1. View All Flights");
            System.out.println("2. Book Ticket");
            System.out.println("3. Search Flight");
            System.out.println("4. Cancel Ticket");
            System.out.println("5. Check Seat Availability");
            System.out.println("6. View Passenger Booking History");
            System.out.println("7. Back");
            System.out.print("Enter choice: ");
            int choice = sc.nextInt();

            switch (choice) {
                case 1:
                    passengers.viewAllFlights();
                    break;
                case 2:
                    System.out.print("Enter Passenger ID: ");
                    int passengerId = sc.nextInt();
                    sc.nextLine(); // consume newline

                    // Check if passenger exists
                    PreparedStatement checkPassenger = connection.prepareStatement(
                        "SELECT * FROM passengers WHERE passenger_id = ?");
                    checkPassenger.setInt(1, passengerId);
                    ResultSet rsPassenger = checkPassenger.executeQuery();

                    if (!rsPassenger.next()) {
                        System.out.println("Passenger not found. Please register.");

                        System.out.print("Enter Name: ");
                        String name = sc.nextLine();
                        System.out.print("Enter age: ");
                        String age = sc.nextLine();
                        System.out.print("Enter gender: ");
                        String gender = sc.nextLine();
                        System.out.print("Enter Email: ");
                        String email = sc.nextLine();
                        System.out.print("Enter Phone: ");
                        String phone = sc.nextLine();

                        int ageInt = 0;
                        try {
                            ageInt = Integer.parseInt(age);
                        } catch (NumberFormatException e) {
                            System.out.println("❌ Invalid age format.");
                            return; // or handle input again
                        }

                        PreparedStatement insertPassenger = connection.prepareStatement(
                            "INSERT INTO passengers (name, age, gender, email, phone) VALUES (?, ?, ?, ?, ?)",
                            Statement.RETURN_GENERATED_KEYS);
                        insertPassenger.setString(1, name);
                        insertPassenger.setInt(2, ageInt);
                        insertPassenger.setString(3, gender);
                        insertPassenger.setString(4, email);
                        insertPassenger.setString(5, phone);
                        insertPassenger.executeUpdate();

                        ResultSet generatedKeys = insertPassenger.getGeneratedKeys();
                        if (generatedKeys.next()) {
                            passengerId = generatedKeys.getInt(1);
                            System.out.println("Passenger registered successfully. New Passenger ID: " + passengerId);
                        }
                    }

                 // Ask for travel date string and parse
                    System.out.print("Enter Travel Date (YYYY-MM-DD or YYYY-M-D): ");
                    String travelDateStr = sc.nextLine();
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-M-d");
                    LocalDate travelDate;
                    try {
                        travelDate = LocalDate.parse(travelDateStr, formatter);
                    } catch (DateTimeParseException e) {
                        System.out.println("❌ Invalid date format. Please use yyyy-MM-dd or yyyy-M-d");
                        break;
                    }


                    System.out.print("Enter Seat Number: ");
                    String seatNumber = sc.next();
                    System.out.print("Enter Flight ID: ");
                    int flightId = sc.nextInt();

                    PreparedStatement bookStmt = connection.prepareStatement(
                        "INSERT INTO reservations (passenger_id, flight_id, booking_date, seat_no, status) VALUES (?, ?, ?, ?, 'Booked')");
                    bookStmt.setInt(1, passengerId);
                    bookStmt.setInt(2, flightId);
                    bookStmt.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                    bookStmt.setString(4, seatNumber);

                    int rows = bookStmt.executeUpdate();
                    if (rows > 0) {
                        System.out.println("✅ Ticket booked successfully!");
                    } else {
                        System.out.println("❌ Booking failed.");
                    }
                    break;

                case 3:
                    System.out.print("Enter Source City: ");
                    String source = sc.next();
                    System.out.print("Enter Destination City: ");
                    String destination = sc.next();
                    passengers.searchFlights(source, destination);
                    break;
                case 4:
                    System.out.print("Enter Reservation ID: ");
                    int resId = sc.nextInt();
                    passengers.cancelTicket(resId);
                    break;
                case 5:
                    System.out.print("Enter Flight ID: ");
                    int checkFlightId = sc.nextInt();
                    seatAvailability(connection, checkFlightId);
                    break;
                case 6:
                    System.out.print("Enter Passenger ID: ");
                    int historyPassengerId = sc.nextInt();
                    history(connection, historyPassengerId);
                    break;
                case 7:
                    return; // Back to main menu
                default:
                    System.out.println("❌ Invalid choice! Try again.");
            }
        }
    }

    // ================= ADMIN MENU =================
    private static void adminMenu(Admin admin, Scanner sc) {
        while (true) {
            System.out.println("\n===== Admin Menu =====");
            System.out.println("1. Add Flight");
            System.out.println("2. Manage Booking");
            System.out.println("3. See Report");
            System.out.println("4. Back");
            System.out.print("Enter choice: ");
            int choice = sc.nextInt();

            switch (choice) {
                case 1:
                    admin.addFlight();
                    break;
                case 2:
                    admin.manageBooking();
                    break;
                case 3:
                    admin.seeReport();
                    break;
                case 4:
                    return; // Back to main menu
                default:
                    System.out.println("❌ Invalid choice! Try again.");
            }
        }
    }

    // ✅ Check seat availability
    public static void seatAvailability(Connection connection, int flightId) {
        String query = "SELECT total_seats - COUNT(*) AS available_seats " +
                "FROM flights f " +
                "LEFT JOIN reservations r ON f.flight_id = r.flight_id " +
                "WHERE f.flight_id = ? AND (r.status IS NULL OR r.status != 'Booked')";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, flightId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int availableSeats = rs.getInt("available_seats");
                System.out.println("✅ Available seats: " + availableSeats);
            } else {
                System.out.println("❌ Flight not found.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ✅ Show passenger booking history
    public static void history(Connection connection, int passengerId) {
        String query = "SELECT r.reservation_id, f.flight_name, r.booking_date, r.seat_no, r.status " +
                "FROM reservations r " +
                "JOIN flights f ON r.flight_id = f.flight_id " +
                "WHERE r.passenger_id = ? ORDER BY r.booking_date DESC";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, passengerId);
            ResultSet rs = ps.executeQuery();
            System.out.println("\n===== Booking History =====");
            while (rs.next()) {
                System.out.println("Reservation ID: " + rs.getInt("reservation_id"));
                System.out.println("Flight: " + rs.getString("flight_name"));
                System.out.println("Date: " + rs.getDate("booking_date"));
                System.out.println("Seat: " + rs.getString("seat_no"));
                System.out.println("Status: " + rs.getString("status"));
                System.out.println("------------------------");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ✅ Prevent overbooking
    public static boolean preventOverbooking(Connection connection, int flightId) {
        String query = "SELECT total_seats, COUNT(*) AS booked_seats " +
                "FROM flights f " +
                "LEFT JOIN reservations r ON f.flight_id = r.flight_id AND r.status = 'Booked' " +
                "WHERE f.flight_id = ? GROUP BY total_seats";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, flightId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int totalSeats = rs.getInt("total_seats");
                int bookedSeats = rs.getInt("booked_seats");
                return bookedSeats < totalSeats;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
