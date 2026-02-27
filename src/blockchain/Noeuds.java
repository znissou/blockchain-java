package blockchain;

import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.ParallelBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.UnreadableException;
import java.io.IOException;
import java.math.BigInteger;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.Signature;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * JADE Agent representing a Blockchain Network Node.
 *
 * <p>Each node:</p>
 * <ul>
 *   <li>Owns a {@link Wallet} with an RSA key pair and an initial token balance.</li>
 *   <li>Maintains a local copy of the {@link Blockchain}.</li>
 *   <li>Communicates with other nodes by sending/receiving serialized
 *       Java objects ({@link Block}, {@link Transaction}, {@link java.security.PublicKey})
 *       as JADE ACL message content.</li>
 *   <li>Supports five user-triggered tasks via the GUI action buttons.</li>
 * </ul>
 *
 * <p>Node names follow the convention {@code Noeud1} … {@code Noeud6}.</p>
 */
public class Noeuds extends Agent {

    private static final long serialVersionUID = 1L;

    /** Total number of nodes in the simulated network */
    private static final int NODE_COUNT = 6;

    /** Initial coin supply given to every new wallet */
    private static final double INITIAL_BALANCE = 12.0;

    // ── Node state ─────────────────────────────────────────────────────────────

    /** This node's name (e.g. "Noeud1") */
    public String sender;

    /** Map of peerName → Base64-encoded public key, populated via SendKey/BlockReceive */
    public Map<String, String> annuaire = new HashMap<>();

    /** This node's cryptographic wallet */
    public Wallet wallet;

    /** The block currently being constructed / mined */
    public Block currentBlock;

    /** Local copy of the blockchain */
    public Blockchain blockchain;

    /** Swing GUI for this node */
    private Gui ui;

    /** Current mining difficulty (number of leading zeros required) */
    private int difficulty = 2;

    // ─────────────────────────────────────────────────────────────────────────
    //  JADE lifecycle
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    protected void setup() {
        sender = getLocalName();
        ui     = new Gui();
        ui.setTitle(sender);
        ui.setVisible(true);

        // Create wallet
        try {
            wallet = new Wallet(INITIAL_BALANCE);
        } catch (NoSuchAlgorithmException e) {
            ui.log("ERROR: Could not create wallet — " + e.getMessage());
            e.printStackTrace();
            doDelete();
            return;
        }

        // Initialize blockchain & current block
        blockchain   = new Blockchain();
        currentBlock = new Block();
        currentBlock.miner = sender;

        ui.log("Node " + sender + " started. Wallet balance=" + wallet.balance);
        refreshBlockchainDisplay();

        // Register button listeners
        ui.btnSendKey.addActionListener(e         -> addBehaviour(new SendKey()));
        ui.btnSendBlock.addActionListener(e       -> addBehaviour(new SendBlock()));
        ui.btnCreateTransaction.addActionListener(e -> addBehaviour(new CreateTransaction()));
        ui.btnSendTransaction.addActionListener(e -> addBehaviour(new SendTransaction()));
        ui.btnCreateBlock.addActionListener(e     -> addBehaviour(new CreateBlock()));
        ui.btnMineBlock.addActionListener(e       -> addBehaviour(new MineBlock()));

        // Start background behaviours
        ParallelBehaviour parallel = new ParallelBehaviour();
        parallel.addSubBehaviour(new BlockReceive());
        addBehaviour(parallel);
    }

    @Override
    protected void takeDown() {
        ui.log("Node " + sender + " shutting down.");
        ui.dispose();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Helper: broadcast a serializable object to all other nodes
    // ─────────────────────────────────────────────────────────────────────────

    private void broadcast(java.io.Serializable payload) {
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.setLanguage("JavaSerialization");
        for (int i = 1; i <= NODE_COUNT; i++) {
            String peer = "Noeud" + i;
            if (!peer.equals(sender)) {
                msg.addReceiver(new AID(peer, AID.ISLOCALNAME));
            }
        }
        try {
            msg.setContentObject(payload);
            send(msg);
            ui.log("Broadcast sent: " + payload.getClass().getSimpleName());
        } catch (IOException e) {
            ui.log("ERROR: broadcast failed — " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Helper: refresh GUI panels
    // ─────────────────────────────────────────────────────────────────────────

    private void refreshBlockchainDisplay() {
        ui.txtBlockchainInfo.setText(blockchain.toString());
        ui.txtCurrentBlock.setText(currentBlock.toString());
        ui.txtBlocKeys.setText(annuaire.keySet().toString());
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Task 1 — Create Transaction
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Creates a simple transaction transferring 4 tokens to a recipient
     * and adds it to the current block.
     *
     * <p>Input: this node's coinbase (from wallet balance).<br>
     * Output: 4 tokens to recipient; change back to sender.</p>
     */
    private class CreateTransaction extends OneShotBehaviour {
        @Override
        public void action() {
            float amount = 4.0f;

            if (wallet.balance < amount) {
                ui.log("Insufficient funds to create transaction.");
                return;
            }

            Transaction tx = new Transaction(1, wallet.publicKey.hashCode());

            // Input — references this wallet's coinbase
            Input input = new Input(
                    MerkleTree.sha256(wallet.getPublicKeyBase64()),
                    0,
                    Base64.getEncoder().encodeToString(wallet.publicKey.getEncoded())
            );
            tx.addInput(input);

            // Output — transfer to a peer (use first peer in annuaire, or self if none)
            int recipientKey = annuaire.isEmpty()
                    ? wallet.publicKey.hashCode()
                    : annuaire.values().iterator().next().hashCode();
            tx.addOutput(new Output(amount, recipientKey));

            // Change output back to sender
            float change = (float) wallet.balance - amount;
            if (change > 0) {
                tx.addOutput(new Output(change, wallet.publicKey.hashCode()));
            }

            currentBlock.addTransaction(tx);
            wallet.debit(amount);

            ui.txtTransactionList.setText(tx.toString());
            ui.txtCurrentBlock.setText(currentBlock.toString());
            ui.log("Tx#" + tx.idTransaction + " created. Transferred " + amount + " tokens.");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Task 2 — Send Transaction
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Signs and broadcasts the latest transaction from the current block
     * to all peer nodes.
     */
    private class SendTransaction extends OneShotBehaviour {
        @Override
        public void action() {
            if (currentBlock.getTransactions().isEmpty()) {
                ui.log("No transactions to send.");
                return;
            }

            Transaction lastTx = currentBlock.getTransactions()
                    .values().stream().reduce((a, b) -> b).orElse(null);
            if (lastTx == null) return;

            // Sign the transaction hash with the private key
            try {
                Signature sig = Signature.getInstance("SHA256withRSA");
                sig.initSign(wallet.privateKey, new SecureRandom());
                sig.update(lastTx.toHashString().getBytes());
                byte[] signature = sig.sign();
                if (!lastTx.inputs.isEmpty()) {
                    lastTx.inputs.get(0).scriptSig =
                            Base64.getEncoder().encodeToString(signature);
                }
            } catch (Exception e) {
                ui.log("WARNING: Could not sign transaction — " + e.getMessage());
            }

            broadcast(lastTx);
            ui.log("Tx#" + lastTx.idTransaction + " broadcast to network.");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Task 3 — Create Block
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Prepares a new block linked to the last block in the chain.
     * The block is initialized with the current difficulty target
     * but not yet mined.
     */
    private class CreateBlock extends OneShotBehaviour {
        @Override
        public void action() {
            Block last = blockchain.getLastBlock();
            BigInteger prevHash;
            try {
                prevHash = new BigInteger(last.hashHeaderBlock, 16);
            } catch (NumberFormatException e) {
                prevHash = BigInteger.ZERO;
            }

            // Target: 2^(256-difficulty*4) — roughly matches leading-zero difficulty
            BigInteger target = BigInteger.ONE.shiftLeft(256 - difficulty * 4);

            currentBlock = new Block(blockchain.getLength(), 1.0f, 0, prevHash, target);
            currentBlock.miner = sender;

            ui.txtCurrentBlock.setText(currentBlock.toString());
            ui.log("New block created: Block#" + currentBlock.id);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Task 4 — Send Block
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Broadcasts the current block to all peer nodes.
     * Before sending, adds a coinbase transaction rewarding the miner.
     */
    private class SendBlock extends OneShotBehaviour {
        @Override
        public void action() {
            // Coinbase reward transaction
            Transaction coinbase = new Transaction(1, 0);
            coinbase.addOutput(new Output(50.0f, wallet.publicKey.hashCode()));
            currentBlock.addTransaction(coinbase);
            wallet.credit(50.0);

            broadcast(currentBlock);
            ui.log("Block#" + currentBlock.id + " broadcast to network. Coinbase +50 tokens.");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Task 5 — Mine Block (Proof of Work)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Mines the current block using Proof-of-Work in a background thread
     * so the GUI remains responsive. Once mined, the block is added to the
     * local chain and broadcast to peers.
     */
    private class MineBlock extends OneShotBehaviour {
        @Override
        public void action() {
            ui.log("Starting PoW mining with difficulty=" + difficulty + " ...");
            ui.txtProofOfWork.setText("Mining... difficulty=" + difficulty);

            // Run in a separate thread to avoid blocking JADE's event loop
            Thread miningThread = new Thread(() -> {
                currentBlock.proofOfWork(difficulty);
                String result = "Mined! nonce=" + currentBlock.nonce
                                + "  hash=" + currentBlock.hashHeaderBlock.substring(0, 20) + "...";

                try {
                    blockchain.addBlock(currentBlock);
                } catch (Exception e) {
                    ui.log("ERROR adding mined block: " + e.getMessage());
                    return;
                }

                addBehaviour(new SendBlock());

                javax.swing.SwingUtilities.invokeLater(() -> {
                    ui.txtProofOfWork.setText(result);
                    refreshBlockchainDisplay();
                    ui.log(result);
                });
            });
            miningThread.setDaemon(true);
            miningThread.start();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  SendKey — broadcast own public key to all peers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Broadcasts this node's RSA public key to all other nodes so they can
     * populate their peer directory ({@code annuaire}).
     */
    private class SendKey extends OneShotBehaviour {
        @Override
        public void action() {
            broadcast(wallet.publicKey);
            annuaire.put(sender, wallet.getPublicKeyBase64());
            ui.txtBlocKeys.setText(annuaire.keySet().toString());
            ui.log("Public key broadcast to network.");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  BlockReceive — cyclic behaviour: handles all incoming messages
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Cyclic behaviour that processes all inbound ACL messages.
     *
     * <p>Handles three payload types:</p>
     * <ul>
     *   <li>{@link java.security.PublicKey} — add peer to annuaire.</li>
     *   <li>{@link Transaction} — add to current block.</li>
     *   <li>{@link Block} — validate and chain to blockchain; raise difficulty.</li>
     * </ul>
     */
    private class BlockReceive extends CyclicBehaviour {

        @Override
        public void onStart() {
            ui.log("Listening for peer messages...");
        }

        @Override
        public void action() {
            ACLMessage msg = receive();
            if (msg == null) {
                block(); // suspend until a message arrives
                return;
            }

            String from = msg.getSender().getLocalName();
            try {
                Object payload = msg.getContentObject();

                if (payload instanceof java.security.PublicKey) {
                    handlePublicKey(from, (java.security.PublicKey) payload);

                } else if (payload instanceof Transaction) {
                    handleTransaction(from, (Transaction) payload);

                } else if (payload instanceof Block) {
                    handleBlock(from, (Block) payload);

                } else {
                    ui.log("Received unknown payload type from " + from);
                }

            } catch (UnreadableException e) {
                ui.log("ERROR reading message from " + from + ": " + e.getMessage());
            }
        }

        private void handlePublicKey(String from, java.security.PublicKey key) {
            String encoded = Base64.getEncoder().encodeToString(key.getEncoded());
            annuaire.put(from, encoded);
            ui.txtBlocKeys.setText(annuaire.toString());
            ui.log("Registered public key for " + from);
        }

        private void handleTransaction(String from, Transaction tx) {
            currentBlock.addTransaction(tx);
            ui.txtTransactionList.append("\n[from " + from + "] " + tx.idTransaction);
            ui.txtCurrentBlock.setText(currentBlock.toString());
            ui.log("Received Tx#" + tx.idTransaction + " from " + from);

            // Update wallet if any output is for us
            for (Output o : tx.outputs) {
                if (o.scriptPubKey == wallet.publicKey.hashCode() && !o.spent) {
                    wallet.credit(o.value);
                    o.markSpent();
                    ui.log("Credited " + o.value + " tokens to wallet. New balance=" + wallet.balance);
                }
            }
        }

        private void handleBlock(String from, Block receivedBlock) {
            ui.log("Received Block#" + receivedBlock.id + " from " + from);
            try {
                blockchain.addBlock(receivedBlock);
                // Per spec: when a new block arrives, increase difficulty
                difficulty++;
                ui.log("Block chained. New difficulty=" + difficulty);
                refreshBlockchainDisplay();
            } catch (IllegalArgumentException e) {
                ui.log("Invalid block rejected from " + from + ": " + e.getMessage());
            }
        }
    }
}
