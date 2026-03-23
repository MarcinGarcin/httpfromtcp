import java.io.FileInputStream;
import java.io.IOException;

public class Main{
	public static void main(String[] args){
		try(FileInputStream input  = new FileInputStream("messages.txt")){
			byte[] buffer = new byte[8];
			int i;
			while((i = input.read(buffer)) != -1){
				String chunk = new String(buffer, 0, i);
				System.out.println("read: " + chunk);
			}
			
		}catch(IOException e){
			System.err.println(e.getMessage());
		}
		
	}
}
