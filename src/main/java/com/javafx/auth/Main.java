package com.javafx.auth;

import com.javafx.auth.controller.AdminDashboardController;
import com.javafx.auth.controller.BanTimerController;
import com.javafx.auth.controller.DashboardController;
import com.javafx.auth.controller.ItemDetailController;
import com.javafx.auth.controller.ItemFormController;
import com.javafx.auth.controller.ItemListController;
import com.javafx.auth.controller.LoginController;
import com.javafx.auth.controller.NotificationsController;
import com.javafx.auth.controller.RegisterController;
import com.javafx.auth.controller.WalletController;
import com.javafx.auth.model.Item;
import com.javafx.auth.model.User;
import com.javafx.auth.service.AuctionStateMachineService;
import com.javafx.auth.service.BidQueueManager;
import com.javafx.auth.service.BiddingService;
import com.javafx.auth.service.ShillBiddingDetectionService;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Classe principale de l'application JavaFX
 * Gère le lancement et la navigation entre les différentes scènes
 */
public class Main extends Application {
    private Stage primaryStage;
    private Scene loginScene;
    private Scene registerScene;
    private String cssPath;
    
    // Services de background (Phase 3, 5)
    private AuctionStateMachineService auctionStateMachineService;
    private ShillBiddingDetectionService shillBiddingDetectionService;
    private BidQueueManager bidQueueManager;
    private BiddingService biddingService;
    
    /**
     * Gets the initialized BiddingService instance
     */
    public BiddingService getBiddingService() {
        return biddingService;
    }
    
    // Track user windows
    private final ConcurrentHashMap<Integer, Stage> userStages = new ConcurrentHashMap<>();
    
    // Track active dashboard controllers for real-time updates
    private final java.util.Set<com.javafx.auth.controller.DashboardController> dashboardControllers = 
        java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    @Override
    public void start(Stage primaryStage) throws Exception {
        this.primaryStage = primaryStage;
        this.primaryStage.setTitle("Login - Système d'Enchères");
        
        // Charger le chemin du fichier CSS
        java.net.URL cssResource = getClass().getResource("/com/javafx/auth/view/styles.css");
        if (cssResource != null) {
            cssPath = cssResource.toExternalForm();
        } else {
            System.err.println("Warning: styles.css not found, application will run without custom styles");
            cssPath = null;
        }

        // Démarrer les services de background (Phase 3, 5)
        startBackgroundServices();

        // Charger la scène de connexion
        showLoginScene();

        primaryStage.show();
    }
    
    /**
     * Démarre les services de background (threads)
     */
    private void startBackgroundServices() {
        // Initialize BiddingService and BidQueueManager
        biddingService = new BiddingService();
        bidQueueManager = new BidQueueManager();
        biddingService.setBidQueueManager(bidQueueManager);
        bidQueueManager.start();
        
        // Phase 3: Auction State Machine
        auctionStateMachineService = new AuctionStateMachineService();
        auctionStateMachineService.start();
        
        // Phase 5: Shill Bidding Detection
        shillBiddingDetectionService = new ShillBiddingDetectionService();
        shillBiddingDetectionService.start();
        
        System.out.println("Services de background démarrés");
    }
    
    @Override
    public void stop() throws Exception {
        // Arrêter les services de background proprement
        if (bidQueueManager != null) {
            bidQueueManager.stop();
        }
        if (auctionStateMachineService != null) {
            auctionStateMachineService.stop();
        }
        if (shillBiddingDetectionService != null) {
            shillBiddingDetectionService.stop();
        }
        super.stop();
    }
    
    /**
     * Applique les styles CSS à une scène
     */
    private void applyStyles(Scene scene) {
        if (cssPath != null && scene != null) {
            scene.getStylesheets().clear();
            scene.getStylesheets().add(cssPath);
        }
    }

    /**
     * Affiche l'écran de connexion
     */
    public void showLoginScene() {
        showLoginScene(null);
    }
    
    /**
     * Affiche l'écran de connexion (surcharge avec stage optionnel)
     * @param currentStage Le stage actuel (sera fermé si fourni)
     */
    public void showLoginScene(Stage currentStage) {
        try {
            java.net.URL fxmlResource = getClass().getResource("/com/javafx/auth/view/login.fxml");
            if (fxmlResource == null) {
                throw new RuntimeException("Cannot find resource: /com/javafx/auth/view/login.fxml");
            }
            FXMLLoader loader = new FXMLLoader(fxmlResource);
            Parent root = loader.load();

            // Passer la référence de Main au controller
            LoginController controller = loader.getController();
            controller.setMainApp(this);

            if (loginScene == null) {
                loginScene = new Scene(root, 450, 550);
            } else {
                loginScene.setRoot(root);
            }
            
            applyStyles(loginScene);
            
            // Si un stage est fourni (fenêtre utilisateur), le fermer
            if (currentStage != null && currentStage != primaryStage) {
                currentStage.close();
            }
            
            // Toujours afficher sur le primaryStage
            primaryStage.setScene(loginScene);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement de l'écran de connexion");
            e.printStackTrace();
        }
    }

    /**
     * Affiche l'écran d'inscription
     */
    public void showRegisterScene() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/register.fxml"));
            Parent root = loader.load();

            // Passer la référence de Main au controller
            RegisterController controller = loader.getController();
            controller.setMainApp(this);

            if (registerScene == null) {
                registerScene = new Scene(root, 500, 650);
            } else {
                registerScene.setRoot(root);
            }
            
            applyStyles(registerScene);
            primaryStage.setScene(registerScene);
            primaryStage.centerOnScreen();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement de l'écran d'inscription");
            e.printStackTrace();
        }
    }

    /**
     * Ouvre une nouvelle fenêtre pour un utilisateur connecté
     */
    public void showUserWindow(User user) {
        // Vérifier si l'utilisateur a déjà une fenêtre ouverte
        Stage userStage = userStages.get(user.getId());
        if (userStage != null && userStage.isShowing()) {
            // Fenêtre déjà ouverte, la mettre au premier plan
            userStage.requestFocus();
            return;
        }
        
        // Créer une nouvelle fenêtre pour cet utilisateur
        userStage = new Stage();
        userStage.setTitle("Système d'Enchères - " + user.getName() + " (" + user.getEmail() + ")");
        
        // Stocker la référence
        userStages.put(user.getId(), userStage);
        
        // Quand la fenêtre est fermée, retirer de la map
        userStage.setOnCloseRequest(e -> {
            userStages.remove(user.getId());
        });
        
        // Afficher le dashboard dans cette fenêtre
        showDashboardSceneOnStage(user, userStage);
        
        // Afficher la fenêtre
        userStage.show();
        userStage.centerOnScreen();
    }
    
    /**
     * Affiche l'écran dashboard (liste des items)
     * @param user L'utilisateur
     * @param currentStage Le stage actuel (optionnel, sera déterminé si null)
     */
    public void showDashboardScene(User user, Stage currentStage) {
        Stage stage = currentStage != null ? currentStage : getStageForUser(user);
        showDashboardSceneOnStage(user, stage);
    }
    
    /**
     * Affiche l'écran dashboard (surcharge pour compatibilité)
     */
    public void showDashboardScene(User user) {
        showDashboardScene(user, null);
    }
    
    /**
     * Affiche l'écran dashboard sur un stage spécifique
     */
    private void showDashboardSceneOnStage(User user, Stage stage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/dashboard.fxml"));
            Parent root = loader.load();

            DashboardController controller = loader.getController();
            controller.setMainApp(this, user);
            
            // Register controller for real-time updates
            registerDashboardController(controller);
            
            // Unregister when stage is closed
            stage.setOnCloseRequest(e -> unregisterDashboardController(controller));

            // Toujours recréer la scène pour rafraîchir les données
            Scene dashboardScene = new Scene(root, 1000, 700);
            
            applyStyles(dashboardScene);
            stage.setScene(dashboardScene);
            stage.centerOnScreen();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement du dashboard");
            e.printStackTrace();
        }
    }
    
    /**
     * Enregistre un contrôleur de dashboard pour les mises à jour en temps réel
     */
    public void registerDashboardController(com.javafx.auth.controller.DashboardController controller) {
        dashboardControllers.add(controller);
    }
    
    /**
     * Désenregistre un contrôleur de dashboard
     */
    public void unregisterDashboardController(com.javafx.auth.controller.DashboardController controller) {
        dashboardControllers.remove(controller);
    }
    
    /**
     * Notifie tous les dashboards actifs de rafraîchir leur liste d'items
     */
    public void notifyAllDashboardsRefresh() {
        javafx.application.Platform.runLater(() -> {
            synchronized (dashboardControllers) {
                for (com.javafx.auth.controller.DashboardController controller : dashboardControllers) {
                    try {
                        controller.refreshItems();
                    } catch (Exception e) {
                        System.err.println("Erreur lors du rafraîchissement du dashboard: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            }
        });
    }

    /**
     * Obtient le stage pour un utilisateur (fenêtre utilisateur)
     * Ne doit jamais retourner primaryStage pour éviter de modifier l'écran de login
     */
    private Stage getStageForUser(User user) {
        Stage userStage = userStages.get(user.getId());
        if (userStage != null && userStage.isShowing()) {
            return userStage;
        }
        
        // Si le stage de l'utilisateur n'existe pas ou n'est pas visible,
        // créer une nouvelle fenêtre pour cet utilisateur
        if (userStage == null || !userStage.isShowing()) {
            showUserWindow(user);
            userStage = userStages.get(user.getId());
        }
        
        // Ne jamais retourner primaryStage - cela modifierait l'écran de login
        // Si on ne peut pas trouver le stage, lever une exception
        if (userStage == null) {
            throw new IllegalStateException("Impossible de trouver ou créer la fenêtre pour l'utilisateur " + user.getId());
        }
        
        return userStage;
    }
    
    /**
     * Obtient le stage à partir d'une scène (utilisé pour navigation depuis les controllers)
     */
    public Stage getStageFromScene(javafx.scene.Scene scene) {
        if (scene == null) {
            return null;
        }
        return (Stage) scene.getWindow();
    }
    
    /**
     * Affiche l'écran de liste des items de l'utilisateur
     * @param user L'utilisateur
     * @param currentStage Le stage actuel (optionnel, sera déterminé si null)
     */
    public void showMyItemsScene(User user, Stage currentStage) {
        Stage stage = currentStage != null ? currentStage : getStageForUser(user);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/item-list.fxml"));
            Parent root = loader.load();

            ItemListController controller = loader.getController();
            controller.setMainApp(this, user);

            Scene scene = new Scene(root, 1000, 700);
            
            applyStyles(scene);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement de la liste des items");
            e.printStackTrace();
        }
    }
    
    /**
     * Affiche l'écran de liste des items de l'utilisateur (surcharge pour compatibilité)
     */
    public void showMyItemsScene(User user) {
        showMyItemsScene(user, null);
    }

    /**
     * Affiche l'écran de formulaire pour créer ou éditer un item
     * @param item L'item à éditer (null si création)
     * @param user L'utilisateur
     * @param currentStage Le stage actuel (optionnel, sera déterminé si null)
     */
    public void showItemFormScene(Item item, User user, Stage currentStage) {
        Stage stage = currentStage != null ? currentStage : getStageForUser(user);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/item-form.fxml"));
            Parent root = loader.load();

            ItemFormController controller = loader.getController();
            controller.setMainApp(this, user, item);

            Scene scene = new Scene(root, 600, 600);
            
            applyStyles(scene);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement du formulaire d'item");
            e.printStackTrace();
        }
    }
    
    /**
     * Affiche l'écran de formulaire pour créer ou éditer un item (surcharge pour compatibilité)
     */
    public void showItemFormScene(Item item, User user) {
        showItemFormScene(item, user, null);
    }

    /**
     * Affiche l'écran de détails d'un item avec enchères
     * @param item L'item à afficher
     * @param user L'utilisateur
     * @param currentStage Le stage actuel (optionnel, sera déterminé si null)
     */
    public void showItemDetailScene(Item item, User user, Stage currentStage) {
        Stage stage = currentStage != null ? currentStage : getStageForUser(user);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/item-detail.fxml"));
            Parent root = loader.load();

            ItemDetailController controller = loader.getController();
            // Pass the initialized BiddingService to the controller FIRST
            // before setMainApp() which calls methods that need biddingService
            if (biddingService != null) {
                controller.setBiddingService(biddingService);
            }
            controller.setMainApp(this, user, item);

            Scene scene = new Scene(root, 1200, 800);
            
            applyStyles(scene);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement des détails de l'item");
            e.printStackTrace();
        }
    }
    
    /**
     * Affiche l'écran de détails d'un item avec enchères (surcharge pour compatibilité)
     */
    public void showItemDetailScene(Item item, User user) {
        showItemDetailScene(item, user, null);
    }

    /**
     * Affiche l'écran de notifications
     * @param user L'utilisateur
     * @param currentStage Le stage actuel (optionnel, sera déterminé si null)
     */
    public void showNotificationsScene(User user, Stage currentStage) {
        Stage stage = currentStage != null ? currentStage : getStageForUser(user);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/notifications.fxml"));
            Parent root = loader.load();

            NotificationsController controller = loader.getController();
            controller.setMainApp(this, user);

            Scene scene = new Scene(root, 900, 700);
            
            applyStyles(scene);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement des notifications");
            e.printStackTrace();
        }
    }
    
    /**
     * Affiche l'écran de notifications (surcharge pour compatibilité)
     */
    public void showNotificationsScene(User user) {
        showNotificationsScene(user, null);
    }

    /**
     * Affiche l'écran de gestion du wallet
     * @param user L'utilisateur
     * @param currentStage Le stage actuel (optionnel, sera déterminé si null)
     */
    public void showWalletScene(User user, Stage currentStage) {
        Stage stage = currentStage != null ? currentStage : getStageForUser(user);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/wallet.fxml"));
            Parent root = loader.load();

            WalletController controller = loader.getController();
            controller.setMainApp(this, user);

            Scene scene = new Scene(root, 1000, 700);
            
            applyStyles(scene);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement du wallet");
            e.printStackTrace();
        }
    }
    
    /**
     * Affiche l'écran de gestion du wallet (surcharge pour compatibilité)
     */
    public void showWalletScene(User user) {
        showWalletScene(user, null);
    }

    /**
     * Affiche l'écran du dashboard administrateur
     * @param admin L'administrateur
     * @param currentStage Le stage actuel (optionnel, sera déterminé si null)
     */
    public void showAdminDashboardScene(User admin, Stage currentStage) {
        Stage stage = currentStage != null ? currentStage : getStageForUser(admin);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/admin-dashboard.fxml"));
            Parent root = loader.load();

            AdminDashboardController controller = loader.getController();
            controller.setMainApp(this, admin);

            Scene scene = new Scene(root, 1200, 800);
            
            applyStyles(scene);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement du dashboard administrateur");
            e.printStackTrace();
        }
    }
    
    /**
     * Affiche l'écran du dashboard administrateur (surcharge pour compatibilité)
     */
    public void showAdminDashboardScene(User admin) {
        showAdminDashboardScene(admin, null);
    }

    /**
     * Affiche l'écran du timer de ban pour un utilisateur banni
     * @param bannedUser L'utilisateur banni
     * @param currentStage Le stage actuel (optionnel, sera déterminé si null)
     */
    public void showBanTimerScene(User bannedUser, Stage currentStage) {
        Stage stage = currentStage;
        if (stage == null) {
            // Créer une nouvelle fenêtre pour l'utilisateur banni
            stage = new Stage();
            stage.setTitle("Compte Suspendu - " + bannedUser.getName());
        }
        
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/javafx/auth/view/ban-timer.fxml"));
            Parent root = loader.load();

            BanTimerController controller = loader.getController();
            controller.setMainApp(this, bannedUser);

            Scene scene = new Scene(root, 600, 400);
            
            applyStyles(scene);
            stage.setScene(scene);
            stage.centerOnScreen();
            stage.show();
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement de l'écran de ban timer");
            e.printStackTrace();
        }
    }
    
    /**
     * Affiche l'écran du timer de ban (surcharge pour compatibilité)
     */
    public void showBanTimerScene(User bannedUser) {
        showBanTimerScene(bannedUser, null);
    }

    /**
     * Point d'entrée de l'application
     * @param args Arguments de la ligne de commande
     */
    public static void main(String[] args) {
        // Solutions pour les problèmes de rendu D3D/Prism avec JavaFX
        // Si vous obtenez des erreurs D3DTexture, essayez d'utiliser Java 17 au lieu de Java 24
        // ou ajoutez ces options JVM : -Dprism.order=sw ou -Dprism.order=es2
        
        // Détecter et forcer un renderer alternatif en cas de problème
        String prismOrder = System.getProperty("prism.order");
        if (prismOrder == null) {
            // Par défaut, laisser JavaFX choisir, mais on peut forcer 'sw' (software) si nécessaire
            // System.setProperty("prism.order", "sw"); // Décommenter pour forcer le renderer software
        }
        
        launch(args);
    }
}   
