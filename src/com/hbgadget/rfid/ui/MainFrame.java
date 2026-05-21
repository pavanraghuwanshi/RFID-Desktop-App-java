package com.hbgadget.rfid.ui;

import com.hbgadget.rfid.model.TagRecord;
import com.hbgadget.rfid.service.ReaderProfileStore;
import com.hbgadget.rfid.service.RfidReaderService;
import com.hbgadget.rfid.util.HexUtils;
import com.solid.Gen2;
import com.solid.Gpio_Info;
import com.solid.SReader;
import com.solid.TagData;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class MainFrame extends JFrame {
    private final RfidReaderService readerService = new RfidReaderService();
    private final ReaderProfileStore profileStore = new ReaderProfileStore();
    private final Map<String, TagRecord> tagRecords = new HashMap<>();
    private final Map<String, Integer> rowByEpc = new HashMap<>();

    private DefaultTableModel tableModel;
    private JTable tagTable;
    private JLabel statusLabel;
    private JLabel connectionStateLabel;
    private JLabel uniqueCountLabel;
    private JLabel totalReadsLabel;
    private JLabel currentReaderLabel;
    private JTextArea diagnosticsArea;

    private JComboBox<String> profileCombo;
    private JTextField profileNameField;
    private JTextField addressField;
    private JTextField intervalField;
    private JSlider powerSlider;
    private JLabel powerLabel;
    private JComboBox<String> rangePresetCombo;
    private JCheckBox antenna1Check;
    private JCheckBox antenna2Check;
    private JCheckBox antenna3Check;
    private JCheckBox antenna4Check;

    private JComboBox<Gen2.Bank> readBankCombo;
    private JTextField readAddressField;
    private JTextField readWordsField;
    private JComboBox<Gen2.Bank> writeBankCombo;
    private JTextField writeAddressField;
    private JTextField writeDataField;
    private JTextField passwordField;
    private JTextField newEpcField;

    private JComboBox<SReader.Region> regionCombo;
    private JTextField scanTimeField;
    private JTextField retryTimesField;
    private JTextField writePowerField;
    private JTextField writePowerAntennaField;
    private JTextField p1Field;
    private JTextField p2Field;
    private JTextField p3Field;
    private JTextField p4Field;
    private JTextField buzzerField;
    private JTextField rateField;
    private JTextField tagLengthField;
    private JTextField heartbeatField;
    private JCheckBox drmCheck;

    private JTextField gpoIdField;
    private JTextField gpoHighField;
    private JTextField gpoSecondsField;
    private JTextArea gpioArea;

    private JTextField readerIpField;
    private JTextField readerMaskField;
    private JTextField readerGatewayField;
    private JComboBox<Gen2.LockBank> lockBankCombo;
    private JTextField lockActionField;
    private JTextField eraseAddressField;
    private JTextField eraseWordsField;

    private int totalReads;
    private volatile boolean continuousReading;
    private Thread continuousThread;

    public MainFrame() {
        setTitle("RFID Inventory Reader");
        setWindowIcon();
        setSize(1320, 760);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        buildTable();
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildControlTabs(), buildMainArea());
        splitPane.setDividerLocation(430);
        add(buildSummaryBar(), BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        statusLabel = new JLabel("Ready");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        add(statusLabel, BorderLayout.SOUTH);

        loadProfiles();
        updateSummary(false);
    }

    private JPanel buildSummaryBar() {
        connectionStateLabel = summaryLabel("Disconnected", new Color(150, 35, 35));
        uniqueCountLabel = summaryLabel("Unique tags: 0", new Color(30, 75, 120));
        totalReadsLabel = summaryLabel("Total reads: 0", new Color(30, 75, 120));
        currentReaderLabel = summaryLabel("Reader: not connected", new Color(80, 80, 80));

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));
        panel.add(connectionStateLabel);
        panel.add(uniqueCountLabel);
        panel.add(totalReadsLabel);
        panel.add(currentReaderLabel);
        return panel;
    }

    private JLabel summaryLabel(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setOpaque(true);
        label.setForeground(Color.WHITE);
        label.setBackground(color);
        label.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        return label;
    }

    private void setWindowIcon() {
        java.net.URL iconUrl = getClass().getResource("/assets/app-logo.png");
        if (iconUrl != null) {
            setIconImage(new ImageIcon(iconUrl).getImage());
        }
    }

    private Component buildControlTabs() {
        javax.swing.JTabbedPane tabs = new javax.swing.JTabbedPane();
        tabs.addTab("Reader", scroll(buildReaderTab()));
        tabs.addTab("Read", scroll(buildReadTab()));
        tabs.addTab("Range", scroll(buildRangeTab()));
        tabs.addTab("Memory", scroll(buildMemoryTab()));
        tabs.addTab("Settings", scroll(buildSettingsTab()));
        tabs.addTab("GPIO", scroll(buildGpioTab()));
        tabs.addTab("Advanced", scroll(buildAdvancedTab()));
        tabs.setPreferredSize(new Dimension(430, 0));
        return tabs;
    }

    private Component buildMainArea() {
        diagnosticsArea = new JTextArea(8, 20);
        diagnosticsArea.setEditable(false);
        diagnosticsArea.setFont(new Font("Consolas", Font.PLAIN, 12));

        javax.swing.JTabbedPane tabs = new javax.swing.JTabbedPane();
        tabs.addTab("Tags", new JScrollPane(tagTable));
        tabs.addTab("Reader Info", new JScrollPane(diagnosticsArea));
        return tabs;
    }

    private void buildTable() {
        tableModel = new DefaultTableModel(
            new Object[] {"No.", "EPC", "Count", "Antenna", "RSSI", "Last Seen", "Memory Status", "Memory Data"},
            0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tagTable = new JTable(tableModel);
        tagTable.setRowHeight(28);
        tagTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tagTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        tagTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tagTable.setAutoCreateRowSorter(true);
        tagTable.getColumnModel().getColumn(0).setPreferredWidth(55);
        tagTable.getColumnModel().getColumn(1).setPreferredWidth(420);
        tagTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        tagTable.getColumnModel().getColumn(4).setPreferredWidth(80);
        tagTable.getColumnModel().getColumn(5).setPreferredWidth(170);
        tagTable.getColumnModel().getColumn(6).setPreferredWidth(130);
        tagTable.getColumnModel().getColumn(7).setPreferredWidth(220);

        // Count is kept in the model for reports/debugging, but hidden from the normal UI.
        TableColumn countColumn = tagTable.getColumnModel().getColumn(2);
        countColumn.setMinWidth(0);
        countColumn.setMaxWidth(0);
        countColumn.setPreferredWidth(0);
    }

    private JPanel buildReaderTab() {
        profileCombo = new JComboBox<>();
        profileNameField = new JTextField(18);
        addressField = new JTextField("tcp://", 22);
        JButton saveProfile = new JButton("Save Reader");
        JButton deleteProfile = new JButton("Delete Reader");
        JButton connect = new JButton("Connect");
        JButton disconnect = new JButton("Disconnect");
        JButton refreshInfo = new JButton("Refresh Reader Info");

        saveProfile.addActionListener(e -> saveProfile());
        deleteProfile.addActionListener(e -> deleteProfile());
        profileCombo.addActionListener(e -> loadSelectedProfile());
        connect.addActionListener(e -> connectReader());
        disconnect.addActionListener(e -> disconnectReader());
        refreshInfo.addActionListener(e -> refreshDiagnostics());

        JPanel panel = vertical();
        panel.add(section("Saved Readers",
            row(new JLabel("Saved:"), profileCombo),
            row(new JLabel("Name:"), profileNameField),
            row(saveProfile, deleteProfile)
        ));
        panel.add(section("Connection",
            row(new JLabel("IP or COM port:"), addressField),
            row(connect, disconnect),
            row(refreshInfo)
        ));
        panel.add(note("Examples: 192.168.1.136, tcp://192.168.1.136, COM4, sld:///COM4"));
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildReadTab() {
        intervalField = new JTextField("1000", 6);
        JButton readOnce = new JButton("Read Once");
        JButton start = new JButton("Start Continuous");
        JButton stop = new JButton("Stop");
        JButton clear = new JButton("Clear Table");
        JButton readSingle = new JButton("Read One EPC");

        readOnce.addActionListener(e -> readOnce());
        start.addActionListener(e -> startContinuousReading());
        stop.addActionListener(e -> stopContinuousReading());
        clear.addActionListener(e -> clearTable());
        readSingle.addActionListener(e -> readSingleEpc());

        JPanel panel = vertical();
        panel.add(section("Inventory Scan",
            row(new JLabel("Repeat every ms:"), intervalField),
            row(readOnce, start),
            row(stop, clear),
            row(readSingle)
        ));
        panel.add(note("Use Read Once for quick checks. Use continuous scan for inventory counting."));
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildRangeTab() {
        powerSlider = new JSlider(0, 33, 20);
        powerSlider.setPaintTicks(true);
        powerSlider.setMajorTickSpacing(10);
        powerLabel = new JLabel("20 - Medium");
        rangePresetCombo = new JComboBox<>(new String[] {"Very Short", "Short", "Medium", "Long", "Maximum"});
        rangePresetCombo.setSelectedItem("Medium");
        JButton applyRange = new JButton("Apply Range");
        antenna1Check = new JCheckBox("Antenna 1", true);
        antenna2Check = new JCheckBox("Antenna 2");
        antenna3Check = new JCheckBox("Antenna 3");
        antenna4Check = new JCheckBox("Antenna 4");
        JButton applyAntennas = new JButton("Apply Antennas");
        JButton detectAntennas = new JButton("Detect Antennas");
        JButton returnLoss = new JButton("Check Return Loss");

        rangePresetCombo.addActionListener(e -> applyRangePreset());
        powerSlider.addChangeListener(e -> updatePowerLabel());
        applyRange.addActionListener(e -> applyPower());
        applyAntennas.addActionListener(e -> applyAntennas());
        detectAntennas.addActionListener(e -> detectAntennas());
        returnLoss.addActionListener(e -> checkReturnLoss());

        JPanel panel = vertical();
        panel.add(section("Reading Range",
            row(new JLabel("Preset:"), rangePresetCombo),
            row(new JLabel("Power:"), powerLabel),
            row(powerSlider),
            row(applyRange)
        ));
        panel.add(section("Antennas",
            row(antenna1Check, antenna2Check),
            row(antenna3Check, antenna4Check),
            row(applyAntennas, detectAntennas),
            row(returnLoss)
        ));
        panel.add(note("Lower range helps isolate one item. Higher range scans more area."));
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildMemoryTab() {
        readBankCombo = new JComboBox<>(Gen2.Bank.values());
        readBankCombo.setSelectedItem(Gen2.Bank.USER);
        readAddressField = new JTextField("0", 5);
        readWordsField = new JTextField("1", 5);
        writeBankCombo = new JComboBox<>(new Gen2.Bank[] {Gen2.Bank.USER, Gen2.Bank.EPC});
        writeAddressField = new JTextField("0", 5);
        writeDataField = new JTextField(24);
        passwordField = new JTextField("0", 10);
        newEpcField = new JTextField(24);
        JButton readMemory = new JButton("Read Selected Tag Memory");
        JButton writeMemory = new JButton("Write Selected Tag Memory");
        JButton writeEpc = new JButton("Write EPC");

        readMemory.addActionListener(e -> readSelectedMemory());
        writeMemory.addActionListener(e -> writeSelectedMemory());
        writeEpc.addActionListener(e -> writeEpc());

        JPanel panel = vertical();
        panel.add(section("Read Memory",
            row(new JLabel("Bank:"), readBankCombo),
            row(new JLabel("Start address:"), readAddressField),
            row(new JLabel("Words:"), readWordsField),
            row(readMemory)
        ));
        panel.add(section("Write Memory",
            row(new JLabel("Bank:"), writeBankCombo),
            row(new JLabel("Start address:"), writeAddressField),
            row(new JLabel("Data hex:"), writeDataField),
            row(new JLabel("Password:"), passwordField),
            row(writeMemory)
        ));
        panel.add(section("Write EPC",
            row(new JLabel("New EPC hex:"), newEpcField),
            row(writeEpc)
        ));
        panel.add(note("Write USER first when possible. Writing EPC changes the tag ID."));
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildSettingsTab() {
        regionCombo = new JComboBox<>(SReader.Region.values());
        scanTimeField = new JTextField("20", 6);
        retryTimesField = new JTextField("3", 6);
        writePowerField = new JTextField("20", 6);
        writePowerAntennaField = new JTextField("1", 6);
        p1Field = new JTextField("20", 4);
        p2Field = new JTextField("20", 4);
        p3Field = new JTextField("20", 4);
        p4Field = new JTextField("20", 4);
        buzzerField = new JTextField("1", 5);
        rateField = new JTextField("57600", 8);
        tagLengthField = new JTextField("0", 5);
        heartbeatField = new JTextField("0", 5);
        drmCheck = new JCheckBox("Enable DRM");
        JButton applyBasic = new JButton("Apply Basic Settings");
        JButton applyPerPort = new JButton("Apply Per-Port Power");
        JButton getPerPort = new JButton("Get Per-Port Power");
        JButton applyOther = new JButton("Apply Other Settings");

        applyBasic.addActionListener(e -> applyBasicSettings());
        applyPerPort.addActionListener(e -> applyPerPortPower());
        getPerPort.addActionListener(e -> getPerPortPower());
        applyOther.addActionListener(e -> applyOtherSettings());

        JPanel panel = vertical();
        panel.add(section("Basic Reader Settings",
            row(new JLabel("Region:"), regionCombo),
            row(new JLabel("Scan time:"), scanTimeField),
            row(new JLabel("Retry times:"), retryTimesField),
            row(new JLabel("Write power:"), writePowerField, new JLabel("Antenna:"), writePowerAntennaField),
            row(applyBasic)
        ));
        panel.add(section("Per-Port Read Power",
            row(new JLabel("P1:"), p1Field, new JLabel("P2:"), p2Field),
            row(new JLabel("P3:"), p3Field, new JLabel("P4:"), p4Field),
            row(applyPerPort, getPerPort)
        ));
        panel.add(section("Other Settings",
            row(new JLabel("Buzzer:"), buzzerField),
            row(new JLabel("Serial rate:"), rateField),
            row(new JLabel("Tag length:"), tagLengthField),
            row(new JLabel("Heartbeat:"), heartbeatField),
            row(drmCheck),
            row(applyOther)
        ));
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildGpioTab() {
        gpoIdField = new JTextField("1", 4);
        gpoHighField = new JTextField("1", 4);
        gpoSecondsField = new JTextField("3", 4);
        gpioArea = new JTextArea(8, 24);
        gpioArea.setEditable(false);
        JButton setGpo = new JButton("Set Output");
        JButton startGpi = new JButton("Start Input Monitor");
        JButton stopGpi = new JButton("Stop Input Monitor");

        setGpo.addActionListener(e -> setGpo());
        startGpi.addActionListener(e -> startGpiMonitor());
        stopGpi.addActionListener(e -> stopGpiMonitor());

        JPanel panel = vertical();
        panel.add(section("Output Control",
            row(new JLabel("Output ID:"), gpoIdField),
            row(new JLabel("High 1 / Low 0:"), gpoHighField),
            row(new JLabel("Seconds:"), gpoSecondsField),
            row(setGpo)
        ));
        panel.add(section("Input Monitor",
            row(startGpi, stopGpi),
            row(new JScrollPane(gpioArea))
        ));
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildAdvancedTab() {
        readerIpField = new JTextField(12);
        readerMaskField = new JTextField("255.255.255.0", 12);
        readerGatewayField = new JTextField(12);
        lockBankCombo = new JComboBox<>(Gen2.LockBank.values());
        lockActionField = new JTextField("0", 5);
        eraseAddressField = new JTextField("0", 5);
        eraseWordsField = new JTextField("1", 5);
        JButton setReaderIp = new JButton("Set Reader IP");
        JButton lockTag = new JButton("Lock Selected Tag");
        JButton eraseTag = new JButton("Erase Selected Memory");
        JButton killTag = new JButton("Kill Selected Tag");

        setReaderIp.addActionListener(e -> setReaderIp());
        lockTag.addActionListener(e -> lockSelectedTag());
        eraseTag.addActionListener(e -> eraseSelectedTag());
        killTag.addActionListener(e -> killSelectedTag());

        JPanel panel = vertical();
        panel.add(section("Network Address",
            row(new JLabel("IP:"), readerIpField),
            row(new JLabel("Mask:"), readerMaskField),
            row(new JLabel("Gateway:"), readerGatewayField),
            row(setReaderIp)
        ));
        panel.add(section("Danger Zone",
            row(new JLabel("Lock bank:"), lockBankCombo),
            row(new JLabel("Lock action:"), lockActionField),
            row(lockTag),
            row(new JLabel("Erase address:"), eraseAddressField),
            row(new JLabel("Erase words:"), eraseWordsField),
            row(eraseTag),
            row(killTag)
        ));
        panel.add(note("Lock, erase, and kill can permanently change tags. Use only when you are certain."));
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private void connectReader() {
        runAsync(() -> {
            String address = addressField.getText().trim();
            if (readerService.normalizeAddress(address).isEmpty()) {
                status("Enter reader IP or COM port");
                return;
            }
            readerService.connect(address);
            status("Connected");
            updateSummary(true);
            refreshDiagnostics();
        }, "Connection failed");
    }

    private void disconnectReader() {
        stopContinuousReading();
        readerService.disconnect();
        status("Disconnected");
        updateSummary(false);
    }

    private void readOnce() {
        runAsync(() -> {
            readerService.inventoryBurst(handler(), 10);
            status("Read completed. Unique tags: " + tagRecords.size() + " | Total reads: " + totalReads);
        }, "Read failed");
    }

    private void startContinuousReading() {
        if (continuousReading) {
            status("Continuous reading is already running");
            return;
        }
        int interval = intValue(intervalField, "Repeat interval");
        if (interval < 100) {
            status("Repeat interval must be at least 100 ms");
            return;
        }
        continuousReading = true;
        continuousThread = new Thread(() -> {
            status("Continuous reading started");
            while (continuousReading) {
                try {
                    readerService.inventoryBurst(handler(), 10);
                    Thread.sleep(interval);
                } catch (Exception e) {
                    status("Continuous read failed: " + e.getMessage());
                    continuousReading = false;
                }
            }
            status("Continuous reading stopped");
        }, "rfid-continuous-reader");
        continuousThread.start();
    }

    private void stopContinuousReading() {
        continuousReading = false;
        if (continuousThread != null) {
            continuousThread.interrupt();
            continuousThread = null;
        }
    }

    private RfidReaderService.TagHandler handler() {
        return new RfidReaderService.TagHandler() {
            @Override
            public void onTag(TagData tag) {
                SwingUtilities.invokeLater(() -> updateTag(tag));
            }

            @Override
            public void onError(Exception error) {
                status("Reader error: " + error.getMessage());
            }

            @Override
            public void onGpio(Gpio_Info gpio) {
                SwingUtilities.invokeLater(() -> gpioArea.append("Input " + gpio.getID() + " = " + gpio.getHigh() + "\n"));
            }
        };
    }

    private void updateTag(TagData tag) {
        String epc = tag.epcString();
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        totalReads++;
        if (!rowByEpc.containsKey(epc)) {
            TagRecord record = new TagRecord(epc, tag.getAnt(), tag.getRssi(), now);
            tagRecords.put(epc, record);
            int row = tableModel.getRowCount();
            rowByEpc.put(epc, row);
            tableModel.addRow(new Object[] {
                row + 1,
                record.getEpc(),
                record.getCount(),
                record.getAntenna(),
                record.getRssi(),
                record.getLastSeen(),
                record.getUserMemoryStatus(),
                record.getUserData()
            });
        } else {
            int row = rowByEpc.get(epc);
            TagRecord record = tagRecords.get(epc);
            record.seenAgain(tag.getAnt(), tag.getRssi(), now);
            tableModel.setValueAt(record.getCount(), row, 2);
            tableModel.setValueAt(record.getAntenna(), row, 3);
            tableModel.setValueAt(record.getRssi(), row, 4);
            tableModel.setValueAt(record.getLastSeen(), row, 5);
        }
        status("Unique tags: " + tagRecords.size() + " | Total reads: " + totalReads);
        updateSummary(readerService.isConnected());
    }

    private void readSelectedMemory() {
        String epc = selectedEpc();
        if (epc == null) {
            return;
        }
        Gen2.Bank bank = (Gen2.Bank) readBankCombo.getSelectedItem();
        int address = intValue(readAddressField, "Start address");
        int words = intValue(readWordsField, "Words");
        runAsync(() -> {
            final String[] data = {""};
            final boolean[] found = {false};
            readerService.readMemory(epc, bank, address, words, new RfidReaderService.TagHandler() {
                @Override
                public void onTag(TagData tag) {
                    if (epc.equals(tag.epcString())) {
                        found[0] = true;
                        data[0] = HexUtils.toHex(tag.getData());
                    }
                }

                @Override
                public void onError(Exception error) {
                    status("Memory read error: " + error.getMessage());
                }
            });
            setMemoryResult(epc, found[0] ? "Readable" : "Not detected", data[0]);
        }, "Memory read failed");
    }

    private void writeSelectedMemory() {
        String epc = selectedEpc();
        if (epc == null) {
            return;
        }
        Gen2.Bank bank = (Gen2.Bank) writeBankCombo.getSelectedItem();
        int address = intValue(writeAddressField, "Start address");
        int password = passwordValue();
        String data = writeDataField.getText().trim();
        runAsync(() -> {
            readerService.writeMemory(epc, bank, address, data, password);
            setMemoryResult(epc, "Written", data.toUpperCase());
        }, "Memory write failed");
    }

    private void writeEpc() {
        if (!confirm("Write EPC changes the tag identity. Continue?")) {
            return;
        }
        int password = passwordValue();
        String data = newEpcField.getText().trim();
        runAsync(() -> {
            readerService.writeEpc(data, password);
            status("EPC write completed");
        }, "EPC write failed");
    }

    private void applyPower() {
        runAsync(() -> {
            readerService.setPower(powerSlider.getValue());
            status("Reading range applied: " + powerSlider.getValue());
        }, "Failed to apply range");
    }

    private void applyAntennas() {
        int[] antennas = selectedAntennas();
        if (antennas.length == 0) {
            status("Select at least one antenna");
            return;
        }
        runAsync(() -> {
            readerService.setAntennas(antennas);
            status("Antennas applied");
        }, "Failed to apply antennas");
    }

    private void detectAntennas() {
        runAsync(() -> status("Detected antennas: " + readerService.detectAntennas()), "Antenna detection failed");
    }

    private void checkReturnLoss() {
        runAsync(() -> status("Return loss antenna 1: " + readerService.checkReturnLoss(1)), "Return loss check failed");
    }

    private void applyBasicSettings() {
        runAsync(() -> {
            readerService.setRegion((SReader.Region) regionCombo.getSelectedItem());
            readerService.setScanTime(intValue(scanTimeField, "Scan time"));
            readerService.setRetryTimes(intValue(retryTimesField, "Retry times"));
            readerService.setWritePower(intValue(writePowerField, "Write power"), intValue(writePowerAntennaField, "Write antenna"));
            status("Basic settings applied");
        }, "Failed to apply basic settings");
    }

    private void applyPerPortPower() {
        runAsync(() -> {
            readerService.setPortReadPower(intValue(p1Field, "P1"), intValue(p2Field, "P2"), intValue(p3Field, "P3"), intValue(p4Field, "P4"));
            status("Per-port read power applied");
        }, "Failed to apply per-port power");
    }

    private void getPerPortPower() {
        runAsync(() -> {
            int[] powers = readerService.getPortReadPower();
            p1Field.setText(String.valueOf(powers[0]));
            p2Field.setText(String.valueOf(powers[1]));
            p3Field.setText(String.valueOf(powers[2]));
            p4Field.setText(String.valueOf(powers[3]));
            status("Per-port power loaded");
        }, "Failed to load per-port power");
    }

    private void applyOtherSettings() {
        runAsync(() -> {
            readerService.setBuzzer(intValue(buzzerField, "Buzzer"));
            readerService.setRate(intValue(rateField, "Rate"));
            readerService.setTagLength(intValue(tagLengthField, "Tag length"));
            readerService.setHeartBeatTime(intValue(heartbeatField, "Heartbeat"));
            readerService.setDrm(drmCheck.isSelected());
            status("Other settings applied");
        }, "Failed to apply other settings");
    }

    private void setGpo() {
        runAsync(() -> {
            readerService.setGpo(intValue(gpoIdField, "Output ID"), intValue(gpoHighField, "Output value"), intValue(gpoSecondsField, "Seconds"));
            status("Output applied");
        }, "Failed to set output");
    }

    private void startGpiMonitor() {
        runAsync(() -> {
            readerService.startGpiMonitor(handler());
            status("Input monitor started");
        }, "Failed to start input monitor");
    }

    private void stopGpiMonitor() {
        runAsync(() -> {
            readerService.stopGpiMonitor();
            status("Input monitor stopped");
        }, "Failed to stop input monitor");
    }

    private void setReaderIp() {
        if (!confirm("Changing reader IP may disconnect this app. Continue?")) {
            return;
        }
        runAsync(() -> {
            readerService.setReaderIp(readerIpField.getText().trim(), readerMaskField.getText().trim(), readerGatewayField.getText().trim());
            status("Reader IP updated");
        }, "Failed to set reader IP");
    }

    private void lockSelectedTag() {
        String epc = selectedEpc();
        if (epc == null || !confirm("Locking can permanently restrict tag memory. Continue?")) {
            return;
        }
        runAsync(() -> {
            readerService.lockTag(epc, (Gen2.LockBank) lockBankCombo.getSelectedItem(), intValue(lockActionField, "Lock action"), passwordValue());
            setMemoryResult(epc, "Locked", "");
        }, "Lock failed");
    }

    private void eraseSelectedTag() {
        String epc = selectedEpc();
        if (epc == null || !confirm("Erasing memory can remove tag data. Continue?")) {
            return;
        }
        runAsync(() -> {
            readerService.blockErase(epc, (Gen2.Bank) writeBankCombo.getSelectedItem(), intValue(eraseAddressField, "Erase address"), intValue(eraseWordsField, "Erase words"), passwordValue());
            setMemoryResult(epc, "Erased", "");
        }, "Erase failed");
    }

    private void killSelectedTag() {
        String epc = selectedEpc();
        if (epc == null || !confirm("KILL permanently disables the tag. This cannot be undone. Continue?")) {
            return;
        }
        runAsync(() -> {
            readerService.killTag(epc, passwordValue());
            setMemoryResult(epc, "Killed", "");
        }, "Kill failed");
    }

    private void readSingleEpc() {
        runAsync(() -> {
            TagData tag = readerService.readSingleEpc();
            if (tag != null) {
                SwingUtilities.invokeLater(() -> updateTag(tag));
            }
        }, "Single EPC read failed");
    }

    private void refreshDiagnostics() {
        runAsync(() -> diagnosticsArea.setText(readerService.getDiagnostics()), "Failed to refresh reader info");
    }

    private void saveProfile() {
        try {
            String name = profileNameField.getText().trim();
            String address = readerService.normalizeAddress(addressField.getText().trim());
            if (name.isEmpty() || address.isEmpty()) {
                status("Enter reader name and address before saving");
                return;
            }
            profileStore.save(name, address);
            loadProfiles();
            profileCombo.setSelectedItem(name);
            status("Saved reader: " + name);
        } catch (Exception e) {
            status("Failed to save reader: " + e.getMessage());
        }
    }

    private void deleteProfile() {
        try {
            Object selected = profileCombo.getSelectedItem();
            if (selected == null) {
                status("Select a saved reader first");
                return;
            }
            profileStore.delete(selected.toString());
            loadProfiles();
            status("Deleted reader");
        } catch (Exception e) {
            status("Failed to delete reader: " + e.getMessage());
        }
    }

    private void loadProfiles() {
        profileStore.load();
        profileCombo.removeAllItems();
        for (String name : profileStore.names()) {
            profileCombo.addItem(name);
        }
        if (profileCombo.getItemCount() > 0) {
            profileCombo.setSelectedIndex(0);
            loadSelectedProfile();
        }
    }

    private void loadSelectedProfile() {
        Object selected = profileCombo.getSelectedItem();
        if (selected == null) {
            return;
        }
        String name = selected.toString();
        String address = profileStore.get(name);
        profileNameField.setText(name);
        addressField.setText(address == null ? "" : address);
    }

    private void clearTable() {
        tagRecords.clear();
        rowByEpc.clear();
        totalReads = 0;
        tableModel.setRowCount(0);
        status("Table cleared");
        updateSummary(readerService.isConnected());
    }

    private void updateSummary(boolean connected) {
        SwingUtilities.invokeLater(() -> {
            connectionStateLabel.setText(connected ? "Connected" : "Disconnected");
            connectionStateLabel.setBackground(connected ? new Color(35, 125, 70) : new Color(150, 35, 35));
            uniqueCountLabel.setText("Unique tags: " + tagRecords.size());
            totalReadsLabel.setText("Total reads: " + totalReads);
            String readerText = connected ? readerService.normalizeAddress(addressField.getText().trim()) : "not connected";
            currentReaderLabel.setText("Reader: " + readerText);
        });
    }

    private void setMemoryResult(String epc, String status, String data) {
        SwingUtilities.invokeLater(() -> {
            Integer row = rowByEpc.get(epc);
            if (row != null) {
                TagRecord record = tagRecords.get(epc);
                if (record != null) {
                    record.setUserMemoryStatus(status);
                    record.setUserData(data);
                }
                tableModel.setValueAt(status, row, 6);
                tableModel.setValueAt(data, row, 7);
            }
            status(status + " for selected tag");
        });
    }

    private String selectedEpc() {
        int viewRow = tagTable.getSelectedRow();
        if (viewRow < 0) {
            status("Select a tag row first");
            return null;
        }
        int modelRow = tagTable.convertRowIndexToModel(viewRow);
        return String.valueOf(tableModel.getValueAt(modelRow, 1));
    }

    private int[] selectedAntennas() {
        int count = 0;
        if (antenna1Check.isSelected()) count++;
        if (antenna2Check.isSelected()) count++;
        if (antenna3Check.isSelected()) count++;
        if (antenna4Check.isSelected()) count++;
        int[] antennas = new int[count];
        int index = 0;
        if (antenna1Check.isSelected()) antennas[index++] = 1;
        if (antenna2Check.isSelected()) antennas[index++] = 2;
        if (antenna3Check.isSelected()) antennas[index++] = 3;
        if (antenna4Check.isSelected()) antennas[index] = 4;
        return antennas;
    }

    private void applyRangePreset() {
        String preset = String.valueOf(rangePresetCombo.getSelectedItem());
        if ("Very Short".equals(preset)) powerSlider.setValue(5);
        else if ("Short".equals(preset)) powerSlider.setValue(12);
        else if ("Medium".equals(preset)) powerSlider.setValue(20);
        else if ("Long".equals(preset)) powerSlider.setValue(28);
        else if ("Maximum".equals(preset)) powerSlider.setValue(33);
    }

    private void updatePowerLabel() {
        int value = powerSlider.getValue();
        String label = value <= 7 ? "Very short" : value <= 15 ? "Short" : value <= 23 ? "Medium" : value <= 30 ? "Long" : "Maximum";
        powerLabel.setText(value + " - " + label);
    }

    private int intValue(JTextField field, String label) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a number");
        }
    }

    private int passwordValue() {
        String value = passwordField.getText().trim();
        if (value.isEmpty()) {
            return 0;
        }
        if (value.startsWith("0x") || value.startsWith("0X")) {
            return (int) Long.parseLong(value.substring(2), 16);
        }
        return Integer.parseInt(value);
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void runAsync(Task task, String failurePrefix) {
        new Thread(() -> {
            try {
                task.run();
            } catch (Exception e) {
                status(failurePrefix + ": " + e.getMessage());
            }
        }, "rfid-action").start();
    }

    private void status(String message) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(message));
    }

    private JScrollPane scroll(Component component) {
        JScrollPane pane = new JScrollPane(component);
        pane.setBorder(null);
        return pane;
    }

    private JPanel vertical() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        return panel;
    }

    private JPanel section(String title, Component... rows) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(title),
            BorderFactory.createEmptyBorder(6, 6, 6, 6)
        ));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component row : rows) {
            panel.add(row);
        }
        return panel;
    }

    private JPanel row(Component... components) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component component : components) {
            panel.add(component);
        }
        return panel;
    }

    private JPanel note(String text) {
        JLabel label = new JLabel("<html><body style='width:330px;color:#555'>" + text + "</body></html>");
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(label);
        return panel;
    }

    private interface Task {
        void run() throws Exception;
    }
}
