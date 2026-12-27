package tv.iptv.player;

import android.net.Uri;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class LocalSetupServer {
    public interface OnCredentialsListener {
        void onReceived(String host, String user, String pass);
    }

    private ServerSocket serverSocket;
    private volatile boolean running = false;

    public void start(int port, OnCredentialsListener listener) {
        running = true;
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(port);
                while (running) {
                    Socket socket = serverSocket.accept();
                    handleClient(socket, listener);
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception ignored) {
        }
    }

    private void handleClient(Socket socket, OnCredentialsListener listener) {
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String requestLine = reader.readLine();
            if (requestLine == null) {
                socket.close();
                return;
            }

            int contentLength = 0;
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                if (line.toLowerCase().startsWith("content-length:")) {
                    contentLength = Integer.parseInt(line.substring(15).trim());
                }
            }

            String html;
            if (requestLine.startsWith("POST ")) {
                char[] body = new char[contentLength];
                int read = 0;
                while (read < contentLength) {
                    int r = reader.read(body, read, contentLength - read);
                    if (r == -1) break;
                    read += r;
                }
                Uri parsed = Uri.parse("http://local/?" + new String(body, 0, read));
                String host = parsed.getQueryParameter("host");
                String user = parsed.getQueryParameter("user");
                String pass = parsed.getQueryParameter("pass");

                if (host != null && user != null && pass != null) {
                    listener.onReceived(host.trim(), user.trim(), pass.trim());
                }
                html = "<html dir='rtl'><body style='font-family:sans-serif;text-align:center;padding:40px'>"
                        + "<h2>تم إرسال البيانات بنجاح</h2><p>جاري الاتصال بالسيرفر على الشاشة...</p></body></html>";
            } else {
                html = "<html dir='rtl'><meta name='viewport' content='width=device-width,initial-scale=1'>"
                        + "<body style='font-family:sans-serif;padding:24px;max-width:420px;margin:auto'>"
                        + "<h3>تفعيل WALED TV</h3>"
                        + "<form method='POST' action='/save'>"
                        + "<input name='host' placeholder='http://example.com:8080' required style='width:100%;padding:12px;margin:8px 0'>"
                        + "<input name='user' placeholder='Username' required style='width:100%;padding:12px;margin:8px 0'>"
                        + "<input name='pass' placeholder='Password' required style='width:100%;padding:12px;margin:8px 0'>"
                        + "<button type='submit' style='width:100%;padding:14px;background:#1976d2;color:#fff;border:0'>Connect</button>"
                        + "</form></body></html>";
            }

            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            String header = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: text/html; charset=UTF-8\r\n"
                    + "Content-Length: " + bytes.length + "\r\n"
                    + "Connection: close\r\n\r\n";

            OutputStream out = socket.getOutputStream();
            out.write(header.getBytes(StandardCharsets.UTF_8));
            out.write(bytes);
            out.flush();
            socket.close();
        } catch (Exception ignored) {
        }
    }
}
