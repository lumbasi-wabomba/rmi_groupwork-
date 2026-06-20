import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

public final class CustomerClientApp extends Application {
    private LibraryClient client = new LibraryClient("localhost", 1099);
    private String serverHost = "localhost";
    private int serverPort = 1099;

    private final ObservableList<CustomerRecord> customers = FXCollections.observableArrayList();
    private final ObservableList<GenreRecord> genres = FXCollections.observableArrayList();
    private final ObservableList<MovieRecord> movies = FXCollections.observableArrayList();
    private final ObservableList<RentalRecordView> borrowed = FXCollections.observableArrayList();
    private final ObservableList<RentalRecordView> returned = FXCollections.observableArrayList();

    private final ComboBox<CustomerRecord> customerBox = new ComboBox<>(customers);
    private final ComboBox<GenreRecord> genreBox = new ComboBox<>(genres);
    private final ComboBox<MovieRecord> movieBox = new ComboBox<>(movies);
    private final ListView<RentalRecordView> borrowedList = new ListView<>(borrowed);
    private final ListView<RentalRecordView> returnedList = new ListView<>(returned);

   
    public CustomerClientApp() {
    }

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void init() {
        List<String> rawArgs = getParameters().getRaw();
        if (!rawArgs.isEmpty()) {
            serverHost = rawArgs.get(0);
        }
        if (rawArgs.size() > 1) {
            serverPort = Integer.parseInt(rawArgs.get(1));
        }
        client = new LibraryClient(serverHost, serverPort);
    }

    @Override
    public void start(Stage stage) {
        customerBox.setPromptText("Customer");
        genreBox.setPromptText("Genre");
        movieBox.setPromptText("Movie");

        customerBox.setOnAction(event -> refreshRentals());
        genreBox.setOnAction(event -> refreshMovies());

        Button saveRental = new Button("Save Rental");
        Button returnMovie = new Button("Return Movie");
        saveRental.setOnAction(event -> saveRental());
        returnMovie.setOnAction(event -> returnMovie());

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.add(new Label("Customer"), 0, 0);
        form.add(customerBox, 1, 0);
        form.add(new Label("Genre"), 0, 1);
        form.add(genreBox, 1, 1);
        form.add(new Label("Movies"), 0, 2);
        form.add(movieBox, 1, 2);

        VBox root = new VBox(12,
                form,
                new HBox(10, saveRental, returnMovie),
                new Label("Borrowed"),
                borrowedList,
                new Label("Returned"),
                returnedList);
        root.setPadding(new Insets(15));
        VBox.setVgrow(borrowedList, Priority.ALWAYS);
        VBox.setVgrow(returnedList, Priority.ALWAYS);

        Scene scene = new Scene(root, 900, 700);
        stage.setTitle("Video Library System - Customer");
        stage.setScene(scene);
        stage.show();

        refreshAll();
    }

    private void refreshAll() {
        refreshCustomers();
        refreshGenres();
    }

    private void refreshCustomers() {
        runBackground(() -> client.sendList("LIST_CUSTOMERS"), lines -> {
            customers.setAll(lines.stream().map(CustomerRecord::fromLine).toList());
            if (!customers.isEmpty() && customerBox.getSelectionModel().isEmpty()) {
                customerBox.getSelectionModel().selectFirst();
            }
            refreshRentals();
        });
    }

    private void refreshGenres() {
        runBackground(() -> client.sendList("LIST_GENRES"), lines -> {
            genres.setAll(lines.stream().map(GenreRecord::fromLine).toList());
            if (!genres.isEmpty() && genreBox.getSelectionModel().isEmpty()) {
                genreBox.getSelectionModel().selectFirst();
            }
            refreshMovies();
        });
    }

    private void refreshMovies() {
        GenreRecord selected = genreBox.getSelectionModel().getSelectedItem();
        if (selected == null) {
            movies.clear();
            return;
        }
        runBackground(() -> client.sendList("LIST_MOVIES_FOR_RENTAL|" + selected.id),
                lines -> {
                    movies.setAll(lines.stream().map(MovieRecord::fromLine).toList());
                    if (!movies.isEmpty()) {
                        movieBox.getSelectionModel().selectFirst();
                    }
                });
    }

    private void refreshRentals() {
        CustomerRecord customer = customerBox.getSelectionModel().getSelectedItem();
        if (customer == null) {
            borrowed.clear();
            returned.clear();
            return;
        }
        runBackground(() -> client.sendList("LIST_BORROWED|" + customer.id), lines -> {
            borrowed.setAll(lines.stream().map(RentalRecordView::fromLine).toList());
            if (!borrowed.isEmpty()) {
                borrowedList.getSelectionModel().selectFirst();
            }
        });
        runBackground(() -> client.sendList("LIST_RETURNED|" + customer.id), lines -> {
            returned.setAll(lines.stream().map(RentalRecordView::fromLine).toList());
            if (!returned.isEmpty()) {
                returnedList.getSelectionModel().selectFirst();
            }
        });
    }

    private void saveRental() {
        CustomerRecord customer = customerBox.getSelectionModel().getSelectedItem();
        MovieRecord movie = movieBox.getSelectionModel().getSelectedItem();
        if (customer == null || movie == null) {
            System.out.println("ERROR: Select a customer and a movie first");
            return;
        }
        runBackground(() -> {
            String message = client.sendMessage("RENT|" + customer.id + "|" + movie.id);
            System.out.println("SUCCESS: Rental saved - " + message);
            return List.<String>of();
        }, ignored -> refreshRentals());
    }

    private void returnMovie() {
        RentalRecordView rental = borrowedList.getSelectionModel().getSelectedItem();
        if (rental == null) {
            System.out.println("ERROR: Select a borrowed movie first");
            return;
        }
        runBackground(() -> {
            String message = client.sendMessage("RETURN|" + rental.id);
            System.out.println("SUCCESS: Movie returned - " + message);
            return List.<String>of();
        }, ignored -> refreshRentals());
    }

    private void runBackground(ActionSupplier supplier, LineConsumer consumer) {
        Thread thread = new Thread(() -> {
            try {
                List<String> lines = supplier.get();
                Platform.runLater(() -> consumer.accept(lines));
            } catch (Exception ex) {
                Platform.runLater(() -> System.out.println("ERROR: " + (ex.getMessage() == null ? "Operation failed" : ex.getMessage())));
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    @FunctionalInterface
    private interface ActionSupplier {
        List<String> get() throws IOException;
    }

    @FunctionalInterface
    private interface LineConsumer {
        void accept(List<String> lines);
    }
}

final class RentalRecordView {
    final int id;
    final int customerId;
    final String customerName;
    final int movieId;
    final String movieTitle;
    final boolean returned;

    RentalRecordView(int id, int customerId, String customerName, int movieId, String movieTitle, boolean returned) {
        this.id = id;
        this.customerId = customerId;
        this.customerName = customerName;
        this.movieId = movieId;
        this.movieTitle = movieTitle;
        this.returned = returned;
    }


    static RentalRecordView fromLine(String line) {
        String[] parts = line.split("\\|", -1);
        return new RentalRecordView(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), parts[2], Integer.parseInt(parts[3]), parts[4], Boolean.parseBoolean(parts[5]));
    }

    @Override
    public String toString() {
        return id + " - " + movieTitle + " (" + (returned ? "returned" : "borrowed") + ")";
    }
}
