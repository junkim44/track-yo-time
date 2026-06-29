import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class LogWindow extends JFrame {

    // ----- filter controls -----
    JComboBox<String> filterCompany;
    JComboBox<String> filterProject;
    JTextField filterDate;
    JButton btnApplyFilter;

    // ----- table -----
    DefaultTableModel tableModel;
    JTable table;

    private static final String[] COLUMNS =
            { "Date", "Company", "Project", "Task", "Start", "End", "Hours" };

    public LogWindow() {
        super("track_yo_time — Hours Worked");
        setSize(700, 450);
        setLocationRelativeTo(null);
        // dispose closes only this window, not the whole app
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        buildUI();
        initListeners();
        // load companies into filter combo on open
        loadFilterCompanies();
    }

    private void buildUI() {
        // dark window background
        getContentPane().setBackground(UITheme.BG);

        // ----- filter row -----
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 8));
        UITheme.stylePanel(filterBar);
        filterBar.setBorder(UITheme.padding(8, 10, 8, 10));

        filterCompany = new JComboBox<>(new String[]{ "All companies" });
        filterProject = new JComboBox<>(new String[]{ "All projects" });
        filterDate    = new JTextField(10);
        filterDate.setToolTipText("yyyy-MM-dd (blank = all dates)");
        UITheme.styleCombo(filterCompany);
        UITheme.styleCombo(filterProject);
        UITheme.styleField(filterDate);

        btnApplyFilter = new JButton("Apply Filter");
        UITheme.styleButton(btnApplyFilter);

        // labels styled for the dark background
        JLabel lblCompany = new JLabel("Company:");
        JLabel lblProject = new JLabel("Project:");
        JLabel lblDate    = new JLabel("Date:");
        UITheme.styleLabel(lblCompany);
        UITheme.styleLabel(lblProject);
        UITheme.styleLabel(lblDate);

        filterBar.add(lblCompany);
        filterBar.add(filterCompany);
        filterBar.add(lblProject);
        filterBar.add(filterProject);
        filterBar.add(lblDate);
        filterBar.add(filterDate);
        filterBar.add(btnApplyFilter);

        // ----- log table -----
        tableModel = new DefaultTableModel(COLUMNS, 0) {
            // cells are read-only
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UITheme.styleTable(table);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.PANEL);

        setLayout(new BorderLayout());
        add(filterBar, BorderLayout.NORTH);
        add(scroll,    BorderLayout.CENTER);
    }

    private void initListeners() {
        // when company filter changes, reload project filter to match
        filterCompany.addActionListener(e -> {
            String selected = (String) filterCompany.getSelectedItem();
            if (selected != null && !selected.equals("All companies")) {
                int companyID = Company.getCompanyID(selected);
                loadFilterProjects(companyID);
            } else {
                // reset project combo to all
                filterProject.setModel(new DefaultComboBoxModel<>(new String[]{ "All projects" }));
            }
        });

        // apply filter button and reload table with matching rows
        btnApplyFilter.addActionListener(e -> {
            String companyName = (String) filterCompany.getSelectedItem();
            String projectName = (String) filterProject.getSelectedItem();

            boolean allCompanies = companyName == null || companyName.equals("All companies");
            boolean allProjects  = projectName == null || projectName.equals("All projects");

            List<Object[]> rows;
            if (allCompanies && allProjects) {
                // no filters selected - show everything
                rows = Task.getAllTasks();
            } else if (!allCompanies && !allProjects) {
                // both company and project selected - filter by project
                int companyID = Company.getCompanyID(companyName);
                int projectID = Project.getProjectID(projectName, companyID);
                rows = Task.getAllTasks(projectID);
            } else if (!allCompanies) {
                // only company selected - show all projects under that company
                rows = Task.getAllTasksByCompany(companyName);
            } else {
                // only project selected without a company - show everything
                rows = Task.getAllTasks();
            }
            setRows(rows);
        });
    }

    // ----- helper methods for populating filter combos -----

    // method to load all companies into the company filter combo
    private void loadFilterCompanies() {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement("All companies");
        for (Company c : Company.getAllCompanies()) {
            model.addElement(c.getCompanyName());
        }
        filterCompany.setModel(model);
    }

    // method to load projects for a company into the project filter combo
    private void loadFilterProjects(int companyID) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement("All projects");
        for (Project p : Project.getAllProjectsByCompany(companyID)) {
            model.addElement(p.getProjectName());
        }
        filterProject.setModel(model);
    }

    // ----- API for the main GUI to push rows in -----
    public void addRow(Object[] row)         { tableModel.addRow(row); }
    public void clearRows()                  { tableModel.setRowCount(0); }
    public void setRows(List<Object[]> rows) {
        clearRows();
        for (Object[] r : rows) tableModel.addRow(r);
    }
}
