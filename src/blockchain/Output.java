package blockchain;

import jade.util.leap.Serializable;

/**
 * Represents a transaction output (UTXO — Unspent Transaction Output).
 * Defines the amount transferred and the recipient's public-key address.
 */
public class Output implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Amount to transfer (in tokens) */
    public float value;

    /** Recipient's public key used as address (scriptPubKey) */
    public int scriptPubKey;

    /** Whether this output has been spent */
    public boolean spent;

    /**
     * Constructs an Output with the given value and recipient address.
     *
     * @param value       amount of tokens to transfer
     * @param scriptPubKey recipient's public key identifier
     */
    public Output(float value, int scriptPubKey) {
        this.value = value;
        this.scriptPubKey = scriptPubKey;
        this.spent = false;
    }

    /**
     * Marks this output as spent (consumed as an input in another transaction).
     */
    public void markSpent() {
        this.spent = true;
    }

    /**
     * Returns the total value of this output if it is unspent; 0 otherwise.
     */
    public float getUnspentValue() {
        return spent ? 0 : value;
    }

    @Override
    public String toString() {
        return "Output{value=" + value +
               ", scriptPubKey=" + scriptPubKey +
               ", spent=" + spent + "}";
    }
}
