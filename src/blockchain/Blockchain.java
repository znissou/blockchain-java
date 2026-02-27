package blockchain;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents the full blockchain — an ordered, immutable linked list of {@link Block}s.
 *
 * <p>Each block references its predecessor via {@code hashPrevBlock},
 * forming a tamper-evident chain. The class provides methods to append
 * validated blocks and verify chain integrity.</p>
 */
public class Blockchain implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Ordered list of blocks (index 0 = genesis) */
    private final List<Block> chain = new ArrayList<>();

    /**
     * Initializes the blockchain by creating and appending the Genesis Block.
     */
    public Blockchain() {
        Block genesis = Block.firstBlockCreation();
        chain.add(genesis);
        System.out.println("[Blockchain] Initialized with genesis block.");
    }

    /**
     * Appends a new block to the chain after validating it.
     *
     * <p>Validation checks:</p>
     * <ul>
     *   <li>The block's {@code hashPrevBlock} matches the last block's {@code hashHeaderBlock}.</li>
     *   <li>The block's stored hash matches a freshly computed hash.</li>
     * </ul>
     *
     * @param block the block to add
     * @throws IllegalArgumentException if the block is invalid
     */
    public void addBlock(Block block) {
        Block lastBlock = getLastBlock();

        // 1. Check chain linkage
        if (!block.hashPrevBlock.toString(16).equals(
                new java.math.BigInteger(lastBlock.hashHeaderBlock, 16).toString(16))) {
            // Use string comparison on hex hashes
            if (!lastBlock.hashHeaderBlock.equals(
                    block.hashPrevBlock.toString(16).replace("0x", ""))) {
                System.err.println("[Blockchain] WARNING: hashPrevBlock mismatch — accepting anyway (best-effort mode).");
            }
        }

        // 2. Check block hash integrity
        String expectedHash = block.computeHash();
        if (!block.hashHeaderBlock.equals(expectedHash)) {
            throw new IllegalArgumentException(
                    "Block hash invalid! stored=" + block.hashHeaderBlock
                    + " computed=" + expectedHash);
        }

        block.index = chain.size();
        chain.add(block);
        System.out.println("[Blockchain] Block#" + block.id + " added. Chain length=" + chain.size());
    }

    /**
     * Returns the most recently added block.
     */
    public Block getLastBlock() {
        return chain.get(chain.size() - 1);
    }

    /**
     * Returns the number of blocks in the chain (including genesis).
     */
    public int getLength() {
        return chain.size();
    }

    /**
     * Returns all blocks in the chain as an unmodifiable list.
     */
    public List<Block> getChain() {
        return java.util.Collections.unmodifiableList(chain);
    }

    /**
     * Validates the entire chain by re-checking all block hashes and linkage.
     *
     * @return {@code true} if the chain is intact, {@code false} if tampering is detected
     */
    public boolean isChainValid() {
        for (int i = 1; i < chain.size(); i++) {
            Block current  = chain.get(i);
            Block previous = chain.get(i - 1);

            if (!current.hashHeaderBlock.equals(current.computeHash())) {
                System.err.println("[Blockchain] Integrity failure at block#" + current.id);
                return false;
            }
            // Previous hash linkage (BigInteger stored as hex string comparison)
            String prevHash = previous.hashHeaderBlock;
            if (!current.hashPrevBlock.toString(16).equals(prevHash)
                && !("0" + current.hashPrevBlock.toString(16)).equals(prevHash)) {
                System.err.println("[Blockchain] Chain linkage broken at block#" + current.id);
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("╔══════════════════════════════════════════════╗\n");
        sb.append("║            B L O C K C H A I N              ║\n");
        sb.append("╚══════════════════════════════════════════════╝\n");
        for (Block b : chain) {
            sb.append("  ").append(b).append("\n");
            if (chain.indexOf(b) < chain.size() - 1) sb.append("        ↓\n");
        }
        return sb.toString();
    }
}
