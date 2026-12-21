package ru.oksei.coworking;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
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
import ru.oksei.coworking.models.Booking;
import ru.oksei.coworking.models.Workspace;
import ru.oksei.coworking.utils.QRCodeHelper;

public class BookingActivity extends AppCompatActivity {

    private static final String STATE_DATE = "booking_date";
    private static final int END_OF_DAY = 24;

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
        if (!DemoSession.require(this, DemoSession.Role.VISITOR)) {
            finish();
            return;
        }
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
        selectedDate = savedInstanceState == null
                ? formatDate(Calendar.getInstance(Locale.ROOT))
                : savedInstanceState.getString(STATE_DATE, formatDate(Calendar.getInstance(Locale.ROOT)));
        showSelectedDate();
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
    }

    private void setupSpinners() {
        ArrayAdapter<String> timeAdapter = new ArrayAdapter<>(this, R.layout.item_booking_option, timeSlots);
        timeAdapter.setDropDownViewResource(R.layout.item_booking_option);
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

        ArrayAdapter<Integer> durationAdapter = new ArrayAdapter<>(this, R.layout.item_booking_option, durationSlots);
        durationAdapter.setDropDownViewResource(R.layout.item_booking_option);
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
            Calendar today = Calendar.getInstance(Locale.ROOT);
            Calendar date = selectedDate.compareTo(formatDate(today)) < 0
                    ? today : calendarForSelectedDate();
            DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                Calendar pickedDate = Calendar.getInstance(Locale.ROOT);
                pickedDate.set(year, month, dayOfMonth);
                selectedDate = formatDate(pickedDate);
                showSelectedDate();
            }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH));
            dialog.getDatePicker().setMinDate(today.getTimeInMillis());
            dialog.show();
        });
    }

    private Calendar calendarForSelectedDate() {
        String[] parts = selectedDate.split("-");
        Calendar date = Calendar.getInstance(Locale.ROOT);
        date.clear();
        date.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
        return date;
    }

    private static String formatDate(Calendar date) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(date.getTime());
    }

    private void showSelectedDate() {
        tvSelectedDate.setText("Дата: " + selectedDate);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_DATE, selectedDate);
    }

    private void recalculateTotal() {
        double total = workspace.getPricePerHour() * selectedDuration;
        tvTotalPrice.setText(String.format("Итого к оплате: %.0f ₽", total));
    }

    private void processBooking() {
        if (selectedStartHour + selectedDuration > END_OF_DAY) {
            Toast.makeText(this, "Бронь должна закончиться до полуночи или ровно в 00:00",
                    Toast.LENGTH_LONG).show();
            return;
        }

        Calendar now = Calendar.getInstance(Locale.ROOT);
        Calendar start = calendarForSelectedDate();
        start.set(Calendar.HOUR_OF_DAY, selectedStartHour);
        if (!start.after(now)) {
            Toast.makeText(this, "Выберите время начала в будущем", Toast.LENGTH_SHORT).show();
            return;
        }

        Calendar previousDay = calendarForSelectedDate();
        previousDay.add(Calendar.DAY_OF_MONTH, -1);
        Booking booking;
        try {
            booking = dbHelper.createBooking(workspace, selectedDate, formatDate(previousDay),
                    selectedStartHour, selectedDuration);
        } catch (SQLiteException e) {
            Log.e("BookingActivity", "Unable to save booking", e);
            Toast.makeText(this, "Ошибка при сохранении бронирования", Toast.LENGTH_SHORT).show();
            return;
        }

        if (booking == null) {
            new AlertDialog.Builder(this)
                    .setTitle("Время занято!")
                    .setMessage("Выбранный интервал уже занят. Выберите другое время или дату.")
                    .setPositiveButton("Понятно", null)
                    .setIcon(android.R.drawable.ic_dialog_alert)
                    .show();
            return;
        }

        showSuccessDialog(booking);
    }

    private void showSuccessDialog(Booking booking) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_qr_pass, null);
        TextView tvDialogDetails = dialogView.findViewById(R.id.tvQrDialogDetails);
        ImageView ivQr = dialogView.findViewById(R.id.ivQrCode);

        String details = "Бронь #" + booking.getId() + "\n" +
                booking.getWorkspaceName() + "\n" +
                "Дата: " + booking.getBookingDate() + "\n" +
                "Время: " + booking.getStartTime() + " (" + booking.getDurationHours() + " ч.)\n" +
                "Сумма: " + String.format("%.0f ₽", booking.getTotalPrice());
        tvDialogDetails.setText(details);

        Bitmap qrBitmap = QRCodeHelper.generateQRCode(booking.getQrCode(), 500, 500);
        if (qrBitmap != null) {
            ivQr.setImageBitmap(qrBitmap);
        }

        new AlertDialog.Builder(this)
                .setTitle("Бронирование успешно!")
                .setView(dialogView)
                .setPositiveButton("В мои бронирования", (dialog, which) -> {
                    startActivity(new Intent(this, MyBookingsActivity.class));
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
