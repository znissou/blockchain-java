package blockchain;

import com.google.common.hash.Hashing;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Computes the Merkle Root of a set of transactions.
 *
 * <p>A Merkle tree is a binary hash tree where:
 * <ul>
 *   <li>Leaf nodes are SHA-256 hashes of individual transactions.</li>
 *   <li>Each parent node is the SHA-256 hash of the concatenation of its two children.</li>
 *   <li>If the number of nodes at a level is odd, the last node is duplicated.</li>
 * </ul>
 * The root of the tree (Merkle Root) is a compact cryptographic fingerprint of
 * all transactions in the block, ensuring they cannot be tampered with.</p>
 */
public class MerkleTree {

    private MerkleTree() {}

    /**
     * Computes the Merkle Root from a map of transactions.
     *
     * @param transactions map of transactionId → Transaction
     * @return hex-encoded Merkle Root string, or empty string if map is empty
     */
    public static String computeRoot(Map<Integer, Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) return "";

        List<String> hashes = new ArrayList<>();
        for (Transaction tx : transactions.values()) {
            hashes.add(sha256(sha256(tx.toHashString())));
        }
        return buildTree(hashes);
    }

    /**
     * Recursively builds the Merkle tree and returns the root hash.
     *
     * @param hashes list of hashes at the current tree level
     * @return single root hash string
     */
    private static String buildTree(List<String> hashes) {
        if (hashes.size() == 1) return hashes.get(0);

        // Duplicate last hash if odd number of elements
        if (hashes.size() % 2 != 0) {
            hashes.add(hashes.get(hashes.size() - 1));
        }

        List<String> parentHashes = new ArrayList<>();
        for (int i = 0; i < hashes.size(); i += 2) {
            parentHashes.add(sha256(hashes.get(i) + hashes.get(i + 1)));
        }
        return buildTree(parentHashes);
    }

    /**
     * Computes a SHA-256 hash of the input string.
     *
     * @param input the string to hash
     * @return lowercase hex-encoded SHA-256 digest
     */
    public static String sha256(String input) {
        return Hashing.sha256()
                      .hashString(input, StandardCharsets.UTF_8)
                      .toString();
    }
}
