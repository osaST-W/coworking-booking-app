package ru.oksei.coworking.database;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import ru.oksei.coworking.models.Booking;
import ru.oksei.coworking.models.Workspace;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class BookingDatabaseTest {
    private static final String DATE = "2030-07-14";
    private static final String PREVIOUS_DATE = "2030-07-13";

    private Context context;
    private String databaseName;
    private DatabaseHelper database;
    private Workspace workspace;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        databaseName = "coworking-test-" + UUID.randomUUID() + ".db";
        database = new DatabaseHelper(context, databaseName);
        workspace = database.getAllWorkspaces("Open Space").get(0);
    }

    @After
    public void tearDown() {
        database.close();
        context.deleteDatabase(databaseName);
    }

    @Test
    public void persistsQrAndReleasesCancelledSlot() {
        Booking first = database.createBooking(workspace, DATE, PREVIOUS_DATE, 10, 2);
        assertNotNull(first);
        assertEquals(500.0, first.getTotalPrice(), 0.0);
        assertEquals(first.getQrCode(), database.getAllBookings().get(0).getQrCode());
        assertNull(database.createBooking(workspace, DATE, PREVIOUS_DATE, 11, 2));
        assertNotNull(database.createBooking(workspace, DATE, PREVIOUS_DATE, 12, 1));

        assertTrue(database.cancelBooking(first.getId()));
        assertFalse(database.cancelBooking(first.getId()));
        Booking rebooked = database.createBooking(workspace, DATE, PREVIOUS_DATE, 10, 2);
        assertNotNull(rebooked);
        assertNotEquals(first.getQrCode(), rebooked.getQrCode());
        assertEquals(3, database.getAllBookings().size());
    }

    @Test
    public void rejectsOverlappingConcurrentInserts() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try (DatabaseHelper secondDatabase = new DatabaseHelper(context, databaseName)) {
            Future<Booking> first = executor.submit(() -> {
                start.await();
                return database.createBooking(workspace, DATE, PREVIOUS_DATE, 10, 2);
            });
            Future<Booking> second = executor.submit(() -> {
                start.await();
                return secondDatabase.createBooking(workspace, DATE, PREVIOUS_DATE, 11, 2);
            });
            start.countDown();
            int accepted = (first.get(10, TimeUnit.SECONDS) == null ? 0 : 1)
                    + (second.get(10, TimeUnit.SECONDS) == null ? 0 : 1);
            assertEquals(1, accepted);
            assertEquals(1, database.getAllBookings().size());
        } finally {
            executor.shutdownNow();
        }
    }
}
