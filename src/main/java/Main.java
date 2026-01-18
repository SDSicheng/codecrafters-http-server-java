import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.util.zip.GZIPOutputStream;

//before compressed head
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

    private static void handle(Socket socket) {
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream())
            );
            OutputStream out = socket.getOutputStream();

            while (true) {
                // ===== 1️⃣ request line =====
                String requestLine = reader.readLine();
                if (requestLine == null) break;

                String[] parts = requestLine.split(" ");
                String method = parts[0];
                String path = parts[1];

                // ===== 2️⃣ headers =====
                String userAgent = null;
                int contentLength = 0;
                boolean close = false;
                boolean gzip = false;

                String headerLine;
                while ((headerLine = reader.readLine()) != null) {
                    if (headerLine.isEmpty()) break;

                    String lower = headerLine.toLowerCase();

                    if (lower.startsWith("content-length:")) {
                        contentLength = Integer.parseInt(
                                headerLine.split(":", 2)[1].trim()
                        );
                    }

                    if (lower.startsWith("user-agent:")) {
                        userAgent = headerLine.split(":", 2)[1].trim();
                    }

                    if (lower.startsWith("connection:") && lower.contains("close")) {
                        close = true;
                    }

                    if(lower.startsWith("accept-encoding:") && lower.contains("gzip")){
                        gzip = true;
                    }

                }

                // ===== 3️⃣ 路由结果变量 =====
                int status = 200;
                String contentType = null;
                byte[] bodyBytes = new byte[0]; //后面让 bodyBytes 指向一个全新的 byte[]！

                // /echo/*        → 回显路径内容
                // /user-agent   → 回显请求头
                // POST /files/* → 写文件
                // GET  /files/* → 读文件

                // ===== 4️⃣ 路由逻辑 =====
                if (path.equals("/")) {
                    // 空 body，200 OK
                } else if (path.startsWith("/echo/")) {
                    String body = path.substring("/echo/".length());
                    byte[] raw = body.getBytes(); //先改引用
                    contentType = "text/plain";
                    // ===== 【新增】gzip 压缩 =====
                    if (gzip) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        GZIPOutputStream gzipOut = new GZIPOutputStream(baos);

                        gzipOut.write(raw);
                        gzipOut.close(); // ⚠️ 非常重要：不 close 压缩数据不完整

                        bodyBytes = baos.toByteArray(); // 压缩后的 bytes
                    } else {
                        bodyBytes = raw; // 不支持 gzip 就原样返回
                    }

                } else if (path.equals("/user-agent")) {
                    if (userAgent == null) userAgent = "";
                    bodyBytes = userAgent.getBytes();
                    contentType = "text/plain";

                } else if (method.equals("POST") && path.startsWith("/files/")) {
                    String fileName = path.substring("/files/".length());
                    File file = new File(directory, fileName);

                    char[] buf = new char[contentLength];
                    int read = 0;
                    while (read < contentLength) {
                        read += reader.read(buf, read, contentLength - read); //每次读一点确保读完
                    }

                    Files.write(file.toPath(), new String(buf).getBytes());
                    status = 201;

                } else if (path.startsWith("/files/")) {
                    String fileName = path.substring("/files/".length());
                    File file = new File(directory, fileName);

                    if (!file.exists() || !file.isFile()) {
                        status = 404;
                    } else {
                        bodyBytes = Files.readAllBytes(file.toPath());
                        contentType = "application/octet-stream";
                    }

                } else {
                    status = 404;
                }

                // ===== 5️⃣ 统一写 response =====
                StringBuilder resp = new StringBuilder();

                if (status == 200) resp.append("HTTP/1.1 200 OK\r\n");
                else if (status == 201) resp.append("HTTP/1.1 201 Created\r\n");
                else resp.append("HTTP/1.1 404 Not Found\r\n");

                if (contentType != null) {
                    resp.append("Content-Type: ").append(contentType).append("\r\n");
                }

                resp.append("Content-Length: ").append(bodyBytes.length).append("\r\n");

                if (gzip) {
                    resp.append("Content-Encoding: gzip\r\n");
                }

                if (close) {
                    resp.append("Connection: close\r\n");
                }

                resp.append("\r\n");

                out.write(resp.toString().getBytes());
                out.write(bodyBytes);
                out.flush();

                // ===== 6️⃣ 连接控制 =====
                if (close) break;
            }

            socket.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}


