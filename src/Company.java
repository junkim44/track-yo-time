import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Company {
    // Attributes
    private int companyID;
    private String companyName;
    private boolean companyActive;
    private LocalDate startDate;
    private LocalDate endDate;

    // encapsulation getters and setters
    public int getCompanyID(){ return companyID; }
    public void setCompanyID(int newCompanyID) { this.companyID = newCompanyID; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String newCompanyName) { this.companyName = newCompanyName; }
    public boolean getCompanyActive() { return companyActive; }
    public void setCompanyActive(boolean newCompanyActive) { this.companyActive = newCompanyActive; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(String input){
        // for date, input will be string and has to be parsed to localdate.
        LocalDate startDate;
        startDate = LocalDate.parse(input);
        this.startDate = startDate;
    }
    public LocalDate getEndDate(){ return endDate; }
    public void setEndDate(String input){
        // same as start date
        LocalDate endDate;
        endDate = LocalDate.parse(input);
        this.endDate = endDate;
    }
    // toString so JComboBox displays the company name instead of the object reference
    @Override
    public String toString() { return companyName; }

    // empty constructor
    public Company(){}
    // constructor for project
    public Company(int cID, String cName, boolean cActive) {
        this.companyID = cID;
        this.companyName = cName;
        this.companyActive = cActive;
    }
    // constructor
    public Company(String cName, boolean cActive, LocalDate sDate) {
        this.companyName = cName;
        this.companyActive = cActive;
        this.startDate = sDate;
    }
    // constructor for read
    public Company(int cID, String cName, boolean cActive, LocalDate sDate, LocalDate eDate){
        this.companyID = cID;
        this.companyName = cName;
        this.companyActive = cActive;
        this.startDate = sDate;
        this.endDate = eDate;
    }

    // method to insert company into database
    public static void insertCompany(Company company) throws SQLException {
        // sql command
        String sql = "INSERT INTO company (company_name, is_active, start_date) VALUES (?, ?, ?)";
        // get connection (not in try-with-resources so the shared connection stays open)
        Connection conn = DatabaseConnection.getConn();
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            // bind values
            ps.setString(1, company.getCompanyName());
            ps.setBoolean(2, company.getCompanyActive());
            ps.setObject(3, company.getStartDate());
            // execute it
            ps.executeUpdate();
        } catch (SQLException e){
            System.out.println("Error: " + e);
        }
    }

    // method to get all companies from database
    public static List<Company> getAllCompanies(){
        // sql command
        String sql = "SELECT company_id, company_name, is_active, start_date, end_date FROM company";
        // create a list to hold all companies
        List<Company> result = new ArrayList<>();
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return result;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            // loop through all rows
            while (rs.next()) {
                // end_date can be null if company is still active
                String endStr = rs.getString("end_date");
                LocalDate eDate = (endStr != null) ? LocalDate.parse(endStr) : null;
                Company c = new Company(
                        rs.getInt("company_id"),
                        rs.getString("company_name"),
                        rs.getBoolean("is_active"),
                        LocalDate.parse(rs.getString("start_date")),
                        eDate);
                result.add(c);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
        return result;
    }

    // method to get company ID by name
    public static int getCompanyID(String name) {
        // sql command
        String sql = "SELECT company_id FROM company WHERE company_name = ?";
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return -1;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // bind value
            ps.setString(1, name);
            // execute and read result
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("company_id");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
        // return -1 if not found
        return -1;
    }
}
