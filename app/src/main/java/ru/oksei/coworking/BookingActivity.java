package ru.oksei.coworking;

import android.app.DatePickerDialog;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import ru.oksei.coworking.database.DatabaseHelper;
import ru.oksei.coworking.models.Workspace;
import ru.oksei.coworking.utils.QRCodeHelper;

public class BookingActivity extends AppCompatActivity {

    private Workspace workspace;
    private DatabaseHelper dbHelper;

    private TextView tvName, tvCategory, tvCapacity, tvPrice, tvAmenities, tvSelectedDate, tvTotalPrice;
    private Spinner spinnerTime, spinnerDuration;
    private Button btnPickDate, btnConfirmBooking;

    private String selectedDate = "";
    private int selectedStartHour = 10;
    private int selectedDuration = 2;

    private final String[] timeSlots = new String[]{
            "09:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00"
    };

    private final Integer[] durationSlots = new Integer[]{1, 2, 3, 4, 6, 8};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Оформление бронирования");
        }

        dbHelper = new DatabaseHelper(this);
        workspace = (Workspace) getIntent().getSerializableExtra("workspace");

        if (workspace == null) {
            Toast.makeText(this, "Ошибка: рабочее место не найдено", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        bindWorkspaceData();
        setupSpinners();
        setupDatePicker();
        recalculateTotal();

        btnConfirmBooking.setOnClickListener(v -> processBooking());
    }

    private void initViews() {
        tvName = findViewById(R.id.tvBookingWsName);
        tvCategory = findViewById(R.id.tvBookingCategory);
        tvCapacity = findViewById(R.id.tvBookingCapacity);
        tvPrice = findViewById(R.id.tvBookingPrice);
        tvAmenities = findViewById(R.id.tvBookingAmenities);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvTotalPrice = findViewById(R.id.tvTotalPrice);

        spinnerTime = findViewById(R.id.spinnerTime);
        spinnerDuration = findViewById(R.id.spinnerDuration);

        btnPickDate = findViewById(R.id.btnPickDate);
        btnConfirmBooking = findViewById(R.id.btnConfirmBooking);
    }

    private void bindWorkspaceData() {
        tvName.setText(workspace.getName());
        tvCategory.setText(workspace.getCategory());
        tvCapacity.setText("Вместимость: " + workspace.getCapacity() + " чел.");
        tvPrice.setText(String.format("Тариф: %.0f ₽ / час", workspace.getPricePerHour()));
        tvAmenities.setText("Оснащение: " + workspace.getAmenities());

        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        selectedDate = sdf.format(calendar.getTime());
        tvSelectedDate.setText("Дата: " + selectedDate);
    }

    private void setupSpinners() {
        ArrayAdapter<String> timeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, timeSlots);
        spinnerTime.setAdapter(timeAdapter);
        spinnerTime.setSelection(1); // 10:00 default

        spinnerTime.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String slot = timeSlots[position];
                selectedStartHour = Integer.parseInt(slot.split(":")[0]);
                recalculateTotal();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        ArrayAdapter<Integer> durationAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, durationSlots);
        spinnerDuration.setAdapter(durationAdapter);
        spinnerDuration.setSelection(1); // 2 hours default

        spinnerDuration.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedDuration = durationSlots[position];
                recalculateTotal();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupDatePicker() {
        btnPickDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int y = calendar.get(Calendar.YEAR);
            int m = calendar.get(Calendar.MONTH);
            int d = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                tvSelectedDate.setText("Дата: " + selectedDate);
                recalculateTotal();
            }, y, m, d);

            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });
    }

    private void recalculateTotal() {
        double total = workspace.getPricePerHour() * selectedDuration;
        tvTotalPrice.setText(String.format("Итого к оплате: %.0f ₽", total));
    }

    private void processBooking() {
        // Проверка конфликта по дате и времени (409 Conflict check)
        boolean hasConflict = dbHelper.hasBookingConflict(workspace.getId(), selectedDate, selectedStartHour, selectedDuration);

        if (hasConflict) {
            new AlertDialog.Builder(this)
                    .setTitle("Время занято!")
                    .setMessage("Выбранный интервал времени уже забронирован другим посетителем. Пожалуйста, выберите другое время или дату.")
                    .setPositiveButton("Понятно", null)
                    .setIcon(android.R.drawable.ic_dialog_alert)
                    .show();
            return;
        }

        double total = workspace.getPricePerHour() * selectedDuration;
        String startTimeStr = String.format(Locale.getDefault(), "%02d:00", selectedStartHour);

        long bookingId = dbHelper.addBooking(workspace.getId(), selectedDate, startTimeStr, selectedDuration, total);

        if (bookingId != -1) {
            showSuccessDialog(bookingId, startTimeStr, total);
        } else {
            Toast.makeText(this, "Ошибка при сохранении бронирования", Toast.LENGTH_SHORT).show();
        }
    }

    private void showSuccessDialog(long bookingId, String startTime, double total) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_qr_pass, null);
        TextView tvDialogDetails = dialogView.findViewById(R.id.tvQrDialogDetails);
        ImageView ivQr = dialogView.findViewById(R.id.ivQrCode);

        String details = "Бронь #" + bookingId + "\n" +
                workspace.getName() + "\n" +
                "Дата: " + selectedDate + "\n" +
                "Время: " + startTime + " (" + selectedDuration + " ч.)\n" +
                "Сумма: " + String.format("%.0f ₽", total);
        tvDialogDetails.setText(details);

        String qrContent = "OKSEI-COWORK-PASS-ID" + bookingId + "-" + selectedDate + "-" + startTime;
        Bitmap qrBitmap = QRCodeHelper.generateQRCode(qrContent, 500, 500);
        if (qrBitmap != null) {
            ivQr.setImageBitmap(qrBitmap);
        }

        new AlertDialog.Builder(this)
                .setTitle("Бронирование успешно!")
                .setView(dialogView)
                .setPositiveButton("В мои бронирования", (dialog, which) -> {
                    finish();
                })
                .setCancelable(false)
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
