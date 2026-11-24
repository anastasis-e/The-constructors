package gr.aueb.dmst.constructors.elevator.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CentralClient and EvaluationClient.
 */
public class ClientsTest {

    @Test
    public void testClientsInstantiation() {
        JsonSender sender = new JsonSender();
        CentralClient centralClient = new CentralClient("http://localhost:8080", sender);
        EvaluationClient evalClient = new EvaluationClient("http://localhost:8081", sender);

        assertNotNull(centralClient, "CentralClient should be initialized");
        assertNotNull(evalClient, "EvaluationClient should be initialized");
    }
}
