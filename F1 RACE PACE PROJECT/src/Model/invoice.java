// konrad skoczylas - c00309030
// description: represents a billing invoice. acts as a relational bridge linking a customer id to a purchased product id.

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class invoice {

    int invoiceID;
    int customerID;
    int productID;
    String runDate;

    // generates an invoice record linking foreign keys together
    public invoice(int customerID, int productID, String runDate) {
        this.customerID = customerID;
        this.productID = productID;
        this.runDate = runDate;

        String sql = "INSERT INTO invoices (CustomerID, ProductID, RunDate) VALUES (?, ?, ?)";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, customerID);
            ps.setInt(2, productID);
            ps.setString(3, runDate);
            ps.executeUpdate();

            // syncs the java object with the newly created sql primary key
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                this.invoiceID = rs.getInt(1);
            }

            System.out.println("Invoice created with ID: " + invoiceID);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // safely executes deletion of billing records
    public invoice(int invoiceID, boolean delete) {
        this.invoiceID = invoiceID;
        String sql = "DELETE FROM invoices WHERE InvoiceID = ?";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, invoiceID);
            int rows = ps.executeUpdate();
            System.out.println(rows + " invoice deleted.");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}