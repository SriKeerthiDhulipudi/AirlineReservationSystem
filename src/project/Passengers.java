package project;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class Passengers {
    private final Connection connection;
    private final Scanner scanner;
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-M-d");

    public Passengers(Connection connection, Scanner scanner) {
        this.connection = connection;
        this.scanner = scanner;
    }

    /** Utility to parse travel date flexibly **/
    public LocalDate parseTravelDate(String input) {
        try {
            return LocalDate.parse(input, dateFormatter);
        } catch (DateTimeParseException e) {
            System.out.println("❌ Invalid date format. Please use YYYY-MM-DD (e.g., 2025-08-23).");
            return null;
        }
    }

    /** Register a passenger **/
    public void registerPassenger() {
        System.out.print("Enter Passenger Name: ");
        String name = scanner.nextLine();

        int age = 0;
        while (age <= 0) {
            System.out.print("Enter Age : ");
            String ageInput = scanner.nextLine();

            try {
                age = Integer.parseInt(ageInput);
                if (age <= 0) {
                    System.out.println("❌ Age must be positive.");
                }
            } catch (NumberFormatException e) {
                System.out.println("❌ Invalid age. Please enter a number.");
            }
        }

        System.out.print("Enter Passenger Gender: ");
        String gender = scanner.nextLine();

        System.out.print("Enter Contact Number: ");
        String phone = scanner.nextLine();

        System.out.print("Enter Email: ");
        String email = scanner.nextLine();

        String insertQuery = "INSERT INTO passengers (name, age, gender, phone, email) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(insertQuery, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setInt(2, age);
            ps.setString(3, gender);
            ps.setString(4, phone);
            ps.setString(5, email);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int passengerId = rs.getInt(1);
                    System.out.println("✅ Passenger registered successfully! Your Passenger ID is: " + passengerId);
                }
            }
        } catch (SQLException e) {
            System.out.println("❌ Error registering passenger: " + e.getMessage());
        }
    }

    /** View all flights **/
    public void viewAllFlights() {
        String query = "SELECT * FROM flights";
        System.out.println("\nAvailable Flights:");
        System.out.println("------------------------------------------------------------");
        System.out.printf("%-10s %-15s %-12s %-12s %-10s %-10s\n", "ID", "Flight Name", "Source", "Destination", "Seats", "Price");
        System.out.println("------------------------------------------------------------");
        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                System.out.printf("%-10d %-15s %-12s %-12s %-10d %-10.2f\n",
                        rs.getInt("flight_id"),
                        rs.getString("flight_name"),
                        rs.getString("source"),
                        rs.getString("destination"),
                        rs.getInt("available_seats"),
                        rs.getDouble("price"));
            }
        } catch (SQLException e) {
            System.out.println("❌ Error fetching flights: " + e.getMessage());
        }
    }

    /** Search flights by route **/
    public void searchFlights(String source, String destination) {
        String query = "SELECT * FROM flights WHERE source = ? AND destination = ?";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setString(1, source);
            ps.setString(2, destination);

            ResultSet rs = ps.executeQuery();
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println("\nFlight ID: " + rs.getInt("flight_id"));
                System.out.println("Flight Name: " + rs.getString("flight_name"));
                System.out.println("Source: " + rs.getString("source"));
                System.out.println("Destination: " + rs.getString("destination"));
                System.out.println("Departure Time: " + rs.getTimestamp("departure_time"));
                System.out.println("Arrival Time: " + rs.getTimestamp("arrival_time"));
                System.out.println("Available Seats: " + rs.getInt("available_seats"));
                System.out.println("Price: " + rs.getDouble("price"));
                System.out.println("----------------------------------");
            }
            if (!found) {
                System.out.println("❌ No flights found for the given route.");
            }
        } catch (SQLException e) {
            System.out.println("❌ Error searching flights: " + e.getMessage());
        }
    }

    /** Book a ticket **/
    public void bookTicket(int passengerId, String seatNo, int flightId) {
        try {
            connection.setAutoCommit(false);

            // Check available seats
            String seatQuery = "SELECT available_seats FROM flights WHERE flight_id = ? FOR UPDATE";
            try (PreparedStatement ps = connection.prepareStatement(seatQuery)) {
                ps.setInt(1, flightId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next() || rs.getInt("available_seats") <= 0) {
                    System.out.println("❌ No seats available for this flight.");
                    connection.rollback();
                    return;
                }
            }

            // Ensure passenger exists
            String passengerQuery = "SELECT COUNT(*) FROM passengers WHERE passenger_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(passengerQuery)) {
                ps.setInt(1, passengerId);
                ResultSet rs = ps.executeQuery();
                rs.next();
                if (rs.getInt(1) == 0) {
                    System.out.println("❌ Passenger not found. Starting registration.");
                    connection.rollback();

                    // Call registration here
                    registerPassenger();

                    // After registration, ask user to enter the new passenger ID
                    System.out.print("Please enter your new Passenger ID to continue booking: ");
                    String newIdStr = scanner.nextLine();
                    int newPassengerId = -1;
                    try {
                        newPassengerId = Integer.parseInt(newIdStr);
                    } catch (NumberFormatException e) {
                        System.out.println("❌ Invalid Passenger ID entered. Booking cancelled.");
                        return;
                    }

                    // Recursive call to bookTicket with new passenger ID
                    bookTicket(newPassengerId, seatNo, flightId);
                    return;
                }
            }

            // Insert reservation
            String insertRes = "INSERT INTO reservations (passenger_id, flight_id, seat_no) VALUES (?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(insertRes)) {
                ps.setInt(1, passengerId);
                ps.setInt(2, flightId);
                ps.setString(3, seatNo);
                ps.executeUpdate();
            }

            // Decrease available seats
            String updateSeats = "UPDATE flights SET available_seats = available_seats - 1 WHERE flight_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(updateSeats)) {
                ps.setInt(1, flightId);
                ps.executeUpdate();
            }

            connection.commit();
            System.out.println("✅ Ticket booked successfully!");
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            System.out.println("❌ Error booking ticket: " + e.getMessage());
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    /** Cancel a ticket **/
    public void cancelTicket(int reservationId) {
        try {
            connection.setAutoCommit(false);

            // Get flight_id before deleting
            String getFlightId = "SELECT flight_id FROM reservations WHERE reservation_id = ?";
            int flightId;
            try (PreparedStatement ps = connection.prepareStatement(getFlightId)) {
                ps.setInt(1, reservationId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) {
                    System.out.println("❌ No such reservation found.");
                    connection.rollback();
                    return;
                }
                flightId = rs.getInt("flight_id");
            }

            // Delete reservation
            String deleteQuery = "DELETE FROM reservations WHERE reservation_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(deleteQuery)) {
                ps.setInt(1, reservationId);
                if (ps.executeUpdate() == 0) {
                    System.out.println("❌ Failed to cancel ticket.");
                    connection.rollback();
                    return;
                }
            }

            // Increase available seats
            String updateSeats = "UPDATE flights SET available_seats = available_seats + 1 WHERE flight_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(updateSeats)) {
                ps.setInt(1, flightId);
                ps.executeUpdate();
            }

            connection.commit();
            System.out.println("✅ Ticket canceled successfully!");
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            System.out.println("❌ Error canceling ticket: " + e.getMessage());
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    /** Check if passenger exists **/
    public boolean getPassengerByID(int id) {
        String query = "SELECT 1 FROM passengers WHERE passenger_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            System.out.println("❌ Error checking passenger: " + e.getMessage());
            return false;
        }
    }
}
