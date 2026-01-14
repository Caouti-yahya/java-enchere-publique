package com.javafx.auth.service;

import com.javafx.auth.model.Bid;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Manages bid queues per item and processes bids in an orderly manner
 * Uses per-item queues to ensure sequential processing per item while
 * allowing parallel processing across different items
 */
public class BidQueueManager {
    private final ConcurrentHashMap<Integer, BlockingQueue<BidRequest>> itemQueues;
    private final ConcurrentHashMap<Integer, ReentrantLock> itemLocks;
    private BiddingService biddingService;
    private ExecutorService executorService;
    private volatile boolean running = false;
    
    // Thread pool for processing bids - one thread per item queue
    private final int MAX_WORKER_THREADS = 10;
    
    public BidQueueManager() {
        this.itemQueues = new ConcurrentHashMap<>();
        this.itemLocks = new ConcurrentHashMap<>();
    }
    
    /**
     * Sets the bidding service to use for processing bids
     */
    public void setBiddingService(BiddingService biddingService) {
        this.biddingService = biddingService;
    }
    
    /**
     * Starts the bid queue manager and worker threads
     */
    public void start() {
        if (running) {
            return;
        }
        
        running = true;
        executorService = Executors.newFixedThreadPool(MAX_WORKER_THREADS, r -> {
            Thread t = new Thread(r);
            t.setDaemon(true);
            t.setName("BidQueueWorker-" + t.getId());
            return t;
        });
        
        System.out.println("BidQueueManager started");
    }
    
    /**
     * Stops the bid queue manager and shuts down worker threads
     */
    public void stop() {
        if (!running) {
            return;
        }
        
        running = false;
        
        if (executorService != null) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        
        System.out.println("BidQueueManager stopped");
    }
    
    /**
     * Submits a bid request to the appropriate item queue
     * @param request The bid request to submit
     * @return CompletableFuture that will complete with the result
     */
    public CompletableFuture<Bid> submitBid(BidRequest request) {
        if (!running) {
            request.completeExceptionally(new IllegalStateException("BidQueueManager is not running"));
            return request.getResultFuture();
        }
        
        Integer itemId = request.getItemId();
        
        // Get or create queue for this item
        BlockingQueue<BidRequest> queue = itemQueues.computeIfAbsent(itemId, k -> {
            // Create a new queue and start a worker thread for it
            BlockingQueue<BidRequest> newQueue = new LinkedBlockingQueue<>();
            startWorkerForItem(itemId, newQueue);
            return newQueue;
        });
        
        // Add request to queue
        try {
            queue.put(request);
        } catch (InterruptedException e) {
            request.completeExceptionally(e);
            Thread.currentThread().interrupt();
        }
        
        return request.getResultFuture();
    }
    
    /**
     * Starts a worker thread for a specific item queue
     */
    private void startWorkerForItem(Integer itemId, BlockingQueue<BidRequest> queue) {
        executorService.submit(() -> {
            ReentrantLock lock = itemLocks.computeIfAbsent(itemId, k -> new ReentrantLock());
            
            while (running) {
                try {
                    // Take request from queue (blocks until available)
                    BidRequest request = queue.poll(1, TimeUnit.SECONDS);
                    
                    if (request == null) {
                        // Timeout - continue loop to check if still running
                        continue;
                    }
                    
                    // Process the bid with lock to ensure sequential processing per item
                    lock.lock();
                    try {
                        processBid(request);
                    } finally {
                        lock.unlock();
                    }
                    
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    System.err.println("Error processing bid for item " + itemId + ": " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }
    
    /**
     * Processes a single bid request by calling the bidding service
     */
    private void processBid(BidRequest request) {
        if (biddingService == null) {
            request.completeExceptionally(new IllegalStateException("BiddingService not set"));
            return;
        }
        
        try {
            Bid bid = biddingService.processBidInternal(
                request.getItemId(),
                request.getBidderId(),
                request.getAmount(),
                request.isProxyBid(),
                request.getProxyMaxAmount(),
                null // Item will be fetched fresh in processBidInternal
            );
            request.complete(bid);
        } catch (Exception e) {
            request.completeExceptionally(e);
        }
    }
    
    /**
     * Gets the current queue size for an item (for monitoring)
     */
    public int getQueueSize(Integer itemId) {
        BlockingQueue<BidRequest> queue = itemQueues.get(itemId);
        return queue != null ? queue.size() : 0;
    }
    
    /**
     * Checks if the manager is running
     */
    public boolean isRunning() {
        return running;
    }
}
