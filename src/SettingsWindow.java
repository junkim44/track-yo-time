import javax.swing.*;
import java.awt.*;

public class SettingsWindow extends JDialog {

    JSpinner spnWorkMinutes;
    JSpinner spnBreakMinutes;
    JButton  btnSave;
    JButton  btnCancel;

    private final track_yo_time_GUI owner;

    public SettingsWindow(track_yo_time_GUI owner) {
        super(owner, "Settings", true);   // modal
        this.owner = owner;

        setSize(300, 170);
        setLocationRelativeTo(owner);
        setResizable(false);

        buildUI();
        initListeners();
    }

    private void buildUI() {
        // dark window background
        getContentPane().setBackground(UITheme.BG);

        JPanel form = new JPanel(new GridBagLayout());
        UITheme.stylePanel(form);
        form.setBorder(UITheme.padding(16, 16, 8, 16));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 4);
        c.anchor = GridBagConstraints.WEST;

        // spinners default to the values currently held by the dock
        spnWorkMinutes  = new JSpinner(new SpinnerNumberModel(
                (int) owner.workSessionMinutes, 1, 480, 1));
        spnBreakMinutes = new JSpinner(new SpinnerNumberModel(
                (int) owner.breakMinutes, 1, 120, 1));
        UITheme.styleSpinner(spnWorkMinutes);
        UITheme.styleSpinner(spnBreakMinutes);

        // work session label + spinner
        JLabel lblWork = new JLabel("Work session (minutes)");
        UITheme.styleLabel(lblWork);
        c.gridx = 0; c.gridy = 0;
        form.add(lblWork, c);
        c.gridx = 1;
        form.add(spnWorkMinutes, c);

        // break length label + spinner
        JLabel lblBreak = new JLabel("Break length (minutes)");
        UITheme.styleLabel(lblBreak);
        c.gridx = 0; c.gridy = 1;
        form.add(lblBreak, c);
        c.gridx = 1;
        form.add(spnBreakMinutes, c);

        btnSave   = new JButton("Save");
        btnCancel = new JButton("Cancel");
        UITheme.styleButton(btnSave);
        UITheme.styleButton(btnCancel);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        UITheme.stylePanel(buttons);
        buttons.add(btnCancel);
        buttons.add(btnSave);

        setLayout(new BorderLayout());
        add(form,    BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void initListeners() {
        btnSave.addActionListener(e -> {
            owner.workSessionMinutes = (int) spnWorkMinutes.getValue();
            owner.breakMinutes       = (int) spnBreakMinutes.getValue();
            dispose();
        });
        btnCancel.addActionListener(e -> dispose());
    }
}
