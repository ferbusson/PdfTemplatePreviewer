package previewer;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import org.jdom.Document;
import org.jdom.input.SAXBuilder;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.nio.file.ClosedWatchServiceException;
import static java.nio.file.StandardWatchEventKinds.*;
import java.util.concurrent.TimeUnit;

/**
 * PDF Template Previewer Tool
 *
 * Allows live preview of XML printing templates without restarting the client.
 * Reuses the GraphicsPrintManager from the Emaku system.
 *
 * @author E-maku Dev Tools
 */
public class PdfTemplatePreviewer extends JFrame {

    private JTextField templatePathField;
    private JTextField dataPathField;
    private JPanel previewPanel;
    private JScrollPane scrollPane;
    private JButton loadButton;
    private JButton reloadButton;
    private JCheckBox autoReloadCheckbox;
    private JLabel statusLabel;
    private JButton zoomInButton;
    private JButton zoomOutButton;
    private JButton zoomResetButton;
    private JLabel zoomLabel;

    private File templateFile;
    private File dataFile;
    private WatchService watchService;
    private Thread watchThread;
    private boolean autoReload = false;
    private double zoomLevel = 1.0; // Start at 100%
    private byte[] lastGeneratedPDF = null; // Store last PDF for zoom changes

    private static final int PREVIEW_WIDTH = 600;
    private static final int PREVIEW_SCALE = 1;

    public PdfTemplatePreviewer() {
        initUI();
        try {
            watchService = FileSystems.getDefault().newWatchService();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void initUI() {
        setTitle("PDF Template Previewer - Emaku Dev Tools");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Top panel with file selection
        JPanel topPanel = new JPanel(new GridBagLayout());
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        // Template file selection
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.0;
        topPanel.add(new JLabel("Template XML:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        templatePathField = new JTextField();
        templatePathField.setEditable(false);
        topPanel.add(templatePathField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        JButton browseTemplateBtn = new JButton("Browse...");
        browseTemplateBtn.addActionListener(e -> browseTemplate());
        topPanel.add(browseTemplateBtn, gbc);

        // Data file selection
        gbc.gridx = 0;
        gbc.gridy = 1;
        topPanel.add(new JLabel("Data XML (optional):"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        dataPathField = new JTextField();
        dataPathField.setEditable(false);
        topPanel.add(dataPathField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        JButton browseDataBtn = new JButton("Browse...");
        browseDataBtn.addActionListener(e -> browseData());
        topPanel.add(browseDataBtn, gbc);

        // Action buttons
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 3;

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        loadButton = new JButton("Generate Preview");
        loadButton.addActionListener(e -> generatePreview());
        loadButton.setEnabled(false);
        buttonPanel.add(loadButton);

        reloadButton = new JButton("Reload");
        reloadButton.addActionListener(e -> generatePreview());
        reloadButton.setEnabled(false);
        buttonPanel.add(reloadButton);

        autoReloadCheckbox = new JCheckBox("Auto-reload on file change");
        autoReloadCheckbox.addActionListener(e -> toggleAutoReload());
        buttonPanel.add(autoReloadCheckbox);

        // Add spacing
        buttonPanel.add(Box.createHorizontalStrut(20));

        // Zoom controls
        zoomLabel = new JLabel("Zoom:");
        buttonPanel.add(zoomLabel);

        zoomOutButton = new JButton("-");
        zoomOutButton.setToolTipText("Zoom Out (Ctrl+-)");
        zoomOutButton.addActionListener(e -> adjustZoom(-0.5));
        buttonPanel.add(zoomOutButton);

        zoomResetButton = new JButton(formatZoom(zoomLevel));
        zoomResetButton.setToolTipText("Reset Zoom (Ctrl+0)");
        zoomResetButton.addActionListener(e -> resetZoom());
        buttonPanel.add(zoomResetButton);

        zoomInButton = new JButton("+");
        zoomInButton.setToolTipText("Zoom In (Ctrl++)");
        zoomInButton.addActionListener(e -> adjustZoom(0.5));
        buttonPanel.add(zoomInButton);

        topPanel.add(buttonPanel, gbc);

        add(topPanel, BorderLayout.NORTH);

        // Preview panel
        previewPanel = new JPanel();
        previewPanel.setLayout(new BoxLayout(previewPanel, BoxLayout.Y_AXIS));
        previewPanel.setBackground(Color.LIGHT_GRAY);

        scrollPane = new JScrollPane(previewPanel);
        scrollPane.setPreferredSize(new Dimension(PREVIEW_WIDTH + 50, 800));
        add(scrollPane, BorderLayout.CENTER);

        // Status bar
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        statusLabel = new JLabel("Ready. Select template and data files to begin.");
        statusPanel.add(statusLabel, BorderLayout.WEST);
        add(statusPanel, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
        setSize(900, 900);
    }

    private void browseTemplate() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("XML Files", "xml"));
        chooser.setCurrentDirectory(new File("/home/drus/workspace/PdfTemplatePreviewer/examples"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            templateFile = chooser.getSelectedFile();
            templatePathField.setText(templateFile.getAbsolutePath());
            checkFilesReady();
        }
    }

    private void browseData() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("XML Files", "xml"));
        chooser.setCurrentDirectory(new File("/home/drus/workspace/PdfTemplatePreviewer/examples"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            dataFile = chooser.getSelectedFile();
            dataPathField.setText(dataFile.getAbsolutePath());
            checkFilesReady();
        }
    }

    private void checkFilesReady() {
        // Data file is optional - only template is required
        boolean ready = templateFile != null && templateFile.exists();
        loadButton.setEnabled(ready);
        reloadButton.setEnabled(ready);

        if (ready && dataFile == null) {
            statusLabel.setText("Template loaded. Using default data for preview.");
        }
    }

    private void toggleAutoReload() {
        autoReload = autoReloadCheckbox.isSelected();

        if (autoReload && templateFile != null) {
            startWatching();
            statusLabel.setText("Auto-reload enabled. Watching for file changes...");
        } else {
            stopWatching();
            statusLabel.setText("Auto-reload disabled.");
        }
    }

    private void startWatching() {
        // Stop any existing watch thread without touching autoReload flag
        if (watchThread != null && watchThread.isAlive()) {
            watchThread.interrupt();
        }

        // Create a fresh WatchService for this watch session
        try {
            if (watchService != null) {
                watchService.close();
            }
            watchService = FileSystems.getDefault().newWatchService();
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }

        watchThread = new Thread(() -> {
            try {
                Path templateDir = templateFile.toPath().getParent();
                templateDir.register(watchService, ENTRY_MODIFY);

                // Data file is optional
                if (dataFile != null) {
                    Path dataDir = dataFile.toPath().getParent();
                    if (!templateDir.equals(dataDir)) {
                        dataDir.register(watchService, ENTRY_MODIFY);
                    }
                }

                System.out.println("Auto-reload: watching " + templateDir);

                while (autoReload && !Thread.currentThread().isInterrupted()) {
                    WatchKey key = watchService.poll(1, TimeUnit.SECONDS);
                    if (key != null) {
                        for (WatchEvent<?> event : key.pollEvents()) {
                            Path changed = (Path) event.context();
                            String changedFile = changed.toString();

                            boolean shouldReload = changedFile.equals(templateFile.getName());
                            if (dataFile != null) {
                                shouldReload = shouldReload || changedFile.equals(dataFile.getName());
                            }

                            if (shouldReload) {
                                // Wait a bit for file to be fully written
                                Thread.sleep(500);

                                SwingUtilities.invokeLater(() -> {
                                    statusLabel.setText("File changed: " + changedFile + ". Reloading...");
                                    generatePreview();
                                });
                            }
                        }
                        key.reset();
                    }
                }
            } catch (ClosedWatchServiceException e) {
                // Expected when stopping
            } catch (Exception e) {
                e.printStackTrace();
            }
            System.out.println("Auto-reload: watch thread stopped");
        });

        watchThread.setDaemon(true);
        watchThread.start();
    }

    private void stopWatching() {
        autoReload = false;
        try {
            if (watchService != null) {
                watchService.close(); // This unblocks poll()
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (watchThread != null && watchThread.isAlive()) {
            watchThread.interrupt();
        }
    }

    private void generatePreview() {
        new Thread(() -> {
            try {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Generating PDF...");
                    loadButton.setEnabled(false);
                    reloadButton.setEnabled(false);
                });

                // Load XML files
                SAXBuilder builder = new SAXBuilder();
                Document templateDoc = builder.build(templateFile);

                // Data file is optional
                Document dataDoc = null;
                if (dataFile != null && dataFile.exists()) {
                    dataDoc = builder.build(dataFile);
                }

                // Generate PDF using SimplePrintManager
                SimplePrintManager printer = new SimplePrintManager();
                ByteArrayOutputStream pdfOutput = printer.generatePDF(
                    templateDoc.getRootElement(),
                    dataDoc != null ? dataDoc.getRootElement() : null
                );

                if (pdfOutput != null && pdfOutput.size() > 0) {
                    lastGeneratedPDF = pdfOutput.toByteArray();
                    displayPDF(lastGeneratedPDF);
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Preview generated successfully. File size: " +
                                          (pdfOutput.size() / 1024) + " KB");
                        loadButton.setEnabled(true);
                        reloadButton.setEnabled(true);
                    });
                } else {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("ERROR: No PDF generated. Check template/data compatibility.");
                        JOptionPane.showMessageDialog(this,
                            "Failed to generate PDF. The template may be empty or incompatible with the data.",
                            "Generation Error",
                            JOptionPane.ERROR_MESSAGE);
                        loadButton.setEnabled(true);
                        reloadButton.setEnabled(true);
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("ERROR: " + e.getMessage());
                    JOptionPane.showMessageDialog(this,
                        "Error generating preview:\n" + e.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                    loadButton.setEnabled(true);
                    reloadButton.setEnabled(true);
                });
            }
        }).start();
    }

    private void displayPDF(byte[] pdfBytes) throws IOException {
        SwingUtilities.invokeLater(() -> {
            previewPanel.removeAll();
        });

        // Load PDF and render pages
        try (ByteArrayInputStream bais = new ByteArrayInputStream(pdfBytes);
             PDDocument document = PDDocument.load(bais)) {

            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = document.getNumberOfPages();

            for (int page = 0; page < pageCount; page++) {
                // Render at higher DPI for better quality when zooming
                BufferedImage image = renderer.renderImageWithDPI(page, 150);

                // Apply zoom level
                int scaledWidth = (int) (image.getWidth() * zoomLevel);
                int scaledHeight = (int) (image.getHeight() * zoomLevel);

                Image scaledImage = image.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
                ImageIcon icon = new ImageIcon(scaledImage);

                JLabel pageLabel = new JLabel(icon);
                pageLabel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createEmptyBorder(10, 10, 10, 10),
                    BorderFactory.createLineBorder(Color.BLACK, 1)
                ));

                final int pageNum = page + 1;
                final int totalPages = pageCount;

                SwingUtilities.invokeLater(() -> {
                    JPanel pagePanel = new JPanel(new BorderLayout());
                    pagePanel.add(new JLabel("Page " + pageNum + " of " + totalPages, JLabel.CENTER), BorderLayout.NORTH);
                    pagePanel.add(pageLabel, BorderLayout.CENTER);
                    previewPanel.add(pagePanel);
                    previewPanel.revalidate();
                    previewPanel.repaint();
                });
            }
        }

        SwingUtilities.invokeLater(() -> {
            previewPanel.revalidate();
            previewPanel.repaint();
            scrollPane.getVerticalScrollBar().setValue(0);
        });
    }

    private void adjustZoom(double delta) {
        zoomLevel += delta;
        if (zoomLevel < 0.5) zoomLevel = 0.5;
        if (zoomLevel > 5.0) zoomLevel = 5.0;

        zoomResetButton.setText(formatZoom(zoomLevel));

        // Re-render existing PDF with new zoom (don't regenerate)
        if (lastGeneratedPDF != null) {
            try {
                displayPDF(lastGeneratedPDF);
                statusLabel.setText("Zoom: " + formatZoom(zoomLevel));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void resetZoom() {
        zoomLevel = 1.0; // Reset to 100%
        zoomResetButton.setText(formatZoom(zoomLevel));

        // Re-render existing PDF with reset zoom (don't regenerate)
        if (lastGeneratedPDF != null) {
            try {
                displayPDF(lastGeneratedPDF);
                statusLabel.setText("Zoom reset to " + formatZoom(zoomLevel));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private String formatZoom(double zoom) {
        return String.format("%d%%", (int)(zoom * 100));
    }

    public static void main(String[] args) {
        // Set look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            PdfTemplatePreviewer app = new PdfTemplatePreviewer();
            app.setVisible(true);
        });
    }
}
