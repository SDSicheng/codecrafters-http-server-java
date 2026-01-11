import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {
  public static void main(String[] args) {
    System.out.println("Logs from your program will appear here!");

    // TODO: Uncomment the code below to pass the first stage
    //
     try {
       ServerSocket serverSocket = new ServerSocket(4221);
       serverSocket.setReuseAddress(true);

         Socket socket = serverSocket.accept(); // 等客户端
         System.out.println("accepted new connection");

         BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
         String line = reader.readLine();
         String path = line.split(" ")[1];

         OutputStream out = socket.getOutputStream();

         if(path.equals("/")) {
             out.write("HTTP/1.1 200 OK\r\n\r\n".getBytes());
         }else if(path.startsWith("/echo/")){
            String body = path.substring("/echo/".length());
            int length = body.getBytes().length;

            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/plain\r\n" +
                    "Content-Length: " + length + "\r\n" +
                     "\r\n" + body;
            out.write(response.getBytes());
         }else{
             out.write("HTTP/1.1 404 Not Found\r\n\r\n".getBytes());
         }

         out.flush();
         socket.close();
     } catch (IOException e) {
       System.out.println("IOException: " + e.getMessage());
     }
  }
}
