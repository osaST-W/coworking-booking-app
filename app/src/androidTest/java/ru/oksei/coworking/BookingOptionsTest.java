package ru.oksei.coworking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import ru.oksei.coworking.models.Workspace;

@RunWith(AndroidJUnit4.class)
public class BookingOptionsTest {
    @Test
    public void displaysSelectedValuesAndRecalculatesPrice() {
        assertTrue(DemoSession.signIn("user", "user123"));
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent intent = new Intent(context, BookingActivity.class)
                .putExtra("workspace", new Workspace(1, "Стол", "Open Space",
                        1, 250, "", "", true));
        try (ActivityScenario<BookingActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                Spinner time = activity.findViewById(R.id.spinnerTime);
                Spinner duration = activity.findViewById(R.id.spinnerDuration);
                assertOption(activity, time, "10:00");
                assertOption(activity, duration, "2");
                time.setSelection(2);
                duration.setSelection(2);
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> {
                assertOption(activity, activity.findViewById(R.id.spinnerTime), "11:00");
                assertOption(activity, activity.findViewById(R.id.spinnerDuration), "3");
                TextView price = activity.findViewById(R.id.tvTotalPrice);
                assertTrue(price.getText().toString().contains("750"));
            });
        }
    }

    private void assertOption(BookingActivity activity, Spinner spinner, String expected) {
        TextView selected = (TextView) spinner.getSelectedView();
        assertTrue(selected.isShown());
        assertEquals(expected, selected.getText().toString());
        assertEquals(activity.getColor(R.color.text_primary), selected.getCurrentTextColor());
        TextView option = (TextView) spinner.getAdapter().getDropDownView(
                spinner.getSelectedItemPosition(), null, spinner);
        assertEquals(expected, option.getText().toString());
        assertEquals(activity.getColor(R.color.text_primary), option.getCurrentTextColor());
    }
}
