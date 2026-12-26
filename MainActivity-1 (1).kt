package com.example.voiceagent

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.*

class MainActivity : Activity() {
    private lateinit var keyBox: EditText
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("agent", MODE_PRIVATE)
        keyBox = EditText(this).apply {
            hint = "Paste Gemini API key"
            inputType = 0x81
            setText(prefs.getString("key", ""))
        }
        status = TextView(this).apply { textSize = 18f }
        requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 2)
        val button = Button(this).apply {
            text = "Speak"
            setOnClickListener {
                prefs.edit().putString("key", keyBox.text.toString().trim()).apply()
                ScrollService.instance?.let { it.micPaused = true; it.stopEar() }
                try {
                    startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM), 1)
                } catch (e: Exception) { status.text = "No speech recogniser" }
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 160, 48, 48)
            val orderBox = EditText(this@MainActivity).apply { hint = "Order" }
            addView(orderBox)
            addView(Button(this@MainActivity).apply {
                text = "Go"
                setOnClickListener {
                    prefs.edit().putString("key", keyBox.text.toString().trim()).apply()
                    val order = orderBox.text.toString().trim()
                    val agent = ScrollService.instance
                    if (agent == null) status.text = "Turn on Shri in Accessibility"
                    else if (order.isNotEmpty()) {
                        orderBox.setText("")
                        moveTaskToBack(true)
                        agent.start(order)
                    }
                }
            })
            addView(keyBox); addView(button); addView(status)
            addView(Button(this@MainActivity).apply {
                text = "Turn Shri OFF"
                setOnClickListener {
                    ScrollService.instance?.disableSelf()
                    ScrollService.instance = null
                    status.text = "Shri is off. Turn it on again in Accessibility."
                }
            })
        })
    }

    override fun onResume() {
        super.onResume()
        status.text = getSharedPreferences("agent", MODE_PRIVATE).getString("log", "")
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        ScrollService.instance?.micPaused = false
        val order = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull() ?: return
        val agent = ScrollService.instance
        if (agent == null) status.text = "Turn on Voice Agent in Accessibility"
        else {
            status.text = "You said: $order"
            moveTaskToBack(true)
            agent.start(order)
        }
    }
}
