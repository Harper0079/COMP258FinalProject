package ServerFramework;

import java.io.*;
import java.util.ArrayList;
import java.nio.file.Files;

/**
 * This class overrides some of the methods defined in the abstract superclass
 * in order to give more functionality to the client.
 */
public class ChatClient extends AbstractClient {
    //Instance variables **********************************************

    /**
     * The interface type variable. It allows the implementation of the display
     * method in the client.
     */
    ChatIF clientUI;
    private String userName;

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    //Constructors ****************************************************
    /**
     * Constructs an instance of the chat client.
     *
     * @param host The server to connect to.
     * @param port The port number to connect on.
     * @param clientUI The interface type variable.
     */
    public ChatClient(String host, int port, ChatIF clientUI)
            throws IOException {
        super(host, port); //Call the superclass constructor
        this.clientUI = clientUI;
        openConnection();
    }

    public ChatClient(String host, int port, ChatIF clientUI, String userName)
            throws IOException {
        super(host, port); //Call the superclass constructor
        this.clientUI = clientUI;
        setUserName(userName);
        openConnection();

        System.out.println("User Name: " + userName);
        Envelope env = new Envelope("login", userName, "");
        sendToServer(env);

    }

    //Instance methods ************************************************
    /**
     * This method handles all data that comes in from the server.
     *
     * @param msg The message from the server.
     */
    public void handleMessageFromServer(Object msg) {

        if (msg instanceof Envelope) {
            handleEvelopeFromServer(msg);
        } else {
            clientUI.display(msg.toString());
        }
    }

    public void handleEvelopeFromServer(Object msg) {
        Envelope env = (Envelope) msg;
        if (env.getCommand().equals("who")) {

            ArrayList<String> users = (ArrayList<String>) env.getArg2();
            System.out.println("count:" + users.size());
            for (int i = 0; i < users.size(); i++) {

                clientUI.display(users.get(i));
            }

        } else if (env.getCommand().equals("#ftplist")) {
            ArrayList<String> files = (ArrayList<String>) env.getArg2();

            if (files == null || files.isEmpty()) {
                clientUI.display("No files available on the server.");
            } else {
                StringBuilder result = new StringBuilder("Files available on the server:\n");

                for (String fileName : files) {
                    result.append(fileName).append("\n");
                }

                clientUI.display(result.toString());
            }

            if (clientUI instanceof GUIConsole) {
                ((GUIConsole) clientUI).updateServerFileList(files);
            }

        } else if (env.getCommand().equals("#ftpget")) {
            Object data = env.getArg2();

            if (!(data instanceof byte[])) {
                clientUI.display("Download failed: invalid file data.");
                return;
            }

            String fileName = new File(env.getArg1()).getName();
            File downloadFolder = new File("downloads");

            try {
                if (!downloadFolder.exists() && !downloadFolder.mkdirs()) {
                    throw new IOException("Could not create the downloads folder.");
                }

                File downloadedFile = new File(downloadFolder, fileName);
                Files.write(downloadedFile.toPath(), (byte[]) data);
                clientUI.display("Download complete: " + fileName);
            } catch (IOException e) {
                clientUI.display("Download failed: " + e.getMessage());
            }
        }
    }

    /**
     * This method handles all data coming from the UI
     *
     * @param message The message from the UI.
     */
    public void handleMessageFromClientUI(String message) {

        if (message.charAt(0) == '#') {

            handleClientCommand(message);

        } else {
            try {
                sendToServer(message);
            } catch (IOException e) {
                clientUI.display("Could not send message to server.  Terminating client.......");
                quit();
            }
        }
    }

    /**
     * Reads a selected file and sends it to the server.
     *
     * @param file the file selected by the user
     */
    public void uploadFile(File file) {
        try {
            byte[] fileData = Files.readAllBytes(file.toPath());

            // The Envelope contains the command, filename, and file contents
            Envelope env = new Envelope("#ftpUpload", file.getName(), fileData);
            sendToServer(env);

            clientUI.display("Upload request sent: " + file.getName());
        } catch (IOException e) {
            clientUI.display("Upload failed: " + e.getMessage());
        }
    }

    /**
     * This method terminates the client.
     */
    public void quit() {
        try {
            closeConnection();
        } catch (IOException e) {
        }
        System.exit(0);
    }

    public void connectionClosed() {

        System.out.println("Connection closed");

    }

    public void handleClientCommand(String message) {

        if (message.equals("#quit")) {
            clientUI.display("Shutting Down Client");
            quit();

        } else if (message.equals("#logoff")) {
            clientUI.display("Disconnecting from server");
            try {
                closeConnection();
            } catch (IOException e) {
            };

        } else if (message.indexOf("#setHost") > 0) {

            if (isConnected()) {
                clientUI.display("Cannot change host while connected");
            } else {
                setHost(message.substring(8, message.length()));
            }

        } else if (message.indexOf("#setPort") > 0) {

            if (isConnected()) {
                clientUI.display("Cannot change port while connected");
            } else {
                setPort(Integer.parseInt(message.substring(8, message.length())));
            }

        } else if (message.equals("#login")) {

            if (isConnected()) {
                clientUI.display("already connected");
            } else {

                try {

                    openConnection();
                } catch (IOException e) {
                    clientUI.display("failed to connect to server.");
                }
            }
        } else {
            Envelope env = null;

            if (message.indexOf("#join") == 0) {
                String command = "join";
                String arg
                        = message.substring(message.indexOf(" "), message.length());
                arg = arg.trim();
                env = new Envelope(command, arg, "");
            } else if (message.indexOf("#pm") == 0) {
                String command = "pm";
                String args[] = message.split(" ");
                String arg1 = args[1];

                env = new Envelope();
                env.setCommand(command);
                env.setArg1(arg1);

                String arg2 = message.substring(message.indexOf(arg1) + arg1.length(), message.length());
                env.setArg2(arg2);
            } else if (message.indexOf("#yell") == 0) {
                String command = "yell";
                String arg1 = message.substring(message.indexOf(" "), message.length());
                arg1 = arg1.trim();
                env = new Envelope(command, arg1);
            } else if (message.equals("#ftplist")) {
                env = new Envelope("#ftplist", "");
            } else if (message.equals("#ftpget")) {
                clientUI.display("Usage: #ftpget <filename>");
                return;
            } else if (message.startsWith("#ftpget ")) {
                String fileName = message.substring("#ftpget".length()).trim();

                if (fileName.isEmpty()) {
                    clientUI.display("Please enter a filename from the server list.");
                    return;
                }

                env = new Envelope("#ftpget", fileName);
            } else if (message.indexOf("#who") == 0) {
                env = new Envelope();
                env.setCommand("who");
            }

            try {
                sendToServer(env);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    //Hook method implementations
    //These hooks are implemented from empty methods in the parent class
    @Override
    protected void connectionException(Exception exception
    ) {
        System.out.println("The connection to the server has been lost. Please try again");
    }

}
//End of ChatClient class
