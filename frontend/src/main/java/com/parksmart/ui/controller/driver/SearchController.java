package com.parksmart.ui.controller.driver;

import com.parksmart.ui.component.EmptyState;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.ParkingCard;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.ParkingAvailability;
import com.parksmart.ui.model.SearchContext;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ParkingApi;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import com.parksmart.ui.util.TimeSlots;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import org.kordamp.ikonli.materialdesign2.MaterialDesignM;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Recherche multicritère des parkings disponibles (REST GET /parkings/search). */
public class SearchController {

    private static final String ALL = "Toutes";

    @FXML private ComboBox<String> cityBox;
    @FXML private ComboBox<String> zoneBox;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> timeBox;
    @FXML private Spinner<Integer> durationSpinner;
    @FXML private ComboBox<String> typeBox;
    @FXML private TextField budgetField;
    @FXML private TextField textField;
    @FXML private Button resetButton;
    @FXML private Button searchButton;
    @FXML private Label resultTitle;
    @FXML private Label resultHint;
    @FXML private FlowPane results;

    @FXML
    private void initialize() {
        durationSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 72, 2));
        timeBox.getItems().setAll(TimeSlots.all());
        typeBox.getItems().setAll("Tous", "STANDARD", "COMPACT", "ELECTRIQUE", "PMR");
        searchButton.setGraphic(Icons.of(MaterialDesignM.MAGNIFY, 17));
        searchButton.setOnAction(e -> search());
        resetButton.setOnAction(e -> {
            reset();
            search();
        });
        reset();
        Async.run(ParkingApi::filters, f -> {
            List<String> cities = new ArrayList<>(List.of(ALL));
            cities.addAll(f.get("cities"));
            List<String> zones = new ArrayList<>(List.of(ALL));
            zones.addAll(f.get("zones"));
            cityBox.getItems().setAll(cities);
            zoneBox.getItems().setAll(zones);
            cityBox.setValue(ALL);
            zoneBox.setValue(ALL);
        }, ex -> Toast.error(ApiException.userMessage(ex)));
        search();
    }

    private void reset() {
        LocalDateTime next = TimeSlots.nextSlot();
        datePicker.setValue(next.toLocalDate());
        timeBox.setValue(TimeSlots.format(next));
        durationSpinner.getValueFactory().setValue(2);
        typeBox.setValue("Tous");
        cityBox.setValue(ALL);
        zoneBox.setValue(ALL);
        budgetField.clear();
        textField.clear();
    }

    private void search() {
        LocalDate date = datePicker.getValue() == null ? LocalDate.now() : datePicker.getValue();
        LocalDateTime start = TimeSlots.combine(date, timeBox.getValue());
        int duration = durationSpinner.getValue();
        String type = "Tous".equals(typeBox.getValue()) ? null : typeBox.getValue();
        BigDecimal budget;
        try {
            budget = budgetField.getText().isBlank() ? null : new BigDecimal(budgetField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            Toast.error("Le budget doit être un nombre (ex. 10 ou 7,5).");
            return;
        }
        String city = ALL.equals(cityBox.getValue()) ? null : cityBox.getValue();
        String zone = ALL.equals(zoneBox.getValue()) ? null : zoneBox.getValue();
        searchButton.setDisable(true);
        resultTitle.setText("Recherche en cours…");
        results.getChildren().setAll(new ProgressIndicator());
        Async.run(() -> ParkingApi.search(city, zone, textField.getText(), start, duration, type, budget), list -> {
            searchButton.setDisable(false);
            show(list, start, duration, type);
        }, ex -> {
            searchButton.setDisable(false);
            resultTitle.setText("Recherche impossible");
            results.getChildren().clear();
            Toast.error(ApiException.userMessage(ex));
        });
    }

    private void show(List<ParkingAvailability> list, LocalDateTime start, int duration, String type) {
        resultTitle.setText(list.size() + " parking(s) disponible(s)");
        resultHint.setText(Formats.dateTime(start) + " · " + duration + " h · triés du moins cher au plus cher");
        results.getChildren().clear();
        if (list.isEmpty()) {
            results.getChildren().add(new EmptyState(MaterialDesignP.PARKING, "Aucune place libre",
                    "Essayez une autre zone, un autre horaire ou augmentez votre budget."));
            return;
        }
        for (ParkingAvailability a : list) {
            results.getChildren().add(new ParkingCard(a.parking(), a.freeSpots(), a.estimatedPrice(), duration,
                    () -> Navigator.navigate(View.PARKING_DETAILS, new SearchContext(a.parking().id(), start, duration, type))));
        }
    }
}
