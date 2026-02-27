package blockchain;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;

/**
 * Graphical User Interface for a Blockchain Node.
 *
 * <p>Displays blockchain information, the current block state, proof-of-work
 * progress, a transaction list, log output, and action buttons corresponding
 * to the five node tasks defined in the project specification.</p>
 */
public class Gui extends JFrame {

    private static final long serialVersionUID = 1L;

    // ── Info panels ────────────────────────────────────────────────────────────
    public JTextArea txtBlockchainInfo  = new JTextArea(4, 30);
    public JTextArea txtCurrentBlock    = new JTextArea(4, 30);
    public JTextArea txtProofOfWork     = new JTextArea(3, 30);
    public JTextArea txtTransactionList = new JTextArea(5, 30);
    public JTextArea txtLogs            = new JTextArea(6, 30);
    public JTextArea txtBlocKeys        = new JTextArea(3, 30);

    // ── Action buttons ─────────────────────────────────────────────────────────
    public JButton btnCreateTransaction = new JButton("1 · Create Transaction");
    public JButton btnSendTransaction   = new JButton("2 · Send Transaction");
    public JButton btnCreateBlock       = new JButton("3 · Create Block");
    public JButton btnSendBlock         = new JButton("4 · Send Block");
    public JButton btnMineBlock         = new JButton("5 · Mine Block");
    public JButton btnSendKey           = new JButton("Share Public Key");

    /**
     * Builds and lays out all GUI components.
     */
    public Gui() {
        super("Blockchain Node");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        setMinimumSize(new Dimension(720, 600));

        add(buildInfoPanel(),   BorderLayout.CENTER);
        add(buildButtonPanel(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Panel builders
    // ─────────────────────────────────────────────────────────────────────────

    private JPanel buildInfoPanel() {
        JPanel panel = new JPanel(new GridLayout(3, 2, 6, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));

        panel.add(titledScrollPane(txtBlockchainInfo,  "Blockchain Info"));
        panel.add(titledScrollPane(txtCurrentBlock,    "Current Block"));
        panel.add(titledScrollPane(txtProofOfWork,     "Proof of Work"));
        panel.add(titledScrollPane(txtTransactionList, "Transaction List"));
        panel.add(titledScrollPane(txtLogs,            "Logs"));
        panel.add(titledScrollPane(txtBlocKeys,        "Known Peer Keys"));

        makeReadOnly(txtBlockchainInfo, txtCurrentBlock, txtProofOfWork,
                     txtTransactionList, txtLogs, txtBlocKeys);
        return panel;
    }

    private JPanel buildButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        panel.add(btnCreateTransaction);
        panel.add(btnSendTransaction);
        panel.add(btnCreateBlock);
        panel.add(btnSendBlock);
        panel.add(btnMineBlock);
        panel.add(btnSendKey);
        return panel;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private JScrollPane titledScrollPane(JTextArea area, String title) {
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        area.setLineWrap(true);
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), title,
                TitledBorder.LEFT, TitledBorder.TOP));
        return sp;
    }

    private void makeReadOnly(JTextArea... areas) {
        for (JTextArea a : areas) a.setEditable(false);
    }

    /**
     * Appends a timestamped log message to the Logs panel (thread-safe).
     *
     * @param message the message to append
     */
    public void log(String message) {
        SwingUtilities.invokeLater(() -> {
            txtLogs.append("[" + new java.util.Date() + "] " + message + "\n");
            txtLogs.setCaretPosition(txtLogs.getDocument().getLength());
        });
    }
}
