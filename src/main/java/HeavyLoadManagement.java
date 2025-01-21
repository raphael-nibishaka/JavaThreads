import com.github.javafaker.Faker;

import java.sql.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HeavyLoadManagement {

    private static final String URL = "jdbc:mysql://localhost:3306/heavy_load_management";
    private static final String USER = "root"; // Replace with your DB username
    private static final String PASSWORD = "raphy"; // Replace with your DB password

    private static final int TOTAL_RECORDS = 10_000_000;
    private static final int RECORDS_PER_THREAD = 2_000_000; // Increased records per thread
    private static final int NUM_THREADS = 4; // Reduced number of threads to balance load and reduce contention
    private static final int BATCH_SIZE = 100_000; // Adjusted batch size for better performance

    public static void main(String[] args) {
        ExecutorService executorService = Executors.newFixedThreadPool(NUM_THREADS);
        Faker faker = new Faker();
        String insertQuery = "INSERT INTO Person (name, email, address, age) VALUES (?, ?, ?, ?)";

        // Ensure the correct distribution of work across threads
        for (int i = 0; i < NUM_THREADS; i++) {
            final int threadStart = i * RECORDS_PER_THREAD;
            executorService.submit(() -> insertRecords(faker, insertQuery, threadStart));
        }

        executorService.shutdown();
    }

    private static void insertRecords(Faker faker, String insertQuery, int startId) {
        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {
            connection.setAutoCommit(false); // Disable auto-commit for better performance
            try (PreparedStatement statement = connection.prepareStatement(insertQuery)) {
                int count = 0;

                for (int i = startId; i < startId + RECORDS_PER_THREAD; i++) {
                    statement.setString(1, faker.name().fullName());
                    statement.setString(2, faker.internet().emailAddress());
                    statement.setString(3, faker.address().fullAddress());
                    statement.setInt(4, faker.number().numberBetween(18, 99));
                    statement.addBatch();
                    count++;

                    // Execute batch after reaching batch size
                    if (count % BATCH_SIZE == 0) {
                        statement.executeBatch(); // Execute batch
                        connection.commit(); // Commit transaction
                        System.out.println("Inserted " + count + " records in thread starting at " + startId);
                    }
                }

                // Execute any remaining records after loop
                statement.executeBatch();
                connection.commit();
                System.out.println("Thread starting at " + startId + " finished inserting " + count + " records.");
            } catch (SQLException e) {
                e.printStackTrace();
                connection.rollback(); // Rollback on error to maintain data integrity
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
