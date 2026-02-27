package blockchain;

import com.google.common.hash.Hashing;
import jade.util.leap.Serializable;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a single block in the blockchain.
 *
 * <p>Each block contains:</p>
 * <ul>
 *   <li><b>Header</b>: index, version, timestamp, nonce, target, hashPrevBlock, merkleRoot.</li>
 *   <li><b>Data</b>: a map of {@link Transaction} objects.</li>
 *   <li><b>hashHeaderBlock</b>: double-SHA-256 of the header — links this block to the next.</li>
 * </ul>
 *
 * <p>Mining is performed via Proof-of-Work (PoW): the nonce is incremented until
 * {@code hashHeaderBlock} starts with {@code difficulty} zero characters.</p>
 */
public class Block implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

    /** Auto-incrementing block ID */
    private static int lastId = 1;

    // ── Header fields ──────────────────────────────────────────────────────────

    /** Unique sequential block identifier */
    public int id;

    /** Block position in the chain (same as id for a linear chain) */
    public int index;

    /** Protocol version */
    public float version;

    /** Creation timestamp */
    public Date timestamp;

    /**
     * SHA-256 hash of the previous block header.
     * Ensures immutability and ordering of the chain.
     */
    public BigInteger hashPrevBlock;

    /**
     * Proof-of-Work target.
     * The block hash must be numerically less than this value.
     */
    public BigInteger target;

    /** Proof-of-Work counter incremented during mining */
    public int nonce;

    /**
     * Merkle Root — cryptographic fingerprint of all transactions
     * in this block. Computed via {@link MerkleTree}.
     */
    public String merkleRoot;

    // ── Block hash ────────────────────────────────────────────────────────────

    /**
     * Double-SHA-256 of the concatenated header fields.
     * Used to chain this block to the next block.
     */
    public String hashHeaderBlock;

    // ── Data ─────────────────────────────────────────────────────────────────

    /** Map of transactions included in this block (txId → Transaction) */
    private Map<Integer, Transaction> transactions = new HashMap<>();

    /** Name/address of the miner who created this block */
    public String miner;

    // ─────────────────────────────────────────────────────────────────────────
    //  Constructors
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Creates a block with explicit header values (used when reconstructing
     * a received block or creating the genesis block).
     *
     * @param index         block position in the chain
     * @param version       protocol version
     * @param nonce         proof-of-work counter starting value
     * @param hashPrevBlock hash of the previous block (256-bit BigInteger)
     * @param target        proof-of-work difficulty target
     */
    public Block(int index, float version, int nonce,
                 BigInteger hashPrevBlock, BigInteger target) {
        this.id            = lastId++;
        this.index         = index;
        this.version       = version;
        this.timestamp     = new Date();
        this.nonce         = nonce;
        this.hashPrevBlock = hashPrevBlock;
        this.target        = target;
        this.merkleRoot    = "";
        this.hashHeaderBlock = computeHash();
        System.out.println("[Block] Created Block#" + id + " hash=" + hashHeaderBlock);
    }

    /**
     * Creates a default genesis-like block with maximum target (easiest difficulty).
     */
    public Block() {
        this(1, 1.0f, 0,
             BigInteger.ONE.shiftLeft(256).subtract(BigInteger.ONE),
             BigInteger.ONE.shiftLeft(256).subtract(BigInteger.ONE));
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Hashing helpers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Concatenates all header fields into a single string for hashing.
     *
     * @return concatenated header string
     */
    public String concatHeader() {
        return version + "" + timestamp.getTime() + nonce + target + hashPrevBlock + merkleRoot;
    }

    /**
     * Computes the double-SHA-256 of the block header.
     *
     * @return hex-encoded hash string
     */
    public String computeHash() {
        return sha256(sha256(concatHeader()));
    }

    /**
     * Computes SHA-256 of the given string.
     *
     * @param input source string
     * @return lowercase hex digest
     */
    public String sha256(String input) {
        return Hashing.sha256()
                      .hashString(input, StandardCharsets.UTF_8)
                      .toString();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Transaction management
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Adds a transaction to this block and recomputes the Merkle Root
     * and block hash.
     *
     * @param transaction the transaction to include
     */
    public void addTransaction(Transaction transaction) {
        transactions.put(transaction.idTransaction, transaction);
        updateMerkleAndHash();
        System.out.println("[Block#" + id + "] Added Tx#" + transaction.idTransaction
                           + "  merkleRoot=" + merkleRoot);
    }

    /**
     * Creates a generic transaction, adds it to this block, and returns it.
     *
     * @return the newly generated transaction
     */
    public Transaction generateTransaction() {
        Transaction tx = new Transaction();
        addTransaction(tx);
        return tx;
    }

    /**
     * Returns an unmodifiable view of all transactions in this block.
     */
    public Map<Integer, Transaction> getTransactions() {
        return java.util.Collections.unmodifiableMap(transactions);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Merkle Root update
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Recomputes the Merkle Root from the current transaction set
     * and refreshes the block hash.
     */
    private void updateMerkleAndHash() {
        this.merkleRoot      = MerkleTree.computeRoot(transactions);
        this.hashHeaderBlock = computeHash();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Proof of Work
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Mines this block using Proof-of-Work.
     *
     * <p>Iteratively increments the nonce and recomputes the block hash until
     * the hash starts with {@code difficulty} zero characters (hex prefix).</p>
     *
     * <p>Mining can be interrupted by setting the {@code interrupted} flag
     * (used when a new block arrives from the network).</p>
     *
     * @param difficulty number of leading zeros required in the hash
     */
    public void proofOfWork(int difficulty) {
        String target = "0".repeat(difficulty);
        System.out.println("[PoW] Mining Block#" + id + " with difficulty=" + difficulty + " ...");
        long startTime = System.currentTimeMillis();
        nonce = 0;

        do {
            nonce++;
            hashHeaderBlock = computeHash();
        } while (!hashHeaderBlock.substring(0, difficulty).equals(target));

        long elapsed = System.currentTimeMillis() - startTime;
        System.out.println("[PoW] Block#" + id + " mined!  nonce=" + nonce
                           + "  hash=" + hashHeaderBlock
                           + "  time=" + elapsed + "ms");
    }

    /**
     * Creates and returns the Genesis Block — the very first block in the chain.
     * It has no previous block (hashPrevBlock = all zeros).
     *
     * @return the genesis block, already "mined" with difficulty 1
     */
    public static Block firstBlockCreation() {
        Block genesis = new Block(0, 1.0f, 0, BigInteger.ZERO,
                                  BigInteger.ONE.shiftLeft(256).subtract(BigInteger.ONE));
        genesis.miner = "GENESIS";
        genesis.proofOfWork(1);
        System.out.println("[Block] Genesis block created: " + genesis.hashHeaderBlock);
        return genesis;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  toString
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public String toString() {
        return "Block{" +
               "id=" + id +
               ", index=" + index +
               ", version=" + version +
               ", nonce=" + nonce +
               ", txCount=" + transactions.size() +
               ", merkleRoot='" + (merkleRoot.length() > 16 ? merkleRoot.substring(0, 16) + "..." : merkleRoot) + "'" +
               ", hash='" + (hashHeaderBlock.length() > 16 ? hashHeaderBlock.substring(0, 16) + "..." : hashHeaderBlock) + "'" +
               ", timestamp=" + DATE_FORMAT.format(timestamp) +
               "}";
    }
}
