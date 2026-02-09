import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.Socket;

// Classe client mode ObjectColl
// Usage: ObjectCollClient <host> <port> <className> <method> [arg1 arg2 ...]
public class ObjectCollClient {
    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.out.println("Usage: ObjectCollClient <host> <port> <className> <method> [arg1 arg2 ...]");
            return;
        }

        String host = args[0];
        int port = Integer.parseInt(args[1]);
        String className = args[2];
        String methodName = args[3];
        String[] methodArgs = new String[Math.max(0, args.length - 4)];
        if (methodArgs.length > 0) {
            System.arraycopy(args, 4, methodArgs, 0, methodArgs.length);
        }

        // Envoi
        try (Socket socket = new Socket(host, port)) {
            OutputStream out = socket.getOutputStream();
            ByteStream.toStream(out, "OBJECTColl");
            ObjectOutputStream oos = new ObjectOutputStream(out); // Serialization
            oos.writeObject(className);
            oos.writeObject(methodName);
            oos.writeObject(methodArgs);
            oos.writeObject(new Calc());
            oos.flush();

            String result = ByteStream.toString(socket.getInputStream());
            System.out.println("Result: " + result);
        }
    }
}
