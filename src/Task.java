import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class Task extends TimeClass {
    // attributes
    private int taskID;
    private int projectID;
    private String taskName;

    // encapsulation getters and setters
    public int getTaskID() { return taskID; }
    public void setTaskID(int newTaskID) { this.taskID = newTaskID; }
    public int getProjectID() { return projectID; }
    public void setProjectID(int newProjectID) { this.projectID = newProjectID; }
    public String getTaskName() { return taskName; }
    public void setTaskName(String newTaskName) { this.taskName = newTaskName; }

    // empty constructor
    public Task(){}
    // constructor
    public Task(LocalDate sDate, LocalDate eDate, LocalTime sTime, LocalTime eTime, Duration elapsed, int tID, int pID, String tName){
        super(sDate, eDate, sTime, eTime, elapsed);
        this.taskID = tID;
        this.projectID = pID;
        this.taskName = tName;
    }

    // method to insert a completed task session into database
    public static void insertTask(Task t, int projectID, String taskName) {
        // sql command
        String sql = "INSERT INTO task (project_id, task_name, start_date, start_time, end_date, end_time, elapsed_time) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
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
            ps.setInt(1, projectID);
            ps.setString(2, taskName);
            ps.setObject(3, t.getStartDate());
            ps.setObject(4, t.getStartTime());
            ps.setObject(5, t.getEndDate());
            ps.setObject(6, t.getEndTime());
            // store duration as a TIME string HH:MM:SS to match the elapsed_time column type
            long secs = t.getElapsedTime() != null ? t.getElapsedTime().getSeconds() : 0;
            String elapsedStr = String.format("%02d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60);
            ps.setString(7, elapsedStr);
            // execute it
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
    }

    // method to get all tasks for a given project for the log window
    public static List<Object[]> getAllTasks(int projectID) {
        // sql command - join project and company so log window can show all columns
        String sql = "SELECT t.task_name, c.company_name, p.project_name, " +
                     "t.start_date, t.start_time, t.end_date, t.end_time, t.elapsed_time " +
                     "FROM task t " +
                     "JOIN project p ON t.project_id = p.project_id " +
                     "JOIN company c ON p.company_id = c.company_id " +
                     "WHERE t.project_id = ?";
        // create a list to hold rows for the log table
        List<Object[]> rows = new ArrayList<>();
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return rows;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // bind project id
            ps.setInt(1, projectID);
            // execute and loop through rows
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    // elapsed_time is a TIME column - read as string directly (already HH:MM:SS)
                    String hours = rs.getString("elapsed_time");
                    // each row matches LogWindow columns: Date, Company, Project, Task, Start, End, Hours
                    Object[] row = {
                            rs.getString("start_date"),
                            rs.getString("company_name"),
                            rs.getString("project_name"),
                            rs.getString("task_name"),
                            rs.getString("start_time"),
                            rs.getString("end_time"),
                            hours
                    };
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
        return rows;
    }

    // method to get all tasks for a given company across all its projects
    public static List<Object[]> getAllTasksByCompany(String companyName) {
        // sql command - filter by company name via join
        String sql = "SELECT t.task_name, c.company_name, p.project_name, " +
                     "t.start_date, t.start_time, t.end_date, t.end_time, t.elapsed_time " +
                     "FROM task t " +
                     "JOIN project p ON t.project_id = p.project_id " +
                     "JOIN company c ON p.company_id = c.company_id " +
                     "WHERE c.company_name = ?";
        // create a list to hold rows for the log table
        List<Object[]> rows = new ArrayList<>();
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return rows;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // bind company name
            ps.setString(1, companyName);
            // execute and loop through rows
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    // elapsed_time is a TIME column - read as string directly (already HH:MM:SS)
                    String hours = rs.getString("elapsed_time");
                    // each row matches LogWindow columns: Date, Company, Project, Task, Start, End, Hours
                    Object[] row = {
                            rs.getString("start_date"),
                            rs.getString("company_name"),
                            rs.getString("project_name"),
                            rs.getString("task_name"),
                            rs.getString("start_time"),
                            rs.getString("end_time"),
                            hours
                    };
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
        return rows;
    }

    // method to get all tasks across all projects (used when no project filter is selected)
    public static List<Object[]> getAllTasks() {
        // sql command - same join but no WHERE clause
        String sql = "SELECT t.task_name, c.company_name, p.project_name, " +
                     "t.start_date, t.start_time, t.end_date, t.end_time, t.elapsed_time " +
                     "FROM task t " +
                     "JOIN project p ON t.project_id = p.project_id " +
                     "JOIN company c ON p.company_id = c.company_id";
        // create a list to hold rows for the log table
        List<Object[]> rows = new ArrayList<>();
        // get connection
        Connection conn;
        try {
            conn = DatabaseConnection.getConn();
        } catch (SQLException e) {
            System.out.println("Error: " + e);
            return rows;
        }
        // exception handling
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            // loop through all rows
            while (rs.next()) {
                // elapsed_time is a TIME column - read as string directly (already HH:MM:SS)
                String hours = rs.getString("elapsed_time");
                // each row matches LogWindow columns: Date, Company, Project, Task, Start, End, Hours
                Object[] row = {
                        rs.getString("start_date"),
                        rs.getString("company_name"),
                        rs.getString("project_name"),
                        rs.getString("task_name"),
                        rs.getString("start_time"),
                        rs.getString("end_time"),
                        hours
                };
                rows.add(row);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e);
        }
        return rows;
    }
}
