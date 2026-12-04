package com.example.finalproject;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText usernameInput;
    private EditText passwordInput;
    private Spinner roleSpinner;
    private TextView errorText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (AuthSession.isLoggedIn(this)) {
            openHomeForRole(AuthSession.getRole(this));
            return;
        }

        setContentView(R.layout.activity_login);

        usernameInput = findViewById(R.id.inputUsername);
        passwordInput = findViewById(R.id.inputPassword);
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        roleSpinner = findViewById(R.id.spinnerRole);
        errorText = findViewById(R.id.textLoginError);

        ArrayAdapter<CharSequence> roleAdapter = ArrayAdapter.createFromResource(
                this, R.array.login_roles, android.R.layout.simple_spinner_item);
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        roleSpinner.setAdapter(roleAdapter);

        Button loginButton = findViewById(R.id.btnLogin);
        loginButton.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String role = roleSpinner.getSelectedItem().toString().toLowerCase();

        // Temporary local credentials until a real authentication service is connected.
        boolean validTeacher = role.equals("teacher")
                && username.equals("teacher") && password.equals("password");
        boolean validStudent = role.equals("student")
                && username.equals("student") && password.equals("password");

        if (!validTeacher && !validStudent) {
            errorText.setVisibility(View.VISIBLE);
            errorText.setText("Invalid login. Use the demo credentials shown below.");
            return;
        }

        AuthSession.signIn(this, role);
        openHomeForRole(role);
    }

    private void openHomeForRole(String role) {
        if (role.equals("teacher")) {
            startActivity(new Intent(this, MainActivity.class));
        } else if (role.equals("student")) {
            startActivity(new Intent(this, StudentHomeActivity.class));
        } else {
            Toast.makeText(this, "Please choose a valid role.", Toast.LENGTH_SHORT).show();
            return;
        }
        finish();
    }
}
