import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {
  public static void main(String[] args) throws Exception{
    System.out.println("Logs from your program will appear here!");

    // TODO: Uncomment the code below to pass the first stage
    //
       ServerSocket serverSocket = new ServerSocket(4221);
       serverSocket.setReuseAddress(true);

       while(true){
         Socket socket = serverSocket.accept(); // 等客户端
         System.out.println("accepted new connection");

         new Thread(()-> handle(socket)).start();
       }
  }

  private static void handle(Socket socket){
      try{
          BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
          //get byte, byte -> char, char -> readLine() ability
          // 1️⃣ 读 request line
          String line = reader.readLine();
          String path = line.split(" ")[1];

          String userAgent = null;
          String headLine;

          while((headLine = reader.readLine()) != null){
              if(headLine.isEmpty()) break;

              if(headLine.toLowerCase().startsWith("user-agent:")){
                  userAgent = headLine.substring("user-agent: ".length()).trim();
              }
          }

          OutputStream out = socket.getOutputStream(); //HTTP 响应就是把字节写回这个 TCP 连接里

          if(path.equals("/")) {
              out.write("HTTP/1.1 200 OK\r\n\r\n".getBytes());
          }else if(path.equals("/user-agent")){
              if(userAgent == null) userAgent = "";
              byte[] bodyBytes = userAgent.getBytes();
              int length = bodyBytes.length;

              String headers =
                      "HTTP/1.1 200 OK\r\n" +
                              "Content-Type: text/plain\r\n" +
                              "Content-Length: " + length + "\r\n" +
                              "\r\n";

              out.write(headers.getBytes());
              out.write(bodyBytes);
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
      }catch(Exception e){
          e.printStackTrace();
      }
  }
}


