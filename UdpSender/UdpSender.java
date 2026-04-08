import java.io.IOException;
import java.util.Scanner;
import java.net.InetAddress;
import java.net.DatagramSocket;
import java.net.DatagramPacket;

public class UdpSender{
	private static final int port = 42069;
	
	public static void main(String[] args){
		try(
			DatagramSocket socket = new DatagramSocket();

			Scanner input = new Scanner(System.in);			
		){
			InetAddress address = InetAddress.getByName("localhost");
			startTransmiting(address, socket, input);
		}catch(Exception e){
			System.err.println(e.getMessage());
		}
	}
	
	private static void startTransmiting(InetAddress address, DatagramSocket socket, Scanner input) throws IOException{
		while(true){
			byte[] data = input.next().getBytes();
			DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
			socket.send(packet);
		}
	}













}
