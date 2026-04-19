public class MYJDBC {
    public class void main (String[] args){
        try {
            Connection connectino = DriverManager.getConnection(
                    "jdbc:mysql://127.0.0.1:3306/?user=root",
                    "root",
                    "Barbarka132!",
                    );

            Statement statement = connection.createSatement();
            ResultSet resultSet = statement.executeQuery ("SELECT * FROM CUSTOMER");
            while (resultSet.next()){
                system.out.println(resultSet.getint("customer_id"))
                system.out.println(resultSet.getString("email"))
                system.out.println(resultSet.getString("team_name"))
            }
        }
    }