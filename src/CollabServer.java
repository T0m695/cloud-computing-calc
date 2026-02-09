import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;


public class CollabServer {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;


        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("CollabServer listening on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                Thread handler = new Thread(() -> handleClient(socket));
                handler.setDaemon(true);
                handler.start();
            }
        }
    }

    private static void handleClient(Socket socket) {
        try (Socket client = socket) {
            InputStream in = client.getInputStream();
            String mode = ByteStream.toString(in);
            if ("BYTEColl".equals(mode)) {
                handleByteColl(in, client);
            } else if ("OBJECTColl".equals(mode)) {
                handleObjectColl(in, client);
            } else {
                ByteStream.toStream(client.getOutputStream(), "Unsupported mode: " + mode);
            }
        } catch (Exception e) {
            try {
                System.out.println("Erreur");
                System.out.println(e);
                ByteStream.toStream(socket.getOutputStream(), "Server error: " + e.getMessage());
            } catch (Exception ignored) {
                // Best effort error response.
            }
        }
    }

    private static void handleByteColl(InputStream in, Socket client) throws Exception {
        System.out.println("Byte");
        String className = ByteStream.toString(in);
        String methodName = ByteStream.toString(in);
        int argCount = ByteStream.toInt(in);
        String[] args = new String[argCount];
        for (int i = 0; i < argCount; i++) {
            args[i] = ByteStream.toString(in);
        }
        byte[] classBytes = readBytes(in);

        ByteArrayClassLoader loader = new ByteArrayClassLoader();
        Class<?> clazz = loader.defineClassFromBytes(className, classBytes);
        Object instance = clazz.getDeclaredConstructor().newInstance();
        Method method = clazz.getMethod(methodName, stringParamTypes(argCount));
        Object result = method.invoke(instance, (Object[]) args);

        ByteStream.toStream(client.getOutputStream(), String.valueOf(result));
    }

    private static void handleObjectColl(InputStream in, Socket client) throws Exception {
        System.out.println("Objet");
        String className;
        String methodName;
        String[] args;
        Object instance;
        ObjectInputStream ois = new ObjectInputStream(in);
        className = (String) ois.readObject();
        methodName = (String) ois.readObject();
        args = (String[]) ois.readObject();
        instance = ois.readObject();


        Class<?> clazz = Class.forName(className);
        Method method = clazz.getMethod(methodName, stringParamTypes(args.length));
        Object result = method.invoke(instance, (Object[]) args);

        ByteStream.toStream(client.getOutputStream(), String.valueOf(result));
    }

    private static byte[] readBytes(InputStream in) throws IOException {
        int len = ByteStream.toInt(in);
        byte[] data = new byte[len];
        int offset = 0;
        while (offset < len) {
            int read = in.read(data, offset, len - offset);
            if (read < 0) {
                throw new IOException("Unexpected end of stream");
            }
            offset += read;
        }
        return data;
    }

    private static Class<?>[] stringParamTypes(int count) {
        Class<?>[] types = new Class<?>[count];
        Arrays.fill(types, String.class);
        return types;
    }

    private static class ByteArrayClassLoader extends ClassLoader {
        public Class<?> defineClassFromBytes(String name, byte[] bytes) {
            return defineClass(name, bytes, 0, bytes.length);
        }
    }

}
