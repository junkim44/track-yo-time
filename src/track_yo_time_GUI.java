import javax.swing.*;
import javax.swing.DefaultComboBoxModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.Duration;
import java.util.List;

public class track_yo_time_GUI extends JFrame {

    // ----- UI fields -----
    JPanel contentPane;
    JComboBox<String> cmbCompany;
    JComboBox<String> cmbProject;
    JTextField txtTask;
    JLabel lblElapsed;
    JLabel lblBreakElapsed;
    JButton btnStart;
    JButton btnStop;
    JButton btnBreak;
    JButton btnLog;
    JButton btnNewEntry;
    JButton btnSettings;
    JButton btnMin;
    JButton btnClose;

    // ----- cached new entry window -----
    NewEntryWindow newEntryWindow;

    // ----- timing state -----
    Timer tickTimer;
    Timer breakTimer;
    long accumulatedSeconds = 0;
    long sessionStartEpoch  = 0;
    long breakSeconds       = 0;
    boolean onBreak         = false;
    boolean breakEndPlayed  = false;

    // ----- user-configurable durations (minutes) -----
    int workSessionMinutes          = 25;
    int breakMinutes                = 5;
    boolean reminderShownThisSession = false;

    // ----- current task being tracked -----
    Task currentTask = null;

    // ----- cached child windows -----
    LogWindow logWindow;
    SettingsWindow settingsWindow;

    // ----- colors / fonts -----
    private static final Color BG      = Color.BLACK;
    private static final Color FG      = new Color(230, 230, 230);
    private static final Font UI_FONT  = new Font("SansSerif", Font.PLAIN, 12);

    // drag-to-move state
    private Point dragOrigin = null;

    public track_yo_time_GUI() {
        super("track_yo_time");

        setUndecorated(true);
        setAlwaysOnTop(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        UITheme.applyIcon(this);

        buildUI();
        pack();
        positionBottomRight();
        attachDragListeners();
        initListeners();
    }

    // -----------------------------------------------------------------
    //  UI construction
    // -----------------------------------------------------------------
    private void buildUI() {
        contentPane = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        contentPane.setBackground(BG);
        contentPane.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        setContentPane(contentPane);

        // company and project combos — populated from DB in initListeners
        // default items shown before DB loads
        cmbCompany = styledCombo(new String[]{"Company"}, 80);
        cmbProject = styledCombo(new String[]{"Project"}, 80);

        // task name text field with grey placeholder text
        txtTask = new JTextField(7);
        txtTask.setFont(UI_FONT);
        txtTask.setBackground(new Color(30, 30, 30));
        txtTask.setForeground(new Color(120, 120, 120));  // starts grey for placeholder
        txtTask.setCaretColor(FG);
        txtTask.setText("Enter task");
        txtTask.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 70)),
                BorderFactory.createEmptyBorder(2, 4, 2, 4)));
        // clear placeholder on focus, restore if left empty
        txtTask.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (txtTask.getText().equals("Enter task")) {
                    txtTask.setText("");
                    txtTask.setForeground(FG);
                }
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (txtTask.getText().isBlank()) {
                    txtTask.setText("Enter task");
                    txtTask.setForeground(new Color(120, 120, 120));
                }
            }
        });

        // work elapsed label
        lblElapsed = new JLabel("00:00:00");
        lblElapsed.setForeground(FG);
        lblElapsed.setFont(new Font("Monospaced", Font.BOLD, 13));
        lblElapsed.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));

        // break elapsed label - hidden until break starts
        lblBreakElapsed = new JLabel("Break: 00:00:00");
        lblBreakElapsed.setForeground(new Color(255, 180, 50));
        lblBreakElapsed.setFont(new Font("Monospaced", Font.BOLD, 13));
        lblBreakElapsed.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 6));
        lblBreakElapsed.setVisible(false);

        btnStart = styledButton("Start");
        btnStop = styledButton("Stop");
        btnBreak = styledButton("Break");
        btnLog = styledButton("Log");
        btnNewEntry = styledButton("+");
        btnSettings = styledButton("Settings");
        btnMin = styledButton("_");
        btnClose = styledButton("X");

        // stop and break are disabled until a session is started
        btnStop.setEnabled(false);
        btnBreak.setEnabled(false);

        contentPane.add(cmbCompany);
        contentPane.add(cmbProject);
        contentPane.add(txtTask);
        contentPane.add(lblElapsed);
        contentPane.add(lblBreakElapsed);
        contentPane.add(btnStart);
        contentPane.add(btnStop);
        contentPane.add(btnBreak);
        contentPane.add(btnLog);
        contentPane.add(btnNewEntry);
        contentPane.add(btnSettings);
        contentPane.add(btnMin);
        contentPane.add(btnClose);

        // work tick timer - fires every second while a session is running
        tickTimer = new Timer(1000, e -> {
            long now = System.currentTimeMillis() / 1000;
            long total = accumulatedSeconds + (now - sessionStartEpoch);
            lblElapsed.setText(formatElapsed(total));

            // play break reminder once per work stretch when the work duration is reached
            // stretch is the continuous work since start/resume, so each stretch re-arms
            long stretch = now - sessionStartEpoch;
            if (!reminderShownThisSession && stretch >= workSessionMinutes * 60L) {
                reminderShownThisSession = true;
                AudioPlayer.play("audio/break_start.wav");
            }
        });

        // break countdown timer - fires every second while on break
        breakTimer = new Timer(1000, e -> {
            breakSeconds++;
            lblBreakElapsed.setText("Break: " + formatElapsed(breakSeconds));

            // play break-over audio once when break duration is reached
            if (!breakEndPlayed && breakSeconds >= breakMinutes * 60L) {
                breakEndPlayed = true;
                AudioPlayer.play("audio/break_end.wav");
            }
        });
    }
    //  Event handler
    private void initListeners() {

        // load companies from DB on startup
        loadCompanies();

        // when company selection changes, reload the project combo
        cmbCompany.addActionListener(e -> {
            String selectedCompany = (String) cmbCompany.getSelectedItem();
            if (selectedCompany != null) {
                int companyID = Company.getCompanyID(selectedCompany);
                loadProjects(companyID);
            }
        });

        // start button begins a new work session
        btnStart.addActionListener(e -> {
            // validate that company, project, and task have been selected before starting
            String selectedCompany = (String) cmbCompany.getSelectedItem();
            String selectedProject = (String) cmbProject.getSelectedItem();
            String enteredTask     = txtTask.getText().trim();

            StringBuilder errors = new StringBuilder();
            // validation layer to prevent user from starting the timer if no company, project or task has been selected
            if (selectedCompany == null || selectedCompany.equals("Company"))
                errors.append("• Please select a company.\n");
            if (selectedProject == null || selectedProject.equals("Project"))
                errors.append("• Please select a project.\n");
            if (enteredTask.isEmpty() || enteredTask.equals("Enter task"))
                errors.append("• Please enter a task name.\n");

            // show all errors in one popup and block start
            if (!errors.isEmpty()) {
                JOptionPane.showMessageDialog(this, errors.toString().trim(),
                        "Cannot Start Timer", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // create a new task object and record start time
            currentTask = new Task();
            currentTask.startTimeNow();
            // record epoch for the tick timer
            sessionStartEpoch = System.currentTimeMillis() / 1000;
            onBreak = false;
            reminderShownThisSession = false;
            // start ticking
            tickTimer.start();
            // hide the company, project, and task inputs while the session runs
            cmbCompany.setVisible(false);
            cmbProject.setVisible(false);
            txtTask.setVisible(false);
            contentPane.revalidate();
            contentPane.repaint();
            pack();
            // re-anchor so the bottom-right corner stays pinned to the screen
            positionBottomRight();
            // update button states
            btnStart.setEnabled(false);
            btnStop.setEnabled(true);
            btnBreak.setEnabled(true);
        });

        // stop button ends session, writes to DB, resets everything
        btnStop.addActionListener(e -> {
            tickTimer.stop();
            // play the session end voice line
            AudioPlayer.play("audio/session_end.wav");
            // record end time on the task
            currentTask.endTimeNow();
            // compute total elapsed and store on the task
            long totalSecs = accumulatedSeconds + (System.currentTimeMillis() / 1000 - sessionStartEpoch);
            currentTask.setElapsedTime(Duration.ofSeconds(totalSecs));

            // resolve project ID from the selected project name and company
            String companyName = (String) cmbCompany.getSelectedItem();
            String projectName = (String) cmbProject.getSelectedItem();
            int companyID = Company.getCompanyID(companyName != null ? companyName : "");
            int projectID = Project.getProjectID(projectName != null ? projectName : "", companyID);

            // write completed session to database
            Task.insertTask(currentTask, projectID, txtTask.getText().trim());
            // recalculate the project's total hours from all its tasks
            Project.updateTotalTime(projectID);

            // reset all state
            accumulatedSeconds = 0;
            sessionStartEpoch  = 0;
            breakSeconds       = 0;
            onBreak            = false;
            breakEndPlayed     = false;
            reminderShownThisSession = false;
            lblElapsed.setText("00:00:00");
            lblBreakElapsed.setVisible(false);
            btnBreak.setText("Break");

            // show the company, project, and task inputs again for the next session
            cmbCompany.setVisible(true);
            cmbProject.setVisible(true);
            txtTask.setVisible(true);
            contentPane.revalidate();
            contentPane.repaint();
            pack();
            // re-anchor so the bottom-right corner stays pinned to the screen
            positionBottomRight();

            // update button states
            btnStart.setEnabled(true);
            btnStop.setEnabled(false);
            btnStop.setVisible(true);
            btnBreak.setEnabled(false);
        });

        // break button pauses work timer and starts break countdown
        btnBreak.addActionListener(e -> {
            if (!onBreak) {
                // bank elapsed work time before pausing
                accumulatedSeconds += (System.currentTimeMillis() / 1000) - sessionStartEpoch;
                tickTimer.stop();
                // reset and start break countdown
                breakSeconds   = 0;
                breakEndPlayed = false;
                breakTimer.start();
                lblBreakElapsed.setVisible(true);
                btnBreak.setText("End Break");
                // hide stop during break so only End Break is shown
                btnStop.setVisible(false);
                contentPane.revalidate();
                contentPane.repaint();
                pack();
                // re-anchor so the bottom-right corner stays pinned to the screen
                positionBottomRight();
                onBreak = true;
            } else {
                // end the break and resume work
                breakTimer.stop();
                breakSeconds = 0;
                lblBreakElapsed.setVisible(false);
                // set new session start anchor and resume work timer
                sessionStartEpoch = System.currentTimeMillis() / 1000;
                // re-arm the break reminder so this fresh work stretch gets its own
                reminderShownThisSession = false;
                tickTimer.start();
                btnBreak.setText("Break");
                // restore stop button now that work has resumed
                btnStop.setVisible(true);
                contentPane.revalidate();
                contentPane.repaint();
                pack();
                // re-anchor so the bottom-right corner stays pinned to the screen
                positionBottomRight();
                onBreak = false;
            }
        });

        // log button - opens the log window and loads all tasks
        btnLog.addActionListener(e -> {
            if (logWindow == null) {
                logWindow = new LogWindow();
            }
            // refresh table with all tasks from DB
            logWindow.setRows(Task.getAllTasks());
            logWindow.setVisible(true);
            logWindow.toFront();
        });

        // new entry button - opens window to create company or project
        btnNewEntry.addActionListener(e -> {
            if (newEntryWindow == null) {
                newEntryWindow = new NewEntryWindow(this);
            }
            newEntryWindow.setVisible(true);
        });

        // settings button - opens settings dialog
        btnSettings.addActionListener(e -> {
            if (settingsWindow == null) {
                settingsWindow = new SettingsWindow(this);
            }
            settingsWindow.setVisible(true);
        });

        // minimize button - collapses to taskbar
        btnMin.addActionListener(e -> setState(Frame.ICONIFIED));

        // close button - close DB connection and exit
        btnClose.addActionListener(e -> {
            DatabaseConnection.closeConn();
            System.exit(0);
        });
    }

    // -----------------------------------------------------------------
    //  Helpers
    // -----------------------------------------------------------------

    // method to load companies from DB into the company combo
    void loadCompanies() {
        List<Company> companies = Company.getAllCompanies();
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        // keep "Company" as the first visible default item
        model.addElement("Company");
        for (Company c : companies) {
            model.addElement(c.getCompanyName());
        }
        cmbCompany.setModel(model);
        // select the placeholder so it shows by default
        cmbCompany.setSelectedIndex(0);
        // reset project combo to its placeholder too
        cmbProject.setModel(new DefaultComboBoxModel<>(new String[]{ "Project" }));
    }

    // method to load projects from DB into the project combo for a given company
    void loadProjects(int companyID) {
        List<Project> projects = Project.getAllProjectsByCompany(companyID);
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        // keep "Project" as the first visible default item
        model.addElement("Project");
        for (Project p : projects) {
            model.addElement(p.getProjectName());
        }
        cmbProject.setModel(model);
        // select the placeholder so it shows by default
        cmbProject.setSelectedIndex(0);
    }

    // method to format seconds into HH:MM:SS string
    String formatElapsed(long secs) {
        return String.format("%02d:%02d:%02d",
                secs / 3600, (secs % 3600) / 60, secs % 60);
    }

    // -----------------------------------------------------------------
    //  Styling helpers
    // -----------------------------------------------------------------
    private JButton styledButton(String text) {
        JButton b = new JButton(text);
        b.setFont(UI_FONT);
        b.setBackground(new Color(40, 40, 40));
        b.setForeground(FG);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(new Color(70, 70, 70)));
        b.setMargin(new Insets(2, 8, 2, 8));
        return b;
    }

    private JComboBox<String> styledCombo(String[] items, int preferredWidth) {
        JComboBox<String> c = new JComboBox<>(items);
        // fix the width so the bar stays readable regardless of content length
        c.setPreferredSize(new Dimension(preferredWidth, 24));
        c.setFont(UI_FONT);
        c.setBackground(new Color(30, 30, 30));
        c.setForeground(FG);
        c.setFocusable(false);
        c.setBorder(BorderFactory.createLineBorder(new Color(70, 70, 70)));

        final Color selBg  = new Color(80, 80, 80);
        final Color cellBg = new Color(30, 30, 30);
        c.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                lbl.setBackground(isSelected ? selBg : cellBg);
                lbl.setForeground(FG);
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
                return lbl;
            }
        });

        // repaint the internal arrow button to grey instead of system blue
        for (Component child : c.getComponents()) {
            if (child instanceof AbstractButton) {
                AbstractButton arrow = (AbstractButton) child;
                arrow.setBackground(new Color(50, 50, 50));
                arrow.setBorder(BorderFactory.createEmptyBorder());
                arrow.setFocusable(false);
            }
        }
        return c;
    }

    private void positionBottomRight() {
        // getMaximumWindowBounds excludes the taskbar, so its bottom edge is the top of the taskbar
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        // flush against the right edge and the top of the taskbar (no margins)
        setLocation(
                screen.x + screen.width  - getWidth(),
                screen.y + screen.height - getHeight());
    }

    private void attachDragListeners() {
        contentPane.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                dragOrigin = e.getPoint();
            }
        });
        contentPane.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (dragOrigin == null) return;
                Point p = e.getLocationOnScreen();
                setLocation(p.x - dragOrigin.x, p.y - dragOrigin.y);
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
                new track_yo_time_GUI().setVisible(true));
    }
}
