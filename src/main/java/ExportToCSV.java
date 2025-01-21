import com.opencsv.CSVWriter;

import java.io.FileWriter;
import java.io.IOException;
import java.sql.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExportToCSV {
    private static final String URL = "jdbc:mysql://localhost:3306/heavy_load_management";
    private static final String USER = "root"; // Replace with your DB username
    private static final String PASSWORD = "raphy"; // Replace with your DB password
    private static final String OUTPUT_FILE = "people.csv";
    private static final int NUM_THREADS = 4; // Number of threads
    private static final int CHUNK_SIZE = 2_500_000; // Number of records per thread

    public static void main(String[] args) {
        ExecutorService executorService = Executors.newFixedThreadPool(NUM_THREADS);

        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {
            int totalRecords = getTotalRecordCount(connection);
            System.out.println("Total records to export: " + totalRecords);

            try (CSVWriter writer = new CSVWriter(new FileWriter(OUTPUT_FILE))) {
                // Write the CSV headers
                String[] headers = {"ID", "Name", "Email", "Address", "Age"};
                writer.writeNext(headers);

                for (int i = 0; i < NUM_THREADS; i++) {
                    final int startId = i * CHUNK_SIZE + 1;
                    final int endId = Math.min(startId + CHUNK_SIZE - 1, totalRecords);

                    // Submit tasks for parallel execution
                    executorService.submit(() -> exportChunkToCSV(startId, endId, writer));
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        executorService.shutdown();
    }

    private static int getTotalRecordCount(Connection connection) throws SQLException {
        String countQuery = "SELECT COUNT(*) FROM Person";
        try (PreparedStatement countStmt = connection.prepareStatement(countQuery);
             ResultSet resultSet = countStmt.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }
        return 0;
    }

    private static void exportChunkToCSV(int startId, int endId, CSVWriter writer) {
        String selectQuery = "SELECT * FROM Person WHERE id BETWEEN ? AND ?";

        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement statement = connection.prepareStatement(selectQuery, ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY)) {

            // Set parameters for the range of records
            statement.setInt(1, startId);
            statement.setInt(2, endId);
            statement.setFetchSize(10_000);

            synchronized (writer) { // Synchronize writing to the shared file
                try (ResultSet resultSet = statement.executeQuery()) {
                    int recordCount = 0;
                    while (resultSet.next()) {
                        String[] record = {
                                String.valueOf(resultSet.getInt("id")),
                                resultSet.getString("name"),
                                resultSet.getString("email"),
                                resultSet.getString("address"),
                                String.valueOf(resultSet.getInt("age"))
                        };
                        writer.writeNext(record);
                        recordCount++;

                        if (recordCount % 100_000 == 0) {
                            System.out.println("Thread handling " + startId + " to " + endId + " exported " + recordCount + " records.");
                        }
                    }
                    System.out.println("Thread handling " + startId + " to " + endId + " completed. Records exported: " + recordCount);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
