package blockchain;

import jade.util.leap.Serializable;
import java.security.*;

/**
 * Represents a blockchain wallet that holds an RSA key pair and a token balance.
 *
 * <p>The wallet generates a 2048-bit RSA key pair on creation.
 * The public key acts as the node's address on the network.
 * The private key is used to sign transactions.</p>
 */
public class Wallet implements Serializable {

    private static final long serialVersionUID = 1L;

    /** RSA private key — used to sign transactions */
    public PrivateKey privateKey;

    /** RSA public key — used as the node's address */
    public PublicKey publicKey;

    /** Current token balance in this wallet */
    public double balance;

    /**
     * Creates a new wallet with the given initial balance and a freshly
     * generated 2048-bit RSA key pair.
     *
     * @param initialBalance the starting token balance
     * @throws NoSuchAlgorithmException if RSA is unavailable (should never happen on standard JVMs)
     */
    public Wallet(double initialBalance) throws NoSuchAlgorithmException {
        this.balance = initialBalance;
        KeyPairGenerator keyGenerator = KeyPairGenerator.getInstance("RSA");
        keyGenerator.initialize(2048, new SecureRandom());
        KeyPair pair = keyGenerator.generateKeyPair();
        this.privateKey = pair.getPrivate();
        this.publicKey  = pair.getPublic();
        System.out.println("[Wallet] New wallet created. Balance=" + balance);
    }

    /**
     * Adds the given amount to the wallet balance (e.g. receiving funds).
     *
     * @param amount value to credit
     */
    public void credit(double amount) {
        this.balance += amount;
    }

    /**
     * Deducts the given amount from the wallet balance (e.g. sending funds).
     *
     * @param amount value to debit
     * @throws IllegalArgumentException if funds are insufficient
     */
    public void debit(double amount) {
        if (amount > balance) {
            throw new IllegalArgumentException("Insufficient funds: balance=" + balance + ", requested=" + amount);
        }
        this.balance -= amount;
    }

    /**
     * Returns a Base64-encoded representation of the public key.
     */
    public String getPublicKeyBase64() {
        return java.util.Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }

    @Override
    public String toString() {
        return "Wallet{balance=" + balance +
               ", publicKey=" + getPublicKeyBase64().substring(0, 16) + "...}";
    }
}
