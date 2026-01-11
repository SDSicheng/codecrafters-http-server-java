import java.io.IOException;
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

         OutputStream out = socket.getOutputStream();
         out.write("HTTP/1.1 200 OK\r\n\r\n".getBytes());
         out.flush();

         socket.close();
     } catch (IOException e) {
       System.out.println("IOException: " + e.getMessage());
     }
  }
}
