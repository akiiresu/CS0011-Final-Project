package com.example.finalproject

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class LoginActivity : AppCompatActivity() {
    private lateinit var usernameInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var roleSpinner: Spinner
    private lateinit var errorText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AuthSession.isLoggedIn(this)) { openHomeForRole(AuthSession.getRole(this)); return }
        setContentView(R.layout.activity_login)
        usernameInput = findViewById(R.id.inputUsername)
        passwordInput = findViewById(R.id.inputPassword)
        passwordInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        roleSpinner = findViewById(R.id.spinnerRole)
        errorText = findViewById(R.id.textLoginError)
        val roleAdapter = ArrayAdapter.createFromResource(this, R.array.login_roles, android.R.layout.simple_spinner_item)
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        roleSpinner.adapter = roleAdapter

        val teacherTab: TextView = findViewById(R.id.tabTeacher)
        val studentTab: TextView = findViewById(R.id.tabStudent)
        val selectRole = View.OnClickListener { view ->
            val teacher = view.id == R.id.tabTeacher
            roleSpinner.setSelection(if (teacher) 0 else 1)
            teacherTab.setBackgroundResource(if (teacher) R.drawable.bg_pill else 0)
            studentTab.setBackgroundResource(if (teacher) 0 else R.drawable.bg_pill)
            teacherTab.setTextColor(ContextCompat.getColor(this, if (teacher) R.color.white else R.color.canvas_text_light))
            studentTab.setTextColor(ContextCompat.getColor(this, if (teacher) R.color.canvas_text_light else R.color.white))
            errorText.visibility = View.GONE
        }
        teacherTab.setOnClickListener(selectRole); studentTab.setOnClickListener(selectRole); teacherTab.performClick()
        findViewById<Button>(R.id.btnLogin).setOnClickListener { attemptLogin() }
    }

    private fun attemptLogin() {
        val username = usernameInput.text.toString().trim()
        val password = passwordInput.text.toString()
        val role = roleSpinner.selectedItem.toString().lowercase()
        val validTeacher = role == "teacher" && username == "teacher" && password == "password"
        val validStudent = role == "student" && username == "student" && password == "password"
        if (!validTeacher && !validStudent) {
            errorText.visibility = View.VISIBLE
            errorText.text = "Invalid login. Use the demo credentials shown below."
            return
        }
        AuthSession.signIn(this, role); openHomeForRole(role)
    }

    private fun openHomeForRole(role: String) {
        when (role) {
            "teacher" -> startActivity(Intent(this, MainActivity::class.java))
            "student" -> startActivity(Intent(this, StudentHomeActivity::class.java))
            else -> { Toast.makeText(this, "Please choose a valid role.", Toast.LENGTH_SHORT).show(); return }
        }
        finish()
    }
}
