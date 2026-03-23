import java.io.FileInputStream;
import java.io.IOException;

public class Main {
        public static void main(String[] args) {
                try (FileInputStream input = new FileInputStream("messages.txt")) {
                        byte[] buffer = new byte[8];
                        int i;
                        String currentLine = "";

                        while ((i = input.read(buffer)) != -1) {
                                String chunk = new String(buffer, 0, i);
                                String[] parts = chunk.split("\n", -1);

                                if (parts.length == 1) {
                                        currentLine = currentLine + parts[0];
                                } else if (parts.length > 1) {
                                        for (int j = 0; j < parts.length - 1; j++) {
                                                currentLine = currentLine + parts[j];
                                                System.out.printf("read: %s\n", currentLine);
                                                currentLine = "";
                                        }
                                        currentLine = currentLine + parts[parts.length - 1];
                                }
                        }
                        
                        if (!currentLine.isEmpty()) {
                                System.out.printf("read: %s\n", currentLine);
                        }

                } catch (IOException e) {
                        System.err.println(e.getMessage());
                }
        }
}
