package com.example.backtoyou_projectproposal;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences("BTY_PREFS", MODE_PRIVATE);
        if (FirebaseAuth.getInstance().getCurrentUser() != null || prefs.contains("USER_EMAIL")) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        LinearLayout btnCreateAccount = findViewById(R.id.btnCreateAccount);
        LinearLayout btnSignIn = findViewById(R.id.btnSignIn);

        if (btnCreateAccount != null) {
            btnCreateAccount.setOnClickListener(v ->
                    startActivity(new Intent(this, SignUpActivity.class))
            );
        }

        if (btnSignIn != null) {
            btnSignIn.setOnClickListener(v ->
                    startActivity(new Intent(this, SignInActivity.class))
            );
        }
    }
}