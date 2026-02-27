package blockchain;

import jade.util.leap.Serializable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Represents a Bitcoin-like transaction containing a list of inputs (UTXOs consumed)
 * and outputs (UTXOs created).
 *
 * <p>A transaction proves ownership of inputs via digital signatures
 * and defines new outputs for recipients.</p>
 */
public class Transaction implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

    /** Auto-incrementing transaction ID counter */
    private static int lastId = 1;

    /** Protocol version */
    public int version;

    /** Unique identifier for this transaction */
    public int idTransaction;

    /** Public key hash of the sender */
    public int senderHash;

    /** Timestamp of transaction creation */
    public Date timestamp;

    /** List of inputs (UTXOs being spent) */
    public List<Input> inputs = new ArrayList<>();

    /** List of outputs (new UTXOs being created) */
    public List<Output> outputs = new ArrayList<>();

    /**
     * Creates a transaction with explicit version and sender hash.
     *
     * @param version    protocol version
     * @param senderHash sender's public key hash
     */
    public Transaction(int version, int senderHash) {
        this.version = version;
        this.idTransaction = lastId++;
        this.senderHash = senderHash;
        this.timestamp = new Date();
        System.out.println("[Transaction] Created Tx#" + idTransaction +
                           " at " + DATE_FORMAT.format(timestamp));
    }

    /**
     * Creates a default coinbase-style transaction (version=1, senderHash=0).
     */
    public Transaction() {
        this(1, 0);
    }

    /**
     * Adds an input to this transaction.
     *
     * @param input the Input (UTXO reference) to add
     */
    public void addInput(Input input) {
        inputs.add(input);
    }

    /**
     * Adds an output to this transaction.
     *
     * @param output the Output (new UTXO) to add
     */
    public void addOutput(Output output) {
        outputs.add(output);
    }

    /**
     * Computes the total value of all outputs in this transaction.
     *
     * @return sum of output values
     */
    public float getTotalOutputValue() {
        float total = 0;
        for (Output o : outputs) total += o.value;
        return total;
    }

    /**
     * Returns a compact string representation used when hashing.
     */
    public String toHashString() {
        return version + "" + idTransaction + "" + senderHash + "" + timestamp.getTime();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("┌─ Transaction #").append(idTransaction).append("\n");
        sb.append("│  Version   : ").append(version).append("\n");
        sb.append("│  Sender    : ").append(senderHash).append("\n");
        sb.append("│  Timestamp : ").append(DATE_FORMAT.format(timestamp)).append("\n");
        sb.append("│  Inputs    : ").append(inputs.size()).append("\n");
        for (Input i : inputs) sb.append("│    ").append(i).append("\n");
        sb.append("│  Outputs   : ").append(outputs.size()).append("\n");
        for (Output o : outputs) sb.append("│    ").append(o).append("\n");
        sb.append("└─────────────────────────────────");
        return sb.toString();
    }
}
