import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class Main {
        public static void main(String[] args) {
                try (FileInputStream input = new FileInputStream("messages.txt")) {
			BlockingQueue<String> idk = getLinesQueue(input);
			System.out.println(idk.toString());
			
                } catch (Exception e) {
                        System.err.println(e.getMessage());
                }
        }
	public static BlockingQueue<String> getLinesQueue(InputStream in) throws InterruptedException{
		BlockingQueue<String> data = new LinkedBlockingQueue<String>();

		Thread reader = new Thread(() -> {
			try{
				byte[] buffer = new byte[8];
						int i;
						String currentLine = "";

						while ((i = in.read(buffer)) != -1) {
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
						if (!currentLine.isEmpty()){
							data.put(currentLine);
						}
			}catch(IOException e){
				System.err.println(e.getMessage());
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
	});
		reader.start();
		return data;
	}
}
	

