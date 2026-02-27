package blockchain;

import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;
import jade.wrapper.StaleProxyException;

/**
 * Application entry point — boots a JADE platform and launches all
 * six blockchain nodes in a single JVM.
 *
 * <p>This is the simplest way to run the simulation without a separate
 * JADE main container process. For a distributed deployment across
 * multiple machines, launch a JADE main-container on one host and
 * peripheral containers on the others.</p>
 *
 * <h3>Usage</h3>
 * <pre>
 *   javac -cp .;jade.jar;guava.jar blockchain/*.java
 *   java  -cp .;jade.jar;guava.jar blockchain.A
 * </pre>
 */
public class A {

    /**
     * Number of blockchain nodes to spawn.
     */
    private static final int NODE_COUNT = 6;

    public static void main(String[] args) throws StaleProxyException, InterruptedException {
        // Boot JADE runtime
        Runtime rt = Runtime.instance();
        rt.setCloseVM(true);

        // Create the main container (includes JADE GUI by default)
        ProfileImpl profile = new ProfileImpl();
        profile.setParameter(ProfileImpl.GUI, "true");
        AgentContainer mainContainer = rt.createMainContainer(profile);

        // Launch NODE_COUNT Noeuds agents
        AgentController[] controllers = new AgentController[NODE_COUNT];
        for (int i = 1; i <= NODE_COUNT; i++) {
            String agentName = "Noeud" + i;
            controllers[i - 1] = mainContainer.createNewAgent(
                    agentName, Noeuds.class.getName(), new Object[0]);
            System.out.println("[Launcher] Created agent: " + agentName);
        }

        // Start all agents with a short stagger to avoid race conditions
        for (AgentController ac : controllers) {
            ac.start();
            Thread.sleep(200);
        }

        System.out.println("[Launcher] All " + NODE_COUNT + " nodes started.");
    }
}
