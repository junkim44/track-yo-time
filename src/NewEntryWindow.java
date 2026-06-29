import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

public class NewEntryWindow extends JDialog {

    // ----- tab panel -----
    JTabbedPane tabs;

    // ----- company tab fields -----
    JTextField txtCompanyName;
    JCheckBox  chkCompanyActive;
    JButton    btnSaveCompany;

    // ----- project tab fields -----
    JComboBox<String> cmbProjectCompany;
    JTextField        txtProjectName;
    JCheckBox         chkProjectActive;
    JButton           btnSaveProject;

    // reference to the main dock so combos can be refreshed after saving
    private final track_yo_time_GUI owner;

    public NewEntryWindow(track_yo_time_GUI owner) {
        super(owner, "New Company / Project", false);  // non-modal so dock stays usable
        this.owner = owner;

        setSize(340, 220);
        setLocationRelativeTo(owner);
        setResizable(false);
        // dispose only this window, not the whole app
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        buildUI();
        initListeners();
    }

    private void buildUI() {
        // dark window background
        getContentPane().setBackground(UITheme.BG);

        tabs = new JTabbedPane();
        // style the tab strip to match the dark theme
        tabs.setBackground(UITheme.BG);
        tabs.setForeground(UITheme.FG);
        tabs.setFont(UITheme.BASE);
        tabs.setBorder(BorderFactory.createEmptyBorder());

        tabs.addTab("New Company", buildCompanyPanel());
        tabs.addTab("New Project", buildProjectPanel());

        // invert the selected tab's text to dark so it stays readable on the
        // lighter selected-tab background, keep unselected tabs light
        tabs.addChangeListener(e -> updateTabColors());
        updateTabColors();

        setLayout(new BorderLayout());
        add(tabs, BorderLayout.CENTER);
    }

    // method to set readable text colors based on which tab is selected
    private void updateTabColors() {
        int selected = tabs.getSelectedIndex();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            // dark text on the selected (light) tab, light text on the rest
            tabs.setForegroundAt(i, i == selected ? UITheme.BG : UITheme.FG);
        }
    }

    // ----- company tab -----
    private JPanel buildCompanyPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        UITheme.stylePanel(panel);
        panel.setBorder(UITheme.padding(16, 16, 16, 16));

        GridBagConstraints c = new GridBagConstraints();
        c.insets  = new Insets(6, 4, 6, 4);
        c.anchor  = GridBagConstraints.WEST;
        c.fill    = GridBagConstraints.HORIZONTAL;

        txtCompanyName   = new JTextField(18);
        chkCompanyActive = new JCheckBox("Active", true);
        btnSaveCompany   = new JButton("Save Company");
        UITheme.styleField(txtCompanyName);
        UITheme.styleCheckBox(chkCompanyActive);
        UITheme.styleButton(btnSaveCompany);

        // company name row
        JLabel lblName = new JLabel("Company name:");
        UITheme.styleLabel(lblName);
        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        panel.add(lblName, c);
        c.gridx = 1; c.weightx = 1;
        panel.add(txtCompanyName, c);

        // active checkbox row
        c.gridx = 1; c.gridy = 1; c.weightx = 1;
        panel.add(chkCompanyActive, c);

        // save button row
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        UITheme.stylePanel(btnRow);
        btnRow.add(btnSaveCompany);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2;
        panel.add(btnRow, c);

        return panel;
    }

    // ----- project tab -----
    private JPanel buildProjectPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        UITheme.stylePanel(panel);
        panel.setBorder(UITheme.padding(16, 16, 16, 16));

        GridBagConstraints c = new GridBagConstraints();
        c.insets  = new Insets(6, 4, 6, 4);
        c.anchor  = GridBagConstraints.WEST;
        c.fill    = GridBagConstraints.HORIZONTAL;

        // load existing companies so user can pick which one owns this project
        cmbProjectCompany = new JComboBox<>();
        for (Company co : Company.getAllCompanies()) {
            cmbProjectCompany.addItem(co.getCompanyName());
        }
        UITheme.styleCombo(cmbProjectCompany);

        txtProjectName   = new JTextField(18);
        chkProjectActive = new JCheckBox("Active", true);
        btnSaveProject   = new JButton("Save Project");
        UITheme.styleField(txtProjectName);
        UITheme.styleCheckBox(chkProjectActive);
        UITheme.styleButton(btnSaveProject);

        // company picker row
        JLabel lblCompany = new JLabel("Company:");
        UITheme.styleLabel(lblCompany);
        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        panel.add(lblCompany, c);
        c.gridx = 1; c.weightx = 1;
        panel.add(cmbProjectCompany, c);

        // project name row
        JLabel lblName = new JLabel("Project name:");
        UITheme.styleLabel(lblName);
        c.gridx = 0; c.gridy = 1; c.weightx = 0;
        panel.add(lblName, c);
        c.gridx = 1; c.weightx = 1;
        panel.add(txtProjectName, c);

        // active checkbox row
        c.gridx = 1; c.gridy = 2; c.weightx = 1;
        panel.add(chkProjectActive, c);

        // save button row
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        UITheme.stylePanel(btnRow);
        btnRow.add(btnSaveProject);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        panel.add(btnRow, c);

        return panel;
    }

    private void initListeners() {

        // save company button - insert into DB then reload the dock's company combo
        btnSaveCompany.addActionListener(e -> {
            String name = txtCompanyName.getText().trim();
            // validate that name is not empty
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Company name cannot be empty.",
                        "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // build and insert company
            Company newCompany = new Company(name, chkCompanyActive.isSelected(), LocalDate.now());
            try {
                Company.insertCompany(newCompany);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving company: " + ex.getMessage(),
                        "DB Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            // refresh the dock combos so the new company appears immediately
            owner.loadCompanies();
            // also refresh this window's project tab company picker
            refreshProjectCompanyCombo();
            txtCompanyName.setText("");
            JOptionPane.showMessageDialog(this, "Company saved.", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        });

        // save project button - insert into DB then reload the dock's project combo
        btnSaveProject.addActionListener(e -> {
            String companyName = (String) cmbProjectCompany.getSelectedItem();
            String projectName = txtProjectName.getText().trim();
            // validate that name is not empty
            if (projectName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Project name cannot be empty.",
                        "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // look up the company ID
            int companyID = Company.getCompanyID(companyName != null ? companyName : "");
            if (companyID == -1) {
                JOptionPane.showMessageDialog(this, "Could not find company in database.",
                        "DB Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            // build and insert project
            Project newProject = new Project(companyID, companyName, true,
                    0, projectName, chkProjectActive.isSelected(),
                    LocalDate.now(), null, 0.0);
            Project.insertProject(newProject);
            // refresh the dock's project combo if this company is currently selected
            String dockCompany = (String) owner.cmbCompany.getSelectedItem();
            if (companyName != null && companyName.equals(dockCompany)) {
                owner.loadProjects(companyID);
            }
            txtProjectName.setText("");
            JOptionPane.showMessageDialog(this, "Project saved.", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        });
    }

    // method to refresh the company picker in the project tab after a new company is added
    private void refreshProjectCompanyCombo() {
        cmbProjectCompany.removeAllItems();
        for (Company co : Company.getAllCompanies()) {
            cmbProjectCompany.addItem(co.getCompanyName());
        }
    }
}
