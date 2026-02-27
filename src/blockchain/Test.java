package blockchain;

import java.math.BigInteger;
import java.security.NoSuchAlgorithmException;

/**
 * Standalone simulation that exercises the full blockchain implementation
 * without JADE — useful for quick functional testing.
 *
 * <p>Scenario (mirrors the project specification assessment tasks):</p>
 * <ol>
 *   <li>Create a wallet for Node A (12 tokens coinbase).</li>
 *   <li>Create wallet for Node B (0 tokens).</li>
 *   <li>Node A creates transaction Tx1: transfer 4 tokens to Node B.</li>
 *   <li>Print Tx1 and wallet balances.</li>
 *   <li>Node B (winner of distributed consensus) creates a block and adds Tx1.</li>
 *   <li>Compute Merkle Root and block hash.</li>
 *   <li>Mine the block (PoW difficulty=3).</li>
 *   <li>Chain the block to the blockchain.</li>
 *   <li>Print the full blockchain.</li>
 *   <li>Validate chain integrity.</li>
 * </ol>
 */
public class Test {

    public static void main(String[] args) throws NoSuchAlgorithmException {

        System.out.println("=== Blockchain Simulation — ALDA Mini-Project ===\n");

        // ── Step 1 & 2: Wallets ───────────────────────────────────────────────
        Wallet walletA = new Wallet(12.0);
        Wallet walletB = new Wallet(0.0);
        System.out.println("WalletA: " + walletA);
        System.out.println("WalletB: " + walletB);

        // ── Step 3: Create Tx1 ────────────────────────────────────────────────
        Transaction tx1 = new Transaction(1, walletA.publicKey.hashCode());

        Input input = new Input(
                MerkleTree.sha256(walletA.getPublicKeyBase64()),
                0,
                java.util.Base64.getEncoder().encodeToString(walletA.publicKey.getEncoded())
        );
        tx1.addInput(input);
        tx1.addOutput(new Output(4.0f,  walletB.publicKey.hashCode()));  // 4 to B
        tx1.addOutput(new Output(8.0f,  walletA.publicKey.hashCode()));  // 8 change to A

        walletA.debit(4.0);
        walletB.credit(4.0);

        // ── Step 4: Display Tx1 and balances ──────────────────────────────────
        System.out.println("\n--- Transaction Tx1 ---");
        System.out.println(tx1);
        System.out.printf("Balance A: %.1f tokens%n", walletA.balance);
        System.out.printf("Balance B: %.1f tokens%n", walletB.balance);

        // ── Step 5 & 6: Create block and add Tx1 ─────────────────────────────
        Blockchain blockchain = new Blockchain();

        Block block = new Block(
                blockchain.getLength(), 1.0f, 0,
                new BigInteger(blockchain.getLastBlock().hashHeaderBlock, 16),
                BigInteger.ONE.shiftLeft(244)   // target ~ difficulty 3
        );
        block.miner = "NoeudB";
        block.addTransaction(tx1);

        System.out.println("\n--- Block before mining ---");
        System.out.println(block);

        // ── Step 7: Proof of Work (difficulty=3) ──────────────────────────────
        System.out.println("\n--- Proof of Work (difficulty=3) ---");
        block.proofOfWork(3);

        // ── Step 8: Chain block ───────────────────────────────────────────────
        blockchain.addBlock(block);

        // ── Step 9: Print blockchain ──────────────────────────────────────────
        System.out.println("\n--- Final Blockchain ---");
        System.out.println(blockchain);

        // ── Step 10: Validate chain ───────────────────────────────────────────
        boolean valid = blockchain.isChainValid();
        System.out.println("\nChain integrity: " + (valid ? "✓ VALID" : "✗ TAMPERED"));

        // ── Bonus: Tamper test ────────────────────────────────────────────────
        System.out.println("\n--- Tamper Test ---");
        block.nonce = 999999; // Manually corrupt the block
        boolean afterTamper = blockchain.isChainValid();
        System.out.println("Chain integrity after tampering: " + (afterTamper ? "✓ VALID" : "✗ TAMPERED (expected)"));
    }
}
