package ru.oksei.coworking;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import ru.oksei.coworking.adapters.BookingAdapter;
import ru.oksei.coworking.database.DatabaseHelper;
import ru.oksei.coworking.models.Booking;
import ru.oksei.coworking.utils.QRCodeHelper;

public class MyBookingsActivity extends AppCompatActivity implements BookingAdapter.OnBookingClickListener {

    private DatabaseHelper dbHelper;
    private RecyclerView rvBookings;
    private BookingAdapter adapter;
    private TextView tvEmpty;
    private boolean activeOnly;

    protected DemoSession.Role requiredRole() {
        return DemoSession.Role.VISITOR;
    }

    private boolean isAdmin() {
        return requiredRole() == DemoSession.Role.ADMIN;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!DemoSession.require(this, requiredRole())) {
            finish();
            return;
        }
        setContentView(R.layout.activity_my_bookings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(!isAdmin());
            getSupportActionBar().setTitle(isAdmin() ? R.string.admin_bookings : R.string.my_bookings);
        }

        dbHelper = new DatabaseHelper(this);
        rvBookings = findViewById(R.id.rvBookings);
        rvBookings.setLayoutManager(new LinearLayoutManager(this));
        tvEmpty = findViewById(R.id.tvEmptyBookings);

        activeOnly = savedInstanceState != null && savedInstanceState.getBoolean("activeOnly");
        loadBookings();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("activeOnly", activeOnly);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (isAdmin()) {
            getMenuInflater().inflate(R.menu.admin_menu, menu);
            menu.findItem(R.id.action_active_only).setChecked(activeOnly);
        }
        return true;
    }

    private void loadBookings() {
        List<Booking> bookings = dbHelper.getAllBookings();
        if (activeOnly) {
            bookings.removeIf(booking -> !"CONFIRMED".equals(booking.getStatus()));
        }
        if (bookings.isEmpty()) {
            tvEmpty.setText(activeOnly ? R.string.no_active_bookings : R.string.no_bookings_yet);
            tvEmpty.setVisibility(View.VISIBLE);
            rvBookings.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvBookings.setVisibility(View.VISIBLE);
            if (adapter == null) {
                adapter = new BookingAdapter(this, bookings, this, !isAdmin());
                rvBookings.setAdapter(adapter);
            } else {
                adapter.updateList(bookings);
            }
        }
    }

    @Override
    public void onShowQr(Booking booking) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_qr_pass, null);
        TextView tvDialogDetails = dialogView.findViewById(R.id.tvQrDialogDetails);
        ImageView ivQr = dialogView.findViewById(R.id.ivQrCode);

        String details = "Электронный пропуск\n" +
                booking.getWorkspaceName() + "\n" +
                "Дата: " + booking.getBookingDate() + " | Время: " + booking.getStartTime() + "\n" +
                "Статус: " + booking.getStatus();
        tvDialogDetails.setText(details);

        Bitmap qrBitmap = QRCodeHelper.generateQRCode(booking.getQrCode(), 500, 500);
        if (qrBitmap != null) {
            ivQr.setImageBitmap(qrBitmap);
        }

        new AlertDialog.Builder(this)
                .setTitle("QR-пропуск на турникет")
                .setView(dialogView)
                .setPositiveButton("Закрыть", null)
                .show();
    }

    @Override
    public void onCancelBooking(Booking booking) {
        new AlertDialog.Builder(this)
                .setTitle("Отмена бронирования")
                .setMessage("Вы действительно хотите отменить бронь на " + booking.getWorkspaceName() + " (" + booking.getBookingDate() + ")?")
                .setPositiveButton("Да, отменить", (dialog, which) -> {
                    boolean success = dbHelper.cancelBooking(booking.getId());
                    if (success) {
                        Toast.makeText(this, "Бронирование отменено", Toast.LENGTH_SHORT).show();
                        loadBookings();
                    } else {
                        Toast.makeText(this, "Не удалось отменить", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Назад", null)
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (isAdmin() && item.getItemId() == R.id.action_sign_out) {
            DemoSession.signOut(this);
            return true;
        }
        if (isAdmin() && item.getItemId() == R.id.action_active_only) {
            activeOnly = !item.isChecked();
            item.setChecked(activeOnly);
            loadBookings();
            return true;
        }
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
