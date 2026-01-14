package com.javafx.auth.service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Stream;

import com.javafx.auth.dao.TransactionDAO;
import com.javafx.auth.dao.WalletDAO;
import com.javafx.auth.model.Transaction;
import com.javafx.auth.model.Wallet;

/**
 * Service pour la gestion des wallets avec locking mechanism et threads
 */
public class WalletService {
    private WalletDAO walletDAO;
    private TransactionDAO transactionDAO;
    
    // Lock par wallet pour éviter les conditions de course
    private final java.util.Map<Integer, ReentrantLock> walletLocks = new java.util.concurrent.ConcurrentHashMap<>();
    
    private ReentrantLock getWalletLock(Integer walletId) {
        return walletLocks.computeIfAbsent(walletId, k -> new ReentrantLock());
    }

    public WalletService() {
        this.walletDAO = new WalletDAO();
        this.transactionDAO = new TransactionDAO();
    }

    /**
     * Crée ou récupère un wallet pour un utilisateur
     */
    public Wallet getOrCreateWallet(Integer userId) {
        Optional<Wallet> walletOpt = walletDAO.findByUserId(userId);
        if (walletOpt.isPresent()) {
            return walletOpt.get();
        }
        
        Wallet newWallet = new Wallet(userId, BigDecimal.ZERO, BigDecimal.ZERO);
        if (walletDAO.create(newWallet)) {
            return newWallet;
        }
        throw new RuntimeException("Impossible de créer le wallet");
    }

    /**
     * Dépôt d'argent (thread-safe)
     */
    public boolean deposit(Integer userId, BigDecimal amount, String description) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
        
        Wallet wallet = getOrCreateWallet(userId);
        ReentrantLock lock = getWalletLock(wallet.getId());
        
        lock.lock();
        try {
            BigDecimal balanceBefore = wallet.getBalance();
            BigDecimal newBalance = balanceBefore.add(amount);
            
            if (walletDAO.updateBalance(wallet.getId(), newBalance, wallet.getLockedBalance())) {
                wallet.setBalance(newBalance);
                
                // Créer une transaction dans le ledger
                Transaction transaction = new Transaction(
                    wallet.getId(),
                    Transaction.TransactionType.DEPOSIT,
                    amount,
                    balanceBefore,
                    newBalance
                );
                transaction.setDescription(description);
                transactionDAO.create(transaction);
                
                return true;
            }
        } finally {
            lock.unlock();
        }
        return false;
    }

    /**
     * Retrait d'argent (thread-safe)
     */
    public boolean withdraw(Integer userId, BigDecimal amount, String description) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
        
        Wallet wallet = getOrCreateWallet(userId);
        ReentrantLock lock = getWalletLock(wallet.getId());
        
        lock.lock();
        try {
            if (wallet.getAvailableBalance().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Solde insuffisant");
            }
            
            BigDecimal balanceBefore = wallet.getBalance();
            BigDecimal newBalance = balanceBefore.subtract(amount);
            
            if (walletDAO.updateBalance(wallet.getId(), newBalance, wallet.getLockedBalance())) {
                wallet.setBalance(newBalance);
                
                Transaction transaction = new Transaction(
                    wallet.getId(),
                    Transaction.TransactionType.WITHDRAWAL,
                    amount,
                    balanceBefore,
                    newBalance
                );
                transaction.setDescription(description);
                transactionDAO.create(transaction);
                
                return true;
            }
        } finally {
            lock.unlock();
        }
        return false;
    }

    /**
     * Verrouille une partie du balance pour une enchère (escrow)
     */
    public boolean lockBalanceForBid(Integer userId, BigDecimal amount, Integer itemId, Integer bidId) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
        
        Wallet wallet = getOrCreateWallet(userId);
        ReentrantLock lock = getWalletLock(wallet.getId());
        
        lock.lock();
        try {
            if (wallet.getAvailableBalance().compareTo(amount) < 0) {
                return false;
            }
            
            BigDecimal newLockedBalance = wallet.getLockedBalance().add(amount);
            
            if (walletDAO.lockBalance(wallet.getId(), amount)) {
                wallet.setLockedBalance(newLockedBalance);
                
                Transaction transaction = new Transaction(
                    wallet.getId(),
                    Transaction.TransactionType.BID_LOCK,
                    amount,
                    wallet.getBalance(),
                    wallet.getBalance()
                );
                transaction.setRelatedItemId(itemId);
                transaction.setRelatedBidId(bidId);
                transaction.setDescription("Verrouillage pour enchère sur item #" + itemId);
                transactionDAO.create(transaction);
                
                return true;
            }
        } finally {
            lock.unlock();
        }
        return false;
    }

    /**
     * Déverrouille et rembourse une enchère (automated refund)
     */
    public boolean unlockAndRefundBid(Integer userId, BigDecimal amount, Integer itemId, Integer bidId) {
        Wallet wallet = getOrCreateWallet(userId);
        ReentrantLock lock = getWalletLock(wallet.getId());
        
        lock.lock();
        try {
            BigDecimal newLockedBalance = wallet.getLockedBalance().subtract(amount);
            if (newLockedBalance.compareTo(BigDecimal.ZERO) < 0) {
                newLockedBalance = BigDecimal.ZERO;
            }
            
            if (walletDAO.unlockBalance(wallet.getId(), amount)) {
                wallet.setLockedBalance(newLockedBalance);
                
                Transaction transaction = new Transaction(
                    wallet.getId(),
                    Transaction.TransactionType.BID_REFUND,
                    amount,
                    wallet.getBalance(),
                    wallet.getBalance()
                );
                transaction.setRelatedItemId(itemId);
                transaction.setRelatedBidId(bidId);
                transaction.setDescription("Remboursement enchère sur item #" + itemId);
                transactionDAO.create(transaction);
                
                return true;
            }
        } finally {
            lock.unlock();
        }
        return false;
    }

    /**
     * Libère l'escrow et transfère l'argent au vendeur (automated release)
     */
    public boolean releaseEscrowToSeller(Integer buyerId, Integer sellerId, BigDecimal amount, Integer itemId) {
        // Déverrouiller et déduire du buyer
        Wallet buyerWallet = getOrCreateWallet(buyerId);
        ReentrantLock buyerLock = getWalletLock(buyerWallet.getId());
        
        buyerLock.lock();
        try {
            BigDecimal newLockedBalance = buyerWallet.getLockedBalance().subtract(amount);
            if (newLockedBalance.compareTo(BigDecimal.ZERO) < 0) {
                newLockedBalance = BigDecimal.ZERO;
            }
            
            BigDecimal newBuyerBalance = buyerWallet.getBalance().subtract(amount);
            
            if (walletDAO.updateBalance(buyerWallet.getId(), newBuyerBalance, newLockedBalance)) {
                buyerWallet.setBalance(newBuyerBalance);
                buyerWallet.setLockedBalance(newLockedBalance);
                
                Transaction buyerTransaction = new Transaction(
                    buyerWallet.getId(),
                    Transaction.TransactionType.PAYMENT,
                    amount,
                    buyerWallet.getBalance().add(amount),
                    newBuyerBalance
                );
                buyerTransaction.setRelatedItemId(itemId);
                buyerTransaction.setDescription("Paiement pour item #" + itemId);
                transactionDAO.create(buyerTransaction);
            } else {
                return false;
            }
        } finally {
            buyerLock.unlock();
        }
        
        // Ajouter au seller
        Wallet sellerWallet = getOrCreateWallet(sellerId);
        ReentrantLock sellerLock = getWalletLock(sellerWallet.getId());
        
        sellerLock.lock();
        try {
            BigDecimal sellerBalanceBefore = sellerWallet.getBalance();
            BigDecimal newSellerBalance = sellerBalanceBefore.add(amount);
            
            if (walletDAO.updateBalance(sellerWallet.getId(), newSellerBalance, sellerWallet.getLockedBalance())) {
                sellerWallet.setBalance(newSellerBalance);
                
                Transaction sellerTransaction = new Transaction(
                    sellerWallet.getId(),
                    Transaction.TransactionType.ESCROW_RELEASE,
                    amount,
                    sellerBalanceBefore,
                    newSellerBalance
                );
                sellerTransaction.setRelatedItemId(itemId);
                sellerTransaction.setDescription("Reçu paiement pour item #" + itemId);
                transactionDAO.create(sellerTransaction);
                
                return true;
            }
        } finally {
            sellerLock.unlock();
        }
        return false;
    }

    /**
     * Récupère l'historique des transactions (utilise Stream)
     */
    public Stream<Transaction> getTransactionHistory(Integer userId) {
        Wallet wallet = getOrCreateWallet(userId);
        return transactionDAO.findByWalletIdStream(wallet.getId());
    }

    /**
     * Récupère le wallet d'un utilisateur
     */
    public Optional<Wallet> getWallet(Integer userId) {
        return walletDAO.findByUserId(userId);
    }
}

