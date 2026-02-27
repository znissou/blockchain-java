package blockchain;

import jade.util.leap.Serializable;

/**
 * Represents a transaction input in the UTXO model.
 * Each input references a previous transaction output (UTXO).
 */
public class Input implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Hash of the referenced previous transaction */
    public String prevTransactionHash;

    /** Index of the output in the previous transaction */
    public int outputIndex;

    /** Signature script (scriptSig) — proves ownership of the referenced UTXO */
    public String scriptSig;

    /** Sequence number (used for transaction replacement / locktime) */
    public int sequence;

    /**
     * Constructs an Input referencing a previous transaction output.
     *
     * @param prevTransactionHash SHA-256 hash of the previous transaction
     * @param outputIndex         index of the referenced output
     * @param scriptSig           digital signature proving UTXO ownership
     */
    public Input(String prevTransactionHash, int outputIndex, String scriptSig) {
        this.prevTransactionHash = prevTransactionHash;
        this.outputIndex = outputIndex;
        this.scriptSig = scriptSig;
        this.sequence = 0xFFFFFFFF; // default sequence
    }

    @Override
    public String toString() {
        return "Input{prevTxHash='" + prevTransactionHash + "'," +
               " outIdx=" + outputIndex +
               ", scriptSig='" + scriptSig + "'," +
               " seq=" + sequence + "}";
    }
}
