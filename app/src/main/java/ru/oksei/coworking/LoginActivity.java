package ru.oksei.coworking;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        EditText login = findViewById(R.id.loginName);
        EditText password = findViewById(R.id.loginPassword);
        findViewById(R.id.btnLogin).setOnClickListener(v -> signIn(login, password));
        password.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                signIn(login, password);
                return true;
            }
            return false;
        });
    }

    private void signIn(EditText login, EditText password) {
        if (DemoSession.signIn(login.getText().toString().trim(), password.getText().toString())) {
            DemoSession.openHome(this);
        } else {
            password.setError(getString(R.string.login_invalid));
        }
    }
}
