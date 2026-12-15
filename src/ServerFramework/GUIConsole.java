package ServerFramework;

import javax.swing.*;
import java.awt.event.*;
import java.awt.*;
import java.io.IOException;
import java.io.File;
import java.util.ArrayList;

public class GUIConsole extends JFrame implements ChatIF {

    // The client used to communicate with the server
    ChatClient client;

    // Buttons for closing, connecting, sending messages, and quitting
    private JButton closeB = new JButton("Close");
    private JButton openB = new JButton("Open");
    private JButton sendB = new JButton("Send");
    private JButton quitB = new JButton("Quit");
    private JButton listFilesB = new JButton("List Files");
    private JComboBox<String> serverFileCB = new JComboBox<>();
    private JButton downloadB = new JButton("Download");

    // Text fields for the server connection and chat message
    private JTextField portTxF = new JTextField("5555");
    private JTextField hostTxF = new JTextField("127.0.0.1");
    private JTextField userTxF = new JTextField("        ");
    private JTextField messageTxF = new JTextField("");

    // Labels describing the connection and message fields
    private JLabel portLB = new JLabel("Port: ", JLabel.RIGHT);
    private JLabel hostLB = new JLabel("Host: ", JLabel.RIGHT);
    private JLabel userLB = new JLabel("User Name: ", JLabel.RIGHT);
    private JLabel messageLB = new JLabel("Message: ", JLabel.RIGHT);

    // Displays chat messages received by the client
    private JTextArea messageList = new JTextArea();

    // Controls for selecting and uploading a local file
    private JButton browseB = new JButton("Browse");
    private JButton uploadB = new JButton("Upload");
    private JLabel selectedFileLB = new JLabel("No file selected");

    // Stores the file selected by the user
    private File selectedFile;

    /**
     * Creates and sets up the chat client window.
     *
     * @param host the server host name or IP address
     * @param port the server port number
     */
    public GUIConsole(String host, int port) {
        super("Chat and File Transfer Client");

        // Set up the main window
        setSize(640, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        openB.setText("Connect");
        closeB.setText("Disconnect");
        quitB.setText("Exit");

// Create the server connection panel
        JPanel connectionPanel = new JPanel(new GridLayout(3, 4, 5, 5));
        connectionPanel.setBorder(
                BorderFactory.createTitledBorder("Server Connection"));

        connectionPanel.add(hostLB);
        connectionPanel.add(hostTxF);
        connectionPanel.add(portLB);
        connectionPanel.add(portTxF);
        connectionPanel.add(userLB);
        connectionPanel.add(userTxF);
        connectionPanel.add(openB);
        connectionPanel.add(closeB);
        connectionPanel.add(new JLabel());
        connectionPanel.add(new JLabel());
        connectionPanel.add(new JLabel());
        connectionPanel.add(quitB);

// Create a scrollable chat history area
        messageList.setEditable(false);
        messageList.setLineWrap(true);
        messageList.setWrapStyleWord(true);

        JScrollPane chatScrollPane = new JScrollPane(messageList);
        chatScrollPane.setBorder(
                BorderFactory.createTitledBorder("Chat Messages"));

// Create the chat message input row
        JPanel chatInputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));

        messageTxF.setPreferredSize(new Dimension(440, 32));
        sendB.setPreferredSize(new Dimension(90, 32));

        chatInputPanel.add(messageLB);
        chatInputPanel.add(messageTxF);
        chatInputPanel.add(sendB);

// Group the file upload controls
        JPanel uploadPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        uploadPanel.add(browseB);
        uploadPanel.add(selectedFileLB);
        uploadPanel.add(uploadB);

// Group the file listing and download controls
        JPanel downloadPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        downloadPanel.add(listFilesB);
        serverFileCB.setPreferredSize(new Dimension(220, 28));
        downloadPanel.add(new JLabel("Server file:"));
        downloadPanel.add(serverFileCB);
        downloadPanel.add(downloadB);

// Put file controls in a titled panel
        JPanel filePanel = new JPanel(new GridLayout(2, 1, 5, 5));
        filePanel.setBorder(BorderFactory.createTitledBorder("File Transfer"));
        filePanel.add(uploadPanel);
        filePanel.add(downloadPanel);

// Place chat input and file transfer controls below the chat history
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        bottomPanel.add(chatInputPanel, BorderLayout.NORTH);
        bottomPanel.add(filePanel, BorderLayout.CENTER);

        // Apply a soft blue-gray theme to the interface
        Color windowColor = new Color(242, 246, 251);
        Color panelColor = new Color(231, 239, 248);
        Color navy = new Color(35, 64, 96);
        Color blue = new Color(52, 112, 173);
        Color green = new Color(45, 145, 95);
        Color gray = new Color(105, 115, 125);

        getContentPane().setBackground(windowColor);

        connectionPanel.setBackground(panelColor);
        bottomPanel.setBackground(windowColor);
        chatInputPanel.setBackground(panelColor);
        filePanel.setBackground(panelColor);
        uploadPanel.setBackground(panelColor);
        downloadPanel.setBackground(panelColor);

// Style the chat history area
        messageList.setBackground(Color.WHITE);
        messageList.setForeground(new Color(40, 50, 65));
        messageList.setFont(new Font("SansSerif", Font.PLAIN, 14));
        chatScrollPane.getViewport().setBackground(Color.WHITE);

// Style labels and input fields
        hostLB.setForeground(navy);
        portLB.setForeground(navy);
        userLB.setForeground(navy);
        messageLB.setForeground(navy);
        selectedFileLB.setForeground(navy);

        hostTxF.setBackground(Color.WHITE);
        portTxF.setBackground(Color.WHITE);
        userTxF.setBackground(Color.WHITE);
        messageTxF.setBackground(Color.WHITE);

        styleButton(openB, blue);
        styleButton(sendB, blue);
        styleButton(browseB, blue);
        styleButton(listFilesB, blue);

        styleButton(uploadB, green);
        styleButton(downloadB, green);

        styleButton(closeB, navy);
        styleButton(quitB, gray);
// Add the three main areas to the window
        add(connectionPanel, BorderLayout.NORTH);
        add(chatScrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        // Send the text in the message field to the server
        sendB.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                send(messageTxF.getText());
            }
        });

        // Connect to the server when the Open button is clicked
        openB.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (client != null && client.isConnected()) {
                    display("You are already connected\n");
                } else {
                    String host = hostTxF.getText();
                    int port = Integer.parseInt(portTxF.getText());
                    String userName = userTxF.getText();
                    System.out.println("User Name as of OpenB:" + userName);

                    connectToServer(host, port, userName);
                }
            }
        });

        // Open a file chooser when the Browse button is clicked
        browseB.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JFileChooser chooser = new JFileChooser();
                int result = chooser.showOpenDialog(GUIConsole.this);

                // Save the selected file and display its name
                if (result == JFileChooser.APPROVE_OPTION) {
                    selectedFile = chooser.getSelectedFile();
                    selectedFileLB.setText(selectedFile.getName());

                    // Show the full file path when the user hovers over the name
                    selectedFileLB.setToolTipText(selectedFile.getAbsolutePath());
                }
            }
        });

        listFilesB.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (client == null || !client.isConnected()) {
                    display("Please connect to the server first.");
                } else {
                    client.handleMessageFromClientUI("#ftplist");
                }
            }
        });

        downloadB.addActionListener(new ActionListener() {
            @Override

            public void actionPerformed(ActionEvent e) {
                String fileName = (String) serverFileCB.getSelectedItem();

                if (client == null || !client.isConnected()) {
                    display("Please connect to the server first.");
                } else if (fileName == null) {
                    display("Click List Files and select a file first.");
                } else {
                    client.handleMessageFromClientUI("#ftpget " + fileName);
                }
            }
        });

        // Upload the selected file to the server
        uploadB.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (client == null || !client.isConnected()) {
                    display("Please connect to the server first.");
                } else if (selectedFile == null) {
                    display("Please select a file first.");
                } else {
                    client.uploadFile(selectedFile);
                }
            }
        });

        closeB.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (client != null && client.isConnected()) {
                    try {
                        client.closeConnection();
                        display("Disconnected from the server.");
                    } catch (IOException ex) {
                        display("Disconnect failed: " + ex.getMessage());
                    }
                } else {
                    display("Not connected to the server.");
                }
            }
        });

        quitB.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (client != null && client.isConnected()) {
                    try {
                        client.closeConnection();
                    } catch (IOException ex) {
                        display("Disconnect failed: " + ex.getMessage());
                    }
                }

                dispose();
            }
        });

        setVisible(true);
    }

    private void styleButton(JButton button, Color backgroundColor) {
        button.setBackground(backgroundColor);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
    }

    /**
     * Sends a chat message from the GUI to the client.
     *
     * @param message the message to send
     */
    public void send(String message) {
        if (client == null || !client.isConnected()) {
            display("Please connect to the server first.");
            return;
        }

        client.handleMessageFromClientUI(message);
    }

    /**
     * Displays a message in the chat area.
     *
     * @param message the message to display
     */
    @Override
    public void display(String message) {

        messageList.insert(message + "\n", 0);
    }

    public void updateServerFileList(ArrayList<String> files) {

        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                serverFileCB.removeAllItems();

                if (files != null) {
                    for (String fileName : files) {
                        serverFileCB.addItem(fileName);
                    }
                }
            }
        });
    }

    /**
     * Creates a client and connects it to the server.
     *
     * @param host the server host name or IP address
     * @param port the server port number
     * @param userName the client's user name
     */
    public void connectToServer(String host, int port, String userName) {
        try {
            System.out.println("User Name as of C2Server:" + userName);
            client = new ChatClient(host, port, this, userName);
        } catch (IOException exception) {
            System.out.println("Error: Can't setup connection!!!!"
                    + " Terminating client.");
            System.exit(1);
        }
    }

    /**
     * Starts the chat client GUI.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        GUIConsole gui = new GUIConsole("127.0.0.1", 5555);
    }
}
