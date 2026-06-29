import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Project inherits from company
public class Project extends Company {
    // attributes
    private int projectID;
    private String projectName;
    private boolean projectActive;
    private LocalDate projectStart;
    private LocalDate projectEnd;
    private double totalTime;

    // encapsulation getters and setters
    public int getProjectID() { return projectID; }
    public void setProjectID(int newProjectID) { this.projectID = newProjectID; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String newProjectName){ this.projectName = newProjectName; }
    public boolean getProjectActive() { return projectActive; }
    public void setProjectActive(boolean isActive){ this.projectActive = isActive; }
    public LocalDate getProjectStart(){ return projectStart; }
    public void setProjectStart(LocalDate newStart) { this.projectStart = newStart; }
    public LocalDate getProjectEnd() { return projectEnd; }
    public void setProjectEnd(LocalDate newEnd) { this.projectEnd = newEnd; }
    public double getTotalTime() { return totalTime; }
    public void setTotalTime(double newTime){ this.totalTime = newTime; }
    // toString so JComboBox displays the project name instead of the object reference
    @Override
    public String toString() { return projectName; }

    // empty constructor
    public Project(){}
    // constructor
    public Project(int cID, String cName, boolean cActive, int pID, String pName, boolean pActive, LocalDate pStart, LocalDate pEnd, double tTime) {
        super(cID, cName, cActive);
        this.projectID = pID;
        this.projectName = pName;
        this.projectActive = pActive;
        this.projectStart = pStart;
        this.projectEnd = pEnd;
        this.totalTime = tTime;
    }

    // method to insert project into database
    public static void insertProject(Project p) {
        // sql command
        String sql = "INSERT INTO project (company_id, project_name, is_active, start_date) VALUES (?, ?, ?, ?)";
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            // bind values
            ps.setInt(1, p.getCompanyID());
            ps.setString(2, p.getProjectName());
            ps.setBoolean(3, p.getProjectActive());
            ps.setObject(4, p.getProjectStart());
            // execute it
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
    }

    // method to get all projects for a given company
    public static List<Project> getAllProjectsByCompany(int companyID) {
        // sql command - join company so we have the company name available
        String sql = "SELECT p.project_id, p.company_id, c.company_name, c.is_active AS c_active, " +
                     "p.project_name, p.is_active, p.start_date, p.end_date " +
                     "FROM project p JOIN company c ON p.company_id = c.company_id " +
                     "WHERE p.company_id = ?";
        // create a list to hold results
        List<Project> result = new ArrayList<>();
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return result;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // bind company id
            ps.setInt(1, companyID);
            // execute and loop through rows
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    // end_date can be null if project is still active
                    String endStr = rs.getString("end_date");
                    LocalDate eDate = (endStr != null) ? LocalDate.parse(endStr) : null;
                    Project proj = new Project(
                            rs.getInt("company_id"),
                            rs.getString("company_name"),
                            rs.getBoolean("c_active"),
                            rs.getInt("project_id"),
                            rs.getString("project_name"),
                            rs.getBoolean("is_active"),
                            LocalDate.parse(rs.getString("start_date")),
                            eDate,
                            0.0);
                    result.add(proj);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
        return result;
    }

    // method to recalculate and store the total hours worked for a project
    public static void updateTotalTime(int projectID) {
        // sql command - sum all task elapsed_time (TIME) as seconds, convert to hours
        // rounded to 2 decimals; COALESCE returns 0 when the project has no tasks yet
        String sql = "UPDATE project SET total_time = " +
                     "(SELECT ROUND(COALESCE(SUM(TIME_TO_SEC(elapsed_time)), 0) / 3600, 2) " +
                     " FROM task WHERE project_id = ?) " +
                     "WHERE project_id = ?";
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // bind the project id to both the subquery and the outer update
            ps.setInt(1, projectID);
            ps.setInt(2, projectID);
            // execute it
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
    }

    // method to read the stored total hours for a project
    public static double getTotalTime(int projectID) {
        // sql command
        String sql = "SELECT total_time FROM project WHERE project_id = ?";
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return 0.0;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // bind value
            ps.setInt(1, projectID);
            // execute and read result
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_time");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
        // return 0 if not found
        return 0.0;
    }

    // method to get project ID by name and company ID
    public static int getProjectID(String name, int companyID) {
        // sql command
        String sql = "SELECT project_id FROM project WHERE project_name = ? AND company_id = ?";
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
            // bind values
            ps.setString(1, name);
            ps.setInt(2, companyID);
            // execute and read result
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("project_id");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
        // return -1 if not found
        return -1;
    }
}
