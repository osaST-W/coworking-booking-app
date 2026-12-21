package ru.oksei.coworking.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import ru.oksei.coworking.R;
import ru.oksei.coworking.models.Booking;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.BookingViewHolder> {

    public interface OnBookingClickListener {
        void onShowQr(Booking booking);
        void onCancelBooking(Booking booking);
    }

    private final Context context;
    private List<Booking> bookingList;
    private final OnBookingClickListener listener;

    private final boolean showPasses;

    public BookingAdapter(Context context, List<Booking> bookingList,
                          OnBookingClickListener listener, boolean showPasses) {
        this.context = context;
        this.bookingList = bookingList;
        this.listener = listener;
        this.showPasses = showPasses;
    }

    public void updateList(List<Booking> newList) {
        this.bookingList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_booking, parent, false);
        return new BookingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookingViewHolder holder, int position) {
        Booking b = bookingList.get(position);

        holder.tvWorkspaceName.setText(b.getWorkspaceName());
        holder.tvDate.setText("Дата: " + b.getBookingDate());
        holder.tvTime.setText("Время: " + b.getStartTime() + " (" + b.getDurationHours() + " ч.)");
        holder.tvPrice.setText(String.format("Итого: %.0f ₽", b.getTotalPrice()));

        if ("CONFIRMED".equals(b.getStatus())) {
            holder.tvStatus.setText("АКТИВНО");
            holder.tvStatus.setTextColor(context.getColor(R.color.success));
            holder.btnCancel.setVisibility(View.VISIBLE);
            holder.btnShowQr.setVisibility(showPasses ? View.VISIBLE : View.GONE);
        } else {
            holder.tvStatus.setText("ОТМЕНЕНО");
            holder.tvStatus.setTextColor(context.getColor(R.color.danger));
            holder.btnCancel.setVisibility(View.GONE);
            holder.btnShowQr.setVisibility(View.GONE);
        }

        holder.btnShowQr.setOnClickListener(v -> {
            if (listener != null) listener.onShowQr(b);
        });

        holder.btnCancel.setOnClickListener(v -> {
            if (listener != null) listener.onCancelBooking(b);
        });
    }

    @Override
    public int getItemCount() {
        return bookingList != null ? bookingList.size() : 0;
    }

    public static class BookingViewHolder extends RecyclerView.ViewHolder {
        TextView tvWorkspaceName, tvDate, tvTime, tvPrice, tvStatus;
        Button btnShowQr, btnCancel;

        public BookingViewHolder(@NonNull View itemView) {
            super(itemView);
            tvWorkspaceName = itemView.findViewById(R.id.tvBookingWsName);
            tvDate = itemView.findViewById(R.id.tvBookingDate);
            tvTime = itemView.findViewById(R.id.tvBookingTime);
            tvPrice = itemView.findViewById(R.id.tvBookingPrice);
            tvStatus = itemView.findViewById(R.id.tvBookingStatus);
            btnShowQr = itemView.findViewById(R.id.btnShowQr);
            btnCancel = itemView.findViewById(R.id.btnCancelBooking);
        }
    }
}
