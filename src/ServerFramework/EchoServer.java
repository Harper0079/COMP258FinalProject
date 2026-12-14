package ServerFramework;

import java.util.ArrayList;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;

/**
 * Handles client connections, chat messages, commands, and file uploads.
 */
public class EchoServer extends AbstractServer {

    // Class variables *************************************************
    /**
     * The default port to listen on.
     */
    final public static int DEFAULT_PORT = 5555;

    // Constructors ****************************************************
    /**
     * Constructs an instance of the echo server.
     *
     * @param port the port number to listen on
     */
    public EchoServer(int port) {

        super(port);

        try {
            this.listen(); // Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    // Instance methods ************************************************
    /**
     * Handles messages received from the client.
     *
     * @param msg the message received from the client
     * @param client the connection from which the message originated
     */
    public void handleMessageFromClient(Object msg, ConnectionToClient client) {
        System.out.println("Message received: " + msg + " from " + client);

        // Check whether the received message is an Envelope
        if (msg instanceof Envelope) {

            Envelope env = (Envelope) msg;
            handleEnvelopeCommand(env, client);

        } else {
            // Send regular chat messages to clients in the same room
            this.sendToAllClientsInRoom(msg, client);
        }
    }

    /**
     * Processes commands received inside an Envelope.
     *
     * @param env the Envelope containing the command and its arguments
     * @param client the client that sent the command
     */
    public void handleEnvelopeCommand(Envelope env, ConnectionToClient client) {

        // Register the user's name and assign the default chat room
        if (env.getCommand().equals("login")) {
            String userName = env.getArg1();
            userName = userName.trim();
            client.setInfo("userName", userName);
            client.setInfo("room", "lobby");
            this.sendToAllClients(userName + " has just joined.");

            // Receive and save an uploaded file
        } else if (env.getCommand().equals("#ftpUpload")) {
            try {
                // Extract the filename and file contents from the Envelope
                String fileName = new File(env.getArg1()).getName();
                Object data = env.getArg2();

                // Verify that the received data is a byte array
                if (!(data instanceof byte[])) {
                    sendDirectlyToClient("Upload failed: invalid file data.", client);
                    return;
                }

                // Convert the received data into a byte array
                byte[] fileData = (byte[]) data;

                // Define the directory used to store uploaded files
                File uploadFolder = new File("uploads");

                // Create the uploads folder if it does not exist
                if (!uploadFolder.exists() && !uploadFolder.mkdirs()) {
                    throw new IOException("Could not create the uploads folder.");
                }

                // Verify that the uploads path is a directory
                if (!uploadFolder.isDirectory()) {
                    throw new IOException("The uploads path is not a folder.");
                }

                // Define the destination of the uploaded file
                File savedFile = new File(uploadFolder, fileName);

                // Write the received bytes to the destination file
                try (FileOutputStream output = new FileOutputStream(savedFile)) {
                    output.write(fileData);
                }

                // Notify the client that the upload is complete
                sendDirectlyToClient("Upload complete: " + fileName, client);

            } catch (IOException e) {
                // Notify the client if the file cannot be saved
                sendDirectlyToClient("Upload failed: " + e.getMessage(), client);
            }
        } else if (env.getCommand().equals("#ftplist")) {
            ArrayList<String> fileNames = new ArrayList<>();
            File uploadFolder = new File("uploads");

            if (uploadFolder.exists() && uploadFolder.isDirectory()) {
                File[] files = uploadFolder.listFiles();

                if (files != null) {
                    for (File file : files) {
                        if (file.isFile()) {
                            fileNames.add(file.getName());
                        }
                    }
                }
            }

            // Send the file list back to the requesting client
            Envelope response = new Envelope("#ftplist", "", fileNames);
            sendDirectlyToClient(response, client);

        } else if (env.getCommand().equals("#ftpget")) {
            String fileName = new File(env.getArg1()).getName();
            File requestedFile = new File(new File("uploads"), fileName);

            if (!requestedFile.isFile()) {
                sendDirectlyToClient("File not found: " + fileName, client);
            } else {
                try {
                    byte[] fileData = Files.readAllBytes(requestedFile.toPath());
                    Envelope response = new Envelope("#ftpget", fileName, fileData);
                    sendDirectlyToClient(response, client);
                } catch (IOException e) {
                    sendDirectlyToClient(
                            "Download failed: " + e.getMessage(), client);
                }
            }// Move the client to the requested chat room
        } else if (env.getCommand().equals("join")) {
            client.setInfo("room", env.getArg1());
            this.sendDirectlyToClient("You are now in " + env.getArg1(), client);

            // Send a private message to a specific user
        } else if (env.getCommand().equals("pm")) {
            String user = env.getArg1();
            String msg = env.getArg2().toString();

            msg = "From: " + client.getInfo("userName") + ":+" + msg;
            this.sendToAClient(msg, user);

            // Broadcast a message to all connected clients
        } else if (env.getCommand().equals("yell")) {
            this.sendToAllClients(client.getInfo("userName") + " yelled:" + env.getArg1());

            // Return a list of connected users to the requesting client
        } else if (env.getCommand().equals("who")) {
            ArrayList<String> users = getUsers();
            env.setArg2(users);
            this.sendDirectlyToClient(env, client);

        }
    }

    /**
     * Sends a message directly to a specific client connection.
     *
     * @param message the message to send
     * @param client the client receiving the message
     */
    public void sendDirectlyToClient(Object message, ConnectionToClient client) {
        try {
            client.sendToClient(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Retrieves the user names of all connected clients.
     *
     * @return a list of connected user names
     */
    public ArrayList<String> getUsers() {

        ArrayList<String> users = new ArrayList<>();
        Thread[] clientThreadList = getClientConnections();

        // Retrieve the user name from each client connection
        for (int i = 0; i < clientThreadList.length; i++) {

            ConnectionToClient c2c = (ConnectionToClient) clientThreadList[i];
            String user = c2c.getInfo("userName").toString();
            users.add(user);

        }
        return users;
    }

    /**
     * Sends a message to a client identified by user name.
     *
     * @param msg the message to send
     * @param user the user name of the intended recipient
     */
    public void sendToAClient(Object msg, String user) {
        Thread[] clientThreadList = getClientConnections();

        // Search for the client with the matching user name
        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String thisUser = target.getInfo("userName").toString();

                if (thisUser.equals(user)) {
                    target.sendToClient(msg);
                }

            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    /**
     * Sends a message to all clients in the sender's chat room.
     *
     * @param msg the message to send
     * @param client the client that sent the message
     */
    public void sendToAllClientsInRoom(Object msg, ConnectionToClient client) {
        Thread[] clientThreadList = getClientConnections();

        // Retrieve the sender's current chat room
        String room = client.getInfo("room").toString();

        // Send the message to clients in the same room
        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String targetRoom = target.getInfo("room").toString();

                if (targetRoom.equals(room)) {
                    target.sendToClient(msg);
                }

            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    /**
     * Called when the server starts listening for connections.
     */
    @Override
    protected void serverStarted() {
        System.out.println("Server listening for connections on port " + getPort());
    }

    /**
     * Called when the server stops listening for connections.
     */
    protected void serverStopped() {
        System.out.println("Server has stopped listening for connections.");
    }

    // Class methods ***************************************************
    /**
     * Creates and starts the server using the default port.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        int port = 0; // Port to listen on

        port = DEFAULT_PORT; // Set port to 5555

        EchoServer sv = new EchoServer(port);

        try {
            sv.listen(); // Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    /**
     * Called when a new client connects to the server.
     *
     * @param client the newly connected client
     */
    protected void clientConnected(ConnectionToClient client) {

        System.out.println("<Client Connected:" + client + ">");

    }

    /**
     * Called when a client disconnects from the server.
     *
     * @param client the disconnected client
     */
    protected void clientDisconnected(ConnectionToClient client) {

        System.out.println("<Client disconected:" + client + ">");

    }

    /**
     * Handles exceptions associated with a client connection.
     *
     * @param client the client associated with the exception
     * @param exception the exception that occurred
     */
    synchronized protected void clientException(
            ConnectionToClient client, Throwable exception) {

        System.out.println("<Client disconected:" + client + " was removed from session>");
    }

}
// End of EchoServer class
