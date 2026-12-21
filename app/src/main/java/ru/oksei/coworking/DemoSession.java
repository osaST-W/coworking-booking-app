package ru.oksei.coworking;

import android.app.Activity;
import android.content.Intent;

final class DemoSession {
    enum Role { VISITOR, ADMIN }

    private static Role role;

    static boolean signIn(String login, String password) {
        if ("user".equals(login) && "user123".equals(password)) {
            role = Role.VISITOR;
            return true;
        }
        if ("admin".equals(login) && "admin123".equals(password)) {
            role = Role.ADMIN;
            return true;
        }
        return false;
    }

    static boolean require(Activity activity, Role expected) {
        if (role == expected) {
            return true;
        }
        openHome(activity);
        return false;
    }

    static void signOut(Activity activity) {
        role = null;
        openHome(activity);
    }

    static void openHome(Activity activity) {
        Class<?> destination = LoginActivity.class;
        if (role == Role.VISITOR) {
            destination = MainActivity.class;
        } else if (role == Role.ADMIN) {
            destination = AdminBookingsActivity.class;
        }
        Intent intent = new Intent(activity, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
    }
}
