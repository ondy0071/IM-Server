package utb.fai;

import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class App {
	public static void main(String[] args) {
		int port = 33000, max_conn = 2;

		if (args.length > 0) {
			if (args[0].startsWith("--help")) {
				System.out.printf("Pouziti: Server [PORT] [MAX_CONNECTIONS]\n" +
						"Pokud neni PORT specifikovan, pouzije se defaultni port %d\n" +
						"Pokud neni MAX_CONNECTIONS specifikovan, pouzije se defaultni pocet=%d\n", port, max_conn);
				return;
			}
			try {
				port = Integer.decode(args[0]);
			} catch (NumberFormatException e) {
				System.err.printf("Argument %s neni integer, pouziji se defaultni hodnoty\n", args[0]);
			}
			if (args.length > 1) {
				try {
					max_conn = Integer.decode(args[1]);
				} catch (NumberFormatException e) {
					System.err.printf("Argument %s neni integer, pouziji se defaultni hodnoty\n", args[1]);
				}
			}
		}

		System.out.printf("IM server listening on port %d, maximum nr. of connections=%d...\n", port, max_conn);
		ExecutorService pool = Executors.newCachedThreadPool();
		ActiveHandlers activeHandlers = new ActiveHandlers();

		try (ServerSocket sSocket = new ServerSocket(port)) {
			while (!pool.isShutdown()) {
				Socket clientSocket = sSocket.accept();
				clientSocket.setKeepAlive(true);
				SocketHandler handler = new SocketHandler(clientSocket, activeHandlers);
				pool.execute(handler.inputHandler);
				pool.execute(handler.outputHandler);
			}
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			pool.shutdown();
			try {
				if (!pool.awaitTermination(60, TimeUnit.SECONDS)) {
					pool.shutdownNow();
				}
			} catch (InterruptedException ie) {
				pool.shutdownNow();
				Thread.currentThread().interrupt();
			}
		}
	}
}