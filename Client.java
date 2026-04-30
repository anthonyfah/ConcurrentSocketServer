//imports
import java.io.*;

import java.net.*;
import java.util.*;

public class Client {

			//only 1/5/10/15/20/25/100
    private static final Set<Integer> ALLOWED_COUNTS = Set.of(1, 5, 10, 15, 20, 25, 100);

    public static void main(String[] args) throws IOException {
        Scanner sc = new Scanner(System.in);

        System.out.println("Multi-threaded Client");
        System.out.print("Server IP or hostname: ");
        String host = sc.nextLine().trim();

        int port = readInt(sc, "Port: ");

        while (true) {
        	//print statements
        	System.out.println("\nSelect a command to run on the server:");
        	System.out.println("1. Date and Time");
        	System.out.println("2. Uptime");
        	System.out.println("3. Memory Use");
        	System.out.println("4. Netstat");
        	System.out.println("5.Current Users");
        	System.out.println("6. Running Processes");
        	System.out.println("0. Exit");

            int choice = readInt(sc, "Choice: ");
            if (choice == 0) break;

            String command = commandFromChoice(choice);
            if (command == null) {
                System.out.println("Invalid option.");
                continue;
            }

            int count;
            while (true) {
                System.out.println("\nHow many client requests to generate? Choose one of: 1, 5, 10, 15, 20, 25, 100");
                count = readInt(sc, "Count: ");
                if (ALLOWED_COUNTS.contains(count)) break;
                System.out.println("Invalid selection. Try again.");
            }

            int timeoutMs = 15000;

            List<RequestWorker> workers = new ArrayList<>(count);
            
            for (int i = 0; i < count; i++) {
                RequestWorker worker = new RequestWorker(i + 1, host, port, command, timeoutMs);
                workers.add(worker);
                worker.start();
            }

            for (RequestWorker worker : workers) {
                try { worker.join(); }
                catch (InterruptedException ignore) {}
            }

            System.out.println("\nResults Per Request");
            System.out.println("--------------------");
            double total = 0.0;
            int ok = 0;

            for (RequestWorker worker : workers) {
                if (worker.getError() != null) {
                    System.out.printf("[%02d] ERROR after %.3f ms -> %s%n",
                            worker.getIndex(), worker.getElapsedMs(), worker.getError());
                } 
                else
                {
                    System.out.printf("[%02d] Turn-around: %.3f ms - received %,d chars%n",
                            worker.getIndex(), worker.getElapsedMs(), worker.getCharsReceived());
                    
                    //added response
                    System.out.println("Server Result: ");
                    System.out.println(worker.getResponse());
                    System.out.println("-------------------");
                    
                    
                    total += worker.getElapsedMs();
                    ok++;
                }
            }//for

            System.out.println("\nSummary");
            System.out.println("-------");
            System.out.println("Requests attempted: " + count);
            System.out.println("Successful responses: " + ok);
            System.out.printf("Total Turn-around Time: %.3f ms%n", total);
            System.out.printf("Average Turn-around Time: %.3f ms%n", (ok == 0 ? 0.0 : total / ok));
        }

        System.out.println("Bye.");
    }

    private static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            try { return Integer.parseInt(s); }
            catch (NumberFormatException e) {
                System.out.println("Please enter an integer.");
            }
        }
    }

    	//priv cases
    private static String commandFromChoice(int choice) {
        switch (choice) {
        case 1: return "Date and Time";
        case 2: return "Uptime";
        case 3: return "Memory Use";
        case 4: return "Netstat";
        case 5: return "Current Users";
        case 6: return "Running Processes";
        default: return null;
        }
    }

    private static class RequestWorker extends Thread {

        private final int index;
        private final String host;
        private final int port;
        private final String command;
        private final int timeoutMs;

        private double elapsedMs;
        private int charsReceived;
        private String error;
      
        //added response
      private String response ="";

        RequestWorker(int index, String host, int port, String command, int timeoutMs) {
            this.index = index;
            this.host = host;
            this.port = port;
            this.command = command;
            this.timeoutMs = timeoutMs;
        }

        public void run() {
            long start = System.nanoTime();

            try (Socket socket = new Socket(host, port)) {
                socket.setSoTimeout(timeoutMs);

                BufferedWriter bw = new BufferedWriter(
                        new OutputStreamWriter(socket.getOutputStream()));

                BufferedReader br = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));

                bw.write(command);
                bw.newLine();
                bw.flush();

                socket.shutdownOutput();
                
                //added stringbuilder
               StringBuilder result = new StringBuilder();
               
               char[]buf = new char[8192];
               int n;
               while((n= br.read(buf)) != -1 )
               {
            	   result.append(buf,0,n);
            	   charsReceived += n;
            	   
               }//end while
               
               response = result.toString();

            } catch (Exception e) {
                error = e.getMessage();
            }

            long end = System.nanoTime();
            elapsedMs = (end - start) / 1_000_000.0;
        }
        
        
       
        int getIndex() { return index; }
        double getElapsedMs() { return elapsedMs; }
        int getCharsReceived() { return charsReceived; }
        //new getter
        String getResponse() { return response; }
        String getError() { return error; }
    }
}