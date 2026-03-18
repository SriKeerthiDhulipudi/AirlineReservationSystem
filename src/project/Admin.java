package project;

import java.sql.*;
import java.util.Scanner;

public class Admin {
    private Connection connection;
    private Scanner sc;

    public Admin(Connection connection, Scanner sc) {
        this.connection = connection;
        this.sc = sc;
    }

    // Admin login method
    public boolean login() {
        sc.nextLine(); // Consume leftover newline
        System.out.print("Enter Admin Username: ");
        String username = sc.nextLine();
        System.out.print("Enter Admin Password: ");
        String password = sc.nextLine();

        String query = "SELECT * FROM admin WHERE username = ? AND password = ?";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setString(1, username);
            ps.setString(2, password);

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                System.out.println("✅ Login successful! Welcome, " + username);
                return true;
            } else {
                System.out.println("❌ Invalid username or password.");
                return false;
            }
        } catch (SQLException e) {
            System.out.println("❌ Error during login: " + e.getMessage());
            return false;
        }
    }

    // 1. Add Flight
    public void addFlight() {
        try {
            sc.nextLine(); 
            System.out.print("Enter Flight Name: ");
            String flightName = sc.nextLine(); 

            System.out.print("Enter Source: ");
            String source = sc.nextLine();

            System.out.print("Enter Destination: ");
            String destination = sc.nextLine();

            System.out.print("Enter Total Seats: ");
            int totalSeats = sc.nextInt();

            System.out.print("Enter Price: ");
            double price = sc.nextDouble();

            String query = "INSERT INTO flights (flight_name, source, destination, departure_time, arrival_time, total_seats, available_seats, price) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement ps = connection.prepareStatement(query);

            ps.setString(1, flightName);
            ps.setString(2, source);
            ps.setString(3, destination);
            // Hardcoded times - you can modify to input from admin if you want
            ps.setTimestamp(4, Timestamp.valueOf("2025-08-15 08:00:00"));
            ps.setTimestamp(5, Timestamp.valueOf("2025-08-15 10:00:00"));
            ps.setInt(6, totalSeats);
            ps.setInt(7, totalSeats); // available seats initially same as total
            ps.setDouble(8, price);

            int rows = ps.executeUpdate();  // Call executeUpdate() only once
            if (rows > 0) {
                System.out.println("✅ Flight added successfully!");
            } else {
                System.out.println("❌ Failed to add flight.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 2. Manage Booking
    public void manageBooking() {
        try {
            System.out.println("=== All Bookings ===");
            String query = "SELECT * FROM reservations";
            Statement stmt = connection.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                System.out.printf("ID: %d | Passenger ID: %d | Flight ID: %d | Date: %s | Seat: %s | Status: %s\n",
                        rs.getInt("reservation_id"),
                        rs.getInt("passenger_id"),
                        rs.getInt("flight_id"),
                        rs.getDate("booking_date"),
                        rs.getString("seat_no"),
                        rs.getString("status"));
            }

            System.out.print("Enter Reservation ID to cancel (or 0 to skip): ");
            int resId = sc.nextInt();
            if (resId != 0) {
                String cancelQuery = "UPDATE reservations SET status='Cancelled' WHERE reservation_id=?";
                PreparedStatement ps = connection.prepareStatement(cancelQuery);
                ps.setInt(1, resId);
                int rows = ps.executeUpdate();
                if (rows > 0) {
                    System.out.println("✅ Booking cancelled.");
                } else {
                    System.out.println("❌ Booking not found.");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 3. See Report
    public void seeReport() {
        try {
            System.out.println("=== Flights Report ===");
            String query = "SELECT f.flight_id, f.source, f.destination, f.total_seats, f.available_seats, f.price, " +
                           "COUNT(r.reservation_id) AS booked_tickets, " +
                           "SUM(f.price) AS total_revenue " +
                           "FROM flights f LEFT JOIN reservations r ON f.flight_id = r.flight_id AND r.status='Booked' " +
                           "GROUP BY f.flight_id";

            Statement stmt = connection.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                System.out.printf("Flight %d: %s → %s | Total Seats: %d | Available: %d | Price: %.2f | Booked: %d | Revenue: %.2f\n",
                        rs.getInt("flight_id"),
                        rs.getString("source"),
                        rs.getString("destination"),
                        rs.getInt("total_seats"),
                        rs.getInt("available_seats"),
                        rs.getDouble("price"),
                        rs.getInt("booked_tickets"),
                        rs.getDouble("total_revenue") == 0 ? 0 : rs.getDouble("total_revenue"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
