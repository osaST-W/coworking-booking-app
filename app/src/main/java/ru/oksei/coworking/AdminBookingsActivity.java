package ru.oksei.coworking;

public class AdminBookingsActivity extends MyBookingsActivity {
    @Override
    protected DemoSession.Role requiredRole() {
        return DemoSession.Role.ADMIN;
    }
}
