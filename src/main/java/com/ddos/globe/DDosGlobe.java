package com.ddos.globe;
import com.ddos.globe.AttackVisual;
import javafx.animation.*;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Point3D;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.Random;

public class DDosGlobe extends Application {

    private static final double GLOBE_RADIUS = 200;

    private Sphere globe;
    private Group globeGroup;
    private PerspectiveCamera camera;
    private Rotate rotateX, rotateY;
    private double mousePosX, mousePosY;
    private double mouseOldX, mouseOldY;

    private ObservableList<AttackData> attackData = FXCollections.observableArrayList();
    private Random random = new Random();
    private AnimationTimer attackTimer;

    // Colors for different types of attacks
    private final Color[] ATTACK_COLORS = {
            Color.RED, Color.ORANGE, Color.YELLOW, Color.PURPLE, Color.CYAN
    };

    @Override
    public void start(Stage primaryStage) {
        // Create main layout
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #1e1e1e;");

        // Create 3D root group (not a Scene)
        Group root3D = create3DScene();

        // Put SubScene (with root3D) into the UI
        root.setCenter(createSceneContainer(root3D));

        // Create control panel
        root.setBottom(createControlPanel());

        // Setup stage with a single Scene (UI scene)
        Scene uiScene = new Scene(root, 1400, 900);
        primaryStage.setTitle("Global DDoS Attack Monitor");
        primaryStage.setScene(uiScene);
        primaryStage.show();

        // Start attack simulation
        startAttackSimulation();
    }

    private Pane createSceneContainer(Group root3D) {
        Pane container = new Pane();
        // create SubScene using a Parent (root3D) — 3D-enabled
        SubScene subScene = new SubScene(root3D, 1200, 700, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.TRANSPARENT);
        
        // Center the subscene in the container
        subScene.layoutXProperty().bind(container.widthProperty().subtract(subScene.widthProperty()).divide(2));
        subScene.layoutYProperty().bind(container.heightProperty().subtract(subScene.heightProperty()).divide(2));

        // attach camera to SubScene
        subScene.setCamera(camera);

        // setup mouse behavior on the SubScene (3D interactions)
        setupMouseControls(subScene);

        container.getChildren().add(subScene);
        return container;
    }

    private Group create3DScene() {
    globe = new Sphere(GLOBE_RADIUS);

    PhongMaterial earthMaterial = new PhongMaterial();
    
    // Load image as a resource
    Image earthImage = new Image(getClass().getResourceAsStream("/textures/earth3 .jpg"));
    if (earthImage.isError()) {
        System.err.println("Failed to load earth texture: " + earthImage.getException());
    }
    
    if (!earthImage.isError()) {
        earthMaterial.setDiffuseMap(earthImage);
        System.out.println("Earth texture loaded!");
    } else {
        System.err.println("Image failed to load");
        earthMaterial.setDiffuseColor(Color.DODGERBLUE);
    }
    
    globe.setMaterial(earthMaterial);

    // Globe group for rotation and centering
    globeGroup = new Group(globe);
    rotateX = new Rotate(0, Rotate.X_AXIS);
    rotateY = new Rotate(0, Rotate.Y_AXIS);
    // Center the globe in the scene
    globeGroup.setTranslateX(0);
    globeGroup.setTranslateY(0);
    globeGroup.getTransforms().addAll(rotateX, rotateY);

    // Camera
    camera = new PerspectiveCamera(true);
    camera.setTranslateZ(-600);
    camera.setTranslateX(0);  // Ensure camera is centered horizontally
    camera.setTranslateY(0);  // Ensure camera is centered vertically
    camera.setNearClip(0.1);
    camera.setFarClip(10000);

    // Root group + lights
    Group root3D = new Group(globeGroup);
    AmbientLight ambientLight = new AmbientLight(Color.WHITE);
    ambientLight.setOpacity(0.6);
    PointLight pointLight = new PointLight(Color.WHITE);
    pointLight.setTranslateZ(-800);
    root3D.getChildren().addAll(ambientLight, pointLight);

    return root3D;
}

    private void setupMouseControls(SubScene subScene) {
        // Use local variables so events reference the right coordinate space
        subScene.setOnMousePressed(event -> {
            mouseOldX = event.getSceneX();
            mouseOldY = event.getSceneY();
        });

        subScene.setOnMouseDragged(event -> {
            mousePosX = event.getSceneX();
            mousePosY = event.getSceneY();

            rotateY.setAngle(rotateY.getAngle() + (mousePosX - mouseOldX) * 0.5);
            rotateX.setAngle(rotateX.getAngle() - (mousePosY - mouseOldY) * 0.5);

            mouseOldX = mousePosX;
            mouseOldY = mousePosY;
        });

        subScene.setOnScroll(event -> {
            double delta = event.getDeltaY();
            double newZ = camera.getTranslateZ() + delta * 2;
            if (newZ > -1200 && newZ < -200) {
                camera.setTranslateZ(newZ);
            }
        });
    }

    private VBox createControlPanel() {
        VBox controlPanel = new VBox(10);
        controlPanel.setPadding(new Insets(15));
        controlPanel.setStyle("-fx-background-color: #2d2d2d; -fx-border-color: #444; -fx-border-width: 1 0 0 0;");

        // Title
        Label title = new Label("Global DDoS Attack Monitor");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");

        // Stats panel
        HBox statsPanel = createStatsPanel();

        // Control buttons
        HBox buttonPanel = createButtonPanel();

        // Attack list
        VBox attackListPanel = createAttackListPanel();

        controlPanel.getChildren().addAll(title, statsPanel, buttonPanel, attackListPanel);
        return controlPanel;
    }

    private HBox createStatsPanel() {
        HBox statsPanel = new HBox(20);

        Label totalAttacks = createStatLabel("Total Attacks: 0", "#ff4444");
        Label activeAttacks = createStatLabel("Active Attacks: 0", "#ffaa00");
        Label countriesAffected = createStatLabel("Countries Affected: 0", "#44ff44");

        statsPanel.getChildren().addAll(totalAttacks, activeAttacks, countriesAffected);
        return statsPanel;
    }

    private Label createStatLabel(String text, String color) {
        Label label = new Label(text);
        label.setStyle(String.format("-fx-text-fill: %s; -fx-font-size: 14px; -fx-font-weight: bold;", color));
        return label;
    }

    private HBox createButtonPanel() {
        HBox buttonPanel = new HBox(10);

        Button startBtn = new Button("Start Simulation");
        Button stopBtn = new Button("Stop Simulation");
        Button resetBtn = new Button("Reset");

        startBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
        stopBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
        resetBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white;");

        startBtn.setOnAction(e -> startAttackSimulation());
        stopBtn.setOnAction(e -> stopAttackSimulation());
        resetBtn.setOnAction(e -> resetSimulation());

        buttonPanel.getChildren().addAll(startBtn, stopBtn, resetBtn);
        return buttonPanel;
    }

    private VBox createAttackListPanel() {
        VBox attackPanel = new VBox(5);

        Label attackTitle = new Label("Recent Attacks:");
        attackTitle.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        ListView<AttackData> attackListView = new ListView<>(attackData);
        attackListView.setPrefHeight(150);
        attackListView.setStyle("-fx-control-inner-background: #1e1e1e; -fx-text-fill: white;");
        attackListView.setCellFactory(param -> new ListCell<AttackData>() {
            @Override
            protected void updateItem(AttackData item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format("%s → %s (%s) - %d Gbps",
                            item.getSourceCountry(), item.getTargetCountry(),
                            item.getAttackType(), item.getIntensity()));
                    setTextFill(item.getColor());
                }
            }
        });

        attackPanel.getChildren().addAll(attackTitle, attackListView);
        return attackPanel;
    }

    private void startAttackSimulation() {
        if (attackTimer != null) {
            attackTimer.stop();
        }

        attackTimer = new AnimationTimer() {
            private long lastUpdate = 0;

            @Override
            public void handle(long now) {
                if (now - lastUpdate >= 1_000_000_000) { // 1 second
                    simulateAttack();
                    lastUpdate = now;
                }
            }
        };
        attackTimer.start();
    }

    private void stopAttackSimulation() {
        if (attackTimer != null) {
            attackTimer.stop();
        }
    }

    private void resetSimulation() {
        stopAttackSimulation();
        attackData.clear();
        globeGroup.getChildren().removeIf(node -> node instanceof AttackVisual);
    }

    private void simulateAttack() {
        // Simulate random attack
        String[] countries = {"USA", "China", "Russia", "Germany", "UK", "Japan", "Brazil", "India", "Australia", "South Africa"};
        String[] attackTypes = {"HTTP Flood", "DNS Amplification", "SYN Flood", "UDP Flood", "ICMP Flood"};

        String source = countries[random.nextInt(countries.length)];
        String target = countries[random.nextInt(countries.length)];
        while (target.equals(source)) {
            target = countries[random.nextInt(countries.length)];
        }

        String type = attackTypes[random.nextInt(attackTypes.length)];
        int intensity = random.nextInt(100) + 1;
        Color color = ATTACK_COLORS[random.nextInt(ATTACK_COLORS.length)];

        AttackData attack = new AttackData(source, target, type, intensity, color);
        attackData.add(0, attack);

        // Keep only recent attacks
        if (attackData.size() > 50) {
            attackData.remove(attackData.size() - 1);
        }

        // Add visual representation
        addAttackVisual(attack);
    }

    private void addAttackVisual(AttackData attack) {
        // System.out.println("\n=== ADDING ATTACK VISUAL ===");
        // System.out.println("Attack: " + attack.getSourceCountry() + " -> " + attack.getTargetCountry());
        
        // Convert country names to coordinates (simplified)
        Point3D sourceNorm = getCountryCoordinates(attack.getSourceCountry());
        Point3D targetNorm = getCountryCoordinates(attack.getTargetCountry());
        
        // System.out.println("Source norm: " + sourceNorm);
        // System.out.println("Target norm: " + targetNorm);

        // Map normalized coordinates to globe surface (approximate)
        Point3D sourcePos = new Point3D(sourceNorm.getX() * GLOBE_RADIUS, sourceNorm.getY() * GLOBE_RADIUS, sourceNorm.getZ() * GLOBE_RADIUS);
        Point3D targetPos = new Point3D(targetNorm.getX() * GLOBE_RADIUS, targetNorm.getY() * GLOBE_RADIUS, targetNorm.getZ() * GLOBE_RADIUS);
        
        // System.out.println("Source pos: " + sourcePos);
        // System.out.println("Target pos: " + targetPos);
        // System.out.println("GlobeGroup children before: " + globeGroup.getChildren().size());

        AttackVisual attackVisual = new AttackVisual(sourcePos, targetPos, attack.getColor(), attack.getIntensity());
        
        // System.out.println("AttackVisual created, adding to globeGroup");
        globeGroup.getChildren().add(attackVisual);
        // System.out.println("GlobeGroup children after: " + globeGroup.getChildren().size());

        attackVisual.setOnFinished(() -> {
            // System.out.println("Removing attack visual");
            globeGroup.getChildren().remove(attackVisual);
        });

        // attackVisual.play();
    }

    private Point3D getCountryCoordinates(String country) {
        // Simplified mapping of countries to coordinates (normalized)
        switch (country) {
            case "USA": return new Point3D(-0.5, 0.1, 0.85);
            case "China": return new Point3D(0.8, 0.2, 0.5);
            case "Russia": return new Point3D(0.3, 0.7, 0.6);
            case "Germany": return new Point3D(0.1, 0.6, 0.7);
            case "UK": return new Point3D(-0.1, 0.6, 0.78);
            case "Japan": return new Point3D(0.9, 0.3, 0.4);
            case "Brazil": return new Point3D(-0.3, -0.6, 0.7);
            case "India": return new Point3D(0.6, 0.1, 0.8);
            case "Australia": return new Point3D(0.8, -0.7, 0.2);
            case "South Africa": return new Point3D(0.2, -0.5, 0.85);
            default: return new Point3D(0, 0, 1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
