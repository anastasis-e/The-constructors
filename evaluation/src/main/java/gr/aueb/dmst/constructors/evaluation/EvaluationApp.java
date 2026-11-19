package gr.aueb.dmst.constructors.evaluation;

import gr.aueb.dmst.constructors.evaluation.api.EvaluationServer;
import java.io.IOException;

public class EvaluationApp {
public static void main(String[] args) {
    int port = 8083;
    if (args.length > 0) {
        port=Integer.parseInt(args[0]);
    }
     EvaluationServer server = new EvaluationServer(port);

     try {
        server.start();
        System.out.println("Evaluation server started on port:" + port);
     } catch (IOException e) {
        System.out.println("Failed to start server: " + e.getMessage()); 
     }
    }
}