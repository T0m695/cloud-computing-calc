import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;


// Classe client mode ByteColl
// Usage: ByteCollClient <host> <port> <classFile> <className> <method> [arg1 arg2 ...]
public class ByteCollClient {
    public static void main(String[] args) throws Exception {
        if (args.length < 5) {
            System.out.println("Usage: ByteCollClient <host> <port> <classFile> <className> <method> [arg1 arg2 ...]");
            return;
        }

        String host = args[0];
        int port = Integer.parseInt(args[1]);
        Path classFile = Path.of(args[2]);
        String className = args[3];
        String methodName = args[4];
        String[] methodArgs = new String[Math.max(0, args.length - 5)];
        if (methodArgs.length > 0) {
            System.arraycopy(args, 5, methodArgs, 0, methodArgs.length);
        }

        byte[] classBytes = Files.readAllBytes(classFile); // Charge le code

        // Envoi
        try (Socket socket = new Socket(host, port)) {
            OutputStream out = socket.getOutputStream();
            ByteStream.toStream(out, "BYTEColl");
            ByteStream.toStream(out, className);
            ByteStream.toStream(out, methodName);
            ByteStream.toStream(out, methodArgs.length);
            for (String arg : methodArgs) {
                ByteStream.toStream(out, arg);
            }
            sendBytes(out, classBytes);

            String result = ByteStream.toString(socket.getInputStream());
            System.out.println("Result: " + result);
        }
    }

    // Envoi de bytes
    private static void sendBytes(OutputStream out, byte[] data) throws IOException {
        ByteStream.toStream(out, data.length);
        out.write(data);
        out.flush();
    }
}
