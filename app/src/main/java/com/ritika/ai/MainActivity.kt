package com.ritika.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : Activity() {

    private val activityScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var chatText: TextView
    private lateinit var input: EditText
    private lateinit var sendButton: Button

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel("gemini-4-hydrogen")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        FirebaseApp.initializeApp(this)
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 30, 24, 24)
            setBackgroundColor(Color.rgb(18, 18, 35))
        }

        val title = TextView(this).apply {
            text = "✨ RITIKA AI ✨"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        chatText = TextView(this).apply {
            text = "नमस्ते! मैं रितिका हूँ। मुझसे कुछ भी पूछो।"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(8, 24, 8, 24)
        }

        val scroll = ScrollView(this)
        scroll.addView(chatText)

        input = EditText(this).apply {
            hint = "यहाँ अपना संदेश लिखो..."
            setTextColor(Color.BLACK)
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.WHITE)
            setPadding(16, 12, 16, 12)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }

        sendButton = Button(this).apply {
            text = "भेजें"
            setOnClickListener { sendMessage() }
        }

        root.addView(title)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        )
        root.addView(input)
        root.addView(sendButton)

        setContentView(root)

        FirebaseAppCheck.getInstance().getAppCheckToken(false)
            .addOnSuccessListener { token ->
                chatText.append("\n\nApp Check debug token (copy this):\n${token.token}")
            }
            .addOnFailureListener { error ->
                chatText.append("\n\nApp Check token error: ${error.message}")
            }
    }

    private fun sendMessage() {
        val prompt = input.text.toString().trim()
        if (prompt.isEmpty()) return

        input.setText("")
        chatText.append("\n\nतुम: $prompt\n\nरितिका: सोच रही हूँ...")
        sendButton.isEnabled = false

        activityScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    model.generateContent(
                        "तुम रितिका AI हो। सरल और दोस्ताना हिंदी में जवाब दो। " +
                        "यूज़र का सवाल: $prompt"
                    )
                }

                val answer = response.text ?: "मुझे जवाब नहीं मिला।"
                chatText.append("\n$answer")

            } catch (e: Exception) {
                chatText.append(
                    "\nत्रुटि: ${e.localizedMessage ?: "कुछ समस्या हुई"}"
                )
            } finally {
                sendButton.isEnabled = true
            }
        }
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }
}
