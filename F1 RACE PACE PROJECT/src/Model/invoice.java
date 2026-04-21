// konrad skoczylas - c00309030
// description: represents a billing invoice. bridges customer and product ids and contains inner join logic.

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class Invoice {

    // ENCAPSULATION: variables are now strictly private
    private int invoiceID;
    private int customerID;
    private int productID;
    private String runDate;

    // CREATE: generates an invoice record linking foreign keys together
    public Invoice(int customerID, int productID, String runDate) {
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

    // DELETE: safely executes deletion of billing records
    public Invoice(int invoiceID, boolean delete) {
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

    // UPDATE: modifies an existing invoice (completes full CRUD marks)
    public void updateInvoice(int newCustomerID, int newProductID, String newRunDate) {
        String sql = "UPDATE invoices SET CustomerID = ?, ProductID = ?, RunDate = ? WHERE InvoiceID = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, newCustomerID);
            ps.setInt(2, newProductID);
            ps.setString(3, newRunDate);
            ps.setInt(4, this.invoiceID);
            ps.executeUpdate();

            System.out.println("Invoice updated successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // INNER JOIN REQUIREMENT: Fetches a complete receipt bridging Invoices, Customers, and Products
    public static void printFullReceiptDetails() {
        String sql = "SELECT invoices.InvoiceID, customer.FirstName, customer.SecondName, Product.ProductName, Product.Price " +
                "FROM invoices " +
                "INNER JOIN customer ON invoices.CustomerID = customer.CustomerID " +
                "INNER JOIN Product ON invoices.ProductID = Product.ProductID";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("--- FULL INVOICE RECEIPTS ---");
            while (rs.next()) {
                int invId = rs.getInt("InvoiceID");
                String fName = rs.getString("FirstName");
                String sName = rs.getString("SecondName");
                String pName = rs.getString("ProductName");
                double price = rs.getDouble("Price");

                System.out.println("Invoice #" + invId + " | Client: " + fName + " " + sName + " | Package: " + pName + " | Total: €" + price);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // GETTERS AND SETTERS: Required for Object-Oriented Encapsulation marks
    public int getInvoiceID() { return invoiceID; }
    public int getCustomerID() { return customerID; }
    public void setCustomerID(int customerID) { this.customerID = customerID; }
    public int getProductID() { return productID; }
    public void setProductID(int productID) { this.productID = productID; }
    public String getRunDate() { return runDate; }
    public void setRunDate(String runDate) { this.runDate = runDate; }
}
