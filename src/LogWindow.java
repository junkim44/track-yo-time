import javax.swing.*;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class LogWindow extends JFrame {

    // ----- filter controls -----
    JComboBox<String> filterCompany;
    JComboBox<String> filterProject;
    JTextField filterDate;
    JCheckBox chkUnpaidOnly;
    JButton btnApplyFilter;

    // ----- table -----
    DefaultTableModel tableModel;
    JTable table;

    // ----- summary -----
    JLabel lblTotalHours;

    private static final String[] COLUMNS =
            { "Task ID", "Date", "Company", "Project", "Task", "Start", "End", "Hours", "Paid" };
    private static final int COL_TASK_ID = 0;
    private static final int COL_HOURS = 7;
    private static final int COL_PAID = 8;

    public LogWindow() {
        super("track_yo_time — Hours Worked");
        setSize(700, 450);
        setLocationRelativeTo(null);
        // dispose closes only this window, not the whole app
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        UITheme.applyIcon(this);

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

        chkUnpaidOnly = new JCheckBox("Unpaid only");
        UITheme.styleCheckBox(chkUnpaidOnly);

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
        filterBar.add(chkUnpaidOnly);
        filterBar.add(btnApplyFilter);

        // ----- log table -----
        tableModel = new DefaultTableModel(COLUMNS, 0) {
            // only the Paid column is editable, rendered/edited as a checkbox
            @Override public boolean isCellEditable(int r, int c) { return c == COL_PAID; }
            @Override public Class<?> getColumnClass(int c) { return c == COL_PAID ? Boolean.class : Object.class; }
        };
        table = new JTable(tableModel);
        UITheme.styleTable(table);
        // hide the Task ID column - kept in the model so rows stay addressable, but not shown to the user
        table.getColumnModel().removeColumn(table.getColumnModel().getColumn(COL_TASK_ID));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.PANEL);

        // ----- summary bar -----
        JPanel summaryBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 8));
        UITheme.stylePanel(summaryBar);
        summaryBar.setBorder(UITheme.padding(4, 10, 8, 10));
        lblTotalHours = new JLabel("Total Hours Worked: 0.00 hrs");
        UITheme.styleLabel(lblTotalHours);
        summaryBar.add(lblTotalHours);

        setLayout(new BorderLayout());
        add(filterBar,  BorderLayout.NORTH);
        add(scroll,     BorderLayout.CENTER);
        add(summaryBar, BorderLayout.SOUTH);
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
            boolean unpaidOnly = chkUnpaidOnly.isSelected();

            boolean allCompanies = companyName == null || companyName.equals("All companies");
            boolean allProjects  = projectName == null || projectName.equals("All projects");

            List<Object[]> rows;
            if (allCompanies && allProjects) {
                // no filters selected - show everything
                rows = Task.getAllTasks(unpaidOnly);
            } else if (!allCompanies && !allProjects) {
                // both company and project selected - filter by project
                int companyID = Company.getCompanyID(companyName);
                int projectID = Project.getProjectID(projectName, companyID);
                rows = Task.getAllTasks(projectID, unpaidOnly);
            } else if (!allCompanies) {
                // only company selected - show all projects under that company
                rows = Task.getAllTasksByCompany(companyName, unpaidOnly);
            } else {
                // only project selected without a company - show everything
                rows = Task.getAllTasks(unpaidOnly);
            }
            setRows(rows);
        });

        // when the Paid checkbox is toggled in the table, push the change to the database
        tableModel.addTableModelListener(e -> {
            if (e.getType() == TableModelEvent.UPDATE && e.getColumn() == COL_PAID) {
                int row = e.getFirstRow();
                int taskID = (Integer) tableModel.getValueAt(row, COL_TASK_ID);
                boolean paid = (Boolean) tableModel.getValueAt(row, COL_PAID);
                Task.updateTaskPaid(taskID, paid);
            }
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
        recomputeTotalHours();
    }

    // method to sum the Hours column of every row currently in the table and update the summary label
    private void recomputeTotalHours() {
        long totalSeconds = 0;
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            String hhmmss = (String) tableModel.getValueAt(row, COL_HOURS);
            if (hhmmss == null) continue;
            String[] parts = hhmmss.split(":");
            if (parts.length != 3) continue;
            long h = Long.parseLong(parts[0]);
            long m = Long.parseLong(parts[1]);
            long s = Long.parseLong(parts[2]);
            totalSeconds += h * 3600 + m * 60 + s;
        }
        double totalHours = totalSeconds / 3600.0;
        lblTotalHours.setText(String.format("Total Hours Worked: %.2f hrs", totalHours));
    }
}
