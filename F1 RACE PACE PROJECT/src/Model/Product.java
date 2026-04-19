// konrad skoczylas - c00309030
// description: manages analysis packages. includes complex methods for fetching all available products from the database and mapping them into a java collection.

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class Product {

    private int productID;
    private String productName;
    private String description;
    private double price;

    // constructor for creating a new product and inserting it instantly into the db
    public Product(String productName, String description, double price) {
        this.productName = productName;
        this.description = description;
        this.price = price;

        String sql = "INSERT INTO Product (ProductName, Description, Price) VALUES (?, ?, ?)";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, productName);
            ps.setString(2, description);
            ps.setDouble(3, price);
            ps.executeUpdate();

            // syncs the local object id with the auto-generated database id
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                this.productID = rs.getInt(1);
            }

            System.out.println("Product created with ID: " + productID);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // secondary constructor used exclusively for triggering row deletions
    public Product(int productID, boolean delete) {
        this.productID = productID;
        if(delete) {
            String sql = "DELETE FROM Product WHERE ProductID = ?";

            try (Connection conn = DBConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, productID);
                int rows = ps.executeUpdate();
                System.out.println(rows + " product deleted.");

            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // complex static method: connects to the database, pulls all product records,
    // instantiates them as java objects, and packs them into an arraylist for the frontend to use.
    public static List<Product> getAllProducts() {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT * FROM Product";

        try (Connection conn = DBConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            // iterates through every single row returned by the query
            while (rs.next()) {
                // calls the private constructor below to build the object without executing an insert
                Product p = new Product(
                        rs.getInt("ProductID"),
                        rs.getString("ProductName"),
                        rs.getString("Description"),
                        rs.getDouble("Price")
                );
                products.add(p); // append newly mapped object to the list
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }

    // private internal constructor used by the getallproducts method to map existing database
    // fields into a java object locally without duplicating data back into sql.
    private Product(int productID, String productName, String description, double price){
        this.productID = productID;
        this.productName = productName;
        this.description = description;
        this.price = price;
    }

    // standard getter methods for data retrieval
    public int getProductID() { return productID; }
    public String getProductName() { return productName; }
    public String getDescription() { return description; }
    public double getPrice() { return price; }
}