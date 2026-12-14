package ServerFramework;

import javax.swing.*;
import java.awt.event.*;
import java.awt.*;
import java.io.IOException;
import java.io.File;

public class GUIConsole extends JFrame implements ChatIF {

    // The client used to communicate with the server
    ChatClient client;

    // Buttons for closing, connecting, sending messages, and quitting
    private JButton closeB = new JButton("Close");
    private JButton openB = new JButton("Open");
    private JButton sendB = new JButton("Send");
    private JButton quitB = new JButton("Quit");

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
        super("Simple Chat GUI");

        // Set the window size and layout
        setSize(380, 450);
        setLayout(new BorderLayout(5, 5));

        // Create a panel for the connection, chat, and file-transfer controls
        JPanel bottom = new JPanel();

        // Place the message area in the center and the controls at the bottom
        add("Center", messageList);
        add("South", bottom);

        // Arrange the controls in eight rows and two columns
        bottom.setLayout(new GridLayout(8, 2, 5, 5));

        // Add the server connection fields
        bottom.add(hostLB);
        bottom.add(hostTxF);
        bottom.add(portLB);
        bottom.add(portTxF);

        // Add the user name and message fields
        bottom.add(userLB);
        bottom.add(userTxF);
        bottom.add(messageLB);
        bottom.add(messageTxF);

        // Add the chat and file-transfer controls
        bottom.add(openB);
        bottom.add(sendB);
        bottom.add(browseB);
        bottom.add(selectedFileLB);
        bottom.add(uploadB);
        bottom.add(new JLabel(""));

        // Add the remaining window buttons
        bottom.add(closeB);
        bottom.add(quitB);

        // Display the window
        setVisible(true);

        // Send the text in the message field to the server
        sendB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                send(messageTxF.getText());
            }
        });

        // Connect to the server when the Open button is clicked
        openB.addActionListener(new ActionListener() {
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

        // Upload the selected file to the server
        uploadB.addActionListener(new ActionListener() {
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
    }

    /**
     * Sends a chat message from the GUI to the client.
     *
     * @param message the message to send
     */
    public void send(String message) {
        client.handleMessageFromClientUI(message);
    }

    /**
     * Displays a message in the chat area.
     *
     * @param message the message to display
     */
    public void display(String message) {
        messageList.insert(message + "\n", 0);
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