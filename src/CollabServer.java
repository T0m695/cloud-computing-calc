import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;

// Serveur
// argument : port d'ecoute

public class CollabServer {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;

        // Ecoute socket

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("CollabServer listening on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                Thread handler = new Thread(() -> handleClient(socket)); // thread reponse
                handler.setDaemon(true);
                handler.start();
            }
        }
    }

    // Thread lancé a chaque demande
    private static void handleClient(Socket socket) {
        try (Socket client = socket) {
            InputStream in = client.getInputStream();
            String mode = ByteStream.toString(in);
            if ("BYTEColl".equals(mode)) { // mode byte
                handleByteColl(in, client);
            } else if ("OBJECTColl".equals(mode)) { //mode objet
                handleObjectColl(in, client);
            } else { // erreur
                ByteStream.toStream(client.getOutputStream(), "Unsupported mode: " + mode);
            }
        } catch (Exception e) {
            try {
                ByteStream.toStream(socket.getOutputStream(), "Server error: " + e.getMessage());
            } catch (Exception ignored) {
                // impossible de repondre
            }
        }
    }

    // Mode Byte
    private static void handleByteColl(InputStream in, Socket client) throws Exception {
        // Recupere les arguments
        String className = ByteStream.toString(in);
        String methodName = ByteStream.toString(in);
        int argCount = ByteStream.toInt(in);
        String[] args = new String[argCount];
        for (int i = 0; i < argCount; i++) {
            args[i] = ByteStream.toString(in);
        }
        byte[] classBytes = readBytes(in);

        // Charge le code recu
        ByteArrayClassLoader loader = new ByteArrayClassLoader();
        Class<?> clazz = loader.defineClassFromBytes(className, classBytes);
        Object instance = clazz.getDeclaredConstructor().newInstance();
        Method method = clazz.getMethod(methodName, stringParamTypes(argCount));
        Object result = method.invoke(instance, (Object[]) args);

        // Reponse
        ByteStream.toStream(client.getOutputStream(), String.valueOf(result));
    }

    // Mode Objet
    private static void handleObjectColl(InputStream in, Socket client) throws Exception {
        String className;
        String methodName;
        String[] args;

        // Recuperation de la classe (deserialization)
        Object instance;
        ObjectInputStream ois = new ObjectInputStream(in);
        className = (String) ois.readObject();
        methodName = (String) ois.readObject();
        args = (String[]) ois.readObject();
        instance = ois.readObject();

        // Execution
        Class<?> clazz = Class.forName(className);
        Method method = clazz.getMethod(methodName, stringParamTypes(args.length));
        Object result = method.invoke(instance, (Object[]) args);

        // Reponse
        ByteStream.toStream(client.getOutputStream(), String.valueOf(result));
    }

    // Recupere les donnes du stream socket
    private static byte[] readBytes(InputStream in) throws IOException {
        int len = ByteStream.toInt(in);
        byte[] data = new byte[len];
        new DataInputStream(in).readFully(data);
        return data;
    }

    // Cree un tableau de n types
    private static Class<?>[] stringParamTypes(int count) {
        Class<?>[] types = new Class<?>[count];
        Arrays.fill(types, String.class);
        return types;
    }

    // Classloader
    private static class ByteArrayClassLoader extends ClassLoader {
        public Class<?> defineClassFromBytes(String name, byte[] bytes) {
            return defineClass(name, bytes, 0, bytes.length);
        }
    }

}
