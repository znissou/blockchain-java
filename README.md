# ⛓️ Java Blockchain Implementation

> A fully functional Bitcoin-inspired blockchain built in Java using the JADE multi-agent framework.  
> Developed as a mini-project for the **Advanced Distributed Algorithms (ALDA)** course at  
> Université Constantine 2 — Master 2, Distributed Systems & Networks (RSD).

---

## 📋 Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Key Concepts Implemented](#key-concepts-implemented)
- [Getting Started](#getting-started)
- [Running the Simulation](#running-the-simulation)
- [Usage — Node Tasks](#usage--node-tasks)
- [Class Reference](#class-reference)
- [Dependencies](#dependencies)
- [License](#license)

---

## Overview

This project implements a simplified but complete blockchain system inspired by Bitcoin's white paper  
(*Satoshi Nakamoto, 2009*). Each blockchain **node** is a JADE agent running in the same JVM,  
communicating via asynchronous ACL messages to simulate a peer-to-peer network.

Core features:

- **UTXO-based transactions** with inputs and outputs
- **Merkle tree** for cryptographic transaction fingerprinting
- **Proof-of-Work mining** with adjustable difficulty
- **RSA digital signatures** on transactions (2048-bit keys)
- **Chain validation** — detects tampering via hash linkage
- **Peer-to-peer broadcast** of blocks, transactions, and public keys
- **Swing GUI** per node displaying blockchain state, PoW progress, and logs

---

## Architecture

```
┌──────────────────────────────────────────────────────────┐
│                    JADE Platform (JVM)                   │
│                                                          │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐                │
│  │  Noeud1  │  │  Noeud2  │  │  Noeud3  │   ...          │
│  │ (Agent)  │  │ (Agent)  │  │ (Agent)  │                │
│  └────┬─────┘  └─────┬────┘  └──────┬───┘                │
│       │              │              │                    │
│       └──────────────┴──────────────┘                    │
│                 ACL Message Bus                          │
└──────────────────────────────────────────────────────────┘
```

Each node maintains:
- A **Wallet** (RSA key pair + token balance)
- A **Blockchain** (local copy of the full chain)
- A **current Block** being assembled / mined

---

## Project Structure

```
blockchain-java/
│
├── src/
│   └── blockchain/
│       ├── Input.java          # Transaction input (UTXO reference)
│       ├── Output.java         # Transaction output (new UTXO)
│       ├── Transaction.java    # Bitcoin-style transaction (inputs + outputs)
│       ├── Wallet.java         # RSA key pair + balance management
│       ├── MerkleTree.java     # Merkle Root computation (recursive SHA-256)
│       ├── Block.java          # Block structure + Proof-of-Work + hash
│       ├── Blockchain.java     # Chain management + integrity validation
│       ├── Gui.java            # Swing GUI for each node
│       ├── Noeuds.java         # JADE agent — P2P node with all 5 tasks
│       ├── A.java              # Application launcher (boots JADE + 6 nodes)
│       └── Test.java           # Standalone simulation (no JADE required)
│
├── libs/
│   ├── jade.jar                # JADE 4.x framework
│   └── guava-*.jar             # Google Guava (SHA-256 hashing)
│
└── README.md
```

---

## Key Concepts Implemented

### 🔗 Blockchain & Block Structure

Each block contains a **header** (index, version, timestamp, nonce, target,  
`hashPrevBlock`, `merkleRoot`) and a list of **transactions**.  
The `hashHeaderBlock` is the double-SHA-256 of the concatenated header — linking  
this block to the next and making the chain tamper-evident.

```
Block N-1                    Block N                     Block N+1
┌─────────────────┐         ┌─────────────────┐         ┌─────────────────┐
│ hashPrevBlock ──┼────────►│ hashPrevBlock ──┼────────►│ hashPrevBlock   │
│ merkleRoot      │         │ merkleRoot      │         │ merkleRoot      │
│ nonce           │         │ nonce           │         │ nonce           │
│ [transactions]  │         │ [transactions]  │         │ [transactions]  │
│ hashHeaderBlock │         │ hashHeaderBlock │         │ hashHeaderBlock │
└─────────────────┘         └─────────────────┘         └─────────────────┘
```

### 🌳 Merkle Tree

```
         Root
        /    \
     H(AB)  H(CD)
     /  \   /  \
   H(A) H(B) H(C) H(D)
    |    |    |    |
   Tx0  Tx1  Tx2  Tx3
```

The Merkle Root is the SHA-256 hash of pairs of transaction hashes, recursively  
combined up to a single root. It ensures that altering any single transaction  
invalidates the entire block.

### ⛏️ Proof of Work

```java
do {
    nonce++;
    hashHeaderBlock = sha256(sha256(concatHeader()));
} while (!hashHeaderBlock.startsWith("0".repeat(difficulty)));
```

The miner increments `nonce` until the block hash starts with `difficulty` zero  
hex characters. When a new block arrives from the network, difficulty increases by 1.

### 🔐 Digital Signatures

Each transaction is signed using **SHA256withRSA** before being broadcast:

```java
Signature sig = Signature.getInstance("SHA256withRSA");
sig.initSign(wallet.privateKey);
sig.update(tx.toHashString().getBytes());
byte[] signature = sig.sign();
```

---

## Getting Started

### Prerequisites

| Tool | Version |
|------|---------|
| Java JDK | 8 or higher |
| JADE | 4.5+ |
| Google Guava | 30+ |

### Setup

1. **Clone the repository**
   ```bash
   git clone https://github.com/your-username/blockchain-java.git
   cd blockchain-java
   ```

2. **Add dependencies** — place in the `libs/` folder:
   - `jade.jar` — download from [jade-project.gitlab.io](https://jade-project.gitlab.io/page/)
   - `guava-*.jar` — download from [mvnrepository.com/artifact/com.google.guava](https://mvnrepository.com/artifact/com.google.guava/guava)

3. **Compile**
   ```bash
   # Linux / macOS
   javac -cp "libs/jade.jar:libs/guava-31.0-jre.jar" -d out src/blockchain/*.java

   # Windows
   javac -cp "libs\jade.jar;libs\guava-31.0-jre.jar" -d out src\blockchain\*.java
   ```

---

## Running the Simulation

### Option A — Full JADE Network (6 Nodes with GUIs)

```bash
# Linux / macOS
java -cp "out:libs/jade.jar:libs/guava-31.0-jre.jar" blockchain.A

# Windows
java -cp "out;libs\jade.jar;libs\guava-31.0-jre.jar" blockchain.A
```

This launches 6 JADE agents (`Noeud1` … `Noeud6`), each with its own Swing GUI window.

### Option B — Standalone Test (No JADE Required)

```bash
# Linux / macOS
java -cp "out:libs/guava-31.0-jre.jar" blockchain.Test

# Windows
java -cp "out;libs\guava-31.0-jre.jar" blockchain.Test
```

Runs the full assessment scenario (Steps 1–10) and prints results to the console.

---

## Usage — Node Tasks

Each node GUI exposes **5 task buttons** matching the project specification:

| Button | Task | Description |
|--------|------|-------------|
| **1 · Create Transaction** | Task 1 | Creates a transaction transferring 4 tokens; adds it to the current block |
| **2 · Send Transaction** | Task 2 | Signs and broadcasts the transaction to all peers |
| **3 · Create Block** | Task 3 | Prepares a new block linked to the last chain block |
| **4 · Send Block** | Task 4 | Broadcasts the current block (with coinbase reward) to all peers |
| **5 · Mine Block** | Task 5 | Runs Proof-of-Work in a background thread; chains and broadcasts the mined block |
| **Share Public Key** | Setup | Broadcasts RSA public key to populate the peer directory |

---

## Class Reference

| Class | Responsibility |
|-------|---------------|
| `Input` | References a previous UTXO (transaction output) via hash + index + signature |
| `Output` | Defines a new UTXO: recipient address (public key hash) + amount |
| `Transaction` | Groups inputs and outputs; holds version, sender hash, timestamp |
| `Wallet` | Generates 2048-bit RSA key pair; manages token balance with credit/debit |
| `MerkleTree` | Static utility — computes Merkle Root via recursive SHA-256 pairing |
| `Block` | Full block: header fields + transactions + `proofOfWork()` + hash computation |
| `Blockchain` | Ordered chain of blocks; `addBlock()` validates and links; `isChainValid()` audits |
| `Gui` | Swing window per node — displays blockchain info, PoW status, logs, and action buttons |
| `Noeuds` | JADE agent — orchestrates wallet, blockchain, GUI, message sending/receiving, and all 5 tasks |
| `A` | Boots the JADE platform and spawns 6 `Noeuds` agents |
| `Test` | Standalone demo simulating the full assessment scenario without JADE |

---

## Dependencies

| Library | Purpose | License |
|---------|---------|---------|
| [JADE](https://jade-project.gitlab.io/page/) | Multi-agent platform — agents, ACL messaging, JADE GUI | LGPL 2 |
| [Google Guava](https://github.com/google/guava) | `Hashing.sha256()` — cryptographic hash utilities | Apache 2.0 |

---

## License

This project was developed for academic purposes at **Université Constantine 2**.  
Feel free to use it as a reference implementation for learning blockchain fundamentals.

---

> *"Bitcoin: A Peer-to-Peer Electronic Cash System"* — Satoshi Nakamoto (2009)
