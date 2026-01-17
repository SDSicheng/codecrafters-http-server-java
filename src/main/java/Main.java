import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;

public class Main {
    public static String directory;

  public static void main(String[] args) throws Exception{
    System.out.println("Logs from your program will appear here!");
    for(int i = 0; i< args.length-1; i++){
        if(args[i].equals("--directory")) directory = args[i+1];
    }

    // TODO: Uncomment the code below to pass the first stage
    //
       ServerSocket serverSocket = new ServerSocket(4221);
       serverSocket.setReuseAddress(true); //允许 socket 绑定到一个 仍处于 TIME_WAIT 状态的端口


       while(true){
         Socket socket = serverSocket.accept(); // 等客户端
           //accept() = 从内核的连接队列里“取出一个已经完成 TCP 三次握手的连接”
           //主线程永远只干一件事：接连接,每个 socket 都有独立执行流,这就是最原始的并发模型（C 时代就这么干）
         System.out.println("accepted new connection");

         new Thread(()-> handle(socket)).start();
       }
  }

  private static void handle(Socket socket){
      try{
          BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
          //byte stream -> char stream -> line-based parser
          //get byte, byte -> char, char -> readLine() ability
          // 1️⃣ 读 request line
          while(true) {
              String line = reader.readLine(); //读第一行
              if (line == null) {
                  socket.close();
                  return;
              }
              String[] parts = line.split(" ");
              String method = parts[0];
              String path = parts[1];

              String userAgent = null;
              String headLine;
              int contentLength = 0;
              boolean close = false;

              while ((headLine = reader.readLine()) != null) { //header 读取循环
                  if (headLine.isEmpty()) break;

                  String lower = headLine.toLowerCase();

                  if (lower.startsWith("content-length:")) {
                      contentLength = Integer.parseInt(headLine.split(":", 2)[1].trim());
                      //分成两份至多，然后读取后面的数据顺便trim
                  }

                  if (lower.startsWith("user-agent:")) {
                      userAgent = headLine.substring("user-agent: ".length()).trim();
                  }

                  if(lower.startsWith("content:")){
                      if(lower.contains("close")) close = true;
                  }
              }

              OutputStream out = socket.getOutputStream(); //HTTP 响应就是把字节写回这个 TCP 连接里

              if (path.equals("/")) {
                  out.write("HTTP/1.1 200 OK\r\n\r\n".getBytes());
              } else if (method.equals("POST") && path.startsWith("/files")) {
                  String fileName = path.substring("/files".length());
                  File file = new File(directory, fileName);
                  char[] bodyChars = new char[contentLength];
                  int read = 0;
                  while (read < contentLength) {
                      read += reader.read(bodyChars, read, contentLength - read);
                  }
                  byte[] bodyBytes = new String(bodyChars).getBytes();
                  Files.write(file.toPath(), bodyBytes);
                  out.write("HTTP/1.1 201 Created\r\n\r\n".getBytes());

              } else if (path.startsWith("/files/")) {
                  String fileName = path.substring("/files/".length());
                  File file = new File(directory, fileName);

                  if (!file.exists() || !file.isFile()) {
                      out.write("HTTP/1.1 404 Not Found\r\n\r\n".getBytes());

                  } else {
                      byte[] fileBytes = Files.readAllBytes(file.toPath());
                      int length = fileBytes.length;
                      String header = "HTTP/1.1 200 OK\r\n" +
                              "Content-Type: application/octet-stream\r\n" +
                              "Content-Length: " + length + "\r\n\r\n";

                      out.write(header.getBytes());
                      out.write(fileBytes);
                  }
              } else if (path.equals("/user-agent")) {
                  if (userAgent == null) userAgent = "";
                  byte[] bodyBytes = userAgent.getBytes();
                  int length = bodyBytes.length;

                  String headers =
                          "HTTP/1.1 200 OK\r\n" +
                                  "Content-Type: text/plain\r\n" +
                                  "Content-Length: " + length + "\r\n" +
                                  "\r\n";

                  out.write(headers.getBytes());
                  out.write(bodyBytes);
              } else if (path.startsWith("/echo/")) {
                  String body = path.substring("/echo/".length());
                  int length = body.getBytes().length;

                  String response = "HTTP/1.1 200 OK\r\n" +
                          "Content-Type: text/plain\r\n" +
                          "Content-Length: " + length + "\r\n" +
                          "\r\n" + body;
                  out.write(response.getBytes());
              } else {
                  out.write("HTTP/1.1 404 Not Found\r\n\r\n".getBytes());
              }

              out.flush();
              if(close) break;
          }
          socket.close();
      }catch(Exception e){
          e.printStackTrace();
      }
  }
}


