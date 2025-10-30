package opticalsim;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform; // Not directly used in PlotPanel, but kept for completeness

public class OpticalSimulationGUI extends JFrame {

    private JTextField gammaField, dField, lossField, bwField, spacingField,
            nchField, spanField, spanLossField, osnrThresholdField, penaltyField,
            nfField, totalPowerField, ramanILField,
            aEDFAField, bEDFAField, cEDFAField, dEDFAField,
            aRamanField, bRamanField, cRamanField, dRamanField;

    private JComboBox<String> platformDropdown, amplifierDropdown, plotMetricDropdown;
    private JTextArea outputArea;

    private static final double DEFAULT_TOTAL_POWER = 33.0;

    public OpticalSimulationGUI() {
        setTitle("Optical Simulation GUI");
        setSize(950, 750);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel inputPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0.3;
        gbc.anchor = GridBagConstraints.EAST;

        int row = 0;

        // Helper method calls
        row = addField("Gamma (1/W/km):", gammaField = new JTextField(), "1.3", inputPanel, gbc, row);
        row = addField("Dispersion D (ps/nm/km):", dField = new JTextField(), "16.7", inputPanel, gbc, row);
        row = addField("Loss per km (dB/km):", lossField = new JTextField(), "0.2", inputPanel, gbc, row);
        row = addField("Channel Bandwidth (GHz):", bwField = new JTextField(), "50", inputPanel, gbc, row);
        row = addField("Channel Spacing (GHz):", spacingField = new JTextField(), "50", inputPanel, gbc, row);
        row = addField("Number of Channels:", nchField = new JTextField(), "80", inputPanel, gbc, row);
        row = addField("Span Length (km):", spanField = new JTextField(), "80", inputPanel, gbc, row);
        row = addField("Span Loss (dB):", spanLossField = new JTextField(), "16", inputPanel, gbc, row);
        row = addField("OSNR Threshold (dB):", osnrThresholdField = new JTextField(), "18", inputPanel, gbc, row);
        row = addField("Penalty (dB):", penaltyField = new JTextField(), "1", inputPanel, gbc, row);
        row = addField("NF (for Pch calculation, dB):", nfField = new JTextField(), "", inputPanel, gbc, row);
        row = addField("Total Power (including Raman Pump, dBm):", totalPowerField = new JTextField(), "33", inputPanel, gbc, row);
        row = addField("Raman Insertion Loss (dB):", ramanILField = new JTextField(), "2", inputPanel, gbc, row);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        inputPanel.add(new JLabel("Platform:"), gbc);
        gbc.gridx = 1;
        platformDropdown = new JComboBox<>(new String[]{"NCS2K", "NCS1010"});
        inputPanel.add(platformDropdown, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.EAST;
        inputPanel.add(new JLabel("Amplifier:"), gbc);
        gbc.gridx = 1;
        amplifierDropdown = new JComboBox<>();
        inputPanel.add(amplifierDropdown, gbc);
        row++;
        updateAmplifierDropdown();

        // EDFA Polynomial Coefficients Panel (original spacing)
        JPanel edfaPanel = new JPanel();
        edfaPanel.setBorder(BorderFactory.createTitledBorder("EDFA Polynomial Coefficients"));
        edfaPanel.setLayout(new GridLayout(2, 4, 5, 5));
        aEDFAField = new JTextField(); bEDFAField = new JTextField();
        cEDFAField = new JTextField(); dEDFAField = new JTextField();
        edfaPanel.add(new JLabel("a:")); edfaPanel.add(aEDFAField);
        edfaPanel.add(new JLabel("b:")); edfaPanel.add(bEDFAField);
        edfaPanel.add(new JLabel("c:")); edfaPanel.add(cEDFAField);
        edfaPanel.add(new JLabel("d:")); edfaPanel.add(dEDFAField);
        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        inputPanel.add(edfaPanel, gbc);

        // Raman Polynomial Coefficients Panel (original spacing)
        JPanel ramanPanel = new JPanel();
        ramanPanel.setBorder(BorderFactory.createTitledBorder("Raman Polynomial Coefficients"));
        ramanPanel.setLayout(new GridLayout(2, 4, 5, 5));
        aRamanField = new JTextField(); bRamanField = new JTextField();
        cRamanField = new JTextField(); dRamanField = new JTextField();
        ramanPanel.add(new JLabel("a:")); ramanPanel.add(aRamanField);
        ramanPanel.add(new JLabel("b:")); ramanPanel.add(bRamanField);
        ramanPanel.add(new JLabel("c:")); ramanPanel.add(cRamanField);
        ramanPanel.add(new JLabel("d:")); ramanPanel.add(dRamanField);
        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        inputPanel.add(ramanPanel, gbc);

        // Plot Metric dropdown
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 1;
        inputPanel.add(new JLabel("Plot Metric:"), gbc);
        gbc.gridx = 1;
        plotMetricDropdown = new JComboBox<>(new String[]{"G-OSNR", "ASE OSNR", "NLI OSNR"});
        inputPanel.add(plotMetricDropdown, gbc);
        row++;

        // Calculate Button
        JButton calculateBtn = new JButton("Calculate");
        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        inputPanel.add(calculateBtn, gbc);

        outputArea = new JTextArea(15, 60);
        outputArea.setEditable(false);

        add(new JScrollPane(inputPanel), BorderLayout.NORTH);
        add(new JScrollPane(outputArea), BorderLayout.CENTER);

        platformDropdown.addActionListener(e -> updateAmplifierDropdown());
        calculateBtn.addActionListener(e -> runSimulation());
    }

    // Helper method - moved outside the constructor
    private int addField(String label, JTextField field, String defaultValue, JPanel panel, GridBagConstraints gbc, int currentRow) {
        field.setText(defaultValue);
        gbc.gridx = 0;
        gbc.gridy = currentRow;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(field, gbc);
        return currentRow + 1; // Return the next row number
    }

    private void updateAmplifierDropdown() {
        String platform = (String) platformDropdown.getSelectedItem();
        amplifierDropdown.removeAllItems();
        if ("NCS2K".equals(platform)) {
            amplifierDropdown.addItem("SMR9");
            amplifierDropdown.addItem("SMR20");
            amplifierDropdown.addItem("EDFA-35");
        } else {
            amplifierDropdown.addItem("OLT");
            amplifierDropdown.addItem("ILA");
        }
    }

    private void runSimulation() {
        try {
            // Read inputs
            double gamma = Double.parseDouble(gammaField.getText());
            double D = Double.parseDouble(dField.getText());
            double loss = Double.parseDouble(lossField.getText());
            double BW = Double.parseDouble(bwField.getText());
            double spacing = Double.parseDouble(spacingField.getText());
            int Nch = Integer.parseInt(nchField.getText());
            double spanLength = Double.parseDouble(spanField.getText());
            double spanLoss = Double.parseDouble(spanLossField.getText());
            double osnrThreshold = Double.parseDouble(osnrThresholdField.getText());
            double penalty = Double.parseDouble(penaltyField.getText());
            double ramanIL = Double.parseDouble(ramanILField.getText());
            double totalPower = totalPowerField.getText().isEmpty() ? DEFAULT_TOTAL_POWER
                    : Double.parseDouble(totalPowerField.getText());
            String platform = (String) platformDropdown.getSelectedItem();
            String amplifier = (String) amplifierDropdown.getSelectedItem();

            Double nf = nfField.getText().isEmpty() ? -4.0 : Double.parseDouble(nfField.getText());

            Double aEDFA = aEDFAField.getText().isEmpty() ? null : Double.parseDouble(aEDFAField.getText());
            Double bEDFA = bEDFAField.getText().isEmpty() ? null : Double.parseDouble(bEDFAField.getText());
            Double cEDFA = cEDFAField.getText().isEmpty() ? null : Double.parseDouble(cEDFAField.getText());
            Double dEDFA = dEDFAField.getText().isEmpty() ? null : Double.parseDouble(dEDFAField.getText());

            Double aRaman = aRamanField.getText().isEmpty() ? null : Double.parseDouble(aRamanField.getText());
            Double bRaman = bRamanField.getText().isEmpty() ? null : Double.parseDouble(bRamanField.getText());
            Double cRaman = cRamanField.getText().isEmpty() ? null : Double.parseDouble(cRamanField.getText());
            Double dRaman = dRamanField.getText().isEmpty() ? null : Double.parseDouble(dRamanField.getText());

            // Call simulation logic (your existing methods)
            // NOTE: OpticalSimulationLogic and RamanRecalculation classes are not provided,
            // so this part will still cause compilation errors if those classes don't exist or are not imported.
            // For now, I'm assuming they exist and are correctly structured.
            String opticalLog = OpticalSimulationLogic.calculateOptimalPch(gamma, D, loss, BW, spacing, Nch,
                    spanLength, totalPower, 1, spanLoss, osnrThreshold, penalty);
            double chosenPch = OpticalSimulationLogic.getChosenPch();

            String ramanLog = RamanRecalculation.recalculate(chosenPch, 1,
                    OpticalSimulationLogic.getEta(), spanLoss, Nch,
                    platform, amplifier,
                    aEDFA, bEDFA, cEDFA, dEDFA,
                    aRaman, bRaman, cRaman, dRaman,
                    ramanIL, totalPower, nf);

            outputArea.setText(opticalLog + "\n" + ramanLog);

            // Plotting
            double[] xData = OpticalSimulationLogic.getPchSweepArray();
            double[] yData;
            String plotTitle = "OSNR vs. Pch";
            String yAxisLabel;

            String selectedMetric = (String) plotMetricDropdown.getSelectedItem();
            switch (selectedMetric) {
                case "ASE OSNR":
                    yData = OpticalSimulationLogic.getAseSweepArray();
                    yAxisLabel = "ASE OSNR (dB)";
                    break;
                case "NLI OSNR":
                    yData = OpticalSimulationLogic.getNliSweepArray();
                    yAxisLabel = "NLI OSNR (dB)";
                    break;
                default: // G-OSNR
                    yData = OpticalSimulationLogic.getGosnrSweepArray();
                    yAxisLabel = "G-OSNR (dB)";
                    break;
            }

            JFrame plotFrame = new JFrame("Sweep Plot");
            plotFrame.setSize(800, 600); // Increased size for better visibility
            plotFrame.setLocationRelativeTo(this);
            plotFrame.add(new PlotPanel(xData, yData, plotTitle, yAxisLabel));
            plotFrame.setVisible(true);

        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Invalid input or runtime error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class PlotPanel extends JPanel {
        private final double[] xData, yData;
        private final String title;
        private final String yAxisLabel;

        public PlotPanel(double[] xData, double[] yData, String title, String yAxisLabel) {
            this.xData = xData;
            this.yData = yData;
            this.title = title;
            this.yAxisLabel = yAxisLabel;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();

            // Background
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, width, height);

            // Calculate data ranges
            double minX = Double.MAX_VALUE, maxX = Double.MIN_VALUE;
            double minY = Double.MAX_VALUE, maxY = Double.MIN_VALUE;

            if (xData.length == 0 || yData.length == 0) {
                g2.setColor(Color.BLACK);
                g2.drawString("No data to plot.", width / 2 - 50, height / 2);
                return;
            }

            for (double val : xData) {
                if (val < minX) minX = val;
                if (val > maxX) maxX = val;
            }
            for (double val : yData) {
                if (val < minY) minY = val;
                if (val > maxY) maxY = val;
            }

            // Add some margin to the data range for better visualization
            double xRange = maxX - minX;
            double yRange = maxY - minY;
            minX -= xRange * 0.05;
            maxX += xRange * 0.05;
            minY -= yRange * 0.05;
            maxY += yRange * 0.05;

            // Define padding for labels and title
            int paddingTop = 40;
            int paddingBottom = 50;
            int paddingLeft = 70;
            int paddingRight = 30;

            int plotWidth = width - paddingLeft - paddingRight;
            int plotHeight = height - paddingTop - paddingBottom;

            if (plotWidth <= 0 || plotHeight <= 0) {
                g2.setColor(Color.RED);
                g2.drawString("Plot area too small.", width / 2 - 50, height / 2);
                return;
            }


            // Scaling factors
            double xScale = plotWidth / (maxX - minX);
            double yScale = plotHeight / (maxY - minY);

            // Draw plot area border
            g2.setColor(Color.BLACK);
            g2.drawRect(paddingLeft, paddingTop, plotWidth, plotHeight);

            // Draw grid lines and tick marks
            g2.setColor(Color.LIGHT_GRAY);
            FontMetrics fm = g2.getFontMetrics();

            // Y-axis grid and labels
            double yTickInterval = calculateNiceTickInterval(yRange);
            for (double yVal = roundToNearestNice(minY, yTickInterval); yVal <= maxY; yVal += yTickInterval) {
                if (yVal < minY) continue; // Skip ticks below the actual min
                int screenY = paddingTop + plotHeight - (int)((yVal - minY) * yScale);
                g2.drawLine(paddingLeft, screenY, paddingLeft + plotWidth, screenY);
                String yLabel = String.format("%.1f", yVal);
                int labelWidth = fm.stringWidth(yLabel);
                g2.setColor(Color.BLACK);
                g2.drawString(yLabel, paddingLeft - labelWidth - 5, screenY + fm.getAscent() / 2 - 2);
                g2.setColor(Color.LIGHT_GRAY);
            }

            // X-axis grid and labels
            double xTickInterval = calculateNiceTickInterval(xRange);
            for (double xVal = roundToNearestNice(minX, xTickInterval); xVal <= maxX; xVal += xTickInterval) {
                if (xVal < minX) continue; // Skip ticks below the actual min
                int screenX = paddingLeft + (int)((xVal - minX) * xScale);
                g2.drawLine(screenX, paddingTop, screenX, paddingTop + plotHeight);
                String xLabel = String.format("%.1f", xVal);
                int labelWidth = fm.stringWidth(xLabel);
                g2.setColor(Color.BLACK);
                g2.drawString(xLabel, screenX - labelWidth / 2, paddingTop + plotHeight + fm.getHeight() + 5);
                g2.setColor(Color.LIGHT_GRAY);
            }

            // Draw Plot Title
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Arial", Font.BOLD, 16));
            fm = g2.getFontMetrics(); // Recalculate for new font
            int titleWidth = fm.stringWidth(title);
            g2.drawString(title, (width - titleWidth) / 2, paddingTop / 2 + fm.getAscent() / 2);

            // Draw X-axis label
            g2.setFont(new Font("Arial", Font.PLAIN, 12));
            fm = g2.getFontMetrics();
            String xAxisLabel = "Pch (dBm)";
            int xAxisLabelWidth = fm.stringWidth(xAxisLabel);
            g2.drawString(xAxisLabel, paddingLeft + (plotWidth - xAxisLabelWidth) / 2, height - 10);

            // Draw Y-axis label (rotated)
            g2.setFont(new Font("Arial", Font.PLAIN, 12));
            fm = g2.getFontMetrics();
            AffineTransform originalTransform = g2.getTransform();
            g2.rotate(-Math.PI / 2);
            int yAxisLabelWidth = fm.stringWidth(yAxisLabel);
            // Position for rotated text: (y-coord for unrotated, x-coord for unrotated)
            g2.drawString(yAxisLabel, -(paddingTop + plotHeight / 2 + yAxisLabelWidth / 2), paddingLeft / 2 + fm.getAscent() / 2);
            g2.setTransform(originalTransform); // Restore original transform

            // Plot data
            g2.setColor(Color.BLUE);
            g2.setStroke(new BasicStroke(2)); // Thicker line for the plot
            for (int i = 1; i < xData.length; i++) {
                int x1 = paddingLeft + (int)((xData[i - 1] - minX) * xScale);
                int y1 = paddingTop + plotHeight - (int)((yData[i - 1] - minY) * yScale);
                int x2 = paddingLeft + (int)((xData[i] - minX) * xScale);
                int y2 = paddingTop + plotHeight - (int)((yData[i] - minY) * yScale);
                g2.drawLine(x1, y1, x2, y2);
            }
        }

        // Helper method to calculate a "nice" tick interval
        private double calculateNiceTickInterval(double range) {
            if (range <= 0) return 1.0;
            double roughTickInterval = range / 5.0; // Aim for about 5-10 ticks
            double exponent = Math.floor(Math.log10(roughTickInterval));
            double factor = roughTickInterval / Math.pow(10, exponent);

            if (factor < 1.5) return 1 * Math.pow(10, exponent);
            else if (factor < 3) return 2 * Math.pow(10, exponent);
            else if (factor < 7.5) return 5 * Math.pow(10, exponent);
            else return 10 * Math.pow(10, exponent);
        }

        // Helper method to round a value to the nearest "nice" tick interval
        private double roundToNearestNice(double value, double interval) {
            return Math.floor(value / interval) * interval;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new OpticalSimulationGUI().setVisible(true));
    }
}