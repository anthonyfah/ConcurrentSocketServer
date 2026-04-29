import java.io.*;
import java.net.*;
import java.util.*;
//extra import
import java.util.concurrent.*;


public class ConSocketServer {

    private static int PORT;

    public static void main(String[] args) 
    {

        System.out.print("Enter Port: ");
        Scanner scanner = new Scanner(System.in);
        PORT = scanner.nextInt();
        scanner.close();

        System.out.println("Concurrent Server starting on port " + PORT);
        
        //threads
        ExecutorService threadPool = Executors.newCachedThreadPool();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            while (true) {

                try  
                {
                	Socket client = serverSocket.accept();
                    System.out.println("Client connected: " + client.getRemoteSocketAddress());
                    
                    //instance
                    threadPool.execute(new ClientHandler(client));
                           
                }//try 
                
                catch (IOException e) 
                {
                    System.out.println("Accept error: " + e.getMessage());
                }//catch
                
            }//while

        }//try 
        
        catch (IOException e) 
        {
            System.out.println("Server failed: " + e.getMessage());
        }//catch
        finally 
        {
        	threadPool.shutdown();
        }//fin
        
    }//main
    
    //new class 
    private static class ClientHandler implements Runnable {
    	
    	private final Socket client;
    	
    	public ClientHandler(Socket client)
    	{
    		this.client = client;
    	}//construct
    	@Override
    	public void run()
    	{
    		try (
                    Socket clientSocket = client;
                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(clientSocket.getInputStream()));
                    PrintWriter out = new PrintWriter(
                            new OutputStreamWriter(clientSocket.getOutputStream()), true)
                ) {
                    String command = in.readLine();

                    if (command == null || command.isBlank()) {
                        out.println("No command received.");
                        return;
                    }

                    System.out.println("[" + Thread.currentThread().getName() + "] Executing: " + command);

                    String result = handleRequest(command);

                    out.print(result);
                    out.flush();

                    System.out.println("[" + Thread.currentThread().getName() + "] Finished command.");

                } catch (IOException e) {
                    System.out.println("Client error: " + e.getMessage());
                }
            }
       
    	}//run
    	
    

    private static String handleRequest(String commandFromClient) {

        String systemCommand = mapCommand(commandFromClient);

        StringBuilder output = new StringBuilder();
        Process process = null;

        try {
            ProcessBuilder pb = new ProcessBuilder("/bin/sh", "-c", systemCommand);
            pb.redirectErrorStream(true);

            process = pb.start();

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));

            char[] buf = new char[8192];
            int n;

            while ((n = reader.read(buf)) != -1) {
                output.append(buf, 0, n);
            }

            int exitCode = process.waitFor();
            output.append("\n[exit-code: ").append(exitCode).append("]\n");

        } catch (Exception e) {
            return "Error executing command: " + e.getMessage() + "\n";
        } finally {
            if (process != null) {
                process.destroy();
            }
        }

        return output.toString();
    }

    private static String mapCommand(String command) {

        String c = command.trim();

        switch (c) {

            case "Date and Time":
                return "date";

            case "Uptime":
                return "uptime";

            case "Memory Use":
                return "mem";

            case "Netstat":
                return "netstat";

            case "Current Users":
                return "users";

            case "Running Processes":
                return "ps";

            default:
                return command;
        }//cases
        
    }//priv
    
}//end
