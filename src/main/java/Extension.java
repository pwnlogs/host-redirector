import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.Registration;
import burp.api.montoya.core.ToolType;
import burp.api.montoya.logging.Logging;


import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ItemEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class Extension implements BurpExtension {

    public static String name = "Host Redirector";
    public static Logging logging;

    public boolean isActive = false;
    public List<String> srcHosts = new ArrayList<>();
    public List<String> dstOrigin = new ArrayList<>();
    public List<Pattern> srcPath = new ArrayList<>();
    public int tableSize; // we prefill the table size to improve performance while matching
    public Map<ToolType, Boolean> isToolTypeEnabled = new HashMap<>() {{
        put(ToolType.PROXY, true);
        put(ToolType.INTRUDER, true);
        put(ToolType.REPEATER, true);
        put(ToolType.SCANNER, true);
    }};
    public boolean updateHostHeader = false;
    public boolean logRedirectsToOutput = false;

    private JPanel mainPanel;
    private JTable table;
    private DefaultTableModel tableModel;
    private JCheckBox activateCheckBox;
    private SourceToolCheckBox proxyCheckBox;
    private SourceToolCheckBox intruderCheckBox;
    private SourceToolCheckBox repeaterCheckBox;
    private SourceToolCheckBox scannerCheckBox;
    private JCheckBox updateHeader;
    private JCheckBox logRedirects;
    private JButton addButton;
    private JButton deleteButton;
    private JTextArea msgText;

    private RedirectHandler redirectHandler;

    @Override
    public void initialize(MontoyaApi montoyaApi) {
        montoyaApi.extension().setName(name);
        Extension.logging = montoyaApi.logging();
        registerHandlers();
        Registration registration = montoyaApi.http().registerHttpHandler(redirectHandler);
        initializeTab();
        montoyaApi.userInterface().registerSuiteTab("Redirect Hosts", mainPanel);
    }

    private void registerHandlers() {
        redirectHandler = new RedirectHandler(this);
    }

    private void initializeTab() {
        mainPanel = new JPanel(new BorderLayout());

        // table
        String[] columns = {"Source Host / IP", "Target Origin (http[s]://host[:port]/)", "Source Path (regex)"};
        Object[][] sampleData = {
                {"prod.app.com", "https://dev.app.com:8443/", ""}
        };

        tableModel = new DefaultTableModel(sampleData, columns);
        table = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(table);
        table.setFillsViewportHeight(true);
        scrollPane.setBorder(new EmptyBorder(5, 5, 5, 5));
        mainPanel.add(scrollPane, BorderLayout.WEST);

        // buttons
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBorder(new EmptyBorder(5, 5, 5, 5));
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));
        // add button
        addButton = new JButton("Add");
        addButton.addActionListener((ActionEvent e) -> {
            tableModel.addRow(new Object[]{"source", "destination"});
        });
        // delete button
        deleteButton = new JButton("Delete");
        deleteButton.addActionListener((ActionEvent e) -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow != -1) {
                tableModel.removeRow(selectedRow);
            } else {
                JOptionPane.showMessageDialog(mainPanel, "Select a row to delete");
            }
        });
        // Add buttons to panel with spacing
        buttonPanel.add(addButton);
        buttonPanel.add(Box.createVerticalStrut(10));
        buttonPanel.add(deleteButton);

        // checklist
        JPanel checkboxPanel = new JPanel();
        checkboxPanel.setLayout(new BoxLayout(checkboxPanel, BoxLayout.Y_AXIS));
        checkboxPanel.setBorder(new EmptyBorder(5, 20, 5, 5));
        JLabel checklistLabel = new JLabel("Enable for:");
        checklistLabel.setFont(checklistLabel.getFont().deriveFont(Font.BOLD));
        checklistLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        activateCheckBox = new JCheckBox("Activate Extension", false);
        activateCheckBox.addItemListener(e -> activate(e.getStateChange() == ItemEvent.SELECTED));
        proxyCheckBox = new SourceToolCheckBox("Proxy", ToolType.PROXY, this);
        intruderCheckBox = new SourceToolCheckBox("Intruder", ToolType.INTRUDER, this);
        repeaterCheckBox = new SourceToolCheckBox("Repeater", ToolType.REPEATER, this);
        scannerCheckBox = new SourceToolCheckBox("Scanner", ToolType.SCANNER, this);
        updateHeader = new JCheckBox("Update HTTP 'Host' header?");
        updateHeader.addItemListener(e -> updateHeaderStatusUpdate(e.getStateChange() == ItemEvent.SELECTED));
        JLabel updateHostHeaderHint1 = new JLabel("Replace the original host with the destination host,");
        JLabel updateHostHeaderHint2 = new JLabel("preserving injected payloads in the Host header.");
        logRedirects = new JCheckBox("Log redirects to the extension's output tab.");
        logRedirects.addItemListener(e -> logRedirectsStatusUpdate(e.getStateChange() == ItemEvent.SELECTED));
        JLabel logRedirectsHint = new JLabel("(For debugging; logging may reduce performance.)");

        checkboxPanel.add(activateCheckBox);
        checkboxPanel.add(Box.createVerticalStrut(50));
        checkboxPanel.add(checklistLabel);
        checkboxPanel.add(Box.createVerticalStrut(10));
        checkboxPanel.add(proxyCheckBox);
        checkboxPanel.add(Box.createVerticalStrut(5));
        checkboxPanel.add(intruderCheckBox);
        checkboxPanel.add(Box.createVerticalStrut(5));
        checkboxPanel.add(repeaterCheckBox);
        checkboxPanel.add(Box.createVerticalStrut(5));
        checkboxPanel.add(scannerCheckBox);
        checkboxPanel.add(Box.createVerticalStrut(50));
        checkboxPanel.add(updateHeader);
        checkboxPanel.add(Box.createVerticalStrut(2));
        checkboxPanel.add(updateHostHeaderHint1);
        checkboxPanel.add(updateHostHeaderHint2);
        checkboxPanel.add(Box.createVerticalStrut(10));
        checkboxPanel.add(logRedirects);
        checkboxPanel.add(Box.createVerticalStrut(2));
        checkboxPanel.add(logRedirectsHint);

        // assembling the tab
        // -------------------
        // Right-side container (buttons + checklist)
        // -------------------
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.X_AXIS));
        rightPanel.setBorder(new EmptyBorder(5, 5, 5, 5));

        JSeparator verticalSeparator = new JSeparator(JSeparator.VERTICAL);

        buttonPanel.setAlignmentY(Component.TOP_ALIGNMENT);
        checkboxPanel.setAlignmentY(Component.TOP_ALIGNMENT);

        rightPanel.add(buttonPanel);
        rightPanel.add(Box.createHorizontalStrut(10));
        rightPanel.add(verticalSeparator);
        rightPanel.add(Box.createHorizontalStrut(10));
        rightPanel.add(checkboxPanel);

        // ---- Multiline text area ----
        msgText = new JTextArea(10, 20);
        msgText.setLineWrap(true);
        msgText.setWrapStyleWord(true);
        msgText.setEditable(false);
        msgText.setText("Extension not activated");

        JScrollPane msgScrollPane = new JScrollPane(msgText);
        msgScrollPane.setBorder(new EmptyBorder(5, 5, 5, 5));

        JPanel hintText = UiUtils.getHintText();
        hintText.setBorder(new EmptyBorder(5, 5, 5, 5));

        // ---- Right wrapper (vertical layout) ----
        JPanel rightWrapper = new JPanel();
        UiUtils.addLeftAlignVertical(rightWrapper, rightPanel, msgScrollPane, hintText);

        JPanel container = new JPanel(new BorderLayout());
        container.setBorder(new EmptyBorder(5, 5, 5, 5));
        container.add(scrollPane, BorderLayout.CENTER); // table left
        container.add(rightWrapper, BorderLayout.EAST);   // buttons right
        mainPanel.add(container, BorderLayout.CENTER);

    }

    public void activate(boolean state) {
        if (state && table.isEditing() && !table.getCellEditor().stopCellEditing()) {
            this.activateCheckBox.setSelected(false);
            return;
        }
        if (state && syncHostLists() && setEditableTable(false)) {
            this.isActive = true;
            this.tableSize = this.srcHosts.size();
            logging.logToOutput("Extension activated with " + tableSize + " rule(s):");
            for (int i = 0; i < tableSize; i++) {
                Pattern path = srcPath.get(i);
                logging.logToOutput("Rule " + (i + 1) + ": source host=" + srcHosts.get(i)
                        + ", target origin=" + dstOrigin.get(i)
                        + ", source path=" + (path == null ? "<empty; matches any path>" : path.pattern()));
            }
            setMsgText("Extension Active.\nDeactivate the extension to update the table.");
            return;
        }
        this.isActive = false;
        this.activateCheckBox.setSelected(false);
        setEditableTable(true);
        setMsgText("Extension not activated");;
    }

    private boolean syncHostLists() {
        this.srcHosts.clear();
        this.dstOrigin.clear();
        this.srcPath.clear();

        int rowCount = tableModel.getRowCount();
        for (int i = 0; i < rowCount; i++) {
            // source host
            Object value = tableModel.getValueAt(i, 0);
            if (value == null) {
                UiUtils.showError("Source Host of row " + i + " is empty.");
                return false;
            }
            String vString = value.toString();
            if (Utils.isNotValidDomainNorIP(vString)) {
                UiUtils.showError("Source Host of row " + i + " is not valid.");
                return false;
            }
            srcHosts.add(vString);

            // destination host
            value = tableModel.getValueAt(i, 1);
            if (value == null) {
                UiUtils.showError("Target Host of row " + i + " is empty.");
                return false;
            }
            vString = value.toString();
            if (!Utils.isValidOrigin(vString)) {
                UiUtils.showError("Target Host of row " + i + " is not valid.");
                return false;
            }
            dstOrigin.add(vString);

            // source path
            value = tableModel.getValueAt(i, 2);
            Pattern pathPattern = null;
            if (value != null) {
                vString = value.toString();
                if (!"".equals(vString)) {
                    pathPattern = Utils.getRegex(vString);
                    if (pathPattern == null) {
                        UiUtils.showError("\"" + vString + "\" is not a valid regex pattern.\nPath should either be empty or a valid regex.");
                        return false;
                    }
                }
            }
            srcPath.add(pathPattern);
        }
        return true;
    }

    private boolean setEditableTable(boolean isEditable) {
        table.setEnabled(isEditable);
        addButton.setEnabled(isEditable);
        deleteButton.setEnabled(isEditable);
        return true;
    }

    private void setMsgText(String text) {
        msgText.setText(text);
    }

    private void appendInfoText(String text) {
        msgText.append("\n" + text);
    }

    private void updateHeaderStatusUpdate(boolean isEnabled) {
        this.updateHostHeader = isEnabled;
    }

    private void logRedirectsStatusUpdate(boolean isEnabled) {
        this.logRedirectsToOutput = isEnabled;
    }

}
