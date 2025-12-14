package com.example;

import javax.swing.*;
import java.awt.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;

/**
 * Главное окно приложения для поиска файлов по сигнатуре.
 */
public class MainWindow extends JFrame {

    //private static final Logger logger = LogManager.getLogger(MainWindow.class);

    private SignatureDatabase database;
    private JComboBox<String> signatureCombo;
    private JTextField pathField;
    private JTextArea resultArea;
    private JPanel statusPanel;
    private JProgressBar progressBar;
    private JButton searchButton;

    /**
     * Конструктор для создания главного окна.
     */
    public MainWindow() {
        //logger.info("Инициализация главного окна.");
        database = new SignatureDatabase();
        initializeUI();
    }

    /**
     * Инициализация пользовательского интерфейса.
     */
    private void initializeUI() {
        setTitle("Поиск файлов по сигнатуре");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JPanel topPanel = createTopPanel();
        JPanel centerPanel = createCenterPanel();
        statusPanel = createStatusPanel();

        add(topPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(statusPanel, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(800, 600));
    }

    /**
     * Создает верхнюю панель с элементами управления.
     *
     * @return JPanel для верхней части окна.
     */
    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();

        signatureCombo = new JComboBox<>();
        updateSignatureCombo();
        pathField = new JTextField(30);
        JButton browseButton = new JButton("Обзор");
        searchButton = new JButton("Поиск");
        JButton addSignatureButton = new JButton("Добавить сигнатуру");

        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Сигнатура:"), gbc);

        gbc.gridx = 1;
        panel.add(signatureCombo, gbc);

        gbc.gridx = 2;
        panel.add(addSignatureButton, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Путь:"), gbc);

        gbc.gridx = 1;
        panel.add(pathField, gbc);

        gbc.gridx = 2;
        panel.add(browseButton, gbc);

        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(searchButton, gbc);

        browseButton.addActionListener(e -> choosePath());
        searchButton.addActionListener(e -> startSearch());
        addSignatureButton.addActionListener(e -> addSignature());

        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        return panel;
    }

    /**
     * Создает центральную панель для отображения результатов поиска.
     *
     * @return JPanel для отображения результатов.
     */
    private JPanel createCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        resultArea = new JTextArea(20, 50);
        resultArea.setEditable(false);
        resultArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        panel.add(new JScrollPane(resultArea), BorderLayout.CENTER);
        return panel;
    }

    /**
     * Создает панель состояния с индикатором прогресса.
     *
     * @return JPanel для отображения состояния.
     */
    private JPanel createStatusPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        panel.add(progressBar, BorderLayout.CENTER);
        panel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        return panel;
    }

    /**
     * Обрабатывает выбор директории для поиска.
     */
    private void choosePath() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            pathField.setText(chooser.getSelectedFile().getAbsolutePath());
            //logger.info("Выбран путь для поиска: " + pathField.getText());
        }
    }

    /**
     * Запускает асинхронный поиск файлов.
     */
    private void startSearch() {
        searchButton.setEnabled(false);
        progressBar.setVisible(true);

        CompletableFuture.runAsync(this::searchFiles)
                .whenComplete((result, ex) -> SwingUtilities.invokeLater(() -> {
                    searchButton.setEnabled(true);
                    progressBar.setVisible(false);
                    if (ex != null) {
                        //logger.error("Ошибка выполнения поиска", ex);
                        showError("Ошибка выполнения поиска: " + ex.getMessage());
                    } else {
                        //logger.info("Поиск завершен.");
                    }
                }));
    }

    /**
     * Выполняет поиск файлов с заданной сигнатурой.
     */
    private void searchFiles() {
        String path = pathField.getText();
        if (path.isEmpty()) {
            //logger.warn("Путь для поиска не указан.");
            showError("Выберите путь для поиска.");
            return;
        }

        if (signatureCombo.getSelectedIndex() == -1) {
            //logger.warn("Сигнатура для поиска не выбрана.");
            showError("Выберите сигнатуру для поиска.");
            return;
        }

        FileSignature signature = database.getSignatures().get(signatureCombo.getSelectedIndex());
        updateResultArea("Начинаю поиск файлов...\n\n");

        try {
            AtomicInteger foundFiles = new AtomicInteger(0);
            byte[] signatureBytes = signature.getSignature();
            int signatureLength = signatureBytes.length;

            Files.walk(Paths.get(path))
                    .parallel()
                    .filter(Files::isRegularFile)
                    .filter(file -> {
                        try (FileInputStream fis = new FileInputStream(file.toFile())) {
                            byte[] buffer = new byte[signatureLength];
                            int bytesRead = fis.read(buffer, 0, signatureLength);
                            return bytesRead == signatureLength && Arrays.equals(buffer, signatureBytes);
                        } catch (IOException e) {
                            //logger.warn("Ошибка при проверке файла: " + file, e);
                            return false;
                        }
                    })
                    .forEach(file -> {
                        try {
                            BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
                            updateResultArea(String.format(
                                    "Найден файл %d:\nПуть: %s\nРазмер: %,d байт\nДата создания: %s\nДата изменения: %s\n\n",
                                    foundFiles.incrementAndGet(),
                                    file,
                                    attrs.size(),
                                    attrs.creationTime(),
                                    attrs.lastModifiedTime()
                            ));
                            //logger.info("Найден файл: " + file);
                        } catch (IOException e) {
                            //logger.error("Ошибка при чтении атрибутов файла: " + file, e);
                        }
                    });

            if (foundFiles.get() == 0) {
                updateResultArea("Файлы не найдены.\n");
            } else {
                updateResultArea(String.format("Поиск завершен. Найдено файлов: %d\n", foundFiles.get()));
            }

        } catch (IOException e) {
            //logger.error("Ошибка при поиске файлов", e);
            showError("Ошибка при поиске файлов: " + e.getMessage());
        }
    }

    /**
     * Обновляет текстовое поле результатов.
     *
     * @param text Текст для добавления.
     */
    private void updateResultArea(String text) {
        SwingUtilities.invokeLater(() -> resultArea.append(text));
    }

    /**
     * Показывает сообщение об ошибке.
     *
     * @param message Текст сообщения.
     */
    private void showError(String message) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
        });
    }
    /**
     * Открывает окно для добавления новой сигнатуры.
     */
    private void addSignature() {
        //logger.info("Открытие диалога добавления сигнатуры");
        JDialog dialog = new JDialog(this, "Добавление сигнатуры", true);
        dialog.setLayout(new GridLayout(4, 2));

        JTextField nameField = new JTextField();
        JTextField signatureField = new JTextField();
        JTextField extensionField = new JTextField();

        dialog.add(new JLabel("Название:"));
        dialog.add(nameField);
        dialog.add(new JLabel("Сигнатура (hex):"));
        dialog.add(signatureField);
        dialog.add(new JLabel("Расширение:"));
        dialog.add(extensionField);

        JButton saveButton = new JButton("Сохранить");
        saveButton.addActionListener(e -> {
            try {
                //logger.info("Попытка сохранить новую сигнатуру");
                String[] hexValues = signatureField.getText().split(" ");
                byte[] signature = new byte[hexValues.length];
                for (int i = 0; i < hexValues.length; i++) {
                    signature[i] = (byte) Integer.parseInt(hexValues[i], 16);
                }

                database.addSignature(new FileSignature(
                        nameField.getText(),
                        signature,
                        extensionField.getText()
                ));

                updateSignatureCombo();
                //logger.info("Сигнатура успешно добавлена: {}", nameField.getText());
                dialog.dispose();
            } catch (NumberFormatException ex) {
                //logger.error("Ошибка в формате сигнатуры", ex);
                JOptionPane.showMessageDialog(dialog, "Неверный формат сигнатуры");
            }
        });

        dialog.add(saveButton);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /**
     * Обновляет список сигнатур в выпадающем меню.
     */
    private void updateSignatureCombo() {
        signatureCombo.removeAllItems();
        for (FileSignature signature : database.getSignatures()) {
            signatureCombo.addItem(signature.getName());
        }
    }

    /**
     * Точка входа в приложение.
     *
     * @param args аргументы командной строки.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            //logger.info("Запуск приложения");
            new MainWindow().setVisible(true);
        });
    }
}